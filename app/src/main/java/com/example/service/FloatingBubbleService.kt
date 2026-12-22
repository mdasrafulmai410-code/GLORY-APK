package com.example.service

import android.annotation.SuppressLint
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
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

enum class FloatingAction {
    START,
    STOP,
    RESTART,
}

object FloatingControlBus {
    private val _running = MutableStateFlow(false)
    val isOverlayRunning = _running.asStateFlow()

    private val _statusLabel = MutableStateFlow("IDLE")
    val statusLabel = _statusLabel.asStateFlow()

    private val _actions = MutableSharedFlow<FloatingAction>(extraBufferCapacity = 8)
    val actions = _actions.asSharedFlow()

    fun setOverlayRunning(running: Boolean) {
        _running.value = running
    }

    fun updateStatus(label: String) {
        _statusLabel.value = label
    }

    fun emitAction(action: FloatingAction) {
        _actions.tryEmit(action)
    }
}

class FloatingBubbleService : Service() {

    private var windowManager: WindowManager? = null
    private var rootView: View? = null
    private var expandedPanel: LinearLayout? = null
    private var statusTextView: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isExpanded = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundSafe()
        FloatingControlBus.setOverlayRunning(true)
        setupOverlay()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.getStringExtra(EXTRA_STATUS)?.let { status ->
            FloatingControlBus.updateStatus(status)
            statusTextView?.text = "STATUS: $status"
        }
        return START_STICKY
    }

    private fun startForegroundSafe() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Foysal Glory Floating Control",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Keeps the floating quick-control bubble active while using other apps."
            }
            manager.createNotificationChannel(channel)
        }

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Foysal Glory Floating Mode")
            .setContentText("Tap floating bubble to control START / STOP / RESTART.")
            .setContentIntent(pi)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    @SuppressLint("ClickableViewAccessibility")
    private fun setupOverlay() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(16)
            y = dp(180)
        }
        layoutParams = params

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        // Draggable neon bubble
        val bubble = TextView(this).apply {
            text = "FY"
            textSize = 15f
            typeface = Typeface.MONOSPACE
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor("#00D4FF"))
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#EE070D14"))
                setStroke(dp(2), Color.parseColor("#00E59B"))
            }
            layoutParams = LinearLayout.LayoutParams(dp(56), dp(56))
            elevation = dp(8).toFloat()
            contentDescription = "Foysal Glory floating bubble"
        }

        // Expandable mini control panel
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(Color.parseColor("#F0080E16"))
                setStroke(dp(1), Color.parseColor("#00D4FF"))
            }
            layoutParams = LinearLayout.LayoutParams(dp(190), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                leftMargin = dp(8)
            }
        }

        val title = TextView(this).apply {
            text = "FOYSAL GLORY"
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor("#00D4FF"))
        }
        val status = TextView(this).apply {
            text = "STATUS: ${FloatingControlBus.statusLabel.value}"
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.parseColor("#00E59B"))
            setPadding(0, dp(2), 0, dp(8))
        }
        statusTextView = status

        fun miniBtn(label: String, bgHex: String, strokeHex: String, onClick: () -> Unit): Button {
            return Button(this).apply {
                text = label
                textSize = 10f
                isAllCaps = true
                typeface = Typeface.MONOSPACE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(dp(6), dp(4), dp(6), dp(4))
                minimumHeight = dp(38)
                background = GradientDrawable().apply {
                    cornerRadius = dp(8).toFloat()
                    setColor(Color.parseColor(bgHex))
                    setStroke(dp(1), Color.parseColor(strokeHex))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(38),
                ).apply { topMargin = dp(5) }
                setOnClickListener { onClick() }
            }
        }

        panel.addView(title)
        panel.addView(status)
        panel.addView(
            miniBtn("▶ START", "#07211A", "#00E59B") {
                FloatingControlBus.emitAction(FloatingAction.START)
                status.text = "STATUS: ACTIVE"
            },
        )
        panel.addView(
            miniBtn("■ STOP", "#180C12", "#E05263") {
                FloatingControlBus.emitAction(FloatingAction.STOP)
                status.text = "STATUS: IDLE"
            },
        )
        panel.addView(
            miniBtn("↻ RESTART", "#071D26", "#00D4FF") {
                FloatingControlBus.emitAction(FloatingAction.RESTART)
                status.text = "STATUS: SYNCING"
            },
        )

        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(6) }
        }
        val openAppBtn = Button(this).apply {
            text = "OPEN"
            textSize = 9.5f
            setTextColor(Color.parseColor("#00D4FF"))
            background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(Color.parseColor("#0B121B"))
                setStroke(dp(1), Color.parseColor("#162433"))
            }
            layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f).apply { rightMargin = dp(4) }
            setOnClickListener {
                val i = Intent(this@FloatingBubbleService, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                startActivity(i)
            }
        }
        val closeBtn = Button(this).apply {
            text = "CLOSE"
            textSize = 9.5f
            setTextColor(Color.parseColor("#E05263"))
            background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(Color.parseColor("#180C12"))
                setStroke(dp(1), Color.parseColor("#6B2D38"))
            }
            layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f).apply { leftMargin = dp(4) }
            setOnClickListener { stopSelf() }
        }
        bottomRow.addView(openAppBtn)
        bottomRow.addView(closeBtn)
        panel.addView(bottomRow)

        expandedPanel = panel
        container.addView(bubble)
        container.addView(panel)
        rootView = container

        var initX = 0
        var initY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        bubble.setOnTouchListener { _, event ->
            val lp = layoutParams ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = lp.x
                    initY = lp.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    lp.x = initX + dx
                    lp.y = initY + dy
                    windowManager?.updateViewLayout(container, lp)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        isExpanded = !isExpanded
                        expandedPanel?.visibility = if (isExpanded) View.VISIBLE else View.GONE
                        statusTextView?.text = "STATUS: ${FloatingControlBus.statusLabel.value}"
                    }
                    true
                }
                else -> false
            }
        }

        windowManager?.addView(container, params)
    }

    override fun onDestroy() {
        FloatingControlBus.setOverlayRunning(false)
        rootView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
            }
        }
        rootView = null
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "foysal_glory_floating_channel"
        private const val NOTIF_ID = 4207
        const val EXTRA_STATUS = "extra_status"

        fun start(context: Context, status: String = "IDLE") {
            val intent = Intent(context, FloatingBubbleService::class.java).apply {
                putExtra(EXTRA_STATUS, status)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingBubbleService::class.java))
        }
    }
}
