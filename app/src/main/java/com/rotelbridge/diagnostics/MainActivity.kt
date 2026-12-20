package com.rotelbridge.diagnostics

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Button

class MainActivity : Activity() {
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private lateinit var history: TextView
    private lateinit var selectedTarget: TextView
    private var probeGeneration = 0L
    private val gate = DiagnosticProbeGate.shared
    private var statusBusy = false
    private var volumeBusy = false
    private val refresh = object : Runnable {
        override fun run() {
            history.text = DiagnosticEvents.snapshot().ifEmpty { "Waiting for volume events..." }
            handler.postDelayed(this, 500)
        }
    }
    override fun onStart() {
        super.onStart()
        val target = RuntimePreferences.target(this)
        selectedTarget.text = if (target == null) getString(R.string.settings_no_target)
            else getString(R.string.settings_target, target.model, target.host)
        handler.post(refresh)
    }
    override fun onStop() { handler.removeCallbacks(refresh); super.onStop() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UpdateCheckJob.schedule(this)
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
            text = "READ-ONLY MODE — Live control locked until device acceptance. Optical audio is unchanged."
            textSize = 16f
        })
        val preferences = getSharedPreferences("diagnostic_settings", MODE_PRIVATE)
        selectedTarget = TextView(this).apply { textSize = 18f }
        layout.addView(selectedTarget)
        layout.addView(Button(this).apply {
            setText(R.string.settings_change_target)
            setOnClickListener { startActivity(Intent(this@MainActivity, SetupActivity::class.java)) }
        })
        layout.addView(Button(this).apply {
            text = "Open accessibility settings"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        layout.addView(Button(this).apply {
            text = "Clear events"
            setOnClickListener { DiagnosticEvents.clear() }
        })
        val ip = android.widget.EditText(this).apply {
            hint = "Rotel LAN IPv4 address"
            inputType = android.text.InputType.TYPE_CLASS_PHONE
            setSingleLine(true)
            setText(preferences.getString("rotel_ipv4", ""))
        }
        layout.addView(ip)
        val result = TextView(this).apply { text = "Connection not checked in this session" }
        val status = TextView(this).apply { text = "Amplifier status: not checked" }
        val probeButton = Button(this).apply {
            text = "Read Rotel volume (no changes)"
            setOnClickListener {
                if (volumeBusy || statusBusy || !gate.acquire()) { result.text = "Another check is running"; return@setOnClickListener }
                volumeBusy = true
                val host = ip.text.toString()
                val token = ++probeGeneration
                isEnabled = false
                result.text = "Connecting..."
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
                result.text = "Address changed — connection not checked"
                status.text = "Address changed — refresh required"
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        layout.addView(result)
        layout.addView(Button(this).apply {
            text = "Forget saved address"
            setOnClickListener {
                probeGeneration++
                probeButton.isEnabled = !volumeBusy
                preferences.edit().remove("rotel_ipv4").apply()
                ip.setText("")
                result.text = "Saved address cleared"
            }
        })
        layout.addView(TextView(this).apply {
            text = "Planned control preferences"
            textSize = 22f
        })
        layout.addView(TextView(this).apply {
            text = "Preferences only. Saving these switches never enables live commands, including after restart."
            textSize = 16f
        })
        val switches = listOf(
            "pref_volume" to "Volume control",
            "pref_mute" to "Mute control",
            "pref_power_on" to "Power on with TV",
            "pref_power_off" to "Standby with TV"
        ).map { (key, label) ->
            android.widget.Switch(this).apply {
                text = label
                isChecked = preferences.getBoolean(key, false)
                isFocusable = true
                setOnCheckedChangeListener { _, checked ->
                    preferences.edit().putBoolean(key, checked).apply()
                }
                layout.addView(this)
            }
        }
        layout.addView(Button(this).apply {
            text = "Reset control preferences"
            setOnClickListener { switches.forEach { it.isChecked = false } }
        })
        layout.addView(Button(this).apply {
            setText(R.string.settings_reset)
            setOnClickListener {
                android.app.AlertDialog.Builder(this@MainActivity)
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
            text = "Refresh read-only status"
            setOnClickListener {
                val enabled = getSystemService(android.view.accessibility.AccessibilityManager::class.java)
                    .getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                    .any { it.resolveInfo.serviceInfo.packageName == packageName &&
                        it.resolveInfo.serviceInfo.name == VolumeDiagnosticService::class.java.name }
                accessibility.text = "Accessibility enabled: " + enabled + " (not proof of key capture)"
                if (statusBusy || volumeBusy || !gate.acquire()) { status.text = "Another check is running"; return@setOnClickListener }
                statusBusy = true
                isEnabled = false
                val host = ip.text.toString()
                val token = probeGeneration
                status.text = "Reading status..."
                Thread {
                    val message = try {
                        val s = RotelStatusProbe.read(host)
                        "Response: " + (if (s.responding) "received" else "none") +
                            "\nPower: " + (s.power ?: "unknown") +
                            "\nVolume: " + (s.volume ?: "unknown") +
                            "\nMute: " + (s.mute ?: "unknown") +
                            "\nSnapshot only; fields queried separately"
                    } catch (_: Exception) { "Status unavailable — check address" }
                    finally { gate.release() }
                    runOnUiThread {
                        statusBusy = false
                        if (!isDestroyed) {
                            isEnabled = true
                            status.text = if (token == probeGeneration && host == ip.text.toString()) message else "Address changed — refresh required"
                        }
                    }
                }.start()
            }
        })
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
                return@setOnClickListener
            }
            android.app.AlertDialog.Builder(this)
                .setMessage(getString(R.string.update_confirm, manifest.versionCode))
                .setNegativeButton(R.string.settings_cancel, null)
                .setPositiveButton(R.string.update_install) { _, _ ->
                    installButton.isEnabled = false
                    updateStatus.setText(R.string.update_preparing)
                    Thread {
                        var file: java.io.File? = null
                        val staged = try {
                            file = UpdateCheck.downloadAvailable(applicationContext, manifest)
                            if (isDestroyed || isFinishing) false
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
        history = TextView(this).apply { textSize = 16f }
        layout.addView(history)
        setContentView(android.widget.ScrollView(this).apply { addView(layout) })
    }
}
