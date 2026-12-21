package com.rotelbridge.diagnostics

import android.accessibilityservice.AccessibilityService
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.util.Log

class VolumeDiagnosticService : AccessibilityService() {
    companion object {
        // Accessed only on the Android main thread; no Activity reference retained.
        private var statusReader: (() -> AmplifierSessionStatus?)? = null
        internal fun currentStatus(): AmplifierSessionStatus? = statusReader?.invoke()
    }
    private var registered = false
    private var startupReady = false
    private var restoreGeneration = 0L
    private var restoreExecutor: java.util.concurrent.ExecutorService? = null
    private var restoreTask: java.util.concurrent.Future<*>? = null
    private var runtime: AmplifierServiceRuntime? = null
    private var recoveryRunner: AmplifierRecoveryRunner? = null
    private var overlayHandler: android.os.Handler? = null
    private var overlay: VolumeOverlayView? = null
    private var overlayScale: VolumeScale? = null
    private var reconnectToast: android.widget.Toast? = null
    private val feedback = OverlayFeedbackController(
        { frame -> overlay?.show(frame) },
        { overlay?.clear(); reconnectToast?.cancel(); reconnectToast = null },
        {
            reconnectToast?.cancel()
            reconnectToast = android.widget.Toast.makeText(this, R.string.osd_reconnected,
                android.widget.Toast.LENGTH_SHORT).also { it.show() }
        }
    )
    private val overlayTick = object : Runnable {
        override fun run() {
            if (!SetupKeyCapture.connected || overlay == null) return
            val active = runtime ?: return
            feedback.update(active.status(), overlayScale, android.os.SystemClock.elapsedRealtime())
            overlayHandler?.postDelayed(this, 100L)
        }
    }
    private fun cleanupStep(stage: String, action: () -> Unit): Boolean =
        ServiceCleanup.attempt(stage, action) { name, failure ->
            ServiceStartupTrace.record(this, "Cleanup error: $name ${failure.javaClass.simpleName}")
        }

    private fun resetSession(): Boolean {
        restoreGeneration++
        val task = restoreTask.also { restoreTask = null }
        val runner = recoveryRunner.also { recoveryRunner = null }
        val view = overlay
        val toast = reconnectToast
        var ok = true
        fun step(name: String, action: () -> Unit) {
            if (!cleanupStep(name, action)) ok = false
        }
        step("runtime reset") { runtime?.reset() }
        step("restore cancel") { task?.cancel(true) }
        step("overlay callback") { overlayHandler?.removeCallbacks(overlayTick) }
        step("recovery close") { runner?.close() }
        step("feedback reset") { feedback.reset() }
        overlay = null
        overlayScale = null
        reconnectToast = null
        step("overlay close") { view?.close() }
        step("toast cancel") { toast?.cancel() }
        return ok
    }
    private val preferencesChanged = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        try {
            RuntimeAdmissionStore.clear()
            if (startupReady && SetupKeyCapture.connected) reloadSafely()
        } catch (e: Exception) {
            disconnect()
            ServiceStartupTrace.record(this, "Preference error: " + e.javaClass.simpleName)
        }
    }
    private fun reloadSafely() {
        try { reloadLockedSession() } catch (e: Exception) {
            disconnect()
            ServiceStartupTrace.record(this, "Reload error: " + e.javaClass.simpleName)
        }
    }
    private fun reloadLockedSession() {
        val active = runtime ?: return
        check(resetSession()) { "Session cleanup failed" }
        val target = RuntimePreferences.target(this) ?: return
        val binding = RuntimeAdmissionStore.binding(target)
        if (binding == null) restoreAcceptance(target, restoreGeneration)
        val driver = binding?.driver ?: RotelDriver(target.host)
        active.replace(driver, RuntimePreferences.requested(this), binding?.evidence() ?: AdmissionEvidence())
        overlayScale = driver.descriptor.volumeScale
        overlay = VolumeOverlayView(this)
        overlayHandler?.post(overlayTick)
        if (binding != null) {
            recoveryRunner = AmplifierRecoveryRunner(active, { binding.observe() },
                android.os.SystemClock::elapsedRealtime)
        }
    }
    private fun restoreAcceptance(target: RuntimeTarget, token: Long) {
        val record = DurableAcceptanceStore.load(this, target) ?: return
        val request = RuntimePreferences.requested(this)
        if (!request.volume && !request.mute) return
        val executor = restoreExecutor ?: return
        val handler = overlayHandler ?: return
        restoreTask = executor.submit {
            if (Thread.currentThread().isInterrupted) return@submit
            val gate = DiagnosticProbeGate.shared
            val receipt = if (!gate.acquire()) null else try {
                DurableAcceptance.restore(record, target, AcceptanceObservation(target).read())
            } catch (_: Exception) { null } finally { gate.release() }
            val posted = handler.post {
                try {
                    if (!RestoreCallbackFence.current(token, restoreGeneration,
                            startupReady && SetupKeyCapture.connected) ||
                        RuntimePreferences.target(this) != target ||
                        DurableAcceptanceStore.load(this, target) != record) {
                        receipt?.revoke()
                    } else if (receipt != null) {
                        if (!RuntimeAdmissionStore.publish(receipt, target)) receipt.revoke()
                    } else {
                        handler.postDelayed({
                            if (RestoreCallbackFence.current(token, restoreGeneration,
                                    startupReady && SetupKeyCapture.connected)) {
                                try { restoreAcceptance(target, token) } catch (e: Exception) {
                                    disconnect()
                                    ServiceStartupTrace.record(this, "Restore retry error: " + e.javaClass.simpleName)
                                }
                            }
                        }, 5000L)
                    }
                } catch (e: Exception) {
                    disconnect()
                    cleanupStep("restore receipt revoke") { receipt?.revoke() }
                    ServiceStartupTrace.record(this, "Restore callback error: " + e.javaClass.simpleName)
                }
            }
            if (!posted) receipt?.revoke()
        }
    }
    private val screenReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context, intent: android.content.Intent) {
            if (intent.action == android.content.Intent.ACTION_SCREEN_ON ||
                intent.action == android.content.Intent.ACTION_SCREEN_OFF) {
                recordPowerSignal(intent.action ?: "unknown")
            }
        }
    }

    private fun recordPowerSignal(signal: String) {
        val pm = getSystemService(android.os.PowerManager::class.java)
        val message = "POWER_SIGNAL=$signal interactive=${pm?.isInteractive} elapsedMs=${android.os.SystemClock.elapsedRealtime()}"
        // MVP: screen signals are diagnostic only; power control is deferred.
        DiagnosticEvents.add(message)
        Log.i("RotelDiag", message)
    }

    override fun onCreate() {
        super.onCreate()
        ServiceStartupTrace.record(this, "onCreate")
    }

    override fun onDestroy() {
        disconnect()
        ServiceStartupTrace.record(this, "onDestroy")
        super.onDestroy()
    }

    private fun disconnect() {
        statusReader = null
        startupReady = false
        SetupKeyCapture.connected = false
        RuntimeAdmissionStore.onPublished = null
        cleanupStep("admission clear") { RuntimeAdmissionStore.clear() }
        resetSession()
        val executor = restoreExecutor.also { restoreExecutor = null }
        val active = runtime.also { runtime = null }
        overlayHandler = null
        cleanupStep("executor shutdown") { executor?.shutdownNow() }
        cleanupStep("runtime close") { active?.close() }
        unregisterPreferenceListeners()
        if (registered) {
            registered = false
            cleanupStep("receiver unregister") { unregisterReceiver(screenReceiver) }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() { disconnect() }
    private fun unregisterPreferenceListeners() {
        for (name in listOf("wizard_diagnostic_result", "diagnostic_settings"))
            cleanupStep("preferences unregister $name") {
                getSharedPreferences(name, MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(preferencesChanged)
            }
    }
    override fun onUnbind(intent: android.content.Intent?): Boolean {
        disconnect()
        ServiceStartupTrace.record(this, "onUnbind")
        return super.onUnbind(intent)
    }
    override fun onServiceConnected() {
        startupReady = false
        ServiceStartupTrace.record(this, "onServiceConnected entry")
        super.onServiceConnected()
        try {
        if (runtime == null) runtime = AmplifierServiceRuntime()
        ServiceStartupTrace.record(this, "runtime created")
        if (overlayHandler == null) overlayHandler = android.os.Handler(android.os.Looper.getMainLooper())
        if (restoreExecutor == null) restoreExecutor = java.util.concurrent.Executors.newSingleThreadExecutor()
        ServiceStartupTrace.record(this, "workers created")
        SetupKeyCapture.connected = true
        RuntimeAdmissionStore.onPublished = { if (startupReady && SetupKeyCapture.connected) reloadSafely() }
        unregisterPreferenceListeners()
        for (name in listOf("wizard_diagnostic_result", "diagnostic_settings"))
            getSharedPreferences(name, MODE_PRIVATE).registerOnSharedPreferenceChangeListener(preferencesChanged)
        reloadLockedSession()
        Log.i("RotelDiag", "SERVICE_CONNECTED")
        DiagnosticEvents.add("SERVICE_CONNECTED")
        if (!registered) {
            val filter = android.content.IntentFilter().apply {
                addAction(android.content.Intent.ACTION_SCREEN_ON)
                addAction(android.content.Intent.ACTION_SCREEN_OFF)
            }
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                registerReceiver(screenReceiver, filter, android.content.Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(screenReceiver, filter)
            }
            registered = true
        }
        recordPowerSignal("SERVICE_BASELINE")
        startupReady = true
        statusReader = { if (startupReady && SetupKeyCapture.connected) runtime?.status() else null }
        ServiceStartupTrace.record(this, "onServiceConnected complete")
        } catch (e: Exception) {
            disconnect()
            ServiceStartupTrace.record(this, "Startup error: " + e.javaClass.simpleName)
            Log.e("RotelDiag", "Service startup failed: " + e.javaClass.simpleName)
        }
    }
    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (!startupReady || !SetupKeyCapture.connected) return false
        if (event.keyCode in setOf(KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_VOLUME_MUTE, KeyEvent.KEYCODE_MUTE, KeyEvent.KEYCODE_POWER, KeyEvent.KEYCODE_TV_POWER)) {
            DiagnosticEvents.add("key=${KeyEvent.keyCodeToString(event.keyCode)} action=${event.action} repeat=${event.repeatCount}")
            Log.i("RotelDiag", "key=${KeyEvent.keyCodeToString(event.keyCode)} action=${event.action} repeat=${event.repeatCount}")
        }
        val command = when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> VolumeCommand.UP
            KeyEvent.KEYCODE_VOLUME_DOWN -> VolumeCommand.DOWN
            KeyEvent.KEYCODE_VOLUME_MUTE, KeyEvent.KEYCODE_MUTE -> VolumeCommand.MUTE
            else -> null
        }
        SetupKeyCapture.publish(command, event.keyCode == KeyEvent.KEYCODE_POWER || event.keyCode == KeyEvent.KEYCODE_TV_POWER, event.action == KeyEvent.ACTION_DOWN, event.repeatCount)
        if (command != null && (event.action == KeyEvent.ACTION_DOWN || event.action == KeyEvent.ACTION_UP)) {
            return runtime?.key(command, event.action == KeyEvent.ACTION_DOWN, event.repeatCount, android.os.SystemClock.elapsedRealtime()) ?: false
        }
        return false
    }
}
