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
    val paidMinor: Long = 0L,
)

/** A person the user has the most money outstanding with. */
data class TopContact(
    val personId: Long,
    val name: String,
    val amountMinor: Long,
)

/** An upcoming debt due within the horizon. */
data class UpcomingDebt(
    val id: Long,
    val direction: DebtDirection,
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
    dates: uz.neopulsar.qarzbook.core.time.DateProvider,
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
        dates.today,
    ) { (debts, people, preferences), selected, horizon, today ->
        val summaries = DebtCalculator.summarise(debts, today)
        val currency = selected ?: preferences.defaultCurrency
        val available = Currency.supported.filter { candidate ->
            summaries.any { it.currency == candidate } || candidate == preferences.defaultCurrency || candidate == currency
        }

        val summary = summaries.firstOrNull { it.currency == currency }
        val monthly = buildMonthlySeries(debts, currency, today, horizon)
        val topContacts = buildTopContacts(debts, people, currency)
        val upcoming = buildUpcomingHorizon(debts.filter { it.currency == currency }, people, today, horizon)

        InsightsUiState(
            isLoading = false,
            selectedCurrency = currency,
            availableCurrencies = available,
            summary = summary,
            monthly = monthly,
            topContacts = topContacts,
            upcoming = upcoming,
            timeHorizon = horizon,
            hasData = debts.any { it.currency == currency },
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
        return repaymentSeries(debts, currency, today, horizon)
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
                val personName = if (person != null) person.name else ""
                UpcomingDebt(
                    id = debt.id,
                    direction = debt.direction,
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

/** The visible window filters actual payment dates, including month boundaries and excluding future entries. */
internal fun repaymentSeries(
    debts: List<uz.neopulsar.qarzbook.domain.model.Debt>, currency: Currency,
    today: LocalDate, horizon: TimeHorizon,
): List<MonthPoint> {
    val start = when (horizon) {
        TimeHorizon.DAYS_7 -> today.minusDays(6)
        TimeHorizon.DAYS_30 -> today.minusDays(29)
        TimeHorizon.MONTHS_6 -> YearMonth.from(today).minusMonths(5).atDay(1)
        TimeHorizon.YEAR_1 -> YearMonth.from(today).minusMonths(11).atDay(1)
    }
    val received = linkedMapOf<YearMonth, Long>()
    val paid = linkedMapOf<YearMonth, Long>()
    var month = YearMonth.from(start)
    while (month <= YearMonth.from(today)) { received[month] = 0L; paid[month] = 0L; month = month.plusMonths(1) }
    debts.filter { it.currency == currency }.forEach { debt ->
        debt.repayments.filter { it.paidOn >= start && it.paidOn <= today }.forEach { payment ->
            val target = if (debt.direction == DebtDirection.LENT) received else paid
            val key = YearMonth.from(payment.paidOn)
            target[key] = Math.addExact(target.getValue(key), payment.amountMinor)
        }
    }
    return received.map { (key, value) -> MonthPoint(key, value, paid.getValue(key)) }
}
