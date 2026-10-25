package uz.neopulsar.qarzbook.data.repository

import androidx.room.withTransaction
import uz.neopulsar.qarzbook.domain.debt.LedgerCapacity
import uz.neopulsar.qarzbook.data.db.QarzBookDatabase
import uz.neopulsar.qarzbook.data.db.entity.ActivityEventEntity
import uz.neopulsar.qarzbook.data.db.entity.DebtEntity
import uz.neopulsar.qarzbook.data.db.entity.RepaymentEntity
import uz.neopulsar.qarzbook.data.mapper.toDomain
import uz.neopulsar.qarzbook.domain.debt.DebtValidationError
import uz.neopulsar.qarzbook.domain.debt.DebtValidator
import uz.neopulsar.qarzbook.domain.model.ActivityType
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.Debt
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import uz.neopulsar.qarzbook.domain.repository.DebtRepository
import uz.neopulsar.qarzbook.domain.repository.InvalidDebtOperation
import uz.neopulsar.qarzbook.domain.repository.RecordNotFound
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

class DebtRepositoryImpl @Inject constructor(
    private val database: QarzBookDatabase,
    private val clock: Clock,
) : DebtRepository {

    private val debtDao = database.debtDao()
    private val repaymentDao = database.repaymentDao()
    private val personDao = database.personDao()
    private val activityEventDao = database.activityEventDao()

    override fun observeDebts(): Flow<List<Debt>> =
        debtDao.observeAllWithDetails().map { list -> list.map { it.toDomain() } }

    override fun observeDebt(debtId: Long): Flow<Debt?> =
        debtDao.observeByIdWithDetails(debtId).map { it?.toDomain() }

    override suspend fun getDebt(debtId: Long): Debt? =
        debtDao.getByIdWithDetails(debtId)?.toDomain()

    override suspend fun createDebt(
        personId: Long,
        direction: DebtDirection,
        currency: Currency,
        principalMinor: Long,
        createdOn: LocalDate,
        dueOn: LocalDate?,
        note: String?,
    ): Long = database.withTransaction {
        DebtValidator.validateAmount(principalMinor)?.let { throw InvalidDebtOperation(it) }
        checkCapacity(currency, principalMinor)
        val person = personDao.getById(personId)
            ?: throw RecordNotFound("Person $personId does not exist")
        if (dueOn != null && dueOn.isBefore(createdOn)) {
            throw InvalidDebtOperation(DebtValidationError.DUE_DATE_BEFORE_CREATION)
        }
        val now = clock.millis()
        val id = debtDao.insert(
            DebtEntity(
                personId = personId,
                direction = direction.name,
                currencyCode = currency.code,
                principalMinor = principalMinor,
                createdOnEpochDay = createdOn.toEpochDay(),
                dueOnEpochDay = dueOn?.toEpochDay(),
                note = note?.trim()?.takeIf(String::isNotEmpty),
                createdAt = now,
                updatedAt = now,
            ),
        )
        activityEventDao.insert(
            ActivityEventEntity(
                type = ActivityType.DEBT_CREATED.name,
                debtId = id,
                personId = personId,
                personName = person.name,
                direction = direction.name,
                currencyCode = currency.code,
                amountMinor = principalMinor,
                occurredAt = now,
            ),
        )
        id
    }

    override suspend fun updateDebt(
        debtId: Long,
        direction: DebtDirection,
        currency: Currency,
        principalMinor: Long,
        dueOn: LocalDate?,
        note: String?,
    ) {
        database.withTransaction {
        val details = debtDao.getByIdWithDetails(debtId)
            ?: throw RecordNotFound("Debt $debtId does not exist")
        val existing = details.toDomain()
        DebtValidator.validatePrincipalEdit(existing, principalMinor, currency)
            ?.let { throw InvalidDebtOperation(it) }

        checkCapacity(currency, principalMinor, debtId)
        DebtValidator.validateDueDate(existing.createdOn, dueOn)?.let { throw InvalidDebtOperation(it) }
        val now = clock.millis()
        debtDao.update(
            details.debt.copy(
                direction = direction.name,
                currencyCode = currency.code,
                principalMinor = principalMinor,
                dueOnEpochDay = dueOn?.toEpochDay(),
                note = note?.trim()?.takeIf(String::isNotEmpty),
                updatedAt = now,
            ),
        )
        activityEventDao.insert(
            ActivityEventEntity(
                type = ActivityType.DEBT_UPDATED.name,
                debtId = debtId,
                personId = existing.personId,
                personName = details.person.name,
                direction = direction.name,
                currencyCode = currency.code,
                amountMinor = principalMinor,
                occurredAt = now,
            ),
        )
        }
    }

    override suspend fun deleteDebt(debtId: Long) {
        database.withTransaction {
        val details = debtDao.getByIdWithDetails(debtId)
            ?: throw RecordNotFound("Debt $debtId does not exist")
        val now = clock.millis()
        // Repayments are removed by the ON DELETE CASCADE of the foreign key.
        debtDao.delete(details.debt)
        activityEventDao.insert(
            ActivityEventEntity(
                type = ActivityType.DEBT_DELETED.name,
                debtId = debtId,
                personId = details.debt.personId,
                personName = details.person.name,
                direction = details.debt.direction,
                currencyCode = details.debt.currencyCode,
                amountMinor = details.debt.principalMinor,
                occurredAt = now,
            ),
        )
        }
    }

    override suspend fun addRepayment(
        debtId: Long,
        amountMinor: Long,
        paidOn: LocalDate,
        note: String?,
    ): Long = database.withTransaction {
        val details = debtDao.getByIdWithDetails(debtId)
            ?: throw RecordNotFound("Debt $debtId does not exist")
        DebtValidator.validatePaymentDate(LocalDate.ofEpochDay(details.debt.createdOnEpochDay), paidOn, LocalDate.now(clock))?.let { throw InvalidDebtOperation(it) }
        val outstanding = outstandingOf(details.debt.principalMinor, details.repayments)
        DebtValidator.validateRepayment(amountMinor, outstanding)
            ?.let { throw InvalidDebtOperation(it) }

        val now = clock.millis()
        val repaymentId = repaymentDao.insert(
            RepaymentEntity(
                debtId = debtId,
                amountMinor = amountMinor,
                paidOnEpochDay = paidOn.toEpochDay(),
                note = note?.trim()?.takeIf(String::isNotEmpty),
                createdAt = now,
            ),
        )
        debtDao.update(details.debt.copy(updatedAt = now))
        activityEventDao.insert(
            ActivityEventEntity(
                type = ActivityType.REPAYMENT_ADDED.name,
                debtId = debtId,
                personId = details.debt.personId,
                personName = details.person.name,
                direction = details.debt.direction,
                currencyCode = details.debt.currencyCode,
                amountMinor = amountMinor,
                occurredAt = now,
            ),
        )
        repaymentId
    }

    override suspend fun updateRepayment(repaymentId: Long, amountMinor: Long, paidOn: LocalDate, note: String?) {
        database.withTransaction {
            val payment = repaymentDao.getById(repaymentId) ?: throw RecordNotFound("Payment missing")
            val details = debtDao.getByIdWithDetails(payment.debtId) ?: throw RecordNotFound("Debt missing")
            DebtValidator.validatePaymentDate(LocalDate.ofEpochDay(details.debt.createdOnEpochDay), paidOn, LocalDate.now(clock))?.let { throw InvalidDebtOperation(it) }
            val available = Math.addExact(outstandingOf(details.debt.principalMinor, details.repayments), payment.amountMinor)
            DebtValidator.validateRepayment(amountMinor, available)?.let { throw InvalidDebtOperation(it) }
            val now = clock.millis()
            repaymentDao.update(payment.copy(amountMinor = amountMinor, paidOnEpochDay = paidOn.toEpochDay(), note = note?.trim()?.takeIf(String::isNotEmpty)))
            debtDao.update(details.debt.copy(updatedAt = now))
            activityEventDao.insert(ActivityEventEntity(type = ActivityType.REPAYMENT_UPDATED.name, debtId = payment.debtId,
                personId = details.debt.personId, personName = details.person.name, direction = details.debt.direction,
                currencyCode = details.debt.currencyCode, amountMinor = amountMinor, occurredAt = now))
        }
    }

    override suspend fun deleteRepayment(repaymentId: Long) {
        database.withTransaction {
        val repayment = repaymentDao.getById(repaymentId)
            ?: throw RecordNotFound("Repayment $repaymentId does not exist")
        val details = debtDao.getByIdWithDetails(repayment.debtId)
            ?: throw RecordNotFound("Debt ${repayment.debtId} does not exist")
        val now = clock.millis()
        repaymentDao.deleteById(repaymentId)
        debtDao.update(details.debt.copy(updatedAt = now))
        activityEventDao.insert(
            ActivityEventEntity(
                type = ActivityType.REPAYMENT_DELETED.name,
                debtId = repayment.debtId,
                personId = details.debt.personId,
                personName = details.person.name,
                direction = details.debt.direction,
                currencyCode = details.debt.currencyCode,
                amountMinor = repayment.amountMinor,
                occurredAt = now,
            ),
        )
        }
    }

    override suspend fun settleDebt(debtId: Long, paidOn: LocalDate, note: String?): Long =
        database.withTransaction {
            val details = debtDao.getByIdWithDetails(debtId)
                ?: throw RecordNotFound("Debt $debtId does not exist")
            DebtValidator.validatePaymentDate(LocalDate.ofEpochDay(details.debt.createdOnEpochDay), paidOn, LocalDate.now(clock))?.let { throw InvalidDebtOperation(it) }
            val outstanding = outstandingOf(details.debt.principalMinor, details.repayments)
            if (outstanding <= 0L) {
                throw InvalidDebtOperation(DebtValidationError.AMOUNT_NOT_POSITIVE)
            }
            val now = clock.millis()
            val repaymentId = repaymentDao.insert(
                RepaymentEntity(
                    debtId = debtId,
                    amountMinor = outstanding,
                    paidOnEpochDay = paidOn.toEpochDay(),
                    note = note?.trim()?.takeIf(String::isNotEmpty),
                    createdAt = now,
                ),
            )
            debtDao.update(details.debt.copy(updatedAt = now))
            activityEventDao.insert(
                ActivityEventEntity(
                    type = ActivityType.DEBT_SETTLED.name,
                    debtId = debtId,
                    personId = details.debt.personId,
                    personName = details.person.name,
                    direction = details.debt.direction,
                    currencyCode = details.debt.currencyCode,
                    amountMinor = outstanding,
                    occurredAt = now,
                ),
            )
            repaymentId
        }

    private suspend fun checkCapacity(currency: Currency, amount: Long, excludingId: Long? = null) {
        val amounts = debtDao.getAllWithDetails().filter { it.debt.id != excludingId }.map { Currency.fromCode(it.debt.currencyCode)!! to it.debt.principalMinor } + (currency to amount)
        if (!LedgerCapacity.fits(amounts)) throw InvalidDebtOperation(DebtValidationError.AMOUNT_TOO_LARGE)
    }

    private fun outstandingOf(
        principalMinor: Long,
        repayments: List<RepaymentEntity>,
    ): Long = (principalMinor - repayments.sumOf { it.amountMinor }).coerceAtLeast(0L)
}
