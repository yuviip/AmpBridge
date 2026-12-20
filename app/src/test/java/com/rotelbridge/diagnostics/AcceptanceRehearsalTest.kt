package com.rotelbridge.diagnostics

import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

class AcceptanceRehearsalTest {
    @Test fun allThreeStepsCompleteThroughWorker() {
        val callbacks = LinkedBlockingQueue<() -> Unit>()
        val worker = AcceptanceRehearsal.create(
            RuntimeTarget("192.168.1.10", "RC-1590MKII", "00:11:22:33:44:55")
        ) { callbacks.add(it) }
        val ui = AcceptanceUiState()
        try {
            for (command in listOf(VolumeCommand.UP, VolumeCommand.DOWN, VolumeCommand.MUTE)) {
                ui.begin(command)
                assertNull(ui.confirm())
                ui.observe(command)
                val ticket = ui.confirm()!!
                var success = false
                assertTrue(worker.submit(ticket) { success = it })
                val callback = callbacks.poll(5, TimeUnit.SECONDS)
                assertNotNull(callback)
                callback!!.invoke()
                assertTrue(success)
                assertTrue(ui.complete(ticket))
            }
        } finally { worker.close() }
    }
}
