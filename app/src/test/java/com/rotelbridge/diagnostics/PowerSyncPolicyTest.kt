package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*

class PowerSyncPolicyTest {
    private val p = PowerSyncPolicy()

    @Test fun disabledByDefault() {
        p.observe(TvPowerState.AWAKE)
        assertNull(p.observe(TvPowerState.STANDBY))
        assertNull(p.observe(TvPowerState.AWAKE))
    }

    @Test fun initialObservationNeverCommandsPower() {
        p.configure(true, true)
        assertNull(p.observe(TvPowerState.AWAKE))
        assertEquals(PowerIntent.OFF, p.observe(TvPowerState.STANDBY))
        assertNull(p.observe(TvPowerState.STANDBY))
        assertEquals(PowerIntent.ON, p.observe(TvPowerState.AWAKE))
    }

    @Test fun independentOptIn() {
        p.configure(false, true)
        p.observe(TvPowerState.AWAKE)
        assertEquals(PowerIntent.OFF, p.observe(TvPowerState.STANDBY))
        assertNull(p.observe(TvPowerState.AWAKE))
        p.configure(true, false)
        p.observe(TvPowerState.AWAKE)
        assertNull(p.observe(TvPowerState.STANDBY))
        assertEquals(PowerIntent.ON, p.observe(TvPowerState.AWAKE))
    }

    @Test fun unknownStateRequiresNewBaseline() {
        p.configure(true, true)
        p.observe(TvPowerState.AWAKE)
        assertNull(p.observe(TvPowerState.UNKNOWN))
        assertNull(p.observe(TvPowerState.STANDBY))
        assertEquals(PowerIntent.ON, p.observe(TvPowerState.AWAKE))
    }

    @Test fun reconfigureResetsBaseline() {
        p.configure(true, true)
        p.observe(TvPowerState.STANDBY)
        p.configure(true, true)
        assertNull(p.observe(TvPowerState.AWAKE))
    }
}
