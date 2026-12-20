package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*

class DiagnosticProbeGateTest {
    @Test fun onlyOneProbeUntilRelease() {
        val gate = DiagnosticProbeGate()
        assertTrue(gate.acquire())
        assertFalse(gate.acquire())
        gate.release()
        assertTrue(gate.acquire())
        gate.release()
    }
}
