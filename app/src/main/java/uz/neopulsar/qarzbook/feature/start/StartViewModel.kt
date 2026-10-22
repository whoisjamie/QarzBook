package uz.neopulsar.qarzbook.feature.start

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import uz.neopulsar.qarzbook.data.prefs.PreferencesRepository
import uz.neopulsar.qarzbook.navigation.Destinations
import javax.inject.Inject

/** State of the start screen while it decides where to go. */
sealed interface StartState {
    data object Loading : StartState
    data class Resolved(val destination: String) : StartState
}

@HiltViewModel
class StartViewModel @Inject constructor(
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    val state: StateFlow<StartState> = preferencesRepository.preferences
        .map { preferences ->
            val destination = if (preferences.onboardingComplete) {
                Destinations.HOME
            } else {
                Destinations.ONBOARDING
            }
            StartState.Resolved(destination)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = StartState.Loading,
        )
}
