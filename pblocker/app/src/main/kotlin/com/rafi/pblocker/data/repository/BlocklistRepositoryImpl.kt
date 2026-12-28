package com.rafi.pblocker.data.repository

import android.content.Context
import com.rafi.pblocker.R
import com.rafi.pblocker.core.storage.SecurePrefs
import com.rafi.pblocker.core.util.RingLogger
import com.rafi.pblocker.data.dns.BlocklistUpdater
import com.rafi.pblocker.data.dns.DomainDatabase
import com.rafi.pblocker.data.dns.DomainMatcher
import com.rafi.pblocker.domain.repository.BlocklistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

class BlocklistRepositoryImpl(
    context: Context,
    private val prefs: SecurePrefs,
    private val logger: RingLogger,
    private val database: DomainDatabase = DomainDatabase(context),
    private val updater: BlocklistUpdater = BlocklistUpdater(logger)
) : BlocklistRepository {

    private val protectedContext = context.applicationContext.createDeviceProtectedStorageContext()
    private val cacheFile = File(protectedContext.filesDir, "blocklist_cache.txt")
    private val loaded = AtomicBoolean(false)

    private val matcher = DomainMatcher(exactDbLookup = { domain -> database.exists(domain) })

    private val _loadedDomainCount = MutableStateFlow(prefs.blocklistDomainCount)
    override val loadedDomainCount: StateFlow<Int> = _loadedDomainCount.asStateFlow()

    private val _lastUpdateUtcMs = MutableStateFlow(prefs.lastBlocklistUpdateUtcMs)
    override val lastUpdateUtcMs: StateFlow<Long> = _lastUpdateUtcMs.asStateFlow()

    private val _isUpdating = MutableStateFlow(false)
    override val isUpdating: StateFlow<Boolean> = _isUpdating.asStateFlow()

    override fun ensureLoaded() {
        if (loaded.get()) return
        synchronized(this) {
            if (loaded.get()) return
            try {
                val existingCount = database.count()
                val (filter, count) = if (existingCount > 0) {
                    database.buildBloomFilter()
                } else {
                    database.replaceFromSources(
                        rawStreamProvider = {
                            runCatching { protectedContext.resources.openRawResource(R.raw.starter_domains) }
                                .getOrNull()
                        },
                        cacheFile = cacheFile
                    )
                }
                matcher.setHybridSnapshot(filter, count)
                _loadedDomainCount.value = count
                prefs.blocklistDomainCount = count
                loaded.set(true)
                logger.info("Blocklist", "Hybrid DB ready: $count domains (${matcher.bloomMemoryKb} KB Bloom RAM)")
            } catch (t: Throwable) {
                logger.error("Blocklist", "Failed loading hybrid SQLite/Bloom DB", t)
            }
        }
    }

    override fun matchBlockedDomain(normalizedDomain: String): String? {
        if (!loaded.get()) ensureLoaded()
        return matcher.matchBlocked(normalizedDomain)
    }

    override suspend fun updateFromRemote(): Result<Int> {
        if (_isUpdating.value) {
            return Result.failure(IllegalStateException("Update already in progress"))
        }
        _isUpdating.value = true
        return try {
            val result = updater.downloadAndMerge(cacheFile, maxDomains = REMOTE_MAX_DOMAINS)
            result.onSuccess {
                synchronized(this) {
                    val (filter, count) = database.replaceFromSources(
                        rawStreamProvider = {
                            runCatching { protectedContext.resources.openRawResource(R.raw.starter_domains) }
                                .getOrNull()
                        },
                        cacheFile = cacheFile
                    )
                    matcher.setHybridSnapshot(filter, count)
                    _loadedDomainCount.value = count
                    prefs.blocklistDomainCount = count
                    loaded.set(true)
                    logger.info("Blocklist", "DB rebuilt: $count domains (${matcher.bloomMemoryKb} KB Bloom RAM)")
                }
                val now = System.currentTimeMillis()
                prefs.lastBlocklistUpdateUtcMs = now
                _lastUpdateUtcMs.value = now
            }
            result
        } finally {
            _isUpdating.value = false
        }
    }

    companion object {
        // With SQLite + BloomFilter, 500,000 domains still use < 1 MB RAM
        const val REMOTE_MAX_DOMAINS = 500_000
    }
}
