package uz.neopulsar.qarzbook.domain.model

/**
 * Supported currencies. The ISO 4217 [code] is what gets persisted; [fractionDigits] defines the
 * number of minor units (UZS = 0, USD/EUR = 2).
 *
 * Currencies are never mixed: totals, balances and charts are always grouped per currency and
 * are never summed across currencies.
 */
enum class Currency(val code: String, val fractionDigits: Int) {
    UZS("UZS", 0),
    USD("USD", 2),
    EUR("EUR", 2),
    ;

    /** Multiplier converting minor units into major units. */
    val minorUnitFactor: Long get() = when (fractionDigits) {
        0 -> 1L
        1 -> 10L
        2 -> 100L
        else -> error("Unsupported fraction digit count: $fractionDigits")
    }

    companion object {
        val default: Currency = UZS

        /** Every currency the app supports, in presentation order. */
        val supported: List<Currency> = entries

        fun fromCode(code: String): Currency? = entries.firstOrNull { it.code == code }
    }
}
