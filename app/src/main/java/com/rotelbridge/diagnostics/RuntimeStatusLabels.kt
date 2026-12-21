package com.rotelbridge.diagnostics

internal object RuntimeStatusLabels {
    fun label(phase: ControlPhase): Int = when (phase) {
        ControlPhase.LOCKED -> R.string.runtime_status_locked
        ControlPhase.DISABLED -> R.string.runtime_status_disabled
        ControlPhase.CHECKING -> R.string.runtime_status_checking
        ControlPhase.ACTIVE -> R.string.runtime_status_active
        ControlPhase.RECOVERING -> R.string.runtime_status_recovering
        ControlPhase.UNAVAILABLE -> R.string.runtime_status_unavailable
    }
}
