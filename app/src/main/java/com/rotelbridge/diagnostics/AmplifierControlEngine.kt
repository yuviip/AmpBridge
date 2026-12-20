package com.rotelbridge.diagnostics

internal data class AmplifierControlSettings(
    val volume: Boolean = false,
    val mute: Boolean = false,
    val powerOn: Boolean = false,
    val powerOff: Boolean = false
) {
    fun operations(): Set<AmplifierCommand> = buildSet {
        if (volume) { add(AmplifierCommand.VOLUME_UP); add(AmplifierCommand.VOLUME_DOWN) }
        if (mute) add(AmplifierCommand.TOGGLE_MUTE)
        if (powerOn) add(AmplifierCommand.POWER_ON)
        if (powerOff) add(AmplifierCommand.POWER_OFF)
    }
}

/** Driver-backed facade; no service activation. */
internal class AmplifierControlEngine(driver: AmplifierDriver) : AutoCloseable {
    private val core = ControlEngineCore<AmplifierStatus>(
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
