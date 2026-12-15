package app.momoding.apps

import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

class WidgetSyncTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun openPageFollowsWidget() = runBlocking {
        val app = MoApps.create(context, "sync-" + System.nanoTime().toString(36), "Sync fixture")
        try {
            app.index.writeText("""
                <!doctype html><html><head></head><body><input id="draft"><script>
                let updates = 0
                function read() { window.count = momoding.store.get('count') || 0 }
                read()
                </script></body></html>
            """.trimIndent())
            File(app.dir, WidgetShot.PAGE).writeText("""
                <!doctype html><html><head></head><body><script>
                momoding.on('refresh', () => {
                  const store = momoding.store
                  store.set('count', (store.get('count') || 0) + 1)
                  store.set('other', store.get('count'))
                })
                </script></body></html>
            """.trimIndent())
            suspend fun update() = withContext(Dispatchers.Main) {
                WidgetShot.handle(context, app, 400, 300, 160, false, null)
            }
            ActivityScenario.launch<MoAppActivity>(MoAppActivity.intent(context, app.name)).use { screen ->
                fun js(script: String): String {
                    val result = CompletableFuture<String>()
                    screen.onActivity { it.page()!!.evaluateJavascript(script) { value -> result.complete(value) } }
                    return result.get(5, TimeUnit.SECONDS)
                }
                suspend fun expect(value: Int) = withTimeout(5000) {
                    while (js("window.count") != value.toString()) delay(50)
                }
                expect(0)
                screen.moveToState(Lifecycle.State.CREATED)
                update()
                update()
                screen.moveToState(Lifecycle.State.RESUMED)
                expect(2)
                js("draft.value = 'hello'; draft.dispatchEvent(new Event('input'))")
                update()
                assertEquals("\"hello\"", js("draft.value"))
                js("draft.value = ''; draft.dispatchEvent(new Event('input'))")
                expect(3)
                js("momoding.on('storechange', () => { updates++; read() }); draft.value = 'keep'")
                update()
                expect(4)
                assertEquals("1", js("updates"))
                assertEquals("\"keep\"", js("draft.value"))
                screen.moveToState(Lifecycle.State.CREATED)
                update()
                update()
                screen.moveToState(Lifecycle.State.RESUMED)
                expect(6)
                assertEquals("2", js("updates"))
                assertEquals("\"keep\"", js("draft.value"))
                assertEquals(false, MoApps.dataPut(context, app, "count", "6"))
                assertEquals(true, MoApps.dataPut(context, app, "count", null))
                assertEquals(false, MoApps.dataPut(context, app, "count", null))
            }
        } finally {
            MoApps.remove(app)
        }
    }
}
