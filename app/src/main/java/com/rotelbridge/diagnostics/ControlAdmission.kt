package com.rotelbridge.diagnostics

/** Evidence is session-scoped, never restored from preferences.
 * Diagnostic build has no producer of accepted physical evidence.
 */
internal data class AdmissionEvidence(
    val ownerApproved: Boolean = false,
    val endpointVerified: Boolean = false,
    val volumeKeysVerified: Boolean = false,
    val muteKeyVerified: Boolean = false,
    val standbySignalVerified: Boolean = false,
    val wakeSignalVerified: Boolean = false,
    val networkWakeVerified: Boolean = false,
    val standbyRecoveryVerified: Boolean = false
)

internal object ControlAdmission {
    fun permitted(request: ControlSettings, evidence: AdmissionEvidence): ControlSettings {
        if (!evidence.ownerApproved || !evidence.endpointVerified) return ControlSettings()
        return ControlSettings(
            volume = request.volume && evidence.volumeKeysVerified,
            mute = request.mute && evidence.muteKeyVerified,
            powerOn = request.powerOn && evidence.wakeSignalVerified && evidence.networkWakeVerified,
            powerOff = request.powerOff && evidence.standbySignalVerified &&
                evidence.standbyRecoveryVerified && evidence.networkWakeVerified
        )
    }
}
