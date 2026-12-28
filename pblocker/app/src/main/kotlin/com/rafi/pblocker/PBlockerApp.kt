package com.rafi.pblocker

import android.app.Application
import com.rafi.pblocker.core.di.AppContainer
import kotlinx.coroutines.launch

class PBlockerApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        container = AppContainer(this)

        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            container.logger.error("Crash", "Fatal exception on ${thread.name}", throwable)
            defaultHandler?.uncaughtException(thread, throwable)
        }

        val intact = container.prefs.verifyOrInitIntegrity()
        if (!intact) {
            container.prefs.incrementTamperCount()
            container.prefs.blockModeName = "STRICT"
            container.logger.tamper("Integrity", "Config seal mismatch detected; escalated to STRICT")
        } else {
            container.logger.info("App", "PBlocker initialized (mode=${container.prefs.blockModeName})")
        }

        // Background NTP anchor refresh (never blocks UI startup)
        container.appScope.launch {
            container.ntpTimeProvider.syncFromNetwork()
        }
    }

    companion object {
        @Volatile
        lateinit var instance: PBlockerApp
            private set
    }
}
