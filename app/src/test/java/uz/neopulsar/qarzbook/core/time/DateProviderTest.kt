package uz.neopulsar.qarzbook.core.time

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class DateProviderTest {
    @Test fun refreshFollowsMidnightAndTimeZoneChangesWithoutDatabaseWrites() {
        var instant = Instant.parse("2026-10-24T23:59:59Z")
        var zone = ZoneId.of("UTC")
        val clock = object : Clock() {
            override fun getZone() = zone
            override fun instant() = instant
            override fun withZone(zone: ZoneId) = Clock.fixed(instant, zone)
        }
        val dates = DateProvider(clock)
        assertEquals(LocalDate.of(2026, 10, 24), dates.today.value)
        instant = instant.plusSeconds(2)
        dates.refresh()
        assertEquals(LocalDate.of(2026, 10, 25), dates.today.value)
        zone = ZoneId.of("America/Los_Angeles")
        dates.refresh()
        assertEquals(LocalDate.of(2026, 10, 24), dates.today.value)
    }
}
