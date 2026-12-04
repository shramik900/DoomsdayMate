package com.doomsdaymate.nativeapp.overlay

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class DlsMateOverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var bubble: TextView? = null
    private var panel: LinearLayout? = null
    private var panelParams: WindowManager.LayoutParams? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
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
        runCatching { windowManager.addView(view, params(dp(58), dp(58)))
            getSharedPreferences("doomsdaymate_overlay", MODE_PRIVATE).edit().putBoolean("running", true).apply()
        }
            .onFailure { bubble = null; Toast.makeText(this, "Не удалось показать DLSMate", Toast.LENGTH_LONG).show(); stopSelf() }
    }

    private fun togglePanel() {
        if (panel != null) {
            runCatching { windowManager.removeView(panel) }
            panel = null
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
            text = "Помощник запущен. Распознавание игрового экрана подключим следующим этапом."
            textSize = 14f
            setTextColor(Color.DKGRAY)
            setPadding(0, dp(8), 0, dp(12))
        })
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
        panelParams = params(dp(260), WindowManager.LayoutParams.WRAP_CONTENT).apply {
            x = dp(12); y = dp(250)
        }
        runCatching { windowManager.addView(card, panelParams) }
            .onFailure { panel = null }
    }

    override fun onDestroy() {
        bubble?.let { runCatching { windowManager.removeView(it) } }
        panel?.let { runCatching { windowManager.removeView(it) } }
        bubble = null; panel = null
        getSharedPreferences("doomsdaymate_overlay", MODE_PRIVATE).edit().putBoolean("running", false).apply()
        super.onDestroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}