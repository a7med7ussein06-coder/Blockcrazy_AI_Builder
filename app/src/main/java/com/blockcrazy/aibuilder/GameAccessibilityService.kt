package com.blockcrazy.aibuilder

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/** Phone-side adapter. No gestures are dispatched until the game UI is calibrated. */
class GameAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Next milestone: identify the foreground game package and observe UI changes.
    }
    override fun onInterrupt() {
        // Android interruption is treated as a stop condition.
    }
}
