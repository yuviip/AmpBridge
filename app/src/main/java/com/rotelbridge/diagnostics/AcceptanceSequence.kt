package com.rotelbridge.diagnostics

/** UI-independent coordinator. Caller must execute submit on a worker. */
internal class AcceptanceSequence(
    private val runner: ControlledAcceptanceRunner,
    private val admission: PhysicalAdmissionSession
) {
    enum class Step { UP, DOWN, MUTE, COMPLETE, CANCELLED }
    private var step = Step.UP
    private var busy = false
    @Synchronized fun current(): Step = step
    @Synchronized fun receipt(target: RuntimeTarget): AcceptanceReceipt? {
        if (step != Step.COMPLETE || busy) return null
        return AcceptanceReceipt.fromEvidence(target, admission.physicalEvidence(target))
    }
    @Synchronized fun cancel() {
        step = Step.CANCELLED
        admission.revoke()
    }
    fun submit(command: VolumeCommand, keyVerified: Boolean, confirmed: Boolean): Boolean {
        synchronized(this) {
            val expected = when (step) {
                Step.UP -> VolumeCommand.UP
                Step.DOWN -> VolumeCommand.DOWN
                Step.MUTE -> VolumeCommand.MUTE
                else -> return false
            }
            if (busy || command != expected || !keyVerified || !confirmed) return false
            busy = true
        }
        val success = try { runner.test(command, keyVerified, confirmed) }
            catch (_: Exception) { false }
        synchronized(this) {
            busy = false
            if (step == Step.CANCELLED || !success) {
                cancel()
                return false
            }
            step = when (step) {
                Step.UP -> Step.DOWN
                Step.DOWN -> Step.MUTE
                Step.MUTE -> Step.COMPLETE
                else -> Step.CANCELLED
            }
            return step != Step.CANCELLED
        }
    }
}
