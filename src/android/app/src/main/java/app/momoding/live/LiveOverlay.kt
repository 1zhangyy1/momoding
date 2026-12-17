// Adapted from fundotinc/joyride 690d633 (MIT, see assets/skydive/LICENSE.txt).
package app.momoding.live

import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.view.WindowManager.LayoutParams.*
import android.widget.*
import com.openminis.app.R
import com.openminis.app.accessibility.MinisAccessibilityService
import org.json.JSONObject
import kotlin.math.roundToInt

/** The cursor, ink and messages never intercept user touches. */
internal class LiveOverlay(private val ax: MinisAccessibilityService, announcementMs: Long, stop: () -> Unit) : AutoCloseable {
    private val wm = ax.getSystemService(WindowManager::class.java)!!
    private fun dp(v: Int) = (v * ax.resources.displayMetrics.density).roundToInt()
    private fun layout(w: Int, h: Int, flags: Int) = WindowManager.LayoutParams(w, h, TYPE_ACCESSIBILITY_OVERLAY,
        FLAG_NOT_FOCUSABLE or FLAG_LAYOUT_IN_SCREEN or flags, PixelFormat.TRANSLUCENT).apply {
        gravity = Gravity.TOP or Gravity.START
        setFitInsetsTypes(0)
        layoutInDisplayCutoutMode = LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    }
    private val topInset = wm.maximumWindowMetrics.windowInsets.getInsetsIgnoringVisibility(
        WindowInsets.Type.statusBars() or WindowInsets.Type.displayCutout()).top
    private val banner = SkydiveAnnouncement(ax, announcementMs)
    private val ink = SkydiveInk(ax)
    private val pointer = SkydivePointer(ax)
    private val layer = FrameLayout(ax).apply {
        clipChildren = false
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        addView(ink, MATCH_PARENT, MATCH_PARENT)
        addView(pointer, MATCH_PARENT, MATCH_PARENT)
        addView(banner, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL)
            .apply { setMargins(dp(16), topInset + dp(60), dp(16), dp(48)) })
    }
    // Keep a local Stop button in its own touchable window, outside the remote layer.
    private val stopButton = TextView(ax).apply {
        setText(R.string.mo_live_end)
        setTextColor(Color.WHITE)
        textSize = 14f
        typeface = SkydiveBubble.typeface
        compoundDrawablePadding = dp(8)
        val square = GradientDrawable().apply {
            cornerRadius = dp(3).toFloat()
            setColor(app.momoding.ui.Tones.LIME_ARGB)
            setBounds(0, 0, dp(11), dp(11))
        }
        setCompoundDrawablesRelative(square, null, null, null)
        gravity = Gravity.CENTER
        setPadding(dp(16), 0, dp(16), 0)
        background = GradientDrawable().apply {
            cornerRadius = dp(24).toFloat()
            setColor(0xf5182519.toInt())
            setStroke(dp(1), 0x33c8edb6)
        }
        setOnClickListener { stop() }
    }

    fun show() {
        pointer.connecting()
        wm.addView(layer, layout(MATCH_PARENT, MATCH_PARENT, FLAG_NOT_TOUCHABLE or FLAG_KEEP_SCREEN_ON))
        wm.addView(stopButton, layout(WRAP_CONTENT, dp(48), 0).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = topInset + dp(4)
        })
    }

    fun connected() = pointer.greet()

    fun dismissGreeting() = pointer.dismissGreeting()

    fun announce(value: String) = banner.show(value).also { if (it) pointer.dismissGreeting() }

    fun draw(params: JSONObject, width: Int, height: Int): Boolean {
        if (!layer.isAttachedToWindow) return false
        if (params.optBoolean("clear")) {
            ink.clear()
            return true
        }
        return ink.add(params, width, height).also { if (it) pointer.dismissGreeting() }
    }

    fun point(x: Float, y: Float, press: Boolean, travelMs: Long = 100) {
        val pos = IntArray(2)
        stopButton.getLocationOnScreen(pos)
        if (x.toInt() in pos[0] until pos[0] + stopButton.width &&
            y.toInt() in pos[1] until pos[1] + stopButton.height) {
            val params = stopButton.layoutParams as WindowManager.LayoutParams
            val atTop = params.gravity and Gravity.VERTICAL_GRAVITY_MASK == Gravity.TOP
            params.gravity = Gravity.CENTER_HORIZONTAL or if (atTop) Gravity.BOTTOM else Gravity.TOP
            params.y = if (atTop) dp(56) else topInset + dp(4)
            wm.updateViewLayout(stopButton, params)
        }
        pointer.point(x, y, press, travelMs)
    }

    fun targetChanged(available: Boolean) {
        ink.clear()
        pointer.targetChanged(available)
        banner.dismiss()
    }

    override fun close() {
        if (stopButton.parent != null) wm.removeViewImmediate(stopButton)
        targetChanged(false)
        if (layer.parent != null) wm.removeViewImmediate(layer)
    }
}
