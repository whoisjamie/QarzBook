package uz.neopulsar.qarzbook.data.mapper

import uz.neopulsar.qarzbook.data.db.entity.ActivityEventEntity
import uz.neopulsar.qarzbook.data.db.entity.DebtEntity
import uz.neopulsar.qarzbook.data.db.entity.PersonEntity
import uz.neopulsar.qarzbook.data.db.entity.RepaymentEntity
import uz.neopulsar.qarzbook.data.db.relation.DebtWithDetails
import uz.neopulsar.qarzbook.domain.model.ActivityEvent
import uz.neopulsar.qarzbook.domain.model.ActivityType
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.Debt
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import uz.neopulsar.qarzbook.domain.model.Person
import uz.neopulsar.qarzbook.domain.model.Repayment
import java.time.LocalDate

fun PersonEntity.toDomain(): Person = Person(
    id = id,
    name = name,
    phone = phone,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun Person.toEntity(): PersonEntity = PersonEntity(
    id = id,
    name = name,
    phone = phone,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun RepaymentEntity.toDomain(): Repayment = Repayment(
    id = id,
    debtId = debtId,
    amountMinor = amountMinor,
    paidOn = LocalDate.ofEpochDay(paidOnEpochDay),
    note = note,
    createdAt = createdAt,
)

fun DebtWithDetails.toDomain(): Debt = Debt(
    id = debt.id,
    personId = debt.personId,
    direction = DebtDirection.valueOf(debt.direction),
    currency = Currency.fromCode(debt.currencyCode) ?: Currency.default,
    principalMinor = debt.principalMinor,
    createdOn = LocalDate.ofEpochDay(debt.createdOnEpochDay),
    dueOn = debt.dueOnEpochDay?.let(LocalDate::ofEpochDay),
    note = debt.note,
    createdAt = debt.createdAt,
    updatedAt = debt.updatedAt,
    repayments = repayments.map { it.toDomain() }.sortedByDescending { it.paidOn },
)

fun ActivityEventEntity.toDomain(): ActivityEvent = ActivityEvent(
    id = id,
    type = runCatching { ActivityType.valueOf(type) }.getOrDefault(ActivityType.DEBT_UPDATED),
    debtId = debtId,
    personId = personId,
    personName = personName,
    direction = direction?.let { runCatching { DebtDirection.valueOf(it) }.getOrNull() },
    currencyCode = currencyCode,
    amountMinor = amountMinor,
    note = note,
    occurredAt = occurredAt,
)
