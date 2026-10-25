package uz.neopulsar.qarzbook.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import uz.neopulsar.qarzbook.data.db.entity.DebtEntity
import uz.neopulsar.qarzbook.data.db.relation.DebtWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtDao {

    @Transaction
    @Query("SELECT * FROM debts ORDER BY id")
    suspend fun getAllWithDetails(): List<DebtWithDetails>



    @Transaction
    @Query("SELECT * FROM debts ORDER BY createdAt DESC, id DESC")
    fun observeAllWithDetails(): Flow<List<DebtWithDetails>>

    @Transaction
    @Query("SELECT * FROM debts WHERE id = :debtId")
    fun observeByIdWithDetails(debtId: Long): Flow<DebtWithDetails?>

    @Transaction
    @Query("SELECT * FROM debts WHERE id = :debtId")
    suspend fun getByIdWithDetails(debtId: Long): DebtWithDetails?

    @Query("SELECT * FROM debts WHERE id = :debtId")
    suspend fun getById(debtId: Long): DebtEntity?

    @Query("SELECT * FROM debts WHERE personId = :personId ORDER BY createdAt DESC")
    suspend fun getByPerson(personId: Long): List<DebtEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(debt: DebtEntity): Long

    /** Removes every debt. The payments are removed by the foreign key. */
    @Query("DELETE FROM debts")
    suspend fun deleteAll()

    @Update
    suspend fun update(debt: DebtEntity)

    @Delete
    suspend fun delete(debt: DebtEntity)
}
