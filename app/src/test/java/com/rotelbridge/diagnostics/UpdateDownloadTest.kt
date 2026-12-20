package com.rotelbridge.diagnostics

import java.io.File
import java.security.MessageDigest
import org.junit.Assert.*
import org.junit.Test

class UpdateDownloadTest {
    private val bytes = "fixture apk".toByteArray()
    private val hash = MessageDigest.getInstance("SHA-256").digest(bytes)
        .joinToString("") { "%02x".format(it.toInt() and 255) }
    private val manifest = UpdateManifest(2, "fixture", "https://example.org/a.apk", hash, bytes.size.toLong())

    @Test fun validBytesArePreserved() {
        val file = File.createTempFile("update-test", ".apk")
        try {
            UpdateDownload.copyVerified(bytes.inputStream(), file, manifest)
            assertArrayEquals(bytes, file.readBytes())
        } finally { file.delete() }
    }

    @Test fun corruptTruncatedAndOversizedFilesAreRemoved() {
        for (data in listOf("fixture bad".toByteArray(), bytes.copyOf(2), bytes + 0.toByte())) {
            val file = File.createTempFile("update-test", ".apk")
            try {
                UpdateDownload.copyVerified(data.inputStream(), file, manifest)
                fail("Invalid download accepted")
            } catch (_: java.io.IOException) {
                assertFalse(file.exists())
            } finally { file.delete() }
        }
    }
}
