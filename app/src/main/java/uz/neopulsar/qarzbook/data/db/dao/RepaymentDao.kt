package uz.neopulsar.qarzbook.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import uz.neopulsar.qarzbook.data.db.entity.RepaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RepaymentDao {

    @Query("SELECT * FROM repayments WHERE debtId = :debtId ORDER BY paidOnEpochDay DESC, id DESC")
    fun observeByDebt(debtId: Long): Flow<List<RepaymentEntity>>

    @Query("SELECT * FROM repayments WHERE id = :repaymentId")
    suspend fun getById(repaymentId: Long): RepaymentEntity?

    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM repayments WHERE debtId = :debtId")
    suspend fun sumByDebt(debtId: Long): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(repayment: RepaymentEntity): Long

    @Update
    suspend fun update(repayment: RepaymentEntity)

    /** Removes every payment. Only used by the backup restore. */
    @Query("DELETE FROM repayments")
    suspend fun deleteAll()

    @Query("DELETE FROM repayments WHERE id = :repaymentId")
    suspend fun deleteById(repaymentId: Long)
}
