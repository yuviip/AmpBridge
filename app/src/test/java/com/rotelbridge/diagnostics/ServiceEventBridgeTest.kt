package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*

class ServiceEventBridgeTest {
    @Test fun lockedAdapterNeverConsumesKeys() {
        ServiceEventBridge().use { bridge ->
            VolumeCommand.entries.forEach {
                assertFalse(bridge.key(it, true, 0, 1000))
                assertFalse(bridge.key(it, false, 0, 1100))
            }
            bridge.power(TvPowerState.AWAKE)
            bridge.power(TvPowerState.STANDBY)
            bridge.reset()
            assertFalse(bridge.key(VolumeCommand.UP, true, 0, 2000))
        }
    }
}
