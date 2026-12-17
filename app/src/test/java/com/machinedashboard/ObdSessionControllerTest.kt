package com.machinedashboard

import com.machinedashboard.data.ObdSessionController
import com.machinedashboard.data.ObdVehicleConnection
import com.machinedashboard.domain.ConnectionError
import com.machinedashboard.domain.ConnectionPhase
import com.machinedashboard.domain.ConnectionTarget
import com.machinedashboard.domain.PairedAdapter
import com.machinedashboard.transport.ObdCommand
import com.machinedashboard.transport.ObdProtocol
import com.machinedashboard.transport.ObdTransport
import com.machinedashboard.transport.TestObdTransport
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ObdSessionControllerTest {
    private val target = ConnectionTarget.Bluetooth(PairedAdapter("fixture", "Test"))

    @Test
    fun runsWithoutUiAndRecoversAfterLinkLoss() = runTest {
        val transports = mutableListOf<TestObdTransport>()
        val connection = ObdVehicleConnection(factory = {
            TestObdTransport(0).also { transports += it }
        })
        val session = ObdSessionController(connection, backgroundScope)
        val generation = session.request(target)
        runCurrent()
        assertEquals(0, transports.size)
        session.activate(generation)
        session.activate(generation)
        runCurrent()
        assertEquals(1, transports.size)
        assertNotNull(session.samples.value)
        transports.first().loseConnection()
        advanceTimeBy(101)
        runCurrent()
        assertEquals(ConnectionError.CONNECTION, session.status.value.error)
        assertNull(session.samples.value)
        advanceTimeBy(2000)
        runCurrent()
        assertEquals(2, transports.size)
        assertEquals(ConnectionPhase.CONNECTED, session.status.value.phase)
        assertNotNull(session.samples.value)
        session.disconnect()
        runCurrent()
        assertNull(session.samples.value)
        advanceTimeBy(60000)
        runCurrent()
        assertEquals(2, transports.size)
    }

    @Test
    fun disconnectDuringRetryAndObsoleteServiceCannotRestart() = runTest {
        var attempts = 0
        val connection = ObdVehicleConnection(factory = {
            attempts++
            TestObdTransport(0).also { it.loseConnection() }
        })
        val session = ObdSessionController(connection, backgroundScope)
        val old = session.request(target)
        session.activate(old)
        runCurrent()
        assertEquals(1, attempts)
        session.disconnect()
        session.activate(old)
        advanceTimeBy(60000)
        runCurrent()
        assertEquals(1, attempts)
        val next = session.request(target)
        session.stopLive(old)
        session.activate(next)
        runCurrent()
        assertEquals(2, attempts)
        session.stopLive(next)
        runCurrent()
        assertFalse(session.selection.value.requested)
        assertNull(session.samples.value)
    }

    @Test
    fun permissionFailureDoesNotRetryWithoutUserAction() = runTest {
        var attempts = 0
        val connection = ObdVehicleConnection(factory = {
            attempts++
            throw SecurityException()
        })
        val session = ObdSessionController(connection, backgroundScope)
        session.activate(session.request(target))
        runCurrent()
        assertFalse(session.selection.value.requested)
        assertEquals(ConnectionError.PERMISSION, session.selection.value.startupError)
        advanceTimeBy(60000)
        runCurrent()
        assertEquals(1, attempts)
    }

    @Test
    fun repeatedNoDataWithPoweredAdapterTriggersRecovery() = runTest {
        var attempts = 0
        val connection = ObdVehicleConnection(factory = {
            attempts++
            val delegate = TestObdTransport(0)
            if (attempts == 1) {
                object : ObdTransport by delegate {
                    override suspend fun exchange(command: ObdCommand): String =
                        if (command in ObdProtocol.telemetry) {
                            "NO DATA"
                        } else {
                            delegate.exchange(command)
                        }
                }
            } else {
                delegate
            }
        })
        val session = ObdSessionController(connection, backgroundScope)
        session.activate(session.request(target))
        advanceTimeBy(800)
        runCurrent()
        assertEquals(ConnectionError.VEHICLE_UNAVAILABLE, session.status.value.error)
        assertNull(session.samples.value)
        advanceTimeBy(2000)
        runCurrent()
        assertEquals(2, attempts)
        assertNotNull(session.samples.value)
        session.showDemo()
        runCurrent()
        assertNull(session.selection.value.target)
    }
}
