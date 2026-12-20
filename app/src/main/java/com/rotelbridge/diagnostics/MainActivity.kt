package com.rotelbridge.diagnostics

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Button

class MainActivity : Activity() {
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private lateinit var history: TextView
    private val refresh = object : Runnable {
        override fun run() {
            history.text = DiagnosticEvents.snapshot().ifEmpty { "Waiting for volume events..." }
            handler.postDelayed(this, 500)
        }
    }
    override fun onStart() { super.onStart(); handler.post(refresh) }
    override fun onStop() { handler.removeCallbacks(refresh); super.onStop() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }
        layout.addView(TextView(this).apply {
            text = "Rotel Bridge Diagnostics\n\nEnable the diagnostic accessibility service, then test volume up, down and mute. Events are logged locally via ADB. No keys are blocked and no amplifier commands are sent. Disable the service after testing."
            textSize = 22f
        })
        layout.addView(Button(this).apply {
            text = "Open accessibility settings"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        layout.addView(Button(this).apply {
            text = "Clear events"
            setOnClickListener { DiagnosticEvents.clear() }
        })
        val ip = android.widget.EditText(this).apply {
            hint = "Rotel LAN IPv4 address"
            inputType = android.text.InputType.TYPE_CLASS_PHONE
            setSingleLine(true)
        }
        layout.addView(ip)
        val result = TextView(this)
        layout.addView(Button(this).apply {
            text = "Read Rotel volume (no changes)"
            setOnClickListener {
                val host = ip.text.toString()
                isEnabled = false
                result.text = "Connecting..."
                Thread {
                    val message = try { "Rotel response: " + RotelProbe.queryVolume(host) }
                    catch (e: Exception) { "Probe failed: " + (e.message ?: e.javaClass.simpleName) }
                    runOnUiThread {
                        if (!isDestroyed) { result.text = message; isEnabled = true }
                    }
                }.start()
            }
        })
        layout.addView(result)
        history = TextView(this).apply { textSize = 16f }
        layout.addView(android.widget.ScrollView(this).apply { addView(history) }, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(layout)
    }
}
