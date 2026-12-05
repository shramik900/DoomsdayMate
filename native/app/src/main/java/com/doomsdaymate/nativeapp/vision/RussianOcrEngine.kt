package com.doomsdaymate.nativeapp.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.text.Html
import android.util.Log
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File
import kotlin.math.roundToInt

data class RussianOcrResult(
    val text: String,
    val regions: List<DetectedTextRegion>
)

/**
 * Offline Russian OCR. Tries the original frame and a grayscale, enlarged,
 * contrast-enhanced copy. hOCR word boxes provide coordinates for Cyrillic UI labels.
 */
object RussianOcrEngine {
    private const val TAG = "DoomsdayRussianOCR"
    private const val DATA_DIR = "tesseract"
    private const val MODEL_DIR = "tessdata"
    private const val MODEL_FILE = "rus.traineddata"
    private const val MAX_PREPARED_DIMENSION = 2400

    @Synchronized
    fun recognize(context: Context, bitmap: Bitmap): String =
        recognizeWithRegions(context, bitmap).text

    @Synchronized
    fun recognizeWithRegions(context: Context, bitmap: Bitmap): RussianOcrResult {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return RussianOcrResult("", emptyList())
        }
        val root = File(context.filesDir, DATA_DIR)
        val tessdata = File(root, MODEL_DIR)
        val model = File(tessdata, MODEL_FILE)
        var prepared: Bitmap? = null
        var thresholded: Bitmap? = null
        return try {
            if (!model.exists() || model.length() < 1_000_000L) {
                tessdata.mkdirs()
                context.assets.open("$MODEL_DIR/$MODEL_FILE").use { input ->
                    model.outputStream().use { output -> input.copyTo(output) }
                }
            }

            prepared = prepareForRussianOcr(bitmap)
            thresholded = createThresholdVariant(prepared)
            val candidates = listOf(
                OcrCandidate(bitmap, recognizeWithMode(root, bitmap, TessBaseAPI.PageSegMode.PSM_AUTO)),
                OcrCandidate(
                    prepared,
                    recognizeWithMode(root, prepared, TessBaseAPI.PageSegMode.PSM_AUTO, includeWordBoxes = true)
                ),
                OcrCandidate(
                    prepared,
                    recognizeWithMode(root, prepared, TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT)
                ),
                OcrCandidate(
                    thresholded,
                    recognizeWithMode(root, thresholded, TessBaseAPI.PageSegMode.PSM_AUTO, includeWordBoxes = true)
                ),
                OcrCandidate(
                    thresholded,
                    recognizeWithMode(root, thresholded, TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT)
                )
            )
            val selected = candidates.filter { it.pass.text.isNotBlank() }
                .maxByOrNull { RussianOcrTextQuality.score(it.pass.text) }
            val text = selected?.pass?.text.orEmpty()
            val regions = selected?.let {
                mapPreparedRegions(it.pass.regions, bitmap, it.source)
            }.orEmpty()
            Log.d(
                TAG,
                "Russian OCR selected ${text.length} chars and ${regions.size} word regions"
            )
            RussianOcrResult(text, regions)
        } catch (error: Exception) {
            Log.e(TAG, "Russian OCR failed", error)
            RussianOcrResult("", emptyList())
        } finally {
            prepared?.takeIf { !it.isRecycled }?.recycle()
            thresholded?.takeIf { !it.isRecycled }?.recycle()
        }
    }

    /**
     * Adds a black-on-white threshold candidate for tiny labels over textured
     * backgrounds. Original and grayscale candidates remain available so
     * thresholding cannot erase useful colored or anti-aliased text.
     */
    private fun createThresholdVariant(source: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(source.width * source.height)
        source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        for (index in pixels.indices) {
            val color = pixels[index]
            val luminance = Color.red(color) * 0.299f +
                Color.green(color) * 0.587f + Color.blue(color) * 0.114f
            val value = if (luminance >= 164f) 255 else 0
            pixels[index] = Color.rgb(value, value, value)
        }
        output.setPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        return output
    }

    /** Enlarges small UI text and increases foreground/background separation. */
    private fun prepareForRussianOcr(source: Bitmap): Bitmap {
        val scale = minOf(
            1.5f,
            MAX_PREPARED_DIMENSION.toFloat() / maxOf(source.width, source.height)
        )
        val width = (source.width * scale).roundToInt().coerceAtLeast(1)
        val height = (source.height * scale).roundToInt().coerceAtLeast(1)
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.WHITE)

        val contrast = 1.28f
        val offset = 128f * (1f - contrast)
        val matrix = ColorMatrix().apply {
            setSaturation(0f)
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
        canvas.drawBitmap(source, null, Rect(0, 0, width, height), paint)
        return output
    }

    private fun recognizeWithMode(
        root: File,
        bitmap: Bitmap,
        mode: Int,
        includeWordBoxes: Boolean = false
    ): OcrPass {
        val api = TessBaseAPI()
        return try {
            if (!api.init(root.absolutePath, "rus")) {
                Log.e(TAG, "Could not initialize Russian Tesseract model")
                OcrPass("", emptyList())
            } else {
                api.setPageSegMode(mode)
                api.setImage(bitmap)
                val text = api.getUTF8Text().orEmpty().trim()
                val regions = if (includeWordBoxes) parseWordBoxes(api.getHOCRText(0).orEmpty()) else emptyList()
                OcrPass(text, regions)
            }
        } finally {
            api.recycle()
        }
    }

    private fun parseWordBoxes(hocr: String): List<DetectedTextRegion> {
        val spanRegex = Regex("(?is)<span\\b([^>]*)>(.*?)</span>")
        val classRegex = Regex("(?i)class=['\"][^'\"]*ocrx_word[^'\"]*['\"]")
        val bboxRegex = Regex("(?i)title=['\"][^'\"]*bbox\\s+(\\d+)\\s+(\\d+)\\s+(\\d+)\\s+(\\d+)")
        return spanRegex.findAll(hocr).mapNotNull { match ->
            val attributes = match.groupValues[1]
            if (!classRegex.containsMatchIn(attributes)) return@mapNotNull null
            val bounds = bboxRegex.find(attributes) ?: return@mapNotNull null
            val left = bounds.groupValues[1].toIntOrNull() ?: return@mapNotNull null
            val top = bounds.groupValues[2].toIntOrNull() ?: return@mapNotNull null
            val right = bounds.groupValues[3].toIntOrNull() ?: return@mapNotNull null
            val bottom = bounds.groupValues[4].toIntOrNull() ?: return@mapNotNull null
            val word = Html.fromHtml(match.groupValues[2], Html.FROM_HTML_MODE_LEGACY)
                .toString().trim()
            if (word.isBlank() || right <= left || bottom <= top) return@mapNotNull null
            DetectedTextRegion(word, left, top, right, bottom)
        }.toList()
    }

    private fun mapPreparedRegions(
        regions: List<DetectedTextRegion>,
        original: Bitmap,
        prepared: Bitmap
    ): List<DetectedTextRegion> {
        val scaleX = prepared.width.toFloat() / original.width
        val scaleY = prepared.height.toFloat() / original.height
        return regions.mapNotNull { region ->
            val left = (region.left / scaleX).toInt().coerceIn(0, original.width)
            val top = (region.top / scaleY).toInt().coerceIn(0, original.height)
            val right = (region.right / scaleX).roundToInt().coerceIn(0, original.width)
            val bottom = (region.bottom / scaleY).roundToInt().coerceIn(0, original.height)
            if (right <= left || bottom <= top) null
            else region.copy(left = left, top = top, right = right, bottom = bottom)
        }
    }

    private data class OcrPass(
        val text: String,
        val regions: List<DetectedTextRegion>
    )

    private data class OcrCandidate(val source: Bitmap, val pass: OcrPass)
}
