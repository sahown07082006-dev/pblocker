package com.rafi.pblocker.engine.guard

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Zero-permission instant touch-blocking shield using TYPE_ACCESSIBILITY_OVERLAY.
 * Covers the screen in <2ms so a holding thumb cannot tap "Deactivate" or "Uninstall"
 * during the Android Home transition animation.
 */
class TamperShieldOverlay(private val context: Context) {

    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var overlayView: LinearLayout? = null
    private var titleView: TextView? = null
    private var subtitleView: TextView? = null

    private val autoDismissRunnable = Runnable { hide() }

    fun show(title: String, subtitle: String = "Returning to safety...", durationMs: Long = 1150L) {
        val wm = windowManager ?: return
        mainHandler.removeCallbacks(autoDismissRunnable)

        val current = overlayView
        if (current != null) {
            titleView?.text = title.uppercase()
            subtitleView?.text = subtitle
            mainHandler.postDelayed(autoDismissRunnable, durationMs)
            return
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#F2121211"))
            setPadding(64, 64, 64, 64)
            isClickable = true
            isFocusable = true
        }

        val badge = TextView(context).apply {
            text = "■  PBLOCKER"
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.parseColor("#FF5A26"))
            gravity = Gravity.CENTER
        }

        val heading = TextView(context).apply {
            text = title.uppercase()
            textSize = 20f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setTextColor(Color.parseColor("#F2F0EC"))
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 10)
        }

        val sub = TextView(context).apply {
            text = subtitle
            textSize = 13f
            typeface = Typeface.SANS_SERIF
            setTextColor(Color.parseColor("#A8A39D"))
            gravity = Gravity.CENTER
        }

        container.addView(badge)
        container.addView(heading)
        container.addView(sub)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        runCatching {
            wm.addView(container, params)
            overlayView = container
            titleView = heading
            subtitleView = sub
            mainHandler.postDelayed(autoDismissRunnable, durationMs)
        }
    }

    fun hide() {
        mainHandler.removeCallbacks(autoDismissRunnable)
        val view = overlayView ?: return
        overlayView = null
        titleView = null
        subtitleView = null
        runCatching { windowManager?.removeViewImmediate(view) }
    }
}
