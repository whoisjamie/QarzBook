package uz.neopulsar.qarzbook.data.repository

import uz.neopulsar.qarzbook.data.db.QarzBookDatabase
import uz.neopulsar.qarzbook.data.mapper.toDomain
import uz.neopulsar.qarzbook.domain.model.ActivityEvent
import uz.neopulsar.qarzbook.domain.repository.ActivityRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ActivityRepositoryImpl @Inject constructor(
    database: QarzBookDatabase,
) : ActivityRepository {

    private val activityEventDao = database.activityEventDao()

    override fun observeActivity(): Flow<List<ActivityEvent>> =
        activityEventDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeActivityForDebt(debtId: Long): Flow<List<ActivityEvent>> =
        activityEventDao.observeForDebt(debtId).map { entities -> entities.map { it.toDomain() } }
}
