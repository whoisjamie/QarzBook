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
    const val VERSION = 2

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
                    put("id", person.id)
                    put("createdAt", person.createdAt ?: JSONObject.NULL)
                    put("updatedAt", person.updatedAt ?: JSONObject.NULL)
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
                    put("id", debt.id)
                    put("createdAt", debt.createdAt ?: JSONObject.NULL)
                    put("updatedAt", debt.updatedAt ?: JSONObject.NULL)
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
                    put("id", repayment.id)
                    put("createdAt", repayment.createdAt ?: JSONObject.NULL)
                    put("updatedAt", repayment.updatedAt ?: JSONObject.NULL)
                },
            )
        }
        root.put("repayments", repayments)

        root.put("includesHistory", backup.includesHistory)
        root.put("activity", JSONArray().apply {
            backup.activity.forEach { event -> put(JSONObject().apply {
                put("id", event.id); put("type", event.type)
                put("debtId", event.debtId ?: JSONObject.NULL); put("personId", event.personId ?: JSONObject.NULL)
                put("personName", event.personName); put("direction", event.direction ?: JSONObject.NULL)
                put("currencyCode", event.currencyCode ?: JSONObject.NULL); put("amountMinor", event.amountMinor ?: JSONObject.NULL)
                put("note", event.note ?: JSONObject.NULL); put("occurredAt", event.occurredAt)
            }) }
        })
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
        val version = root.exactLong("version")
        if (version !in 1L..VERSION.toLong()) {
            throw BackupFormatException("Unsupported backup version: $version")
        }

        val people = root.requiredArray("people").let { array ->
            (0 until array.length()).map { index ->
                val item = array.optJSONObject(index)
                    ?: throw BackupFormatException("Damaged person entry")
                BackupPerson(
                    name = item.optString("name").takeIf { it.isNotBlank() }
                        ?: throw BackupFormatException("A person without a name"),
                    phone = item.optNullableString("phone"),
                    note = item.optNullableString("note"),
                    id = if (version >= 2) item.exactLong("id") else 0L,
                    createdAt = if (version >= 2) item.nullableLong("createdAt") else null,
                    updatedAt = if (version >= 2) item.nullableLong("updatedAt") else null,
                )
            }
        }

        val debts = root.requiredArray("debts").let { array ->
            (0 until array.length()).map { index ->
                val item = array.optJSONObject(index)
                    ?: throw BackupFormatException("Damaged debt entry")
                BackupDebt(
                    personIndex = item.exactIndex("personIndex"),
                    direction = item.optString("direction").toDirection()
                        ?: throw BackupFormatException("Unknown direction"),
                    currency = item.optString("currency").toCurrency()
                        ?: throw BackupFormatException("Unknown currency"),
                    principalMinor = item.exactLong("principalMinor"),
                    createdOn = item.optString("createdOn").toLocalDate()
                        ?: throw BackupFormatException("Unknown creation date"),
                    dueOn = item.optNullableString("dueOn")?.let { it.toLocalDate() ?: throw BackupFormatException("Invalid due date") },
                    note = item.optNullableString("note"),
                    id = if (version >= 2) item.exactLong("id") else 0L,
                    createdAt = if (version >= 2) item.nullableLong("createdAt") else null,
                    updatedAt = if (version >= 2) item.nullableLong("updatedAt") else null,
                )
            }
        }

        val repayments = root.requiredArray("repayments").let { array ->
            (0 until array.length()).map { index ->
                val item = array.optJSONObject(index)
                    ?: throw BackupFormatException("Damaged repayment entry")
                BackupRepayment(
                    debtIndex = item.exactIndex("debtIndex"),
                    amountMinor = item.exactLong("amountMinor"),
                    paidOn = item.optString("paidOn").toLocalDate()
                        ?: throw BackupFormatException("Unknown payment date"),
                    note = item.optNullableString("note"),
                    id = if (version >= 2) item.exactLong("id") else 0L,
                    createdAt = if (version >= 2) item.nullableLong("createdAt") else null,
                    updatedAt = if (version >= 2) item.nullableLong("updatedAt") else null,
                )
            }
        }

        val activity = if (version < 2) emptyList() else root.requiredArray("activity").let { array ->
            (0 until array.length()).map { index ->
                val item = array.optJSONObject(index) ?: throw BackupFormatException("Damaged history")
                val type = item.optString("type")
                if (uz.neopulsar.qarzbook.domain.model.ActivityType.entries.none { it.name == type }) throw BackupFormatException("Invalid event type")
                BackupActivity(item.exactLong("id"), type, item.nullableLong("debtId"), item.nullableLong("personId"), item.optString("personName"),
                    item.optNullableString("direction"), item.optNullableString("currencyCode"), item.nullableLong("amountMinor"), item.optNullableString("note"), item.exactLong("occurredAt"))
            }
        }
        return LedgerBackup(people, debts, repayments, activity, version >= 2 && root.optBoolean("includesHistory", false))
    }

    private fun JSONObject.requiredArray(key: String): JSONArray = optJSONArray(key) ?: throw BackupFormatException("Missing or invalid $key")
    private fun JSONObject.exactLong(key: String): Long {
        val raw = opt(key)
        if (raw !is Number || raw is Double || raw is Float) throw BackupFormatException("Invalid integer $key")
        return try { java.math.BigDecimal(raw.toString()).longValueExact() } catch (_: ArithmeticException) { throw BackupFormatException("Integer overflow") }
    }
    private fun JSONObject.nullableLong(key: String): Long? = if (isNull(key)) null else exactLong(key)
    private fun JSONObject.exactIndex(key: String): Int = exactLong(key).let {
        if (it !in 0..Int.MAX_VALUE.toLong()) throw BackupFormatException("Invalid reference")
        it.toInt()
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
