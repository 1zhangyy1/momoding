// Adapted from fundotinc/joyride 690d633 (MIT, see assets/skydive/LICENSE.txt).
package app.momoding.live

import android.app.KeyguardManager
import android.graphics.Rect
import android.os.Bundle
import android.os.PowerManager
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import app.momoding.guard.TapWords
import com.openminis.app.accessibility.MinisAccessibilityService
import org.json.JSONObject

/** Only the foreground application. Never grant control of Android prompts or our own controls. */
internal data class LiveTarget(val id: Int, val app: String, val bounds: Rect, val keyboard: Int?, val editor: AccessibilityNodeInfo?) {
    companion object {
        fun current(ax: MinisAccessibilityService): LiveTarget? {
            if (MinisAccessibilityService.getInstance() !== ax ||
                ax.getSystemService(KeyguardManager::class.java)!!.isKeyguardLocked ||
                !ax.getSystemService(PowerManager::class.java)!!.isInteractive) return null
            val windows = ax.windows
            val w = windows.firstOrNull { it.isFocused } ?: return null
            if (w.displayId != 0 || w.type != AccessibilityWindowInfo.TYPE_APPLICATION) return null
            val root = w.root ?: return null
            val pkg = root.packageName?.toString() ?: return null
            if (pkg == ax.packageName || pkg in blocked) return null
            val field = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            if (field?.sensitive() == true) return null
            return LiveTarget(w.id, pkg, Rect().also(w::getBoundsInScreen), windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }?.id, field)
        }

        private val blocked = setOf("com.android.systemui", "com.android.settings",
            "com.android.permissioncontroller", "com.google.android.permissioncontroller",
            "com.android.packageinstaller", "com.google.android.packageinstaller")

        private fun AccessibilityNodeInfo.sensitive() = isPassword ||
            (inputType and 0xfff) in listOf(0x81, 0x91, 0xe1, 0x12) ||
            TapWords.looksSecret(listOfNotNull(hintText, contentDescription, viewIdResourceName).joinToString(" "))
    }

    /** Edit the verified selection once, without silently overwriting the clipboard. */
    fun edit(params: JSONObject, text: String?): Boolean {
        val node = editor ?: return false
        if (!node.refresh() || node.windowId != id || !node.isEnabled || !node.isFocused ||
            !node.isEditable || node.sensitive()) return false
        val existing = if (node.isShowingHintText) "" else node.text?.toString().orEmpty()
        val start = minOf(node.textSelectionStart, node.textSelectionEnd)
        val end = maxOf(node.textSelectionStart, node.textSelectionEnd)
        if (params.optBoolean("require_selection")) {
            if (params.optBoolean("after_delete")) {
                if (existing.isNotEmpty()) return false
            } else if (existing.isEmpty() || start != 0 || end != existing.length) return false
        }
        if (text == null) {
            return when (params.getString("key").lowercase()) {
                "delete", "backspace" -> {
                    if (start < 0 || end > existing.length) return false
                    var left = start
                    var right = end
                    if (start == end) {
                        if (params.getString("key").equals("backspace", true) && start > 0)
                            left = existing.offsetByCodePoints(start, -1)
                        else if (params.getString("key").equals("delete", true) && end < existing.length)
                            right = existing.offsetByCodePoints(end, 1)
                        else return false
                    }
                    replace(node, existing, left, right, "")
                }
                "ctrl+a" -> node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, Bundle().apply {
                    putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, 0)
                    putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, existing.length)
                })
                "enter", "return" -> !TapWords.entersSend(app, node.hintText?.toString()) &&
                    node.actionList.any { it.id == android.R.id.accessibilityActionImeEnter &&
                        it.label?.toString()?.lowercase() in setOf("search", "搜索", "搜尋") } &&
                    node.performAction(android.R.id.accessibilityActionImeEnter)
                else -> false
            }
        }
        if (text.isEmpty() || text.length > 8192 || start < 0 || end > existing.length) return false
        return replace(node, existing, start, end, text)
    }

    private fun replace(node: AccessibilityNodeInfo, existing: String, start: Int, end: Int, text: String): Boolean {
        val result = existing.replaceRange(start, end, text)
        val ok = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, result)
        })
        if (ok && end < existing.length) node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, Bundle().apply {
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, start + text.length)
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, start + text.length)
        })
        return ok
    }
}
