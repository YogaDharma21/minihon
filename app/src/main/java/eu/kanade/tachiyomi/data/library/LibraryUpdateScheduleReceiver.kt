package eu.kanade.tachiyomi.data.library

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.WorkManager
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.util.system.isRunning
import eu.kanade.tachiyomi.util.system.workManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import mihon.core.metro.AppCoroutineScope
import tachiyomi.domain.library.service.LibraryPreferences

class LibraryUpdateScheduleReceiver : BroadcastReceiver() {

    @Inject private lateinit var libraryPreferences: LibraryPreferences

    @Inject @AppCoroutineScope
    private lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in SUPPORTED_ACTIONS) return

        context.appGraph.inject(this)

        val pendingResult = goAsync()
        scope.launch(Dispatchers.IO) {
            try {
                rescheduleIfPinnedAndIdle(
                    workManager = context.workManager,
                    interval = libraryPreferences.autoUpdateInterval.get(),
                    timeMinutes = libraryPreferences.autoUpdateTimeMinutes.get(),
                    onReschedule = { LibraryUpdateWorker.setupTask(context) },
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        internal val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
        )

        internal suspend fun rescheduleIfPinnedAndIdle(
            workManager: WorkManager,
            interval: Int,
            timeMinutes: Int,
            onReschedule: () -> Unit,
        ) {
            if (interval > 0 && timeMinutes >= 0 && !workManager.isRunning(LibraryUpdateWorker.WORK_NAME_AUTO)) {
                onReschedule()
            }
        }
    }
}
