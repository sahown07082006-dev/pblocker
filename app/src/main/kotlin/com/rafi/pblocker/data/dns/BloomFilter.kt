package com.rafi.pblocker.data.dns

import java.nio.charset.StandardCharsets
import kotlin.math.ceil
import kotlin.math.ln

/**
 * Compact, zero-dependency, lock-free read Bloom Filter using Kirsch-Mitzenmacher double hashing.
 * 500,000 domains at ~0.5% false-positive rate uses only ~688 KB RAM (vs ~50 MB for HashSet).
 */
class BloomFilter private constructor(
    private val bitSet: LongArray,
    private val numBits: Int,
    private val numHashes: Int
) {
    fun mightContain(value: String): Boolean {
        val h1 = fnv1a32(value)
        val h2 = mix32(value)
        val m = numBits
        for (i in 0 until numHashes) {
            val combined = h1 + i * h2
            val bitIndex = (combined and Int.MAX_VALUE) % m
            val word = bitSet[bitIndex ushr 6]
            if ((word and (1L shl (bitIndex and 63))) == 0L) {
                return false
            }
        }
        return true
    }

    val memoryBytes: Int get() = bitSet.size * 8

    class Builder(expectedElements: Int, falsePositiveRate: Double = 0.005) {
        private val safeExpected = expectedElements.coerceAtLeast(1024)
        private val numBits: Int
        private val numHashes: Int
        private val bitSet: LongArray

        init {
            val ln2 = ln(2.0)
            val mRaw = ceil(-(safeExpected * ln(falsePositiveRate)) / (ln2 * ln2)).toInt()
            // Round up to multiple of 64 bits
            numBits = (((mRaw + 63) / 64) * 64).coerceAtLeast(1024)
            numHashes = ((numBits.toDouble() / safeExpected) * ln2).toInt().coerceIn(4, 12)
            bitSet = LongArray(numBits ushr 6)
        }

        fun add(value: String) {
            val h1 = fnv1a32(value)
            val h2 = mix32(value)
            val m = numBits
            for (i in 0 until numHashes) {
                val combined = h1 + i * h2
                val bitIndex = (combined and Int.MAX_VALUE) % m
                val wordIdx = bitIndex ushr 6
                bitSet[wordIdx] = bitSet[wordIdx] or (1L shl (bitIndex and 63))
            }
        }

        fun build(): BloomFilter = BloomFilter(bitSet, numBits, numHashes)
    }

    companion object {
        private fun fnv1a32(s: String): Int {
            var hash = 0x811c9dc5.toInt()
            val bytes = s.toByteArray(StandardCharsets.UTF_8)
            for (b in bytes) {
                hash = hash xor (b.toInt() and 0xFF)
                hash *= 0x01000193
            }
            return hash
        }

        private fun mix32(s: String): Int {
            var h = 0x9e3779b9.toInt()
            for (i in s.indices) {
                h = h xor s[i].code
                h = (h shl 13) or (h ushr 19)
                h *= 0x85ebca6b.toInt()
            }
            return if (h == 0) 0x27d4eb2d else h
        }

        fun empty(): BloomFilter = BloomFilter(LongArray(16), 1024, 4)
    }
}
