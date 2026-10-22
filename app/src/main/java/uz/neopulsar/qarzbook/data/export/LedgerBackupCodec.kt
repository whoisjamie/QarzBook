package uz.neopulsar.qarzbook.data.export

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Converts the ledger into a plain JSON document and back.
 *
 * Only the platform JSON library is used, the app therefore stays free of additional dependencies
 * and the exported file stays readable in any text editor.
 */
object LedgerBackupCodec {

    const val FORMAT = "qarzbook-backup"
    const val VERSION = 1

    /** Serializes [backup] into a pretty printed JSON document. */
    fun encode(backup: LedgerBackup, exportedAt: Long = System.currentTimeMillis()): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", VERSION)
        root.put("exportedAt", exportedAt)

        val people = JSONArray()
        backup.people.forEach { person ->
            people.put(
                JSONObject().apply {
                    put("name", person.name)
                    put("phone", person.phone ?: JSONObject.NULL)
                    put("note", person.note ?: JSONObject.NULL)
                },
            )
        }
        root.put("people", people)

        val debts = JSONArray()
        backup.debts.forEach { debt ->
            debts.put(
                JSONObject().apply {
                    put("personIndex", debt.personIndex)
                    put("direction", debt.direction.name)
                    put("currency", debt.currency.code)
                    put("principalMinor", debt.principalMinor)
                    put("createdOn", debt.createdOn.toString())
                    put("dueOn", debt.dueOn?.toString() ?: JSONObject.NULL)
                    put("note", debt.note ?: JSONObject.NULL)
                },
            )
        }
        root.put("debts", debts)

        val repayments = JSONArray()
        backup.repayments.forEach { repayment ->
            repayments.put(
                JSONObject().apply {
                    put("debtIndex", repayment.debtIndex)
                    put("amountMinor", repayment.amountMinor)
                    put("paidOn", repayment.paidOn.toString())
                    put("note", repayment.note ?: JSONObject.NULL)
                },
            )
        }
        root.put("repayments", repayments)

        return root.toString(2)
    }

    /**
     * Parses a backup document.
     *
     * @throws BackupFormatException when the document is not a QarzBook backup or is damaged.
     */
    fun decode(text: String): LedgerBackup {
        val root = try {
            JSONObject(text)
        } catch (error: JSONException) {
            throw BackupFormatException("The file is not a valid JSON document")
        }

        val format = root.optString("format")
        if (format != FORMAT) {
            throw BackupFormatException("Unexpected backup format: $format")
        }
        val version = root.optInt("version", 1)
        if (version > VERSION) {
            throw BackupFormatException("Unsupported backup version: $version")
        }

        val people = root.optJSONArray("people")?.let { array ->
            (0 until array.length()).map { index ->
                val item = array.optJSONObject(index)
                    ?: throw BackupFormatException("Damaged person entry")
                BackupPerson(
                    name = item.optString("name").takeIf { it.isNotBlank() }
                        ?: throw BackupFormatException("A person without a name"),
                    phone = item.optNullableString("phone"),
                    note = item.optNullableString("note"),
                )
            }
        }.orEmpty()

        val debts = root.optJSONArray("debts")?.let { array ->
            (0 until array.length()).map { index ->
                val item = array.optJSONObject(index)
                    ?: throw BackupFormatException("Damaged debt entry")
                BackupDebt(
                    personIndex = item.optInt("personIndex", -1),
                    direction = item.optString("direction").toDirection()
                        ?: throw BackupFormatException("Unknown direction"),
                    currency = item.optString("currency").toCurrency()
                        ?: throw BackupFormatException("Unknown currency"),
                    principalMinor = item.optLong("principalMinor", 0L),
                    createdOn = item.optString("createdOn").toLocalDate()
                        ?: throw BackupFormatException("Unknown creation date"),
                    dueOn = item.optNullableString("dueOn")?.toLocalDate(),
                    note = item.optNullableString("note"),
                )
            }
        }.orEmpty()

        val repayments = root.optJSONArray("repayments")?.let { array ->
            (0 until array.length()).map { index ->
                val item = array.optJSONObject(index)
                    ?: throw BackupFormatException("Damaged repayment entry")
                BackupRepayment(
                    debtIndex = item.optInt("debtIndex", -1),
                    amountMinor = item.optLong("amountMinor", 0L),
                    paidOn = item.optString("paidOn").toLocalDate()
                        ?: throw BackupFormatException("Unknown payment date"),
                    note = item.optNullableString("note"),
                )
            }
        }.orEmpty()

        return LedgerBackup(people = people, debts = debts, repayments = repayments)
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

    private fun String.toDirection(): DebtDirection? =
        DebtDirection.entries.firstOrNull { it.name == this }

    private fun String.toCurrency(): Currency? =
        Currency.fromCode(this)

    private fun String.toLocalDate(): LocalDate? = try {
        LocalDate.parse(this)
    } catch (_: DateTimeParseException) {
        null
    }
}
