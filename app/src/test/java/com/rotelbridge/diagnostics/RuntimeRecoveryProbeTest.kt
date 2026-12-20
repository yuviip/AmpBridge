package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class RuntimeRecoveryProbeTest {
    private val target = RuntimeTarget("192.168.1.10", "RC-1590MKII", "001122334455")
    @Test fun matchingCandidateStillHasNoTrustedIdentity() {
        val probe = RuntimeRecoveryProbe {
            ManualTargetVerification.Result.Candidate(target.host,
                RotelIdentityProbe.Evidence(target.model, target.mac),
                RotelStatusProbe.Status("on", "10", "off"))
        }
        val observed = probe.observe(target)
        assertNull(observed.identity)
        assertTrue(observed.volumeReadable)
        assertFalse(EndpointRecoveryAdmission.permits(null, observed, ControlSettings(volume = true)))
    }
    @Test fun busyOrChangedEndpointFailsClosed() {
        val busy = RuntimeRecoveryProbe { ManualTargetVerification.Result.Busy }.observe(target)
        assertFalse(busy.volumeReadable)
        val changed = RuntimeRecoveryProbe {
            ManualTargetVerification.Result.Candidate(target.host,
                RotelIdentityProbe.Evidence(target.model, "001122334466"),
                RotelStatusProbe.Status("on", "10", "off"))
        }.observe(target)
        assertNull(changed.identity)
        assertFalse(changed.volumeReadable)
    }
}
