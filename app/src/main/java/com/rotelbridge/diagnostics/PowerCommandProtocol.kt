package com.rotelbridge.diagnostics

/** Rotel RC-1590MKII protocol V2.0, sections 1 and 2.
 * No live transport wiring. A matching report is not proof of causality.
 */
internal object PowerCommandProtocol {
    fun encode(intent: PowerIntent): String = when (intent) {
        PowerIntent.ON -> "power_on!"
        PowerIntent.OFF -> "power_off!"
    }

    fun matches(intent: PowerIntent, frame: String): Boolean = when (intent) {
        PowerIntent.ON -> frame == "power=on\$"
        PowerIntent.OFF -> frame == "power=standby\$"
    }

    fun parseStatus(frame: String): PowerIntent? = when (frame) {
        "power=on\$" -> PowerIntent.ON
        "power=standby\$" -> PowerIntent.OFF
        else -> null
    }
}
