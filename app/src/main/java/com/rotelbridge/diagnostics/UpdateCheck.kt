package com.rotelbridge.diagnostics

import android.content.Context
import android.os.Build
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

internal object UpdateCheck {
    // Deployment must explicitly configure a trusted origin and metadata URL.
    private val metadataUrl: String? = null
    private val allowedHost: String? = null
    enum class Result { NOT_CONFIGURED, CURRENT, AVAILABLE, FAILED }

    @Volatile private var available: UpdateManifest? = null

    fun availableManifest(): UpdateManifest? = available

    @Suppress("DEPRECATION")
    fun downloadAvailable(context: Context, expected: UpdateManifest): java.io.File {
        check(checking.compareAndSet(false, true)) { "Update operation busy" }
        try {
            check(available == expected) { "Update metadata changed" }
            val host = allowedHost ?: error("Update origin not configured")
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val installed = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
            val file = UpdateDownload.download(expected, installed, context.packageName, host, context.cacheDir)
            if (!AndroidUpdateVerifier.verify(context, file, expected)) {
                file.delete()
                error("APK verification failed")
            }
            return file
        } finally { checking.set(false) }
    }

    private val checking = java.util.concurrent.atomic.AtomicBoolean(false)

    fun run(context: Context): Result {
        if (!checking.compareAndSet(false, true)) return Result.FAILED
        return try { available = null; check(context) } finally { checking.set(false) }
    }

    @Suppress("DEPRECATION")
    private fun check(context: Context): Result {
        val endpoint = metadataUrl ?: return Result.NOT_CONFIGURED
        val host = allowedHost ?: return Result.NOT_CONFIGURED
        return try {
            val url = URL(endpoint)
            require(url.protocol == "https" && url.host.equals(host, true) &&
                url.userInfo == null && (url.port == -1 || url.port == 443))
            val connection = url.openConnection() as HttpsURLConnection
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            val json = try {
                require(connection.responseCode == 200)
                val deadline = System.nanoTime() + 15_000_000_000L
                connection.inputStream.use { input ->
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(4096)
                    while (true) {
                        require(System.nanoTime() < deadline && !Thread.currentThread().isInterrupted)
                        val count = input.read(buffer)
                        if (count < 0) break
                        require(count > 0 && output.size() + count <= 16384)
                        output.write(buffer, 0, count)
                    }
                    JSONObject(output.toString("UTF-8"))
                }
            } finally { connection.disconnect() }
            val manifest = UpdateManifest(json.getLong("versionCode"), json.getString("packageName"),
                json.getString("apkUrl"), json.getString("sha256"), json.getLong("sizeBytes"))
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val installed = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
            if (!manifest.eligible(0, context.packageName, host)) Result.FAILED
            else if (manifest.versionCode <= installed) Result.CURRENT else { available = manifest; Result.AVAILABLE }
        } catch (_: Exception) { Result.FAILED }
    }
}
