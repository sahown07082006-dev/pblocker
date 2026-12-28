package com.rafi.pblocker.domain.usecase

import com.rafi.pblocker.core.time.NtpTimeProvider
import com.rafi.pblocker.domain.model.BlockMode
import com.rafi.pblocker.domain.repository.PolicyRepository

class RequestUnlockUseCase(
    private val policyRepository: PolicyRepository,
    private val ntpTimeProvider: NtpTimeProvider
) {
    sealed class ActionResult {
        data class Success(val message: String) : ActionResult()
        data class Rejected(val reason: String) : ActionResult()
    }

    /**
     * Raising protection level is always instant.
     */
    fun escalateMode(target: BlockMode): ActionResult {
        val current = policyRepository.mode.value
        if (target.rank <= current.rank) {
            return ActionResult.Rejected("Use time-delayed unlock to lower protection mode.")
        }
        policyRepository.clearUnlockWindow()
        policyRepository.setModeInternal(target)
        return ActionResult.Success("Protection escalated to ${target.displayName}")
    }

    /**
     * Lowering from STANDARD -> OFF is immediate; lowering from STRICT/LOCKDOWN starts delay timer.
     */
    fun requestLowerMode(target: BlockMode): ActionResult {
        val current = policyRepository.mode.value
        if (target.rank >= current.rank) {
            return escalateMode(target)
        }

        if (!current.requiresTimeDelayToLower) {
            policyRepository.setModeInternal(target)
            policyRepository.clearUnlockWindow()
            return ActionResult.Success("Mode changed to ${target.displayName}")
        }

        val existing = policyRepository.lockPolicy.value
        if (existing.isUnlockPending) {
            return ActionResult.Rejected("Unlock countdown is already running.")
        }

        val trusted = ntpTimeProvider.nowTrusted()
        if (trusted.clockSpoofDetected) {
            policyRepository.recordTamperEvent("Clock spoofing detected during unlock request")
            return ActionResult.Rejected("Clock mismatch detected. Connect to internet to verify time.")
        }

        val delayMs = existing.delayHours * 3_600_000L
        policyRepository.setUnlockWindow(
            requestedAtUtcMs = trusted.epochMs,
            targetUtcMs = trusted.epochMs + delayMs
        )
        return ActionResult.Success("Unlock countdown started (${existing.delayHours}h delay).")
    }

    fun cancelPendingUnlock(): ActionResult {
        policyRepository.clearUnlockWindow()
        return ActionResult.Success("Pending unlock cancelled. Protection remains locked.")
    }

    fun applyUnlockIfReady(target: BlockMode = BlockMode.STANDARD): ActionResult {
        val policy = policyRepository.lockPolicy.value
        if (!policy.isUnlockPending) {
            return ActionResult.Rejected("No unlock request is active.")
        }
        val trusted = ntpTimeProvider.nowTrusted()
        if (trusted.clockSpoofDetected) {
            policyRepository.recordTamperEvent("Clock spoofing detected during unlock completion")
            return ActionResult.Rejected("System clock mismatch detected. Sync trusted NTP time first.")
        }
        if (!policy.isUnlockReady(trusted.epochMs)) {
            val minsLeft = (policy.remainingMs(trusted.epochMs) / 60_000L).coerceAtLeast(1L)
            return ActionResult.Rejected("Still locked for approximately $minsLeft minute(s).")
        }
        policyRepository.clearUnlockWindow()
        policyRepository.setModeInternal(target)
        return ActionResult.Success("Time-delay complete. Mode lowered to ${target.displayName}.")
    }
}
