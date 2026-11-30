package com.tinoaixd.assistant

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

class FloatingMenuService : Service() {
    private lateinit var windowManager: WindowManager
    private var bubble: TextView? = null
    private var menu: LinearLayout? = null
    private lateinit var bubbleParams: WindowManager.LayoutParams
    private var menuParams: WindowManager.LayoutParams? = null

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showBubble()
    }

    private fun startAsForeground() {
        val channelId = "tino_floating_assistant"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Tino floating assistant", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification: Notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
                .setContentTitle("Tino AI Assistant aktif")
                .setContentText("Menu floating siap digunakan")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this).setContentTitle("Tino AI Assistant aktif")
                .setContentText("Menu floating siap digunakan")
                .setSmallIcon(android.R.drawable.ic_dialog_info).build()
        }
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1001, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1001, notification)
        }
    }

    private fun showBubble() {
        val view = TextView(this).apply {
            text = "TX"
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            background = rounded(0xFF8654E8.toInt(), 100)
            elevation = 12f
        }
        bubbleParams = WindowManager.LayoutParams(
            dp(56), dp(56), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = dp(18); y = dp(220) }
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    startX = bubbleParams.x; startY = bubbleParams.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    bubbleParams.x = startX + (event.rawX - downX).toInt()
                    bubbleParams.y = startY + (event.rawY - downY).toInt()
                    windowManager.updateViewLayout(view, bubbleParams)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val moved = kotlin.math.abs(event.rawX - downX) + kotlin.math.abs(event.rawY - downY) > dp(8)
                    if (!moved) toggleMenu()
                    true
                }
                else -> true
            }
        }
        bubble = view
        windowManager.addView(view, bubbleParams)
    }

    private fun toggleMenu() {
        if (menu != null) {
            removeMenu()
            return
        }
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(0xF21A1427.toInt(), 22)
            elevation = 16f
        }
        addMenuItem(panel, "TINO AI • MENU", null, true)
        listOf("AI WEB", "TRANSLATE", "RINGKAS", "AREA", "PETUNJUK").forEach { name ->
            addMenuItem(panel, name, action = { openTool(name) })
        }
        addMenuItem(panel, "MATIKAN FLOATING", action = { stopSelf() })
        val params = WindowManager.LayoutParams(
            dp(190), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (bubbleParams.x - dp(135)).coerceAtLeast(dp(8))
            y = (bubbleParams.y + dp(64)).coerceAtMost(resources.displayMetrics.heightPixels - dp(340))
        }
        menu = panel
        menuParams = params
        windowManager.addView(panel, params)
    }

    private fun addMenuItem(parent: LinearLayout, label: String, action: (() -> Unit)? = null, heading: Boolean = false) {
        val item = TextView(this).apply {
            text = label
            textSize = if (heading) 12f else 14f
            setTextColor(if (heading) 0xFFB995FF.toInt() else 0xFFFFFFFF.toInt())
            setPadding(dp(10), dp(12), dp(10), dp(12))
            if (action != null) {
                isClickable = true
                setOnClickListener { removeMenu(); action() }
            }
        }
        parent.addView(item, LinearLayout.LayoutParams(-1, -2))
    }

    private fun openTool(name: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName) ?: return
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        launch.putExtra("open_tool", name)
        startActivity(launch)
    }

    private fun removeMenu() {
        menu?.let { runCatching { windowManager.removeView(it) } }
        menu = null
        menuParams = null
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        removeMenu()
        bubble?.let { runCatching { windowManager.removeView(it) } }
        bubble = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
