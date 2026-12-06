package com.eyescroll.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

class EyeScrollAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: EyeScrollAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        EyeScrollState.updateAccessibility(true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Hareket tabanlı kaydırma için olay dinlemeye gerek yok.
    }

    override fun onInterrupt() {
        // Gerekli override
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance === this) {
            instance = null
        }
        EyeScrollState.updateAccessibility(false)
    }

    /**
     * Sayfayı aşağı kaydırır (parmağı aşağıdan yukarı sürükleme hareketi).
     */
    fun scrollDown() {
        performVerticalSwipe(swipeUp = true)
    }

    /**
     * Sayfayı yukarı kaydırır (parmağı yukarıdan aşağı sürükleme hareketi).
     */
    fun scrollUp() {
        performVerticalSwipe(swipeUp = false)
    }

    private fun performVerticalSwipe(swipeUp: Boolean) {
        val (width, height) = getScreenSize()
        val x = width * 0.5f
        val startY = if (swipeUp) height * 0.72f else height * 0.28f
        val endY = if (swipeUp) height * 0.28f else height * 0.72f

        val path = Path().apply {
            moveTo(x, startY)
            lineTo(x, endY)
        }

        val stroke = GestureDescription.StrokeDescription(path, 0L, 320L)
        val gesture = GestureDescription.Builder()
            .addStroke(stroke)
            .build()

        dispatchGesture(gesture, null, null)
    }

    private fun getScreenSize(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val wm = getSystemService(WindowManager::class.java)
            val bounds = wm.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val metrics = resources.displayMetrics
            metrics.widthPixels to metrics.heightPixels
        }
    }
}
