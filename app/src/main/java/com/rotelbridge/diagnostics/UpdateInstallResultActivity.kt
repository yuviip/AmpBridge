package com.rotelbridge.diagnostics

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Bundle
import android.widget.Toast

class UpdateInstallResultActivity : Activity() {
    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val expected = intent.getIntExtra("expectedSession", -1)
        val actual = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -2)
        if (expected >= 0 && expected == actual) {
            when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
                PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                    val confirmation = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                    if (confirmation != null) {
                        try { startActivity(confirmation) } catch (_: Exception) {
                            Toast.makeText(this, R.string.update_failed, Toast.LENGTH_LONG).show()
                        }
                    }
                }
                PackageInstaller.STATUS_SUCCESS -> Unit
                else -> Toast.makeText(this, R.string.update_failed, Toast.LENGTH_LONG).show()
            }
        }
        finish()
    }
}
