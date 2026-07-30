package com.touchlab.ux

import android.app.Application
import com.touchlab.analytics.TouchLabAnalytics

class TouchLabApp : Application() {
    lateinit var analytics: TouchLabAnalytics
        private set

    override fun onCreate() {
        super.onCreate()
        analytics = TouchLabAnalytics.getInstance(this)
    }
}
