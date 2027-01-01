package com.rotelbridge.diagnostics

import java.io.File
import java.io.InputStream
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

internal object UpdateDownload {
    /** Caller owns a private temporary destination. Never installs an APK. */
    fun copyVerified(input: InputStream, destination: File, manifest: UpdateManifest) {
        require(manifest.sizeBytes in 1L..104857600L)
        require(manifest.sha256.matches(Regex("[0-9a-fA-F]{64}")))
        val digest = MessageDigest.getInstance("SHA-256")
        var total = 0L
        try {
            destination.outputStream().use { output ->
                val buffer = ByteArray(16384)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (count == 0) throw java.io.IOException("Empty read")
                    total += count
                    if (total > manifest.sizeBytes) throw java.io.IOException("APK exceeds declared size")
                    digest.update(buffer, 0, count)
                    output.write(buffer, 0, count)
                }
            }
            val actual = digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
            if (total != manifest.sizeBytes || !actual.equals(manifest.sha256, true))
                throw java.io.IOException("APK integrity mismatch")
        } catch (failure: Exception) {
            destination.delete()
            throw failure
        }
    }

    fun download(manifest: UpdateManifest, installedVersion: Long, expectedPackage: String,
        allowedHost: String, privateDirectory: File): File {
        require(manifest.eligible(installedVersion, expectedPackage, allowedHost))
        fun open(address: String) = (URL(address).openConnection() as HttpsURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = 5000
            readTimeout = 5000
        }
        var connection = open(manifest.apkUrl)
        val file = File.createTempFile("ampbridge-", ".apk", privateDirectory)
        val deadline = System.nanoTime() + 120_000_000_000L
        try {
            if (connection.responseCode in listOf(301, 302, 303, 307, 308)) {
                val next = requireNotNull(connection.getHeaderField("Location"))
                require(allowedHost == ReleaseSource.host && ReleaseSource.redirectAllowed(next))
                connection.disconnect()
                connection = open(next)
            }
            if (connection.responseCode != 200) throw java.io.IOException("Unexpected HTTP status")
            val length = connection.contentLengthLong
            if (length >= 0 && length != manifest.sizeBytes) throw java.io.IOException("Unexpected length")
            connection.inputStream.use { stream ->
                val bounded = object : java.io.FilterInputStream(stream) {
                    override fun read(b: ByteArray, off: Int, len: Int): Int {
                        if (System.nanoTime() >= deadline || Thread.currentThread().isInterrupted)
                            throw java.io.IOException("Download cancelled or timed out")
                        return super.read(b, off, len)
                    }
                }
                copyVerified(bounded, file, manifest)
            }
            return file
        } catch (failure: Exception) {
            file.delete()
            throw failure
        } finally { connection.disconnect() }
    }
}
