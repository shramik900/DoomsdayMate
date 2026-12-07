package com.doomsdaymate.nativeapp.vision

import android.graphics.Bitmap
import android.content.Context
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.imgproc.Imgproc
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

object ScreenAnalyzer {
    private const val TAG = "DoomsdayMateVision"
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    // ML Kit listeners default to the main thread. Russian Tesseract, image
    // preprocessing and color analysis must never run on the UI thread.
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "DlsMateOcrWorker").apply { priority = Thread.NORM_PRIORITY - 1 }
    }
    private val iconExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "DlsMateIconWorker").apply { priority = Thread.NORM_PRIORITY - 1 }
    }
    @Volatile private var yoloDetector: YoloIconDetector? = null

    /** True only when both the trained model and its matching labels are installed. */
    fun isYoloModelReady(): Boolean = yoloDetector?.isReady == true

    fun initializeOpenCv(): Boolean = runCatching { OpenCVLoader.initLocal() }
        .onFailure { Log.e(TAG, "OpenCV initialization failed", it) }
        .getOrDefault(false)

    /** The analyzer takes ownership of the bitmap and recycles it after OCR completes. */
    fun analyze(
        context: Context,
        bitmap: Bitmap,
        onText: (String) -> Unit = {},
        onRegions: (List<DetectedTextRegion>) -> Unit = {},
        onColorCues: (List<ColorCueDetector.Candidate>) -> Unit = {},
        onIcons: (List<ScreenIcon>) -> Unit = {},
        onFinished: () -> Unit = {},
    ) {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            Log.w(TAG, "Ignoring invalid OCR bitmap")
            runCatching { onIcons(emptyList()) }
            runCatching(onFinished).onFailure { Log.e(TAG, "OCR completion callback failed", it) }
            return
        }

        // Detector owns a separate frame copy and never blocks the OCR worker.
        val iconFrame = runCatching { bitmap.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()
        if (iconFrame == null) {
            runCatching { onIcons(emptyList()) }
        } else {
            try {
                iconExecutor.execute {
                    var detections = emptyList<ScreenIcon>()
                    try {
                        val detector = yoloDetector ?: synchronized(this) {
                            yoloDetector ?: YoloIconDetector(context.applicationContext).also { yoloDetector = it }
                        }
                        detections = detector.detect(iconFrame)
                    } catch (error: Exception) {
                        Log.e(TAG, "Icon detection failed; publishing an empty result for this frame", error)
                    } finally {
                        // Always complete the icon branch. ScreenCaptureService uses this
                        // callback as part of its two-branch frame barrier.
                        runCatching { onIcons(detections) }
                            .onFailure { Log.e(TAG, "Icon callback failed", it) }
                        if (!iconFrame.isRecycled) iconFrame.recycle()
                    }
                }
            } catch (error: Exception) {
                Log.e(TAG, "Could not schedule icon detection", error)
                if (!iconFrame.isRecycled) iconFrame.recycle()
                runCatching { onIcons(emptyList()) }
                    .onFailure { Log.e(TAG, "Empty icon callback failed", it) }
            }
        }

        val task = try {
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
        } catch (error: Exception) {
            Log.e(TAG, "Could not start OCR", error)
            if (!bitmap.isRecycled) bitmap.recycle()
            runCatching(onFinished).onFailure { Log.e(TAG, "OCR completion callback failed", it) }
            return
        }
        task.addOnSuccessListener(analysisExecutor) { result ->
            val latinText = result.text
            val russianResult = RussianOcrEngine.recognizeWithRegions(context, bitmap)
            val text = OcrTextFusion.merge(latinText, russianResult.text)
            Log.d(TAG, "OCR detected ${text.length} characters and ${russianResult.regions.size} Russian word regions")
            runCatching { onText(text) }.onFailure { Log.e(TAG, "OCR result callback failed", it) }

            val hasRussianText = russianResult.text.any { it in '\u0400'..'\u04FF' }
            val latinRegions = result.textBlocks.flatMap { block ->
                block.lines.mapNotNull { line ->
                    val bounds = line.boundingBox ?: return@mapNotNull null
                    if (hasRussianText && line.text.any { it in '\u0400'..'\u04FF' }) return@mapNotNull null
                    DetectedTextRegion(line.text, bounds.left, bounds.top, bounds.right, bounds.bottom)
                }
            }
            val regions = latinRegions + russianResult.regions
            runCatching { onRegions(regions) }.onFailure { Log.e(TAG, "OCR region callback failed", it) }
            val colorCues = runCatching { ColorCueDetector.detect(bitmap) }
                .onFailure { Log.e(TAG, "Color cue detection failed", it) }
                .getOrDefault(emptyList())
            runCatching { onColorCues(colorCues) }.onFailure { Log.e(TAG, "Color cue callback failed", it) }
        }.addOnFailureListener(analysisExecutor) { error ->
            Log.e(TAG, "OCR failed", error)
        }.addOnCompleteListener(analysisExecutor) {
            if (!bitmap.isRecycled) bitmap.recycle()
            runCatching(onFinished).onFailure { Log.e(TAG, "OCR completion callback failed", it) }
        }
    }

    /** Returns the best normalized template match. Kept for existing callers. */
    fun findTemplate(screen: Bitmap, template: Bitmap, threshold: Double = 0.88): Match? =
        findTemplates(screen, template, threshold, maxMatches = 1).firstOrNull()

    /**
     * Finds multiple occurrences of one reviewed template in a captured frame.
     * Overlapping detections are suppressed; returned coordinates are advisory
     * visual evidence only and must never be used as tap authorization.
     */
    fun findTemplates(
        screen: Bitmap,
        template: Bitmap,
        threshold: Double = 0.88,
        maxMatches: Int = 12
    ): List<Match> {
        if (!TemplateMatchScore.isValidThreshold(threshold) || maxMatches !in 1..100) return emptyList()
        if (screen.isRecycled || template.isRecycled) return emptyList()
        if (screen.width <= 0 || screen.height <= 0 || template.width <= 0 || template.height <= 0) return emptyList()
        if (template.width > screen.width || template.height > screen.height) return emptyList()
        if (!initializeOpenCv()) return emptyList()

        val source = Mat()
        val target = Mat()
        val result = Mat()
        return try {
            Utils.bitmapToMat(screen, source)
            Utils.bitmapToMat(template, target)
            if (source.empty() || target.empty()) return emptyList()
            Imgproc.cvtColor(source, source, Imgproc.COLOR_RGBA2GRAY)
            Imgproc.cvtColor(target, target, Imgproc.COLOR_RGBA2GRAY)
            if (target.cols() > source.cols() || target.rows() > source.rows()) return emptyList()
            Imgproc.matchTemplate(source, target, result, Imgproc.TM_CCOEFF_NORMED)
            if (result.empty()) return emptyList()

            val matches = mutableListOf<Match>()
            for (index in 0 until maxMatches) {
                val best = Core.minMaxLoc(result)
                if (!TemplateMatchScore.isAccepted(best.maxVal, threshold)) break
                val left = best.maxLoc.x.toInt().coerceIn(0, screen.width - template.width)
                val top = best.maxLoc.y.toInt().coerceIn(0, screen.height - template.height)
                matches += Match(
                    x = left + template.width / 2f,
                    y = top + template.height / 2f,
                    confidence = best.maxVal,
                    left = left, top = top,
                    right = left + template.width, bottom = top + template.height
                )
                val region = TemplateMatchSelection.suppressionRegion(
                    left, top, template.width, template.height, result.cols(), result.rows()
                ) ?: continue
                val suppressed = result.submat(
                    org.opencv.core.Rect(region.left, region.top, region.width, region.height)
                )
                try { suppressed.setTo(org.opencv.core.Scalar(-1.0)) }
                finally { suppressed.release() }
            }
            matches
        } catch (error: Exception) {
            Log.e(TAG, "Multi-template matching failed", error)
            emptyList()
        } finally {
            source.release()
            target.release()
            result.release()
        }
    }

    data class Match(
        val x: Float, val y: Float, val confidence: Double,
        val left: Int = x.toInt(), val top: Int = y.toInt(),
        val right: Int = x.toInt(), val bottom: Int = y.toInt()
    )
}
