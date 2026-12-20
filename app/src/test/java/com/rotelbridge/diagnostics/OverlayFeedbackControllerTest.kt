package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class OverlayFeedbackControllerTest {
    @Test fun lossHidesAndRecoveryNotifiesOnce() {
        var shown = 0
        var hidden = 0
        var restored = 0
        val controller = OverlayFeedbackController({ shown++ }, { hidden++ }, { restored++ })
        val scale = VolumeScale(0, 96, "step")
        val active = AmplifierSessionStatus(ControlPhase.ACTIVE, ControlSettings(volume = true),
            AmplifierStatus(volume = 20))
        controller.update(active, scale, 0)
        controller.update(active, scale, 100)
        assertEquals(1, shown)
        controller.update(active.copy(phase = ControlPhase.UNAVAILABLE, observed = null), scale, 200)
        assertEquals(1, hidden)
        controller.update(active.copy(phase = ControlPhase.RECOVERING, observed = null), scale, 300)
        controller.update(active.copy(observed = null), scale, 400)
        controller.update(active.copy(observed = null), scale, 500)
        assertEquals(1, restored)
        assertEquals(1, shown)
    }

    @Test fun resetDoesNotReportRecoveryForNewTarget() {
        var restored = 0
        val controller = OverlayFeedbackController({}, {}, { restored++ })
        controller.update(AmplifierSessionStatus(ControlPhase.UNAVAILABLE, ControlSettings(), null), null, 0)
        controller.reset()
        controller.update(AmplifierSessionStatus(ControlPhase.ACTIVE, ControlSettings(), null), null, 100)
        assertEquals(0, restored)
    }
}
