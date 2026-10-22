package uz.neopulsar.qarzbook.data.db.relation

import androidx.room.Embedded
import androidx.room.Relation
import uz.neopulsar.qarzbook.data.db.entity.DebtEntity
import uz.neopulsar.qarzbook.data.db.entity.PersonEntity
import uz.neopulsar.qarzbook.data.db.entity.RepaymentEntity

/** A debt together with its owner and its repayments. */
data class DebtWithDetails(
    @Embedded
    val debt: DebtEntity,
    @Relation(parentColumn = "personId", entityColumn = "id")
    val person: PersonEntity,
    @Relation(parentColumn = "id", entityColumn = "debtId")
    val repayments: List<RepaymentEntity>,
)
