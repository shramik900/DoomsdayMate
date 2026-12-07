package com.doomsdaymate.nativeapp.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.util.Log
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * YOLOv8/YOLO11 TFLite adapter for single-output detection models.
 *
 * Expected model: float32 RGB input [1,640,640,3], output [1,4+classes,N]
 * or [1,N,4+classes]. Put a model trained on Doomsday icons at
 * assets/models/dls_icons_yolo.tflite and matching labels in
 * assets/models/dls_icons_labels.txt. Without those files the detector
 * remains safely disabled; it never invents icon classes.
 */
class YoloIconDetector(context: Context) : Closeable {
    companion object {
        private const val TAG = "DlsMateYOLO"
        private const val MODEL = "models/dls_icons_yolo.tflite"
        private const val LABELS = "models/dls_icons_labels.txt"
        private const val INPUT_SIZE = 640
        private const val CONFIDENCE_THRESHOLD = 0.35f
        private const val IOU_THRESHOLD = 0.45f
    }

    private val labels: List<String>
    private val interpreter: Interpreter?

    init {
        labels = runCatching {
            context.assets.open(LABELS).bufferedReader().useLines { lines ->
                lines.map { it.trim() }.filter { it.isNotEmpty() }.toList()
            }
        }.getOrDefault(emptyList())
        interpreter = runCatching {
            val model = context.assets.open(MODEL).use { input ->
                val bytes = input.readBytes()
                ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()).apply {
                    put(bytes)
                    rewind()
                }
            }
            Interpreter(model, Interpreter.Options().setNumThreads(2))
        }.onFailure { Log.i(TAG, "YOLO model not installed yet: ${it.message}") }
            .getOrNull()
    }

    val isReady: Boolean get() = interpreter != null && labels.isNotEmpty()

    @Synchronized
    fun detect(bitmap: Bitmap): List<ScreenIcon> {
        val model = interpreter ?: return emptyList()
        if (labels.isEmpty() || bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return emptyList()
        return runCatching {
            val inputTensor = model.getInputTensor(0)
            require(inputTensor.dataType() == DataType.FLOAT32) {
                "YOLO input must be float32, got ${inputTensor.dataType()}"
            }
            require(inputTensor.shape().contentEquals(intArrayOf(1, INPUT_SIZE, INPUT_SIZE, 3))) {
                "Unsupported YOLO input shape: ${inputTensor.shape().contentToString()}"
            }
            val outputTensor = model.getOutputTensor(0)
            require(outputTensor.dataType() == DataType.FLOAT32) {
                "YOLO output must be float32, got ${outputTensor.dataType()}"
            }

            // Match Ultralytics' aspect-preserving letterbox preprocessing (RGB, pad=114).
            val scale = min(
                INPUT_SIZE.toFloat() / bitmap.width,
                INPUT_SIZE.toFloat() / bitmap.height
            )
            val resizedWidth = (bitmap.width * scale).roundToInt().coerceIn(1, INPUT_SIZE)
            val resizedHeight = (bitmap.height * scale).roundToInt().coerceIn(1, INPUT_SIZE)
            val padLeft = (INPUT_SIZE - resizedWidth) / 2
            val padTop = (INPUT_SIZE - resizedHeight) / 2
            val letterboxed = Bitmap.createBitmap(INPUT_SIZE, INPUT_SIZE, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(letterboxed)
            canvas.drawColor(Color.rgb(114, 114, 114))
            canvas.drawBitmap(
                bitmap,
                null,
                Rect(padLeft, padTop, padLeft + resizedWidth, padTop + resizedHeight),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )

            try {
                val input = ByteBuffer.allocateDirect(1 * INPUT_SIZE * INPUT_SIZE * 3 * 4)
                    .order(ByteOrder.nativeOrder())
                val pixels = IntArray(INPUT_SIZE * INPUT_SIZE)
                letterboxed.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)
                pixels.forEach { pixel ->
                    input.putFloat(((pixel shr 16) and 0xff) / 255f)
                    input.putFloat(((pixel shr 8) and 0xff) / 255f)
                    input.putFloat((pixel and 0xff) / 255f)
                }
                input.rewind()

                val shape = outputTensor.shape()
                require(shape.size == 3 && shape[0] == 1) {
                    "Unsupported YOLO output shape: ${shape.contentToString()}"
                }
                val output = Array(1) { Array(shape[1]) { FloatArray(shape[2]) } }
                model.run(input, output)
                decode(
                    output[0], shape[1], shape[2], bitmap.width, bitmap.height,
                    scale, padLeft, padTop
                )
            } finally {
                letterboxed.recycle()
            }
        }.onFailure { Log.e(TAG, "YOLO inference failed", it) }.getOrDefault(emptyList())
    }

    private fun decode(
        tensor: Array<FloatArray>,
        dimA: Int,
        dimB: Int,
        frameWidth: Int,
        frameHeight: Int,
        scale: Float,
        padLeft: Int,
        padTop: Int
    ): List<ScreenIcon> {
        val channelsFirst = dimA == labels.size + 4
        val attributes = if (channelsFirst) dimA else dimB
        val candidates = if (channelsFirst) dimB else dimA
        if (attributes < 5 || attributes != labels.size + 4) {
            Log.w(TAG, "YOLO labels/output mismatch: attributes=$attributes labels=${labels.size}")
            return emptyList()
        }
        fun value(candidate: Int, attribute: Int): Float =
            if (channelsFirst) tensor[attribute][candidate] else tensor[candidate][attribute]

        val detections = ArrayList<Detection>()
        for (i in 0 until candidates) {
            val cx = value(i, 0)
            val cy = value(i, 1)
            val w = value(i, 2)
            val h = value(i, 3)
            var bestClass = -1
            var bestScore = 0f
            for (classIndex in labels.indices) {
                val score = value(i, classIndex + 4)
                if (score > bestScore) { bestScore = score; bestClass = classIndex }
            }
            if (bestClass < 0 || bestScore < CONFIDENCE_THRESHOLD) continue
            val left = (((cx - w / 2f) - padLeft) / scale).toInt().coerceIn(0, frameWidth - 1)
            val top = (((cy - h / 2f) - padTop) / scale).toInt().coerceIn(0, frameHeight - 1)
            val right = (((cx + w / 2f) - padLeft) / scale).toInt().coerceIn(left + 1, frameWidth)
            val bottom = (((cy + h / 2f) - padTop) / scale).toInt().coerceIn(top + 1, frameHeight)
            detections += Detection(labels[bestClass], bestScore, ScreenRect(left, top, right, bottom))
        }
        return detections.groupBy { it.label }.values.flatMap { group ->
            val kept = mutableListOf<Detection>()
            group.sortedByDescending { it.confidence }.forEach { candidate ->
                if (kept.none { iou(it.rect, candidate.rect) > IOU_THRESHOLD }) kept += candidate
            }
            kept
        }.map { ScreenIcon(it.label, it.rect, it.confidence) }
    }

    private fun iou(a: ScreenRect, b: ScreenRect): Float {
        val iw = max(0, min(a.right, b.right) - max(a.left, b.left))
        val ih = max(0, min(a.bottom, b.bottom) - max(a.top, b.top))
        val intersection = iw.toFloat() * ih
        val union = a.width.toFloat() * a.height + b.width.toFloat() * b.height - intersection
        return if (union <= 0f) 0f else intersection / union
    }

    private data class Detection(val label: String, val confidence: Float, val rect: ScreenRect)

    override fun close() { interpreter?.close() }
}
