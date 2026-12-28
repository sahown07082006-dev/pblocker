package com.rafi.pblocker.domain.repository

import com.rafi.pblocker.domain.model.BlockMode
import com.rafi.pblocker.domain.model.LockPolicy
import kotlinx.coroutines.flow.StateFlow

interface PolicyRepository {
    val mode: StateFlow<BlockMode>
    val lockPolicy: StateFlow<LockPolicy>
    val safeSearchEnabled: StateFlow<Boolean>
    val blockDohDot: StateFlow<Boolean>
    val blockSocialNsfwStrict: StateFlow<Boolean>
    val blockShortsReels: StateFlow<Boolean>
    val customBlockedDomains: StateFlow<Set<String>>
    val customAllowedDomains: StateFlow<Set<String>>
    val extraBlockedPackages: StateFlow<Set<String>>
    val blockedCount: StateFlow<Long>
    val tamperCount: StateFlow<Long>

    fun setModeInternal(newMode: BlockMode)
    fun setSafeSearchEnabled(enabled: Boolean)
    fun setBlockDohDot(enabled: Boolean)
    fun setBlockSocialNsfwStrict(enabled: Boolean)
    fun setBlockShortsReels(enabled: Boolean)
    fun setUnlockDelayHours(hours: Long)
    fun setUnlockWindow(requestedAtUtcMs: Long, targetUtcMs: Long)
    fun clearUnlockWindow()
    fun addCustomBlockedDomain(domain: String): Boolean
    fun removeCustomBlockedDomain(domain: String)
    fun addCustomAllowedDomain(domain: String): Boolean
    fun removeCustomAllowedDomain(domain: String)
    fun addExtraBlockedPackage(packageName: String)
    fun removeExtraBlockedPackage(packageName: String)
    fun recordBlockedEvent(domainOrReason: String)
    fun recordTamperEvent(detail: String)
}
