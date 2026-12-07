package com.example.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class GtFloatingOverlayService : Service() {

    companion object {
        private const val CHANNEL_ID = "gt50_xboost_overlay"
        private const val NOTIFICATION_ID = 5051
        private const val ACTION_STOP_OVERLAY = "com.example.action.STOP_XBOOST_OVERLAY"

        fun start(context: Context): Boolean {
            if (!Settings.canDrawOverlays(context)) return false
            val intent = Intent(context, GtFloatingOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            return true
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, GtFloatingOverlayService::class.java))
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var hudPrimaryText: TextView? = null
    private var hudStrategyText: TextView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        createFloatingHudView()
        SystemOverlayBridge.setOverlayRunning(true)

        serviceScope.launch {
            combine(
                SystemOverlayBridge.activeProfile,
                SystemOverlayBridge.latestTelemetry
            ) { profile, telemetry ->
                profile to telemetry
            }.collect { (profile, telemetry) ->
                val fps = telemetry?.liveFps ?: profile?.booster?.performanceMode?.fpsCap ?: 120
                val ping = telemetry?.measuredPingMs?.takeIf { it > 0 }?.let { "${it}ms" } ?: "--"
                val temp = telemetry?.cpuTempC?.let { "${it.toInt()}°C" } ?: "--"
                hudPrimaryText?.text = "XBOOST • $fps FPS • $ping • $temp"
                val strat = profile?.name ?: "GT Strategy"
                val l = profile?.leftTrigger?.mappedButton?.shortBadge ?: "L1"
                val r = profile?.rightTrigger?.mappedButton?.shortBadge ?: "R1"
                hudStrategyText?.text = "$strat  [L:$l | R:$r]  ↻"
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_OVERLAY) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun createFloatingHudView() {
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        val density = resources.displayMetrics.density
        val padH = (12 * density).toInt()
        val padV = (8 * density).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E60B111C"))
                cornerRadius = 18f * density
                setStroke((1.5f * density).toInt(), Color.parseColor("#FF00E5FF"))
            }
        }

        val textColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val primary = TextView(this).apply {
            text = "XBOOST • 120 FPS • --"
            setTextColor(Color.parseColor("#FF00E5FF"))
            textSize = 11.5f
            paint.isFakeBoldText = true
        }
        val strategy = TextView(this).apply {
            text = "Tap to switch strategy ↻"
            setTextColor(Color.parseColor("#FFE5EDF8"))
            textSize = 10.5f
        }
        hudPrimaryText = primary
        hudStrategyText = strategy
        textColumn.addView(primary)
        textColumn.addView(strategy)

        val closeBtn = TextView(this).apply {
            text = "  ✕"
            setTextColor(Color.parseColor("#FFFF6B4A"))
            textSize = 13f
            paint.isFakeBoldText = true
            setPadding((10 * density).toInt(), (4 * density).toInt(), (2 * density).toInt(), (4 * density).toInt())
            setOnClickListener { stopSelf() }
        }

        root.addView(textColumn)
        root.addView(closeBtn)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (24 * density).toInt()
            y = (72 * density).toInt()
        }

        var initialX = 0
        var initialY = 0
        var touchStartX = 0f
        var touchStartY = 0f
        var moved = false

        root.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchStartX = event.rawX
                    touchStartY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchStartX).toInt()
                    val dy = (event.rawY - touchStartY).toInt()
                    if (kotlin.math.abs(dx) > 6 || kotlin.math.abs(dy) > 6) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    runCatching { windowManager?.updateViewLayout(root, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        SystemOverlayBridge.onCycleStrategyRequested?.invoke()
                    }
                    true
                }
                else -> false
            }
        }

        overlayView = root
        runCatching { windowManager?.addView(root, params) }
            .onFailure { stopSelf() }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "GT50 XBOOST Floating HUD",
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, GtFloatingOverlayService::class.java).apply { action = ACTION_STOP_OVERLAY },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("GT50 XBOOST HUD Active")
            .setContentText("Floating FPS, Ping & L/R Strategy switcher running")
            .setContentIntent(openIntent)
            .addAction(0, "Stop HUD", stopIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        SystemOverlayBridge.setOverlayRunning(false)
        overlayView?.let { v ->
            runCatching { windowManager?.removeView(v) }
        }
        overlayView = null
        serviceScope.cancel()
        super.onDestroy()
    }
}
