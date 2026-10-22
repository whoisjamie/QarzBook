package uz.neopulsar.qarzbook.domain.model

import java.time.LocalDate

/** A single repayment (partial or full) recorded against a debt. */
data class Repayment(
    val id: Long = 0L,
    val debtId: Long,
    /** Always in the currency of the parent debt. */
    val amountMinor: Long,
    val paidOn: LocalDate,
    val note: String? = null,
    val createdAt: Long = 0L,
)
