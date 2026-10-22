package uz.neopulsar.qarzbook.domain.model

/**
 * Direction of a debt, always expressed from the user's point of view.
 *
 * [LENT] – the other person owes the user money.
 * [BORROWED] – the user owes the other person money.
 */
enum class DebtDirection {
    LENT,
    BORROWED,
    ;

    val isLent: Boolean get() = this == LENT
}
