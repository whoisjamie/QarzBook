package uz.neopulsar.qarzbook.domain.repository

import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.Debt
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import java.time.LocalDate

/** Read and write access to debts and their repayments. */
interface DebtRepository {

    fun observeDebts(): kotlinx.coroutines.flow.Flow<List<Debt>>

    fun observeDebt(debtId: Long): kotlinx.coroutines.flow.Flow<Debt?>

    suspend fun getDebt(debtId: Long): Debt?

    suspend fun createDebt(
        personId: Long,
        direction: DebtDirection,
        currency: Currency,
        principalMinor: Long,
        createdOn: LocalDate,
        dueOn: LocalDate?,
        note: String?,
    ): Long

    suspend fun updateDebt(
        debtId: Long,
        direction: DebtDirection,
        currency: Currency,
        principalMinor: Long,
        dueOn: LocalDate?,
        note: String?,
    )

    suspend fun deleteDebt(debtId: Long)

    /** Records a repayment. The amount may never exceed the outstanding balance. */
    suspend fun addRepayment(
        debtId: Long,
        amountMinor: Long,
        paidOn: LocalDate,
        note: String?,
    ): Long

    suspend fun updateRepayment(repaymentId: Long, amountMinor: Long, paidOn: LocalDate, note: String?)

    suspend fun deleteRepayment(repaymentId: Long)

    /**
     * Records a final repayment equal to the outstanding balance. The debt keeps its history and
     * becomes settled instead of being silently erased.
     */
    suspend fun settleDebt(debtId: Long, paidOn: LocalDate, note: String?): Long
}
