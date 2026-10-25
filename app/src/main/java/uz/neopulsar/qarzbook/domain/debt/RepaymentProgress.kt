package uz.neopulsar.qarzbook.domain.debt

import java.math.BigInteger

/** Exact integer arithmetic; conversion to Float happens only when drawing a progress bar. */
object RepaymentProgress {
    fun percent(repaid: Long, principal: Long): Int = if (principal <= 0L) 0 else
        BigInteger.valueOf(repaid.coerceIn(0L, principal)).multiply(BigInteger.valueOf(100))
            .divide(BigInteger.valueOf(principal)).toInt()

    /** Presets round down to a whole minor unit and never exceed the outstanding balance. */
    fun portion(outstanding: Long, percent: Int): Long =
        BigInteger.valueOf(outstanding.coerceAtLeast(0L)).multiply(BigInteger.valueOf(percent.coerceIn(0, 100).toLong()))
            .divide(BigInteger.valueOf(100)).toLong()
}
