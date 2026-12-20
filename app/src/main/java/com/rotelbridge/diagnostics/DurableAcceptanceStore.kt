package com.rotelbridge.diagnostics

import android.content.Context

internal object DurableAcceptanceStore {
    private fun prefs(context: Context) =
        context.getSharedPreferences("physical_acceptance", Context.MODE_PRIVATE)

    fun save(context: Context, target: RuntimeTarget, receipt: AcceptanceReceipt): Boolean {
        val record = DurableAcceptance.capture(target, receipt) ?: return false
        return prefs(context).edit().clear()
            .putInt("version", record.version).putString("host", target.host)
            .putString("model", target.model).putString("mac", target.mac).commit()
    }

    fun load(context: Context, current: RuntimeTarget): DurableAcceptance? = try {
        val p = prefs(context)
        val target = RuntimeTarget.parse(p.getString("host", null),
            p.getString("model", null), p.getString("mac", null))
        target?.let { DurableAcceptance(p.getInt("version", 0), it) }
            ?.takeIf { it.matches(current) }
    } catch (_: Exception) { null }

    fun clear(context: Context): Boolean = prefs(context).edit().clear().commit()
}
