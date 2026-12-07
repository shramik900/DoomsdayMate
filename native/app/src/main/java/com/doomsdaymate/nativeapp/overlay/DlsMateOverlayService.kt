package com.doomsdaymate.nativeapp.overlay

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import androidx.core.content.ContextCompat
import com.doomsdaymate.nativeapp.capture.ScreenCaptureService

class DlsMateOverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var bubble: TextView? = null
    private var panel: LinearLayout? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var recognitionStateView: TextView? = null
    private var recognitionTextView: TextView? = null
    private var latestRecognitionState: String = "UNKNOWN"
    private var latestRecognizedText: String = ""
    private var latestButtonCandidates: String = ""
    private var latestColorCues: String = ""
    private var latestVisualEvidence: String = ""
    private var latestLayoutZones: String = ""
    private var latestScreenStateJson: String = ""
    private var receiverRegistered = false

    private val recognitionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != ScreenCaptureService.ACTION_OCR_RESULT) return
            intent.getStringExtra(ScreenCaptureService.EXTRA_SCREEN_STATE)?.let {
                latestRecognitionState = it
            }
            intent.getStringExtra(ScreenCaptureService.EXTRA_OCR_TEXT)?.let {
                latestRecognizedText = it
            }
            intent.getStringExtra(ScreenCaptureService.EXTRA_BUTTON_CANDIDATES)?.let {
                latestButtonCandidates = it
            }
            intent.getStringExtra(ScreenCaptureService.EXTRA_COLOR_CUES)?.let {
                latestColorCues = it
            }
            intent.getStringExtra(ScreenCaptureService.EXTRA_VISUAL_EVIDENCE)?.let {
                latestVisualEvidence = it
            }
            intent.getStringExtra(ScreenCaptureService.EXTRA_LAYOUT_ZONES)?.let {
                latestLayoutZones = it
            }
            intent.getStringExtra(ScreenCaptureService.EXTRA_SCREEN_STATE_JSON)?.let {
                latestScreenStateJson = it
            }
            refreshRecognitionViews()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        ContextCompat.registerReceiver(
            this,
            recognitionReceiver,
            IntentFilter(ScreenCaptureService.ACTION_OCR_RESULT),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiverRegistered = true
        showBubble()
    }

    private fun params(width: Int, height: Int): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            width, height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.END; x = 18; y = 180 }

    private fun showBubble() {
        if (bubble != null) return
        val view = TextView(this).apply {
            text = "🤖"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(25, 119, 235))
                setStroke(4, Color.rgb(255, 193, 7))
            }
            elevation = 12f
            setOnClickListener { togglePanel() }
            setOnTouchListener(object : View.OnTouchListener {
                private var downX = 0f
                private var downY = 0f
                private var startX = 0
                private var startY = 0
                private var moved = false
                override fun onTouch(v: View, event: MotionEvent): Boolean {
                    val lp = v.layoutParams as WindowManager.LayoutParams
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            downX = event.rawX; downY = event.rawY
                            startX = lp.x; startY = lp.y; moved = false
                            return true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val dx = (event.rawX - downX).toInt()
                            val dy = (event.rawY - downY).toInt()
                            if (kotlin.math.abs(dx) + kotlin.math.abs(dy) > 8) moved = true
                            lp.x = (startX - dx).coerceAtLeast(0)
                            lp.y = (startY + dy).coerceAtLeast(0)
                            windowManager.updateViewLayout(v, lp)
                            updateOverlayMask(v, "bubble")
                            return true
                        }
                        MotionEvent.ACTION_UP -> {
                            if (!moved) v.performClick()
                            return true
                        }
                    }
                    return false
                }
            })
        }
        bubble = view
        runCatching {
            windowManager.addView(view, params(dp(58), dp(58)))
            updateOverlayMask(view, "bubble")
            getSharedPreferences("doomsdaymate_overlay", MODE_PRIVATE).edit()
                .putBoolean("running", true).apply()
        }.onFailure {
            bubble = null
            Toast.makeText(this, "Не удалось показать DLSMate", Toast.LENGTH_LONG).show()
            stopSelf()
        }
    }

    private fun togglePanel() {
        if (panel != null) {
            runCatching { windowManager.removeView(panel) }
            clearOverlayMask("panel")
            panel = null
            recognitionStateView = null
            recognitionTextView = null
            return
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(18).toFloat()
                setStroke(dp(2), Color.rgb(35, 126, 238))
            }
            elevation = 16f
        }
        card.addView(TextView(this).apply {
            text = "DLSMate"
            textSize = 20f
            setTextColor(Color.rgb(20, 55, 100))
        })
        card.addView(TextView(this).apply {
            text = "Анализ игрового экрана"
            textSize = 13f
            setTextColor(Color.GRAY)
            setPadding(0, dp(8), 0, dp(3))
        })
        recognitionStateView = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.rgb(20, 105, 70))
            setPadding(0, dp(3), 0, dp(8))
        }
        card.addView(recognitionStateView)
        recognitionTextView = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.DKGRAY)
            maxLines = 6
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, 0, 0, dp(10))
        }
        card.addView(recognitionTextView)
        card.addView(TextView(this).apply {
            text = "Скрыть окно"
            textSize = 15f
            setTextColor(Color.rgb(20, 105, 220))
            setPadding(0, dp(8), 0, dp(4))
            setOnClickListener { togglePanel() }
        })
        card.addView(TextView(this).apply {
            text = "Остановить DLSMate"
            textSize = 15f
            setTextColor(Color.rgb(190, 45, 45))
            setPadding(0, dp(8), 0, dp(4))
            setOnClickListener { stopSelf() }
        })
        panel = card
        panelParams = params(dp(280), WindowManager.LayoutParams.WRAP_CONTENT).apply {
            x = dp(12); y = dp(250)
        }
        runCatching {
            windowManager.addView(card, panelParams)
            updateOverlayMask(card, "panel")
            refreshRecognitionViews()
        }.onFailure {
            panel = null
            recognitionStateView = null
            recognitionTextView = null
        }
    }

    private fun refreshRecognitionViews() {
        recognitionStateView?.text = when (latestRecognitionState) {
            "LOADING" -> "Состояние: похоже, идёт загрузка"
            "HOME_CANDIDATE" -> "Состояние: возможно, главный экран (предварительно)"
            "SHELTER_CANDIDATE" -> "Состояние: возможно, убежище / здания (предварительно)"
            "WORLD_MAP_CANDIDATE" -> "Состояние: возможно, карта мира (предварительно)"
            "HEROES_CANDIDATE" -> "Состояние: возможно, экран героев (предварительно)"
            "ALLIANCE_CANDIDATE" -> "Состояние: возможно, экран альянса (предварительно)"
            "RESEARCH_CANDIDATE" -> "Состояние: возможно, исследования (предварительно)"
            "EVENTS_CANDIDATE" -> "Состояние: возможно, события (предварительно)"
            "MYSTERIOUS_TRADER_CANDIDATE" -> "Состояние: найден экран Таинственного торговца (предварительно)"
            else -> "Состояние: экран пока не распознан"
        }
        val buttonSummary = latestButtonCandidates
            .split('\n')
            .filter { it.isNotBlank() }
            .take(5)
            .joinToString("\n") { row ->
                val parts = row.split('|')
                if (parts.size == 3) "Кнопка-кандидат: ${parts[0]} (x=${parts[1]}, y=${parts[2]})"
                else "Кандидат: $row"
            }
        val colorSummary = latestColorCues
            .split('\n')
            .filter { it.isNotBlank() }
            .take(4)
            .joinToString("\n") { row ->
                val parts = row.split('|')
                if (parts.size >= 6) {
                    "Цветовая область-кандидат: ${parts[0]} (x=${parts[1]}–${parts[3]}, y=${parts[2]}–${parts[4]}, уверенность ${parts[5]})"
                } else "Цветовой кандидат: $row"
            }
        val visualEvidenceSummary = latestVisualEvidence
            .split('\n')
            .filter { it.isNotBlank() }
            .take(4)
            .joinToString("\n") { row ->
                val parts = row.split('|')
                if (parts.size == 3) {
                    "Рядом с «${parts[0]}» обнаружен цвет: ${parts[1]} (близость ${parts[2]})"
                } else "Связанный визуальный признак: $row"
            }
        val layoutSummary = latestLayoutZones
            .split('\n')
            .filter { it.isNotBlank() }
            .take(5)
            .joinToString("\n") { row ->
                val parts = row.split('|', limit = 3)
                if (parts.size == 3) "Зона: ${parts[0]} — ${parts[1]} эл. (${parts[2]})"
                else "Зона интерфейса: $row"
            }
        val textSummary = if (latestRecognizedText.isBlank()) {
            "Ожидаю текст с экрана. Включите захват экрана в основном приложении."
        } else {
            "Распознанный текст:\n" + latestRecognizedText.take(500)
        }
        val detectedIconSummary = runCatching {
            val root = JSONObject(latestScreenStateJson)
            val icons = root.optJSONArray("icons")
            if (icons == null || icons.length() == 0) "YOLO: модель не установлена или значки не найдены."
            else buildString {
                append("Игровые значки:\\n")
                for (index in 0 until minOf(icons.length(), 6)) {
                    val icon = icons.getJSONObject(index)
                    val bounds = icon.getJSONObject("bounds")
                    append("${icon.optString("label")} — ${(icon.optDouble("confidence") * 100).toInt()}%, ")
                    append("x=${bounds.optInt("left")}–${bounds.optInt("right")}, ")
                    append("y=${bounds.optInt("top")}–${bounds.optInt("bottom")}\\n")
                }
                append(if (root.optBoolean("stable")) "Состояние подтверждено двумя кадрами." else "Ожидаю подтверждения следующего кадра.")
            }
        }.getOrDefault("Ожидаю объединённое состояние экрана.")

        recognitionTextView?.text = listOf(
            textSummary,
            detectedIconSummary,
            buttonSummary,
            colorSummary,
            visualEvidenceSummary,
            layoutSummary,
            "Зоны показывают расположение найденных надписей, не смысл и не разрешение на нажатие."
        ).filter { it.isNotBlank() }
            .joinToString("\n\n")
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            runCatching { unregisterReceiver(recognitionReceiver) }
            receiverRegistered = false
        }
        bubble?.let { runCatching { windowManager.removeView(it) } }
        panel?.let { runCatching { windowManager.removeView(it) } }
        bubble = null
        panel = null
        clearOverlayMask("bubble")
        clearOverlayMask("panel")
        recognitionStateView = null
        recognitionTextView = null
        getSharedPreferences("doomsdaymate_overlay", MODE_PRIVATE).edit()
            .putBoolean("running", false).apply()
        super.onDestroy()
    }

    private fun updateOverlayMask(view: View, key: String) {
        view.post {
            val location = IntArray(2)
            view.getLocationOnScreen(location)
            getSharedPreferences("doomsdaymate_overlay_mask", MODE_PRIVATE).edit()
                .putInt("${key}_left", location[0])
                .putInt("${key}_top", location[1])
                .putInt("${key}_right", location[0] + view.width)
                .putInt("${key}_bottom", location[1] + view.height)
                .apply()
        }
    }

    private fun clearOverlayMask(key: String) {
        getSharedPreferences("doomsdaymate_overlay_mask", MODE_PRIVATE).edit()
            .remove("${key}_left").remove("${key}_top")
            .remove("${key}_right").remove("${key}_bottom").apply()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
