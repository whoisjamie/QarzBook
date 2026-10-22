package uz.neopulsar.qarzbook.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.neopulsar.qarzbook.data.prefs.PreferencesRepository
import uz.neopulsar.qarzbook.data.prefs.UserPreferences
import uz.neopulsar.qarzbook.data.reminders.ReminderScheduler
import javax.inject.Inject

/**
 * Holds the preferences that the whole app depends on (theme, language, onboarding state).
 *
 * It also keeps the daily reminder in sync with the stored preferences, so the reminder survives
 * a restart of the app and follows a changed reminder time.
 */
@HiltViewModel
class AppViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences(),
        )

    init {
        viewModelScope.launch {
            preferencesRepository.preferences
                .map { Triple(it.remindersEnabled, it.reminderHour, it.reminderMinute) }
                .distinctUntilChanged()
                .collect { (enabled, hour, minute) ->
                    if (enabled) {
                        reminderScheduler.schedule(hour, minute)
                    } else {
                        reminderScheduler.cancel()
                    }
                }
        }
    }
}
