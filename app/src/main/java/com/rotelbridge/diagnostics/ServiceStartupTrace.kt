package com.rotelbridge.diagnostics

import android.content.Context
import android.provider.Settings
import android.content.ComponentName
import android.view.accessibility.AccessibilityManager
import android.accessibilityservice.AccessibilityServiceInfo

internal object ServiceStartupTrace {
    @Synchronized fun record(context: Context, stage: String) {
        try {
            val p = context.getSharedPreferences("service_startup_trace", Context.MODE_PRIVATE)
            val entry = "${System.currentTimeMillis()} pid=${android.os.Process.myPid()} $stage"
            val history = BoundedStartupHistory.append(p.getString("history", "").orEmpty(), entry)
            p.edit().putString("history", history).commit()
        } catch (_: Exception) { }
    }

    fun report(context: Context): String {
        val component = ComponentName(context, VolumeDiagnosticService::class.java)
        val configured = Settings.Secure.getString(context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty().split(':')
            .any { ComponentName.unflattenFromString(it) == component }
        val manager = context.getSystemService(AccessibilityManager::class.java)
        val enabled = manager?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            ?.any { it.resolveInfo.serviceInfo.packageName == context.packageName &&
                it.resolveInfo.serviceInfo.name == component.className } == true
        val history = context.getSharedPreferences("service_startup_trace", Context.MODE_PRIVATE)
            .getString("history", "").orEmpty()
        val probe = ComponentName(context, BindingProbeService::class.java)
        val probeConfigured = Settings.Secure.getString(context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty().split(':')
            .any { ComponentName.unflattenFromString(it) == probe }
        val probeEnabled = manager?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            ?.any { it.resolveInfo.serviceInfo.packageName == context.packageName &&
                it.resolveInfo.serviceInfo.name == probe.className } == true
        return "Android API: ${android.os.Build.VERSION.SDK_INT}\n" +
            "Configured: $configured | Enabled: $enabled\n" +
            "Connected: ${SetupKeyCapture.connected}\n" +
            "Startup trace:\n" + history.ifBlank { "No service startup recorded" } + "\n\n" +
            "Binding probe configured: $probeConfigured | Enabled: $probeEnabled\n" +
            "Binding probe connected: ${BindingProbeService.connected}"
    }
}
