package uz.neopulsar.qarzbook.feature.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.data.export.ImportMode
import uz.neopulsar.qarzbook.data.export.LedgerExportService
import uz.neopulsar.qarzbook.data.prefs.PreferencesRepository
import uz.neopulsar.qarzbook.data.prefs.UserPreferences
import uz.neopulsar.qarzbook.data.reminders.ReminderScheduler
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.ThemeMode
import uz.neopulsar.qarzbook.ui.UiText
import javax.inject.Inject

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val isBusy: Boolean = false,
    /** One time message that is shown to the user, cleared by [onMessageShown]. */
    val message: UiText? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val reminderScheduler: ReminderScheduler,
    private val exportService: LedgerExportService,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())

    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { preferences ->
                _state.update { it.copy(preferences = preferences) }
            }
        }
    }

    /**
     * Stores the language and calls [onApplied] afterwards.
     *
     * The callback runs only when the preference is written, because the screen has to recreate
     * the activity to apply the new language.
     */
    fun setLanguage(localeTag: String, onApplied: () -> Unit = {}) {
        viewModelScope.launch {
            preferencesRepository.setLocale(localeTag)
            onApplied()
        }
    }

    fun setTheme(themeMode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(themeMode) }
    }

    fun setDefaultCurrency(currency: Currency) {
        viewModelScope.launch { preferencesRepository.setDefaultCurrency(currency) }
    }

    /** Enables or disables the reminders and (re)schedules the daily reminder worker. */
    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setRemindersEnabled(enabled)
            if (enabled) {
                val preferences = preferencesRepository.preferences.first()
                reminderScheduler.schedule(
                    preferences.reminderHour,
                    preferences.reminderMinute,
                )
            } else {
                reminderScheduler.cancel()
            }
        }
    }

    /** Changes the time of the daily reminder and reschedules it. */
    fun setReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesRepository.setReminderTime(hour, minute)
            if (preferencesRepository.preferences.first().remindersEnabled) {
                reminderScheduler.schedule(hour, minute)
            }
        }
    }

    fun setDueSoonDays(days: Int) {
        viewModelScope.launch { preferencesRepository.setDueSoonDays(days) }
    }

    /** Exports the ledger as a CSV table into the document the user picked. */
    fun exportCsv(uri: Uri) {
        if (_state.value.isBusy) return
        _state.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            runCatching { exportService.exportCsv(uri) }
                .onSuccess {
                    _state.update {
                        it.copy(
                            isBusy = false,
                            message = UiText.Resource(R.string.export_csv_success),
                        )
                    }
                }
                .onFailure {
                    _state.update {
                        it.copy(
                            isBusy = false,
                            message = UiText.Resource(R.string.error_export_failed),
                        )
                    }
                }
        }
    }

    /** Writes a full backup into the document the user picked. */
    fun exportBackup(uri: Uri) {
        if (_state.value.isBusy) return
        _state.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            runCatching { exportService.exportBackup(uri) }
                .onSuccess {
                    _state.update {
                        it.copy(
                            isBusy = false,
                            message = UiText.Resource(R.string.export_backup_success),
                        )
                    }
                }
                .onFailure {
                    _state.update {
                        it.copy(
                            isBusy = false,
                            message = UiText.Resource(R.string.error_export_failed),
                        )
                    }
                }
        }
    }

    /** Imports a backup that the user picked. */
    fun importBackup(uri: Uri, mode: ImportMode) {
        if (_state.value.isBusy) return
        _state.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            runCatching { exportService.importBackup(uri, mode) }
                .onSuccess { summary ->
                    _state.update {
                        it.copy(
                            isBusy = false,
                            message = UiText.Resource(
                                R.string.import_backup_success,
                                listOf(summary.people, summary.debts, summary.repayments),
                            ),
                        )
                    }
                }
                .onFailure {
                    _state.update {
                        it.copy(
                            isBusy = false,
                            message = UiText.Resource(R.string.error_import_failed),
                        )
                    }
                }
        }
    }

    fun onMessageShown() {
        _state.update { it.copy(message = null) }
    }
}
