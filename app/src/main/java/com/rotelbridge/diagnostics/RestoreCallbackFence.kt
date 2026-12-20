package com.rotelbridge.diagnostics

/** Main-thread admission fence for asynchronous read-only restore results. */
internal object RestoreCallbackFence {
    fun current(token: Long, generation: Long, ready: Boolean): Boolean =
        ready && token == generation
}
