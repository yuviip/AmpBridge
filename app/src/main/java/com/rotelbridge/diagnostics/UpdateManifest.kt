package com.rotelbridge.diagnostics

import java.net.URI

/** Metadata validation is not APK authenticity verification. */
internal data class UpdateManifest(
    val versionCode: Long,
    val packageName: String,
    val apkUrl: String,
    val sha256: String,
    val sizeBytes: Long
) {
    fun eligible(installedVersion: Long, expectedPackage: String, allowedHost: String): Boolean {
        if (versionCode <= installedVersion || packageName != expectedPackage) return false
        if (sizeBytes !in 1L..104857600L || !sha256.matches(Regex("[0-9a-fA-F]{64}"))) return false
        val uri = try { URI(apkUrl) } catch (_: Exception) { return false }
        return uri.scheme.equals("https", true) &&
            uri.host.equals(allowedHost, true) && uri.userInfo == null &&
            (uri.port == -1 || uri.port == 443) && uri.fragment == null &&
            !uri.rawPath.isNullOrBlank()
    }
}
