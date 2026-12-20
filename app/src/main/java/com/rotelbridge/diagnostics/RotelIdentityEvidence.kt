package com.rotelbridge.diagnostics

/** Protocol evidence only; never grants control admission. */
internal object RotelIdentityEvidence {
    fun model(frame: String): String? =
        frame.removePrefix("model=").takeIf {
            frame.startsWith("model=") && it.length in 1..64 &&
                it.all { c -> c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' || c == '-' || c == ' ' }
        }

    fun mac(frame: String): String? {
        if (!frame.startsWith("mac=")) return null
        val value = frame.removePrefix("mac=")
        if (!Regex("[0-9a-fA-F]{12}").matches(value)) return null
        val normalized = value.uppercase(java.util.Locale.ROOT)
        if (normalized == "000000000000" || normalized == "FFFFFFFFFFFF") return null
        if (normalized.substring(0,2).toInt(16) and 1 != 0) return null
        return normalized
    }
}
