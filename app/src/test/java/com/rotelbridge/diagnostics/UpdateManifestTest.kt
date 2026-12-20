package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class UpdateManifestTest {
    private val valid = UpdateManifest(2, "com.rotelbridge.diagnostics",
        "https://updates.example.org/ampbridge.apk", "a".repeat(64), 1024)
    private fun eligible(m: UpdateManifest) = m.eligible(1, "com.rotelbridge.diagnostics", "updates.example.org")

    @Test fun acceptsOnlyNewerMatchingPackage() {
        assertTrue(eligible(valid))
        assertFalse(eligible(valid.copy(versionCode = 1)))
        assertFalse(eligible(valid.copy(versionCode = 0)))
        assertFalse(eligible(valid.copy(packageName = "other.app")))
    }

    @Test fun rejectsUntrustedOriginsAndMalformedIntegrity() {
        for (url in listOf("http://updates.example.org/a.apk",
            "https://updates.example.org.evil.test/a.apk",
            "https://user@updates.example.org/a.apk",
            "https://updates.example.org:8443/a.apk", "not a url"))
            assertFalse(eligible(valid.copy(apkUrl = url)))
        assertFalse(eligible(valid.copy(sha256 = "abc")))
        assertFalse(eligible(valid.copy(sizeBytes = 0)))
        assertFalse(eligible(valid.copy(sizeBytes = 104857601)))
    }
}
