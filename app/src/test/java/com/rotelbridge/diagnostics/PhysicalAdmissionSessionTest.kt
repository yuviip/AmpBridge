package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class PhysicalAdmissionSessionTest {
    private val target = RuntimeTarget("192.168.1.10", "RC-1590MKII", "00:11:22:33:44:55")
    @Test fun requiresBothVolumeDirectionsAndNeverEnablesPower() {
        val rejected = PhysicalAdmissionSession(target)
        assertFalse(rejected.approve(false))
        assertFalse(rejected.approve(true))
        assertEquals(AdmissionEvidence(), rejected.evidence(target))
        val session = PhysicalAdmissionSession(target)
        assertTrue(session.approve(true))
        assertTrue(session.verifyEndpoint(target, true))
        assertTrue(session.record(VolumeCommand.UP, target, true, true))
        assertFalse(session.evidence(target).volumeKeysVerified)
        assertTrue(session.record(VolumeCommand.DOWN, target, true, true))
        assertTrue(session.evidence(target).volumeKeysVerified)
        assertFalse(session.evidence(target).muteKeyVerified)
        assertTrue(session.record(VolumeCommand.MUTE, target, true, true))
        assertEquals(ControlSettings(volume=true,mute=true),
            ControlAdmission.permitted(ControlSettings(true,true,true,true), session.evidence(target)))
    }
    @Test fun mismatchAndUncertainFeedbackRevoke() {
        val session = PhysicalAdmissionSession(target)
        session.approve(true)
        session.verifyEndpoint(target, true)
        assertEquals(AdmissionEvidence(), session.evidence(target.copy(host="192.168.1.11")))
        assertFalse(session.record(VolumeCommand.UP, target, true, false))
        assertEquals(AdmissionEvidence(), session.evidence(target))
        assertFalse(session.approve(true))
    }
}
