package uz.neopulsar.qarzbook.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Durable local audit trail. Balances are never derived from this table – it only records what
 * happened, so the financial state always comes from [DebtEntity] and [RepaymentEntity].
 */
@Entity(
    tableName = "activity_events",
    indices = [
        Index(value = ["occurredAt"]),
        Index(value = ["debtId"]),
        Index(value = ["personId"]),
    ],
)
data class ActivityEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    /** [uz.neopulsar.qarzbook.domain.model.ActivityType] name. */
    val type: String,
    val debtId: Long? = null,
    val personId: Long? = null,
    val personName: String = "",
    val direction: String? = null,
    val currencyCode: String? = null,
    val amountMinor: Long? = null,
    val note: String? = null,
    val occurredAt: Long,
)
