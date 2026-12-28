package com.rafi.pblocker.data.dns

import java.util.Locale

class DomainMatcher(
    private val exactDbLookup: ((String) -> Boolean)? = null
) {
    // Lock-free snapshots for hot-path VPN lookups
    @Volatile
    private var bloomFilter: BloomFilter = BloomFilter.empty()

    @Volatile
    private var fallbackSet: Set<String> = emptySet()

    @Volatile
    private var domainCount: Int = 0

    val size: Int get() = domainCount

    val bloomMemoryKb: Int get() = bloomFilter.memoryBytes / 1024

    fun setHybridSnapshot(filter: BloomFilter, totalCount: Int) {
        bloomFilter = filter
        fallbackSet = emptySet()
        domainCount = totalCount
    }

    fun replaceAll(newDomains: Set<String>) {
        fallbackSet = newDomains
        domainCount = newDomains.size
    }

    /**
     * Ultra-fast hybrid check:
     * 1. Pure adult TLDs (.xxx, .porn, .sex, .adult)
     * 2. Unambiguous adult brand substrings (catches mirror domains automatically)
     * 3. Compact RAM BloomFilter -> exact SQLite B-Tree verification (0% false positive)
     */
    fun matchBlocked(rawDomain: String): String? {
        val normalized = normalize(rawDomain)
        if (normalized.isEmpty()) return null

        for (tld in ADULT_ONLY_TLDS) {
            if (normalized.endsWith(tld)) return "*$tld"
        }

        for (brand in ADULT_BRAND_SUBSTRINGS) {
            if (normalized.contains(brand)) return "brand:$brand"
        }

        val dbCheck = exactDbLookup
        val filterSnapshot = bloomFilter
        val setSnapshot = fallbackSet

        var current = normalized
        while (current.isNotEmpty()) {
            if (dbCheck != null && domainCount > 0 && setSnapshot.isEmpty()) {
                // Fast negative rejection in RAM (~0.001ms, zero disk I/O)
                if (filterSnapshot.mightContain(current) && dbCheck(current)) {
                    return current
                }
            } else if (current in setSnapshot) {
                return current
            }

            val dot = current.indexOf('.')
            if (dot < 0) break
            current = current.substring(dot + 1)
        }
        return null
    }

    companion object {
        private val ADULT_ONLY_TLDS = arrayOf(
            ".xxx",
            ".porn",
            ".sex",
            ".adult"
        )

        private val ADULT_BRAND_SUBSTRINGS = arrayOf(
            "pornhub",
            "xhamster",
            "xvideos",
            "xnxx",
            "brazzers",
            "adulttime",
            "eporner",
            "spankbang",
            "redtube",
            "youporn",
            "youjizz",
            "chaturbate",
            "stripchat",
            "bongacams",
            "myfreecams",
            "livejasmin",
            "camsoda",
            "hqporner",
            "porntrex",
            "pornhd",
            "pornhat",
            "porndude",
            "sxyprn",
            "daftsex",
            "upornia",
            "tnaflix",
            "empflix",
            "motherless",
            "realitykings",
            "bangbros",
            "naughtyamerica",
            "digitalplayground",
            "puretaboo",
            "nhentai",
            "hanime",
            "rule34",
            "fapello"
        )

        private val HOST_CHARS_REGEX = Regex("^[a-z0-9.-]+$")

        fun normalize(raw: String): String {
            return raw.trim()
                .lowercase(Locale.ROOT)
                .removePrefix("http://")
                .removePrefix("https://")
                .substringBefore('/')
                .substringBefore('?')
                .substringBefore(':')
                .removePrefix("*.")
                .trim('.')
        }

        fun matchesSetWithSubdomains(normalizedDomain: String, set: Set<String>): String? {
            if (set.isEmpty()) return null
            var current = normalizedDomain
            while (current.isNotEmpty()) {
                if (current in set) return current
                val dot = current.indexOf('.')
                if (dot < 0) break
                current = current.substring(dot + 1)
            }
            return null
        }

        fun parseRuleLine(rawLine: String): String? {
            var line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("!")) return null

            val commentIdx = line.indexOf('#')
            if (commentIdx >= 0) {
                line = line.substring(0, commentIdx).trim()
                if (line.isEmpty()) return null
            }

            if (line.startsWith("0.0.0.0 ") || line.startsWith("0.0.0.0\t") ||
                line.startsWith("127.0.0.1 ") || line.startsWith("127.0.0.1\t")
            ) {
                val parts = line.split(Regex("\\s+"))
                if (parts.size < 2) return null
                line = parts[1]
            }

            if (line.startsWith("||")) {
                line = line.removePrefix("||").substringBefore('^').substringBefore('$')
            }

            val normalized = normalize(line)
            if (normalized.length < 4 || !normalized.contains('.')) return null
            if (normalized == "localhost" || normalized == "localhost.localdomain") return null
            if (normalized.startsWith("-") || normalized.endsWith("-")) return null
            if (!HOST_CHARS_REGEX.matches(normalized)) return null
            return normalized
        }
    }
}
