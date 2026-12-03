package com.doomsdaymate.nativeapp.vision

import android.graphics.Bitmap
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

    fun initializeOpenCv(): Boolean = OpenCVLoader.initLocal()

    /** The analyzer takes ownership of the bitmap and recycles it after OCR completes. */
    fun analyze(bitmap: Bitmap, onText: (String) -> Unit = {}, onFinished: () -> Unit = {}) {
        val task = try {
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
        } catch (error: Exception) {
            Log.e(TAG, "Could not start OCR", error)
            bitmap.recycle()
            onFinished()
            return
        }
        task.addOnSuccessListener { result ->
            val text = result.text
            Log.d(TAG, "OCR detected ${text.length} characters")
            runCatching { onText(text) }
                .onFailure { Log.e(TAG, "OCR result callback failed", it) }
        }.addOnFailureListener { error ->
            Log.e(TAG, "OCR failed", error)
        }.addOnCompleteListener {
            if (!bitmap.isRecycled) bitmap.recycle()
            onFinished()
        }
    }

    /** Returns the best normalized template-match score and center point. */
    fun findTemplate(screen: Bitmap, template: Bitmap, threshold: Double = 0.88): Match? {
        if (!initializeOpenCv()) return null
        val source = Mat()
        val target = Mat()
        val result = Mat()
        return try {
            Utils.bitmapToMat(screen, source)
            Utils.bitmapToMat(template, target)
            Imgproc.cvtColor(source, source, Imgproc.COLOR_RGBA2GRAY)
            Imgproc.cvtColor(target, target, Imgproc.COLOR_RGBA2GRAY)
            if (target.cols() > source.cols() || target.rows() > source.rows()) return null
            Imgproc.matchTemplate(source, target, result, Imgproc.TM_CCOEFF_NORMED)
            val minMax = Core.minMaxLoc(result)
            if (minMax.maxVal < threshold) null else Match(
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
