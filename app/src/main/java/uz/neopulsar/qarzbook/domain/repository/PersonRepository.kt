package uz.neopulsar.qarzbook.domain.repository

import uz.neopulsar.qarzbook.domain.model.Person
import kotlinx.coroutines.flow.Flow

/** Read and write access to the people directory. */
interface PersonRepository {

    fun observePeople(): Flow<List<Person>>

    fun observePerson(personId: Long): Flow<Person?>

    suspend fun getPerson(personId: Long): Person?

    /** Creates or updates a person and returns its id. */
    suspend fun upsertPerson(person: Person): Long

    /**
     * Deletes a person.
     *
     * When [deleteDebts] is false and the person still owns debts, [PersonHasDebts] is thrown and
     * nothing is deleted, so debts are never silently orphaned.
     */
    suspend fun deletePerson(personId: Long, deleteDebts: Boolean)
}
