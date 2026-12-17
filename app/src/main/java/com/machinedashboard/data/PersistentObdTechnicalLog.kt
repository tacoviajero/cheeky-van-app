package com.machinedashboard.data

import android.content.Context
import androidx.core.content.edit
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Private rotating JSONL log. Acquisition only enqueues into a bounded queue; all disk I/O
 * including export uses Dispatchers.IO. Errors and overload never interrupt an OBD request.
 */
class PersistentObdTechnicalLog(
    context: Context,
    private val directory: File = File(context.filesDir, "obd-technical-log")
) : ObdTechnicalLog {
    private val preferences = context.getSharedPreferences(
        "obd_technical_log",
        Context.MODE_PRIVATE
    )
    private val queue = ArrayBlockingQueue<String>(512)
    private val wake = Channel<Unit>(Channel.CONFLATED)
    private val lock = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dropped = AtomicLong()
    private val tracker = FrequencyTracker()
    private val appVersion =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName

    @Volatile private var enabled = preferences.getBoolean("enabled", false)

    @Volatile private var failure: String? = null

    val isEnabled: Boolean get() = enabled
    val storageError: String? get() = failure
    val droppedEvents: Long get() = dropped.get()

    init {
        scope.launch {
            for (ignored in wake) {
                lock.withLock { drain() }
            }
        }
    }

    fun setEnabled(value: Boolean) {
        enabled = value
        preferences.edit { putBoolean("enabled", value) }
        tracker.reset()
        if (value) event("logging_enabled") else queue.clear()
    }

    override fun resetFrequency() = tracker.reset()

    override fun frequency(command: String, monotonicNanos: Long) {
        if (!enabled) return
        tracker.sample(command, monotonicNanos)?.let {
            event("pid_frequency", "command" to command, "hz" to it)
        }
    }

    override fun event(type: String, vararg fields: Pair<String, Any?>) {
        if (!enabled) return
        val values = linkedMapOf<String, Any?>(
            "timestamp" to timestamp(),
            "type" to type,
            "appVersion" to appVersion
        )
        val allowed = setOf(
            "command", "response", "latencyMs", "protocol",
            "supportedPids", "hz", "target", "reason", "requested"
        )
        fields.filter { it.first in allowed }.forEach { (key, value) -> values[key] = value }
        if (!queue.offer(JsonlCodec.encode(values))) {
            dropped.incrementAndGet()
        } else {
            wake.trySend(Unit)
        }
    }

    /** Explicit snapshot. Serialize against rotation and flush queued records first. */
    suspend fun exportTo(output: OutputStream): Boolean = withContext(Dispatchers.IO) {
        try {
            lock.withLock {
                drain()
                output.use { stream ->
                    val files = (3 downTo 1).map { File(directory, "log-$it.jsonl") } +
                        File(directory, "current.jsonl")
                    files.filter { it.isFile }.forEach { file ->
                        file.inputStream().use { it.copyTo(stream) }
                    }
                }
            }
            true
        } catch (_: IOException) {
            failure = "No se pudo exportar el registro OBD"
            false
        } catch (_: SecurityException) {
            failure = "Exportación OBD denegada"
            false
        }
    }

    private fun drain() {
        var line = queue.poll()
        while (line != null) {
            try {
                append(line)
                failure = null
            } catch (_: IOException) {
                failure = "No se pudo guardar el registro OBD"
                dropped.incrementAndGet()
            } catch (_: SecurityException) {
                failure = "Acceso al registro OBD denegado"
                dropped.incrementAndGet()
            }
            line = queue.poll()
        }
    }

    private fun append(line: String) {
        if (!directory.exists() && !directory.mkdirs()) throw IOException("Directory unavailable")
        val current = File(directory, "current.jsonl")
        if (current.length() + line.toByteArray(Charsets.UTF_8).size + 1 > MAX_BYTES) {
            // Rotate with a maximum of four private files (8 MiB total).
            val oldest = File(directory, "log-3.jsonl")
            if (oldest.exists() && !oldest.delete()) throw IOException("Rotation failed")
            for (index in 2 downTo 1) {
                val source = File(directory, "log-$index.jsonl")
                if (source.exists() &&
                    !source.renameTo(File(directory, "log-${index + 1}.jsonl"))
                ) {
                    throw IOException("Rotation failed")
                }
            }
            if (current.exists() && !current.renameTo(File(directory, "log-1.jsonl"))) {
                throw IOException("Rotation failed")
            }
        }
        FileOutputStream(current, true).use { stream ->
            stream.write((line + "\n").toByteArray(Charsets.UTF_8))
        }
    }

    private fun timestamp(): String {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ROOT)
        format.timeZone = TimeZone.getTimeZone("UTC")
        return format.format(Date())
    }

    companion object {
        private const val MAX_BYTES = 2L * 1024 * 1024
    }
}

internal object JsonlCodec {
    fun encode(fields: Map<String, Any?>): String =
        fields.entries.joinToString(",", "{", "}") { (key, value) ->
            quote(key) + ":" + encodeValue(value)
        }

    private fun encodeValue(value: Any?): String = when (value) {
        null -> "null"
        is Boolean -> value.toString()
        is Number -> if (value.toDouble().isFinite()) value.toString() else "null"
        is Iterable<*> -> value.joinToString(",", "[", "]") { encodeValue(it) }
        else -> quote(value.toString())
    }

    private fun quote(value: String): String = buildString {
        append('"')
        value.forEach { c ->
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c.code < 32) append("?") else append(c)
            }
        }
        append('"')
    }
}
