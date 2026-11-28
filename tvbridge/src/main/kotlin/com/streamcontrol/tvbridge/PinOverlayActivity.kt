package com.streamcontrol.tvbridge

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

class PinOverlayActivity : Activity() {

    private var pinTextView: TextView? = null
    private var statusTextView: TextView? = null

    private val closeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Ensure background TV bridge service is running
        val svcIntent = Intent(this, TvBridgeService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(svcIntent)
        } else {
            startService(svcIntent)
        }

        val pin = intent?.getStringExtra("pin")

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.argb(190, 12, 14, 18))
        }

        val cardBg = GradientDrawable().apply {
            setColor(Color.parseColor("#1A1C20"))
            cornerRadius = 36f
            setStroke(3, Color.parseColor("#8AB4F8"))
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = cardBg
            setPadding(72, 56, 72, 56)
        }

        val title = TextView(this).apply {
            text = "StreamControl TV Pairing"
            textSize = 26f
            setTextColor(Color.parseColor("#E2E2E8"))
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = if (pin != null) {
                "Enter this 6-digit PIN on your phone to pair with Bedroom TV:"
            } else {
                "StreamControl TV Bridge is active on port 9876.\nTap 'Pair' in the StreamControl phone app to link."
            }
            textSize = 16f
            setTextColor(Color.parseColor("#C3C6D1"))
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 28)
        }
        statusTextView = subtitle

        val pinView = TextView(this).apply {
            text = pin?.chunked(1)?.joinToString(" ") ?: "READY"
            textSize = 46f
            setTextColor(Color.parseColor("#B5CFFF"))
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setPadding(24, 12, 24, 12)
        }
        pinTextView = pinView

        val hint = TextView(this).apply {
            text = "Press BACK on remote to dismiss"
            textSize = 13f
            setTextColor(Color.parseColor("#8D919B"))
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 0)
        }

        card.addView(title)
        card.addView(subtitle)
        card.addView(pinView)
        card.addView(hint)
        root.addView(
            card,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        setContentView(root)

        val filter = IntentFilter(ACTION_CLOSE_PIN)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(closeReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(closeReceiver, filter)
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        val pin = intent?.getStringExtra("pin")
        if (pin != null) {
            statusTextView?.text = "Enter this 6-digit PIN on your phone to pair with Bedroom TV:"
            pinTextView?.text = pin.chunked(1).joinToString(" ")
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(closeReceiver) }
        super.onDestroy()
    }

    companion object {
        const val ACTION_CLOSE_PIN = "com.streamcontrol.tvbridge.CLOSE_PIN"
    }
}
