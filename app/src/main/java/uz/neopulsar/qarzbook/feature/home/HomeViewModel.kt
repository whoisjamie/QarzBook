package uz.neopulsar.qarzbook.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import uz.neopulsar.qarzbook.data.prefs.PreferencesRepository
import uz.neopulsar.qarzbook.domain.debt.DebtCalculator
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.CurrencySummary
import uz.neopulsar.qarzbook.domain.model.DebtStatus
import uz.neopulsar.qarzbook.domain.repository.DebtRepository
import uz.neopulsar.qarzbook.domain.repository.PersonRepository
import uz.neopulsar.qarzbook.ui.model.DebtItem
import uz.neopulsar.qarzbook.ui.model.toItems
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val selectedCurrency: Currency = Currency.default,
    val availableCurrencies: List<Currency> = listOf(Currency.default),
    val summary: CurrencySummary? = null,
    val dueSoon: List<DebtItem> = emptyList(),
    val overdue: List<DebtItem> = emptyList(),
    val recent: List<DebtItem> = emptyList(),
    val peopleCount: Int = 0,
    val hasDebts: Boolean = false,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    debtRepository: DebtRepository,
    personRepository: PersonRepository,
    preferencesRepository: PreferencesRepository,
    private val clock: Clock,
    dates: uz.neopulsar.qarzbook.core.time.DateProvider,
) : ViewModel() {

    private val selectedCurrency = MutableStateFlow<Currency?>(null)

    val state: StateFlow<HomeUiState> = combine(
        debtRepository.observeDebts(),
        personRepository.observePeople(),
        preferencesRepository.preferences,
        selectedCurrency,
        dates.today,
    ) { debts, people, preferences, selected, today ->
        val items = debts.toItems(
            people = people.associateBy { it.id },
            today = today,
            dueSoonDays = preferences.dueSoonDays,
        )
        val summaries = DebtCalculator.summarise(debts, today)
        val currency = selected ?: preferences.defaultCurrency
        val available = Currency.supported.filter { candidate ->
            summaries.any { it.currency == candidate } || candidate == preferences.defaultCurrency || candidate == currency
        }

        HomeUiState(
            isLoading = false,
            selectedCurrency = currency,
            availableCurrencies = available,
            summary = summaries.firstOrNull { it.currency == currency },
            dueSoon = items
                .filter { it.dueSoon && it.currency == currency }
                .sortedBy { it.dueOn },
            overdue = items
                .filter { it.status == DebtStatus.OVERDUE && it.currency == currency }
                .sortedBy { it.dueOn },
            recent = items.filter { it.currency == currency }
                .sortedByDescending { it.id }
                .take(5),
            peopleCount = people.size,
            hasDebts = items.isNotEmpty(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    fun selectCurrency(currency: Currency) {
        selectedCurrency.value = currency
    }
}
