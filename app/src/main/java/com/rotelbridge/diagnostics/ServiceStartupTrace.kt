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

    private fun observe(action: () -> Boolean?): String = try {
        action()?.toString() ?: "unknown"
    } catch (_: Exception) { "unknown" }

    fun report(context: Context): String {
        val manager = context.getSystemService(AccessibilityManager::class.java)
        fun state(type: Class<*>, connected: Boolean): String {
            val component = ComponentName(context, type)
            fun matches(info: AccessibilityServiceInfo): Boolean =
                info.resolveInfo.serviceInfo.packageName == context.packageName &&
                    info.resolveInfo.serviceInfo.name == component.className
            val registered = observe { manager?.installedAccessibilityServiceList?.any(::matches) }
            val configured = observe {
                Settings.Secure.getString(context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty().split(':')
                    .any { ComponentName.unflattenFromString(it) == component }
            }
            val enabled = observe {
                manager?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)?.any(::matches)
            }
            return "Registered: $registered | Configured: $configured | Enabled: $enabled\nConnected: $connected"
        }
        val history = try {
            context.getSharedPreferences("service_startup_trace", Context.MODE_PRIVATE)
                .getString("history", "").orEmpty()
        } catch (_: Exception) { "History unavailable" }
        return "Android API: ${android.os.Build.VERSION.SDK_INT}\n" +
            "Primary service:\n" + state(VolumeDiagnosticService::class.java, SetupKeyCapture.connected) +
            "\nBinding probe:\n" + state(BindingProbeService::class.java, BindingProbeService.connected) +
            "\nStartup trace:\n" + history.ifBlank { "No service startup recorded" }
    }
}
