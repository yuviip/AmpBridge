package com.rotelbridge.diagnostics

import com.rotelbridge.diagnostics.RotelFeedbackTransport.Operation

internal data class ControlSettings(
    val volume: Boolean = false,
    val mute: Boolean = false,
    val powerOn: Boolean = false,
    val powerOff: Boolean = false
) {
    fun operations(): Set<Operation> = buildSet {
        if (volume) { add(Operation.UP); add(Operation.DOWN) }
        if (mute) add(Operation.MUTE)
        if (powerOn) add(Operation.ON)
        if (powerOff) add(Operation.OFF)
    }
}

/** Legacy fixture facade; no service activation. */
internal class UnifiedControlEngine(send: (Operation) -> RotelFeedbackTransport.Outcome) : AutoCloseable {
    private val core = ControlEngineCore<String>(
        { command ->
            val op = when(command) {
                AmplifierCommand.VOLUME_UP -> Operation.UP
                AmplifierCommand.VOLUME_DOWN -> Operation.DOWN
                AmplifierCommand.TOGGLE_MUTE -> Operation.MUTE
                AmplifierCommand.POWER_ON -> Operation.ON
                AmplifierCommand.POWER_OFF -> Operation.OFF
            }
            (send(op) as? RotelFeedbackTransport.Outcome.Observed)?.frame
        },
        { true }
    )
    fun armAfterVerifiedAdmission(config: ControlSettings) = core.armAfterVerifiedAdmission(
        AmplifierControlSettings(config.volume,config.mute,config.powerOn,config.powerOff))
    fun key(command: VolumeCommand, down: Boolean, repeat: Int, nowMs: Long) = core.key(command,down,repeat,nowMs)
    fun powerState(state: TvPowerState) = core.powerState(state)
    fun disable() = core.disable()
    fun snapshot(): UnifiedCommandDispatcher.Snapshot = core.snapshot().let {
        UnifiedCommandDispatcher.Snapshot(it.armed,it.busy,it.lastStatus)
    }
    override fun close() = core.close()
}
