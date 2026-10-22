package uz.neopulsar.qarzbook.feature.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import uz.neopulsar.qarzbook.domain.model.ActivityEvent
import uz.neopulsar.qarzbook.domain.repository.ActivityRepository
import javax.inject.Inject

data class ActivityUiState(
    val isLoading: Boolean = true,
    val events: List<ActivityEvent> = emptyList(),
)

@HiltViewModel
class ActivityViewModel @Inject constructor(
    activityRepository: ActivityRepository,
) : ViewModel() {

    val state: StateFlow<ActivityUiState> = activityRepository.observeActivity()
        .map { events -> ActivityUiState(isLoading = false, events = events) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ActivityUiState(),
        )
}
