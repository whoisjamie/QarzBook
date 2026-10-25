package uz.neopulsar.qarzbook.feature.people

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import uz.neopulsar.qarzbook.domain.debt.DebtCalculator
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import uz.neopulsar.qarzbook.domain.model.Person
import uz.neopulsar.qarzbook.domain.repository.DebtRepository
import uz.neopulsar.qarzbook.domain.repository.PersonRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Balance of one person in one currency. */
data class CurrencyBalance(
    val currency: Currency,
    val lentMinor: Long = 0L,
    val borrowedMinor: Long = 0L,
) {
    /** Positive when the person owes the user, negative when the user owes the person. */
    val netMinor: Long get() = lentMinor - borrowedMinor
}

data class PersonUiItem(
    val person: Person,
    val balances: List<CurrencyBalance> = emptyList(),
    val debtCount: Int = 0,
) {
    val primaryBalance: CurrencyBalance? get() = balances.firstOrNull()
}

/** Filter for the people directory. */
enum class PeopleFilter {
    ALL,
    DEBTORS, // people who owe the user (LENT direction)
    CREDITORS, // people the user owes (BORROWED direction)
}

data class PeopleUiState(
    val isLoading: Boolean = true,
    val people: List<PersonUiItem> = emptyList(),
    val query: String = "",
    val filter: PeopleFilter = PeopleFilter.ALL,
    val hasAnyPerson: Boolean = false,
)

@HiltViewModel
class PeopleViewModel @Inject constructor(
    personRepository: PersonRepository,
    debtRepository: DebtRepository,
    private val clock: Clock,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(PeopleFilter.ALL)

    val state: StateFlow<PeopleUiState> = combine(
        personRepository.observePeople(),
        debtRepository.observeDebts(),
        query,
        filter,
    ) { people, debts, currentQuery, currentFilter ->
        val today = LocalDate.now(clock)
        val filteredPeople = if (currentQuery.isBlank()) {
            people
        } else {
            people.filter { it.name.contains(currentQuery, ignoreCase = true) || it.phone?.contains(currentQuery, ignoreCase = true) == true }
        }

        val items = filteredPeople.map { person ->
            val personDebts = debts.filter { it.personId == person.id }
            PersonUiItem(
                person = person,
                balances = buildBalances(personDebts),
                debtCount = personDebts.size,
            )
        }.sortedBy { it.person.name.lowercase() }

        // Apply direction filter
        val filteredByDirection = when (currentFilter) {
            PeopleFilter.ALL -> items
            PeopleFilter.DEBTORS -> items.filter { it.balances.any { it.lentMinor > 0L } }
            PeopleFilter.CREDITORS -> items.filter { it.balances.any { it.borrowedMinor > 0L } }
        }

        PeopleUiState(
            isLoading = false,
            people = filteredByDirection,
            query = currentQuery,
            filter = currentFilter,
            hasAnyPerson = people.isNotEmpty(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PeopleUiState(),
    )

    fun setQuery(value: String) {
        query.value = value
    }

    fun setFilter(value: PeopleFilter) {
        filter.value = value
    }

    private fun buildBalances(
        debts: List<uz.neopulsar.qarzbook.domain.model.Debt>,
    ): List<CurrencyBalance> {
        val balances = LinkedHashMap<Currency, CurrencyBalance>()
        for (debt in debts) {
            val outstanding = DebtCalculator.outstandingMinor(debt)
            val current = balances[debt.currency] ?: CurrencyBalance(debt.currency)
            balances[debt.currency] = when (debt.direction) {
                DebtDirection.LENT -> current.copy(lentMinor = current.lentMinor + outstanding)
                DebtDirection.BORROWED -> current.copy(borrowedMinor = current.borrowedMinor + outstanding)
            }
        }
        return balances.values.filter { it.lentMinor > 0L || it.borrowedMinor > 0L }
    }
}
