package com.example.autounlockconfirm

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class AutoUnlockConfirmService : AccessibilityService() {

    private var lastTapTimeMs: Long = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.packageName?.toString() != "com.android.systemui") return

        val now = SystemClock.uptimeMillis()
        if (now - lastTapTimeMs < 600L) return

        val root = rootInActiveWindow ?: return
        val confirmNode = findConfirmButton(root) ?: return

        if (confirmNode.isEnabled && confirmNode.isVisibleToUser) {
            lastTapTimeMs = now
            val clicked = confirmNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            if (!clicked) {
                tapNodeCenter(confirmNode)
            }
        }
    }

    private fun findConfirmButton(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val byId = root.findAccessibilityNodeInfosByViewId("com.android.systemui:id/button_confirm")
        if (!byId.isNullOrEmpty()) {
            return byId.firstOrNull { it.isEnabled && it.isVisibleToUser }
        }

        val byText = root.findAccessibilityNodeInfosByText("Confirm")
        if (!byText.isNullOrEmpty()) {
            return byText.firstOrNull { node ->
                node.text?.toString().equals("Confirm", ignoreCase = true) &&
                    node.isClickable &&
                    node.isEnabled &&
                    node.isVisibleToUser
            }
        }
        return null
    }

    private fun tapNodeCenter(node: AccessibilityNodeInfo) {
        val rect = Rect()
        node.getBoundsInScreen(rect)
        if (rect.isEmpty) return

        val path = Path().apply {
            moveTo(rect.exactCenterX(), rect.exactCenterY())
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 50L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }

    override fun onInterrupt() {}
}