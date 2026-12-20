package com.rotelbridge.diagnostics

/** Agreement is a state observation, not proof that a particular write caused it. */
internal object RotelReadbackAgreement {
    fun matches(feedback: AmplifierStatus, readback: AmplifierStatus): Boolean {
        if (feedback.volume == null && feedback.muted == null) return false
        return (feedback.volume == null || feedback.volume == readback.volume) &&
            (feedback.muted == null || feedback.muted == readback.muted)
    }
}
