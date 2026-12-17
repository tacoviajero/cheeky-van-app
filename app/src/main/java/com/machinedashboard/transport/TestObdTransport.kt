package com.machinedashboard.transport

import java.io.IOException
import kotlinx.coroutines.delay

/** Exercises the real command scheduler/parser without a Bluetooth radio or vehicle. */
class TestObdTransport(
    private val responseDelayMillis: Long = 100,
    private val supportedMask: String = "183B0001"
) : ObdTransport {
    @Volatile private var closed = false

    @Volatile private var lost = false
    val commands = mutableListOf<ObdCommand>()

    override suspend fun open() {
        delay(responseDelayMillis)
        if (closed) throw IOException()
    }

    override suspend fun exchange(command: ObdCommand): String {
        delay(responseDelayMillis)
        if (closed || lost) throw IOException()
        if (commands.size < 128) commands += command
        return when (command) {
            ObdCommand.RESET -> "ELM327 v1.5\r>"
            ObdCommand.PROTOCOL -> "A6\r>"
            ObdCommand.SUPPORTED -> "4100$supportedMask\r>"
            ObdCommand.SUPPORTED_21_40 -> "412000002001\r>"
            ObdCommand.SUPPORTED_41_60 -> "414040000000\r>"
            ObdCommand.RPM -> "410C1770\r>"
            ObdCommand.SPEED -> "410D23\r>"
            ObdCommand.COOLANT -> "41057C\r>"
            ObdCommand.LOAD -> "410466\r>"
            ObdCommand.MAP -> "410B56\r>"
            ObdCommand.INTAKE_TEMPERATURE -> "410F42\r>"
            ObdCommand.MAF -> "411004C4\r>"
            ObdCommand.BAROMETRIC_PRESSURE -> "413354\r>"
            ObdCommand.ECU_VOLTAGE -> "41423714\r>"
            else -> "OK\r>"
        }
    }

    fun loseConnection() {
        lost = true
    }
    override fun close() {
        closed = true
    }
}
