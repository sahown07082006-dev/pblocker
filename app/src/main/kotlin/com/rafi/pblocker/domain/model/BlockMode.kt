package com.rafi.pblocker.domain.model

enum class BlockMode(val displayName: String, val rank: Int) {
    OFF("Paused", 0),
    STANDARD("Standard", 1),
    STRICT("Strict", 2),
    LOCKDOWN("Lockdown", 3);

    val isActive: Boolean get() = this != OFF
    val isStrictOrHigher: Boolean get() = rank >= STRICT.rank
    val requiresTimeDelayToLower: Boolean get() = rank >= STRICT.rank

    companion object {
        fun fromStorage(raw: String?): BlockMode {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STANDARD
        }
    }
}
