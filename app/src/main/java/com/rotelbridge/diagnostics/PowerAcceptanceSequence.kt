package com.rotelbridge.diagnostics

/** Collects ordered physical observations. Does not dispatch commands or infer TV state. */
internal class PowerAcceptanceSequence(private val target: RuntimeTarget) {
    enum class Step { CONSENT, STANDBY, WAKE, COMPLETE, CANCELLED }
    var step = Step.CONSENT
        private set
    private var standbySignal = false
    private var standbyFeedback = false

    @Synchronized fun approve(confirmed: Boolean, wakeOnly: Boolean = false): Boolean {
        if (step != Step.CONSENT) return false
        step = if (!confirmed) Step.CANCELLED else if (wakeOnly) Step.WAKE else Step.STANDBY
        return confirmed
    }

    @Synchronized fun standby(observed: RuntimeTarget, actualTvStandby: Boolean,
        amplifierStandby: Boolean): Boolean {
        if (step != Step.STANDBY) return false
        if (observed != target || !actualTvStandby || !amplifierStandby) {
            cancel()
            return false
        }
        standbySignal = actualTvStandby
        standbyFeedback = amplifierStandby
        step = Step.WAKE
        return true
    }

    @Synchronized fun wake(observed: RuntimeTarget, actualTvWake: Boolean,
        networkWakeConfirmed: Boolean, status: AmplifierStatus): PowerAcceptance? {
        if (step != Step.WAKE) return null
        if (observed != target || !actualTvWake || !networkWakeConfirmed ||
            status.poweredOn != true || status.muted == null ||
            status.volume?.let { it in 0..96 } != true) {
            cancel()
            return null
        }
        step = Step.COMPLETE
        return PowerAcceptance(target, true, actualTvWake, standbySignal,
            networkWakeConfirmed, standbyFeedback, standbySignal && standbyFeedback)
    }

    @Synchronized fun cancel() {
        step = Step.CANCELLED
        standbySignal = false
        standbyFeedback = false
    }
}
