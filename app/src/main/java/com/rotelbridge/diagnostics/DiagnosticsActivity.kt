package com.rotelbridge.diagnostics

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Button

class DiagnosticsActivity : Activity() {
    private val counts = IntArray(3)
    private lateinit var keyCheck: TextView

    private fun renderCounts() {
        keyCheck.text = getString(R.string.amp_key_check, counts[0], counts[1], counts[2])
    }

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (screenStarted && event.action == android.view.KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val index = when (event.keyCode) {
                android.view.KeyEvent.KEYCODE_VOLUME_UP -> 0
                android.view.KeyEvent.KEYCODE_VOLUME_DOWN -> 1
                android.view.KeyEvent.KEYCODE_VOLUME_MUTE, android.view.KeyEvent.KEYCODE_MUTE -> 2
                else -> -1
            }
            if (index >= 0) {
                counts[index]++
                renderCounts()
            }
        }
        return super.dispatchKeyEvent(event)
    }

    @Suppress("DEPRECATION")
    private fun installEvidence(): String = try {
        val source = if (android.os.Build.VERSION.SDK_INT >= 30)
            packageManager.getInstallSourceInfo(packageName) else null
        val installer = if (android.os.Build.VERSION.SDK_INT >= 30)
            source?.installingPackageName else packageManager.getInstallerPackageName(packageName)
        val kind = if (android.os.Build.VERSION.SDK_INT >= 33) when (source?.packageSource) {
            android.content.pm.PackageInstaller.PACKAGE_SOURCE_STORE -> "store"
            android.content.pm.PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE -> "downloaded file"
            android.content.pm.PackageInstaller.PACKAGE_SOURCE_LOCAL_FILE -> "local file"
            android.content.pm.PackageInstaller.PACKAGE_SOURCE_OTHER -> "other"
            else -> "unspecified"
        } else "unknown"
        "Installer: ${installer ?: "unknown"} | Source: $kind"
    } catch (_: Exception) { "Installer: unknown" }

    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private lateinit var serviceReport: TextView
    private lateinit var history: TextView
    private lateinit var exitReport: TextView
    private var exitGeneration = 0L
    private var reportBusy = false
    private var screenStarted = false
    private var exitSnapshot: String? = null
    private lateinit var selectedTarget: TextView
    private var probeGeneration = 0L
    private val gate = DiagnosticProbeGate.shared
    private var statusBusy = false
    private var volumeBusy = false
    private val refresh = object : Runnable {
        override fun run() {
            serviceReport.text = ServiceStartupTrace.report(this@DiagnosticsActivity)
            history.text = DiagnosticEvents.snapshot().ifEmpty { getString(R.string.diag_wait_keys) }
            handler.postDelayed(this, 500)
        }
    }
    override fun onStart() {
        super.onStart()
        screenStarted = true
        exitSnapshot = null
        val target = RuntimePreferences.target(this)
        selectedTarget.text = if (target == null) getString(R.string.settings_no_target)
            else getString(R.string.settings_target, target.model, target.host)
        handler.post(refresh)
        refreshExitReport()
    }
    override fun onStop() {
        screenStarted = false
        exitSnapshot = null
        exitGeneration++
        handler.removeCallbacks(refresh)
        super.onStop()
    }

    private fun refreshExitReport() {
        if (!screenStarted) return
        exitSnapshot = null
        exitReport.setText(R.string.diag_exit_loading)
        if (reportBusy) return
        reportBusy = true
        val token = ++exitGeneration
        val context = applicationContext
        Thread {
            val report = ProcessExitDiagnostics.report(context)
            runOnUiThread {
                reportBusy = false
                if (!isDestroyed && screenStarted) {
                    if (token == exitGeneration) {
                        exitSnapshot = report
                        exitReport.text = report
                    } else {
                        refreshExitReport()
                    }
                }
            }
        }.start()
    }

    private fun currentReport(): String? {
        val exits = exitSnapshot
        if (reportBusy || exits == null) {
            android.widget.Toast.makeText(this, R.string.diag_exit_loading, android.widget.Toast.LENGTH_SHORT).show()
            return null
        }
        val primary = AccessibilityPermissionSnapshot.read(this)
        val probe = AccessibilityPermissionSnapshot.readProbe(this)
        val phase = if (primary == AccessibilityPermissionState.CONNECTED)
            VolumeDiagnosticService.currentStatus()?.phase?.name else null
        val summary = "Primary: ${primary.name} | Probe: ${probe.name}\n" +
            "Runtime: ${phase ?: "NO_SNAPSHOT"} (not a reachability check)\n"
        return UnifiedDiagnosticReport.compose(
            summary + installEvidence() + "\nForeground only (+/-/mute): " +
                counts.joinToString("/") + "\n" + ServiceStartupTrace.report(this), exits,
            android.os.Build.VERSION.RELEASE, android.os.Build.VERSION.SECURITY_PATCH,
            packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val inset = (24 * resources.displayMetrics.density).toInt()
            setPadding(inset, inset, inset, inset)
        }
        layout.addView(TextView(this).apply {
            setText(R.string.settings_title)
            textSize = 22f
        })
        layout.addView(TextView(this).apply {
            text = getString(R.string.diag_local_0)
            textSize = 16f
        })
        keyCheck = TextView(this).apply { textSize = 18f }
        renderCounts()
        layout.addView(keyCheck)
        serviceReport = TextView(this).apply { textDirection = android.view.View.TEXT_DIRECTION_LTR; textSize = 16f; text = ServiceStartupTrace.report(this@DiagnosticsActivity) }
        layout.addView(serviceReport)
        exitReport = TextView(this).apply { textDirection = android.view.View.TEXT_DIRECTION_LTR; textSize = 16f }
        layout.addView(exitReport)
        layout.addView(Button(this).apply {
            setText(R.string.diag_exit_refresh)
            setOnClickListener { refreshExitReport() }
        })
        layout.addView(Button(this).apply {
            setText(R.string.diag_copy)
            setOnClickListener {
                val report = currentReport() ?: return@setOnClickListener
                val clipboard = getSystemService(android.content.ClipboardManager::class.java)
                if (clipboard != null) {
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("AmpBridge diagnostics", report))
                    android.widget.Toast.makeText(this@DiagnosticsActivity, getString(R.string.diag_copied), android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        })
        layout.addView(Button(this).apply {
            setText(R.string.diag_photo)
            setOnClickListener {
                val report = currentReport() ?: return@setOnClickListener
                val content = TextView(this@DiagnosticsActivity).apply {
                    text = report
                    textSize = 20f
                    textDirection = android.view.View.TEXT_DIRECTION_LTR
                    setPadding(24, 16, 24, 16)
                }
                val scroll = android.widget.ScrollView(this@DiagnosticsActivity).apply {
                    isFocusable = true
                    addView(content)
                }
                android.app.AlertDialog.Builder(this@DiagnosticsActivity)
                    .setTitle(R.string.diag_photo)
                    .setView(scroll)
                    .setPositiveButton(android.R.string.ok, null)
                    .show()
                scroll.requestFocus()
            }
        })
        val preferences = getSharedPreferences("diagnostic_settings", MODE_PRIVATE)
        selectedTarget = TextView(this).apply { textSize = 18f }
        layout.addView(selectedTarget)
        layout.addView(Button(this).apply {
            setText(R.string.settings_change_target)
            setOnClickListener { startActivity(Intent(this@DiagnosticsActivity, SetupActivity::class.java)) }
        })
        layout.addView(Button(this).apply {
            setText(R.string.diag_accessibility)
            setOnClickListener { DeviceSettingsNavigation.accessibility(this@DiagnosticsActivity) }
        })
        layout.addView(Button(this).apply {
            setText(R.string.diag_clear_events)
            setOnClickListener { DiagnosticEvents.clear(); counts.fill(0); renderCounts() }
        })
        val ip = android.widget.EditText(this).apply {
            hint = getString(R.string.diag_local_1)
            inputType = android.text.InputType.TYPE_CLASS_PHONE
            setSingleLine(true)
            textDirection = android.view.View.TEXT_DIRECTION_LTR
            setText(preferences.getString("rotel_ipv4", ""))
        }
        layout.addView(ip)
        val result = TextView(this).apply { text = getString(R.string.diag_local_2) }
        val status = TextView(this).apply { text = getString(R.string.diag_local_3) }
        val probeButton = Button(this).apply {
            text = getString(R.string.diag_local_4)
            setOnClickListener {
                if (volumeBusy || statusBusy || !gate.acquire()) { result.text = getString(R.string.diag_local_5); return@setOnClickListener }
                volumeBusy = true
                val host = ip.text.toString()
                val token = ++probeGeneration
                isEnabled = false
                result.text = getString(R.string.diag_local_6)
                Thread {
                    val message = try {
                        val response = RotelProbe.queryVolume(host)
                        "Rotel response: " + response
                    }
                    catch (e: Exception) { "Probe failed: " + (e.message ?: e.javaClass.simpleName) }
                    finally { gate.release() }
                    runOnUiThread {
                        volumeBusy = false
                        if (!isDestroyed) isEnabled = true
                        if (!isDestroyed && token == probeGeneration) {
                            if (message.startsWith("Rotel response: ") && ip.text.toString() == host) {
                                preferences.edit().putString("rotel_ipv4", host.trim()).apply()
                            }
                            result.text = message + "\nLast check only — not continuous monitoring"; isEnabled = true
                        }
                    }
                }.start()
            }
        }
        layout.addView(probeButton)
        ip.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                probeGeneration++
                probeButton.isEnabled = !volumeBusy
                result.text = getString(R.string.diag_local_7)
                status.text = getString(R.string.diag_local_8)
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        layout.addView(result)
        layout.addView(Button(this).apply {
            text = getString(R.string.diag_local_9)
            setOnClickListener {
                probeGeneration++
                probeButton.isEnabled = !volumeBusy
                preferences.edit().remove("rotel_ipv4").apply()
                ip.setText("")
                result.text = getString(R.string.diag_local_10)
            }
        })
        layout.addView(TextView(this).apply {
            setText(R.string.diagnostic_control_preferences)
            textSize = 22f
        })
        layout.addView(TextView(this).apply {
            setText(R.string.diagnostic_control_preferences_detail)
            textSize = 16f
        })
        val switches = listOf(
            "pref_volume" to R.string.diagnostic_volume_preference,
            "pref_mute" to R.string.diagnostic_mute_preference
        ).map { (key, label) ->
            android.widget.Switch(this).apply {
                setText(label)
                isChecked = preferences.getBoolean(key, false)
                isFocusable = true
                setOnCheckedChangeListener { _, checked ->
                    preferences.edit().putBoolean(key, checked).apply()
                }
                layout.addView(this)
            }
        }
        layout.addView(Button(this).apply {
            setText(R.string.diagnostic_reset_preferences)
            setOnClickListener {
                preferences.edit().putBoolean("pref_power_on", false).putBoolean("pref_power_off", false).apply()
                switches.forEach { it.isChecked = false }
            }
        })
        layout.addView(Button(this).apply {
            setText(R.string.settings_reset)
            setOnClickListener {
                android.app.AlertDialog.Builder(this@DiagnosticsActivity)
                    .setMessage(R.string.settings_reset_confirm)
                    .setNegativeButton(R.string.settings_cancel, null)
                    .setPositiveButton(R.string.settings_reset_action) { _, _ ->
                        probeGeneration++
                        getSharedPreferences("wizard_diagnostic_result", MODE_PRIVATE).edit().clear().apply()
                        preferences.edit().clear().apply()
                        switches.forEach { it.isChecked = false }
                        ip.setText("")
                        selectedTarget.setText(R.string.settings_no_target)
                        DiagnosticEvents.clear()
                    }.show()
            }
        })
        layout.addView(TextView(this).apply {
            text = ControlStatus().let { it.headline() + "\n" + it.detail() }
            textSize = 18f
        })
        val accessibility = TextView(this)
        layout.addView(accessibility)
        layout.addView(status)
        layout.addView(Button(this).apply {
            text = getString(R.string.diag_local_11)
            setOnClickListener {
                accessibility.setText(AccessibilityPermissionSnapshot.label(AccessibilityPermissionSnapshot.read(this@DiagnosticsActivity)))
                if (statusBusy || volumeBusy || !gate.acquire()) { status.text = getString(R.string.diag_local_5); return@setOnClickListener }
                statusBusy = true
                isEnabled = false
                val host = ip.text.toString()
                val token = probeGeneration
                status.text = getString(R.string.diag_local_12)
                Thread {
                    val message = try {
                        val s = RotelStatusProbe.read(host)
                        "Response: " + (if (s.responding) "received" else "none") +
                            "\nPower: " + (s.power ?: "unknown") +
                            "\nVolume: " + (s.volume ?: "unknown") +
                            "\nMute: " + (s.mute ?: "unknown") +
                            "\nSnapshot only; fields queried separately"
                    } catch (_: Exception) { getString(R.string.diag_local_13) }
                    finally { gate.release() }
                    runOnUiThread {
                        statusBusy = false
                        if (!isDestroyed) {
                            isEnabled = true
                            status.text = if (token == probeGeneration && host == ip.text.toString()) message else getString(R.string.diag_local_8)
                        }
                    }
                }.start()
            }
        })
        history = TextView(this).apply { textSize = 16f }
        layout.addView(history)
        setContentView(TvScreenLayout.scroll(this, layout))
    }
}
