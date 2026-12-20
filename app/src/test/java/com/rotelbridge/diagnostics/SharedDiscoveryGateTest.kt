package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean

class SharedDiscoveryGateTest {
    @Test fun busyGateRejectsBothDiscoveryAndManualVerification() {
        val gate = DiagnosticProbeGate.shared
        assertTrue(gate.acquire())
        try {
            val scanner = DiscoveryScanner { error("Unexpected network access") }
            assertTrue(scanner.scan("192.168.1.2", 29, AtomicBoolean(false)).incomplete)
            val manual = ManualTargetVerification(
                identity = { error("Unexpected identity probe") },
                status = { error("Unexpected status probe") }
            )
            assertEquals(ManualTargetVerification.Result.Busy,
                manual.verify("rotel-rc1590mkii", "192.168.1.1"))
        } finally { gate.release() }
        assertTrue(gate.acquire())
        gate.release()
    }
}
