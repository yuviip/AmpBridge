package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class DiscoveryScannerTest {
    @Test fun boundedScanReturnsOnlySupportedCandidates() {
        val calls = AtomicInteger()
        val scanner = DiscoveryScanner { host ->
            calls.incrementAndGet()
            RotelIdentityProbe.Evidence(if (host.endsWith(".1")) "RC-1590MKII" else "other", null)
        }
        val result = scanner.scan("192.168.1.2",29,AtomicBoolean(false))
        assertFalse(result.incomplete)
        assertEquals(5,calls.get())
        assertEquals(listOf("192.168.1.1"),result.candidates.map { it.host })
    }
    @Test fun cancelledScanDoesNotProbe() {
        val scanner = DiscoveryScanner { error("Unexpected probe") }
        val result = scanner.scan("192.168.1.2",29,AtomicBoolean(true))
        assertTrue(result.incomplete)
        assertTrue(result.candidates.isEmpty())
    }
    @Test fun invalidNetworkDoesNotProbe() {
        val scanner = DiscoveryScanner { error("Unexpected probe") }
        val result = scanner.scan("192.168.1.2",29,AtomicBoolean(false)) { false }
        assertTrue(result.incomplete)
        assertTrue(result.candidates.isEmpty())
    }
}
