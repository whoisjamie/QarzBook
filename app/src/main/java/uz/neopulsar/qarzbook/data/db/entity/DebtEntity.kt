package uz.neopulsar.qarzbook.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "debts",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["personId"]),
        Index(value = ["currencyCode"]),
        Index(value = ["dueOnEpochDay"]),
    ],
)
data class DebtEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val personId: Long,
    /** [uz.neopulsar.qarzbook.domain.model.DebtDirection] name. */
    val direction: String,
    /** ISO 4217 code, never converted. */
    val currencyCode: String,
    /** Positive principal in minor units of [currencyCode]. */
    val principalMinor: Long,
    val createdOnEpochDay: Long,
    val dueOnEpochDay: Long?,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
)
