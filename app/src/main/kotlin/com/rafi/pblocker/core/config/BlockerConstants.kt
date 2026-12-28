package com.rafi.pblocker.core.config

import java.util.Locale

object BlockerConstants {
    // Notification Channels & IDs
    const val CHANNEL_VPN_ID = "pblocker_vpn_channel"
    const val CHANNEL_ALERT_ID = "pblocker_alert_channel"
    const val NOTIF_ID_VPN = 1001
    const val NOTIF_ID_ALERT = 1002

    // Local VPN Tunnel Addresses (RFC 5737 / RFC 3849 safe documentation ranges)
    const val VPN_IPV4_ADDRESS = "10.111.222.1"
    const val VPN_IPV4_PREFIX = 32
    const val VPN_IPV4_DNS = "10.111.222.2"
    const val VPN_IPV6_ADDRESS = "fd00:1:fd00:1::1"
    const val VPN_IPV6_PREFIX = 128
    const val VPN_IPV6_DNS = "fd00:1:fd00:1::2"
    const val VPN_MTU = 1500

    // Upstream Family-Safe DNS Servers (failover order)
    val UPSTREAM_DNS_IPV4 = listOf(
        "1.1.1.3",          // Cloudflare for Families (malware + adult)
        "185.228.168.168",  // CleanBrowsing Adult Filter
        "185.228.169.168",  // CleanBrowsing Adult Secondary
        "1.0.0.3"           // Cloudflare for Families Secondary
    )

    // Ports
    const val DNS_PORT = 53
    const val DOT_PORT = 853
    const val HTTPS_PORT = 443
    const val DNS_TIMEOUT_MS = 2800

    // Time-Delay Defaults
    const val DEFAULT_UNLOCK_DELAY_HOURS = 72L
    const val MIN_UNLOCK_DELAY_HOURS = 1L
    const val MAX_UNLOCK_DELAY_HOURS = 720L // 30 days

    // Watchdog & Heartbeat Intervals
    const val ACTION_WATCHDOG_CHECK = "com.rafi.pblocker.ACTION_WATCHDOG_CHECK"
    const val WATCHDOG_INTERVAL_MS = 5 * 60 * 1000L       // 5 min
    const val HEARTBEAT_INTERVAL_MS = 15 * 60 * 1000L     // 15 min
    const val NTP_SYNC_VALIDITY_MS = 30 * 60 * 1000L      // 30 min

    // SNTP Servers (Anti-time-spoofing)
    val NTP_SERVERS = listOf(
        "time.cloudflare.com",
        "time.google.com",
        "pool.ntp.org"
    )
    const val NTP_PORT = 123
    const val NTP_TIMEOUT_MS = 3000

    // Blocklist Update Sources (Hosts / Domain format)
    val DEFAULT_BLOCKLIST_URLS = listOf(
        "https://raw.githubusercontent.com/StevenBlack/hosts/master/alternates/porn-only/hosts",
        "https://nsfw.oisd.nl/domainswild2"
    )

    // Banking / MFS apps excluded from local VPN tunnel so they work cleanly
    val BANKING_VPN_BYPASS_PACKAGES = setOf(
        "com.bKash.customerapp",
        "com.konasl.nagad",
        "com.dbbl.mbs.apps.main",
        "com.dbbl.nexus.pay",
        "com.sslwireless.upay",
        "bd.com.upay.customer",
        "com.ibbl.cellfin",
        "com.thecitybank.citytouch",
        "com.bracbank.astha",
        "com.ebl.skybanking",
        "com.mtb.smartbanking",
        "com.islamibank.cellfin"
    )

    // High-risk bypass apps (VPNs, Tor, built-in proxy/VPN browsers across all stores)
    val HIGH_RISK_PACKAGES = setOf(
        "org.torproject.torbrowser",
        "org.torproject.android",
        "com.opera.browser",
        "com.opera.mini.native",
        "com.opera.gx",
        "com.opera.touch",
        "com.ucmobile.intl",
        "com.uc.browser.en",
        "com.aloha.browser",
        "com.alohamobile.browser",
        "com.puffin.browser",
        "com.cloudmosa.puffinFree",
        "com.yandex.browser",
        "com.psiphon3.subscription",
        "com.psiphon3",
        "ch.protonvpn.android",
        "com.nordvpn.android",
        "com.expressvpn.vpn",
        "com.surfshark.vpnclient.android",
        "com.cloudflare.onedotonedotonedotone",
        "com.windscribe.vpn",
        "com.hotspotshield.aff.android",
        "free.vpn.unblock.proxy.turbovpn",
        "com.fast.free.unblock.thunder.vpn",
        "de.blinkt.openvpn",
        "com.wireguard.android",
        "moe.nb4a",
        "com.v2ray.ang",
        "io.nekohasekai.sfa",
        "com.github.kr328.clash",
        "app.intra"
    )

    private val BYPASS_PACKAGE_REGEX = Regex(
        "(^|\\.)(vpn|proxy|torbrowser|orbot|psiphon|shadowsocks|v2ray|xray|clash|tunnel)(\\.|$)"
    )

    // Universal OEM Settings & Security Manager packages
    val SETTINGS_PACKAGES = setOf(
        "com.android.settings",
        "com.samsung.android.settings",
        "com.samsung.accessibility",
        "com.samsung.android.lool",
        "com.miui.securitycenter",
        "com.miui.powerkeeper",
        "com.coloros.safecenter",
        "com.oplus.safecenter",
        "com.coloros.securitypermission",
        "com.oplus.securitypermission",
        "com.oneplus.security",
        "com.iqoo.secure",
        "com.vivo.permissionmanager",
        "com.vivo.safecenter",
        "com.transsion.phonemanager",
        "com.transsion.security",
        "com.huawei.systemmanager",
        "com.hihonor.systemmanager"
    )

    // Universal OEM Package Installer / Uninstaller packages
    val INSTALLER_PACKAGES = setOf(
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.samsung.android.packageinstaller",
        "com.miui.packageinstaller",
        "com.oplus.appdetail",
        "com.coloros.appdetail",
        "com.vivo.appinstaller",
        "com.huawei.appmarket",
        "com.transsion.appstore"
    )

    // Universal OEM Home Launchers
    val LAUNCHER_PACKAGES = setOf(
        "com.google.android.apps.nexuslauncher",
        "com.android.launcher",
        "com.android.launcher3",
        "com.sec.android.app.launcher",
        "com.miui.home",
        "com.mi.android.globallauncher",
        "com.oppo.launcher",
        "com.oplus.launcher",
        "com.bbk.launcher2",
        "com.vivo.launcher",
        "com.transsion.hilauncher",
        "com.transsion.XOSLauncher",
        "com.huawei.android.launcher",
        "com.hihonor.android.launcher",
        "com.nothing.launcher",
        "com.motorola.launcher3"
    )

    val SETTINGS_TAMPER_KEYWORDS = listOf(
        "uninstall", "force stop", "clear storage", "clear data",
        "clear all data", "deactivate", "device admin", "private dns", "vpn",
        "আনইনস্টল", "জোরপূর্বক বন্ধ", "ডেটা মুছুন", "স্টোরেজ মুছুন",
        "নিষ্ক্রিয়", "ডিভাইস অ্যাডমিন", "ব্যক্তিগত dns"
    )

    fun isSettingsOrManagerPackage(rawPkg: String): Boolean {
        val pkg = rawPkg.lowercase(Locale.ROOT)
        return pkg in SETTINGS_PACKAGES ||
            pkg.contains("settings") ||
            pkg.contains("securitycenter") ||
            pkg.contains("safecenter") ||
            pkg.contains("systemmanager") ||
            pkg.contains("phonemanager") ||
            pkg.contains("permissioncontroller") ||
            pkg.contains("accessibility")
    }

    fun isInstallerPackage(rawPkg: String): Boolean {
        val pkg = rawPkg.lowercase(Locale.ROOT)
        return pkg in INSTALLER_PACKAGES ||
            pkg.contains("packageinstaller") ||
            pkg.contains("uninstaller") ||
            pkg.contains("appdetail")
    }

    fun isLauncherPackage(rawPkg: String, dynamicLaunchers: Set<String> = emptySet()): Boolean {
        val pkg = rawPkg.lowercase(Locale.ROOT)
        return rawPkg in dynamicLaunchers ||
            rawPkg in LAUNCHER_PACKAGES ||
            pkg.contains("launcher") ||
            pkg.contains("trebuchet") ||
            pkg.endsWith(".home")
    }

    fun isHighRiskBypassPackage(rawPkg: String, extraBlocked: Set<String> = emptySet()): Boolean {
        val pkg = rawPkg.trim()
        if (pkg.isEmpty() || pkg == "com.rafi.pblocker") return false
        if (pkg in HIGH_RISK_PACKAGES || pkg in extraBlocked) return true
        return BYPASS_PACKAGE_REGEX.containsMatchIn(pkg.lowercase(Locale.ROOT))
    }

    // SharedPreferences Keys
    const val PREFS_NAME = "pblocker_secure_prefs"
    const val KEY_BLOCK_MODE = "block_mode"
    const val KEY_SAFESEARCH_ENABLED = "safesearch_enabled"
    const val KEY_BLOCK_DOH_DOT = "block_doh_dot"
    const val KEY_BLOCK_SOCIAL_NSFW_STRICT = "block_social_nsfw_strict"
    const val KEY_BLOCK_SHORTS_REELS = "block_shorts_reels"
    const val KEY_UNLOCK_DELAY_HOURS = "unlock_delay_hours"
    const val KEY_UNLOCK_REQUESTED_AT_UTC = "unlock_requested_at_utc"
    const val KEY_UNLOCK_TARGET_UTC = "unlock_target_utc"
    const val KEY_LAST_VERIFIED_UTC = "last_verified_utc"
    const val KEY_LAST_ELAPSED_REALTIME = "last_elapsed_realtime"
    const val KEY_CUSTOM_BLOCKED_DOMAINS = "custom_blocked_domains"
    const val KEY_CUSTOM_ALLOWED_DOMAINS = "custom_allowed_domains"
    const val KEY_EXTRA_BLOCKED_PACKAGES = "extra_blocked_packages"
    const val KEY_BLOCKED_COUNT = "blocked_count"
    const val KEY_TAMPER_COUNT = "tamper_count"
    const val KEY_TELEGRAM_BOT_TOKEN = "telegram_bot_token"
    const val KEY_TELEGRAM_CHAT_ID = "telegram_chat_id"
    const val KEY_LAST_HEARTBEAT_UTC = "last_heartbeat_utc"
    const val KEY_LAST_BLOCKLIST_UPDATE_UTC = "last_blocklist_update_utc"
    const val KEY_BLOCKLIST_COUNT = "blocklist_count"
    const val KEY_INTEGRITY_SEAL = "integrity_seal"
    const val KEY_DARK_THEME = "dark_theme"
    const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
}
