package com.rotelbridge.diagnostics

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageInstaller
import android.app.PendingIntent
import android.os.Build
import java.io.File

internal object UpdateInstaller {
    /** Invoke off the UI thread only after an explicit user request.
     * The system installer owns final verification and confirmation.
     */
    fun stage(activity: Activity, apk: File, manifest: UpdateManifest): Boolean {
        if (!activity.packageManager.canRequestPackageInstalls()) return false
        if (!AndroidUpdateVerifier.verify(activity, apk, manifest)) return false
        val installer = activity.packageManager.packageInstaller
        var sessionId: Int? = null
        try {
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            params.setAppPackageName(activity.packageName)
            params.setSize(manifest.sizeBytes)
            if (Build.VERSION.SDK_INT >= 31)
                params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
            val id = installer.createSession(params)
            sessionId = id
            installer.openSession(id).use { session ->
                session.openWrite("base.apk", 0, manifest.sizeBytes).use { output ->
                    apk.inputStream().use { input ->
                        val digest = java.security.MessageDigest.getInstance("SHA-256")
                        val buffer = ByteArray(16384)
                        var total = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= manifest.sizeBytes)
                            digest.update(buffer, 0, count)
                            output.write(buffer, 0, count)
                        }
                        require(total == manifest.sizeBytes)
                        require(digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
                            .equals(manifest.sha256, true))
                    }
                    session.fsync(output)
                }
                val callback = Intent(activity, UpdateInstallResultActivity::class.java)
                    .putExtra("expectedSession", id)
                val pending = PendingIntent.getActivity(activity, id, callback,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
                session.commit(pending.intentSender)
            }
            return true
        } catch (_: Exception) {
            sessionId?.let { try { installer.abandonSession(it) } catch (_: Exception) {} }
            return false
        }
    }
}
