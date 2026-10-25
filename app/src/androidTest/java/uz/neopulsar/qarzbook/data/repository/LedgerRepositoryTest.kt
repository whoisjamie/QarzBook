package uz.neopulsar.qarzbook.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import uz.neopulsar.qarzbook.data.db.QarzBookDatabase
import uz.neopulsar.qarzbook.domain.debt.DebtValidationError
import uz.neopulsar.qarzbook.domain.model.ActivityType
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import uz.neopulsar.qarzbook.domain.model.Person
import uz.neopulsar.qarzbook.domain.repository.InvalidDebtOperation
import uz.neopulsar.qarzbook.domain.repository.PersonHasDebts
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * The persistence layer has to keep the financial invariants even when the user data is damaged or
 * the app is killed in the middle of an operation.
 */
@RunWith(AndroidJUnit4::class)
class LedgerRepositoryTest {

    private lateinit var database: QarzBookDatabase
    private lateinit var debtRepository: DebtRepositoryImpl
    private lateinit var personRepository: PersonRepositoryImpl
    private lateinit var activityRepository: ActivityRepositoryImpl

    private val clock: Clock = Clock.fixed(
        Instant.parse("2026-03-10T09:00:00Z"),
        ZoneOffset.UTC,
    )

    private val createdOn = LocalDate.of(2026, 3, 1)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, QarzBookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        debtRepository = DebtRepositoryImpl(database, clock)
        personRepository = PersonRepositoryImpl(database, clock)
        activityRepository = ActivityRepositoryImpl(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun createsADebtAndReadsItBack() = runTest {
        val personId = personRepository.upsertPerson(Person(name = "Ali"))

        val debtId = debtRepository.createDebt(
            personId = personId,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 100_000L,
            createdOn = createdOn,
            dueOn = LocalDate.of(2026, 4, 1),
            note = "Nasiya",
        )

        val debt = debtRepository.getDebt(debtId)
        assertEquals(100_000L, debt?.principalMinor)
        assertEquals(Currency.UZS, debt?.currency)
        assertEquals(DebtDirection.LENT, debt?.direction)
        assertEquals(LocalDate.of(2026, 4, 1), debt?.dueOn)
        assertEquals("Nasiya", debt?.note)
        assertTrue(debt?.repayments?.isEmpty() == true)
    }

    @Test
    fun recordsPartialRepayments() = runTest {
        val personId = personRepository.upsertPerson(Person(name = "Ali"))
        val debtId = debtRepository.createDebt(
            personId = personId,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 100_000L,
            createdOn = createdOn,
            dueOn = null,
            note = null,
        )

        debtRepository.addRepayment(debtId, 30_000L, createdOn, null)
        debtRepository.addRepayment(debtId, 20_000L, createdOn.plusDays(1), "qisman")

        val debt = debtRepository.getDebt(debtId)
        assertEquals(2, debt?.repayments?.size)
        assertEquals(50_000L, debt?.repayments?.sumOf { it.amountMinor })
    }

    @Test
    fun refusesARepaymentAboveTheOutstandingAmount() = runTest {
        val personId = personRepository.upsertPerson(Person(name = "Ali"))
        val debtId = debtRepository.createDebt(
            personId = personId,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 100_000L,
            createdOn = createdOn,
            dueOn = null,
            note = null,
        )

        val error = runCatching {
            debtRepository.addRepayment(debtId, 100_001L, createdOn, null)
        }.exceptionOrNull()

        assertTrue(error is InvalidDebtOperation)
        assertEquals(
            DebtValidationError.REPAYMENT_EXCEEDS_OUTSTANDING,
            (error as InvalidDebtOperation).error,
        )
        assertEquals(0, debtRepository.getDebt(debtId)?.repayments?.size)
    }

    @Test
    fun refusesToLowerThePrincipalBelowTheRepaidAmount() = runTest {
        val personId = personRepository.upsertPerson(Person(name = "Ali"))
        val debtId = debtRepository.createDebt(
            personId = personId,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 100_000L,
            createdOn = createdOn,
            dueOn = null,
            note = null,
        )
        debtRepository.addRepayment(debtId, 40_000L, createdOn, null)

        val error = runCatching {
            debtRepository.updateDebt(
                debtId = debtId,
                direction = DebtDirection.LENT,
                currency = Currency.UZS,
                principalMinor = 30_000L,
                dueOn = null,
                note = null,
            )
        }.exceptionOrNull()

        assertTrue(error is InvalidDebtOperation)
        assertEquals(
            DebtValidationError.PRINCIPAL_BELOW_REPAID_TOTAL,
            (error as InvalidDebtOperation).error,
        )
    }

    @Test
    fun refusesToChangeTheCurrencyAfterAPayment() = runTest {
        val personId = personRepository.upsertPerson(Person(name = "Ali"))
        val debtId = debtRepository.createDebt(
            personId = personId,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 100_000L,
            createdOn = createdOn,
            dueOn = null,
            note = null,
        )
        debtRepository.addRepayment(debtId, 10_000L, createdOn, null)

        val error = runCatching {
            debtRepository.updateDebt(
                debtId = debtId,
                direction = DebtDirection.LENT,
                currency = Currency.USD,
                principalMinor = 100_000L,
                dueOn = null,
                note = null,
            )
        }.exceptionOrNull()

        assertTrue(error is InvalidDebtOperation)
        assertEquals(
            DebtValidationError.CURRENCY_CHANGE_NOT_ALLOWED,
            (error as InvalidDebtOperation).error,
        )
    }

    @Test
    fun settlesADebtWithTheRemainingAmount() = runTest {
        val personId = personRepository.upsertPerson(Person(name = "Ali"))
        val debtId = debtRepository.createDebt(
            personId = personId,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 100_000L,
            createdOn = createdOn,
            dueOn = null,
            note = null,
        )
        debtRepository.addRepayment(debtId, 40_000L, createdOn, null)

        debtRepository.settleDebt(debtId, createdOn.plusDays(2), null)

        val debt = debtRepository.getDebt(debtId)
        assertEquals(100_000L, debt?.repayments?.sumOf { it.amountMinor })
    }

    @Test
    fun deletingADebtRemovesItsRepayments() = runTest {
        val personId = personRepository.upsertPerson(Person(name = "Ali"))
        val debtId = debtRepository.createDebt(
            personId = personId,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 100_000L,
            createdOn = createdOn,
            dueOn = null,
            note = null,
        )
        debtRepository.addRepayment(debtId, 30_000L, createdOn, null)

        debtRepository.deleteDebt(debtId)

        assertNull(debtRepository.getDebt(debtId))
        assertTrue(debtRepository.observeDebts().first().isEmpty())
    }

    @Test
    fun aPersonWithDebtsIsNotDeletedSilently() = runTest {
        val personId = personRepository.upsertPerson(Person(name = "Ali"))
        debtRepository.createDebt(
            personId = personId,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 100_000L,
            createdOn = createdOn,
            dueOn = null,
            note = null,
        )

        val error = runCatching {
            personRepository.deletePerson(personId, deleteDebts = false)
        }.exceptionOrNull()

        assertTrue(error is PersonHasDebts)
        assertEquals(1, (error as PersonHasDebts).debtCount)
        assertEquals(1, personRepository.observePeople().first().size)
    }

    @Test
    fun deletingAPersonWithDebtsRemovesEverything() = runTest {
        val personId = personRepository.upsertPerson(Person(name = "Ali"))
        val debtId = debtRepository.createDebt(
            personId = personId,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 100_000L,
            createdOn = createdOn,
            dueOn = null,
            note = null,
        )
        debtRepository.addRepayment(debtId, 30_000L, createdOn, null)

        personRepository.deletePerson(personId, deleteDebts = true)

        assertTrue(personRepository.observePeople().first().isEmpty())
        assertTrue(debtRepository.observeDebts().first().isEmpty())
    }

    @Test
    fun everyChangeIsWrittenToTheActivityLog() = runTest {
        val personId = personRepository.upsertPerson(Person(name = "Ali"))
        val debtId = debtRepository.createDebt(
            personId = personId,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 100_000L,
            createdOn = createdOn,
            dueOn = null,
            note = null,
        )
        debtRepository.addRepayment(debtId, 30_000L, createdOn, null)

        val types = activityRepository.observeActivity().first().map { it.type }

        assertTrue(types.contains(ActivityType.PERSON_CREATED))
        assertTrue(types.contains(ActivityType.DEBT_CREATED))
        assertTrue(types.contains(ActivityType.REPAYMENT_ADDED))
    }

    @Test
    fun theDebtFlowReportsEveryChange() = runTest {
        val personId = personRepository.upsertPerson(Person(name = "Ali"))
        debtRepository.createDebt(
            personId = personId,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 100_000L,
            createdOn = createdOn,
            dueOn = null,
            note = null,
        )

        val debts = debtRepository.observeDebts().first()

        assertEquals(1, debts.size)
        assertEquals(100_000L, debts.first().principalMinor)
    }

    @Test fun editingAPaymentRecalculatesBalanceAndRejectsOverpayment() = runTest {
        val person = personRepository.upsertPerson(Person(name = "Review fixture"))
        val debt = debtRepository.createDebt(person, DebtDirection.LENT, Currency.UZS, 100_000, createdOn, null, null)
        val payment = debtRepository.addRepayment(debt, 30_000, createdOn, null)
        debtRepository.updateRepayment(payment, 70_000, createdOn, "Corrected")
        assertEquals(30_000L, uz.neopulsar.qarzbook.domain.debt.DebtCalculator.outstandingMinor(debtRepository.getDebt(debt)!!))
        assertTrue(runCatching { debtRepository.updateRepayment(payment, 100_001, createdOn, null) }.exceptionOrNull() is InvalidDebtOperation)
        assertEquals(70_000L, debtRepository.getDebt(debt)!!.repayments.single().amountMinor)
    }
    @Test fun editingDueDateBeforeCreationIsRejected() = runTest {
        val person = personRepository.upsertPerson(Person(name = "Review fixture"))
        val debt = debtRepository.createDebt(person, DebtDirection.LENT, Currency.UZS, 100_000, createdOn, null, null)
        assertTrue(runCatching { debtRepository.updateDebt(debt, DebtDirection.LENT, Currency.UZS, 100_000, createdOn.minusDays(1), null) }.exceptionOrNull() is InvalidDebtOperation)
        assertNull(debtRepository.getDebt(debt)!!.dueOn)
    }
}
