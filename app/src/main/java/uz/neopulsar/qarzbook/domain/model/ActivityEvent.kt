package uz.neopulsar.qarzbook.domain.model

/**
 * Durable audit trail of everything that happened in the ledger. Balances are never derived from
 * this log – it only records what happened, so the financial state always comes from the ledger
 * itself.
 */
data class ActivityEvent(
    val id: Long = 0L,
    val type: ActivityType,
    val debtId: Long? = null,
    val personId: Long? = null,
    /** Snapshot of the person name at the time of the event, for display purposes. */
    val personName: String = "",
    val direction: DebtDirection? = null,
    val currencyCode: String? = null,
    /** Amount associated with the event in minor units, when applicable. */
    val amountMinor: Long? = null,
    val note: String? = null,
    val occurredAt: Long = 0L,
)

enum class ActivityType {
    DEBT_CREATED,
    DEBT_UPDATED,
    DEBT_DELETED,
    REPAYMENT_ADDED,
    REPAYMENT_UPDATED,
    REPAYMENT_DELETED,
    DEBT_SETTLED,
    PERSON_CREATED,
    PERSON_UPDATED,
    PERSON_DELETED,
}
