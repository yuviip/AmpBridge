package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class BoundedStartupHistoryTest {
    @Test fun retainsNewest64Entries() {
        var history = ""
        repeat(100) { history = BoundedStartupHistory.append(history, "event-$it") }
        assertEquals(64, history.lines().size)
        assertEquals("event-36", history.lines().first())
        assertEquals("event-99", history.lines().last())
    }

    @Test fun boundsAndNormalizesEntries() {
        val history = BoundedStartupHistory.append("old", "a\nb\r" + "x".repeat(500))
        assertEquals(2, history.lines().size)
        assertEquals(160, history.lines().last().length)
        assertTrue(history.lines().last().startsWith("a b "))
    }
}
