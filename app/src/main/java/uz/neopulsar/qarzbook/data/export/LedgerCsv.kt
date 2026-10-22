package uz.neopulsar.qarzbook.data.export

import uz.neopulsar.qarzbook.domain.debt.DebtCalculator
import uz.neopulsar.qarzbook.domain.model.Debt
import uz.neopulsar.qarzbook.domain.model.Person

/**
 * Renders the ledger as a CSV table.
 *
 * The table contains one row per person, per debt and per payment. Every cell is quoted, therefore
 * names and notes containing commas or quotes stay readable in every spreadsheet.
 */
object LedgerCsv {

    val HEADER: List<String> = listOf(
        "type",
        "person",
        "direction",
        "currency",
        "amount",
        "outstanding",
        "createdOn",
        "dueOn",
        "paidOn",
        "note",
    )

    /** Builds the whole CSV document. */
    fun encode(people: List<Person>, debts: List<Debt>): String {
        val builder = StringBuilder()
        // Byte order mark, so that spreadsheets detect UTF-8 correctly.
        builder.append('\uFEFF')
        builder.append(HEADER.joinToString(separator = ",")).append('\n')

        val names = people.associate { it.id to it.name }

        for (person in people) {
            builder.append(row(listOf("person", person.name)))
        }

        for (debt in debts) {
            val name = names[debt.personId].orEmpty()
            builder.append(
                row(
                    listOf(
                        "debt",
                        name,
                        debt.direction.name,
                        debt.currency.code,
                        debt.principalMinor.toString(),
                        DebtCalculator.outstandingMinor(debt).toString(),
                        debt.createdOn.toString(),
                        debt.dueOn?.toString().orEmpty(),
                        "",
                        debt.note.orEmpty(),
                    ),
                ),
            )
            for (repayment in debt.repayments) {
                builder.append(
                    row(
                        listOf(
                            "repayment",
                            name,
                            "",
                            debt.currency.code,
                            repayment.amountMinor.toString(),
                            "",
                            "",
                            "",
                            repayment.paidOn.toString(),
                            repayment.note.orEmpty(),
                        ),
                    ),
                )
            }
        }

        return builder.toString()
    }

    /** Quotes a single cell. */
    fun cell(value: String?): String {
        val text = value.orEmpty()
        return "\"" + text.replace("\"", "\"\"") + "\""
    }

    private fun row(cells: List<String>): String =
        cells.joinToString(separator = ",") { cell(it) } + "\n"
}
