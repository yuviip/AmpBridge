package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*

class EndpointRecoveryAdmissionTest {
    private val id = EndpointRecoveryAdmission.Identity("192.168.1.20","fixture-device","fixture-provider")
    private val valid = EndpointRecoveryAdmission.Observation(id,true,true)
    @Test fun responseWithoutIdentityIsRejected() {
        assertFalse(EndpointRecoveryAdmission.permits(id,valid.copy(identity=null),ControlSettings(volume=true)))
        assertFalse(EndpointRecoveryAdmission.permits(null,valid,ControlSettings(volume=true)))
    }
    @Test fun changedDeviceOrEndpointIsRejected() {
        for (other in listOf(id.copy(deviceId="other"),id.copy(endpoint="192.168.1.21"),id.copy(provenance="other"))) {
            assertFalse(EndpointRecoveryAdmission.permits(id,valid.copy(identity=other),ControlSettings(volume=true)))
        }
    }
    @Test fun requiredCapabilitiesMustRespond() {
        assertFalse(EndpointRecoveryAdmission.permits(id,valid.copy(muteReadable=false),ControlSettings(mute=true)))
        assertTrue(EndpointRecoveryAdmission.permits(id,valid.copy(muteReadable=false),ControlSettings(volume=true)))
    }
    @Test fun neverAutomaticallyReadmitPower() {
        assertFalse(EndpointRecoveryAdmission.permits(id,valid,ControlSettings(volume=true,powerOn=true)))
        assertFalse(EndpointRecoveryAdmission.permits(id,valid,ControlSettings(powerOff=true)))
        assertTrue(EndpointRecoveryAdmission.permits(id,valid,ControlSettings(volume=true,mute=true)))
    }
}
