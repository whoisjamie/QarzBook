package uz.neopulsar.qarzbook.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import uz.neopulsar.qarzbook.data.db.dao.ActivityEventDao
import uz.neopulsar.qarzbook.data.db.dao.DebtDao
import uz.neopulsar.qarzbook.data.db.dao.PersonDao
import uz.neopulsar.qarzbook.data.db.dao.RepaymentDao
import uz.neopulsar.qarzbook.data.db.entity.ActivityEventEntity
import uz.neopulsar.qarzbook.data.db.entity.DebtEntity
import uz.neopulsar.qarzbook.data.db.entity.PersonEntity
import uz.neopulsar.qarzbook.data.db.entity.RepaymentEntity

@Database(
    entities = [
        PersonEntity::class,
        DebtEntity::class,
        RepaymentEntity::class,
        ActivityEventEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class QarzBookDatabase : RoomDatabase() {

    abstract fun personDao(): PersonDao

    abstract fun debtDao(): DebtDao

    abstract fun repaymentDao(): RepaymentDao

    abstract fun activityEventDao(): ActivityEventDao

    companion object {
        const val NAME = "qarzbook.db"
    }
}
