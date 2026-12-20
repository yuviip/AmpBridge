package com.rotelbridge.diagnostics

/** Diagnostic progress only. Never grants control admission. */
internal class SetupWizard {
    enum class Step { WELCOME, DISCOVERY, SELECTION, VOLUME_UP, VOLUME_DOWN, MUTE, POWER, COMPLETE }
    var step = Step.WELCOME
        private set
    var target: ManualTargetVerification.Result.Candidate? = null
        private set
    var powerKeyObserved = false
        private set

    fun start() { if (step == Step.WELCOME) step = Step.DISCOVERY }
    fun chooseManually() { if (step == Step.DISCOVERY) step = Step.SELECTION }
    fun discoveryFinished() { if (step == Step.DISCOVERY) step = Step.SELECTION }
    fun select(candidate: ManualTargetVerification.Result.Candidate, accessibilityReady: Boolean): Boolean {
        if (step != Step.SELECTION || !accessibilityReady) return false
        target = candidate
        step = Step.VOLUME_UP
        return true
    }
    fun observe(command: VolumeCommand, initialDown: Boolean) {
        if (!initialDown || target == null) return
        step = when {
            step == Step.VOLUME_UP && command == VolumeCommand.UP -> Step.VOLUME_DOWN
            step == Step.VOLUME_DOWN && command == VolumeCommand.DOWN -> Step.MUTE
            step == Step.MUTE && command == VolumeCommand.MUTE -> Step.COMPLETE
            else -> step
        }
    }
    fun observePower(initialDown: Boolean) {
        if (step == Step.POWER && initialDown) powerKeyObserved = true
    }
    fun finishPower() { if (step == Step.POWER) step = Step.COMPLETE }
    fun changeTarget() {
        target = null
        powerKeyObserved = false
        step = Step.SELECTION
    }
    fun reset() {
        target = null
        powerKeyObserved = false
        step = Step.WELCOME
    }
}
