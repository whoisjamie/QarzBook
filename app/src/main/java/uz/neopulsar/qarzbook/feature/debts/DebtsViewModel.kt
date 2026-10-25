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
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.DebtStatus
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

enum class DebtStatusFilter { ALL, ACTIVE, OVERDUE, DUE_SOON, SETTLED }

data class LedgerFilters(val status: DebtStatusFilter = DebtStatusFilter.ALL, val currency: Currency? = null)

data class DebtsUiState(
    val isLoading: Boolean = true,
    val items: List<DebtItem> = emptyList(),
    val totalCount: Int = 0,
    val filters: LedgerFilters = LedgerFilters(),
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
    dates: uz.neopulsar.qarzbook.core.time.DateProvider,
) : ViewModel() {

    private val filters = MutableStateFlow(LedgerFilters())
    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(DebtFilter.ALL)
    private val sort = MutableStateFlow(DebtSort.RECENT)

    private val allItems = combine(
        debtRepository.observeDebts(),
        personRepository.observePeople(),
        preferencesRepository.preferences,
        dates.today,
    ) { debts, people, preferences, today ->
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
        filters,
    ) { items, currentQuery, currentFilter, currentSort, currentFilters ->
        val filtered = items
            .filter { currentFilters.currency == null || it.currency == currentFilters.currency }
            .filter {
                when (currentFilters.status) {
                    DebtStatusFilter.ALL -> true
                    DebtStatusFilter.ACTIVE -> it.status == DebtStatus.ACTIVE
                    DebtStatusFilter.OVERDUE -> it.status == DebtStatus.OVERDUE
                    DebtStatusFilter.DUE_SOON -> it.dueSoon
                    DebtStatusFilter.SETTLED -> it.status == DebtStatus.SETTLED
                }
            }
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

            DebtSort.AMOUNT -> filtered.sortedWith(compareBy<DebtItem> { it.currency.code }.thenByDescending { it.outstandingMinor })
        }

        DebtsUiState(
            isLoading = false,
            items = sorted,
            totalCount = items.size,
            filters = currentFilters,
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

    fun setStatus(value: DebtStatusFilter) { filters.value = filters.value.copy(status = value) }
    fun setCurrency(value: Currency?) { filters.value = filters.value.copy(currency = value) }
    fun clearFilters() { filters.value = LedgerFilters(); query.value = ""; filter.value = DebtFilter.ALL }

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
