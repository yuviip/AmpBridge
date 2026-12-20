package com.rotelbridge.diagnostics

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView

/** Main-thread renderer. Only the service may supply observed frames. */
internal class VolumeOverlayView(private val service: AccessibilityService) : AutoCloseable {
    private val wm = service.getSystemService(WindowManager::class.java)
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private var root: LinearLayout? = null
    private var closed = false
    private var animationGeneration = 0L
    private val dismiss = Runnable { hideAnimated() }
    private fun dp(n: Int) = (n * service.resources.displayMetrics.density).toInt()

    fun show(frame: VolumeOverlayState.Frame) {
        if (closed) return
        val remaining = frame.expiresAt - android.os.SystemClock.elapsedRealtime()
        if (remaining <= 0) { clear(); return }
        handler.removeCallbacks(dismiss)
        val existing = root
        val panel = existing ?: LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = android.view.View.LAYOUT_DIRECTION_LOCALE
            setPadding(dp(18), dp(12), dp(18), dp(12))
            background = GradientDrawable().apply {
                setColor(Color.argb(230, 12, 19, 30))
                cornerRadius = dp(28).toFloat()
            }
            addView(ProgressBar(service, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 1000
                progressTintList = android.content.res.ColorStateList.valueOf(Color.rgb(40, 170, 255))
            }, LinearLayout.LayoutParams(dp(150), dp(12)))
            addView(TextView(service).apply {
                setTextColor(Color.WHITE)
                textSize = 18f
                setPadding(dp(12), 0, 0, 0)
            })
        }
        val bar = panel.getChildAt(0) as ProgressBar
        bar.visibility = if (frame.fraction == null) android.view.View.GONE else android.view.View.VISIBLE
        bar.setProgress(((frame.fraction ?: 0f) * 1000).toInt(), existing != null)
        (panel.getChildAt(1) as TextView).text = when {
            frame.muted == true -> service.getString(R.string.osd_muted)
            frame.volume != null -> service.getString(R.string.osd_volume, frame.volume)
            else -> service.getString(R.string.osd_unmuted)
        }
        animationGeneration++
        panel.animate().withEndAction(null).cancel()
        if (existing == null) {
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT
            ).apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; y = dp(32) }
            try { wm.addView(panel, params) } catch (_: RuntimeException) { return }
            root = panel
            panel.alpha = 0f
            panel.translationY = dp(20).toFloat()
        }
        panel.animate().alpha(1f).translationY(0f).setDuration(180).start()
        handler.postDelayed(dismiss, remaining)
    }

    private fun hideAnimated() {
        val panel = root ?: return
        val token = ++animationGeneration
        panel.animate().alpha(0f).translationY(dp(20).toFloat()).setDuration(180)
            .withEndAction { if (root === panel && token == animationGeneration) clear() }.start()
    }

    fun clear() {
        handler.removeCallbacks(dismiss)
        val panel = root ?: return
        root = null
        animationGeneration++
        panel.animate().withEndAction(null).cancel()
        try { wm.removeViewImmediate(panel) } catch (_: RuntimeException) { }
    }

    override fun close() { closed = true; clear() }
}
