package com.rafi.pblocker.data.dns

import com.rafi.pblocker.core.config.BlockerConstants
import com.rafi.pblocker.core.util.RingLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

class BlocklistUpdater(private val logger: RingLogger) {

    suspend fun downloadAndMerge(
        targetFile: File,
        urls: List<String> = BlockerConstants.DEFAULT_BLOCKLIST_URLS,
        maxDomains: Int = MAX_DOMAINS
    ): Result<Int> = withContext(Dispatchers.IO) {
        val merged = LinkedHashSet<String>(minOf(maxDomains, 120_000))
        var successfulSources = 0

        for (urlStr in urls) {
            try {
                val countBefore = merged.size
                fetchIntoSet(urlStr, merged, maxDomains)
                if (merged.size > countBefore) {
                    successfulSources++
                    logger.info("Blocklist", "Fetched ${merged.size - countBefore} domains from $urlStr")
                }
            } catch (t: Throwable) {
                logger.warn("Blocklist", "Failed source $urlStr: ${t.message}")
            }
            if (merged.size >= maxDomains) break
        }

        if (successfulSources == 0 || merged.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("No blocklist source could be fetched"))
        }

        try {
            val parent = targetFile.parentFile
            if (parent != null && !parent.exists()) parent.mkdirs()

            val tempFile = File(targetFile.absolutePath + ".tmp")
            tempFile.bufferedWriter(StandardCharsets.UTF_8).use { writer ->
                merged.forEach { domain ->
                    writer.write(domain)
                    writer.newLine()
                }
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            Result.success(merged.size)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private fun fetchIntoSet(urlStr: String, target: MutableSet<String>, maxDomains: Int) {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 25_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "PBlocker-Android/1.0")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            BufferedReader(InputStreamReader(conn.inputStream, StandardCharsets.UTF_8)).useLines { lines ->
                for (raw in lines) {
                    if (target.size >= maxDomains) break
                    val parsed = DomainMatcher.parseRuleLine(raw)
                    if (parsed != null) target.add(parsed)
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        // Safe memory ceiling for mobile devices (180k domains ~ 18-24 MB RAM)
        const val MAX_DOMAINS = 180_000
    }
}
