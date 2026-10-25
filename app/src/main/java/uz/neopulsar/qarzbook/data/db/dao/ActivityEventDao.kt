package uz.neopulsar.qarzbook.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import uz.neopulsar.qarzbook.data.db.entity.ActivityEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityEventDao {

    @Query("SELECT * FROM activity_events ORDER BY id")
    suspend fun getAll(): List<ActivityEventEntity>



    @Query("SELECT * FROM activity_events ORDER BY occurredAt DESC, id DESC")
    fun observeAll(): Flow<List<ActivityEventEntity>>

    @Query("SELECT * FROM activity_events WHERE debtId = :debtId ORDER BY occurredAt DESC, id DESC")
    fun observeForDebt(debtId: Long): Flow<List<ActivityEventEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(event: ActivityEventEntity): Long

    /** Removes the whole history. Only used by the backup restore. */
    @Query("DELETE FROM activity_events")
    suspend fun deleteAll()
}
