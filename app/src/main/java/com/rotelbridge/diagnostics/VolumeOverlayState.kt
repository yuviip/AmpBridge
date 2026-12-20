package com.rotelbridge.diagnostics

/** Presentation only. Caller supplies fresh feedback from the current session. */
internal class VolumeOverlayState(private val timeoutMs: Long = 3000L) {
    init { require(timeoutMs > 0) }
    data class Frame(val volume: Int?, val fraction: Float?, val muted: Boolean?, val expiresAt: Long)
    private var frame: Frame? = null

    fun observe(status: AmplifierStatus, scale: VolumeScale?, nowMs: Long): Frame? {
        val volume = status.volume?.takeIf { scale?.contains(it) == true }
        val muted = status.muted
        if (volume == null && muted == null) return current(nowMs)
        val fraction = if (volume != null && scale != null)
            ((volume.toDouble() - scale.minimum) / (scale.maximum.toDouble() - scale.minimum)).toFloat()
        else null
        // Partial feedback replaces the frame; never infer missing fields.
        return Frame(volume, fraction, muted, nowMs + timeoutMs).also { frame = it }
    }

    fun current(nowMs: Long): Frame? {
        if (frame?.let { nowMs >= it.expiresAt } == true) clear()
        return frame
    }

    fun clear() { frame = null }
}
