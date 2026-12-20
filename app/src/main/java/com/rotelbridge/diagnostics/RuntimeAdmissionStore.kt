package com.rotelbridge.diagnostics

/** Process-local composition only. No physical publisher is enabled yet. */
internal object RuntimeAdmissionStore {
    // Publication and listener registration are main-thread lifecycle operations.
    var onPublished: (() -> Unit)? = null
    private var receipt: AcceptanceReceipt? = null

    @Synchronized fun currentEvidence(target: RuntimeTarget): AdmissionEvidence =
        receipt?.takeIf { it.target == target }?.evidence(target) ?: AdmissionEvidence()

    @Synchronized fun binding(target: RuntimeTarget): RuntimeBinding? =
        receipt?.let { RuntimeBinding.create(target, it) }

    @Synchronized fun publish(candidate: AcceptanceReceipt, target: RuntimeTarget): Boolean {
        if (RuntimeIdentity.fromReceipt(target, candidate) == null) return false
        if (receipt === candidate) return true
        clear()
        receipt = candidate
        onPublished?.invoke()
        return true
    }

    /** Called only by a completed controlled physical power test. */
    @Synchronized fun recordPower(target: RuntimeTarget, acceptance: PowerAcceptance): Boolean {
        val current = receipt ?: return false
        if (current.target != target || acceptance.target != target) return false
        if (!current.recordPower(acceptance)) return false
        onPublished?.invoke()
        return true
    }

    @Synchronized fun clear() {
        receipt?.revoke()
        receipt = null
    }
}
