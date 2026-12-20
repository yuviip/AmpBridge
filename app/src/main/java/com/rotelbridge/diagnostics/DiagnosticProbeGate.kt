package com.rotelbridge.diagnostics

import java.util.concurrent.atomic.AtomicBoolean

internal class DiagnosticProbeGate {
    private val busy = AtomicBoolean(false)
    fun acquire(): Boolean = busy.compareAndSet(false,true)
    fun release() { busy.set(false) }
    companion object { val shared = DiagnosticProbeGate() }
}
