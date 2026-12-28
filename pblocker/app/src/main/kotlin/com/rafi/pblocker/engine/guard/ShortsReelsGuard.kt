package com.rafi.pblocker.engine.guard

import android.view.accessibility.AccessibilityNodeInfo
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

/**
 * Targeted short-form video blocker using exact Android viewIdResourceName checks.
 * Keeps normal YouTube search, documentation/tutorials, and DMs 100% functional.
 */
class ShortsReelsGuard {

    private val lastBackMs = AtomicLong(0L)

    fun isTargetVideoApp(pkg: String): Boolean {
        return pkg in TARGET_PACKAGES
    }

    fun detectShortsOrReels(pkg: String, root: AccessibilityNodeInfo?): String? {
        root ?: return null
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.addLast(root)
        var visited = 0

        while (stack.isNotEmpty() && visited < MAX_SCAN_NODES) {
            val node = stack.removeLast()
            visited++
            val resId = node.viewIdResourceName?.lowercase(Locale.ROOT) ?: ""

            if (resId.isNotEmpty()) {
                when (pkg) {
                    "com.google.android.youtube", "app.revanced.android.youtube" -> {
                        if (resId.contains("reel_watch_fragment") ||
                            resId.contains("reel_player_page") ||
                            resId.contains("reel_recycler") ||
                            resId.contains("reel_main_container") ||
                            resId.contains("shorts_video_container")
                        ) {
                            return "YouTube Shorts blocked"
                        }
                    }

                    "com.instagram.android" -> {
                        if (resId.contains("clips_viewer") || resId.contains("clips_swipe_refresh")) {
                            return "Instagram Reels blocked"
                        }
                    }

                    "com.facebook.katana", "com.facebook.lite" -> {
                        if (resId.contains("reels_viewer") ||
                            resId.contains("fb_shorts") ||
                            resId.contains("reels_player")
                        ) {
                            return "Facebook Reels blocked"
                        }
                    }
                }
            }

            val count = node.childCount
            for (i in 0 until count) {
                node.getChild(i)?.let { stack.addLast(it) }
            }
        }
        return null
    }

    /**
     * Enforces single-BACK cooldown (~750ms) so exiting a Short lands cleanly
     * back on Search/Docs instead of exiting the entire app.
     */
    fun shouldTriggerBackNow(): Boolean {
        val now = System.currentTimeMillis()
        val prev = lastBackMs.get()
        return (now - prev >= BACK_COOLDOWN_MS) && lastBackMs.compareAndSet(prev, now)
    }

    companion object {
        private const val MAX_SCAN_NODES = 55
        private const val BACK_COOLDOWN_MS = 750L

        private val TARGET_PACKAGES = setOf(
            "com.google.android.youtube",
            "app.revanced.android.youtube",
            "com.instagram.android",
            "com.facebook.katana",
            "com.facebook.lite"
        )
    }
}
