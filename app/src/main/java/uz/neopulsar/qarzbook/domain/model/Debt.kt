package uz.neopulsar.qarzbook.domain.model

import java.time.LocalDate

/**
 * A debt between the user and [personId].
 *
 * Money is always stored as integer minor units of [currency] (UZS = 0 digits, USD/EUR = 2 digits).
 */
data class Debt(
    val id: Long = 0L,
    val personId: Long,
    val direction: DebtDirection,
    val currency: Currency,
    /** Positive principal amount in minor units. */
    val principalMinor: Long,
    val createdOn: LocalDate,
    val dueOn: LocalDate? = null,
    val note: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val repayments: List<Repayment> = emptyList(),
)
