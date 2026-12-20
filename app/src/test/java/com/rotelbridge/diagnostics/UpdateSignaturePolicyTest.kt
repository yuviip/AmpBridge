package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class UpdateSignaturePolicyTest {
    private val manifest = UpdateManifest(2, "fixture", "https://example.org/a.apk", "a".repeat(64), 10)
    private fun accepts(pkg: String? = "fixture", version: Long = 2,
        installed: Set<String> = setOf("a"), archive: Set<String> = setOf("a")) =
        UpdateSignaturePolicy.accepts("fixture", 1, manifest, pkg, version, installed, archive)

    @Test fun exactSignerSetAndVersionRequired() {
        assertTrue(accepts())
        assertFalse(accepts(pkg = "other"))
        assertFalse(accepts(version = 1))
        assertFalse(accepts(version = 3))
        assertFalse(accepts(archive = setOf("b")))
        assertFalse(accepts(archive = setOf("a", "b")))
        assertFalse(accepts(installed = emptySet(), archive = emptySet()))
    }
}
