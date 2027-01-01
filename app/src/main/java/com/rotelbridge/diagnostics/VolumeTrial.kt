package com.rotelbridge.diagnostics

/** Read-only observations. Never derive commands or key ownership from volume deltas. */
internal class VolumeTrial(private val start: Long) {
    data class Reading(val level: Int, val mute: Boolean, val min: Int?, val max: Int, val fixed: Boolean)
    private class Window {
        var count = 0
        var span = 0L
        var up = 0
        var down = 0
        var toggles = 0
        var gaps = 0
        var errors = 0
        var last: Reading? = null
        fun line(label: String): String {
            val value = last?.let { "${it.level} ${if (it.mute) "M" else "U"}" } ?: "?"
            return "$label  ${span/1000}s  n=$count  last=$value  +$up  -$down  mute=$toggles  gaps=$gaps  err=$errors"
        }
    }
    private val fg = Window()
    private val bg = Window()
    private val trace = java.util.ArrayDeque<String>()
    private var lastAt = start
    private var lastWindow: Window? = null
    private var lastEpoch = -1L
    private var prior: Reading? = null
    private var latest: Reading? = null
    private var keyDowns = 0
    private var keyUps = 0
    private var repeats = 0
    private var lost = 0
    fun expired(now: Long) = now - start >= 90000L
    @Synchronized fun key(down: Boolean, repeat: Boolean) {
        if (!down) keyUps++ else if (repeat) repeats++ else keyDowns++
    }
    @Synchronized fun record(now: Long, foreground: Boolean, epoch: Long, sample: Reading?) {
        if (now < lastAt || expired(now)) return
        val w = if (foreground) fg else bg
        val elapsed = now - lastAt
        val gap = elapsed > 500
        if (gap) { w.gaps++; lost++ }
        val previous = prior.takeIf { !gap && w === lastWindow && lastEpoch == epoch }
        lastAt = now
        lastWindow = w
        lastEpoch = epoch
        prior = sample
        if (sample == null) { w.errors++; return }
        latest = sample
        w.last = sample
        w.count++
        if (previous != null) {
            w.span += elapsed
            // A muted stream can report zero. Do not mislabel mute as a volume change.
            if (previous.mute != sample.mute) w.toggles++
            else if (!sample.mute && previous.max == sample.max && previous.min == sample.min &&
                previous.fixed == sample.fixed) {
                if (sample.level > previous.level) w.up++
                if (sample.level < previous.level) w.down++
            }
        }
        if (previous != sample) {
            if (trace.size >= 10) trace.removeFirst()
            val tag = if (foreground) "F" else "B"
            trace.addLast("${(now-start)/100}:$tag${sample.level}${if (sample.mute) "M" else ""}")
        }
    }
    @Synchronized fun report(now: Long): String {
        val meta = latest?.let { "range=${it.min ?: "?"}..${it.max}   fixed=${it.fixed}" } ?: "No valid reading"
        val tail = if (now - lastAt > 500) 1 else 0
        return "AmpBridge 0.1.4    MUSIC    $meta\n" +
            fg.line("FG") + "\n" + bg.line("BG") + "\n" +
            "Volume keys (FG)  down=$keyDowns  repeat=$repeats  up=$keyUps   gaps total=${lost+tail}\n" +
            "Last changes (0.1s:screen/level, M=muted)\n" +
            trace.toList().chunked(5).joinToString("\n") { it.joinToString("  ") }
    }
}
