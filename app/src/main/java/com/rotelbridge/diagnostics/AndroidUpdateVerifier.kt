package com.rotelbridge.diagnostics

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.security.MessageDigest

internal object AndroidUpdateVerifier {
    @Suppress("DEPRECATION")
    private fun signers(info: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= 28)
            info.signingInfo?.apkContentsSigners else info.signatures
        return signatures.orEmpty().map { signature ->
            MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
                .joinToString("") { "%02x".format(it.toInt() and 255) }
        }.toSet()
    }

    @Suppress("DEPRECATION")
    private fun version(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()

    /** Preflight only. Android package installer remains the final signature authority. */
    @Suppress("DEPRECATION")
    fun verify(context: Context, file: File, manifest: UpdateManifest): Boolean {
        return try {
            if (!file.isFile || file.length() != manifest.sizeBytes) return false
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(16384)
                var total = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > manifest.sizeBytes) return false
                    digest.update(buffer, 0, count)
                }
                if (total != manifest.sizeBytes) return false
            }
            val hash = digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
            if (!hash.equals(manifest.sha256, true)) return false
            val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES
                else PackageManager.GET_SIGNATURES
            val pm = context.packageManager
            val installed = pm.getPackageInfo(context.packageName, flags)
            val archive = pm.getPackageArchiveInfo(file.absolutePath, flags) ?: return false
            UpdateSignaturePolicy.accepts(context.packageName, version(installed), manifest,
                archive.packageName, version(archive), signers(installed), signers(archive))
        } catch (_: Exception) { false }
    }
}
