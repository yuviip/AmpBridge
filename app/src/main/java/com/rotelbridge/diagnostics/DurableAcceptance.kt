package com.rotelbridge.diagnostics

/** Durable local acceptance history, not a live authorization token. */
internal data class DurableAcceptance(val version: Int, val target: RuntimeTarget) {
    fun matches(current: RuntimeTarget): Boolean = version == VERSION && target == current

    companion object {
        const val VERSION = 1
        fun capture(target: RuntimeTarget, receipt: AcceptanceReceipt): DurableAcceptance? =
            if (RuntimeIdentity.fromReceipt(target, receipt) != null) DurableAcceptance(VERSION, target) else null

        fun restore(record: DurableAcceptance, current: RuntimeTarget,
                    observation: Pair<RuntimeTarget, AmplifierStatus>?): AcceptanceReceipt? {
            if (!record.matches(current) || observation == null || observation.first != current) return null
            val status = observation.second
            if (status.volume?.let { it in 0..96 } != true || status.muted == null || status.poweredOn != true) return null
            val session = PhysicalAdmissionSession(current, physical = true)
            if (!session.approve(true) || !session.verifyEndpoint(current, true)) return null
            for (command in VolumeCommand.entries)
                if (!session.record(command, current, true, true)) return null
            return AcceptanceReceipt.issue(current, session)
        }
    }
}
