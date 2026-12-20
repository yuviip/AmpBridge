package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test

class ServiceCleanupTest {
    @Test fun failedStepDoesNotPreventNextStep() {
        val events = mutableListOf<String>()
        val report: (String, Exception) -> Unit = { name, _ -> events.add(name) }
        assertFalse(ServiceCleanup.attempt("failed", { error("fixture") }, report))
        assertTrue(ServiceCleanup.attempt("next", { events.add("next") }, report))
        assertEquals(listOf("failed", "next"), events)
    }

    @Test fun reportingFailureDoesNotEscape() {
        assertFalse(ServiceCleanup.attempt("failed", { error("fixture") }, { _, _ -> error("report") }))
    }

    @Test fun successfulStepDoesNotReport() {
        assertTrue(ServiceCleanup.attempt("ok", {}, { _, _ -> fail("unexpected report") }))
    }
}
