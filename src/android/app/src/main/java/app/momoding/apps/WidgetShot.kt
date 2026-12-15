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
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.coroutines.resume

/**
 * An app's widget as the person will see it: its `widget.html`, drawn the widget's size where no one
 * sees it, the way AppStage holds the app — a private display that size, which needs no permission.
 * Once the page has settled (loaded, its momoding calls answered, its fonts in) and that is on the
 * display, the frame is copied, with where on it the person can tap. Light and dark are drawn apart:
 * the launcher shows the one the phone is in. A tap on the widget is the same page tapped where no
 * one sees it. The page is the app's own code, with what the app was already allowed and nothing asked.
 */
internal object WidgetShot {
    // One notification per widget action, after all its writes, even if a later step failed.
    val changes = MutableSharedFlow<String>()
    const val PAGE = "widget.html"
    private const val SETTLE_MS = 8_000L
    /** Past this, a side is drawn at a lower density: the picture stays well inside what a widget may hold. */
    private const val MAX_SIDE = 1200
    /** The usual widget sizes in dp, as on a phone's home screen: small (2×2), medium (4×2), large (4×4). */
    private val USUAL = listOf(170 to 170, 360 to 170, 360 to 380)
    private const val LIGHT = Color.WHITE
    private val DARK = Color.rgb(0x1C, 0x1C, 0x1E)

    fun has(app: MoApps.App) = File(app.dir, PAGE).isFile

    /** A widget [w]×[h] dp as drawn on this phone: its size in pixels, and the density it is drawn at. */
    fun pixels(context: Context, w: Int, h: Int): Triple<Int, Int, Int> {
        val dpi = context.resources.displayMetrics.densityDpi
        val at = (dpi * minOf(1f, MAX_SIDE / (maxOf(w, h) * dpi / 160f))).toInt()
        return Triple(w * at / 160, h * at / 160, at)
    }

    /** [app]'s widget in the [USUAL] sizes, left to right, light above dark, with the home screen's corners: for its Momoding to look at. Main thread. */
    suspend fun sheet(context: Context, app: MoApps.App): Bitmap {
        val state = WidgetState(context, app)
        val gap = 48
        val drawn = listOf(false, true).map { dark ->
            USUAL.map { (width, height) ->
                val (pixelsWide, pixelsHigh, dpi) = pixels(context, width, height)
                val shot = draw(context, app, pixelsWide, pixelsHigh, dpi, dark, state)
                if (width == 360 && height == 170) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    savePreview(app, dark, shot.picture)
                }
                shot.picture
            }
        }
        val width = drawn[0].sumOf { it.width } + gap * (USUAL.size + 1)
        val height = drawn.sumOf { row -> row.maxOf { it.height } } + gap * 3
        val sheet = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(sheet).apply { drawColor(Color.rgb(0x8E, 0x8E, 0x93)) }
        val radius = 22 * context.resources.displayMetrics.density
        var y = gap.toFloat()
        for (row in drawn) {
            var x = gap.toFloat()
            for (b in row) {
                canvas.save()
                canvas.clipPath(android.graphics.Path().apply { addRoundRect(x, y, x + b.width, y + b.height, radius, radius, android.graphics.Path.Direction.CW) })
                canvas.drawBitmap(b, x, y, null)
                canvas.restore()
                x += b.width + gap
            }
            y += row.maxOf { it.height } + gap
        }
        return sheet
    }

    fun preview(app: MoApps.App, dark: Boolean) = File(app.vault, "${app.name}.widget-${if (dark) "dark" else "light"}.png")

    private fun savePreview(app: MoApps.App, dark: Boolean, picture: Bitmap) {
        val target = preview(app, dark)
        val temp = File(target.path + ".tmp")
        temp.outputStream().use { check(picture.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        check(temp.renameTo(target))
    }

    class Shot(val picture: Bitmap, val taps: JSONArray)

    private val targets = """
        (() => {
          const elements = Array.from(document.querySelectorAll('a[href],button,input,label,summary,[onclick],[role=button],[data-widget-key]'))
          const entries = elements.map(element => {
            const rect = element.getBoundingClientRect()
            const label = element.getAttribute('aria-label') || element.innerText || element.placeholder || element.title || ''
            const href = element.tagName === 'A' ? element.getAttribute('href') : null
            const key = element.dataset.widgetKey || element.id || (href ? 'link:' + href : elements.length === 1 && label ? 'only:' + label : '')
            const left = Math.max(0, rect.left), top = Math.max(0, rect.top)
            const width = Math.min(innerWidth, rect.right) - left, height = Math.min(innerHeight, rect.bottom) - top
            if (!key || key.length > 200 || element.disabled || width <= 0 || height <= 0 ||
                !element.contains(document.elementFromPoint(left + width/2, top + height/2))) return null
            const input = element.matches('input') && ['text', 'search'].includes(element.type)
            return {element, key, input, label:label.slice(0,100), href, x:left, y:top, w:width, h:height}
          }).filter(Boolean)
          return entries.filter(entry => entries.filter(other => other.key === entry.key).length === 1)
        })()
    """.trimIndent()

    private const val MAX_TAPS = 12

    /** [app]'s widget, [width]×[height] px at [dpi], and what on it can be tapped. Main thread. */
    suspend fun draw(context: Context, app: MoApps.App, width: Int, height: Int, dpi: Int, dark: Boolean, state: WidgetState, desktop: Boolean = false): Shot =
        staged(context, app, width, height, dpi, dark, state) { web, shown, _ ->
            settled(web)
            val layers = if (desktop && android.os.Build.VERSION.SDK_INT >= 31)
                JSONArray(evaluate(web, WidgetLive.extract)) else JSONArray()
            var picture = copied(web, shown)
            if (layers.length() == 0 && blank(picture)) {
                delay(500) // drawn too early: once more
                picture = copied(web, shown)
            }
            check(layers.length() > 0 || !blank(picture)) { "Widget rendered a blank page" }
            val result = evaluate(web, "($targets).slice(0, $MAX_TAPS).map(({element,...target}) => target)")
            val taps = JSONArray(result)
            for (index in 0 until taps.length()) layers.put(taps.getJSONObject(index))
            Shot(picture, layers)
        }

    suspend fun handle(context: Context, app: MoApps.App, width: Int, height: Int, dpi: Int, dark: Boolean, key: String?, text: String? = null) {
        val state = WidgetState(context, app, refreshing = key == null)
        staged(context, app, width, height, dpi, dark, state) { web, _, bridge ->
            settled(web)
            bridge.handlingWidgetEvent = true
            if (key == null) {
                evaluate(web, "void window.__momodingRefresh()")
            } else {
                val target = "($targets).find(target => target.key === ${JSONObject.quote(key)})"
                if (text == null) evaluate(web, "$target?.element.click()")
                else evaluate(web, """
                    (() => {
                        const field = $target
                        if (!field?.input) return
                        field.element.value = ${JSONObject.quote(text)}
                        for (const type of ['input','change']) field.element.dispatchEvent(new Event(type, {bubbles:true}))
                    })()
                """.trimIndent())
            }
            settled(web, 45_000)
        }
        state.saveReads()
    }

    private suspend fun evaluate(web: WebView, script: String): String =
        suspendCancellableCoroutine { continuation -> web.evaluateJavascript(script) { continuation.resume(it ?: "null") } }

    /** [app]'s widget page on a display of its own [width]×[height] px, for [block]; then all of it goes. */
    private suspend fun <T> staged(context: Context, app: MoApps.App, width: Int, height: Int, dpi: Int, dark: Boolean, state: WidgetState,
                                   block: suspend (WebView, Presentation, AppBridge) -> T): T {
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
        val (web, bridge) = AppPage.unattended(shown.context, app, AppBridge.Mode.WIDGET, state)
        try {
            web.setBackgroundColor(if (dark) DARK else LIGHT)
            shown.setContentView(web)
            shown.show()
            web.loadUrl(MoAppActivity.ORIGIN + PAGE)
            return block(web, shown, bridge)
        } finally {
            bridge.close()
            runCatching { shown.dismiss() }
            web.destroy()
            display.release()
            reader.close()
            if (state.changed) withContext(NonCancellable) { changes.emit(app.name) }
        }
    }

    private suspend fun settled(web: WebView, timeout: Long = SETTLE_MS) = kotlinx.coroutines.withTimeout(timeout) {
        var quiet = 0
        while (quiet < 3) {
            delay(100)
            quiet = if (idle(web)) quiet + 1 else 0
        }
        val error = evaluate(web, "window.__momodingPageError || null")
        check(error == "null") { error.take(400) }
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
    private fun blank(picture: Bitmap): Boolean {
        val first = picture.getPixel(0, 0)
        val row = IntArray(picture.width)
        for (top in 0 until picture.height step 4) {
            picture.getPixels(row, 0, row.size, 0, top, row.size, 1)
            if (row.any { it != first }) return false
        }
        return true
    }
}
