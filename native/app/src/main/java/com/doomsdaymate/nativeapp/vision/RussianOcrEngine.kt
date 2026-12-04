package com.doomsdaymate.nativeapp.vision

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

/**
 * Offline Russian OCR backed by Tesseract. The rus.traineddata model is packaged
 * into the APK by the Gradle preBuild task and copied to app-private storage once.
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
                    api.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO)
                    api.setImage(bitmap)
                    api.getUTF8Text().orEmpty().trim()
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
