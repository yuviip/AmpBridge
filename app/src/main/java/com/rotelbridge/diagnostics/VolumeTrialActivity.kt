package com.rotelbridge.diagnostics

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class VolumeTrialActivity : Activity() {
    private val handler = Handler(android.os.Looper.getMainLooper())
    private lateinit var action: Button
    private lateinit var status: TextView
    private lateinit var report: TextView
    private val refresh = object : Runnable {
        override fun run() {
            val t = VolumeTrialService.active
            val now = SystemClock.elapsedRealtime()
            val prefs = getSharedPreferences(VolumeTrialService.FILE, MODE_PRIVATE)
            val state = prefs.getInt("state", 0)
            val remaining = ((VolumeTrialService.deadline-now+999)/1000).coerceAtLeast(0L)
            status.text = if (t != null) getString(R.string.trial_running, remaining)
                else getString(when (state) {
                    1 -> R.string.trial_interrupted
                    2 -> R.string.trial_done
                    3 -> R.string.trial_stopped
                    else -> R.string.trial_title
                })
            val label = getString(if (t != null) R.string.trial_stop else if (state == 0)
                R.string.trial_start else R.string.trial_restart)
            if (action.text.toString() != label) action.text = label
            report.text = t?.report(now) ?: prefs.getString("report", "")
            handler.postDelayed(this, 300)
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (22 * resources.displayMetrics.density).toInt()
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        fun line(size: Float) = TextView(this).apply {
            textSize = size
            setPadding(0, 6, 0, 6)
            layout.addView(this)
        }
        status = line(22f)
        line(16f).setText(R.string.trial_help)
        action = Button(this).apply {
            setOnClickListener {
                val intent = Intent(this@VolumeTrialActivity, VolumeTrialService::class.java)
                if (VolumeTrialService.active != null) stopService(intent)
                else if (text.toString() != getString(R.string.trial_stop)) {
                    try { startService(intent) } catch (_: IllegalStateException) {
                        android.widget.Toast.makeText(this@VolumeTrialActivity,
                            R.string.trial_interrupted, android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        layout.addView(action)
        report = line(17f).apply {
            textDirection = View.TEXT_DIRECTION_LTR
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        line(15f).setText(R.string.trial_legend)
        setContentView(TvScreenLayout.scroll(this, layout))
        action.requestFocus()
    }
    override fun onResume() {
        super.onResume()
        VolumeTrialService.screen(true)
        refresh.run()
    }
    override fun onPause() {
        VolumeTrialService.screen(false)
        handler.removeCallbacks(refresh)
        super.onPause()
    }
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_VOLUME_MUTE, KeyEvent.KEYCODE_MUTE ->
                if (event.action == KeyEvent.ACTION_DOWN || event.action == KeyEvent.ACTION_UP)
                    VolumeTrialService.active?.key(event.action == KeyEvent.ACTION_DOWN, event.repeatCount > 0)
        }
        return super.dispatchKeyEvent(event)
    }
}
