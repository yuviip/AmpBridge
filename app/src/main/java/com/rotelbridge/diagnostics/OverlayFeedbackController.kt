package com.rotelbridge.diagnostics

/** Main-thread presentation coordinator. Session changes must call reset. */
internal class OverlayFeedbackController(
    private val show: (VolumeOverlayState.Frame) -> Unit,
    private val hide: () -> Unit,
    private val reconnected: () -> Unit
) {
    private val state = VolumeOverlayState()
    private var previousPhase: ControlPhase? = null
    private var lastObserved: AmplifierStatus? = null
    private var lost = false

    fun update(status: AmplifierSessionStatus, scale: VolumeScale?, nowMs: Long) {
        if (status.phase != ControlPhase.ACTIVE) {
            if (previousPhase == ControlPhase.ACTIVE ||
                status.phase == ControlPhase.UNAVAILABLE || status.phase == ControlPhase.RECOVERING) lost = true
            if (status.phase == ControlPhase.LOCKED || status.phase == ControlPhase.DISABLED) lost = false
            if (previousPhase == ControlPhase.ACTIVE) hide()
            state.clear()
            lastObserved = null
        } else {
            if (lost) { lost = false; reconnected() }
            val observed = status.observed
            // Dispatcher retains the same immutable feedback instance until a new result.
            if (observed != null && observed !== lastObserved) {
                lastObserved = observed
                if (observed.volume != null || observed.muted != null)
                    state.observe(observed, scale, nowMs)?.let(show)
            }
        }
        previousPhase = status.phase
    }

    fun reset() {
        previousPhase = null
        lastObserved = null
        lost = false
        state.clear()
        hide()
    }
}
