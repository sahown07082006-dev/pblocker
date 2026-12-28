package com.rafi.pblocker.data.remote

import android.os.Build
import com.rafi.pblocker.core.config.BlockerConstants
import com.rafi.pblocker.core.storage.SecurePrefs
import com.rafi.pblocker.core.util.RingLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class HeartbeatClient(
    private val prefs: SecurePrefs,
    private val logger: RingLogger
) {
    val isConfigured: Boolean
        get() = prefs.telegramBotToken.isNotBlank() && prefs.telegramChatId.isNotBlank()

    suspend fun sendAlert(title: String, detail: String): Result<Unit> {
        val text = "🚨 PBlocker Alert [${Build.MODEL}]\n$title\n$detail\nMode: ${prefs.blockModeName} | Blocked: ${prefs.blockedCount} | Tamper: ${prefs.tamperCount}"
        return sendTelegramMessage(text)
    }

    suspend fun sendTestMessage(): Result<Unit> {
        val text = "✅ PBlocker Connected [${Build.MODEL}]\nAccountability alerts are active.\nCurrent mode: ${prefs.blockModeName}"
        return sendTelegramMessage(text)
    }

    suspend fun sendHeartbeatIfDue(vpnRunning: Boolean, deviceOwner: Boolean): Boolean {
        if (!isConfigured) return false
        val now = System.currentTimeMillis()
        if (now - prefs.lastHeartbeatUtcMs < BlockerConstants.HEARTBEAT_INTERVAL_MS) {
            return false
        }
        val statusIcon = if (vpnRunning) "🟢" else "🔴"
        val mdmText = if (deviceOwner) "ON" else "OFF"
        val text = "$statusIcon PBlocker Heartbeat [${Build.MODEL}]\nMode: ${prefs.blockModeName} | VPN: ${if (vpnRunning) "UP" else "DOWN"} | MDM: $mdmText\nBlocked: ${prefs.blockedCount} | Tampers: ${prefs.tamperCount}"
        val result = sendTelegramMessage(text)
        if (result.isSuccess) {
            prefs.lastHeartbeatUtcMs = now
            return true
        }
        return false
    }

    private suspend fun sendTelegramMessage(message: String): Result<Unit> = withContext(Dispatchers.IO) {
        val token = prefs.telegramBotToken
        val chatId = prefs.telegramChatId
        if (token.isBlank() || chatId.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Telegram bot token or chat ID not set"))
        }

        var conn: HttpURLConnection? = null
        try {
            val endpoint = URL("https://api.telegram.org/bot$token/sendMessage")
            val body = "chat_id=${URLEncoder.encode(chatId, "UTF-8")}" +
                "&text=${URLEncoder.encode(message, "UTF-8")}" +
                "&disable_web_page_preview=true"

            conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 5000
                readTimeout = 6000
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            }
            OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { writer ->
                writer.write(body)
                writer.flush()
            }
            val code = conn.responseCode
            if (code in 200..299) {
                logger.info("Alert", "Telegram notification delivered")
                Result.success(Unit)
            } else {
                logger.warn("Alert", "Telegram API returned HTTP $code")
                Result.failure(IllegalStateException("Telegram HTTP $code"))
            }
        } catch (t: Throwable) {
            logger.warn("Alert", "Telegram delivery failed: ${t.message}")
            Result.failure(t)
        } finally {
            conn?.disconnect()
        }
    }
}
