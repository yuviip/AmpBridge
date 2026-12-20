package com.rotelbridge.diagnostics

internal enum class AccessibilityPermissionState {
    NOT_REGISTERED, DISABLED, WAITING, CONNECTED, UNKNOWN;

    companion object {
        fun classify(registered: Boolean?, enabled: Boolean?, connected: Boolean): AccessibilityPermissionState =
            when {
                registered == null || enabled == null -> UNKNOWN
                !registered -> NOT_REGISTERED
                !enabled -> DISABLED
                !connected -> WAITING
                else -> CONNECTED
            }
    }
}
