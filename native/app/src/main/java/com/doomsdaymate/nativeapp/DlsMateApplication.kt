package com.doomsdaymate.nativeapp

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.doomsdaymate.nativeapp.capture.ScreenCaptureService
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.embedding.engine.FlutterEngineCache
import io.flutter.embedding.engine.dart.DartExecutor
import io.flutter.plugin.common.EventChannel
import io.flutter.plugins.GeneratedPluginRegistrant
import androidx.core.content.ContextCompat

/**
 * Owns the cached Flutter engine and forwards the native screen-state stream.
 * The capture service remains the single source of truth for OCR and detections.
 */
class DlsMateApplication : Application() {
    companion object {
        const val FLUTTER_ENGINE_ID = "dlsmate_flutter_engine"
        private const val SCREEN_STATE_CHANNEL = "doomsdaymate/screen_state"
    }

    private val gson = Gson()
    private var eventSink: EventChannel.EventSink? = null
    private var latestScreenState: Map<String, Any?>? = null

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != ScreenCaptureService.ACTION_OCR_RESULT) return
            val json = intent.getStringExtra(ScreenCaptureService.EXTRA_SCREEN_STATE_JSON) ?: return
            val state = runCatching {
                gson.fromJson<Map<String, Any?>>(
                    json,
                    object : TypeToken<Map<String, Any?>>() {}.type
                )
            }.onFailure {
                android.util.Log.e("DlsMateFlutter", "Invalid native screen-state payload", it)
            }.getOrNull() ?: return

            latestScreenState = state
            eventSink?.success(state)
        }
    }

    override fun onCreate() {
        super.onCreate()

        val engine = FlutterEngine(this)
        GeneratedPluginRegistrant.registerWith(engine)

        EventChannel(engine.dartExecutor.binaryMessenger, SCREEN_STATE_CHANNEL)
            .setStreamHandler(object : EventChannel.StreamHandler {
                override fun onListen(arguments: Any?, events: EventChannel.EventSink) {
                    eventSink = events
                    latestScreenState?.let(events::success)
                }

                override fun onCancel(arguments: Any?) {
                    eventSink = null
                }
            })

        FlutterEngineCache.getInstance().put(FLUTTER_ENGINE_ID, engine)
        ContextCompat.registerReceiver(
            this,
            screenStateReceiver,
            IntentFilter(ScreenCaptureService.ACTION_OCR_RESULT),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        engine.dartExecutor.executeDartEntrypoint(DartExecutor.DartEntrypoint.createDefault())
    }
}
