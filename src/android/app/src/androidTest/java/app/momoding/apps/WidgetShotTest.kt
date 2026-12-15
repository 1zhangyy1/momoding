package app.momoding.apps

import android.appwidget.AppWidgetHostView
import android.widget.ListView
import android.widget.RemoteViews
import androidx.test.platform.app.InstrumentationRegistry
import com.openminis.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class WidgetShotTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun widgetLifecycle() = runBlocking {
        val name = "widget-test-" + System.nanoTime().toString(36)
        val app = MoApps.create(context, name, "Widget fixture", "")
        try {
            File(app.dir, WidgetShot.PAGE).writeText("""
                <!doctype html><html><head><meta name="viewport" content="width=device-width"></head>
                <body style="background:#aad"><main></main>
                <div data-widget-list style="height:40px"><div>One</div><div>Two</div></div>
                <time datetime="2026-12-10T00:00:00Z" data-widget-timer="up">10:00</time>
                <script>
                const store = momoding.store
                store.set('unexpected', true)
                momoding.on('refresh', async () => {
                    await new Promise(resolve => setTimeout(resolve, 400))
                    store.set('loads', (store.get('loads') || 0) + 1)
                })
                const root = document.querySelector('main')
                if (matchMedia('(prefers-color-scheme: dark)').matches) root.style.paddingTop = '40px'
                for (const id of store.get('items') || [7,8]) {
                    const button = document.createElement('button')
                    button.textContent = 'Item ' + id
                    button.dataset.widgetKey = 'select-' + id
                    button.onclick = () => store.set('selected', id)
                    root.appendChild(button)
                }
                const field = document.createElement('input')
                field.id = 'question'
                field.onchange = () => store.set('question', field.value)
                root.appendChild(field)
                </script></body></html>
            """.trimIndent())
            var requests = 0
            val updating = WidgetState(context, app, refreshing = true)
            repeat(2) {
                updating.legacyRead("example") {
                    requests++
                    org.json.JSONObject().put("status", 200).put("text", "saved")
                }
            }
            updating.saveReads()
            assertEquals(1, requests)
            assertEquals("saved", WidgetState(context, app).legacyRead("example") { error("network") }.getString("text"))
            withContext(Dispatchers.Main) {
                WidgetShot.sheet(context, app)
                assertTrue(WidgetShot.preview(app, true).length() > 0)
                assertEquals(0, MoApps.data(context, app).length())
                WidgetShot.handle(context, app, 400, 300, 160, false, null)
                val state = WidgetState(context, app)
                val light = WidgetShot.draw(context, app, 400, 300, 160, false, state)
                val dark = WidgetShot.draw(context, app, 400, 300, 160, true, state)
                if (android.os.Build.VERSION.SDK_INT >= 31) {
                    val desktop = WidgetShot.draw(context, app, 400, 300, 160, false, state, desktop = true)
                    assertEquals(2, desktop.taps.getJSONObject(0).getJSONArray("rows").length())
                    assertTrue(desktop.taps.getJSONObject(1).has("at"))
                    val host = AppWidgetHostView(context)
                    val views = RemoteViews(context.packageName, R.layout.momoding_app_widget_picture)
                    val group = if (context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK == android.content.res.Configuration.UI_MODE_NIGHT_YES) R.id.mo_widget_dark_taps else R.id.mo_widget_taps
                    repeat(2) { index -> views.addView(group, WidgetLive.view(context, desktop.taps.getJSONObject(index))) }
                    val layout = views.apply(context, host)
                    assertEquals(2, layout.findViewById<ListView>(R.id.mo_live_list).adapter.count)
                    assertTrue(layout.findViewById<android.widget.Chronometer>(R.id.mo_live_timer).text.isNotEmpty())
                }
                val key = light.taps.getJSONObject(0).getString("key")
                assertEquals("select-7", key)
                assertTrue(dark.taps.getJSONObject(0).getInt("y") > light.taps.getJSONObject(0).getInt("y"))
                MoApps.dataPut(context, app, "items", "[8,7]")
                WidgetShot.handle(context, app, 400, 300, 160, true, key)
                assertEquals(7, MoApps.data(context, app).getInt("selected"))
                MoApps.dataPut(context, app, "items", "[8]")
                MoApps.dataPut(context, app, "selected", null)
                WidgetShot.handle(context, app, 400, 300, 160, false, key)
                val answer = "O'Reilly 的订单"
                WidgetShot.handle(context, app, 400, 300, 160, false, "question", answer)
                val data = MoApps.data(context, app)
                assertEquals(answer, data.getString("question"))
                assertFalse(data.has("unexpected"))
                assertFalse(data.has("selected"))
                assertEquals(1, data.getInt("loads"))
            }
        } finally {
            MoApps.removeData(app)
            app.dir.deleteRecursively()
        }
    }
}
