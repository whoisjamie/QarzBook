package uz.neopulsar.qarzbook

import android.app.Application
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import uz.neopulsar.qarzbook.data.prefs.LocaleCache
import uz.neopulsar.qarzbook.data.prefs.PreferencesRepository
import uz.neopulsar.qarzbook.data.reminders.ReminderNotifier
import javax.inject.Inject

@HiltAndroidApp
class QarzBookApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var preferencesRepository: PreferencesRepository

    @Inject
    lateinit var localeCache: LocaleCache

    @Inject
    lateinit var reminderNotifier: ReminderNotifier

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * WorkManager is configured by Hilt so that the reminder worker can use the repositories.
     *
     * The worker factory is only read when WorkManager asks for the configuration, that is long
     * after the injection of this application has finished.
     */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()

        // Keep the synchronous language cache aligned with the persisted preference so the very
        // first activity is started with the correct language.
        applicationScope.launch {
            preferencesRepository.preferences
                .map { it.localeTag }
                .distinctUntilChanged()
                .collect { localeCache.localeTag = it }
        }

        reminderNotifier.ensureChannel()
    }
}
