package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class ReleaseSourceTest {
    private val url = "https://github.com/yuviip/AmpBridge/releases/download/v0.1.3/AmpBridge.apk"
    private val digest = "sha256:" + "a".repeat(64)
    @Test fun mapsOnlyKnownSeriesAndExactAsset() {
        val m = ReleaseSource.manifest("v0.1.3", url, digest, 300)
        assertEquals(4L, m.versionCode)
        assertFalse(m.eligible(4, m.packageName, ReleaseSource.host))
        for (bad in listOf(url + "?x", url.replace("yuviip","other"), url.replace("https","http")))
            assertTrue(runCatching { ReleaseSource.manifest("v0.1.3", bad, digest, 300) }.isFailure)
        assertTrue(runCatching { ReleaseSource.manifest("v0.2.0", url, digest, 300) }.isFailure)
        assertTrue(runCatching { ReleaseSource.manifest("v0.1.3", url, "bad", 300) }.isFailure)
    }
    @Test fun restrictsAssetRedirects() {
        val ok = "https://release-assets.githubusercontent.com/github-production-release-asset/123/file?sig=test"
        assertTrue(ReleaseSource.redirectAllowed(ok))
        for (bad in listOf(ok.replace("https","http"), ok.replace(".com/",".com.example/"),
            ok.replace(".com/",".com:8443/"), ok.replace("https://","https://user@"), ok+"#x"))
            assertFalse(ReleaseSource.redirectAllowed(bad))
    }
}
