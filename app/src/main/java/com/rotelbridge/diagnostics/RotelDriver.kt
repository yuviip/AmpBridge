package com.rotelbridge.diagnostics

/** Candidate adapter; protocol and physical admission remain unverified. */
internal class RotelDriver(
    host: String,
    private val read: () -> RotelStatusProbe.Status = { RotelStatusProbe.read(host) },
    private val send: ((RotelFeedbackTransport.Operation) -> RotelFeedbackTransport.Outcome)? = null,
    private val runtimeIdentity: EndpointRecoveryAdmission.Identity? = null,
    private val runtimeGate: DiagnosticProbeGate? = null,
    private val maySend: (AmplifierCommand) -> Boolean = { true },
    private val readField: ((RotelStatusProbe.Field) -> String?)? = null
) : AmplifierDriver {
    private val transport = if (send == null) RotelFeedbackTransport.privateLan(host) else null
    override val descriptor = DeviceDescriptor(
        "rotel-rc1590mkii", "Rotel RC-1590MKII", host.trim(),
        AmplifierCommand.entries.toSet(), VolumeScale(0,96,"step"), runtimeIdentity
    )
    override fun readStatus(): AmplifierStatus {
        val s = read()
        return AmplifierStatus(s.volume?.toIntOrNull()?.takeIf { descriptor.volumeScale!!.contains(it) },
            when(s.mute) { "on" -> true; "off" -> false; else -> null },
            when(s.power) { "on" -> true; "standby" -> false; else -> null })
    }
    override fun sendOnce(command: AmplifierCommand): AmplifierOutcome {
        if (command !in descriptor.capabilities) return AmplifierOutcome.Unsupported
        val op = when(command) {
            AmplifierCommand.VOLUME_UP -> RotelFeedbackTransport.Operation.UP
            AmplifierCommand.VOLUME_DOWN -> RotelFeedbackTransport.Operation.DOWN
            AmplifierCommand.TOGGLE_MUTE -> RotelFeedbackTransport.Operation.MUTE
            AmplifierCommand.POWER_ON -> RotelFeedbackTransport.Operation.ON
            AmplifierCommand.POWER_OFF -> RotelFeedbackTransport.Operation.OFF
        }
        val gate = runtimeGate
        if (gate != null && !gate.acquire()) return AmplifierOutcome.Uncertain
        try {
            if (Thread.currentThread().isInterrupted || !maySend(command)) return AmplifierOutcome.Unsupported
            val outcome = send?.invoke(op) ?: transport!!.sendGuarded(op) { maySend(command) }
        if (outcome !is RotelFeedbackTransport.Outcome.Observed) return AmplifierOutcome.Uncertain
        val frame = outcome.frame
        val status = when(command) {
            AmplifierCommand.VOLUME_UP, AmplifierCommand.VOLUME_DOWN -> AmplifierStatus(volume =
                RotelStatusProbe.parse(RotelStatusProbe.Field.VOLUME,frame)?.toIntOrNull() ?: return AmplifierOutcome.Uncertain)
            AmplifierCommand.TOGGLE_MUTE -> AmplifierStatus(muted = when(frame) {
                "mute=on" -> true; "mute=off" -> false; else -> return AmplifierOutcome.Uncertain })
            AmplifierCommand.POWER_ON -> if(frame == "power=on") AmplifierStatus(poweredOn=true) else return AmplifierOutcome.Uncertain
            AmplifierCommand.POWER_OFF -> if(frame == "power=standby") AmplifierStatus(poweredOn=false) else return AmplifierOutcome.Uncertain
        }
        // A matching unsolicited frame is not a command acknowledgement. Require independent readback.
        if (command in setOf(AmplifierCommand.VOLUME_UP, AmplifierCommand.VOLUME_DOWN, AmplifierCommand.TOGGLE_MUTE)) {
            if (Thread.currentThread().isInterrupted || !maySend(command)) return AmplifierOutcome.Uncertain
            val field = if (command == AmplifierCommand.TOGGLE_MUTE) RotelStatusProbe.Field.MUTE else RotelStatusProbe.Field.VOLUME
            val reader = readField
            val current = if (reader == null) readStatus() else {
                val value = reader(field)
                when (field) {
                    RotelStatusProbe.Field.VOLUME -> AmplifierStatus(volume = value?.toIntOrNull()?.takeIf { descriptor.volumeScale!!.contains(it) })
                    RotelStatusProbe.Field.MUTE -> AmplifierStatus(muted = when (value) { "on" -> true; "off" -> false; else -> null })
                    RotelStatusProbe.Field.POWER -> AmplifierStatus()
                }
            }
            if (!RotelReadbackAgreement.matches(status, current)) return AmplifierOutcome.Uncertain
            if (Thread.currentThread().isInterrupted || !maySend(command)) return AmplifierOutcome.Uncertain
        }
        return AmplifierOutcome.Observed(status)
        } catch (_: Exception) {
            return AmplifierOutcome.Uncertain
        } finally { gate?.release() }
    }
}
