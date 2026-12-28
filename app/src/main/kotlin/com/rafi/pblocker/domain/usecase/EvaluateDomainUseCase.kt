package com.rafi.pblocker.domain.usecase

import com.rafi.pblocker.data.dns.DomainMatcher
import com.rafi.pblocker.data.dns.KnownDohProviders
import com.rafi.pblocker.data.dns.SafeSearchMap
import com.rafi.pblocker.domain.model.BlockMode
import com.rafi.pblocker.domain.model.FilterDecision
import com.rafi.pblocker.domain.repository.BlocklistRepository
import com.rafi.pblocker.domain.repository.PolicyRepository

class EvaluateDomainUseCase(
    private val policyRepository: PolicyRepository,
    private val blocklistRepository: BlocklistRepository
) {
    fun evaluate(rawDomain: String): FilterDecision {
        val domain = DomainMatcher.normalize(rawDomain)
        if (domain.isEmpty()) return FilterDecision.Allow("EMPTY")

        val mode = policyRepository.mode.value
        if (mode == BlockMode.OFF) {
            return FilterDecision.Allow("MODE_OFF")
        }

        // 1. Block DoH / DoT / canary bypasses before user allowlist in Strict/Lockdown
        if (policyRepository.blockDohDot.value) {
            val bypassMatch = KnownDohProviders.matchBypassDomain(domain)
            if (bypassMatch != null) {
                return FilterDecision.Block(reason = "DOH_BYPASS", matchedRule = bypassMatch)
            }
        }

        // 2. User custom blocklist (always enforced)
        val customBlock = DomainMatcher.matchesSetWithSubdomains(
            domain,
            policyRepository.customBlockedDomains.value
        )
        if (customBlock != null) {
            return FilterDecision.Block(reason = "CUSTOM_BLOCK", matchedRule = customBlock)
        }

        // 3. User custom allowlist (never overrides adult blocklist when in LOCKDOWN)
        if (mode != BlockMode.LOCKDOWN) {
            val customAllow = DomainMatcher.matchesSetWithSubdomains(
                domain,
                policyRepository.customAllowedDomains.value
            )
            if (customAllow != null) {
                return FilterDecision.Allow("CUSTOM_ALLOW:$customAllow")
            }
        }

        // 4. Optional strict mixed-content social platform blocking
        if (policyRepository.blockSocialNsfwStrict.value) {
            val socialMatch = DomainMatcher.matchesSetWithSubdomains(
                domain,
                SafeSearchMap.SOCIAL_NSFW_STRICT_DOMAINS
            )
            if (socialMatch != null) {
                return FilterDecision.Block(reason = "SOCIAL_STRICT", matchedRule = socialMatch)
            }
        }

        // 5. Force SafeSearch / YouTube Restricted Mode
        if (policyRepository.safeSearchEnabled.value) {
            val redirect = SafeSearchMap.resolve(domain)
            if (redirect != null) return redirect
        }

        // 6. Core adult blocklist + adult-only TLDs
        val matched = blocklistRepository.matchBlockedDomain(domain)
        if (matched != null) {
            return FilterDecision.Block(reason = "ADULT_BLOCKLIST", matchedRule = matched)
        }

        return FilterDecision.Allow()
    }
}
