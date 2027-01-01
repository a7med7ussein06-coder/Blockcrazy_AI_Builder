package com.blockcrazy.aibuilder

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.ArrayDeque

/**
 * Android-side game adapter.
 *
 * It observes the target game and exposes a guarded, serialized gesture queue.
 * Coordinates are screen pixels. The executor refuses commands unless the
 * target game is the active window. Game-specific block placement still needs
 * a calibrated control profile before any blueprint can be executed safely.
 */
class GameAccessibilityService : AccessibilityService() {

    companion object {
        const val TARGET_GAME_PACKAGE = "com.crazy.block.robo.monster.cliffs.craft"
        private const val PREFS = "game_bridge_state"
        private const val KEY_PACKAGE = "foreground_package"
        private const val KEY_WINDOW = "foreground_window"
        private const val KEY_TREE = "visible_ui"
        private const val KEY_EVENT_AT = "last_event_at"
        private const val KEY_CONNECTED = "service_connected"

        @Volatile private var active: GameAccessibilityService? = null

        fun stopAll() {
            active?.stopQueue()
        }

        fun tap(x: Int, y: Int): Boolean = active?.enqueue(GestureCommand.Tap(x, y)) ?: false

        fun swipe(x1: Int, y1: Int, x2: Int, y2: Int, durationMs: Long = 350): Boolean =
            active?.enqueue(GestureCommand.Swipe(x1, y1, x2, y2, durationMs.coerceIn(80, 2000))) ?: false
    }

    private sealed class GestureCommand {
        data class Tap(val x: Int, val y: Int) : GestureCommand()
        data class Swipe(val x1: Int, val y1: Int, val x2: Int, val y2: Int, val duration: Long) : GestureCommand()
    }

    private val handler = Handler(Looper.getMainLooper())
    private val queue = ArrayDeque<GestureCommand>()
    private var gestureRunning = false
    private var gameIsForeground = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        active = this
        prefs().edit().putBoolean(KEY_CONNECTED, true).apply()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val packageName = event.packageName?.toString() ?: return
        gameIsForeground = packageName == TARGET_GAME_PACKAGE

        val editor = prefs().edit()
            .putString(KEY_PACKAGE, packageName)
            .putString(KEY_WINDOW, event.className?.toString() ?: "")
            .putLong(KEY_EVENT_AT, System.currentTimeMillis())

        if (gameIsForeground) {
            editor.putString(KEY_TREE, describeVisibleWindow())
        }
        editor.apply()

        if (!gameIsForeground) {
            // Never continue an in-progress build gesture after the user leaves the game.
            stopQueue()
        } else {
            runNext()
        }
    }

    override fun onInterrupt() {
        stopQueue()
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        stopQueue()
        prefs().edit().putBoolean(KEY_CONNECTED, false).apply()
        if (active === this) active = null
        return super.onUnbind(intent)
    }

    private fun prefs() = getSharedPreferences(PREFS, MODE_PRIVATE)

    private fun describeVisibleWindow(): String {
        val root = rootInActiveWindow ?: return "Game window active; no accessibility node tree exposed."
        val lines = ArrayList<String>()
        appendNode(root, lines, 0)
        return lines.take(80).joinToString("\n").ifBlank { "Game window active; no readable UI labels." }
    }

    private fun appendNode(node: AccessibilityNodeInfo, lines: MutableList<String>, depth: Int) {
        if (lines.size >= 80 || depth > 8) return
        val text = node.text?.toString()?.trim().orEmpty()
        val desc = node.contentDescription?.toString()?.trim().orEmpty()
        val id = node.viewIdResourceName.orEmpty()
        if (text.isNotEmpty() || desc.isNotEmpty() || id.isNotEmpty()) {
            val bounds = Rect()
            node.getBoundsInScreen(bounds)
            lines.add("${"  ".repeat(depth)}text='${text.take(80)}' desc='${desc.take(80)}' id='${id.take(100)}' bounds=$bounds")
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            appendNode(child, lines, depth + 1)
            child.recycle()
            if (lines.size >= 80) break
        }
    }

    private fun enqueue(command: GestureCommand): Boolean {
        if (!gameIsForeground || active !== this) return false
        val width = resources.displayMetrics.widthPixels
        val height = resources.displayMetrics.heightPixels
        val points = when (command) {
            is GestureCommand.Tap -> listOf(command.x to command.y)
            is GestureCommand.Swipe -> listOf(command.x1 to command.y1, command.x2 to command.y2)
        }
        if (points.any { (x, y) -> x !in 0 until width || y !in 0 until height }) return false
        queue.addLast(command)
        runNext()
        return true
    }

    private fun runNext() {
        if (gestureRunning || queue.isEmpty() || !gameIsForeground) return
        val command = queue.removeFirst()
        val path = Path()
        val duration = when (command) {
            is GestureCommand.Tap -> {
                path.moveTo(command.x.toFloat(), command.y.toFloat())
                70L
            }
            is GestureCommand.Swipe -> {
                path.moveTo(command.x1.toFloat(), command.y1.toFloat())
                path.lineTo(command.x2.toFloat(), command.y2.toFloat())
                command.duration
            }
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, duration)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        gestureRunning = true
        val accepted = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                gestureRunning = false
                runNext()
            }
            override fun onCancelled(gestureDescription: GestureDescription?) {
                gestureRunning = false
                stopQueue()
            }
        }, handler)
        if (!accepted) {
            gestureRunning = false
            stopQueue()
        }
    }

    private fun stopQueue() {
        queue.clear()
        // Android cancels the active gesture when the service is interrupted or the user leaves the game.
        if (!gameIsForeground) gestureRunning = false
    }
}
