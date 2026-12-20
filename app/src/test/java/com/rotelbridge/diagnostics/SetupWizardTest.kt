package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class SetupWizardTest {
    private fun candidate() = ManualTargetVerification.Result.Candidate(
        "192.168.1.10", RotelIdentityProbe.Evidence("RC-1590MKII", "001122334455"),
        RotelStatusProbe.Status("on", "10", "off"))
    @Test fun orderedKeysAndOptionalPower() {
        val wizard = SetupWizard()
        wizard.start()
        wizard.discoveryFinished()
        assertFalse(wizard.select(candidate(), false))
        assertTrue(wizard.select(candidate(), true))
        wizard.observe(VolumeCommand.DOWN, true)
        wizard.observe(VolumeCommand.UP, false)
        assertEquals(SetupWizard.Step.VOLUME_UP, wizard.step)
        wizard.observe(VolumeCommand.UP, true)
        wizard.observe(VolumeCommand.DOWN, true)
        wizard.observe(VolumeCommand.MUTE, true)
        assertEquals(SetupWizard.Step.POWER, wizard.step)
        wizard.finishPower()
        assertEquals(SetupWizard.Step.COMPLETE, wizard.step)
        assertFalse(wizard.powerKeyObserved)
    }
    @Test fun changingTargetClearsProgress() {
        val wizard = SetupWizard()
        wizard.start()
        wizard.chooseManually()
        assertTrue(wizard.select(candidate(), true))
        wizard.observe(VolumeCommand.UP, true)
        wizard.changeTarget()
        assertNull(wizard.target)
        assertEquals(SetupWizard.Step.SELECTION, wizard.step)
        wizard.reset()
        assertEquals(SetupWizard.Step.WELCOME, wizard.step)
    }
}
