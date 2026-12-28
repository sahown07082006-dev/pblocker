package com.rafi.pblocker.domain.model

data class BlockerStatus(
    val mode: BlockMode,
    val vpnRunning: Boolean,
    val deviceOwnerActive: Boolean,
    val deviceAdminActive: Boolean,
    val accessibilityActive: Boolean,
    val safeSearchEnabled: Boolean,
    val blockDohDot: Boolean,
    val blockSocialNsfwStrict: Boolean,
    val blockShortsReels: Boolean = true,
    val blockedCount: Long,
    val tamperCount: Long,
    val blocklistDomainCount: Int,
    val lastBlocklistUpdateUtcMs: Long,
    val lockPolicy: LockPolicy,
    val clockSpoofDetected: Boolean,
    val networkTimeVerified: Boolean
)
