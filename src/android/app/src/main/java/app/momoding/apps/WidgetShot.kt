package app.momoding.apps

import android.app.Presentation
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.media.ImageReader
import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import kotlin.coroutines.resume

/**
 * An app's widget as the person will see it: its `widget.html`, drawn the widget's size where no one
 * sees it, the way AppStage holds the app — a private display that size, which needs no permission.
 * Once the page has settled (loaded, its momoding calls answered, its fonts in) and that is on the
 * display, the frame is copied. Light and dark are drawn apart: the launcher shows the one the phone
 * is in. The page is the app's own code, with what the app was already allowed and nothing asked.
 */
internal object WidgetShot {
    const val PAGE = "widget.html"
    private const val SETTLE_MS = 8_000L
    private const val LIGHT = Color.WHITE
    private val DARK = Color.rgb(0x1C, 0x1C, 0x1E)

    fun has(app: MoApps.App) = File(app.dir, PAGE).isFile

    /** [app]'s widget, [width]×[height] px at [dpi]. Main thread. */
    suspend fun draw(context: Context, app: MoApps.App, width: Int, height: Int, dpi: Int, dark: Boolean): Bitmap {
        val night = Configuration(context.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        }
        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        val display = context.getSystemService(DisplayManager::class.java)
            .createVirtualDisplay("momoding-widget-${app.name}", width, height, dpi, reader.surface, 0)
        // the page's prefers-color-scheme follows the theme it is shown in
        val shown = Presentation(context.createConfigurationContext(night), display.display,
            if (dark) android.R.style.Theme_Material_NoActionBar else android.R.style.Theme_Material_Light_NoActionBar)
        val (web, bridge) = AppPage.unattended(shown.context, app, AppBridge.Mode.WIDGET)
        try {
            web.setBackgroundColor(if (dark) DARK else LIGHT)
            shown.setContentView(web)
            shown.show()
            web.loadUrl(MoAppActivity.ORIGIN + PAGE)
            settled(web)
            val picture = copied(web, shown)
            if (!blank(picture)) return picture
            delay(500) // drawn too early: once more
            return copied(web, shown)
        } finally {
            bridge.close()
            runCatching { shown.dismiss() }
            web.destroy()
            display.release()
            reader.close()
        }
    }

    /** Until the page has been settled a moment (or [SETTLE_MS] passed: then as it is). */
    private suspend fun settled(web: WebView) = withTimeoutOrNull(SETTLE_MS) {
        var quiet = 0
        while (quiet < 3) {
            delay(100)
            quiet = if (idle(web)) quiet + 1 else 0
        }
    }

    private suspend fun idle(web: WebView): Boolean = suspendCancellableCoroutine { c ->
        web.evaluateJavascript("!!(window.__momodingIdle && window.__momodingIdle())") { c.resume(it == "true") }
    }

    /** What the page holds now, once it is on the display. */
    private suspend fun copied(web: WebView, shown: Presentation): Bitmap {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.VISUAL_STATE_CALLBACK)) withTimeoutOrNull(2_000) {
            suspendCancellableCoroutine { c -> WebViewCompat.postVisualStateCallback(web, 0) { c.resume(Unit) } }
        }
        delay(50) // the frame after it
        return AppScreen.copy(shown.window!!)
    }

    /** One colour all over: nothing drawn yet. */
    private fun blank(b: Bitmap): Boolean {
        val first = b.getPixel(0, 0)
        for (i in 1..7) for (j in 1..7) if (b.getPixel(b.width * i / 8, b.height * j / 8) != first) return false
        return true
    }
}
