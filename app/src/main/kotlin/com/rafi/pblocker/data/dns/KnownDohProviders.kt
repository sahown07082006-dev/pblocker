package com.rafi.pblocker.data.dns

object KnownDohProviders {
    /**
     * Domains for DNS-over-HTTPS / DNS-over-TLS / browser canary / Private Relay bypasses.
     * Returning NXDOMAIN for "use-application-dns.net" officially disables Firefox DoH.
     */
    val BYPASS_DOMAINS = setOf(
        // Browser & OS bypass canary domains
        "use-application-dns.net",
        "mask.icloud.com",
        "mask-h2.icloud.com",
        "mask-api.icloud.com",
        // Unfiltered public DoH / DoT providers
        "dns.google",
        "dns.google.com",
        "cloudflare-dns.com",
        "one.one.one.one",
        "chrome.cloudflare-dns.com",
        "mozilla.cloudflare-dns.com",
        "dns.quad9.net",
        "dns9.quad9.net",
        "dns10.quad9.net",
        "dns11.quad9.net",
        "doh.opendns.com",
        "doh.umbrella.com",
        "dns.adguard.com",
        "dns.adguard-dns.com",
        "dns.nextdns.io",
        "doh.dns.sb",
        "dns.sb",
        "doh.mullvad.net",
        "dns.mullvad.net",
        "dns.controld.com",
        "doh.applied-privacy.net",
        "dns.alidns.com",
        "doh.pub"
    )

    /**
     * Raw IPv4 addresses of unfiltered public DoH resolvers to drop on TCP/UDP port 443.
     * Family-safe upstream resolvers (1.1.1.3, 1.0.0.3, 185.228.168.168) are intentionally excluded.
     */
    val BYPASS_IPV4_SET = setOf(
        "1.1.1.1",
        "1.0.0.1",
        "8.8.8.8",
        "8.8.4.4",
        "9.9.9.9",
        "149.112.112.112",
        "208.67.222.222",
        "208.67.220.220",
        "94.140.14.14",
        "94.140.15.15"
    )

    val BYPASS_IPV6_PREFIXES = listOf(
        "2606:4700:4700::1111",
        "2606:4700:4700::1001",
        "2001:4860:4860::8888",
        "2001:4860:4860::8844",
        "2620:fe::fe",
        "2620:fe::9"
    )

    fun matchBypassDomain(normalizedDomain: String): String? {
        var current = normalizedDomain
        while (current.isNotEmpty()) {
            if (current in BYPASS_DOMAINS) return current
            val dot = current.indexOf('.')
            if (dot < 0) break
            current = current.substring(dot + 1)
        }
        return null
    }
}
