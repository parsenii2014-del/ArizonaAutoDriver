package com.memostore.arizonaautodriver

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class DriverAccessibilityService : AccessibilityService() {
    data class Step(val x: Int, val y: Int, val holdMs: Long, val delayMs: Long)
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var index = 0
    private var route: List<Step> = emptyList()

    override fun onServiceConnected() { instance = this }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() { stopPlayback() }

    fun play(steps: List<Step>) {
        if (running || steps.isEmpty()) return
        route = steps
        index = 0
        running = true
        runNext()
    }

    private fun runNext() {
        if (!running) return
        if (index >= route.size) { running = false; return }
        val step = route[index++]
        val path = Path().apply { moveTo(step.x.toFloat(), step.y.toFloat()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, step.holdMs))
            .build()
        val accepted = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                if (running) handler.postDelayed({ runNext() }, step.delayMs)
            }
            override fun onCancelled(gestureDescription: GestureDescription?) { stopPlayback() }
        }, handler)
        if (!accepted) stopPlayback()
    }

    fun stopPlayback() {
        running = false
        handler.removeCallbacksAndMessages(null)
    }

    override fun onDestroy() {
        stopPlayback()
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object { @Volatile var instance: DriverAccessibilityService? = null }
}
