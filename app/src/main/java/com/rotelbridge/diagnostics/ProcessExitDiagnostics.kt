package com.rotelbridge.diagnostics

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build

/** Own-package system exit metadata only; no traces, descriptions or process names. */
internal object ProcessExitDiagnostics {
    fun report(context: Context): String {
        if (Build.VERSION.SDK_INT < 30) return "Process exit history: unsupported (requires API 30)"
        return try {
            val manager = context.getSystemService(ActivityManager::class.java)
                ?: return "Process exit history: unavailable"
            val exits = manager.getHistoricalProcessExitReasons(context.packageName, 0, 5).take(5)
            "Process exit history (system snapshot):\n" +
                exits.joinToString("\n") { exit ->
                    "time=${exit.timestamp} pid=${exit.pid} reason=${reason(exit.reason)} (${exit.reason}) status=${exit.status}"
                }.ifBlank { "No historical exits reported by Android" }
        } catch (_: Exception) {
            "Process exit history: unavailable"
        }
    }

    private fun reason(value: Int): String = when (value) {
        ApplicationExitInfo.REASON_CRASH -> "CRASH"
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "NATIVE_CRASH"
        ApplicationExitInfo.REASON_ANR -> "ANR"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "LOW_MEMORY"
        ApplicationExitInfo.REASON_USER_REQUESTED -> "USER_REQUESTED"
        ApplicationExitInfo.REASON_SIGNALED -> "SIGNALED"
        ApplicationExitInfo.REASON_EXIT_SELF -> "EXIT_SELF"
        else -> "OTHER_OR_UNKNOWN"
    }
}
