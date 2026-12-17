package com.machinedashboard.data

import com.machinedashboard.domain.ConnectionError
import com.machinedashboard.domain.ConnectionPhase
import com.machinedashboard.domain.ConnectionStatus
import com.machinedashboard.domain.ConnectionTarget
import com.machinedashboard.domain.Metric
import com.machinedashboard.domain.Reading
import com.machinedashboard.domain.TelemetryOrigin
import com.machinedashboard.domain.TelemetrySample
import com.machinedashboard.domain.UnavailableReason
import com.machinedashboard.domain.VehicleConnection
import com.machinedashboard.transport.ObdCommand
import com.machinedashboard.transport.ObdException
import com.machinedashboard.transport.ObdProtocol
import com.machinedashboard.transport.ObdTransport
import com.machinedashboard.transport.TestObdTransport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout

class ObdVehicleConnection(
    private val factory: (ConnectionTarget) -> ObdTransport,
    private val commandTimeoutMillis: Long = 8000,
    private val pollIntervalMillis: Long = 100,
    private val log: ObdTechnicalLog = ObdTechnicalLog.Disabled
) : VehicleConnection {
    private val mutableStatus = MutableStateFlow(ConnectionStatus())
    private val mutableSamples = MutableStateFlow<TelemetrySample?>(null)
    override val status = mutableStatus.asStateFlow()
    override val samples = mutableSamples.asStateFlow()
    private val session = Mutex()

    @Volatile private var active: ObdTransport? = null

    @Volatile private var requestedDisconnect = false

    init {
        require(commandTimeoutMillis > 0 && pollIntervalMillis > 0)
    }

    override suspend fun run(target: ConnectionTarget) = session.withLock {
        requestedDisconnect = false
        log.resetFrequency()
        val name = if (target is ConnectionTarget.Bluetooth) {
            target.adapter.name
        } else {
            "Adaptador de prueba"
        }
        log.event(
            "session_start",
            "target" to if (target is ConnectionTarget.Bluetooth) "vehicle" else "test"
        )
        mutableSamples.value = null
        mutableStatus.value = ConnectionStatus(ConnectionPhase.CONNECTING, name)
        var transport: ObdTransport? = null
        try {
            val connectedTransport = factory(target)
            transport = connectedTransport
            active = connectedTransport
            withTimeout(12000) { connectedTransport.open() }
            log.event("connected")
            mutableStatus.value = ConnectionStatus(ConnectionPhase.INITIALIZING, name)
            suspend fun request(command: ObdCommand): String {
                val started = System.nanoTime()
                log.event("tx", "command" to command.wire)
                try {
                    val response = withTimeout(commandTimeoutMillis) {
                        connectedTransport.exchange(command)
                    }
                    val now = System.nanoTime()
                    log.event(
                        "rx",
                        "command" to command.wire,
                        "response" to ObdTechnicalLog.sanitizeResponse(response),
                        "latencyMs" to (now - started) / 1_000_000.0
                    )
                    if (command.metric != null) log.frequency(command.wire, now)
                    return response
                } catch (error: Exception) {
                    if (error !is CancellationException || error is TimeoutCancellationException) {
                        log.event(
                            "exchange_error",
                            "command" to command.wire,
                            "reason" to if (error is TimeoutCancellationException) {
                                "timeout"
                            } else {
                                "communication"
                            },
                            "latencyMs" to (System.nanoTime() - started) / 1_000_000.0
                        )
                    }
                    throw error
                }
            }
            for (command in ObdProtocol.initialization) {
                ObdProtocol.validateInitialization(command, request(command))
            }
            val supported = mutableSetOf(ObdCommand.SUPPORTED)
            for (command in ObdProtocol.discovery) {
                if (command !in supported) break
                supported += ObdProtocol.supported(command, request(command))
            }
            val protocol = ObdProtocol.protocol(request(ObdCommand.PROTOCOL))
            log.event(
                "capabilities",
                "protocol" to protocol,
                "supportedPids" to ObdProtocol.telemetry.filter { it in supported }.map { it.wire }
            )
            val priority = ObdProtocol.priorityTelemetry.filter { it in supported }
            val secondary = ObdProtocol.telemetry.filter { it in supported && it !in priority }
            val readings = ObdProtocol.telemetry.associateTo(
                mutableMapOf<Metric, Reading>()
            ) { command ->
                requireNotNull(command.metric) to Reading.Unavailable(
                    if (command in supported) {
                        UnavailableReason.NO_DATA
                    } else {
                        UnavailableReason.UNSUPPORTED
                    }
                )
            }
            val origin = if (target is ConnectionTarget.Bluetooth) {
                TelemetryOrigin.VEHICLE
            } else {
                TelemetryOrigin.SIMULATION
            }
            fun publish() {
                if (!requestedDisconnect) {
                    mutableSamples.value = TelemetrySample(origin, null, readings.toMap())
                }
            }
            suspend fun poll(command: ObdCommand): Reading {
                val reading = ObdProtocol.reading(command, request(command))
                if (reading == Reading.Unavailable(UnavailableReason.MALFORMED)) {
                    log.event("decode_error", "command" to command.wire)
                }
                readings[requireNotNull(command.metric)] = reading
                publish()
                return reading
            }
            mutableStatus.value = ConnectionStatus(ConnectionPhase.CONNECTED, name, protocol)
            publish()
            var nextSecondary = 0
            var emptyRounds = 0
            while (currentCoroutineContext().isActive && !requestedDisconnect) {
                val round = mutableListOf<Reading>()
                for (command in priority) {
                    if (requestedDisconnect) break
                    round += poll(command)
                }
                if (!requestedDisconnect && secondary.isNotEmpty()) {
                    round += poll(secondary[nextSecondary])
                    nextSecondary = (nextSecondary + 1) % secondary.size
                }
                // A powered adapter can reply NO DATA after ignition is switched off.
                // Require a full secondary rotation (at least three rounds) of only NO DATA.
                if (target is ConnectionTarget.Bluetooth && round.isNotEmpty() &&
                    round.all { it == Reading.Unavailable(UnavailableReason.NO_DATA) }
                ) {
                    emptyRounds++
                    if (emptyRounds >= maxOf(3, secondary.size)) {
                        throw ObdException(ConnectionError.VEHICLE_UNAVAILABLE)
                    }
                } else {
                    emptyRounds = 0
                }
                delay(pollIntervalMillis)
            }
        } catch (_: TimeoutCancellationException) {
            log.event("error", "reason" to "timeout")
            fail(name, ConnectionError.TIMEOUT)
        } catch (error: CancellationException) {
            throw error
        } catch (_: SecurityException) {
            log.event("error", "reason" to "permission")
            fail(name, ConnectionError.PERMISSION)
        } catch (error: ObdException) {
            log.event("error", "reason" to error.reason.name)
            fail(name, error.reason)
        } catch (_: IllegalArgumentException) {
            log.event("error", "reason" to "protocol_decode")
            fail(name, ConnectionError.PROTOCOL)
        } catch (_: Exception) {
            log.event("error", "reason" to "connection")
            fail(name, ConnectionError.CONNECTION)
        } finally {
            try {
                transport?.close()
            } catch (_: Exception) { }
            log.event("session_end", "requested" to requestedDisconnect)
            active = null
            mutableSamples.value = null
            if (status.value.phase !=
                ConnectionPhase.ERROR
            ) {
                mutableStatus.value = ConnectionStatus()
            }
        }
    }

    private fun fail(name: String, error: ConnectionError) {
        if (requestedDisconnect) return
        mutableSamples.value = null
        mutableStatus.value = ConnectionStatus(ConnectionPhase.ERROR, name, error = error)
    }

    override fun disconnect() {
        requestedDisconnect = true
        log.event("disconnect_requested")
        active?.close()
        mutableSamples.value = null
        mutableStatus.value = ConnectionStatus()
    }

    override fun simulateLoss() {
        (active as? TestObdTransport)?.loseConnection()
    }
}
