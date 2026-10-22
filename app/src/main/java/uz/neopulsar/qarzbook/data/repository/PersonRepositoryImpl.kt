package uz.neopulsar.qarzbook.data.repository

import androidx.room.withTransaction
import uz.neopulsar.qarzbook.data.db.QarzBookDatabase
import uz.neopulsar.qarzbook.data.db.entity.ActivityEventEntity
import uz.neopulsar.qarzbook.data.mapper.toDomain
import uz.neopulsar.qarzbook.data.mapper.toEntity
import uz.neopulsar.qarzbook.domain.debt.DebtValidator
import uz.neopulsar.qarzbook.domain.model.ActivityType
import uz.neopulsar.qarzbook.domain.model.Person
import uz.neopulsar.qarzbook.domain.repository.InvalidDebtOperation
import uz.neopulsar.qarzbook.domain.repository.PersonHasDebts
import uz.neopulsar.qarzbook.domain.repository.PersonRepository
import uz.neopulsar.qarzbook.domain.repository.RecordNotFound
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject

class PersonRepositoryImpl @Inject constructor(
    private val database: QarzBookDatabase,
    private val clock: Clock,
) : PersonRepository {

    private val personDao = database.personDao()
    private val debtDao = database.debtDao()
    private val activityEventDao = database.activityEventDao()

    override fun observePeople(): Flow<List<Person>> =
        personDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observePerson(personId: Long): Flow<Person?> =
        personDao.observeById(personId).map { it?.toDomain() }

    override suspend fun getPerson(personId: Long): Person? = personDao.getById(personId)?.toDomain()

    override suspend fun upsertPerson(person: Person): Long {
        val name = person.name.trim()
        DebtValidator.validatePersonName(name)?.let { throw InvalidDebtOperation(it) }
        val now = clock.millis()
        return database.withTransaction {
            if (person.id == 0L) {
                val id = personDao.insert(
                    person.copy(name = name, createdAt = now, updatedAt = now).toEntity(),
                )
                activityEventDao.insert(
                    ActivityEventEntity(
                        type = ActivityType.PERSON_CREATED.name,
                        personId = id,
                        personName = name,
                        occurredAt = now,
                    ),
                )
                id
            } else {
                val existing = personDao.getById(person.id)
                    ?: throw RecordNotFound("Person $person.id does not exist")
                personDao.update(
                    existing.copy(
                        name = name,
                        phone = person.phone?.trim()?.takeIf(String::isNotEmpty),
                        note = person.note?.trim()?.takeIf(String::isNotEmpty),
                        updatedAt = now,
                    ),
                )
                activityEventDao.insert(
                    ActivityEventEntity(
                        type = ActivityType.PERSON_UPDATED.name,
                        personId = person.id,
                        personName = name,
                        occurredAt = now,
                    ),
                )
                person.id
            }
        }
    }

    override suspend fun deletePerson(personId: Long, deleteDebts: Boolean) {
        database.withTransaction {
            val person = personDao.getById(personId)
                ?: throw RecordNotFound("Person $personId does not exist")
            val debtCount = personDao.countDebts(personId)
            if (debtCount > 0 && !deleteDebts) {
                throw PersonHasDebts(debtCount)
            }
            if (debtCount > 0) {
                debtDao.getByPerson(personId).forEach { debtDao.delete(it) }
            }
            personDao.delete(person)
            activityEventDao.insert(
                ActivityEventEntity(
                    type = ActivityType.PERSON_DELETED.name,
                    personId = personId,
                    personName = person.name,
                    note = if (debtCount > 0) "Removed $debtCount debt(s)" else null,
                    occurredAt = clock.millis(),
                ),
            )
        }
    }
}
