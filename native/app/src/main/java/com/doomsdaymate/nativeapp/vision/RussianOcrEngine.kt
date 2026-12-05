package com.doomsdaymate.nativeapp.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.util.Log
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File
import kotlin.math.roundToInt

/**
 * Offline Russian OCR. Tries the original frame and a grayscale, enlarged,
 * contrast-enhanced copy. Separate page layouts help with dense game UI.
 */
object RussianOcrEngine {
    private const val TAG = "DoomsdayRussianOCR"
    private const val DATA_DIR = "tesseract"
    private const val MODEL_DIR = "tessdata"
    private const val MODEL_FILE = "rus.traineddata"
    private const val MAX_PREPARED_DIMENSION = 2400

    @Synchronized
    fun recognize(context: Context, bitmap: Bitmap): String {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return ""
        val root = File(context.filesDir, DATA_DIR)
        val tessdata = File(root, MODEL_DIR)
        val model = File(tessdata, MODEL_FILE)
        var prepared: Bitmap? = null
        return try {
            if (!model.exists() || model.length() < 1_000_000L) {
                tessdata.mkdirs()
                context.assets.open("$MODEL_DIR/$MODEL_FILE").use { input ->
                    model.outputStream().use { output -> input.copyTo(output) }
                }
            }

            prepared = prepareForRussianOcr(bitmap)
            val candidates = listOf(
                recognizeWithMode(root, bitmap, TessBaseAPI.PageSegMode.PSM_AUTO),
                recognizeWithMode(root, prepared, TessBaseAPI.PageSegMode.PSM_AUTO),
                recognizeWithMode(root, prepared, TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT)
            )
            val selected = RussianOcrTextQuality.best(*candidates.toTypedArray())
            Log.d(
                TAG,
                "Russian OCR selected ${selected.length} chars from ${candidates.count { it.isNotBlank() }} candidates"
            )
            selected
        } catch (error: Exception) {
            Log.e(TAG, "Russian OCR failed", error)
            ""
        } finally {
            prepared?.takeIf { !it.isRecycled }?.recycle()
        }
    }

    /**
     * Enlarges small UI text and increases foreground/background separation.
     * The original screenshot is kept untouched and is also OCRed as a fallback.
     */
    private fun prepareForRussianOcr(source: Bitmap): Bitmap {
        val scale = minOf(
            1.5f,
            MAX_PREPARED_DIMENSION.toFloat() / maxOf(source.width, source.height)
        ).coerceAtLeast(1f)
        val width = (source.width * scale).roundToInt().coerceAtLeast(1)
        val height = (source.height * scale).roundToInt().coerceAtLeast(1)
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.WHITE)

        val matrix = ColorMatrix().apply {
            setSaturation(0f)
            val contrast = 1.28f
            val offset = 128f * (1f - contrast)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, offset,
                        0f, contrast, 0f, 0f, offset,
                        0f, 0f, contrast, 0f, offset,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(source, null, android.graphics.Rect(0, 0, width, height), paint)
        return output
    }

    private fun recognizeWithMode(root: File, bitmap: Bitmap, mode: Int): String {
        val api = TessBaseAPI()
        return try {
            if (!api.init(root.absolutePath, "rus")) {
                Log.e(TAG, "Could not initialize Russian Tesseract model")
                ""
            } else {
                api.setPageSegMode(mode)
                api.setImage(bitmap)
                api.getUTF8Text().orEmpty().trim()
            }
        } finally {
            api.recycle()
        }
    }
}
