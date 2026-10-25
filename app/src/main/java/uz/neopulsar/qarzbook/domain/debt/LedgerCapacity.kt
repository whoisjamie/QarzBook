package uz.neopulsar.qarzbook.domain.debt

import uz.neopulsar.qarzbook.domain.model.Currency

/** A currency's total principal bounds every possible balance and repayment aggregate. */
object LedgerCapacity {
    fun fits(amounts: Iterable<Pair<Currency, Long>>): Boolean {
        val totals = mutableMapOf<Currency, Long>()
        return try {
            amounts.forEach { (currency, amount) ->
                if (amount < 0) return false
                totals[currency] = Math.addExact(totals[currency] ?: 0L, amount)
            }
            true
        } catch (_: ArithmeticException) { false }
    }
}
