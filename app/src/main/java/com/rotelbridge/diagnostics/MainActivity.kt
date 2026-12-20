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
            val inset = (24 * resources.displayMetrics.density).toInt()
            setPadding(inset, inset, inset, inset)
        }
        layout.addView(TextView(this).apply {
            text = "Rotel Volume Bridge — Diagnostics"
            textSize = 22f
        })
        layout.addView(TextView(this).apply {
            text = "READ-ONLY MODE — Live control locked until device acceptance. Optical audio is unchanged."
            textSize = 16f
        })
        val preferences = getSharedPreferences("diagnostic_settings", MODE_PRIVATE)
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
            setText(preferences.getString("rotel_ipv4", ""))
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
                    val message = try {
                        val response = RotelProbe.queryVolume(host)
                        "Rotel response: " + response
                    }
                    catch (e: Exception) { "Probe failed: " + (e.message ?: e.javaClass.simpleName) }
                    runOnUiThread {
                        if (!isDestroyed) {
                            if (message.startsWith("Rotel response: ") && ip.text.toString() == host) {
                                preferences.edit().putString("rotel_ipv4", host.trim()).apply()
                            }
                            result.text = message; isEnabled = true
                        }
                    }
                }.start()
            }
        })
        layout.addView(result)
        layout.addView(Button(this).apply {
            text = "Forget saved address"
            setOnClickListener {
                preferences.edit().remove("rotel_ipv4").apply()
                ip.setText("")
                result.text = "Saved address cleared"
            }
        })
        history = TextView(this).apply { textSize = 16f }
        layout.addView(history)
        setContentView(android.widget.ScrollView(this).apply { addView(layout) })
    }
}
