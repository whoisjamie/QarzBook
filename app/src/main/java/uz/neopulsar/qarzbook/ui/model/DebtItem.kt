package uz.neopulsar.qarzbook.ui.model

import uz.neopulsar.qarzbook.domain.debt.DebtCalculator
import uz.neopulsar.qarzbook.domain.model.Debt
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import uz.neopulsar.qarzbook.domain.model.DebtStatus
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.Person
import java.time.LocalDate

/**
 * Presentation model of a debt row.
 *
 * It carries everything a list item needs (owner name, derived status, remaining amount) so the
 * screens never have to recalculate financial values.
 */
data class DebtItem(
    val id: Long,
    val personId: Long,
    val personName: String,
    val direction: DebtDirection,
    val currency: Currency,
    val principalMinor: Long,
    val repaidMinor: Long,
    val outstandingMinor: Long,
    val status: DebtStatus,
    val dueOn: LocalDate?,
    val dueSoon: Boolean,
    val note: String?,
    val createdAt: Long,
) {
    val isSettled: Boolean get() = status == DebtStatus.SETTLED
}

/** Converts the domain model into the presentation model. */
fun Debt.toItem(
    personName: String,
    today: LocalDate,
    dueSoonDays: Int,
): DebtItem = DebtItem(
    id = id,
    personId = personId,
    personName = personName,
    direction = direction,
    currency = currency,
    principalMinor = principalMinor,
    repaidMinor = DebtCalculator.repaidMinor(this),
    outstandingMinor = DebtCalculator.outstandingMinor(this),
    status = DebtCalculator.status(this, today),
    dueOn = dueOn,
    dueSoon = DebtCalculator.isDueSoon(this, today, dueSoonDays.toLong()),
    note = note,
    createdAt = createdAt,
)

/** Converts a list of debts, using [people] to resolve the owner names. */
fun List<Debt>.toItems(
    people: Map<Long, Person>,
    today: LocalDate,
    dueSoonDays: Int,
): List<DebtItem> = map { debt ->
    debt.toItem(
        personName = people[debt.personId]?.name.orEmpty(),
        today = today,
        dueSoonDays = dueSoonDays,
    )
}
