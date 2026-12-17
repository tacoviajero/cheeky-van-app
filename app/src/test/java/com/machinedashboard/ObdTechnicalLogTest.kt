package com.machinedashboard

import com.machinedashboard.data.FrequencyTracker
import com.machinedashboard.data.ObdTechnicalLog
import com.machinedashboard.data.ObdVehicleConnection
import com.machinedashboard.domain.ConnectionTarget
import com.machinedashboard.transport.TestObdTransport
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ObdTechnicalLogTest {
    @Test fun frequencyUsesMonotonicIntervalsAndResets() {
        val tracker = FrequencyTracker()
        assertEquals(null, tracker.sample("010C", 1000000000L))
        assertEquals(5.0, tracker.sample("010C", 1200000000L) ?: 0.0, 0.001)
        assertEquals(null, tracker.sample("010D", 1300000000L))
        tracker.reset()
        assertEquals(null, tracker.sample("010C", 1400000000L))
    }

    @Test fun responseRedactsNonFrameCharactersAndBoundsInput() {
        val response = ObdTechnicalLog.sanitizeResponse("410C0A00\nVIN: WXYZ-123")
        assertTrue(response.contains("410C0A00"))
        assertFalse(response.contains("WXYZ"))
        assertFalse(response.contains("VIN"))
        assertEquals(4096, ObdTechnicalLog.sanitizeResponse("A".repeat(5000)).length)
    }

    @Test fun eventObserverSeesRequestsCapabilitiesAndSessionEndWithoutAlteringPolls() = runTest {
        val events = mutableListOf<String>()
        val log = object : ObdTechnicalLog {
            override fun event(type: String, vararg fields: Pair<String, Any?>) {
                events += type
            }
            override fun frequency(command: String, monotonicNanos: Long) = Unit
            override fun resetFrequency() = Unit
        }
        val transport = TestObdTransport(0)
        val connection = ObdVehicleConnection({ transport }, log = log)
        val job = backgroundScope.launch { connection.run(ConnectionTarget.TestAdapter) }
        runCurrent()
        assertTrue(events.contains("session_start"))
        assertTrue(events.contains("connected"))
        assertTrue(events.contains("tx"))
        assertTrue(events.contains("rx"))
        assertTrue(events.contains("capabilities"))
        assertEquals("ATZ", transport.commands.first().wire)
        job.cancelAndJoin()
        assertTrue(events.contains("session_end"))
    }
}
