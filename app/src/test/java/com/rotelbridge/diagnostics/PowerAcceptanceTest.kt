package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class PowerAcceptanceTest {
    private val target = RuntimeTarget("192.168.1.10", "RC-1590MKII", "00:11:22:33:44:55")
    private val base = AdmissionEvidence(ownerApproved = true, endpointVerified = true,
        volumeKeysVerified = true, muteKeyVerified = true)
    private val request = ControlSettings(volume = true, mute = true, powerOn = true, powerOff = true)
    private val acceptance = PowerAcceptance(target, true, true, true, true, true, true)

    @Test fun wakeDoesNotRequireStandby() {
        val result = ControlAdmission.permitted(request,
            acceptance.copy(actualStandbySignal = false, recoveryObserved = false).applyTo(target, base))
        assertTrue(result.powerOn)
        assertFalse(result.powerOff)
        assertTrue(result.volume)
    }

    @Test fun standbyRequiresRecoveryAndNetworkWake() {
        for (a in listOf(acceptance.copy(recoveryObserved = false),
            acceptance.copy(networkWakeObserved = false), acceptance.copy(standbyObserved = false))) {
            assertFalse(ControlAdmission.permitted(request, a.applyTo(target, base)).powerOff)
        }
    }

    @Test fun wrongTargetOrMissingConsentCannotGrantPower() {
        for (a in listOf(acceptance.copy(ownerConfirmed = false),
            acceptance.copy(target = target.copy(host = "192.168.1.11")))) {
            val result = ControlAdmission.permitted(request, a.applyTo(target, base))
            assertFalse(result.powerOn)
            assertFalse(result.powerOff)
        }
    }

    @Test fun rehearsalCannotGrantPowerAndRevocationClearsEvidence() {
        val rehearsal = PhysicalAdmissionSession(target)
        rehearsal.approve(true)
        rehearsal.verifyEndpoint(target, true)
        assertFalse(rehearsal.recordPower(acceptance))
        val physical = PhysicalAdmissionSession(target, physical = true)
        physical.approve(true)
        physical.verifyEndpoint(target, true)
        assertTrue(physical.recordPower(acceptance))
        assertTrue(physical.physicalEvidence(target).networkWakeVerified)
        physical.revoke()
        assertFalse(physical.physicalEvidence(target).networkWakeVerified)
    }
}
