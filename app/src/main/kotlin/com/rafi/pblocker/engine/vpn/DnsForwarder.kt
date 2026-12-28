package com.rafi.pblocker.engine.vpn

import com.rafi.pblocker.core.config.BlockerConstants
import com.rafi.pblocker.core.util.RingLogger
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

class DnsForwarder(
    private val protectSocket: (DatagramSocket) -> Boolean,
    private val logger: RingLogger,
    private val dnsCache: DnsCache = DnsCache()
) {
    private data class CachedIp(val bytes: ByteArray, val expiresAtMs: Long)

    private val upstreamAddresses: List<InetAddress> = BlockerConstants.UPSTREAM_DNS_IPV4.map {
        InetAddress.getByName(it)
    }
    private val preferredServerIndex = AtomicInteger(0)
    private val safeHostCache = ConcurrentHashMap<String, CachedIp>()

    fun forward(rawDnsQuery: ByteArray, parsedQuery: DnsPacketCodec.DnsQuery? = null): ByteArray? {
        if (parsedQuery != null) {
            dnsCache.get(parsedQuery)?.let { return it }
        }

        val count = upstreamAddresses.size
        val startIdx = preferredServerIndex.get().coerceIn(0, count - 1)

        for (offset in 0 until count) {
            val idx = (startIdx + offset) % count
            val server = upstreamAddresses[idx]
            try {
                DatagramSocket().use { socket ->
                    protectSocket(socket)
                    socket.soTimeout = FAST_DNS_TIMEOUT_MS
                    val request = DatagramPacket(
                        rawDnsQuery,
                        rawDnsQuery.size,
                        server,
                        BlockerConstants.DNS_PORT
                    )
                    socket.send(request)

                    val recvBuf = ByteArray(4096)
                    val response = DatagramPacket(recvBuf, recvBuf.size)
                    socket.receive(response)
                    val replyBytes = recvBuf.copyOf(response.length)
                    if (offset > 0) {
                        preferredServerIndex.set(idx)
                    }
                    if (parsedQuery != null) {
                        dnsCache.put(parsedQuery, replyBytes)
                    }
                    return replyBytes
                }
            } catch (_: Throwable) {
                // Fast failover to next family-safe resolver
            }
        }
        logger.warn("DNS", "Upstream DNS servers timed out")
        return null
    }

    fun resolveSafeHostIpv4(host: String): ByteArray? {
        val now = System.currentTimeMillis()
        val cached = safeHostCache[host]
        if (cached != null && now < cached.expiresAtMs) {
            return cached.bytes
        }
        return try {
            val resolved = InetAddress.getAllByName(host)
                .firstOrNull { it is Inet4Address }
                ?.address
            if (resolved != null && resolved.size == 4) {
                safeHostCache[host] = CachedIp(resolved, now + CACHE_TTL_MS)
            }
            resolved
        } catch (_: Throwable) {
            null
        }
    }

    companion object {
        private const val FAST_DNS_TIMEOUT_MS = 1200
        private const val CACHE_TTL_MS = 5 * 60 * 1000L
    }
}
