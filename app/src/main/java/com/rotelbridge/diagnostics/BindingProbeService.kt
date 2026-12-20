package com.rotelbridge.diagnostics

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/** Binding-only diagnostic. No runtime, event inspection, or key filtering. */
class BindingProbeService : AccessibilityService() {
    companion object {
        @Volatile internal var connected = false
            private set
    }

    override fun onCreate() {
        super.onCreate()
        ServiceStartupTrace.record(this, "probe onCreate")
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        connected = true
        ServiceStartupTrace.record(this, "probe onServiceConnected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        connected = false
        ServiceStartupTrace.record(this, "probe onUnbind")
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        connected = false
        ServiceStartupTrace.record(this, "probe onDestroy")
        super.onDestroy()
    }
}
