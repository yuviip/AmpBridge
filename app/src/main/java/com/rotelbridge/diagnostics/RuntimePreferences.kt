package com.rotelbridge.diagnostics

import android.content.Context

/** Stored preferences express intent only, never physical acceptance. */
internal object RuntimePreferences {
    fun requested(context: Context): ControlSettings {
        val prefs = context.getSharedPreferences("diagnostic_settings", Context.MODE_PRIVATE)
        return ControlSettings(
            volume = prefs.getBoolean("pref_volume", false),
            mute = prefs.getBoolean("pref_mute", false),
            powerOn = false,
            powerOff = false
        )
    }
    fun target(context: Context): RuntimeTarget? {
        val prefs = context.getSharedPreferences("wizard_diagnostic_result", Context.MODE_PRIVATE)
        return RuntimeTarget.parse(prefs.getString("host", null),
            prefs.getString("model", null), prefs.getString("mac", null))
    }
    fun admission(): AdmissionEvidence = AdmissionEvidence()
}
