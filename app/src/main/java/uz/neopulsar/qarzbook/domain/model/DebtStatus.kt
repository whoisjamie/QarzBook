package uz.neopulsar.qarzbook.domain.model

/**
 * Derived status of a debt. Never persisted: it is always recomputed from the outstanding
 * amount and the current local date so it can never become stale.
 */
enum class DebtStatus {
    /** Balance is still outstanding and the due date has not passed. */
    ACTIVE,

    /** Balance is still outstanding but the due date is earlier than today. */
    OVERDUE,

    /** Balance is fully repaid. Overrides [OVERDUE]. */
    SETTLED,
    ;

    val isSettled: Boolean get() = this == SETTLED
    val isOverdue: Boolean get() = this == OVERDUE
    val isActive: Boolean get() = this == ACTIVE
}
