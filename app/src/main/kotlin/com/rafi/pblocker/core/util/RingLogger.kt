package com.rafi.pblocker.core.util

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

class RingLogger(private val maxEntries: Int = 250) {

    enum class Level { INFO, WARN, BLOCK, TAMPER, ERROR }

    data class LogEntry(
        val id: Long,
        val timestampMs: Long,
        val formattedTime: String,
        val level: Level,
        val tag: String,
        val message: String
    )

    private val lock = Any()
    private val buffer = ArrayDeque<LogEntry>(maxEntries)
    private val counter = AtomicLong(0L)
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    private val _entries = MutableStateFlow<List<LogEntry>>(emptyList())
    val entries: StateFlow<List<LogEntry>> = _entries.asStateFlow()

    fun info(tag: String, message: String) = append(Level.INFO, tag, message)
    fun warn(tag: String, message: String) = append(Level.WARN, tag, message)
    fun block(tag: String, message: String) = append(Level.BLOCK, tag, message)
    fun tamper(tag: String, message: String) = append(Level.TAMPER, tag, message)
    fun error(tag: String, message: String, throwable: Throwable? = null) {
        val fullMsg = if (throwable != null) {
            "$message (${throwable.javaClass.simpleName}: ${throwable.message ?: "unknown"})"
        } else {
            message
        }
        append(Level.ERROR, tag, fullMsg)
    }

    fun clear() {
        synchronized(lock) {
            buffer.clear()
            _entries.value = emptyList()
        }
    }

    private fun append(level: Level, tag: String, message: String) {
        val now = System.currentTimeMillis()
        val entry = synchronized(lock) {
            val item = LogEntry(
                id = counter.incrementAndGet(),
                timestampMs = now,
                formattedTime = timeFormat.format(Date(now)),
                level = level,
                tag = tag,
                message = message
            )
            if (buffer.size >= maxEntries) {
                buffer.removeLast()
            }
            buffer.addFirst(item)
            _entries.value = buffer.toList()
            item
        }

        val androidTag = "PBlocker/$tag"
        when (level) {
            Level.INFO, Level.BLOCK -> Log.i(androidTag, entry.message)
            Level.WARN, Level.TAMPER -> Log.w(androidTag, entry.message)
            Level.ERROR -> Log.e(androidTag, entry.message)
        }
    }
}
