package com.rotelbridge.diagnostics

import android.content.Context
import android.accessibilityservice.AccessibilityServiceInfo
import android.view.accessibility.AccessibilityManager

internal object AccessibilityPermissionSnapshot {
    fun read(context: Context): AccessibilityPermissionState = readService(context, VolumeDiagnosticService::class.java, SetupKeyCapture.connected)

    fun readProbe(context: Context): AccessibilityPermissionState = readService(context, BindingProbeService::class.java, BindingProbeService.connected)

    private fun readService(context: Context, type: Class<*>, connected: Boolean): AccessibilityPermissionState {
        return try {
            val manager = context.getSystemService(AccessibilityManager::class.java)
            fun matches(info: AccessibilityServiceInfo): Boolean {
                val service = info.resolveInfo.serviceInfo
                return service.packageName == context.packageName &&
                    service.name == type.name
            }
            AccessibilityPermissionState.classify(
                manager?.installedAccessibilityServiceList?.any(::matches),
                manager?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)?.any(::matches),
                connected)
        } catch (_: Exception) { AccessibilityPermissionState.UNKNOWN }
    }

    fun guidance(state: AccessibilityPermissionState): Int = when (state) {
        AccessibilityPermissionState.NOT_REGISTERED -> R.string.permission_help_not_registered
        AccessibilityPermissionState.DISABLED -> R.string.permission_help_disabled
        AccessibilityPermissionState.WAITING -> R.string.permission_help_waiting
        AccessibilityPermissionState.CONNECTED -> R.string.permission_help_connected
        AccessibilityPermissionState.UNKNOWN -> R.string.permission_help_unknown
    }

    fun label(state: AccessibilityPermissionState): Int = when (state) {
        AccessibilityPermissionState.NOT_REGISTERED -> R.string.permission_state_not_registered
        AccessibilityPermissionState.DISABLED -> R.string.permission_state_disabled
        AccessibilityPermissionState.WAITING -> R.string.permission_state_waiting
        AccessibilityPermissionState.CONNECTED -> R.string.permission_state_connected
        AccessibilityPermissionState.UNKNOWN -> R.string.permission_state_unknown
    }
}
