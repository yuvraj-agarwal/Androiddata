package com.maxtouch.logger.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.os.Build
import android.util.Log
import android.view.InputDevice
import android.view.MotionEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.maxtouch.logger.CaptureController

/**
 * The system-wide touch capture engine.
 *
 * On Android 14+ (API 34) an accessibility service can opt into receiving raw
 * [MotionEvent]s from selected input sources via
 * [AccessibilityServiceInfo.FLAG_SEND_MOTION_EVENTS] + [onMotionEvent]. Combined
 * with the touchscreen / stylus / mouse / touchpad sources set below, this
 * delivers full-fidelity pointer events from *every* app on the device without
 * intercepting or altering them — the events still reach their target app
 * normally, so the device behaves exactly as usual while we observe.
 *
 * The service does not enable explore-by-touch (which would change how touch
 * works), and it does not read screen text for the touch log; it is a passive,
 * high-resolution input recorder.
 */
class TouchLoggerAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        CaptureController.init(applicationContext)

        val info = (serviceInfo ?: AccessibilityServiceInfo()).apply {
            eventTypes = AccessibilityEvent.TYPE_VIEW_CLICKED or
                AccessibilityEvent.TYPE_VIEW_LONG_CLICKED or
                AccessibilityEvent.TYPE_VIEW_SCROLLED or
                AccessibilityEvent.TYPE_VIEW_FOCUSED or
                AccessibilityEvent.TYPE_TOUCH_INTERACTION_START or
                AccessibilityEvent.TYPE_TOUCH_INTERACTION_END or
                AccessibilityEvent.TYPE_GESTURE_DETECTION_START or
                AccessibilityEvent.TYPE_GESTURE_DETECTION_END
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            notificationTimeout = 0
            flags = flags or
                AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
                AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            info.flags = info.flags or AccessibilityServiceInfo.FLAG_SEND_MOTION_EVENTS
            info.setMotionEventSources(
                InputDevice.SOURCE_TOUCHSCREEN or
                    InputDevice.SOURCE_STYLUS or
                    InputDevice.SOURCE_MOUSE or
                    InputDevice.SOURCE_TOUCHPAD,
            )
        }
        serviceInfo = info

        publishDisplaySize()
        CaptureController.setServiceConnected(true)
        Log.i(TAG, "accessibility service connected; motion events flag=${Build.VERSION.SDK_INT >= 34}")
    }

    /**
     * Delivered on Android 14+ for every motion sample from the declared
     * sources across the whole device. This is the primary capture path.
     */
    override fun onMotionEvent(event: MotionEvent) {
        try {
            CaptureController.onMotionEvent(event)
        } catch (t: Throwable) {
            Log.e(TAG, "onMotionEvent error", t)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        try {
            CaptureController.onAccessibilityEvent(event)
        } catch (t: Throwable) {
            Log.e(TAG, "onAccessibilityEvent error", t)
        }
    }

    override fun onInterrupt() { /* no interactive feedback to interrupt */ }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        CaptureController.setServiceConnected(false)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        CaptureController.setServiceConnected(false)
        super.onDestroy()
    }

    private fun publishDisplaySize() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
                val bounds = wm.maximumWindowMetrics.bounds
                CaptureController.setDisplaySize(bounds.width(), bounds.height())
            } else {
                val dm = resources.displayMetrics
                CaptureController.setDisplaySize(dm.widthPixels, dm.heightPixels)
            }
        } catch (t: Throwable) {
            val dm = resources.displayMetrics
            CaptureController.setDisplaySize(dm.widthPixels, dm.heightPixels)
        }
    }

    companion object {
        private const val TAG = "TouchLoggerA11y"
    }
}
