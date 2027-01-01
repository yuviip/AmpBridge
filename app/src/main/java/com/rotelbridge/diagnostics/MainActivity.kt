package com.rotelbridge.diagnostics

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Button

class MainActivity : Activity() {
    private lateinit var selectedTarget: TextView
    private lateinit var admissionStatus: TextView
    private lateinit var acceptanceDetail: TextView
    private val statusHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val statusTick = object : Runnable {
        override fun run() {
            if (!foreground) return
            val target = RuntimePreferences.target(this@MainActivity)
            val accepted = target != null && DurableAcceptanceStore.load(this@MainActivity, target) != null
            val permission = AccessibilityPermissionSnapshot.read(this@MainActivity)
            val phase = if (permission == AccessibilityPermissionState.CONNECTED)
                VolumeDiagnosticService.currentStatus()?.phase else null
            admissionStatus.setText(when {
                permission != AccessibilityPermissionState.CONNECTED -> AccessibilityPermissionSnapshot.label(permission)
                phase != null -> RuntimeStatusLabels.label(phase)
                else -> R.string.runtime_status_not_ready
            })
            admissionStatus.setTextColor(when (phase) {
                ControlPhase.ACTIVE -> 0xff4acb92.toInt()
                ControlPhase.CHECKING, ControlPhase.RECOVERING -> 0xffeab85c.toInt()
                ControlPhase.UNAVAILABLE -> 0xffee7777.toInt()
                else -> 0xffc5ccd6.toInt()
            })
            acceptanceDetail.setText(if (accepted) R.string.product_acceptance_saved else R.string.product_locked)
            statusHandler.postDelayed(this, 1000L)
        }
    }
    @Volatile private var screenGeneration = 0L
    @Volatile private var foreground = false
    override fun onStop() {
        foreground = false
        statusHandler.removeCallbacks(statusTick)
        screenGeneration++
        super.onStop()
    }
    override fun onStart() {
        super.onStart()
        foreground = true
        statusHandler.post(statusTick)
        val target = RuntimePreferences.target(this)
        selectedTarget.text = if (target == null) getString(R.string.settings_no_target)
            else getString(R.string.settings_target, target.model, target.host)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UpdateCheckJob.schedule(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val inset = (32 * resources.displayMetrics.density).toInt()
            setPadding(inset, inset, inset, inset)
        }
        layout.addView(TextView(this).apply { setText(R.string.product_settings); textSize = 30f })
        @Suppress("DEPRECATION")
        val version = packageManager.getPackageInfo(packageName, 0).versionName ?: ""
        layout.addView(TextView(this).apply { text = version; textSize = 16f })
        selectedTarget = TextView(this).apply { textSize = 20f }
        layout.addView(selectedTarget)
        admissionStatus = TextView(this).apply { setText(R.string.product_locked); textSize = 16f }
        layout.addView(admissionStatus)
        acceptanceDetail = TextView(this).apply { textSize = 14f }
        layout.addView(acceptanceDetail)
        layout.addView(TextView(this).apply { setText(R.string.power_sync_deferred) })
        fun action(label: Int, run: () -> Unit): Button = Button(this).apply {
            setText(label)
            isFocusable = true
            minHeight = (56 * resources.displayMetrics.density).toInt()
            setOnClickListener { run() }
            layout.addView(this)
        }
        action(R.string.trial_title) {
            startActivity(Intent(this, VolumeTrialActivity::class.java))
        }.requestFocus()
        action(R.string.settings_change_target) {
            startActivity(Intent(this, SetupActivity::class.java))
        }
        action(R.string.product_accessibility) {
            DeviceSettingsNavigation.accessibility(this)
        }
        action(R.string.settings_reset) {
            android.app.AlertDialog.Builder(this)
                .setMessage(R.string.settings_reset_confirm)
                .setNegativeButton(R.string.settings_cancel, null)
                .setPositiveButton(R.string.settings_reset_action) { _, _ ->
                    RuntimeAdmissionStore.clear()
                    val controlsCleared = getSharedPreferences("diagnostic_settings", MODE_PRIVATE).edit().clear().commit()
                    val targetCleared = getSharedPreferences("wizard_diagnostic_result", MODE_PRIVATE).edit().clear().commit()
                    val acceptanceCleared = DurableAcceptanceStore.clear(this)
                    DiagnosticEvents.clear()
                    if (controlsCleared && targetCleared && acceptanceCleared) {
                        selectedTarget.setText(R.string.settings_no_target)
                    } else {
                        android.app.AlertDialog.Builder(this)
                            .setMessage(R.string.reset_storage_failed)
                            .setPositiveButton(android.R.string.ok, null).show()
                    }
                }.show()
        }
        val updateStatus = TextView(this)
        val installButton = Button(this).apply { setText(R.string.update_install); isEnabled = false }
        var selectedUpdate: UpdateManifest? = null
        layout.addView(Button(this).apply {
            setText(R.string.update_check)
            setOnClickListener {
                isEnabled = false
                installButton.isEnabled = false
                selectedUpdate = null
                Thread {
                    val result = UpdateCheck.run(applicationContext)
                    runOnUiThread {
                        if (!isDestroyed) {
                            isEnabled = true
                            selectedUpdate = if (result == UpdateCheck.Result.AVAILABLE) UpdateCheck.availableManifest() else null
                            installButton.isEnabled = selectedUpdate != null
                            updateStatus.setText(when (result) {
                                UpdateCheck.Result.NOT_CONFIGURED -> R.string.update_not_configured
                                UpdateCheck.Result.CURRENT -> R.string.update_current
                                UpdateCheck.Result.AVAILABLE -> R.string.update_available
                                UpdateCheck.Result.FAILED -> R.string.update_failed
                            })
                        }
                    }
                }.start()
            }
        })
        layout.addView(updateStatus)
        layout.addView(installButton)
        installButton.setOnClickListener {
            val manifest = selectedUpdate ?: return@setOnClickListener
            if (!packageManager.canRequestPackageInstalls()) {
                updateStatus.setText(R.string.update_permission)
                DeviceSettingsNavigation.installPermission(this)
                return@setOnClickListener
            }
            android.app.AlertDialog.Builder(this)
                .setMessage(getString(R.string.update_confirm, manifest.versionCode))
                .setNegativeButton(R.string.settings_cancel, null)
                .setPositiveButton(R.string.update_install) { _, _ ->
                    installButton.isEnabled = false
                    val token = screenGeneration
                    updateStatus.setText(R.string.update_preparing)
                    Thread {
                        var file: java.io.File? = null
                        val staged = try {
                            file = UpdateCheck.downloadAvailable(applicationContext, manifest)
                            if (!foreground || token != screenGeneration) false
                            else UpdateInstaller.stage(this@MainActivity, file, manifest)
                        } catch (_: Exception) { false }
                        finally { file?.delete() }
                        runOnUiThread {
                            if (!isDestroyed) {
                                updateStatus.setText(if (staged) R.string.update_requested else R.string.update_failed)
                                installButton.isEnabled = !staged && selectedUpdate == manifest
                            }
                        }
                    }.start()
                }.show()
        }

        action(R.string.product_diagnostics) {
            startActivity(Intent(this, DiagnosticsActivity::class.java))
        }
        setContentView(TvScreenLayout.scroll(this, layout))
    }
}
