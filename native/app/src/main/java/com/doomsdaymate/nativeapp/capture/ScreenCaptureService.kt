package com.doomsdaymate.nativeapp.capture

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import com.doomsdaymate.nativeapp.vision.ScreenAnalyzer
import com.doomsdaymate.nativeapp.vision.ColorCueDetector
import com.doomsdaymate.nativeapp.vision.GameScreenClassifier
import com.doomsdaymate.nativeapp.vision.ScreenStateAggregator
import com.doomsdaymate.nativeapp.vision.DetectedTextRegion
import com.doomsdaymate.nativeapp.vision.ScreenIcon
import com.doomsdaymate.nativeapp.vision.VisualScreenStabilityGate
import com.doomsdaymate.nativeapp.vision.GameVisualScreenClassifier
import com.google.gson.Gson
import java.util.concurrent.atomic.AtomicBoolean

class ScreenCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var worker: HandlerThread? = null
    private var handler: Handler? = null
    private val analyzing = AtomicBoolean(false)
    private var lastPublishedText: String? = null
    private var candidateState = GameScreenClassifier.State.UNKNOWN
    private var candidateStateCount = 0
    private var publishedState = GameScreenClassifier.State.UNKNOWN
    private var lastFrameStartedAt = 0L
    private val screenStateAggregator = ScreenStateAggregator()
    private val visualScreenStabilityGate = VisualScreenStabilityGate(requiredFrames = 2)
    private val gson = Gson()

    // Target 2.5 analyzed frames/second; back-pressure still allows only one frame in flight.
    private val minimumFrameIntervalMs = 400L

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = createNotification()
        ServiceCompat.startForeground(
            this, NOTIFICATION_ID, notification,
            if (Build.VERSION.SDK_INT >= 29) android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION else 0
        )

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: 0
        val data = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }
        if (resultCode == 0 || data == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        return try {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = manager.getMediaProjection(resultCode, data)
            projection?.registerCallback(projectionCallback, Handler(mainLooper))
            startCapture()
            START_NOT_STICKY
        } catch (error: Exception) {
            Log.e(TAG, "Could not start screen capture", error)
            stopSelf()
            START_NOT_STICKY
        }
    }

    private fun startCapture() {
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi
        worker = HandlerThread("DoomsdayScreenCapture").also { it.start() }
        handler = Handler(worker!!.looper)
        reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        reader?.setOnImageAvailableListener({ source ->
            val image = source.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                if (analyzing.compareAndSet(false, true)) {
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastFrameStartedAt < minimumFrameIntervalMs) {
                        analyzing.set(false)
                        return@setOnImageAvailableListener
                    }
                    lastFrameStartedAt = now
                    val plane = image.planes[0]
                    val pixelStride = plane.pixelStride
                    val rowPadding = plane.rowStride - pixelStride * image.width
                    val padded = Bitmap.createBitmap(
                        image.width + rowPadding / pixelStride,
                        image.height,
                        Bitmap.Config.ARGB_8888
                    )
                    padded.copyPixelsFromBuffer(plane.buffer)
                    val frame = Bitmap.createBitmap(padded, 0, 0, image.width, image.height)
                    padded.recycle()
                    OverlayMasker.apply(this, frame)
                    var detectedButtons = emptyList<com.doomsdaymate.nativeapp.vision.ButtonCandidate>()
                    val frameLock = Any()
                    var frameRegions: List<DetectedTextRegion> = emptyList()
                    var frameIcons: List<ScreenIcon> = emptyList()
                    var ocrDone = false
                    var iconsDone = false
                    var statePublished = false
                    fun publishScreenStateIfReady() {
                        val ready = synchronized(frameLock) {
                            if (ocrDone && iconsDone && !statePublished) {
                                statePublished = true
                                true
                            } else false
                        }
                        if (!ready) return
                        val state = screenStateAggregator.aggregate(
                            timestampMs = SystemClock.elapsedRealtime(),
                            width = frame.width,
                            height = frame.height,
                            textRegions = frameRegions,
                            iconDetections = frameIcons
                        )
                        val detectorReady = ScreenAnalyzer.isYoloModelReady()
                        val visualResult = if (detectorReady) {
                            visualScreenStabilityGate.update(state.icons, state.stable)
                        } else {
                            visualScreenStabilityGate.reset()
                            GameVisualScreenClassifier.Result(
                                GameVisualScreenClassifier.Screen.UNKNOWN,
                                0f,
                                emptySet()
                            )
                        }
                        val publishedState = state.copy(
                            visualScreen = visualResult.screen.name,
                            visualConfidence = visualResult.confidence,
                            visualSignals = visualResult.matchedSignals.sorted(),
                            visualDetectionAvailable = detectorReady
                        )
                        sendBroadcast(
                            Intent(ACTION_OCR_RESULT).setPackage(packageName)
                                .putExtra(EXTRA_SCREEN_STATE_JSON, gson.toJson(publishedState))
                        )
                        analyzing.set(false)
                    }
                    ScreenAnalyzer.analyze(
                        context = this,
                        bitmap = frame,
                        onText = { recognized ->
                            val normalized = recognized.trim()
                            if (normalized.isNotEmpty()) {
                                val detected = GameScreenClassifier.classify(normalized)
                                if (detected == candidateState) {
                                    candidateStateCount += 1
                                } else {
                                    candidateState = detected
                                    candidateStateCount = 1
                                }
                                if (candidateStateCount >= 2 && detected != publishedState) {
                                    publishedState = detected
                                    sendBroadcast(
                                        Intent(ACTION_OCR_RESULT)
                                            .setPackage(packageName)
                                            .putExtra(EXTRA_SCREEN_STATE, detected.name)
                                    )
                                }
                                if (normalized != lastPublishedText) {
                                    lastPublishedText = normalized
                                    sendBroadcast(
                                        Intent(ACTION_OCR_RESULT)
                                            .setPackage(packageName)
                                            .putExtra(EXTRA_OCR_TEXT, normalized)
                                    )
                                }
                            }
                        },
                        onRegions = { regions ->
                            synchronized(frameLock) { frameRegions = regions }
                            val candidates = com.doomsdaymate.nativeapp.vision.ButtonCandidateDetector.detect(
                                regions, frame.width, frame.height
                            )
                            detectedButtons = candidates
                            val encoded = candidates.joinToString("\n") {
                                "${it.label}|${it.centerX}|${it.centerY}"
                            }
                            sendBroadcast(
                                Intent(ACTION_OCR_RESULT)
                                    .setPackage(packageName)
                                    .putExtra(EXTRA_BUTTON_CANDIDATES, encoded)
                            )
                        },
                        onIcons = { icons ->
                            synchronized(frameLock) { frameIcons = icons; iconsDone = true }
                            publishScreenStateIfReady()
                        },
                        onColorCues = { cues ->
                            val encoded = cues.joinToString("\n") {
                                "${it.kind.label}|${it.left}|${it.top}|${it.right}|${it.bottom}|${"%.2f".format(java.util.Locale.US, it.confidence)}"
                            }
                            sendBroadcast(
                                Intent(ACTION_OCR_RESULT)
                                    .setPackage(packageName)
                                    .putExtra(EXTRA_COLOR_CUES, encoded)
                            )
                            val associations = com.doomsdaymate.nativeapp.vision.VisualEvidenceFusion
                                .associate(detectedButtons, cues)
                            val layout = com.doomsdaymate.nativeapp.vision.ScreenLayoutAnalyzer
                                .summarize(detectedButtons, frame.width, frame.height)
                            val layoutText = layout.joinToString("\n") { summary ->
                                "${summary.zone.label}|${summary.count}|${summary.labels.joinToString(", ")}"
                            }
                            sendBroadcast(
                                Intent(ACTION_OCR_RESULT)
                                    .setPackage(packageName)
                                    .putExtra(EXTRA_LAYOUT_ZONES, layoutText)
                            )
                            val evidence = associations.joinToString("\n") {
                                "${it.label}|${it.colorKind.label}|${"%.2f".format(java.util.Locale.US, it.proximity)}"
                            }
                            sendBroadcast(
                                Intent(ACTION_OCR_RESULT)
                                    .setPackage(packageName)
                                    .putExtra(EXTRA_VISUAL_EVIDENCE, evidence)
                            )
                        },
                        onFinished = {
                            synchronized(frameLock) { ocrDone = true }
                            publishScreenStateIfReady()
                        }
                    )
                }
            } catch (error: Exception) {
                analyzing.set(false)
                Log.e(TAG, "Frame processing failed", error)
            } finally {
                image.close()
            }
        }, handler)
        display = projection?.createVirtualDisplay(
            "DoomsdayMateCapture", width, height, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader?.surface, null, handler
        )
    }

    override fun onDestroy() {
        visualScreenStabilityGate.reset()
        display?.release()
        reader?.close()
        projection?.unregisterCallback(projectionCallback)
        projection?.stop()
        worker?.quitSafely()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Захват экрана", NotificationManager.IMPORTANCE_LOW)
            )
        }
        return if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }.setContentTitle("DoomsdayMate")
            .setContentText("Распознавание экрана включено")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val TAG = "DoomsdayCapture"
        private const val CHANNEL_ID = "doomsday_capture"
        private const val NOTIFICATION_ID = 4101
        const val EXTRA_RESULT_CODE = "projection_result_code"
        const val EXTRA_RESULT_DATA = "projection_result_data"
        const val ACTION_OCR_RESULT = "com.doomsdaymate.nativeapp.OCR_RESULT"
        const val EXTRA_OCR_TEXT = "recognized_text"
        const val EXTRA_SCREEN_STATE = "screen_state"
        const val EXTRA_BUTTON_CANDIDATES = "button_candidates"
        const val EXTRA_COLOR_CUES = "color_cues"
        const val EXTRA_VISUAL_EVIDENCE = "visual_evidence"
        const val EXTRA_LAYOUT_ZONES = "layout_zones"
        const val EXTRA_SCREEN_STATE_JSON = "screen_state_json"
    }
}
