package com.touchlab.analytics

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.widget.FrameLayout

/**
 * FrameLayout that forwards MotionEvents to TouchLab without consuming them.
 * Useful for XML / View-based host screens.
 */
class ResearchTouchFrameLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val analytics by lazy { TouchLabAnalytics.getInstance(context) }
    var captureEnabled: Boolean = true
    var screenName: String = "view"

    private var screenTracked = false

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (captureEnabled && !screenTracked) {
            analytics.trackScreen(screenName)
            screenTracked = true
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (captureEnabled) {
            analytics.onTouchEvent(ev)
        }
        return super.dispatchTouchEvent(ev)
    }
}
