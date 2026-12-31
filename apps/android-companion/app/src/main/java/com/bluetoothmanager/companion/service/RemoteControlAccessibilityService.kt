package com.bluetoothmanager.companion.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import com.bluetoothmanager.companion.model.RemoteInputEvent
import com.bluetoothmanager.companion.model.RemoteInputKind

/**
 * Translates normalized (0..1) RemoteInputEvent messages from the paired Windows PC
 * into Android gestures (API 24+ dispatchGesture) and global actions.
 */
class RemoteControlAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: RemoteControlAccessibilityService? = null
            private set

        @Volatile
        var onError: ((String) -> Unit)? = null

        @Volatile
        var onLog: ((String) -> Unit)? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        onLog?.invoke("AccessibilityService connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun applyInput(event: RemoteInputEvent) {
        try {
            val metrics = resources.displayMetrics
            val px = (event.x.coerceIn(0.0, 1.0) * metrics.widthPixels).toFloat()
            val py = (event.y.coerceIn(0.0, 1.0) * metrics.heightPixels).toFloat()

            when (event.kind) {
                RemoteInputKind.MOUSE_DOWN -> performTap(px, py)
                RemoteInputKind.MOUSE_WHEEL -> {
                    val dy = if (event.buttonOrDelta > 0) -300f else 300f
                    val startY = metrics.heightPixels / 2f
                    val endY = (startY + dy).coerceIn(100f, metrics.heightPixels - 100f)
                    val centerX = metrics.widthPixels / 2f
                    performSwipe(centerX, startY, centerX, endY)
                }
                RemoteInputKind.KEY_DOWN -> {
                    val action = when (event.virtualKey) {
                        0x1B -> GLOBAL_ACTION_BACK     // Esc -> Back
                        0x24 -> GLOBAL_ACTION_HOME     // Home -> Home
                        0x09 -> GLOBAL_ACTION_RECENTS  // Tab -> Recents
                        else -> null
                    }
                    if (action != null && !performGlobalAction(action)) {
                        onError?.invoke("פעולת נגישות נכשלה (action=$action)")
                    }
                }
                RemoteInputKind.TEXT_INPUT -> {
                    onError?.invoke("הזרקת טקסט לא נתמכת ישירות על ידי שירות הנגישות הנוכחי")
                }
                else -> Unit
            }
        } catch (e: Exception) {
            onError?.invoke("שגיאת שליטה (Accessibility): ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    private fun performTap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 60))
            .build()
        if (!dispatchGesture(gesture, null, null)) {
            onError?.invoke("dispatchGesture(tap) נכשל בנקודה (${x.toInt()}, ${y.toInt()})")
        }
    }

    private fun performSwipe(startX: Float, startY: Float, endX: Float, endY: Float) {
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 220))
            .build()
        if (!dispatchGesture(gesture, null, null)) {
            onError?.invoke("dispatchGesture(swipe) נכשל")
        }
    }
}
