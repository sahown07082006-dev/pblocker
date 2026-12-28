package com.rafi.pblocker.ui.state

import com.rafi.pblocker.core.util.RingLogger
import com.rafi.pblocker.domain.model.BlockMode
import com.rafi.pblocker.domain.model.BlockerStatus
import com.rafi.pblocker.domain.model.LockPolicy

data class DashboardUiState(
    val status: BlockerStatus = BlockerStatus(
        mode = BlockMode.STANDARD,
        vpnRunning = false,
        deviceOwnerActive = false,
        deviceAdminActive = false,
        accessibilityActive = false,
        safeSearchEnabled = true,
        blockDohDot = true,
        blockSocialNsfwStrict = false,
        blockedCount = 0L,
        tamperCount = 0L,
        blocklistDomainCount = 0,
        lastBlocklistUpdateUtcMs = 0L,
        lockPolicy = LockPolicy(delayHours = 72L, requestedAtUtcMs = 0L, targetUtcMs = 0L),
        clockSpoofDetected = false,
        networkTimeVerified = false
    ),
    val darkTheme: Boolean = false,
    val onboardingCompleted: Boolean = true,
    val vpnPermissionGranted: Boolean = false,
    val batteryUnrestricted: Boolean = false,
    val customBlockedDomains: Set<String> = emptySet(),
    val customAllowedDomains: Set<String> = emptySet(),
    val extraBlockedPackages: Set<String> = emptySet(),
    val isUpdatingBlocklist: Boolean = false,
    val remainingUnlockMs: Long = 0L,
    val isUnlockReady: Boolean = false,
    val telegramBotToken: String = "",
    val telegramChatId: String = "",
    val logs: List<RingLogger.LogEntry> = emptyList(),
    val userMessage: String? = null
) {
    val activeLayerCount: Int
        get() {
            var count = 0
            if (status.vpnRunning) count++
            if (status.deviceAdminActive || status.deviceOwnerActive) count++
            if (status.accessibilityActive) count++
            if (batteryUnrestricted) count++
            return count
        }
}
