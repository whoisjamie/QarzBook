package uz.neopulsar.qarzbook.core.time

import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Refresh on foreground entry and while visible, so date-derived statuses never depend on a DB write. */
@Singleton
class DateProvider @Inject constructor(private val clock: Clock) {
    private val date = MutableStateFlow(LocalDate.now(clock))
    val today = date.asStateFlow()
    fun refresh() { date.value = LocalDate.now(clock) }
}
