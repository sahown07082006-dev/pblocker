package com.rafi.pblocker.domain.model

sealed class FilterDecision {
    data class Allow(val reason: String = "DEFAULT_ALLOW") : FilterDecision()

    data class Block(
        val reason: String,
        val matchedRule: String
    ) : FilterDecision()

    data class SafeSearchRedirect(
        val targetHost: String,
        val staticIpv4: String? = null,
        val staticIpv6: String? = null
    ) : FilterDecision()
}
