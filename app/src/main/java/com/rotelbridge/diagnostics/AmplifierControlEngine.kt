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

/** Candidate engine only. Caller must independently establish physical admission.
 * No Android service or persistent activation wiring.
 */
internal class AmplifierControlEngine(
    private val driver: AmplifierDriver
) : AutoCloseable {
    private val dispatcher = AmplifierCommandDispatcher(driver::sendOnce)
    private val volume = VolumeRoutingPolicy()
    private val power = PowerSyncPolicy()
    private var settings = AmplifierControlSettings()

    @Synchronized fun armAfterVerifiedAdmission(config: AmplifierControlSettings): Boolean {
        disable()
        if (!driver.descriptor.capabilities.containsAll(config.operations())) return false
        if (!dispatcher.armAfterVerifiedAdmission(config.operations())) return false
        settings = config
        volume.configure(config.volume || config.mute, true)
        power.configure(config.powerOn, config.powerOff)
        return true
    }

    @Synchronized fun key(command: VolumeCommand, down: Boolean, repeat: Int, nowMs: Long): Boolean {
        if (!dispatcher.snapshot().armed) { disable(); return false }
        val op = when (command) {
            VolumeCommand.UP -> Operation.VOLUME_UP
            VolumeCommand.DOWN -> Operation.VOLUME_DOWN
            VolumeCommand.MUTE -> Operation.TOGGLE_MUTE
        }
        if (op !in settings.operations()) return false
        if (volume.event(command, down, repeat, nowMs) == null) return false
        return dispatcher.offer(op)
    }

    @Synchronized fun powerState(state: TvPowerState): Boolean {
        if (!dispatcher.snapshot().armed) { disable(); return false }
        val intent = power.observe(state) ?: return false
        val accepted = dispatcher.offer(if (intent == PowerIntent.ON) Operation.POWER_ON else Operation.POWER_OFF)
        // A missed transition must not silently leave synchronization armed.
        if (!accepted) disable()
        return accepted
    }

    @Synchronized fun disable() {
        settings = AmplifierControlSettings()
        volume.configure(false, false)
        power.configure(false, false)
        dispatcher.disable()
    }

    @Synchronized fun snapshot() = dispatcher.snapshot()

    @Synchronized override fun close() {
        disable()
        dispatcher.close()
    }
}
