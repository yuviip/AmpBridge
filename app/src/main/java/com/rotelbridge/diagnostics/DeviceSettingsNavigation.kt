package com.rotelbridge.diagnostics

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast

/** Public settings intents only; OEM screens may differ. Never changes permissions. */
internal object DeviceSettingsNavigation {
    fun accessibility(activity: Activity) = open(activity,
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS), Intent(Settings.ACTION_SETTINGS))

    fun appDetails(activity: Activity) = open(activity,
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri(activity)),
        Intent(Settings.ACTION_APPLICATION_SETTINGS), Intent(Settings.ACTION_SETTINGS))

    fun installPermission(activity: Activity) = open(activity,
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, packageUri(activity)),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri(activity)),
        Intent(Settings.ACTION_SETTINGS))

    private fun packageUri(activity: Activity): Uri = Uri.fromParts("package", activity.packageName, null)

    private fun open(activity: Activity, vararg intents: Intent) {
        for (intent in intents) {
            try {
                activity.startActivity(intent)
                return
            } catch (_: android.content.ActivityNotFoundException) {
            } catch (_: SecurityException) {
            }
        }
        Toast.makeText(activity, R.string.device_settings_unavailable, Toast.LENGTH_LONG).show()
    }
}
