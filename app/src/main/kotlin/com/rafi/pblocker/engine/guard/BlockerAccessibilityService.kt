package com.rafi.pblocker.engine.guard

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.rafi.pblocker.PBlockerApp
import com.rafi.pblocker.core.config.BlockerConstants
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

class BlockerAccessibilityService : AccessibilityService() {

    private val lastActionMs = AtomicLong(0L)
    private val lastLockMs = AtomicLong(0L)
    private val lastAlertMs = AtomicLong(0L)
    private val lastSelfLauncherTouchMs = AtomicLong(0L)
    private val lastLauncherScanMs = AtomicLong(0L)

    private var powerManager: PowerManager? = null
    private var shieldOverlay: TamperShieldOverlay? = null
    private val shortsReelsGuard = ShortsReelsGuard()
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        powerManager = getSystemService(PowerManager::class.java)
        shieldOverlay = TamperShieldOverlay(this)
        _isConnected.value = true
        PBlockerApp.instance.container.logger.info("Guard", "Hardened Tamper + Shorts Guard connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        if (powerManager?.isInteractive == false) return

        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return

        val container = PBlockerApp.instance.container
        val mode = container.policyRepository.mode.value
        if (!mode.isActive) return

        // 0. Power / Safe Mode Menu Guard inside SystemUI / OEM power menu (STRICT & LOCKDOWN only)
        if (mode.isStrictOrHigher && isPowerMenuPackage(pkg)) {
            val className = event.className?.toString()?.lowercase(Locale.ROOT) ?: ""
            val root = rootInActiveWindow
            if (isPowerOrSafeModeMenu(root, className)) {
                triggerHardTamperDefense(
                    useHome = false, // BACK closes the floating Power Menu immediately
                    lockScreen = true,
                    reason = "Blocked Power / Safe Mode menu in ${mode.displayName}",
                    alertTitle = "Power Menu Blocked",
                    overlaySubtitle = "Power off & Safe Mode are locked while Strict Shield is active."
                )
            }
            return
        }

        if (pkg == SYSTEM_UI_PACKAGE) return

        // 1. Block high-risk bypass apps (Tor, VPNs, Opera Mini, UC, etc.) & extra blocked apps
        val extraBlocked = container.policyRepository.extraBlockedPackages.value
        if (BlockerConstants.isHighRiskBypassPackage(pkg, extraBlocked)) {
            triggerHardTamperDefense(
                useHome = true,
                lockScreen = false,
                reason = "Blocked bypass app opened: $pkg",
                alertTitle = "Bypass App Blocked",
                overlaySubtitle = "This app bypasses DNS protection."
            )
            return
        }

        // 2. YouTube Shorts & Instagram/Facebook Reels killer (keeps Search & Docs open!)
        if (container.policyRepository.blockShortsReels.value && shortsReelsGuard.isTargetVideoApp(pkg)) {
            val match = shortsReelsGuard.detectShortsOrReels(pkg, rootInActiveWindow)
            if (match != null && shortsReelsGuard.shouldTriggerBackNow()) {
                performGlobalAction(GLOBAL_ACTION_BACK)
                container.policyRepository.recordBlockedEvent(match)
            }
            return
        }

        // 3. Strict Tamper Defense ONLY in STRICT / LOCKDOWN
        if (!mode.isStrictOrHigher) return

        val isSettingsPkg = BlockerConstants.isSettingsOrManagerPackage(pkg)
        val isInstallerPkg = BlockerConstants.isInstallerPackage(pkg)
        val isLauncherPkg = BlockerConstants.isLauncherPackage(pkg)

        if (!isSettingsPkg && !isInstallerPkg && !isLauncherPkg) return

        val eventType = event.eventType
        if (isLauncherPkg) {
            if (eventType == AccessibilityEvent.TYPE_VIEW_LONG_CLICKED ||
                eventType == AccessibilityEvent.TYPE_VIEW_CLICKED
            ) {
                trackLauncherTarget(event)
            } else if (eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
                val now = System.currentTimeMillis()
                val prev = lastLauncherScanMs.get()
                if (now - prev < LAUNCHER_CONTENT_THROTTLE_MS || !lastLauncherScanMs.compareAndSet(prev, now)) {
                    return
                }
            }
        }

        val labels = collectInteractiveLabelsForPackage(pkg, maxNodes = 85)
        if (labels.isEmpty()) return

        val className = event.className?.toString()?.lowercase(Locale.ROOT) ?: ""
        val now = System.currentTimeMillis()
        val recentSelfTouch = (now - lastSelfLauncherTouchMs.get()) <= SELF_TOUCH_WINDOW_MS

        // A. Home Launcher uninstall popup / confirmation dialog
        if (isLauncherPkg) {
            val hasUninstallAction = labels.any { isUninstallWord(it) }
            val hasAppInfoAction = labels.any { isAppInfoWord(it) }
            val hasConfirmPhrase = labels.any { isUninstallConfirmPhrase(it) }
            val explicitSelfUninstall = labels.any {
                it.contains("pblocker") &&
                    (it.contains("uninstall") || it.contains("আনইনস্টল") || it.contains("remove") || it.contains("মুছে"))
            }

            val isLongPressPopupForSelf = recentSelfTouch && hasUninstallAction && hasAppInfoAction
            val isConfirmDialogForSelf = recentSelfTouch && (hasConfirmPhrase || (hasUninstallAction && className.contains("dialog")))

            if (explicitSelfUninstall || isLongPressPopupForSelf || isConfirmDialogForSelf) {
                triggerHardTamperDefense(
                    useHome = true,
                    lockScreen = true,
                    reason = "Blocked PBlocker home-screen uninstall ($pkg)",
                    alertTitle = "Uninstall Blocked",
                    overlaySubtitle = "Use Time-Delay Unlock before removing PBlocker."
                )
            }
            return
        }

        // B. Package Installer / Uninstaller dialog
        if (isInstallerPkg) {
            val mentionsSelf = labels.any { it.contains("pblocker") || it.contains(packageName.lowercase(Locale.ROOT)) }
            val hasUninstallPrompt = labels.any { isUninstallWord(it) || isUninstallConfirmPhrase(it) }
            if (hasUninstallPrompt && (mentionsSelf || recentSelfTouch)) {
                triggerHardTamperDefense(
                    useHome = true,
                    lockScreen = true,
                    reason = "Blocked PBlocker uninstall dialog ($pkg)",
                    alertTitle = "Uninstall Blocked",
                    overlaySubtitle = "Touch & screen locked to prevent impulsive removal."
                )
            }
            return
        }

        // C. Settings / Security Manager
        if (isSettingsPkg) {
            // 1) PBlocker App Info screen
            val hasAppInfoControls = labels.any {
                it == "force stop" ||
                    it == "uninstall" ||
                    it == "clear storage" ||
                    it == "clear data" ||
                    it == "জোরপূর্বক বন্ধ" ||
                    it == "আনইনস্টল" ||
                    it == "স্টোরেজ মুছুন" ||
                    it == "ডেটা মুছুন"
            }
            val topHeaderIsSelf = hasExactSelfTitle(labels, topLimit = 22)
            if (topHeaderIsSelf && hasAppInfoControls) {
                triggerHardTamperDefense(
                    useHome = true,
                    lockScreen = true,
                    reason = "Blocked PBlocker App Info screen",
                    alertTitle = "App Info Locked",
                    overlaySubtitle = "Screen locked to stop impulsive tampering."
                )
                return
            }

            // 2) Device Admin deactivation screen (Thumb-Race Killer: 0ms overlay + lockNow!)
            val isAdminDeactivate = (className.contains("deviceadminadd") && hasExactSelfTitle(labels, topLimit = 25)) ||
                (labels.any {
                    it == "deactivate this device admin app" ||
                        it == "deactivate" ||
                        it == "নিষ্ক্রিয় করুন"
                } && labels.any {
                    it == "pblocker device shield" || it == "pblocker"
                })
            if (isAdminDeactivate) {
                triggerHardTamperDefense(
                    useHome = true,
                    lockScreen = true,
                    reason = "Blocked PBlocker Device Admin deactivation",
                    alertTitle = "Device Admin Locked",
                    overlaySubtitle = "Screen locked. Wait out the urge — you chose this protection."
                )
                return
            }

            // 3) PBlocker's OWN Accessibility detail toggle page & stop dialog ONLY
            if (isOwnAccessibilityDetailOrDialog(labels)) {
                triggerHardTamperDefense(
                    useHome = true,
                    lockScreen = true,
                    reason = "Blocked PBlocker Accessibility toggle screen",
                    alertTitle = "Tamper Guard Locked",
                    overlaySubtitle = "Screen locked to protect Accessibility shield."
                )
                return
            }

            // 4) Private DNS configuration page
            val isPrivateDnsPage = className.contains("privatedns") ||
                (labels.any { it == "private dns" || it == "ব্যক্তিগত dns" } &&
                    labels.any {
                        it == "private dns provider hostname" ||
                            it == "select private dns mode" ||
                            it == "ব্যক্তিগত dns প্রদানকারীর হোস্টনাম"
                    })
            if (isPrivateDnsPage) {
                triggerHardTamperDefense(
                    useHome = true,
                    lockScreen = false,
                    reason = "Blocked Private DNS settings page",
                    alertTitle = "Private DNS Locked",
                    overlaySubtitle = "DNS bypass protection is active."
                )
                return
            }

            // 5) PBlocker VPN profile disconnect/forget/Always-on edit dialog
            if (isPBlockerVpnDisconnectOrEdit(labels, className)) {
                triggerHardTamperDefense(
                    useHome = true,
                    lockScreen = true,
                    reason = "Blocked PBlocker VPN disconnect/edit screen",
                    alertTitle = "VPN Shield Locked",
                    overlaySubtitle = "Screen locked to prevent VPN disconnection."
                )
            }
        }
    }

    private fun isPowerMenuPackage(pkg: String): Boolean {
        val lower = pkg.lowercase(Locale.ROOT)
        return lower == SYSTEM_UI_PACKAGE ||
            lower.contains("globalactions") ||
            lower.contains("powermenu")
    }

    private fun isPowerOrSafeModeMenu(root: AccessibilityNodeInfo?, className: String): Boolean {
        root ?: return false
        val labels = ArrayList<String>(24)
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.addLast(root)
        var visited = 0

        while (stack.isNotEmpty() && visited < 40) {
            val node = stack.removeLast()
            visited++
            val t = node.text?.toString()?.trim()?.lowercase(Locale.ROOT)
            if (!t.isNullOrEmpty() && t.length <= 64) labels.add(t)
            val d = node.contentDescription?.toString()?.trim()?.lowercase(Locale.ROOT)
            if (!d.isNullOrEmpty() && d.length <= 64) labels.add(d)
            for (i in node.childCount - 1 downTo 0) {
                node.getChild(i)?.let { stack.addLast(it) }
            }
        }

        if (labels.isEmpty()) return false

        // Ignore normal notification shade / quick settings tiles
        val isNotificationShade = labels.any {
            it == "clear all" || it == "no notifications" || it == "manage" || it == "সব মুছুন"
        }
        if (isNotificationShade) return false

        val hasPowerWord = labels.any {
            it == "power off" ||
                it == "restart" ||
                it == "reboot" ||
                it == "safe mode" ||
                it.contains("reboot to safe mode") ||
                it.contains("tap to reboot") ||
                it == "পাওয়ার অফ" ||
                it == "বন্ধ করুন" ||
                it == "পুনরায় চালু করুন" ||
                it == "রিস্টার্ট" ||
                it == "সেফ মোড"
        }
        val hasEmergencyOrLockdown = labels.any {
            it == "emergency" || it == "lockdown" || it == "জরুরি"
        }
        return (className.contains("globalactions") && hasPowerWord) ||
            (hasPowerWord && (hasEmergencyOrLockdown || labels.any { it.contains("restart") || it.contains("safe mode") || it.contains("পুনরায় চালু") }))
    }

    /**
     * Zero-cooldown touch-blocking overlay + immediate exit + delayed Device Admin lockNow().
     * Completely breaks thumb-holding and Recents racing.
     */
    private fun triggerHardTamperDefense(
        useHome: Boolean,
        lockScreen: Boolean,
        reason: String,
        alertTitle: String,
        overlaySubtitle: String
    ) {
        // 1. Always show instant touch-absorbing overlay immediately (0ms cooldown!)
        shieldOverlay?.show(title = alertTitle, subtitle = overlaySubtitle)

        val now = System.currentTimeMillis()
        val prev = lastActionMs.get()
        if (now - prev >= ACTION_COOLDOWN_MS && lastActionMs.compareAndSet(prev, now)) {
            performGlobalAction(if (useHome) GLOBAL_ACTION_HOME else GLOBAL_ACTION_BACK)
        }

        val container = PBlockerApp.instance.container

        // 2. Physically lock screen right after Home navigation settles so Recents/thumb-hold fails
        if (lockScreen) {
            val prevLock = lastLockMs.get()
            if (now - prevLock >= LOCK_COOLDOWN_MS && lastLockMs.compareAndSet(prevLock, now)) {
                mainHandler.postDelayed({
                    container.devicePolicyController.lockScreenIfAdminActive()
                }, 110L)
            }
        }

        val prevAlert = lastAlertMs.get()
        if (now - prevAlert >= ALERT_COOLDOWN_MS && lastAlertMs.compareAndSet(prevAlert, now)) {
            container.policyRepository.recordTamperEvent(reason)
            NotificationHelper.showSecurityAlert(this, alertTitle, reason)
            container.appScope.launch {
                container.heartbeatClient.sendAlert(alertTitle, reason)
            }
        }
    }

    private fun isPBlockerVpnDisconnectOrEdit(labels: List<String>, className: String): Boolean {
        val mentionsSelfAnywhere = labels.any {
            it.contains("pblocker") || it.contains("dns shield")
        }
        if (!mentionsSelfAnywhere) return false

        val hasVpnTamperControl = labels.any {
            it.contains("disconnect") ||
                it.contains("forget") ||
                it.contains("delete vpn") ||
                it.contains("always-on vpn") ||
                it.contains("block connections without vpn") ||
                it.contains("edit vpn") ||
                it.contains("বিচ্ছিন্ন") ||
                it.contains("ভুলে যান") ||
                it.contains("মুছে ফেলুন")
        }
        if (hasVpnTamperControl) return true

        return className.contains("vpn") && labels.any {
            it == "cancel" || it == "save" || it == "ok" || it == "বাতিল"
        } && labels.any { it.contains("pblocker") && it.contains("disconnect") }
    }

    private fun isOwnAccessibilityDetailOrDialog(labels: List<String>): Boolean {
        val hasExplicitOwnPrompt = labels.any {
            it == "use pblocker tamper guard" ||
                it == "use pblocker" ||
                it == "pblocker tamper guard ব্যবহার করুন" ||
                it == "stop pblocker tamper guard" ||
                it == "turn off pblocker tamper guard" ||
                it.startsWith("monitors active windows to block unauthorized") ||
                (it.contains("pblocker tamper guard") &&
                    (it.contains("stop") || it.contains("turn off") || it.contains("বন্ধ")))
        }
        if (hasExplicitOwnPrompt) return true

        val top5 = labels.take(5)
        val isListScreen = top5.any {
            it == "accessibility" ||
                it == "downloaded apps" ||
                it == "downloaded services" ||
                it == "installed apps" ||
                it == "installed services" ||
                it == "more downloaded services" ||
                it == "অ্যাক্সেসিবিলিটি" ||
                it == "ডাউনলোড করা অ্যাপ" ||
                it == "ইনস্টল করা অ্যাপ" ||
                it == "ইনস্টল করা পরিষেবা"
        }
        if (isListScreen) return false

        val topHeaderIsOwnService = labels.take(4).any {
            it == "pblocker tamper guard" || it == "pblocker"
        }
        val hasServiceSwitch = labels.any {
            it == "use service" ||
                it == "turn off" ||
                it == "stop" ||
                it == "পরিষেবা ব্যবহার করুন" ||
                it == "বন্ধ করুন"
        }
        return topHeaderIsOwnService && hasServiceSwitch
    }

    private fun trackLauncherTarget(event: AccessibilityEvent) {
        val touchedTexts = ArrayList<String>(6)
        event.text?.forEach { cs ->
            val s = cs?.toString()?.trim()?.lowercase(Locale.ROOT)
            if (!s.isNullOrEmpty()) touchedTexts.add(s)
        }
        event.contentDescription?.toString()?.trim()?.lowercase(Locale.ROOT)?.let {
            if (it.isNotEmpty()) touchedTexts.add(it)
        }
        event.source?.let { src ->
            src.text?.toString()?.trim()?.lowercase(Locale.ROOT)?.let {
                if (it.isNotEmpty()) touchedTexts.add(it)
            }
            src.contentDescription?.toString()?.trim()?.lowercase(Locale.ROOT)?.let {
                if (it.isNotEmpty()) touchedTexts.add(it)
            }
            val limit = src.childCount.coerceAtMost(5)
            for (i in 0 until limit) {
                src.getChild(i)?.let { child ->
                    child.text?.toString()?.trim()?.lowercase(Locale.ROOT)?.let {
                        if (it.isNotEmpty()) touchedTexts.add(it)
                    }
                    child.contentDescription?.toString()?.trim()?.lowercase(Locale.ROOT)?.let {
                        if (it.isNotEmpty()) touchedTexts.add(it)
                    }
                }
            }
        }

        if (touchedTexts.isEmpty()) return
        val isActionButtonOnly = touchedTexts.all { isUninstallWord(it) || isAppInfoWord(it) }
        if (isActionButtonOnly) return

        if (touchedTexts.any { it.contains("pblocker") }) {
            lastSelfLauncherTouchMs.set(System.currentTimeMillis())
        } else {
            lastSelfLauncherTouchMs.set(0L)
        }
    }

    private fun isUninstallWord(s: String): Boolean =
        s == "uninstall" || s == "remove" || s == "delete" ||
            s == "আনইনস্টল" || s == "আনইনস্টল করুন" || s == "মুছে ফেলুন"

    private fun isAppInfoWord(s: String): Boolean =
        s == "app info" || s == "application info" || s == "app details" ||
            s == "অ্যাপের তথ্য" || s == "অ্যাপ তথ্য"

    private fun isUninstallConfirmPhrase(s: String): Boolean =
        s.contains("do you want to uninstall") ||
            s.contains("uninstall this app") ||
            s.contains("want to uninstall") ||
            s.contains("এই অ্যাপটি আনইনস্টল") ||
            s.contains("আনইনস্টল করতে চান")

    private fun hasExactSelfTitle(labels: List<String>, topLimit: Int): Boolean {
        val selfPkg = packageName.lowercase(Locale.ROOT)
        val count = labels.size.coerceAtMost(topLimit)
        for (i in 0 until count) {
            val l = labels[i]
            if (l == "pblocker" ||
                l == "pblocker device shield" ||
                l == "pblocker tamper guard" ||
                l == selfPkg
            ) {
                return true
            }
        }
        return false
    }

    private fun collectInteractiveLabelsForPackage(activePkg: String, maxNodes: Int): List<String> {
        val out = ArrayList<String>(36)
        var visited = 0

        fun scan(root: AccessibilityNodeInfo?) {
            if (root == null || visited >= maxNodes) return
            if (root.packageName?.toString() != activePkg) return

            val stack = ArrayDeque<AccessibilityNodeInfo>()
            stack.addLast(root)
            while (stack.isNotEmpty() && visited < maxNodes) {
                val node = stack.removeLast()
                visited++
                val text = node.text?.toString()?.trim()?.lowercase(Locale.ROOT)
                if (!text.isNullOrEmpty() && text.length <= 160) {
                    out.add(text)
                } else {
                    val desc = node.contentDescription?.toString()?.trim()?.lowercase(Locale.ROOT)
                    if (!desc.isNullOrEmpty() && desc.length <= 160) {
                        out.add(desc)
                    }
                }
                val childCount = node.childCount
                for (i in childCount - 1 downTo 0) {
                    node.getChild(i)?.let { stack.addLast(it) }
                }
            }
        }

        scan(rootInActiveWindow)
        runCatching {
            val allWindows = windows ?: return@runCatching
            for (win in allWindows) {
                if (visited >= maxNodes) break
                val r = win.root ?: continue
                if (r != rootInActiveWindow && r.packageName?.toString() == activePkg) {
                    scan(r)
                }
            }
        }
        return out
    }

    override fun onInterrupt() {
        shieldOverlay?.hide()
        PBlockerApp.instance.container.logger.warn("Guard", "Accessibility Tamper Guard interrupted")
    }

    override fun onDestroy() {
        shieldOverlay?.hide()
        shieldOverlay = null
        _isConnected.value = false
        super.onDestroy()
    }

    companion object {
        private const val ACTION_COOLDOWN_MS = 220L
        private const val LOCK_COOLDOWN_MS = 1200L
        private const val ALERT_COOLDOWN_MS = 30_000L
        private const val LAUNCHER_CONTENT_THROTTLE_MS = 250L
        private const val SELF_TOUCH_WINDOW_MS = 8_000L
        private const val SYSTEM_UI_PACKAGE = "com.android.systemui"

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    }
}
