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
        setContentView(ScrollView(this).apply { addView(content) })
        content.addView(TextView(this).apply { setText(title); textSize = 30f })
        content.addView(TextView(this).apply { setText(R.string.wizard_locked); textSize = 16f })
    }
    private fun button(label: Int, action: () -> Unit): Button = Button(this).apply {
        setText(label)
        isFocusable = true
        setOnClickListener { action() }
        content.addView(this)
    }
    private fun welcome() {
        wizard.reset()
        screen(R.string.wizard_welcome)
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
        // Candidate display only until explicit verification UI is implemented.
        candidates.forEach { candidate ->
            content.addView(TextView(this).apply { text = candidate.evidence.model + " — " + candidate.host; textSize = 20f })
        }
        button(R.string.wizard_manual) { startActivity(android.content.Intent(this, MainActivity::class.java)) }.requestFocus()
        button(R.string.wizard_cancel) { welcome() }
    }
    override fun onStop() { invalidateSearch(); super.onStop() }
}
