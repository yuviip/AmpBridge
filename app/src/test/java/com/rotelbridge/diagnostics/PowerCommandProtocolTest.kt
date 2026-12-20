package com.rotelbridge.diagnostics

import org.junit.Test
import org.junit.Assert.*

class PowerCommandProtocolTest {
    @Test fun exactCommands() {
        assertEquals("power_on!", PowerCommandProtocol.encode(PowerIntent.ON))
        assertEquals("power_off!", PowerCommandProtocol.encode(PowerIntent.OFF))
    }
    @Test fun matchingResponses() {
        assertTrue(PowerCommandProtocol.matches(PowerIntent.ON, "power=on\$"))
        assertTrue(PowerCommandProtocol.matches(PowerIntent.OFF, "power=standby\$"))
        assertFalse(PowerCommandProtocol.matches(PowerIntent.ON, "power=standby\$"))
    }
    @Test fun strictStatus() {
        assertEquals(PowerIntent.ON, PowerCommandProtocol.parseStatus("power=on\$"))
        assertEquals(PowerIntent.OFF, PowerCommandProtocol.parseStatus("power=standby\$"))
        assertNull(PowerCommandProtocol.parseStatus("power=on!"))
        assertNull(PowerCommandProtocol.parseStatus("volume=20\$"))
    }
}
