package com.rotelbridge.diagnostics

import android.accessibilityservice.AccessibilityService
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.util.Log

class VolumeDiagnosticService : AccessibilityService() {
    private var registered = false
    private val screenReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context, intent: android.content.Intent) {
            if (intent.action == android.content.Intent.ACTION_SCREEN_ON ||
                intent.action == android.content.Intent.ACTION_SCREEN_OFF) {
                recordPowerSignal(intent.action ?: "unknown")
            }
        }
    }

    private fun recordPowerSignal(signal: String) {
        val pm = getSystemService(android.os.PowerManager::class.java)
        val message = "POWER_SIGNAL=$signal interactive=${pm?.isInteractive} elapsedMs=${android.os.SystemClock.elapsedRealtime()}"
        DiagnosticEvents.add(message)
        Log.i("RotelDiag", message)
    }

    override fun onDestroy() {
        if (registered) {
            unregisterReceiver(screenReceiver)
            registered = false
        }
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit
    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i("RotelDiag", "SERVICE_CONNECTED")
        DiagnosticEvents.add("SERVICE_CONNECTED")
        if (!registered) {
            val filter = android.content.IntentFilter().apply {
                addAction(android.content.Intent.ACTION_SCREEN_ON)
                addAction(android.content.Intent.ACTION_SCREEN_OFF)
            }
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                registerReceiver(screenReceiver, filter, android.content.Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(screenReceiver, filter)
            }
            registered = true
        }
        recordPowerSignal("SERVICE_BASELINE")
    }
    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode in setOf(KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_VOLUME_MUTE, KeyEvent.KEYCODE_MUTE, KeyEvent.KEYCODE_POWER, KeyEvent.KEYCODE_TV_POWER)) {
            DiagnosticEvents.add("key=${KeyEvent.keyCodeToString(event.keyCode)} action=${event.action} repeat=${event.repeatCount}")
            Log.i("RotelDiag", "key=${KeyEvent.keyCodeToString(event.keyCode)} action=${event.action} repeat=${event.repeatCount}")
        }
        return false
    }
}
