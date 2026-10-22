package uz.neopulsar.qarzbook.domain.model

/** A person the user lends money to or borrows money from. */
data class Person(
    val id: Long = 0L,
    val name: String,
    val phone: String? = null,
    val note: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)
