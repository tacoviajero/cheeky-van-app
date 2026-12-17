package com.machinedashboard.data

import com.machinedashboard.domain.ConnectionError
import com.machinedashboard.domain.ConnectionTarget
import com.machinedashboard.domain.VehicleConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SessionSelection(
    val target: ConnectionTarget? = null,
    val generation: Long = 0,
    val requested: Boolean = false,
    val startupError: ConnectionError? = null
) {
    val liveRequested: Boolean get() = requested && target is ConnectionTarget.Bluetooth
}

/** All commands and the supplied scope run on the main dispatcher. No UI owns the job. */
class ObdSessionController(
    private val connection: VehicleConnection,
    private val scope: CoroutineScope
) {
    private val mutableSelection = MutableStateFlow(SessionSelection())
    val selection = mutableSelection.asStateFlow()
    val status = connection.status
    val samples = connection.samples
    private var job: Job? = null
    private var runningGeneration: Long? = null

    fun request(target: ConnectionTarget): Long {
        cancelAttempt()
        val generation = selection.value.generation + 1
        mutableSelection.value = SessionSelection(target, generation, requested = true)
        return generation
    }

    fun activate(generation: Long) {
        val selected = selection.value
        val target = selected.target ?: return
        if (!selected.requested || selected.generation != generation ||
            runningGeneration == generation
        ) {
            return
        }
        val previous = job
        runningGeneration = generation
        job = scope.launch {
            previous?.join()
            var backoff = 2000L
            while (isActive && selection.value.generation == generation) {
                connection.run(target)
                if (target !is ConnectionTarget.Bluetooth || !isActive) break
                if (connection.status.value.error == ConnectionError.PERMISSION) {
                    fail(generation, ConnectionError.PERMISSION)
                    break
                }
                delay(backoff)
                backoff = (backoff * 2).coerceAtMost(30000L)
            }
        }
    }

    fun fail(generation: Long, error: ConnectionError) {
        val selected = selection.value
        if (selected.generation != generation || !selected.requested) return
        disconnect()
        mutableSelection.value = selection.value.copy(startupError = error)
    }

    fun stopLive(generation: Long) {
        if (selection.value.liveRequested && selection.value.generation == generation) {
            disconnect()
        }
    }

    fun disconnect() {
        cancelAttempt()
        mutableSelection.value = selection.value.copy(
            generation = selection.value.generation + 1,
            requested = false,
            startupError = null
        )
    }

    fun showDemo() {
        disconnect()
        mutableSelection.value = selection.value.copy(target = null)
    }

    fun simulateLoss() = connection.simulateLoss()

    private fun cancelAttempt() {
        job?.cancel()
        connection.disconnect()
        runningGeneration = null
    }
}
