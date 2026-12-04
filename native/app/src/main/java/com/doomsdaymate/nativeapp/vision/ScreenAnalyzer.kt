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

object ScreenAnalyzer {
    private const val TAG = "DoomsdayMateVision"
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    fun initializeOpenCv(): Boolean = runCatching { OpenCVLoader.initLocal() }
        .onFailure { Log.e(TAG, "OpenCV initialization failed", it) }
        .getOrDefault(false)

    /** The analyzer takes ownership of the bitmap and recycles it after OCR completes. */
    fun analyze(
        context: Context,
        bitmap: Bitmap,
        onText: (String) -> Unit = {},
        onRegions: (List<DetectedTextRegion>) -> Unit = {},
        onFinished: () -> Unit = {}
    ) {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            Log.w(TAG, "Ignoring invalid OCR bitmap")
            runCatching(onFinished).onFailure { Log.e(TAG, "OCR completion callback failed", it) }
            return
        }

        val task = try {
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
        } catch (error: Exception) {
            Log.e(TAG, "Could not start OCR", error)
            if (!bitmap.isRecycled) bitmap.recycle()
            runCatching(onFinished).onFailure { Log.e(TAG, "OCR completion callback failed", it) }
            return
        }
        task.addOnSuccessListener { result ->
            val latinText = result.text
            val russianText = RussianOcrEngine.recognize(context, bitmap)
            val text = listOf(latinText, russianText).filter { it.isNotBlank() }.distinct().joinToString("\\n")
            Log.d(TAG, "OCR detected ${text.length} characters (Latin + Russian)")
            runCatching { onText(text) }
                .onFailure { Log.e(TAG, "OCR result callback failed", it) }
            val regions = result.textBlocks.flatMap { block ->
                block.lines.mapNotNull { line ->
                    val bounds = line.boundingBox ?: return@mapNotNull null
                    DetectedTextRegion(line.text, bounds.left, bounds.top, bounds.right, bounds.bottom)
                }
            }
            runCatching { onRegions(regions) }
                .onFailure { Log.e(TAG, "OCR region callback failed", it) }
        }.addOnFailureListener { error ->
            Log.e(TAG, "OCR failed", error)
        }.addOnCompleteListener {
            if (!bitmap.isRecycled) bitmap.recycle()
            runCatching(onFinished)
                .onFailure { Log.e(TAG, "OCR completion callback failed", it) }
        }
    }

    /** Returns the best normalized template-match score and center point. */
    fun findTemplate(screen: Bitmap, template: Bitmap, threshold: Double = 0.88): Match? {
        if (!TemplateMatchScore.isValidThreshold(threshold)) return null
        if (screen.isRecycled || template.isRecycled) return null
        if (screen.width <= 0 || screen.height <= 0 || template.width <= 0 || template.height <= 0) return null
        if (template.width > screen.width || template.height > screen.height) return null
        if (!initializeOpenCv()) return null

        val source = Mat()
        val target = Mat()
        val result = Mat()
        return try {
            Utils.bitmapToMat(screen, source)
            Utils.bitmapToMat(template, target)
            if (source.empty() || target.empty()) return null
            Imgproc.cvtColor(source, source, Imgproc.COLOR_RGBA2GRAY)
            Imgproc.cvtColor(target, target, Imgproc.COLOR_RGBA2GRAY)
            if (target.cols() > source.cols() || target.rows() > source.rows()) return null
            Imgproc.matchTemplate(source, target, result, Imgproc.TM_CCOEFF_NORMED)
            if (result.empty()) return null
            val minMax = Core.minMaxLoc(result)
            if (!TemplateMatchScore.isAccepted(minMax.maxVal, threshold)) null else Match(
                x = (minMax.maxLoc.x + target.cols() / 2.0).toFloat(),
                y = (minMax.maxLoc.y + target.rows() / 2.0).toFloat(),
                confidence = minMax.maxVal
            )
        } catch (error: Exception) {
            Log.e(TAG, "Template matching failed", error)
            null
        } finally {
            source.release()
            target.release()
            result.release()
        }
    }

    data class Match(val x: Float, val y: Float, val confidence: Double)
}
