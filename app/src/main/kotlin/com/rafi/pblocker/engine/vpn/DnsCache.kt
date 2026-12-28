package com.rafi.pblocker.engine.vpn

import java.util.Locale

/**
 * Bounded, TTL-aware in-memory LRU DNS cache.
 * Eliminates repeat upstream UDP round-trips so normal browsing feels instant.
 */
class DnsCache(private val maxEntries: Int = 1024) {

    private data class Entry(
        val responseBytes: ByteArray,
        val expiresAtMs: Long
    )

    private val lock = Any()
    private val map = object : LinkedHashMap<String, Entry>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>?): Boolean {
            return size > maxEntries
        }
    }

    fun get(query: DnsPacketCodec.DnsQuery): ByteArray? {
        val key = cacheKey(query)
        val now = System.currentTimeMillis()
        val cached = synchronized(lock) {
            val item = map[key] ?: return null
            if (now >= item.expiresAtMs) {
                map.remove(key)
                return null
            }
            item.responseBytes
        }
        // Clone and patch transaction ID to match incoming client query
        val out = cached.copyOf()
        out[0] = ((query.txId ushr 8) and 0xFF).toByte()
        out[1] = (query.txId and 0xFF).toByte()
        return out
    }

    fun put(query: DnsPacketCodec.DnsQuery, response: ByteArray) {
        if (response.size < 12) return
        val rcode = response[3].toInt() and 0x0F
        if (rcode != 0) return // Only cache NOERROR responses

        val anCount = ((response[6].toInt() and 0xFF) shl 8) or (response[7].toInt() and 0xFF)
        val ttlSeconds = if (anCount > 0) DEFAULT_HIT_TTL_SEC else DEFAULT_NODATA_TTL_SEC
        val expiresAt = System.currentTimeMillis() + (ttlSeconds * 1000L)

        synchronized(lock) {
            map[cacheKey(query)] = Entry(response.copyOf(), expiresAt)
        }
    }

    fun clear() {
        synchronized(lock) { map.clear() }
    }

    private fun cacheKey(query: DnsPacketCodec.DnsQuery): String {
        return "${query.domain.lowercase(Locale.ROOT)}:${query.qType}:${query.qClass}"
    }

    companion object {
        private const val DEFAULT_HIT_TTL_SEC = 120L
        private const val DEFAULT_NODATA_TTL_SEC = 30L
    }
}
