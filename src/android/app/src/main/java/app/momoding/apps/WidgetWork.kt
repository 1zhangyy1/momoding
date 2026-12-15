package app.momoding.apps

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.CancellationException

/**
 * Apps' widgets drawn in the background (AppWidget, WidgetShot). One work per app, the newest
 * replacing the one waiting, so a burst of changes — what it keeps, its files, the widget's size —
 * is one drawing; and every half hour all of them, so what a widget fetches or reads stays current.
 * The person's taps on a widget wait their turn, one after another, none lost; each is drawn after.
 */
class WidgetWork(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val name = inputData.getString(APP)
        if (name == null) {
            AppWidget.drawn(context).mapNotNull { MoApps.get(context, it) }.forEach { load(context, it) }
            return Result.success()
        }
        val app = MoApps.get(context, name) ?: return Result.success()
        val key = inputData.getString(TAP)
        locks.computeIfAbsent(name) { Mutex() }.withLock {
            if (!AppWidget.added(context, app)) return Result.success()
            try {
                if (key != null || inputData.getBoolean(LOAD, false)) {
                    AppWidget.handle(context, app, inputData.getInt(WIDGET, -1), key,
                        inputData.getBoolean("dark", false), inputData.getLong("version", 0), inputData.getString("text"))
                }
                AppWidget.draw(context, app)
                failureFile(app).delete()
            } catch (failure: Exception) {
                if (failure is CancellationException && failure !is kotlinx.coroutines.TimeoutCancellationException) throw failure
                MoApps.log(app, "ERROR", "widget: ${failure.message}")
                failureFile(app).createNewFile()
                return Result.failure()
            }
        }
        return Result.success()
    }

    companion object {
        private const val APP = "app"
        private const val WIDGET = "widget"
        fun failureFile(app: MoApps.App) = java.io.File(app.vault, "${app.name}.widget-failed")
        private val locks = java.util.concurrent.ConcurrentHashMap<String, Mutex>()
        private const val LOAD = "load"
        private const val TAP = "tap"
        private const val EVERY = "momoding-widgets"
        private const val SOON_MS = 2_000L

        /** [app]'s widgets, drawn again shortly (sooner with [now]). */
        fun draw(context: Context, app: MoApps.App, now: Boolean = false) {
            WorkManager.getInstance(context).enqueueUniqueWork("momoding-widget-${app.name}", ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<WidgetWork>()
                    .setInitialDelay(if (now) 0 else SOON_MS, TimeUnit.MILLISECONDS)
                    .setInputData(workDataOf(APP to app.name))
                    .build())
        }

        fun load(context: Context, app: MoApps.App) {
            WorkManager.getInstance(context).enqueueUniqueWork("momoding-widget-load-${app.name}", ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<WidgetWork>().setInputData(workDataOf(APP to app.name, LOAD to true)).build())
        }

        fun tap(context: Context, app: MoApps.App, id: Int, key: String, dark: Boolean, version: Long, text: String? = null) {
            WorkManager.getInstance(context).enqueueUniqueWork("momoding-widget-tap-${app.name}", ExistingWorkPolicy.APPEND_OR_REPLACE,
                OneTimeWorkRequestBuilder<WidgetWork>()
                    .setExpedited(androidx.work.OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                    .setInputData(workDataOf(APP to app.name, WIDGET to id, TAP to key, "dark" to dark, "version" to version, "text" to text))
                    .build())
        }

        /** While there are widgets: all of them every half hour. */
        fun keepFresh(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(EVERY, ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<WidgetWork>(30, TimeUnit.MINUTES).setInitialDelay(30, TimeUnit.MINUTES).build())
        }

        fun stop(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(EVERY)
        }
    }
}
