package com.machinedashboard.data

import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** Non-suspending observer for diagnostic events, independent of telemetry storage. */
interface ObdTechnicalLog {
    fun event(type: String, vararg fields: Pair<String, Any?>)
    fun frequency(command: String, monotonicNanos: Long)
    fun resetFrequency()

    object Disabled : ObdTechnicalLog {
        override fun event(type: String, vararg fields: Pair<String, Any?>) = Unit
        override fun frequency(command: String, monotonicNanos: Long) = Unit
        override fun resetFrequency() = Unit
    }

    companion object {
        /** Whitelist only typical OBD frame characters; never record free-form adapter identities. */
        fun sanitizeResponse(response: String): String =
            response.uppercase(Locale.ROOT).take(4096).map {
                if (it.isDigit() || it in 'A'..'F' || it == '\r' || it == '\n' ||
                    it == ' ' || it == '>' || it == ':'\n                ) {\n                    it\n                } else {\n                    '*'\n                }
            }.joinToString("")
    }
}

class FrequencyTracker {
    private val previous = ConcurrentHashMap<String, Long>()
    fun sample(command: String, nanos: Long): Double? {
        val old = previous.put(command, nanos) ?: return null
        val elapsed = nanos - old
        return if (elapsed > 0L) 1_000_000_000.0 / elapsed else null
    }
    fun reset() = previous.clear()
}
