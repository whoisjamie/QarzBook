package uz.neopulsar.qarzbook.domain.model

/**
 * Aggregated figures for a single currency. Currencies are always summarised separately, they are
 * never added together.
 */
data class CurrencySummary(
    val currency: Currency,
    /** Outstanding amount the other people owe the user. */
    val receivableMinor: Long = 0L,
    /** Outstanding amount the user owes to other people. */
    val payableMinor: Long = 0L,
    /** Total amount that has been repaid across all debts of this currency. */
    val repaidMinor: Long = 0L,
    val activeCount: Int = 0,
    val overdueCount: Int = 0,
    val settledCount: Int = 0,
) {
    /** Receivable minus payable, in this currency only. */
    val netMinor: Long get() = receivableMinor - payableMinor
    val debtCount: Int get() = activeCount + overdueCount + settledCount
}
