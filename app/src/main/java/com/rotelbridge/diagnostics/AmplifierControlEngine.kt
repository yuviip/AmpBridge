package com.rotelbridge.diagnostics

import com.rotelbridge.diagnostics.AmplifierCommand as Operation

internal data class AmplifierControlSettings(
    val volume: Boolean = false,
    val mute: Boolean = false,
    val powerOn: Boolean = false,
    val powerOff: Boolean = false
) {
    fun operations(): Set<Operation> = buildSet {
        if (volume) { add(Operation.VOLUME_UP); add(Operation.VOLUME_DOWN) }
        if (mute) add(Operation.TOGGLE_MUTE)
        if (powerOn) add(Operation.POWER_ON)
        if (powerOff) add(Operation.POWER_OFF)
    }
}

/** Driver-backed facade; no service activation. */
internal class AmplifierControlEngine(driver: AmplifierDriver) : AutoCloseable {
    private val core = ControlEngineCore(
        { command -> (driver.sendOnce(command) as? AmplifierOutcome.Observed)?.status },
        { commands -> driver.descriptor.capabilities.containsAll(commands) }
    )
    fun armAfterVerifiedAdmission(config: AmplifierControlSettings) = core.armAfterVerifiedAdmission(config)
    fun key(command: VolumeCommand, down: Boolean, repeat: Int, nowMs: Long) = core.key(command,down,repeat,nowMs)
    fun powerState(state: TvPowerState) = core.powerState(state)
    fun disable() = core.disable()
    fun snapshot() = core.snapshot()
    override fun close() = core.close()
}
