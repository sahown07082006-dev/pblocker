package com.rafi.pblocker.domain.model

data class LockPolicy(
    val delayHours: Long,
    val requestedAtUtcMs: Long,
    val targetUtcMs: Long
) {
    val isUnlockPending: Boolean get() = targetUtcMs > 0L

    fun remainingMs(trustedNowUtcMs: Long): Long {
        if (!isUnlockPending) return 0L
        return (targetUtcMs - trustedNowUtcMs).coerceAtLeast(0L)
    }

    fun isUnlockReady(trustedNowUtcMs: Long): Boolean {
        return isUnlockPending && trustedNowUtcMs >= targetUtcMs
    }
}
