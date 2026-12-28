package com.rafi.pblocker.engine.vpn

import java.nio.charset.StandardCharsets

object DnsPacketCodec {
    const val TYPE_A = 1
    const val TYPE_AAAA = 28
    const val TYPE_SVCB = 64
    const val TYPE_HTTPS = 65
    const val CLASS_IN = 1

    private const val FLAGS_NOERROR = 0x8180
    private const val FLAGS_NXDOMAIN = 0x8183
    private const val DEFAULT_TTL_SECONDS = 300

    data class DnsQuery(
        val txId: Int,
        val domain: String,
        val qType: Int,
        val qClass: Int,
        val rawQuery: ByteArray,
        val questionEndOffset: Int
    )

    fun parseQuery(dnsPayload: ByteArray): DnsQuery? {
        if (dnsPayload.size < 17) return null
        val txId = readU16(dnsPayload, 0)
        val flags = readU16(dnsPayload, 2)
        val isQuery = (flags and 0x8000) == 0
        if (!isQuery) return null

        val qdCount = readU16(dnsPayload, 4)
        if (qdCount < 1) return null

        val nameResult = decodeName(dnsPayload, 12) ?: return null
        val qTypeOffset = nameResult.nextOffset
        if (qTypeOffset + 4 > dnsPayload.size) return null

        val qType = readU16(dnsPayload, qTypeOffset)
        val qClass = readU16(dnsPayload, qTypeOffset + 2)
        return DnsQuery(
            txId = txId,
            domain = nameResult.name,
            qType = qType,
            qClass = qClass,
            rawQuery = dnsPayload,
            questionEndOffset = qTypeOffset + 4
        )
    }

    fun buildNxDomain(query: DnsQuery): ByteArray {
        val out = ByteArray(query.questionEndOffset)
        System.arraycopy(query.rawQuery, 0, out, 0, query.questionEndOffset)
        writeU16(out, 0, query.txId)
        writeU16(out, 2, FLAGS_NXDOMAIN)
        writeU16(out, 4, 1) // QDCOUNT
        writeU16(out, 6, 0) // ANCOUNT
        writeU16(out, 8, 0) // NSCOUNT
        writeU16(out, 10, 0) // ARCOUNT
        return out
    }

    fun buildNoData(query: DnsQuery): ByteArray {
        val out = ByteArray(query.questionEndOffset)
        System.arraycopy(query.rawQuery, 0, out, 0, query.questionEndOffset)
        writeU16(out, 0, query.txId)
        writeU16(out, 2, FLAGS_NOERROR)
        writeU16(out, 4, 1)
        writeU16(out, 6, 0)
        writeU16(out, 8, 0)
        writeU16(out, 10, 0)
        return out
    }

    fun buildAddressReply(
        query: DnsQuery,
        recordType: Int,
        addressBytes: ByteArray,
        ttlSeconds: Int = DEFAULT_TTL_SECONDS
    ): ByteArray {
        // Answer section: 2B ptr (0xC00C) + 2B type + 2B class + 4B TTL + 2B rdLen + N bytes IP
        val answerLen = 12 + addressBytes.size
        val out = ByteArray(query.questionEndOffset + answerLen)
        System.arraycopy(query.rawQuery, 0, out, 0, query.questionEndOffset)

        writeU16(out, 0, query.txId)
        writeU16(out, 2, FLAGS_NOERROR)
        writeU16(out, 4, 1) // QDCOUNT
        writeU16(out, 6, 1) // ANCOUNT
        writeU16(out, 8, 0)
        writeU16(out, 10, 0)

        var p = query.questionEndOffset
        out[p++] = 0xC0.toByte()
        out[p++] = 0x0C.toByte() // Compression pointer to offset 12 (QNAME)
        writeU16(out, p, recordType); p += 2
        writeU16(out, p, CLASS_IN); p += 2
        writeU32(out, p, ttlSeconds); p += 4
        writeU16(out, p, addressBytes.size); p += 2
        System.arraycopy(addressBytes, 0, out, p, addressBytes.size)
        return out
    }

    private data class DecodedName(val name: String, val nextOffset: Int)

    private fun decodeName(buf: ByteArray, startOffset: Int): DecodedName? {
        val sb = StringBuilder(64)
        var offset = startOffset
        var nextOffset = -1
        var jumps = 0

        while (offset < buf.size && jumps < 16) {
            val len = buf[offset].toInt() and 0xFF
            if (len == 0) {
                if (nextOffset == -1) nextOffset = offset + 1
                return DecodedName(sb.toString(), nextOffset)
            }
            if ((len and 0xC0) == 0xC0) {
                if (offset + 1 >= buf.size) return null
                if (nextOffset == -1) nextOffset = offset + 2
                val pointer = ((len and 0x3F) shl 8) or (buf[offset + 1].toInt() and 0xFF)
                offset = pointer
                jumps++
                continue
            }
            if ((len and 0xC0) != 0) return null
            offset++
            if (offset + len > buf.size) return null
            if (sb.isNotEmpty()) sb.append('.')
            sb.append(String(buf, offset, len, StandardCharsets.US_ASCII))
            offset += len
        }
        return null
    }

    private fun readU16(buf: ByteArray, offset: Int): Int {
        return ((buf[offset].toInt() and 0xFF) shl 8) or (buf[offset + 1].toInt() and 0xFF)
    }

    private fun writeU16(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 1] = (value and 0xFF).toByte()
    }

    private fun writeU32(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = ((value ushr 24) and 0xFF).toByte()
        buf[offset + 1] = ((value ushr 16) and 0xFF).toByte()
        buf[offset + 2] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 3] = (value and 0xFF).toByte()
    }
}
