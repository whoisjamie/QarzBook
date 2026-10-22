package uz.neopulsar.qarzbook.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "repayments",
    foreignKeys = [
        ForeignKey(
            entity = DebtEntity::class,
            parentColumns = ["id"],
            childColumns = ["debtId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["debtId"])],
)
data class RepaymentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val debtId: Long,
    /** Positive amount in minor units of the parent debt currency. */
    val amountMinor: Long,
    val paidOnEpochDay: Long,
    val note: String?,
    val createdAt: Long,
)
