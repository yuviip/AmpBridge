package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class PowerAcceptanceSequenceTest {
    private val target = RuntimeTarget("192.168.1.10", "RC-1590MKII", "00:11:22:33:44:55")
    private val status = AmplifierStatus(5, false, true)

    @Test fun orderedVerifiedCycleProducesEvidence() {
        val sequence = PowerAcceptanceSequence(target)
        assertNull(sequence.wake(target, true, true, status))
        assertTrue(sequence.approve(true))
        assertTrue(sequence.standby(target, true, true))
        assertNotNull(sequence.wake(target, true, true, status))
        assertNull(sequence.wake(target, true, true, status))
    }

    @Test fun wakeOnlyDoesNotAuthorizeStandby() {
        val sequence = PowerAcceptanceSequence(target)
        assertTrue(sequence.approve(true, wakeOnly = true))
        val evidence = sequence.wake(target, true, true, status)!!
        assertTrue(evidence.actualWakeSignal)
        assertFalse(evidence.actualStandbySignal)
        assertFalse(evidence.recoveryObserved)
    }

    @Test fun pictureOffDoesNotQualify() {
        val sequence = PowerAcceptanceSequence(target)
        sequence.approve(true)
        assertFalse(sequence.standby(target, false, true))
        assertNull(sequence.wake(target, true, true, status))
    }

    @Test fun unverifiedNetworkWakeFailsClosed() {
        val sequence = PowerAcceptanceSequence(target)
        sequence.approve(true)
        sequence.standby(target, true, true)
        assertNull(sequence.wake(target, true, false, status))
        assertEquals(PowerAcceptanceSequence.Step.CANCELLED, sequence.step)
    }
}
