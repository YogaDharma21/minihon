package eu.kanade.presentation.more.settings.screen

import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.jupiter.api.Test
import tachiyomi.domain.library.service.LibraryPreferences
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.Instant

class LibraryUpdateTimeSubtitleTest {

    private val timeZone = TimeZone.UTC
    private val formatter24h = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val formatter12h = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

    private fun relativeDayLabel(today: LocalDate): (LocalDate) -> String = { target ->
        when (target.toEpochDays() - today.toEpochDays()) {
            0L -> "Today"
            1L -> "Tomorrow"
            else -> target.toString()
        }
    }

    private fun nextRunTemplate(slots: String, nextRun: String): String = "$slots (Next: $nextRun)"

    @Test
    fun `flexible mode returns flexible label`() {
        val now = Instant.parse("2026-03-10T08:00:00Z")

        val subtitle = formatUpdateTimeSubtitle(
            interval = 24,
            timeMinutes = LibraryPreferences.AUTO_UPDATE_TIME_FLEXIBLE,
            flexibleLabel = "Flexible",
            timeFormatter = formatter24h,
            formatDate = relativeDayLabel(LocalDate(2026, 3, 10)),
            formatNextRun = ::nextRunTemplate,
            now = now,
            timeZone = timeZone,
        )

        subtitle shouldBe "Flexible"
    }

    @Test
    fun `24h daily pinned formats single slot and next run today when upcoming`() {
        val now = Instant.parse("2026-03-10T08:00:00Z")

        val subtitle = formatUpdateTimeSubtitle(
            interval = 24,
            timeMinutes = 9 * 60 + 30,
            flexibleLabel = "Flexible",
            timeFormatter = formatter24h,
            formatDate = relativeDayLabel(LocalDate(2026, 3, 10)),
            formatNextRun = ::nextRunTemplate,
            now = now,
            timeZone = timeZone,
        )

        subtitle shouldBe "09:30 (Next: Today 09:30)"
    }

    @Test
    fun `24h daily pinned formats next run tomorrow when anchor already passed`() {
        val now = Instant.parse("2026-03-10T10:00:00Z")

        val subtitle = formatUpdateTimeSubtitle(
            interval = 24,
            timeMinutes = 9 * 60 + 30,
            flexibleLabel = "Flexible",
            timeFormatter = formatter24h,
            formatDate = relativeDayLabel(LocalDate(2026, 3, 10)),
            formatNextRun = ::nextRunTemplate,
            now = now,
            timeZone = timeZone,
        )

        subtitle shouldBe "09:30 (Next: Tomorrow 09:30)"
    }

    @Test
    fun `12h dual-slot pinned formats both slots in chronological order with 24h formatter`() {
        val now = Instant.parse("2026-03-10T10:00:00Z")

        val subtitle = formatUpdateTimeSubtitle(
            interval = 12,
            timeMinutes = 20 * 60 + 15,
            flexibleLabel = "Flexible",
            timeFormatter = formatter24h,
            formatDate = relativeDayLabel(LocalDate(2026, 3, 10)),
            formatNextRun = ::nextRunTemplate,
            now = now,
            timeZone = timeZone,
        )

        subtitle shouldBe "08:15, 20:15 (Next: Today 20:15)"
    }

    @Test
    fun `12h formatter formats AM and PM slots and next run`() {
        val now = Instant.parse("2026-03-10T10:00:00Z")

        val subtitle = formatUpdateTimeSubtitle(
            interval = 12,
            timeMinutes = 20 * 60 + 15,
            flexibleLabel = "Flexible",
            timeFormatter = formatter12h,
            formatDate = relativeDayLabel(LocalDate(2026, 3, 10)),
            formatNextRun = ::nextRunTemplate,
            now = now,
            timeZone = timeZone,
        )

        subtitle shouldBe "8:15 AM, 8:15 PM (Next: Today 8:15 PM)"
    }
}
