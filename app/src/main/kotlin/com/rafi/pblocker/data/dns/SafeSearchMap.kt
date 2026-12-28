package com.rafi.pblocker.data.dns

import com.rafi.pblocker.domain.model.FilterDecision

object SafeSearchMap {
    private const val GOOGLE_SAFE_HOST = "forcesafesearch.google.com"
    private const val GOOGLE_SAFE_IPV4 = "216.239.38.120"
    private const val GOOGLE_SAFE_IPV6 = "2001:4860:4802:32::78"

    private const val YOUTUBE_RESTRICT_HOST = "restrict.youtube.com"
    private const val BING_STRICT_HOST = "strict.bing.com"
    private const val BING_STRICT_IPV4 = "204.79.197.220"
    private const val DDG_SAFE_HOST = "safe.duckduckgo.com"

    private val GOOGLE_REGEX = Regex("^(www\\.)?google\\.([a-z]{2,3}|co\\.[a-z]{2}|com\\.[a-z]{2})$")

    private val YOUTUBE_HOSTS = setOf(
        "youtube.com",
        "www.youtube.com",
        "m.youtube.com",
        "youtubei.googleapis.com",
        "youtube.googleapis.com",
        "www.youtube-nocookie.com"
    )

    private val BING_HOSTS = setOf(
        "bing.com",
        "www.bing.com"
    )

    private val DDG_HOSTS = setOf(
        "duckduckgo.com",
        "www.duckduckgo.com",
        "html.duckduckgo.com",
        "lite.duckduckgo.com"
    )

    val SOCIAL_NSFW_STRICT_DOMAINS = setOf(
        "reddit.com",
        "old.reddit.com",
        "new.reddit.com",
        "i.redd.it",
        "v.redd.it",
        "preview.redd.it",
        "x.com",
        "twitter.com",
        "tumblr.com",
        "9gag.com",
        "imgur.com",
        "onlyfans.com",
        "fansly.com",
        "patreon.com"
    )

    fun resolve(normalizedDomain: String): FilterDecision.SafeSearchRedirect? {
        if (GOOGLE_REGEX.matches(normalizedDomain)) {
            return FilterDecision.SafeSearchRedirect(
                targetHost = GOOGLE_SAFE_HOST,
                staticIpv4 = GOOGLE_SAFE_IPV4,
                staticIpv6 = GOOGLE_SAFE_IPV6
            )
        }
        if (normalizedDomain in YOUTUBE_HOSTS) {
            return FilterDecision.SafeSearchRedirect(
                targetHost = YOUTUBE_RESTRICT_HOST,
                staticIpv4 = GOOGLE_SAFE_IPV4,
                staticIpv6 = GOOGLE_SAFE_IPV6
            )
        }
        if (normalizedDomain in BING_HOSTS) {
            return FilterDecision.SafeSearchRedirect(
                targetHost = BING_STRICT_HOST,
                staticIpv4 = BING_STRICT_IPV4,
                staticIpv6 = null
            )
        }
        if (normalizedDomain in DDG_HOSTS) {
            return FilterDecision.SafeSearchRedirect(
                targetHost = DDG_SAFE_HOST,
                staticIpv4 = null,
                staticIpv6 = null
            )
        }
        return null
    }
}
