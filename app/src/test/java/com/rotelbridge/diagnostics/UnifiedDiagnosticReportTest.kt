package com.rotelbridge.diagnostics

import org.junit.Assert.assertTrue
import org.junit.Test

class UnifiedDiagnosticReportTest {
    @Test fun includesVersionAndIndependentSnapshots() {
        val report = UnifiedDiagnosticReport.compose("Registered: true", "No exits", "14", "2026-07-05", "0.1.1")
        for (value in listOf("v1", "0.1.1", "14", "2026-07-05", "Registered: true", "No exits", "not proof"))
            assertTrue(report.contains(value))
    }
}
