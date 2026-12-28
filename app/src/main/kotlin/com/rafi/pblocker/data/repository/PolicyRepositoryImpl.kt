package com.rafi.pblocker.data.repository

import com.rafi.pblocker.core.storage.SecurePrefs
import com.rafi.pblocker.core.util.RingLogger
import com.rafi.pblocker.data.dns.DomainMatcher
import com.rafi.pblocker.domain.model.BlockMode
import com.rafi.pblocker.domain.model.LockPolicy
import com.rafi.pblocker.domain.repository.PolicyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PolicyRepositoryImpl(
    private val prefs: SecurePrefs,
    private val logger: RingLogger
) : PolicyRepository {

    private val _mode = MutableStateFlow(BlockMode.fromStorage(prefs.blockModeName))
    override val mode: StateFlow<BlockMode> = _mode.asStateFlow()

    private val _lockPolicy = MutableStateFlow(readLockPolicy())
    override val lockPolicy: StateFlow<LockPolicy> = _lockPolicy.asStateFlow()

    private val _safeSearchEnabled = MutableStateFlow(prefs.safeSearchEnabled)
    override val safeSearchEnabled: StateFlow<Boolean> = _safeSearchEnabled.asStateFlow()

    private val _blockDohDot = MutableStateFlow(prefs.blockDohDot)
    override val blockDohDot: StateFlow<Boolean> = _blockDohDot.asStateFlow()

    private val _blockSocialNsfwStrict = MutableStateFlow(prefs.blockSocialNsfwStrict)
    override val blockSocialNsfwStrict: StateFlow<Boolean> = _blockSocialNsfwStrict.asStateFlow()

    private val _blockShortsReels = MutableStateFlow(prefs.blockShortsReels)
    override val blockShortsReels: StateFlow<Boolean> = _blockShortsReels.asStateFlow()

    private val _customBlockedDomains = MutableStateFlow(prefs.customBlockedDomains)
    override val customBlockedDomains: StateFlow<Set<String>> = _customBlockedDomains.asStateFlow()

    private val _customAllowedDomains = MutableStateFlow(prefs.customAllowedDomains)
    override val customAllowedDomains: StateFlow<Set<String>> = _customAllowedDomains.asStateFlow()

    private val _extraBlockedPackages = MutableStateFlow(prefs.extraBlockedPackages)
    override val extraBlockedPackages: StateFlow<Set<String>> = _extraBlockedPackages.asStateFlow()

    private val _blockedCount = MutableStateFlow(prefs.blockedCount)
    override val blockedCount: StateFlow<Long> = _blockedCount.asStateFlow()

    private val _tamperCount = MutableStateFlow(prefs.tamperCount)
    override val tamperCount: StateFlow<Long> = _tamperCount.asStateFlow()

    override fun setModeInternal(newMode: BlockMode) {
        prefs.blockModeName = newMode.name
        _mode.value = newMode
        logger.info("Policy", "Mode updated to ${newMode.displayName}")
    }

    override fun setSafeSearchEnabled(enabled: Boolean) {
        // Disabling SafeSearch is blocked in STRICT/LOCKDOWN
        if (!enabled && _mode.value.isStrictOrHigher) return
        prefs.safeSearchEnabled = enabled
        _safeSearchEnabled.value = enabled
    }

    override fun setBlockDohDot(enabled: Boolean) {
        if (!enabled && _mode.value.isStrictOrHigher) return
        prefs.blockDohDot = enabled
        _blockDohDot.value = enabled
    }

    override fun setBlockSocialNsfwStrict(enabled: Boolean) {
        if (!enabled && _mode.value == BlockMode.LOCKDOWN) return
        prefs.blockSocialNsfwStrict = enabled
        _blockSocialNsfwStrict.value = enabled
    }

    override fun setBlockShortsReels(enabled: Boolean) {
        if (!enabled && _mode.value.isStrictOrHigher) return
        prefs.blockShortsReels = enabled
        _blockShortsReels.value = enabled
    }

    override fun setUnlockDelayHours(hours: Long) {
        // Cannot shorten delay while an unlock countdown is active or in LOCKDOWN
        if (_lockPolicy.value.isUnlockPending && hours < _lockPolicy.value.delayHours) return
        if (_mode.value == BlockMode.LOCKDOWN && hours < _lockPolicy.value.delayHours) return
        prefs.unlockDelayHours = hours
        _lockPolicy.value = readLockPolicy()
    }

    override fun setUnlockWindow(requestedAtUtcMs: Long, targetUtcMs: Long) {
        prefs.setUnlockWindow(requestedAtUtcMs, targetUtcMs)
        _lockPolicy.value = readLockPolicy()
        logger.warn("Lock", "Unlock window scheduled until UTC=$targetUtcMs")
    }

    override fun clearUnlockWindow() {
        prefs.clearUnlockWindow()
        _lockPolicy.value = readLockPolicy()
    }

    override fun addCustomBlockedDomain(domain: String): Boolean {
        val normalized = DomainMatcher.normalize(domain)
        if (normalized.length < 4 || !normalized.contains('.')) return false
        val updated = _customBlockedDomains.value + normalized
        prefs.customBlockedDomains = updated
        _customBlockedDomains.value = updated
        return true
    }

    override fun removeCustomBlockedDomain(domain: String) {
        if (_mode.value.isStrictOrHigher) return
        val normalized = DomainMatcher.normalize(domain)
        val updated = _customBlockedDomains.value - normalized
        prefs.customBlockedDomains = updated
        _customBlockedDomains.value = updated
    }

    override fun addCustomAllowedDomain(domain: String): Boolean {
        if (_mode.value == BlockMode.LOCKDOWN) return false
        val normalized = DomainMatcher.normalize(domain)
        if (normalized.length < 4 || !normalized.contains('.')) return false
        val updated = _customAllowedDomains.value + normalized
        prefs.customAllowedDomains = updated
        _customAllowedDomains.value = updated
        return true
    }

    override fun removeCustomAllowedDomain(domain: String) {
        val normalized = DomainMatcher.normalize(domain)
        val updated = _customAllowedDomains.value - normalized
        prefs.customAllowedDomains = updated
        _customAllowedDomains.value = updated
    }

    override fun addExtraBlockedPackage(packageName: String) {
        val clean = packageName.trim()
        if (clean.isEmpty()) return
        val updated = _extraBlockedPackages.value + clean
        prefs.extraBlockedPackages = updated
        _extraBlockedPackages.value = updated
    }

    override fun removeExtraBlockedPackage(packageName: String) {
        if (_mode.value.isStrictOrHigher) return
        val updated = _extraBlockedPackages.value - packageName.trim()
        prefs.extraBlockedPackages = updated
        _extraBlockedPackages.value = updated
    }

    override fun recordBlockedEvent(domainOrReason: String) {
        _blockedCount.value = prefs.incrementBlockedCount()
        logger.block("DNS", "Blocked: $domainOrReason")
    }

    override fun recordTamperEvent(detail: String) {
        _tamperCount.value = prefs.incrementTamperCount()
        logger.tamper("Guard", detail)
    }

    private fun readLockPolicy(): LockPolicy = LockPolicy(
        delayHours = prefs.unlockDelayHours,
        requestedAtUtcMs = prefs.unlockRequestedAtUtc,
        targetUtcMs = prefs.unlockTargetUtc
    )
}
