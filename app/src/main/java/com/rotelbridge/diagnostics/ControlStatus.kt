package com.rotelbridge.diagnostics

internal enum class ControlPhase {
    LOCKED, DISABLED, CHECKING, ACTIVE, RECOVERING, UNAVAILABLE
}

internal data class ControlStatus(
    val phase: ControlPhase = ControlPhase.LOCKED,
    val capabilities: ControlSettings = ControlSettings(),
    val lastObservedFrame: String? = null
) {
    fun headline(): String = when (phase) {
        ControlPhase.LOCKED -> "Live control locked — physical acceptance required"
        ControlPhase.DISABLED -> "Control disabled"
        ControlPhase.CHECKING -> "Checking amplifier connection"
        ControlPhase.ACTIVE -> "Rotel control active"
        ControlPhase.RECOVERING -> "Control paused — checking connection"
        ControlPhase.UNAVAILABLE -> "Control unavailable — check connection"
    }

    fun detail(): String {
        if (phase != ControlPhase.ACTIVE) return "New gestures use normal TV behavior"
        val names = buildList {
            if (capabilities.volume) add("Volume")
            if (capabilities.mute) add("Mute")
            if (capabilities.powerOn) add("Power on")
            if (capabilities.powerOff) add("Standby")
        }
        return "Enabled: " + names.joinToString(", ").ifEmpty { "none" } +
            (lastObservedFrame?.let { "\nLast observed response: " + it } ?: "")
    }
}
