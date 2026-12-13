package com.memostore.arizonaautodriver

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import org.json.JSONArray
import org.json.JSONObject

class DriverAccessibilityService : AccessibilityService() {
    data class Step(val x: Int, val y: Int, val holdMs: Long = 90L, val delayMs: Long = 350L) {
        fun json() = JSONObject().put("x", x).put("y", y).put("hold", holdMs).put("delay", delayMs)
    }

    private val handler = Handler(Looper.getMainLooper())
    private val recorded = mutableListOf<Step>()
    private var recording = false
    private var running = false
    private var paused = false
    private var loop = false
    private var index = 0
    private var route: List<Step> = emptyList()
    private var lastEventAt = 0L
    private var lastX = -1
    private var lastY = -1

    override fun onServiceConnected() { instance = this }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!recording || event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_VIEW_CLICKED &&
            event.eventType != AccessibilityEvent.TYPE_VIEW_SELECTED) return
        val now = System.currentTimeMillis()
        if (now - lastEventAt < 120) return
        val node = event.source ?: return
        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        node.recycle()
        if (bounds.isEmpty || bounds.width() <= 0 || bounds.height() <= 0) return
        val x = bounds.centerX()
        val y = bounds.centerY()
        if (x == lastX && y == lastY && now - lastEventAt < 700) return
        val delay = if (lastEventAt == 0L) 350L else (now - lastEventAt).coerceIn(100L, 5000L)
        recorded.add(Step(x, y, 90L, delay))
        lastEventAt = now
        lastX = x
        lastY = y
    }

    override fun onInterrupt() { stopPlayback() }

    fun startRecording() {
        stopPlayback()
        recorded.clear()
        lastEventAt = 0L
        lastX = -1
        lastY = -1
        recording = true
    }

    fun stopRecording(): List<Step> {
        recording = false
        return recorded.toList()
    }

    fun isRecording() = recording

    fun play(steps: List<Step>, repeat: Boolean = false) {
        if (steps.isEmpty()) return
        stopPlayback()
        route = steps
        index = 0
        loop = repeat
        paused = false
        running = true
        runNext()
    }

    fun setLoop(enabled: Boolean) { loop = enabled }

    fun pausePlayback() {
        if (running) paused = true
    }

    fun resumePlayback() {
        if (running && paused) {
            paused = false
            runNext()
        }
    }

    fun isPaused() = paused
    fun isPlaying() = running

    private fun runNext() {
        if (!running || paused) return
        if (index >= route.size) {
            if (loop) index = 0 else { running = false; return }
        }
        val step = route[index++]
        val path = Path().apply { moveTo(step.x.toFloat(), step.y.toFloat()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, step.holdMs.coerceIn(40L, 1000L)))
            .build()
        val accepted = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                if (running && !paused) handler.postDelayed({ runNext() }, step.delayMs.coerceIn(50L, 10000L))
            }
            override fun onCancelled(gestureDescription: GestureDescription?) { stopPlayback() }
        }, handler)
        if (!accepted) stopPlayback()
    }

    fun stopPlayback() {
        running = false
        paused = false
        handler.removeCallbacksAndMessages(null)
    }

    override fun onDestroy() {
        recording = false
        stopPlayback()
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object { @Volatile var instance: DriverAccessibilityService? = null }
}
