package com.rotelbridge.diagnostics

import android.app.Activity
import android.os.Bundle
import android.widget.*
import java.util.concurrent.atomic.AtomicBoolean

class SetupActivity : Activity() {
    private val wizard = SetupWizard()
    private var cancellation = AtomicBoolean(false)
    private var generation = 0L
    private lateinit var content: LinearLayout
    private var pendingCandidate: ManualTargetVerification.Result.Candidate? = null

    private var displayedPermissionState: AccessibilityPermissionState? = null
    private val connectionHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val connectionCheck = object : Runnable {
        override fun run() {
            if (pendingCandidate != null && displayedPermissionState != AccessibilityPermissionSnapshot.read(this@SetupActivity)) permissionScreen()
            if (wizard.target != null && (rehearsal || wizard.step != SetupWizard.Step.COMPLETE) &&
                (!SetupKeyCapture.connected || !accessibilityEnabled())) welcome()
            connectionHandler.postDelayed(this, 500)
        }
    }
    private val acceptanceUi = AcceptanceUiState()
    private val physicalAcceptanceEnabled = BuildConfig.PHYSICAL_ACCEPTANCE
    private var rehearsal = false
    private var rehearsalExpected: VolumeCommand? = null
    private var rehearsalConfirm: Button? = null
    private var rehearsalWorker: AcceptanceWorker? = null

    private fun cancelRehearsal() {
        rehearsalWorker?.close()
        rehearsalWorker = null
        acceptanceUi.cancel()
        rehearsal = false
        rehearsalExpected = null
        rehearsalConfirm = null
    }

    private fun rehearse(command: VolumeCommand, ceiling: Int? = null) {
        if (!rehearsal) {
            val target = RuntimeTarget("192.168.1.10", "RC-1590MKII", "00:11:22:33:44:55")
            val post: (() -> Unit) -> Unit = { action -> connectionHandler.post { action() }; Unit }
            if (physicalAcceptanceEnabled && ceiling != null) {
                val candidate = wizard.target ?: return
                val actual = RuntimeTarget.parse(candidate.host, candidate.evidence.model, candidate.evidence.mac) ?: return
                rehearsalWorker = PhysicalAcceptanceFactory.create(actual, true, ceiling, post) ?: return
            } else {
                rehearsalWorker = AcceptanceRehearsal.create(target, post)
            }
        }
        rehearsal = true
        rehearsalExpected = command
        acceptanceUi.begin(command)
        screen(when (command) {
            VolumeCommand.UP -> R.string.wizard_volume_up
            VolumeCommand.DOWN -> R.string.wizard_volume_down
            VolumeCommand.MUTE -> R.string.wizard_mute
        })
        content.addView(TextView(this).apply { setText(if (physicalAcceptanceEnabled) R.string.physical_test_warning else R.string.acceptance_consent_locked) })
        rehearsalConfirm = button(R.string.wizard_continue) {
            val ticket = acceptanceUi.confirm()
            if (ticket != null) {
                rehearsalConfirm?.isEnabled = false
                val accepted = rehearsalWorker?.submit(ticket) { success ->
                    if (!acceptanceUi.complete(ticket)) return@submit
                    if (!success) { cancelRehearsal(); keyScreen(); return@submit }
                    when (command) {
                    VolumeCommand.UP -> rehearse(VolumeCommand.DOWN)
                    VolumeCommand.DOWN -> rehearse(VolumeCommand.MUTE)
                    VolumeCommand.MUTE -> {
                            val candidate = wizard.target
                            val target = candidate?.let { RuntimeTarget.parse(it.host, it.evidence.model, it.evidence.mac) }
                            val receipt = target?.let { rehearsalWorker?.finish(it) }
                            if (target != null && receipt != null && SetupKeyCapture.connected && accessibilityEnabled()) {
                                val saved = getSharedPreferences("wizard_diagnostic_result", MODE_PRIVATE).edit()
                                    .clear().putString("host", target.host).putString("model", target.model)
                                    .putString("mac", target.mac).putBoolean("keys_observed", true).commit()
                                val requested = saved && getSharedPreferences("diagnostic_settings", MODE_PRIVATE).edit()
                                    .putBoolean("pref_volume", true).putBoolean("pref_mute", true)
                                    .putBoolean("pref_power_on", false).putBoolean("pref_power_off", false).commit()
                                if (requested && DurableAcceptanceStore.save(this, target, receipt) && RuntimeAdmissionStore.publish(receipt, target)) {
                                    cancelRehearsal()
                                    finish()
                                } else {
                                    DurableAcceptanceStore.clear(this)
                                    receipt.revoke()
                                    cancelRehearsal()
                                    keyScreen()
                                }
                            } else {
                                receipt?.revoke()
                                cancelRehearsal()
                                keyScreen()
                            }
                        }
                    }
                } == true
                if (!accepted) { cancelRehearsal(); keyScreen() }
            }
        }.apply { isEnabled = false }
        button(R.string.wizard_cancel) { cancelRehearsal(); keyScreen() }.requestFocus()
    }

    private val capture: (VolumeCommand?, Boolean) -> Unit = { command, _ ->
        if (rehearsal) {
            if (command != null) acceptanceUi.observe(command)
            if (command != null && command == rehearsalExpected) {
                rehearsalConfirm?.isEnabled = true
                rehearsalConfirm?.requestFocus()
            }
        } else {
        val previous = wizard.step
        if (command != null) wizard.observe(command, true)
        if (previous != wizard.step) keyScreen()
    }
    }
    private fun keyScreen() {
        val title = when (wizard.step) {
            SetupWizard.Step.VOLUME_UP -> R.string.wizard_volume_up
            SetupWizard.Step.VOLUME_DOWN -> R.string.wizard_volume_down
            SetupWizard.Step.MUTE -> R.string.wizard_mute
            SetupWizard.Step.POWER -> R.string.wizard_power
            SetupWizard.Step.COMPLETE -> R.string.wizard_complete
            else -> return
        }
        screen(title)
        if (wizard.step == SetupWizard.Step.COMPLETE) {
            content.addView(TextView(this).apply { setText(R.string.wizard_completion_detail) })
            button(R.string.acceptance_prepare) { prepareAcceptance() }
            button(R.string.wizard_done) {
                val target = wizard.target
                if (target != null) getSharedPreferences("wizard_diagnostic_result", MODE_PRIVATE).edit()
                    .clear().putString("host", target.host)
                    .putString("model", target.evidence.model)
                    .putString("mac", target.evidence.mac)
                    .putBoolean("keys_observed", true)
                    .putBoolean("power_key_observed", false)
                    .putLong("observed_at", System.currentTimeMillis()).apply()
                finish()
            }.requestFocus()
            return
        }
        button(R.string.wizard_cancel) { welcome() }.requestFocus()
    }

    private fun consentScreen() {
        invalidateSearch()
        screen(R.string.acceptance_consent)
        val confirmed = CheckBox(this).apply {
            setText(R.string.acceptance_low_volume)
            isFocusable = true
        }
        content.addView(confirmed)
        val ceiling = EditText(this).apply {
            setHint(R.string.acceptance_ceiling)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setSingleLine(true)
        }
        content.addView(ceiling)
        content.addView(TextView(this).apply { setText(if (physicalAcceptanceEnabled) R.string.physical_test_warning else R.string.acceptance_consent_locked) })
        // Physical factory is gated until the controlled test build is approved.
        val proceed = button(R.string.wizard_continue) {
            val limit = AcceptanceConsent.ceiling(confirmed.isChecked, ceiling.text.toString())
            if (limit != null && accessibilityEnabled() && SetupKeyCapture.connected) rehearse(VolumeCommand.UP, limit)
            else keyScreen()
        }.apply { isEnabled = false }
        fun refresh() {
            proceed.isEnabled = AcceptanceConsent.ceiling(confirmed.isChecked, ceiling.text.toString()) != null
        }
        confirmed.setOnCheckedChangeListener { _, _ -> refresh() }
        ceiling.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = refresh()
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        button(R.string.wizard_cancel) { keyScreen() }.requestFocus()
    }

    private fun prepareAcceptance() {
        val candidate = wizard.target ?: return
        val target = RuntimeTarget.parse(candidate.host, candidate.evidence.model, candidate.evidence.mac) ?: return
        invalidateSearch()
        val token = generation
        screen(R.string.acceptance_prepare)
        val status = TextView(this).apply { setText(R.string.acceptance_checking) }
        content.addView(status)
        button(R.string.wizard_cancel) { invalidateSearch(); keyScreen() }.requestFocus()
        Thread {
            val ready = try {
                val result = ManualTargetVerification().verify("rotel-rc1590mkii", target.host, target.mac)
                    as? ManualTargetVerification.Result.Candidate
                result != null && RuntimeTarget.parse(result.host, result.evidence.model, result.evidence.mac) == target &&
                    result.status.volume?.toIntOrNull()?.let { it in 0..96 } == true &&
                    result.status.mute in setOf("on", "off") && result.status.power == "on"
            } catch (_: Exception) { false }
            runOnUiThread {
                if (!isDestroyed && !isFinishing && generation == token) {
                    status.setText(if (ready) R.string.acceptance_ready else R.string.acceptance_failed)
                    button(R.string.wizard_continue) { if (ready && accessibilityEnabled() && SetupKeyCapture.connected) consentScreen() else keyScreen() }.requestFocus()
                }
            }
        }.start()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        welcome()
    }
    private fun screen(title: Int) {
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val inset = (32 * resources.displayMetrics.density).toInt()
            setPadding(inset, inset, inset, inset)
        }
        setContentView(TvScreenLayout.scroll(this, content))
        content.addView(TextView(this).apply { setText(title); textSize = 30f })
        content.addView(TextView(this).apply { setText(R.string.wizard_locked); textSize = 16f })
    }
    private fun button(label: Int, action: () -> Unit): Button = Button(this).apply {
        setText(label)
        isFocusable = true
        setOnClickListener { action() }
        content.addView(this)
        TvScreenLayout.styleAction(this)
    }
    private fun welcome() {
        invalidateSearch()
        cancelRehearsal()
        pendingCandidate = null
        RuntimeAdmissionStore.clear()
        val controlsCleared = getSharedPreferences("diagnostic_settings", MODE_PRIVATE).edit().clear().commit()
        val targetCleared = getSharedPreferences("wizard_diagnostic_result", MODE_PRIVATE).edit().clear().commit()
        val acceptanceCleared = DurableAcceptanceStore.clear(this)
        wizard.reset()
        screen(R.string.wizard_welcome)
        if (!controlsCleared || !targetCleared || !acceptanceCleared) {
            content.addView(TextView(this).apply { setText(R.string.reset_storage_failed) })
            button(R.string.wizard_retry) { welcome() }.requestFocus()
            button(R.string.wizard_cancel) { finish() }
            return
        }
        button(R.string.wizard_continue) { wizard.start(); discover() }.requestFocus()
    }
    private fun invalidateSearch() {
        cancellation.set(true)
        generation++
    }
    private fun discover() {
        invalidateSearch()
        cancellation = AtomicBoolean(false)
        val token = generation
        val flag = cancellation
        screen(R.string.wizard_discovery)
        button(R.string.wizard_manual) {
            invalidateSearch()
            wizard.chooseManually()
            selection(emptyList(), true)
        }.requestFocus()
        button(R.string.wizard_cancel) { invalidateSearch(); welcome() }
        Thread {
            val result = try { AndroidDiscoveryCoordinator(this).discover(flag) }
                catch (_: Exception) { DiscoveryScanner.Result(emptyList(), true) }
            runOnUiThread {
                if (!isDestroyed && !isFinishing && generation == token && !flag.get()) {
                    wizard.discoveryFinished()
                    selection(result.candidates, result.incomplete)
                }
            }
        }.start()
    }
    private fun selection(candidates: List<DiscoveryCandidates.Candidate>, incomplete: Boolean) {
        screen(R.string.wizard_selection)
        if (incomplete) content.addView(TextView(this).apply { setText(R.string.wizard_partial) })
        // Explicit selection always requires fresh read-only verification.
        candidates.forEach { candidate ->
            content.addView(Button(this).apply { text = candidate.evidence.model + " — " + candidate.host; isFocusable = true; setOnClickListener { verify(candidate.host, candidate.evidence.mac) } })
        }
        button(R.string.wizard_manual) { manual() }.requestFocus()
        button(R.string.wizard_cancel) { welcome() }
    }
    private fun manual() {
        invalidateSearch()
        screen(R.string.wizard_manual)
        content.addView(TextView(this).apply { text = "Rotel RC-1590MKII" })
        val ip = EditText(this).apply {
            hint = "IPv4"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setSingleLine(true)
        }
        content.addView(ip)
        button(R.string.wizard_continue) { verify(ip.text.toString(), null) }
        button(R.string.wizard_cancel) { selection(emptyList(), true) }
        ip.requestFocus()
    }
    private fun verify(host: String, expectedMac: String?) {
        pendingCandidate = null
        invalidateSearch()
        val token = generation
        screen(R.string.wizard_selection)
        content.addView(TextView(this).apply { setText(R.string.wizard_checking) })
        button(R.string.wizard_cancel) { invalidateSearch(); selection(emptyList(), true) }.requestFocus()
        Thread {
            val result = try { ManualTargetVerification().verify("rotel-rc1590mkii", host, expectedMac) }
                catch (_: Exception) { ManualTargetVerification.Result.Unreachable }
            runOnUiThread {
                if (!isDestroyed && !isFinishing && generation == token) {
                    screen(R.string.wizard_selection)
                    if (result is ManualTargetVerification.Result.Candidate) {
                        content.addView(TextView(this).apply { text = result.evidence.model + " — " + result.host })
                        content.addView(TextView(this).apply { setText(R.string.wizard_verified_readonly) })
                        button(R.string.wizard_continue) { pendingCandidate = result; permissionScreen() }
                    } else {
                        content.addView(TextView(this).apply { setText(R.string.wizard_verify_failed) })
                    }
                    button(R.string.wizard_manual) { manual() }.requestFocus()
                    button(R.string.wizard_cancel) { selection(emptyList(), true) }
                }
            }
        }.start()
    }
    private fun accessibilityEnabled(): Boolean {
        val manager = getSystemService(android.view.accessibility.AccessibilityManager::class.java)
        return manager?.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            ?.any { info ->
                val service = info.resolveInfo.serviceInfo
                service.packageName == packageName && service.name == VolumeDiagnosticService::class.java.name
            } == true
    }
    private fun permissionScreen() {
        val candidate = pendingCandidate ?: return
        val state = AccessibilityPermissionSnapshot.read(this)
        displayedPermissionState = state
        screen(R.string.wizard_permission)
        content.addView(TextView(this).apply { setText(AccessibilityPermissionSnapshot.label(state)); textSize = 20f })
        content.addView(TextView(this).apply { setText(R.string.wizard_permission_detail) })
        content.addView(TextView(this).apply { setText(AccessibilityPermissionSnapshot.guidance(state)) })
        if (state == AccessibilityPermissionState.CONNECTED) {
            button(R.string.wizard_continue) {
                if (AccessibilityPermissionSnapshot.read(this) == AccessibilityPermissionState.CONNECTED && wizard.select(candidate, true)) {
                    pendingCandidate = null
                    keyScreen()
                } else permissionScreen()
            }.requestFocus()
        } else {
            button(R.string.wizard_open_settings) {
                DeviceSettingsNavigation.accessibility(this)
            }.requestFocus()
        }
        if (state != AccessibilityPermissionState.CONNECTED) {
            button(R.string.device_app_details) { DeviceSettingsNavigation.appDetails(this) }
            button(R.string.permission_probe_help) { showBindingProbeHelp() }
        }
        button(R.string.wizard_retry) { permissionScreen() }
        button(R.string.wizard_cancel) { pendingCandidate = null; selection(emptyList(), true) }
    }
    private fun showBindingProbeHelp() {
        val probe = AccessibilityPermissionSnapshot.readProbe(this)
        android.app.AlertDialog.Builder(this)
            .setTitle(R.string.permission_probe_help)
            .setMessage(getString(R.string.permission_probe_instructions,
                getString(AccessibilityPermissionSnapshot.label(probe))))
            .setPositiveButton(R.string.wizard_open_settings) { _, _ -> DeviceSettingsNavigation.accessibility(this) }
            .setNeutralButton(R.string.product_diagnostics) { _, _ ->
                startActivity(android.content.Intent(this, DiagnosticsActivity::class.java))
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        SetupKeyCapture.attach(capture)
        connectionHandler.post(connectionCheck)
        if (pendingCandidate != null) permissionScreen()
        else if (wizard.target != null && wizard.step != SetupWizard.Step.COMPLETE && (!accessibilityEnabled() || !SetupKeyCapture.connected)) welcome()
    }
    override fun onPause() { invalidateSearch(); if (rehearsal) { cancelRehearsal(); keyScreen() }; connectionHandler.removeCallbacks(connectionCheck); SetupKeyCapture.detach(capture); super.onPause() }
    override fun onStop() { invalidateSearch(); super.onStop() }
}
