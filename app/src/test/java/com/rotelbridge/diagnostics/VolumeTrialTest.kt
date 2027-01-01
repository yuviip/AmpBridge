package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class VolumeTrialTest {
    private val t = VolumeTrial(0)
    private fun read(ms: Long, level: Int, mute: Boolean = false, epoch: Long = 1) =
        t.record(ms, epoch % 2L == 1L, epoch, VolumeTrial.Reading(level, mute, 0, 100, false))

    @Test fun muteIsNotVolumeAndStepsAreRelative() {
        read(0, 12); read(100, 10); read(200, 12); read(300, 0, true); read(400, 12)
        assertTrue(t.report(400).contains("+1  -1  mute=2"))
    }
    @Test fun transitionsAndGapsNeverCreateChanges() {
        read(0, 2); read(100, 70, epoch = 2); read(200, 71, epoch = 2)
        read(1000, 1, epoch = 2); read(1100, 80, epoch = 4)
        val bg = t.report(1100).lines().single { it.startsWith("BG") }
        assertTrue(bg.contains("+1  -0  mute=0  gaps=1"))
    }
    @Test fun noChangesAcrossFailedSamples() {
        read(100, 5); t.record(200, true, 1, null); read(300, 6)
        assertTrue(t.report(300).contains("+0  -0  mute=0  gaps=0  err=1"))
    }
    @Test fun boundedTraceAndDeadline() {
        for (i in 0..30) read(100L*i, i)
        assertFalse(t.expired(89999))
        assertTrue(t.expired(90000))
        read(90000, 60)
        val result = t.report(90000)
        assertFalse(result.contains("0:F0 "))
        assertTrue(result.contains("30:F30"))
        assertTrue(result.contains("last=30 "))
        assertTrue(result.contains("gaps total=1"))
    }
}
