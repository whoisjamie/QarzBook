package uz.neopulsar.qarzbook.data.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.Debt
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import uz.neopulsar.qarzbook.domain.model.Person
import uz.neopulsar.qarzbook.domain.model.Repayment
import java.time.LocalDate

/** The CSV export has to stay readable for every spreadsheet. */
class LedgerCsvTest {

    private val people = listOf(
        Person(id = 1L, name = "Ali, Karim", phone = null, note = null),
        Person(id = 2L, name = "Sardor", phone = null, note = null),
    )

    private val debts = listOf(
        Debt(
            id = 10L,
            personId = 1L,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 500_000L,
            createdOn = LocalDate.of(2026, 1, 10),
            dueOn = LocalDate.of(2026, 2, 10),
            note = "Nasiya \"olgan\"",
            repayments = listOf(
                Repayment(
                    id = 100L,
                    debtId = 10L,
                    amountMinor = 200_000L,
                    paidOn = LocalDate.of(2026, 1, 20),
                ),
            ),
        ),
    )

    @Test
    fun `the header starts the document`() {
        val csv = LedgerCsv.encode(people, debts)
        val lines = csv.lines().filter { it.isNotBlank() }

        assertEquals(
            LedgerCsv.HEADER.joinToString(separator = ","),
            lines.first().removePrefix("\uFEFF"),
        )
    }

    @Test
    fun `every person, debt and payment gets a row`() {
        val csv = LedgerCsv.encode(people, debts)
        val lines = csv.lines().filter { it.isNotBlank() }

        // header + 2 people + 1 debt + 1 repayment
        assertEquals(5, lines.size)
        assertTrue(lines[1].contains("\"person\",\"Ali, Karim\""))
        assertTrue(lines[3].contains("\"debt\",\"Ali, Karim\",\"LENT\",\"UZS\",\"500000\",\"300000\""))
        assertTrue(lines[4].contains("\"repayment\",\"Ali, Karim\",\"\",\"UZS\",\"200000\""))
    }

    @Test
    fun `quotes inside a cell are doubled`() {
        assertEquals("\"a \"\"b\"\" c\"", LedgerCsv.cell("a \"b\" c"))
        assertEquals("\"\"", LedgerCsv.cell(null))
        assertEquals("\"\"", LedgerCsv.cell(""))
    }

    @Test
    fun `the outstanding amount is written for every debt`() {
        val csv = LedgerCsv.encode(people, debts)

        assertTrue("the remaining amount of 300000 is missing", csv.contains("\"300000\""))
    }
}
