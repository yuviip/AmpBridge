package com.rotelbridge.diagnostics

import android.content.Context
import android.os.Build
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

internal object UpdateCheck {
    enum class Result { NOT_CONFIGURED, CURRENT, AVAILABLE, FAILED }

    @Volatile private var available: UpdateManifest? = null

    fun availableManifest(): UpdateManifest? = available

    @Suppress("DEPRECATION")
    fun downloadAvailable(context: Context, expected: UpdateManifest): java.io.File {
        check(checking.compareAndSet(false, true)) { "Update operation busy" }
        try {
            check(available == expected) { "Update metadata changed" }
            val host = ReleaseSource.host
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
        val endpoint = ReleaseSource.metadata
        val host = ReleaseSource.host
        return try {
            val url = URL(endpoint)
            require(url.protocol == "https" && url.host == "api.github.com" &&
                url.userInfo == null && (url.port == -1 || url.port == 443))
            val connection = url.openConnection() as HttpsURLConnection
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("User-Agent", "AmpBridge")
            connection.setRequestProperty("Accept", "application/vnd.github+json")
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
                        require(count > 0 && output.size() + count <= 131072)
                        output.write(buffer, 0, count)
                    }
                    JSONObject(output.toString("UTF-8"))
                }
            } finally { connection.disconnect() }
            require(!json.getBoolean("draft") && !json.getBoolean("prerelease"))
            val assets = json.getJSONArray("assets")
            val asset = (0 until assets.length()).map { assets.getJSONObject(it) }
                .single { it.getString("name") == "AmpBridge.apk" }
            require(asset.getString("state") == "uploaded")
            val manifest = ReleaseSource.manifest(json.getString("tag_name"),
                asset.getString("browser_download_url"), asset.getString("digest"), asset.getLong("size"))
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val installed = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
            if (!manifest.eligible(0, context.packageName, host)) Result.FAILED
            else if (manifest.versionCode <= installed) Result.CURRENT else { available = manifest; Result.AVAILABLE }
        } catch (_: Exception) { Result.FAILED }
    }
}
