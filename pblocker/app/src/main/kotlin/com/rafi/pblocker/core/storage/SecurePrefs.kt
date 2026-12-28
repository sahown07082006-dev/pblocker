package com.rafi.pblocker.core.storage

import android.content.Context
import android.content.SharedPreferences
import com.rafi.pblocker.core.config.BlockerConstants

class SecurePrefs(
    context: Context,
    private val integrityGuard: IntegrityGuard
) {
    private val storageContext: Context = context.applicationContext.createDeviceProtectedStorageContext()
    private val prefs: SharedPreferences = storageContext.getSharedPreferences(
        BlockerConstants.PREFS_NAME,
        Context.MODE_PRIVATE
    )

    var blockModeName: String
        get() = prefs.getString(BlockerConstants.KEY_BLOCK_MODE, "STANDARD") ?: "STANDARD"
        set(value) {
            prefs.edit().putString(BlockerConstants.KEY_BLOCK_MODE, value).commit()
            reseal()
        }

    var safeSearchEnabled: Boolean
        get() = prefs.getBoolean(BlockerConstants.KEY_SAFESEARCH_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(BlockerConstants.KEY_SAFESEARCH_ENABLED, value).commit()
            reseal()
        }

    var blockDohDot: Boolean
        get() = prefs.getBoolean(BlockerConstants.KEY_BLOCK_DOH_DOT, true)
        set(value) {
            prefs.edit().putBoolean(BlockerConstants.KEY_BLOCK_DOH_DOT, value).commit()
            reseal()
        }

    var blockShortsReels: Boolean
        get() = prefs.getBoolean(BlockerConstants.KEY_BLOCK_SHORTS_REELS, true)
        set(value) {
            prefs.edit().putBoolean(BlockerConstants.KEY_BLOCK_SHORTS_REELS, value).commit()
            reseal()
        }

    var blockSocialNsfwStrict: Boolean
        get() = prefs.getBoolean(BlockerConstants.KEY_BLOCK_SOCIAL_NSFW_STRICT, false)
        set(value) {
            prefs.edit().putBoolean(BlockerConstants.KEY_BLOCK_SOCIAL_NSFW_STRICT, value).commit()
            reseal()
        }

    var unlockDelayHours: Long
        get() = prefs.getLong(
            BlockerConstants.KEY_UNLOCK_DELAY_HOURS,
            BlockerConstants.DEFAULT_UNLOCK_DELAY_HOURS
        ).coerceIn(BlockerConstants.MIN_UNLOCK_DELAY_HOURS, BlockerConstants.MAX_UNLOCK_DELAY_HOURS)
        set(value) {
            val clamped = value.coerceIn(
                BlockerConstants.MIN_UNLOCK_DELAY_HOURS,
                BlockerConstants.MAX_UNLOCK_DELAY_HOURS
            )
            prefs.edit().putLong(BlockerConstants.KEY_UNLOCK_DELAY_HOURS, clamped).commit()
            reseal()
        }

    var unlockRequestedAtUtc: Long
        get() = prefs.getLong(BlockerConstants.KEY_UNLOCK_REQUESTED_AT_UTC, 0L)
        private set(_) = Unit

    var unlockTargetUtc: Long
        get() = prefs.getLong(BlockerConstants.KEY_UNLOCK_TARGET_UTC, 0L)
        private set(_) = Unit

    fun setUnlockWindow(requestedAtUtc: Long, targetUtc: Long) {
        prefs.edit()
            .putLong(BlockerConstants.KEY_UNLOCK_REQUESTED_AT_UTC, requestedAtUtc)
            .putLong(BlockerConstants.KEY_UNLOCK_TARGET_UTC, targetUtc)
            .commit()
        reseal()
    }

    fun clearUnlockWindow() {
        setUnlockWindow(0L, 0L)
    }

    val lastVerifiedUtcMs: Long
        get() = prefs.getLong(BlockerConstants.KEY_LAST_VERIFIED_UTC, 0L)

    val lastElapsedRealtimeMs: Long
        get() = prefs.getLong(BlockerConstants.KEY_LAST_ELAPSED_REALTIME, 0L)

    fun saveNtpAnchor(utcMs: Long, elapsedMs: Long) {
        prefs.edit()
            .putLong(BlockerConstants.KEY_LAST_VERIFIED_UTC, utcMs)
            .putLong(BlockerConstants.KEY_LAST_ELAPSED_REALTIME, elapsedMs)
            .apply()
    }

    var customBlockedDomains: Set<String>
        get() = prefs.getStringSet(BlockerConstants.KEY_CUSTOM_BLOCKED_DOMAINS, emptySet())
            ?.toSet() ?: emptySet()
        set(value) {
            prefs.edit()
                .putStringSet(BlockerConstants.KEY_CUSTOM_BLOCKED_DOMAINS, value.toSet())
                .commit()
            reseal()
        }

    var customAllowedDomains: Set<String>
        get() = prefs.getStringSet(BlockerConstants.KEY_CUSTOM_ALLOWED_DOMAINS, emptySet())
            ?.toSet() ?: emptySet()
        set(value) {
            prefs.edit()
                .putStringSet(BlockerConstants.KEY_CUSTOM_ALLOWED_DOMAINS, value.toSet())
                .commit()
            reseal()
        }

    var extraBlockedPackages: Set<String>
        get() = prefs.getStringSet(BlockerConstants.KEY_EXTRA_BLOCKED_PACKAGES, emptySet())
            ?.toSet() ?: emptySet()
        set(value) {
            prefs.edit()
                .putStringSet(BlockerConstants.KEY_EXTRA_BLOCKED_PACKAGES, value.toSet())
                .commit()
            reseal()
        }

    var blockedCount: Long
        get() = prefs.getLong(BlockerConstants.KEY_BLOCKED_COUNT, 0L)
        private set(_) = Unit

    fun incrementBlockedCount(): Long {
        val next = blockedCount + 1L
        prefs.edit().putLong(BlockerConstants.KEY_BLOCKED_COUNT, next).apply()
        return next
    }

    var tamperCount: Long
        get() = prefs.getLong(BlockerConstants.KEY_TAMPER_COUNT, 0L)
        private set(_) = Unit

    fun incrementTamperCount(): Long {
        val next = tamperCount + 1L
        prefs.edit().putLong(BlockerConstants.KEY_TAMPER_COUNT, next).apply()
        return next
    }

    var telegramBotToken: String
        get() = prefs.getString(BlockerConstants.KEY_TELEGRAM_BOT_TOKEN, "") ?: ""
        set(value) {
            prefs.edit().putString(BlockerConstants.KEY_TELEGRAM_BOT_TOKEN, value.trim()).apply()
        }

    var telegramChatId: String
        get() = prefs.getString(BlockerConstants.KEY_TELEGRAM_CHAT_ID, "") ?: ""
        set(value) {
            prefs.edit().putString(BlockerConstants.KEY_TELEGRAM_CHAT_ID, value.trim()).apply()
        }

    var lastHeartbeatUtcMs: Long
        get() = prefs.getLong(BlockerConstants.KEY_LAST_HEARTBEAT_UTC, 0L)
        set(value) {
            prefs.edit().putLong(BlockerConstants.KEY_LAST_HEARTBEAT_UTC, value).apply()
        }

    var onboardingCompleted: Boolean
        get() = prefs.getBoolean(BlockerConstants.KEY_ONBOARDING_COMPLETED, false)
        set(value) {
            prefs.edit().putBoolean(BlockerConstants.KEY_ONBOARDING_COMPLETED, value).apply()
        }

    var darkTheme: Boolean
        get() = prefs.getBoolean(BlockerConstants.KEY_DARK_THEME, false)
        set(value) {
            prefs.edit().putBoolean(BlockerConstants.KEY_DARK_THEME, value).apply()
        }

    var lastBlocklistUpdateUtcMs: Long
        get() = prefs.getLong(BlockerConstants.KEY_LAST_BLOCKLIST_UPDATE_UTC, 0L)
        set(value) {
            prefs.edit().putLong(BlockerConstants.KEY_LAST_BLOCKLIST_UPDATE_UTC, value).apply()
        }

    var blocklistDomainCount: Int
        get() = prefs.getInt(BlockerConstants.KEY_BLOCKLIST_COUNT, 0)
        set(value) {
            prefs.edit().putInt(BlockerConstants.KEY_BLOCKLIST_COUNT, value).apply()
        }

    /**
     * Checks HMAC/SHA-256 seal over critical security fields.
     * Returns true on first run after initializing seal.
     */
    fun verifyOrInitIntegrity(): Boolean {
        val existing = prefs.getString(BlockerConstants.KEY_INTEGRITY_SEAL, null)
        val payload = buildSealPayload()
        if (existing.isNullOrBlank()) {
            prefs.edit()
                .putString(BlockerConstants.KEY_INTEGRITY_SEAL, integrityGuard.computeSeal(payload))
                .commit()
            return true
        }
        return integrityGuard.verifySeal(payload, existing)
    }

    fun reseal() {
        val seal = integrityGuard.computeSeal(buildSealPayload())
        prefs.edit().putString(BlockerConstants.KEY_INTEGRITY_SEAL, seal).commit()
    }

    private fun buildSealPayload(): String {
        val blockedSorted = customBlockedDomains.sorted().joinToString(",")
        val allowedSorted = customAllowedDomains.sorted().joinToString(",")
        val pkgsSorted = extraBlockedPackages.sorted().joinToString(",")
        return listOf(
            blockModeName,
            safeSearchEnabled.toString(),
            blockDohDot.toString(),
            blockSocialNsfwStrict.toString(),
            blockShortsReels.toString(),
            unlockDelayHours.toString(),
            unlockRequestedAtUtc.toString(),
            unlockTargetUtc.toString(),
            blockedSorted,
            allowedSorted,
            pkgsSorted
        ).joinToString("|")
    }
}
