package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class ControlledAcceptanceRunnerTest {
    private val target = RuntimeTarget("192.168.1.10", "RC-1590MKII", "00:11:22:33:44:55")
    private class Fixture : AmplifierDriver {
        override val descriptor = DeviceDescriptor("fixture", "Fixture", "192.168.1.10",
            AmplifierCommand.entries.toSet(), VolumeScale(0, 96, "step"))
        var status = AmplifierStatus(5, false, true)
        var calls = 0
        var uncertain = false
        override fun readStatus() = status
        override fun sendOnce(command: AmplifierCommand): AmplifierOutcome {
            calls++
            if (uncertain) return AmplifierOutcome.Uncertain
            status = when (command) {
                AmplifierCommand.VOLUME_UP -> status.copy(volume = status.volume!! + 1)
                AmplifierCommand.VOLUME_DOWN -> status.copy(volume = status.volume!! - 1)
                AmplifierCommand.TOGGLE_MUTE -> status.copy(muted = !status.muted!!)
                else -> error("Unexpected power command")
            }
            return AmplifierOutcome.Observed(status)
        }
    }
    @Test fun verifiedCommandsGrantOnlyVolumeAndMute() {
        val driver = Fixture()
        val session = PhysicalAdmissionSession(target)
        session.approve(true)
        val runner = ControlledAcceptanceRunner(target, driver, { target to driver.status }, session, 10)
        assertTrue(runner.test(VolumeCommand.UP, true, true))
        assertTrue(runner.test(VolumeCommand.DOWN, true, true))
        assertTrue(runner.test(VolumeCommand.MUTE, true, true))
        assertEquals(3, driver.calls)
        assertEquals(ControlSettings(volume=true, mute=true),
            ControlAdmission.permitted(ControlSettings(true,true,true,true), session.evidence(target)))
    }
    @Test fun ceilingPreventsWrite() {
        val driver = Fixture()
        val session = PhysicalAdmissionSession(target)
        session.approve(true)
        val runner = ControlledAcceptanceRunner(target, driver, { target to driver.status }, session, 5)
        assertFalse(runner.test(VolumeCommand.UP, true, true))
        assertEquals(0, driver.calls)
        assertEquals(AdmissionEvidence(), session.evidence(target))
    }
    @Test fun uncertainWriteNeverRetries() {
        val driver = Fixture().apply { uncertain = true }
        val session = PhysicalAdmissionSession(target)
        session.approve(true)
        val runner = ControlledAcceptanceRunner(target, driver, { target to driver.status }, session, 10)
        assertFalse(runner.test(VolumeCommand.DOWN, true, true))
        assertFalse(runner.test(VolumeCommand.DOWN, true, true))
        assertEquals(1, driver.calls)
        assertEquals(AdmissionEvidence(), session.evidence(target))
    }
    @Test fun identityMismatchAndMissingConsentPreventWrites() {
        val driver = Fixture()
        val session = PhysicalAdmissionSession(target)
        session.approve(true)
        val runner = ControlledAcceptanceRunner(target, driver,
            { target.copy(host="192.168.1.11") to driver.status }, session, 10)
        assertFalse(runner.test(VolumeCommand.DOWN, true, true))
        val other = PhysicalAdmissionSession(target)
        other.approve(true)
        assertFalse(ControlledAcceptanceRunner(target, driver, { target to driver.status }, other, 10)
            .test(VolumeCommand.DOWN, true, false))
        assertEquals(0, driver.calls)
    }
}
