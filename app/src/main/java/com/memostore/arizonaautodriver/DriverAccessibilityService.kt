package com.memostore.arizonaautodriver

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.Display
import android.accessibilityservice.AccessibilityServiceInfo
import android.accessibilityservice.TouchInteractionController
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject

class DriverAccessibilityService : AccessibilityService() {
    data class Step(
        val x: Int,
        val y: Int,
        val holdMs: Long = 90L,
        val delayMs: Long = 350L,
        val endX: Int? = null,
        val endY: Int? = null,
        val points: List<Pair<Int, Int>> = emptyList()
    ) {
        fun json(): JSONObject {
            val item = JSONObject().put("x", x).put("y", y).put("hold", holdMs).put("delay", delayMs)
            if (endX != null && endY != null) item.put("endX", endX).put("endY", endY)
            if (points.isNotEmpty()) {
                val path = JSONArray()
                points.forEach { path.put(JSONArray().put(it.first).put(it.second)) }
                item.put("points", path)
            }
            return item
        }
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
    private var overlay: TextView? = null
    private var windowManager: WindowManager? = null
    private var touchController: TouchInteractionController? = null
    private var rawCaptureEnabled = false
    private var gesturePath: Path? = null
    private val gesturePoints = mutableListOf<Pair<Int, Int>>()
    private var gestureStartX = 0f
    private var gestureStartY = 0f
    private var gestureLastX = 0f
    private var gestureLastY = 0f
    private var gestureStartedAt = 0L
    private var pendingForward: Step? = null
    private var lastCapturedAt = 0L

    private val touchCallback = object : TouchInteractionController.Callback {
        override fun onMotionEvent(event: MotionEvent) {
            if (!recording) return
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    gesturePath = Path().apply { moveTo(event.x, event.y) }
                    gesturePoints.clear()
                    gesturePoints.add(event.x.toInt() to event.y.toInt())
                    gestureStartX = event.x
                    gestureStartY = event.y
                    gestureLastX = event.x
                    gestureLastY = event.y
                    gestureStartedAt = android.os.SystemClock.uptimeMillis()
                }
                MotionEvent.ACTION_MOVE -> {
                    val path = gesturePath ?: return
                    for (i in 0 until event.historySize) {
                        path.lineTo(event.getHistoricalX(i), event.getHistoricalY(i))
                        gesturePoints.add(event.getHistoricalX(i).toInt() to event.getHistoricalY(i).toInt())
                    }
                    path.lineTo(event.x, event.y)
                    gesturePoints.add(event.x.toInt() to event.y.toInt())
                    gestureLastX = event.x
                    gestureLastY = event.y
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (gesturePath != null && event.actionMasked == MotionEvent.ACTION_UP) {
                        gesturePath?.lineTo(event.x, event.y)
                        gesturePoints.add(event.x.toInt() to event.y.toInt())
                        gestureLastX = event.x
                        gestureLastY = event.y
                        val duration = (android.os.SystemClock.uptimeMillis() - gestureStartedAt).coerceIn(40L, 10000L)
                        val now = System.currentTimeMillis()
                        val delay = if (lastCapturedAt == 0L) 350L else (now - lastCapturedAt).coerceIn(50L, 10000L)
                        val swipe = kotlin.math.abs(gestureLastX - gestureStartX) > 12f ||
                            kotlin.math.abs(gestureLastY - gestureStartY) > 12f
                        val step = Step(gestureStartX.toInt(), gestureStartY.toInt(), duration, delay,
                            if (swipe) gestureLastX.toInt() else null,
                            if (swipe) gestureLastY.toInt() else null,
                            if (swipe) gesturePoints.toList() else emptyList())
                        recorded.add(step)
                        pendingForward = step
                        lastCapturedAt = now
                    }
                    gesturePath = null
                    gesturePoints.clear()
                }
            }
        }

        override fun onStateChanged(state: Int) {
            if (state == TouchInteractionController.STATE_CLEAR && recording) forwardCapturedGesture()
        }
    }

    override fun onServiceConnected() {
        instance = this
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            try { touchController = getTouchInteractionController(Display.DEFAULT_DISPLAY) }
            catch (_: Exception) { touchController = null }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!recording || rawCaptureEnabled || event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_VIEW_CLICKED &&
            event.eventType != AccessibilityEvent.TYPE_VIEW_SELECTED &&
            event.eventType != AccessibilityEvent.TYPE_VIEW_LONG_CLICKED) return
        val now = System.currentTimeMillis()
        if (now - lastEventAt < 100) return
        val node = event.source ?: return
        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        node.recycle()
        if (bounds.isEmpty || bounds.width() <= 0 || bounds.height() <= 0) return
        val x = bounds.centerX()
        val y = bounds.centerY()
        if (x == lastX && y == lastY && now - lastEventAt < 650) return
        val delay = if (lastEventAt == 0L) 350L else (now - lastEventAt).coerceIn(80L, 8000L)
        val hold = if (event.eventType == AccessibilityEvent.TYPE_VIEW_LONG_CLICKED) 700L else 90L
        recorded.add(Step(x, y, hold, delay))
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
        lastCapturedAt = 0L
        pendingForward = null
        gesturePath = null
        gesturePoints.clear()
        recording = true
        enableRawTouchCapture()
        showRecordingOverlay()
    }

    private fun enableRawTouchCapture() {
        if (android.os.Build.VERSION.SDK_INT < 33) return
        try {
            val info = serviceInfo
            info.flags = info.flags or AccessibilityServiceInfo.FLAG_REQUEST_TOUCH_EXPLORATION_MODE
            setServiceInfo(info)
            touchController = getTouchInteractionController(Display.DEFAULT_DISPLAY)
            touchController?.unregisterAllCallbacks()
            touchController?.registerCallback(null, touchCallback)
            rawCaptureEnabled = touchController != null
        } catch (_: Exception) { rawCaptureEnabled = false }
    }

    private fun disableRawTouchCapture() {
        try { touchController?.unregisterCallback(touchCallback) } catch (_: Exception) {}
        try {
            val info = serviceInfo
            info.flags = info.flags and AccessibilityServiceInfo.FLAG_REQUEST_TOUCH_EXPLORATION_MODE.inv()
            setServiceInfo(info)
        } catch (_: Exception) {}
        rawCaptureEnabled = false
        gesturePath = null
        gesturePoints.clear()
        pendingForward = null
    }

    private fun forwardCapturedGesture() {
        val step = pendingForward ?: return
        pendingForward = null
        val path = Path().apply {
            moveTo(step.x.toFloat(), step.y.toFloat())
            if (step.points.isNotEmpty()) {
                step.points.drop(1).forEach { lineTo(it.first.toFloat(), it.second.toFloat()) }
            } else if (step.endX != null && step.endY != null) lineTo(step.endX.toFloat(), step.endY.toFloat())
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, step.holdMs.coerceIn(40L, 10000L)))
            .build()
        handler.postDelayed({
            if (recording || rawCaptureEnabled) dispatchGesture(gesture, null, handler)
        }, 35L)
    }

    fun stopRecording(keepOverlay: Boolean = false): List<Step> {
        recording = false
        disableRawTouchCapture()
        if (!keepOverlay) removeOverlay()
        return recorded.toList()
    }

    fun isRecording() = recording

    private fun showRecordingOverlay() {
        if (overlay != null) return
        val button = TextView(this).apply {
            text = "■  STOP + SAVE"
            textSize = 13f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(15), dp(12), dp(15), dp(12))
            background = GradientDrawable().apply {
                setColor(Color.rgb(116, 49, 165))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.rgb(204, 170, 255))
            }
            elevation = dp(8).toFloat()
            setOnClickListener { saveRecordingFromOverlay() }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(16)
            y = dp(90)
        }
        try {
            windowManager?.addView(button, params)
            overlay = button
        } catch (_: Exception) { overlay = null }
    }

    private fun saveRecordingFromOverlay() {
        val button = overlay
        val steps = stopRecording(keepOverlay = true)
        if (steps.isEmpty()) {
            overlay?.text = "НЕТ СОБЫТИЙ"
            handler.postDelayed({ removeOverlay() }, 1400)
            return
        }
        val prefs = getSharedPreferences("routes_store", MODE_PRIVATE)
        val array = try { JSONArray(prefs.getString("routes", "[]")) } catch (_: Exception) { JSONArray() }
        val id = System.currentTimeMillis()
        val stepArray = JSONArray()
        steps.forEach { stepArray.put(it.json()) }
        val routeObject = JSONObject()
            .put("id", id)
            .put("name", "Маршрут ${array.length() + 1}")
            .put("steps", stepArray)
        array.put(0, routeObject)
        prefs.edit().putString("routes", array.toString()).putLong("selected", id).apply()
        if (button != null) {
            button.text = "✓  SAVED ${steps.size}"
            handler.postDelayed({ removeOverlay() }, 1200)
        }
    }

    private fun removeOverlay() {
        val view = overlay ?: return
        try { windowManager?.removeView(view) } catch (_: Exception) {}
        overlay = null
    }

    fun play(steps: List<Step>, repeat: Boolean = false) {
        if (steps.isEmpty()) return
        stopPlayback()
        route = steps
        index = 0
        loop = repeat
        paused = false
        running = true
        showPlaybackOverlay()
        runNext()
    }

    fun setLoop(enabled: Boolean) { loop = enabled }

    fun pausePlayback() {
        if (running) {
            paused = true
            overlay?.text = "▶  ПРОДОЛЖИТЬ"
        }
    }

    fun resumePlayback() {
        if (running && paused) {
            paused = false
            overlay?.text = "Ⅱ  ПАУЗА  •  УДЕРЖИВАЙ ДЛЯ СТОП"
            runNext()
        }
    }

    fun isPaused() = paused
    fun isPlaying() = running

    private fun runNext() {
        if (!running || paused) return
        if (index >= route.size) {
            if (loop) index = 0 else { running = false; removeOverlay(); return }
        }
        val step = route[index++]
        val path = Path().apply {
            moveTo(step.x.toFloat(), step.y.toFloat())
            if (step.endX != null && step.endY != null) lineTo(step.endX.toFloat(), step.endY.toFloat())
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, step.holdMs.coerceIn(40L, 10000L)))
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
        removeOverlay()
    }

    private fun showPlaybackOverlay() {
        removeOverlay()
        val button = TextView(this).apply {
            text = "Ⅱ  ПАУЗА  •  УДЕРЖИВАЙ ДЛЯ СТОП"
            textSize = 12f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(11), dp(14), dp(11))
            background = GradientDrawable().apply {
                setColor(Color.rgb(67, 49, 112))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.rgb(180, 145, 255))
            }
            elevation = dp(8).toFloat()
            setOnClickListener {
                if (paused) resumePlayback() else pausePlayback()
            }
            setOnLongClickListener { stopPlayback(); true }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(16)
            y = dp(90)
        }
        try {
            windowManager?.addView(button, params)
            overlay = button
        } catch (_: Exception) { overlay = null }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        recording = false
        disableRawTouchCapture()
        removeOverlay()
        stopPlayback()
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object { @Volatile var instance: DriverAccessibilityService? = null }
}
