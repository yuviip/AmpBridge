package com.rotelbridge.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Test

class SetupKeyCaptureTest {
    @Test fun onlyFreshConnectedEventsReachCurrentListener() {
        var count = 0
        val first: (VolumeCommand?, Boolean) -> Unit = { _, _ -> count += 100 }
        val second: (VolumeCommand?, Boolean) -> Unit = { _, _ -> count++ }
        try {
            SetupKeyCapture.connected = false
            SetupKeyCapture.attach(first)
            SetupKeyCapture.publish(VolumeCommand.UP, false, true, 0)
            SetupKeyCapture.connected = true
            SetupKeyCapture.attach(second)
            SetupKeyCapture.detach(first)
            SetupKeyCapture.publish(VolumeCommand.UP, false, false, 0)
            SetupKeyCapture.publish(VolumeCommand.UP, false, true, 1)
            SetupKeyCapture.publish(null, false, true, 0)
            SetupKeyCapture.publish(VolumeCommand.UP, false, true, 0)
            SetupKeyCapture.publish(null, true, true, 0)
            SetupKeyCapture.detach(second)
            SetupKeyCapture.publish(VolumeCommand.UP, false, true, 0)
            assertEquals(2, count)
        } finally {
            SetupKeyCapture.detach(first)
            SetupKeyCapture.detach(second)
            SetupKeyCapture.connected = false
        }
    }
}
