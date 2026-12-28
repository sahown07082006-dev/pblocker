package com.rafi.pblocker.domain.repository

import kotlinx.coroutines.flow.StateFlow

interface BlocklistRepository {
    val loadedDomainCount: StateFlow<Int>
    val lastUpdateUtcMs: StateFlow<Long>
    val isUpdating: StateFlow<Boolean>

    fun ensureLoaded()
    fun matchBlockedDomain(normalizedDomain: String): String?
    suspend fun updateFromRemote(): Result<Int>
}
