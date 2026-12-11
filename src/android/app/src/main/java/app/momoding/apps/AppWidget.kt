package app.momoding.apps

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.RemoteViews
import androidx.core.content.FileProvider
import com.openminis.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * A Momoding App on the home screen as a widget (plan step 3, 调研/M66): a glance without opening it.
 *
 * An app with a `widget.html` has that page as its widget, drawn the widget's size where no one sees
 * it (WidgetShot) — light and dark, the launcher showing the one the phone is in — and drawn again
 * when what the app keeps changes, its files change, the widget is resized, and every half hour
 * (WidgetWork). The pictures stay outside the sandbox; the launcher is granted each one it shows.
 *
 * An app without one says what its widget shows from its own code, `momoding.widget({title, value,
 * lines})`, drawn as a title, one big value and up to three lines in the app's colour.
 *
 * A tap opens the app. Which app a widget shows is chosen when it is added (AppWidgetConfigure), or
 * set when the app's card asks for one.
 */
class AppWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { show(context, manager, it) }
        ids.toList().mapNotNull { appOf(context, it) }.distinctBy { it.name }.filter(WidgetShot::has).forEach { WidgetWork.draw(context, it, now = true) }
        WidgetWork.keepFresh(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        appOf(context, id)?.takeIf(WidgetShot::has)?.let { WidgetWork.draw(context, it, now = true) }
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        val edit = prefs(context).edit()
        ids.forEach { id ->
            edit.remove(KEY + id)
            pictures(context).listFiles { f -> f.name.startsWith("$id-") }?.forEach { it.delete() }
        }
        edit.apply()
    }

    override fun onDisabled(context: Context) = WidgetWork.stop(context)

    override fun onReceive(context: Context, intent: Intent) {
        // the launcher added a widget the app's Momoding asked for: it shows that app
        if (intent.action == ACTION_PINNED) {
            val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            val name = intent.getStringExtra(EXTRA_NAME)
            if (id != AppWidgetManager.INVALID_APPWIDGET_ID && name != null) {
                bind(context, id, name)
                return
            }
        }
        super.onReceive(context, intent)
    }

    companion object {
        private const val PREFS = "momoding"
        private const val KEY = "apps.widget."
        const val ACTION_PINNED = "app.momoding.apps.WIDGET_PINNED"
        const val EXTRA_NAME = "momoding_app"
        /** Past this, a side is drawn at a lower density: the picture stays well inside what a widget may hold. */
        private const val MAX_SIDE = 1200

        private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        private fun appOf(context: Context, id: Int) = prefs(context).getString(KEY + id, null)?.let { MoApps.get(context, it) }

        /** What [app] said to show, kept outside the sandbox. */
        private fun stateFile(app: MoApps.App) = File(app.vault, "${app.name}.widget.json")

        fun state(app: MoApps.App): JSONObject = runCatching { JSONObject(stateFile(app).readText()) }.getOrDefault(JSONObject())

        /** [app] has a widget to show: its page, or what it said to show. */
        fun has(app: MoApps.App): Boolean = WidgetShot.has(app) || state(app).length() > 0

        /** The app's page set what its widget shows (`momoding.widget`): every widget of the app is redrawn. */
        fun set(context: Context, app: MoApps.App, content: JSONObject) {
            stateFile(app).writeText(content.toString())
            refresh(context, app)
        }

        fun bind(context: Context, id: Int, name: String) {
            prefs(context).edit().putString(KEY + id, name).apply()
            show(context, AppWidgetManager.getInstance(context), id)
            MoApps.get(context, name)?.takeIf(WidgetShot::has)?.let { WidgetWork.draw(context, it, now = true) }
        }

        /** What [app] shows changed: its widgets are drawn again. */
        fun refresh(context: Context, app: MoApps.App) {
            val ids = ids(context, app)
            if (ids.isEmpty()) return
            if (WidgetShot.has(app)) WidgetWork.draw(context, app)
            else ids.forEach { show(context, AppWidgetManager.getInstance(context), it) }
        }

        private fun ids(context: Context, app: MoApps.App): List<Int> = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, AppWidget::class.java)).filter { prefs(context).getString(KEY + it, null) == app.name }

        /** The apps whose widgets are their pages, on the home screen now (WidgetWork's half-hourly round). */
        fun drawn(context: Context): List<String> = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, AppWidget::class.java)).toList().mapNotNull { appOf(context, it) }
            .filter(WidgetShot::has).map { it.name }.distinct()

        /** A widget of [app] is on the home screen: the launcher added it and told us ([ACTION_PINNED]). */
        fun added(context: Context, app: MoApps.App): Boolean = ids(context, app).isNotEmpty()

        /** Asks the launcher to add a widget for [app]; it shows its own confirmation (only from the person's tap: [AppHome]). */
        fun requestPin(context: Context, app: MoApps.App): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            if (!manager.isRequestPinAppWidgetSupported) return false
            val callback = PendingIntent.getBroadcast(context, app.name.hashCode(),
                Intent(context, AppWidget::class.java).setAction(ACTION_PINNED).putExtra(EXTRA_NAME, app.name),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            return manager.requestPinAppWidget(ComponentName(context, AppWidget::class.java), null, callback)
        }

        // ── its page, drawn ───────────────────────────────────────────────────

        /** Every widget of [app] drawn from its page, light and dark, and shown (WidgetWork). */
        suspend fun draw(context: Context, app: MoApps.App) {
            if (!WidgetShot.has(app)) return
            val manager = AppWidgetManager.getInstance(context)
            for (id in ids(context, app)) {
                val (w, h, dpi) = canvas(context, manager, id)
                val stamp = System.currentTimeMillis()
                val drawn = listOf("light", "dark").map { theme ->
                    val picture = withContext(Dispatchers.Main) { WidgetShot.draw(context, app, w, h, dpi, dark = theme == "dark") }
                    withContext(Dispatchers.IO) { save(picture, File(pictures(context), "$id-$theme-$stamp.png")) }
                }
                withContext(Dispatchers.IO) {
                    keepOnly(context, id, drawn)
                    show(context, manager, id)
                }
            }
        }

        /** The widget's size in pixels, and the density it is drawn at: as the launcher lays it out now. */
        private fun canvas(context: Context, manager: AppWidgetManager, id: Int): Triple<Int, Int, Int> {
            val o = manager.getAppWidgetOptions(id)
            val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            // in portrait a widget is its narrowest and tallest; in landscape the other way round
            var w = o.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
            var h = o.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
            if (w <= 0 || h <= 0) { w = 170; h = 170 } // the launcher has not said yet: a 2×2
            val dpi = context.resources.displayMetrics.densityDpi
            val scale = minOf(1f, MAX_SIDE / (maxOf(w, h) * dpi / 160f))
            val at = (dpi * scale).toInt()
            return Triple(w * at / 160, h * at / 160, at)
        }

        private fun pictures(context: Context) = File(context.filesDir, "momoding-app-data/widgets").also { it.mkdirs() }

        /** Written whole before it has its name, so the launcher never reads half a picture. */
        private fun save(picture: Bitmap, file: File): File {
            val part = File(file.path + ".part")
            part.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
            part.renameTo(file)
            return file
        }

        /** [id]'s newest pictures; the ones they replace go. */
        private fun keepOnly(context: Context, id: Int, keep: List<File>) {
            pictures(context).listFiles { f -> f.name.startsWith("$id-") && f.name.endsWith(".png") && keep.none { it.name == f.name } }?.forEach { it.delete() }
        }

        /** [id]'s newest picture in [theme], if it has been drawn. */
        private fun picture(context: Context, id: Int, theme: String): File? =
            pictures(context).listFiles { f -> f.name.startsWith("$id-$theme-") && f.name.endsWith(".png") }?.maxByOrNull { it.name }

        /** A picture for the launcher: a new name each time it changes (it does not reload a name it has), granted to it. */
        private fun shared(context: Context, file: File): Uri {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            launchers(context).forEach { context.grantUriPermission(it, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            return uri
        }

        /** Whatever shows widgets: the home screens. */
        private fun launchers(context: Context): List<String> = context.packageManager
            .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
            .map { it.activityInfo.packageName }.distinct()

        // ── on the home screen ────────────────────────────────────────────────

        private fun show(context: Context, manager: AppWidgetManager, id: Int) {
            val app = appOf(context, id)
            val light = app?.takeIf(WidgetShot::has)?.let { picture(context, id, "light") }
            val dark = light?.let { picture(context, id, "dark") }
            val views = if (app != null && light != null && dark != null) {
                // the night layout holds the dark picture's view, the other the light one's: the launcher picks
                RemoteViews(context.packageName, R.layout.momoding_app_widget_picture).apply {
                    setImageViewUri(R.id.mo_widget_light, shared(context, light))
                    setImageViewUri(R.id.mo_widget_dark, shared(context, dark))
                    setOnClickPendingIntent(android.R.id.background, open(context, id, app))
                }
            } else text(context, id, app)
            manager.updateAppWidget(id, views)
        }

        private fun open(context: Context, id: Int, app: MoApps.App): PendingIntent = PendingIntent.getActivity(context, id,
            MoAppActivity.intent(context, app.name), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        /** What the app said to show (`momoding.widget`) — or, for an app whose page is still being drawn, its name. */
        private fun text(context: Context, id: Int, app: MoApps.App?): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.momoding_app_widget)
            if (app == null) {
                views.setTextViewText(R.id.mo_widget_title, context.getString(R.string.mo_app_widget_label))
                views.setTextViewText(R.id.mo_widget_value, "")
                views.setTextViewText(R.id.mo_widget_lines, "")
                return views
            }
            val s = state(app)
            views.setTextViewText(R.id.mo_widget_title, s.optString("title").ifBlank { app.title })
            views.setTextViewText(R.id.mo_widget_value, s.optString("value"))
            val lines = s.optJSONArray("lines")?.let { arr -> (0 until arr.length()).map { arr.optString(it) } }.orEmpty()
            views.setTextViewText(R.id.mo_widget_lines, when {
                WidgetShot.has(app) -> ""
                s.length() == 0 -> context.getString(R.string.mo_app_widget_empty)
                else -> lines.take(3).joinToString("\n")
            })
            val color = runCatching { Color.parseColor(s.optString("color").ifBlank { app.themeColor }) }.getOrNull()
            color?.let {
                // tinted, so the card keeps its rounded corners; older phones get the colour flat
                if (android.os.Build.VERSION.SDK_INT >= 31) views.setColorStateList(R.id.mo_widget_root, "setBackgroundTintList", android.content.res.ColorStateList.valueOf(it))
                else views.setInt(R.id.mo_widget_root, "setBackgroundColor", it)
            }
            views.setOnClickPendingIntent(R.id.mo_widget_root, open(context, id, app))
            return views
        }
    }
}

/** Choosing which app a new widget shows. */
class AppWidgetConfigure : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        val apps = MoApps.list(this).filter { it.index.isFile }
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID || apps.isEmpty()) { finish(); return }
        title = getString(R.string.mo_app_widget_pick)
        setContentView(ListView(this).apply {
            adapter = ArrayAdapter(this@AppWidgetConfigure, android.R.layout.simple_list_item_1, apps.map { it.title })
            setOnItemClickListener { _, _, position, _ ->
                AppWidget.bind(this@AppWidgetConfigure, id, apps[position].name)
                setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                finish()
            }
        })
    }
}
