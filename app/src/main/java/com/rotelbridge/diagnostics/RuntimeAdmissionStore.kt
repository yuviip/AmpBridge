package com.rotelbridge.diagnostics

/** Process-local composition only. No physical publisher is enabled yet. */
internal object RuntimeAdmissionStore {
    private var receipt: AcceptanceReceipt? = null

    @Synchronized fun binding(target: RuntimeTarget): RuntimeBinding? =
        receipt?.let { RuntimeBinding.create(target, it) }

    @Synchronized fun clear() {
        receipt?.revoke()
        receipt = null
    }
}
