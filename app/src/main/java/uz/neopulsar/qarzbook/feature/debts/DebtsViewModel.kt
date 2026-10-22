package uz.neopulsar.qarzbook.feature.debts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import uz.neopulsar.qarzbook.data.prefs.PreferencesRepository
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import uz.neopulsar.qarzbook.domain.repository.DebtRepository
import uz.neopulsar.qarzbook.domain.repository.PersonRepository
import uz.neopulsar.qarzbook.ui.model.DebtItem
import uz.neopulsar.qarzbook.ui.model.toItems
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Direction filter of the debt list. */
enum class DebtFilter {
    ALL,
    LENT,
    BORROWED,
}

/** Sort order of the debt list. */
enum class DebtSort {
    RECENT,
    DUE_DATE,
    AMOUNT,
}

data class DebtsUiState(
    val isLoading: Boolean = true,
    val items: List<DebtItem> = emptyList(),
    val totalCount: Int = 0,
    val query: String = "",
    val filter: DebtFilter = DebtFilter.ALL,
    val sort: DebtSort = DebtSort.RECENT,
    val hasAnyDebt: Boolean = false,
)

@HiltViewModel
class DebtsViewModel @Inject constructor(
    debtRepository: DebtRepository,
    personRepository: PersonRepository,
    preferencesRepository: PreferencesRepository,
    private val clock: Clock,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(DebtFilter.ALL)
    private val sort = MutableStateFlow(DebtSort.RECENT)

    private val allItems = combine(
        debtRepository.observeDebts(),
        personRepository.observePeople(),
        preferencesRepository.preferences,
    ) { debts, people, preferences ->
        val today = LocalDate.now(clock)
        debts.toItems(
            people = people.associateBy { it.id },
            today = today,
            dueSoonDays = preferences.dueSoonDays,
        )
    }

    val state: StateFlow<DebtsUiState> = combine(
        allItems,
        query,
        filter,
        sort,
    ) { items, currentQuery, currentFilter, currentSort ->
        val filtered = items
            .filter { item ->
                when (currentFilter) {
                    DebtFilter.ALL -> true
                    DebtFilter.LENT -> item.direction == DebtDirection.LENT
                    DebtFilter.BORROWED -> item.direction == DebtDirection.BORROWED
                }
            }
            .filter { item ->
                currentQuery.isBlank() ||
                    item.personName.contains(currentQuery, ignoreCase = true) ||
                    item.note?.contains(currentQuery, ignoreCase = true) == true
            }

        val sorted = when (currentSort) {
            DebtSort.RECENT -> filtered.sortedByDescending { it.createdAt }
            DebtSort.DUE_DATE -> filtered.sortedWith(
                compareBy<DebtItem> { it.dueOn == null }.thenBy { it.dueOn },
            )

            DebtSort.AMOUNT -> filtered.sortedByDescending { it.outstandingMinor }
        }

        DebtsUiState(
            isLoading = false,
            items = sorted,
            totalCount = items.size,
            query = currentQuery,
            filter = currentFilter,
            sort = currentSort,
            hasAnyDebt = items.isNotEmpty(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DebtsUiState(),
    )

    fun setQuery(value: String) {
        query.value = value
    }

    fun setFilter(value: DebtFilter) {
        filter.value = value
    }

    fun setSort(value: DebtSort) {
        sort.value = value
    }
}
