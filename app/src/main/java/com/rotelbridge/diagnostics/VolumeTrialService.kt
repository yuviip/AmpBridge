package com.rotelbridge.diagnostics

import android.app.Service
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock

/** User-started, bounded, non-sticky trial. No network, wake locks or audio writes. */
class VolumeTrialService : Service() {
    companion object {
        const val FILE = "volume_trial_v1"
        @Volatile internal var active: VolumeTrial? = null
            private set
        @Volatile internal var deadline = 0L
            private set
        // Odd means the trial screen is resumed. One atomic read per sample.
        @Volatile private var epoch = 0L
        internal fun screen(visible: Boolean) {
            if ((epoch % 2L == 1L) != visible) epoch++
        }
    }

    private val main = Handler(android.os.Looper.getMainLooper())
    private var thread: HandlerThread? = null
    private var trial: VolumeTrial? = null
    @Volatile private var lastSaved = 0L
    private fun save(state: Int) {
        val t = trial ?: return
        val now = SystemClock.elapsedRealtime()
        lastSaved = now
        getSharedPreferences(FILE, MODE_PRIVATE).edit()
            .putString("report", t.report(now)).putInt("state", state).apply()
    }
    override fun onBind(intent: Intent?) = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (trial != null) return START_NOT_STICKY
        val audio = getSystemService(AudioManager::class.java)
        val start = SystemClock.elapsedRealtime()
        val t = VolumeTrial(start)
        trial = t
        deadline = start + 90000L
        active = t
        save(1)
        val worker = HandlerThread("AmpBridgeVolumeTrial").also { it.start() }
        thread = worker
        val handler = Handler(worker.looper)
        main.postDelayed({ stopSelf() }, 90000L)
        handler.post(object : Runnable {
            override fun run() {
                if (active !== t) return
                if (t.expired(SystemClock.elapsedRealtime())) {
                    main.post { if (active === t) stopSelf() }
                    return
                }
                val stamp = epoch
                val reading = try {
                    val a = requireNotNull(audio)
                    val stream = AudioManager.STREAM_MUSIC
                    val muted = a.isStreamMute(stream)
                    val value = a.getStreamVolume(stream)
                    val min = if (Build.VERSION.SDK_INT >= 28) a.getStreamMinVolume(stream) else null
                    VolumeTrial.Reading(value, muted, min, a.getStreamMaxVolume(stream), a.isVolumeFixed)
                } catch (_: Exception) { null }
                val now = SystemClock.elapsedRealtime()
                if (active !== t) return
                if (stamp == epoch) t.record(now, stamp % 2L == 1L, stamp, reading)
                if (now - lastSaved >= 2000L) main.post { if (active === t) save(1) }
                handler.postDelayed(this, 100L)
            }
        })
        return START_NOT_STICKY
    }
    override fun onDestroy() {
        main.removeCallbacksAndMessages(null)
        if (active === trial) active = null
        thread?.quit()
        save(if (SystemClock.elapsedRealtime() >= deadline) 2 else 3)
        trial = null
        super.onDestroy()
    }
}
