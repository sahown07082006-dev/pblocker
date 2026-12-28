package com.rafi.pblocker.core.time

import android.os.SystemClock
import com.rafi.pblocker.core.config.BlockerConstants
import com.rafi.pblocker.core.storage.SecurePrefs
import com.rafi.pblocker.core.util.RingLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

class NtpTimeProvider(
    private val prefs: SecurePrefs,
    private val logger: RingLogger
) {
    data class TrustedTime(
        val epochMs: Long,
        val isNetworkVerified: Boolean,
        val clockSpoofDetected: Boolean
    )

    @Volatile
    private var anchorUtcMs: Long = prefs.lastVerifiedUtcMs

    @Volatile
    private var anchorElapsedMs: Long = prefs.lastElapsedRealtimeMs

    @Volatile
    private var lastSyncElapsedMs: Long = 0L

    /**
     * Returns best available anti-spoofed UTC time without blocking the main thread.
     * Prefers NTP-anchored monotonic time; detects manual forward/backward clock jumps.
     */
    fun nowTrusted(): TrustedTime {
        val systemNow = System.currentTimeMillis()
        val elapsedNow = SystemClock.elapsedRealtime()

        // Valid monotonic anchor within current boot session
        val hasSameBootAnchor = anchorUtcMs > 0L && anchorElapsedMs > 0L && elapsedNow >= anchorElapsedMs
        if (hasSameBootAnchor) {
            val monotonicUtc = anchorUtcMs + (elapsedNow - anchorElapsedMs)
            val driftMs = kotlin.math.abs(systemNow - monotonicUtc)
            val spoofed = driftMs > MAX_ALLOWED_CLOCK_DRIFT_MS
            val networkFresh = lastSyncElapsedMs > 0L &&
                (elapsedNow - lastSyncElapsedMs) <= BlockerConstants.NTP_SYNC_VALIDITY_MS
            return TrustedTime(
                epochMs = monotonicUtc,
                isNetworkVerified = networkFresh,
                clockSpoofDetected = spoofed
            )
        }

        // Reboot occurred before fresh NTP sync: never allow time to move backward past last verified UTC
        val savedUtc = prefs.lastVerifiedUtcMs
        if (savedUtc > 0L && systemNow < savedUtc) {
            return TrustedTime(
                epochMs = savedUtc,
                isNetworkVerified = false,
                clockSpoofDetected = true
            )
        }

        return TrustedTime(
            epochMs = systemNow,
            isNetworkVerified = false,
            clockSpoofDetected = false
        )
    }

    /**
     * Performs RFC 4330 SNTP sync across multiple servers with failover.
     */
    suspend fun syncFromNetwork(): Boolean = withContext(Dispatchers.IO) {
        for (server in BlockerConstants.NTP_SERVERS) {
            try {
                val ntpUtcMs = querySntp(server)
                if (ntpUtcMs > MIN_VALID_EPOCH_MS) {
                    val elapsed = SystemClock.elapsedRealtime()
                    val systemNow = System.currentTimeMillis()
                    anchorUtcMs = ntpUtcMs
                    anchorElapsedMs = elapsed
                    lastSyncElapsedMs = elapsed
                    prefs.saveNtpAnchor(ntpUtcMs, elapsed)

                    if (kotlin.math.abs(systemNow - ntpUtcMs) > MAX_ALLOWED_CLOCK_DRIFT_MS) {
                        logger.tamper("NTP", "System clock mismatch detected vs $server")
                    } else {
                        logger.info("NTP", "Trusted time synced from $server")
                    }
                    return@withContext true
                }
            } catch (_: Throwable) {
                // Try next server
            }
        }
        logger.warn("NTP", "All NTP servers unreachable; using monotonic fallback")
        false
    }

    private fun querySntp(host: String): Long {
        val buffer = ByteArray(NTP_PACKET_SIZE)
        buffer[0] = NTP_MODE_CLIENT_V3 // LI=0, VN=3, Mode=3 (Client)

        DatagramSocket().use { socket ->
            socket.soTimeout = BlockerConstants.NTP_TIMEOUT_MS
            val address = InetAddress.getByName(host)
            val request = DatagramPacket(buffer, buffer.size, address, BlockerConstants.NTP_PORT)
            val requestTime = System.currentTimeMillis()
            val requestElapsed = SystemClock.elapsedRealtime()

            socket.send(request)
            val response = DatagramPacket(buffer, buffer.size)
            socket.receive(response)

            val responseElapsed = SystemClock.elapsedRealtime()
            val receiveTime = requestTime + (responseElapsed - requestElapsed)

            val originateTime = readTimeStamp(buffer, OFFSET_ORIGINATE_TIME)
            val receiveStamp = readTimeStamp(buffer, OFFSET_RECEIVE_TIME)
            val transmitStamp = readTimeStamp(buffer, OFFSET_TRANSMIT_TIME)

            val offsetMs = if (originateTime > 0L) {
                ((receiveStamp - originateTime) + (transmitStamp - receiveTime)) / 2L
            } else {
                transmitStamp - receiveTime
            }
            return receiveTime + offsetMs
        }
    }

    private fun readTimeStamp(buffer: ByteArray, offset: Int): Long {
        val seconds = readUnsigned32(buffer, offset)
        val fraction = readUnsigned32(buffer, offset + 4)
        if (seconds == 0L && fraction == 0L) return 0L
        return (seconds - OFFSET_1900_TO_1970) * 1000L + (fraction * 1000L) / 0x100000000L
    }

    private fun readUnsigned32(buffer: ByteArray, offset: Int): Long {
        val b0 = buffer[offset].toLong() and 0xFFL
        val b1 = buffer[offset + 1].toLong() and 0xFFL
        val b2 = buffer[offset + 2].toLong() and 0xFFL
        val b3 = buffer[offset + 3].toLong() and 0xFFL
        return (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
    }

    companion object {
        private const val NTP_PACKET_SIZE = 48
        private const val NTP_MODE_CLIENT_V3: Byte = 0x1B
        private const val OFFSET_ORIGINATE_TIME = 24
        private const val OFFSET_RECEIVE_TIME = 32
        private const val OFFSET_TRANSMIT_TIME = 40
        private const val OFFSET_1900_TO_1970 = 2_208_988_800L
        private const val MIN_VALID_EPOCH_MS = 1_704_067_200_000L // 2024-01-01
        private const val MAX_ALLOWED_CLOCK_DRIFT_MS = 5 * 60 * 1000L // 5 min
    }
}
