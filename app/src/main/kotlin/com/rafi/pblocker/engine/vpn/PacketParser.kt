package com.rafi.pblocker.engine.vpn

object PacketParser {
    const val PROTO_TCP = 6
    const val PROTO_UDP = 17

    data class IpPacket(
        val version: Int,
        val ipHeaderLen: Int,
        val totalLen: Int,
        val protocol: Int,
        val srcIp: ByteArray,
        val dstIp: ByteArray,
        val srcPort: Int,
        val dstPort: Int,
        val l4HeaderLen: Int,
        val payloadOffset: Int,
        val payloadLen: Int,
        val raw: ByteArray
    )

    fun parse(packet: ByteArray, length: Int): IpPacket? {
        if (length < 20) return null
        val version = (packet[0].toInt() ushr 4) and 0x0F
        return when (version) {
            4 -> parseIpv4(packet, length)
            6 -> parseIpv6(packet, length)
            else -> null
        }
    }

    private fun parseIpv4(packet: ByteArray, length: Int): IpPacket? {
        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (ihl < 20 || length < ihl) return null
        val totalLen = readU16(packet, 2).coerceAtMost(length)
        val protocol = packet[9].toInt() and 0xFF
        val srcIp = packet.copyOfRange(12, 16)
        val dstIp = packet.copyOfRange(16, 20)

        return when (protocol) {
            PROTO_UDP -> {
                if (totalLen < ihl + 8) return null
                val srcPort = readU16(packet, ihl)
                val dstPort = readU16(packet, ihl + 2)
                val udpLen = readU16(packet, ihl + 4)
                val payloadLen = (udpLen - 8).coerceAtLeast(0).coerceAtMost(totalLen - ihl - 8)
                IpPacket(
                    version = 4,
                    ipHeaderLen = ihl,
                    totalLen = totalLen,
                    protocol = PROTO_UDP,
                    srcIp = srcIp,
                    dstIp = dstIp,
                    srcPort = srcPort,
                    dstPort = dstPort,
                    l4HeaderLen = 8,
                    payloadOffset = ihl + 8,
                    payloadLen = payloadLen,
                    raw = packet
                )
            }
            PROTO_TCP -> {
                if (totalLen < ihl + 20) return null
                val srcPort = readU16(packet, ihl)
                val dstPort = readU16(packet, ihl + 2)
                val dataOffset = ((packet[ihl + 12].toInt() ushr 4) and 0x0F) * 4
                if (dataOffset < 20 || totalLen < ihl + dataOffset) return null
                val payloadLen = (totalLen - ihl - dataOffset).coerceAtLeast(0)
                IpPacket(
                    version = 4,
                    ipHeaderLen = ihl,
                    totalLen = totalLen,
                    protocol = PROTO_TCP,
                    srcIp = srcIp,
                    dstIp = dstIp,
                    srcPort = srcPort,
                    dstPort = dstPort,
                    l4HeaderLen = dataOffset,
                    payloadOffset = ihl + dataOffset,
                    payloadLen = payloadLen,
                    raw = packet
                )
            }
            else -> null
        }
    }

    private fun parseIpv6(packet: ByteArray, length: Int): IpPacket? {
        if (length < 40) return null
        val payloadLengthHeader = readU16(packet, 4)
        val totalLen = (40 + payloadLengthHeader).coerceAtMost(length)
        val nextHeader = packet[6].toInt() and 0xFF
        val srcIp = packet.copyOfRange(8, 24)
        val dstIp = packet.copyOfRange(24, 40)

        return when (nextHeader) {
            PROTO_UDP -> {
                if (totalLen < 48) return null
                val srcPort = readU16(packet, 40)
                val dstPort = readU16(packet, 42)
                val udpLen = readU16(packet, 44)
                val payloadLen = (udpLen - 8).coerceAtLeast(0).coerceAtMost(totalLen - 48)
                IpPacket(
                    version = 6,
                    ipHeaderLen = 40,
                    totalLen = totalLen,
                    protocol = PROTO_UDP,
                    srcIp = srcIp,
                    dstIp = dstIp,
                    srcPort = srcPort,
                    dstPort = dstPort,
                    l4HeaderLen = 8,
                    payloadOffset = 48,
                    payloadLen = payloadLen,
                    raw = packet
                )
            }
            PROTO_TCP -> {
                if (totalLen < 60) return null
                val srcPort = readU16(packet, 40)
                val dstPort = readU16(packet, 42)
                val dataOffset = ((packet[52].toInt() ushr 4) and 0x0F) * 4
                if (dataOffset < 20 || totalLen < 40 + dataOffset) return null
                val payloadLen = (totalLen - 40 - dataOffset).coerceAtLeast(0)
                IpPacket(
                    version = 6,
                    ipHeaderLen = 40,
                    totalLen = totalLen,
                    protocol = PROTO_TCP,
                    srcIp = srcIp,
                    dstIp = dstIp,
                    srcPort = srcPort,
                    dstPort = dstPort,
                    l4HeaderLen = dataOffset,
                    payloadOffset = 40 + dataOffset,
                    payloadLen = payloadLen,
                    raw = packet
                )
            }
            else -> null
        }
    }

    fun buildUdpReply(request: IpPacket, dnsPayload: ByteArray): ByteArray {
        return if (request.version == 4) {
            buildIpv4UdpReply(request, dnsPayload)
        } else {
            buildIpv6UdpReply(request, dnsPayload)
        }
    }

    private fun buildIpv4UdpReply(request: IpPacket, payload: ByteArray): ByteArray {
        val ipHeaderLen = 20
        val udpLen = 8 + payload.size
        val totalLen = ipHeaderLen + udpLen
        val out = ByteArray(totalLen)

        // IPv4 Header
        out[0] = 0x45.toByte()
        out[1] = 0x00
        writeU16(out, 2, totalLen)
        writeU16(out, 4, 0) // Identification
        out[6] = 0x40.toByte() // Don't Fragment
        out[7] = 0x00
        out[8] = 64.toByte() // TTL
        out[9] = PROTO_UDP.toByte()
        writeU16(out, 10, 0) // Checksum placeholder
        System.arraycopy(request.dstIp, 0, out, 12, 4) // Swapped src
        System.arraycopy(request.srcIp, 0, out, 16, 4) // Swapped dst
        writeU16(out, 10, ipv4HeaderChecksum(out, 0, ipHeaderLen))

        // UDP Header
        writeU16(out, 20, request.dstPort)
        writeU16(out, 22, request.srcPort)
        writeU16(out, 24, udpLen)
        writeU16(out, 26, 0) // Checksum placeholder
        System.arraycopy(payload, 0, out, 28, payload.size)

        val udpSum = ipv4L4Checksum(out, 12, 16, PROTO_UDP, 20, udpLen)
        writeU16(out, 26, if (udpSum == 0) 0xFFFF else udpSum)
        return out
    }

    private fun buildIpv6UdpReply(request: IpPacket, payload: ByteArray): ByteArray {
        val udpLen = 8 + payload.size
        val totalLen = 40 + udpLen
        val out = ByteArray(totalLen)

        // IPv6 Header
        out[0] = 0x60.toByte()
        writeU16(out, 4, udpLen)
        out[6] = PROTO_UDP.toByte()
        out[7] = 64.toByte() // Hop Limit
        System.arraycopy(request.dstIp, 0, out, 8, 16)  // Swapped src
        System.arraycopy(request.srcIp, 0, out, 24, 16) // Swapped dst

        // UDP Header
        writeU16(out, 40, request.dstPort)
        writeU16(out, 42, request.srcPort)
        writeU16(out, 44, udpLen)
        writeU16(out, 46, 0)
        System.arraycopy(payload, 0, out, 48, payload.size)

        val udpSum = ipv6L4Checksum(out, 8, 24, PROTO_UDP, 40, udpLen)
        writeU16(out, 46, if (udpSum == 0) 0xFFFF else udpSum)
        return out
    }

    /**
     * Synthesizes a clean TCP RST+ACK reply for blocked IPv4 TCP DoH/DoT flows
     * so apps fail fast instead of hanging for 30+ seconds.
     */
    fun buildIpv4TcpRst(request: IpPacket): ByteArray? {
        if (request.version != 4 || request.protocol != PROTO_TCP) return null
        val tcpFlags = request.raw[request.ipHeaderLen + 13].toInt() and 0xFF
        if ((tcpFlags and 0x04) != 0) return null // Already RST

        val isSyn = (tcpFlags and 0x02) != 0
        val srcSeq = readU32(request.raw, request.ipHeaderLen + 4)
        val ackNum = (srcSeq + if (isSyn) 1L else request.payloadLen.toLong()) and 0xFFFFFFFFL

        val out = ByteArray(40)
        out[0] = 0x45.toByte()
        writeU16(out, 2, 40)
        out[8] = 64.toByte()
        out[9] = PROTO_TCP.toByte()
        System.arraycopy(request.dstIp, 0, out, 12, 4)
        System.arraycopy(request.srcIp, 0, out, 16, 4)
        writeU16(out, 10, ipv4HeaderChecksum(out, 0, 20))

        writeU16(out, 20, request.dstPort)
        writeU16(out, 22, request.srcPort)
        writeU32(out, 24, 0L)
        writeU32(out, 28, ackNum)
        out[32] = 0x50.toByte() // 20-byte TCP header
        out[33] = 0x14.toByte() // RST + ACK
        writeU16(out, 36, ipv4L4Checksum(out, 12, 16, PROTO_TCP, 20, 20))
        return out
    }

    fun formatIp(ip: ByteArray): String {
        return if (ip.size == 4) {
            "${ip[0].toInt() and 0xFF}.${ip[1].toInt() and 0xFF}.${ip[2].toInt() and 0xFF}.${ip[3].toInt() and 0xFF}"
        } else if (ip.size == 16) {
            java.net.InetAddress.getByAddress(ip).hostAddress ?: ""
        } else {
            ""
        }
    }

    fun readU16(buf: ByteArray, offset: Int): Int {
        return ((buf[offset].toInt() and 0xFF) shl 8) or (buf[offset + 1].toInt() and 0xFF)
    }

    fun readU32(buf: ByteArray, offset: Int): Long {
        return ((buf[offset].toLong() and 0xFFL) shl 24) or
            ((buf[offset + 1].toLong() and 0xFFL) shl 16) or
            ((buf[offset + 2].toLong() and 0xFFL) shl 8) or
            (buf[offset + 3].toLong() and 0xFFL)
    }

    private fun writeU16(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 1] = (value and 0xFF).toByte()
    }

    private fun writeU32(buf: ByteArray, offset: Int, value: Long) {
        buf[offset] = ((value ushr 24) and 0xFFL).toByte()
        buf[offset + 1] = ((value ushr 16) and 0xFFL).toByte()
        buf[offset + 2] = ((value ushr 8) and 0xFFL).toByte()
        buf[offset + 3] = (value and 0xFFL).toByte()
    }

    private fun ipv4HeaderChecksum(buf: ByteArray, offset: Int, len: Int): Int {
        var sum = 0
        var i = offset
        while (i < offset + len) {
            sum += readU16(buf, i)
            i += 2
        }
        while ((sum ushr 16) != 0) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        return sum.inv() and 0xFFFF
    }

    private fun ipv4L4Checksum(
        buf: ByteArray,
        srcOffset: Int,
        dstOffset: Int,
        protocol: Int,
        l4Offset: Int,
        l4Len: Int
    ): Int {
        var sum = 0
        sum += readU16(buf, srcOffset) + readU16(buf, srcOffset + 2)
        sum += readU16(buf, dstOffset) + readU16(buf, dstOffset + 2)
        sum += protocol
        sum += l4Len
        return finishChecksum(sum, buf, l4Offset, l4Len)
    }

    private fun ipv6L4Checksum(
        buf: ByteArray,
        srcOffset: Int,
        dstOffset: Int,
        protocol: Int,
        l4Offset: Int,
        l4Len: Int
    ): Int {
        var sum = 0
        for (i in 0 until 16 step 2) sum += readU16(buf, srcOffset + i)
        for (i in 0 until 16 step 2) sum += readU16(buf, dstOffset + i)
        sum += (l4Len ushr 16) and 0xFFFF
        sum += l4Len and 0xFFFF
        sum += protocol
        return finishChecksum(sum, buf, l4Offset, l4Len)
    }

    private fun finishChecksum(initialSum: Int, buf: ByteArray, offset: Int, len: Int): Int {
        var sum = initialSum
        var i = offset
        val end = offset + len
        while (i + 1 < end) {
            sum += readU16(buf, i)
            i += 2
        }
        if (i < end) {
            sum += (buf[i].toInt() and 0xFF) shl 8
        }
        while ((sum ushr 16) != 0) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        return sum.inv() and 0xFFFF
    }
}
