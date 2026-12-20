package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*

class ControlAdmissionTest {
    private val all = ControlSettings(true, true, true, true)
    @Test fun preferencesAloneNeverAuthorize() {
        assertEquals(ControlSettings(), ControlAdmission.permitted(all, AdmissionEvidence()))
    }
    @Test fun ownerAndEndpointBothRequired() {
        assertEquals(ControlSettings(), ControlAdmission.permitted(all, AdmissionEvidence(ownerApproved = true, volumeKeysVerified = true)))
        assertEquals(ControlSettings(), ControlAdmission.permitted(all, AdmissionEvidence(endpointVerified = true, volumeKeysVerified = true)))
    }
    @Test fun volumeIndependentOfPower() {
        assertEquals(ControlSettings(volume = true), ControlAdmission.permitted(all,
            AdmissionEvidence(ownerApproved = true, endpointVerified = true, volumeKeysVerified = true)))
    }
    @Test fun powerOffRequiresRecoveryAndWake() {
        val evidence = AdmissionEvidence(ownerApproved = true, endpointVerified = true,
            standbySignalVerified = true, wakeSignalVerified = true, networkWakeVerified = true)
        assertEquals(ControlSettings(powerOn = true), ControlAdmission.permitted(all, evidence))
        assertEquals(ControlSettings(powerOn = true, powerOff = true),
            ControlAdmission.permitted(all, evidence.copy(standbyRecoveryVerified = true)))
    }
    @Test fun evidenceCannotEnableUnrequestedCapabilities() {
        assertEquals(ControlSettings(), ControlAdmission.permitted(ControlSettings(),
            AdmissionEvidence(true,true,true,true,true,true,true,true)))
    }
}
