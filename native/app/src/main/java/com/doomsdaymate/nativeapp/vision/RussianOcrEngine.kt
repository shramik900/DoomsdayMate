package com.doomsdaymate.nativeapp.vision

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

/**
 * Offline Russian OCR. Two page layouts are tried because game screens contain
 * both large UI labels and scattered small counters; the more Cyrillic-readable
 * result is returned.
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
            val api = TessBaseAPI()
            try {
                if (!api.init(root.absolutePath, "rus")) {
                    Log.e(TAG, "Could not initialize Russian Tesseract model")
                    ""
                } else {
                    api.setImage(bitmap)
                    api.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO)
                    val automatic = api.getUTF8Text().orEmpty()
                    api.setPageSegMode(TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT)
                    val sparse = api.getUTF8Text().orEmpty()
                    val selected = RussianOcrTextQuality.best(automatic, sparse)
                    Log.d(TAG, "Russian OCR selected ${selected.length} chars from two layouts")
                    selected
                }
            } finally {
                api.recycle()
            }
        } catch (error: Exception) {
            Log.e(TAG, "Russian OCR failed", error)
            ""
        }
    }
}
