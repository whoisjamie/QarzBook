package uz.neopulsar.qarzbook.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import uz.neopulsar.qarzbook.data.prefs.UserPreferences
import kotlinx.coroutines.launch
import uz.neopulsar.qarzbook.data.prefs.PreferencesRepository
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.ThemeMode
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    val preferences = preferencesRepository.preferences.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    /**
     * Language chosen during the onboarding.
     *
     * It is applied when the onboarding is completed – the activity is recreated afterwards so the
     * new language is used everywhere.
     */
    private val _selectedLocale = MutableStateFlow<String?>(null)
    val selectedLocale: StateFlow<String?> = _selectedLocale.asStateFlow()

    fun selectLocale(localeTag: String) {
        _selectedLocale.value = localeTag
    }

    fun selectCurrency(currency: Currency) {
        viewModelScope.launch { preferencesRepository.setDefaultCurrency(currency) }
    }

    fun selectTheme(themeMode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(themeMode) }
    }

    /** Stores the language, marks the onboarding as done and reports back to the caller. */
    fun complete(onFinished: (languageChanged: Boolean) -> Unit) {
        viewModelScope.launch {
            val locale = _selectedLocale.value
            if (locale != null) {
                preferencesRepository.setLocale(locale)
            }
            preferencesRepository.setOnboardingComplete(true)
            onFinished(locale != null)
        }
    }
}
