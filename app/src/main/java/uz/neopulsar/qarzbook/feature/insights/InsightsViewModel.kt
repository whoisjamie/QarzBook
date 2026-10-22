package uz.neopulsar.qarzbook.feature.insights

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
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import uz.neopulsar.qarzbook.domain.model.DebtStatus
import uz.neopulsar.qarzbook.domain.model.Person
import uz.neopulsar.qarzbook.domain.repository.DebtRepository
import uz.neopulsar.qarzbook.domain.repository.PersonRepository
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

/** Time horizon filter for the insights charts. */
enum class TimeHorizon {
    DAYS_7,
    DAYS_30,
    MONTHS_6,
    YEAR_1,
}

/** One bar of the monthly repayment chart. */
data class MonthPoint(
    val month: YearMonth,
    val amountMinor: Long,
)

/** A person the user has the most money outstanding with. */
data class TopContact(
    val personId: Long,
    val name: String,
    val amountMinor: Long,
)

/** An upcoming debt due within the horizon. */
data class UpcomingDebt(
    val personName: String,
    val amountMinor: Long,
    val currency: Currency,
    val dueOn: LocalDate,
    val daysUntilDue: Long,
)

data class InsightsUiState(
    val isLoading: Boolean = true,
    val selectedCurrency: Currency = Currency.default,
    val availableCurrencies: List<Currency> = listOf(Currency.default),
    val summary: CurrencySummary? = null,
    val monthly: List<MonthPoint> = emptyList(),
    val topContacts: List<TopContact> = emptyList(),
    val upcoming: List<UpcomingDebt> = emptyList(),
    val timeHorizon: TimeHorizon = TimeHorizon.MONTHS_6,
    val hasData: Boolean = false,
)

@HiltViewModel
class InsightsViewModel @Inject constructor(
    debtRepository: DebtRepository,
    personRepository: PersonRepository,
    preferencesRepository: PreferencesRepository,
    private val clock: Clock,
) : ViewModel() {

    private val selectedCurrency = MutableStateFlow<Currency?>(null)
    private val timeHorizon = MutableStateFlow(TimeHorizon.MONTHS_6)

    private val base = combine(
        debtRepository.observeDebts(),
        personRepository.observePeople(),
        preferencesRepository.preferences,
    ) { debts, people, preferences ->
        Triple(debts, people, preferences)
    }

    val state: StateFlow<InsightsUiState> = combine(
        base,
        selectedCurrency,
        timeHorizon,
    ) { (debts, people, preferences), selected, horizon ->
        val today = LocalDate.now(clock)
        val summaries = DebtCalculator.summarise(debts, today)
        val currency = selected ?: preferences.defaultCurrency
        val available = Currency.supported.filter { candidate ->
            summaries.any { it.currency == candidate } || candidate == preferences.defaultCurrency
        }

        val summary = summaries.firstOrNull { it.currency == currency }
        val monthly = buildMonthlySeries(debts, currency, today, horizon)
        val topContacts = buildTopContacts(debts, people, currency)
        val upcoming = buildUpcomingHorizon(debts, people, today, horizon)

        InsightsUiState(
            isLoading = false,
            selectedCurrency = currency,
            availableCurrencies = available,
            summary = summary,
            monthly = monthly,
            topContacts = topContacts,
            upcoming = upcoming,
            timeHorizon = horizon,
            hasData = debts.isNotEmpty(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InsightsUiState(),
    )

    fun selectCurrency(currency: Currency) {
        selectedCurrency.value = currency
    }

    fun setTimeHorizon(horizon: TimeHorizon) {
        timeHorizon.value = horizon
    }

    /**
     * Builds the repayment history of the last [MONTHS_SHOWN] months for a single currency.
     */
    private fun buildMonthlySeries(
        debts: List<uz.neopulsar.qarzbook.domain.model.Debt>,
        currency: Currency,
        today: LocalDate,
        horizon: TimeHorizon,
    ): List<MonthPoint> {
        val current = YearMonth.from(today)
        val monthsShown = when (horizon) {
            TimeHorizon.DAYS_7 -> 1
            TimeHorizon.DAYS_30 -> 1
            TimeHorizon.MONTHS_6 -> 6
            TimeHorizon.YEAR_1 -> 12
        }
        val months = (monthsShown - 1 downTo 0).map { current.minusMonths(it.toLong()) }
        val sums = HashMap<YearMonth, Long>()
        for (month in months) {
            sums[month] = 0L
        }
        for (debt in debts) {
            if (debt.currency != currency) continue
            for (repayment in debt.repayments) {
                val month = YearMonth.from(repayment.paidOn)
                if (sums.containsKey(month)) {
                    sums[month] = (sums[month] ?: 0L) + repayment.amountMinor
                }
            }
        }
        return months.map { month -> MonthPoint(month, sums[month] ?: 0L) }
    }

    /**
     * People the user lent money to, ordered by the outstanding amount.
     */
    private fun buildTopContacts(
        debts: List<uz.neopulsar.qarzbook.domain.model.Debt>,
        people: List<Person>,
        currency: Currency,
    ): List<TopContact> {
        val names = people.associateBy { it.id }
        return debts
            .filter { it.currency == currency && it.direction == DebtDirection.LENT }
            .groupBy { it.personId }
            .map { (personId, personDebts) ->
                val outstanding = personDebts.sumOf { DebtCalculator.outstandingMinor(it) }
                TopContact(
                    personId = personId,
                    name = names[personId]?.name.orEmpty(),
                    amountMinor = outstanding,
                )
            }
            .filter { it.amountMinor > 0L }
            .sortedByDescending { it.amountMinor }
            .take(TOP_CONTACTS_SHOWN)
    }

    /**
     * Debts due within the horizon window, ordered by due date.
     */
    private fun buildUpcomingHorizon(
        debts: List<uz.neopulsar.qarzbook.domain.model.Debt>,
        people: List<Person>,
        today: LocalDate,
        horizon: TimeHorizon,
    ): List<UpcomingDebt> {
        val daysAhead = when (horizon) {
            TimeHorizon.DAYS_7 -> 7L
            TimeHorizon.DAYS_30 -> 30L
            TimeHorizon.MONTHS_6 -> 180L
            TimeHorizon.YEAR_1 -> 365L
        }
        val cutoff = today.plusDays(daysAhead)
        return debts
            .filter { it.dueOn != null }
            .filter { !it.dueOn!!.isBefore(today) && !it.dueOn!!.isAfter(cutoff) }
            .filter { DebtCalculator.outstandingMinor(it) > 0L }
            .map { debt ->
                val person = people.find { it.id == debt.personId }
                val personName = if (person != null) person.name else "Unknown"
                UpcomingDebt(
                    personName = personName,
                    amountMinor = DebtCalculator.outstandingMinor(debt),
                    currency = debt.currency,
                    dueOn = debt.dueOn!!,
                    daysUntilDue = debt.dueOn!!.toEpochDay() - today.toEpochDay(),
                )
            }
            .sortedBy { it.dueOn }
    }

    private companion object {
        const val TOP_CONTACTS_SHOWN = 5
    }
}
