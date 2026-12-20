package com.rotelbridge.diagnostics

import android.content.Context
import android.accessibilityservice.AccessibilityServiceInfo
import android.view.accessibility.AccessibilityManager

internal object AccessibilityPermissionSnapshot {
    fun read(context: Context): AccessibilityPermissionState {
        return try {
            val manager = context.getSystemService(AccessibilityManager::class.java)
            fun matches(info: AccessibilityServiceInfo): Boolean {
                val service = info.resolveInfo.serviceInfo
                return service.packageName == context.packageName &&
                    service.name == VolumeDiagnosticService::class.java.name
            }
            AccessibilityPermissionState.classify(
                manager?.installedAccessibilityServiceList?.any(::matches),
                manager?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)?.any(::matches),
                SetupKeyCapture.connected)
        } catch (_: Exception) { AccessibilityPermissionState.UNKNOWN }
    }

    fun label(state: AccessibilityPermissionState): Int = when (state) {
        AccessibilityPermissionState.NOT_REGISTERED -> R.string.permission_state_not_registered
        AccessibilityPermissionState.DISABLED -> R.string.permission_state_disabled
        AccessibilityPermissionState.WAITING -> R.string.permission_state_waiting
        AccessibilityPermissionState.CONNECTED -> R.string.permission_state_connected
        AccessibilityPermissionState.UNKNOWN -> R.string.permission_state_unknown
    }
}
