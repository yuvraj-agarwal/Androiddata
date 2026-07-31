package com.maxtouch.logger

import android.app.Application

/** Initializes the process-wide capture controller as early as possible. */
class MaxTouchApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CaptureController.init(this)
    }
}
