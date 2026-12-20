package com.rotelbridge.diagnostics

import android.content.Context

/** Stored preferences express intent only, never physical acceptance. */
internal object RuntimePreferences {
    fun requested(context: Context): ControlSettings {
        val prefs = context.getSharedPreferences("diagnostic_settings", Context.MODE_PRIVATE)
        return ControlSettings(
            volume = prefs.getBoolean("pref_volume", false),
            mute = prefs.getBoolean("pref_mute", false),
            powerOn = prefs.getBoolean("pref_power_on", false),
            powerOff = prefs.getBoolean("pref_power_off", false)
        )
    }
    fun admission(): AdmissionEvidence = AdmissionEvidence()
}
