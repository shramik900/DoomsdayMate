package com.doomsdaymate.nativeapp.vision

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

/**
 * Offline Russian OCR. Separate Tesseract instances run two page layouts because
 * game screens contain both large UI labels and scattered small counters.
 */
object RussianOcrEngine {
    private const val TAG = "DoomsdayRussianOCR"
    private const val DATA_DIR = "tesseract"
    private const val MODEL_DIR = "tessdata"
    private const val MODEL_FILE = "rus.traineddata"

    @Synchronized
    fun recognize(context: Context, bitmap: Bitmap): String {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return ""
        val root = File(context.filesDir, DATA_DIR)
        val tessdata = File(root, MODEL_DIR)
        val model = File(tessdata, MODEL_FILE)
        return try {
            if (!model.exists() || model.length() < 1_000_000L) {
                tessdata.mkdirs()
                context.assets.open("$MODEL_DIR/$MODEL_FILE").use { input ->
                    model.outputStream().use { output -> input.copyTo(output) }
                }
            }
            val automatic = recognizeWithMode(root, bitmap, TessBaseAPI.PageSegMode.PSM_AUTO)
            val sparse = recognizeWithMode(root, bitmap, TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT)
            val selected = RussianOcrTextQuality.best(automatic, sparse)
            Log.d(TAG, "Russian OCR selected ${selected.length} chars from two layouts")
            selected
        } catch (error: Exception) {
            Log.e(TAG, "Russian OCR failed", error)
            ""
        }
    }

    private fun recognizeWithMode(root: File, bitmap: Bitmap, mode: TessBaseAPI.PageSegMode): String {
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
