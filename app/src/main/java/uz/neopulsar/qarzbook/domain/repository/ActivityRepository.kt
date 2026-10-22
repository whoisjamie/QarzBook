package uz.neopulsar.qarzbook.domain.repository

import uz.neopulsar.qarzbook.domain.model.ActivityEvent
import kotlinx.coroutines.flow.Flow

/** Durable local history of everything that happened in the ledger. */
interface ActivityRepository {

    fun observeActivity(): Flow<List<ActivityEvent>>

    fun observeActivityForDebt(debtId: Long): Flow<List<ActivityEvent>>
}
