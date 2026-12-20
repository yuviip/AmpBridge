package com.rotelbridge.diagnostics

/** Isolate ordinary cleanup failures without swallowing fatal VM errors. */
internal object ServiceCleanup {
    fun attempt(stage: String, action: () -> Unit, report: (String, Exception) -> Unit): Boolean {
        return try {
            action()
            true
        } catch (failure: Exception) {
            try { report(stage, failure) } catch (_: Exception) { }
            false
        }
    }
}
