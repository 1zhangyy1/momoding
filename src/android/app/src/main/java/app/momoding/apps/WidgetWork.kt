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

/**
 * Apps' widgets drawn in the background (AppWidget, WidgetShot). One work per app, the newest
 * replacing the one waiting, so a burst of changes — what it keeps, its files, the widget's size —
 * is one drawing; and every half hour all of them, so what a widget fetches or reads stays current.
 */
class WidgetWork(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val names = inputData.getString(APP)?.let(::listOf) ?: AppWidget.drawn(applicationContext)
        for (app in names.mapNotNull { MoApps.get(applicationContext, it) }) {
            runCatching { AppWidget.draw(applicationContext, app) }
                .onFailure { MoApps.log(app, "ERROR", "its widget could not be drawn: ${it.message}") }
        }
        return Result.success()
    }

    companion object {
        private const val APP = "app"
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

        /** While there are widgets: all of them every half hour. */
        fun keepFresh(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(EVERY, ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<WidgetWork>(30, TimeUnit.MINUTES).build())
        }

        fun stop(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(EVERY)
        }
    }
}
