package com.rotelbridge.diagnostics

internal enum class TvPowerState { UNKNOWN, AWAKE, STANDBY }
internal enum class PowerIntent { ON, OFF }

/** Pure transition policy; no Android lifecycle or network wiring. */
internal class PowerSyncPolicy {
    private var previous = TvPowerState.UNKNOWN
    private var syncOn = false
    private var syncOff = false

    @Synchronized fun configure(on: Boolean, off: Boolean) {
        syncOn = on
        syncOff = off
        previous = TvPowerState.UNKNOWN
    }

    @Synchronized fun observe(state: TvPowerState): PowerIntent? {
        val before = previous
        previous = state
        if (before == TvPowerState.UNKNOWN || state == TvPowerState.UNKNOWN || before == state) return null
        return when (state) {
            TvPowerState.AWAKE -> if (syncOn) PowerIntent.ON else null
            TvPowerState.STANDBY -> if (syncOff) PowerIntent.OFF else null
            TvPowerState.UNKNOWN -> null
        }
    }
}
