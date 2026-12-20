package com.rotelbridge.diagnostics

/** Main-thread only; no buffering, no command dispatch. */
internal object SetupKeyCapture {
    var connected = false
    private var listener: ((VolumeCommand?, Boolean) -> Unit)? = null
    fun attach(callback: (VolumeCommand?, Boolean) -> Unit) { listener = callback }
    fun detach(callback: (VolumeCommand?, Boolean) -> Unit) {
        if (listener === callback) listener = null
    }
    fun publish(command: VolumeCommand?, power: Boolean, down: Boolean, repeat: Int) {
        if (connected && down && repeat == 0 && (command != null || power)) listener?.invoke(command, power)
    }
}
