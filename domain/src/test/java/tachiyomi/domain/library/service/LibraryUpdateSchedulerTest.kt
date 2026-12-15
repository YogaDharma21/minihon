package tachiyomi.domain.library.service

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@Execution(ExecutionMode.CONCURRENT)
class LibraryUpdateSchedulerTest {

    private val utc = TimeZone.UTC
    private val newYork = TimeZone.of("America/New_York")

    @Test
    fun `slotsForDay returns two sorted slots for 12h interval including wraparound`() {
        LibraryUpdateScheduler.slotsForDay(12, 7 * 60) shouldBe listOf(7 * 60, 19 * 60)
        LibraryUpdateScheduler.slotsForDay(12, 22 * 60) shouldBe listOf(10 * 60, 22 * 60)
        LibraryUpdateScheduler.slotsForDay(12, 0) shouldBe listOf(0, 12 * 60)
    }

    @Test
    fun `slotsForDay returns single slot for 24h and multi-day intervals`() {
        LibraryUpdateScheduler.slotsForDay(24, 7 * 60) shouldBe listOf(7 * 60)
        LibraryUpdateScheduler.slotsForDay(48, 22 * 60) shouldBe listOf(22 * 60)
        LibraryUpdateScheduler.slotsForDay(72, 0) shouldBe listOf(0)
        LibraryUpdateScheduler.slotsForDay(168, 1439) shouldBe listOf(1439)
    }

    @Test
    fun `invalid intervalHours or anchorMinuteOfDay throws IllegalArgumentException`() {
        shouldThrow<IllegalArgumentException> {
            LibraryUpdateScheduler.slotsForDay(0, 0)
        }
        shouldThrow<IllegalArgumentException> {
            LibraryUpdateScheduler.slotsForDay(-12, 0)
        }
        shouldThrow<IllegalArgumentException> {
            LibraryUpdateScheduler.slotsForDay(24, -1)
        }
        shouldThrow<IllegalArgumentException> {
            LibraryUpdateScheduler.slotsForDay(24, 1440)
        }
        shouldThrow<IllegalArgumentException> {
            LibraryUpdateScheduler.nextRun(utcInstant("2026-03-01T00:00:00"), 0, 0, utc)
        }
        shouldThrow<IllegalArgumentException> {
            LibraryUpdateScheduler.nextRun(utcInstant("2026-03-01T00:00:00"), 24, -1, utc)
        }
    }

    @Test
    fun `12h interval selects next dual slot and advances when now matches slot`() {
        val anchor = 7 * 60 // 07:00 and 19:00

        LibraryUpdateScheduler.nextRun(
            now = utcInstant("2026-03-01T06:59:59"),
            intervalHours = 12,
            anchorMinuteOfDay = anchor,
            timeZone = utc,
        ) shouldBe utcInstant("2026-03-01T07:00:00")

        // Exact slot time must advance so initialDelay > 0
        LibraryUpdateScheduler.nextRun(
            now = utcInstant("2026-03-01T07:00:00"),
            intervalHours = 12,
            anchorMinuteOfDay = anchor,
            timeZone = utc,
        ) shouldBe utcInstant("2026-03-01T19:00:00")

        LibraryUpdateScheduler.nextRun(
            now = utcInstant("2026-03-01T20:00:00"),
            intervalHours = 12,
            anchorMinuteOfDay = anchor,
            timeZone = utc,
        ) shouldBe utcInstant("2026-03-02T07:00:00")
    }

    @Test
    fun `12h wraparound anchor 22 00 schedules 10 00 and 22 00 across day boundary`() {
        val anchor = 22 * 60

        LibraryUpdateScheduler.nextRun(
            now = utcInstant("2026-03-01T09:00:00"),
            intervalHours = 12,
            anchorMinuteOfDay = anchor,
            timeZone = utc,
        ) shouldBe utcInstant("2026-03-01T10:00:00")

        LibraryUpdateScheduler.nextRun(
            now = utcInstant("2026-03-01T10:00:00"),
            intervalHours = 12,
            anchorMinuteOfDay = anchor,
            timeZone = utc,
        ) shouldBe utcInstant("2026-03-01T22:00:00")

        LibraryUpdateScheduler.nextRun(
            now = utcInstant("2026-03-01T22:00:00"),
            intervalHours = 12,
            anchorMinuteOfDay = anchor,
            timeZone = utc,
            isReschedule = true,
        ) shouldBe utcInstant("2026-03-02T10:00:00")
    }

    @Test
    fun `24h 48h 72h and 168h intervals differentiate initial schedule from reschedule`() {
        val anchor = 7 * 60
        val beforeAnchor = utcInstant("2026-03-01T06:00:00")
        val atAnchor = utcInstant("2026-03-01T07:00:00")

        // Initial schedules pick earliest upcoming anchor
        listOf(24, 48, 72, 168).forEach { interval ->
            LibraryUpdateScheduler.nextRun(
                now = beforeAnchor,
                intervalHours = interval,
                anchorMinuteOfDay = anchor,
                timeZone = utc,
                isReschedule = false,
            ) shouldBe utcInstant("2026-03-01T07:00:00")

            LibraryUpdateScheduler.nextRun(
                now = atAnchor,
                intervalHours = interval,
                anchorMinuteOfDay = anchor,
                timeZone = utc,
                isReschedule = false,
            ) shouldBe utcInstant("2026-03-02T07:00:00")
        }

        // Reschedules advance by full interval days
        LibraryUpdateScheduler.nextRun(
            now = atAnchor,
            intervalHours = 24,
            anchorMinuteOfDay = anchor,
            timeZone = utc,
            isReschedule = true,
        ) shouldBe utcInstant("2026-03-02T07:00:00")

        LibraryUpdateScheduler.nextRun(
            now = atAnchor,
            intervalHours = 48,
            anchorMinuteOfDay = anchor,
            timeZone = utc,
            isReschedule = true,
        ) shouldBe utcInstant("2026-03-03T07:00:00")

        LibraryUpdateScheduler.nextRun(
            now = atAnchor,
            intervalHours = 72,
            anchorMinuteOfDay = anchor,
            timeZone = utc,
            isReschedule = true,
        ) shouldBe utcInstant("2026-03-04T07:00:00")

        LibraryUpdateScheduler.nextRun(
            now = atAnchor,
            intervalHours = 168,
            anchorMinuteOfDay = anchor,
            timeZone = utc,
            isReschedule = true,
        ) shouldBe utcInstant("2026-03-08T07:00:00")
    }

    @Test
    fun `reschedule 60s grace boundary skips slots within 60s and keeps slots at +61s`() {
        val anchor = 7 * 60
        val slot = utcInstant("2026-03-01T07:00:00")

        // +59s away -> skipped
        LibraryUpdateScheduler.nextRun(
            now = slot - 59.seconds,
            intervalHours = 24,
            anchorMinuteOfDay = anchor,
            timeZone = utc,
            isReschedule = true,
        ) shouldBe utcInstant("2026-03-02T07:00:00")

        LibraryUpdateScheduler.nextRun(
            now = slot - 59.seconds,
            intervalHours = 12,
            anchorMinuteOfDay = anchor,
            timeZone = utc,
            isReschedule = true,
        ) shouldBe utcInstant("2026-03-01T19:00:00")

        // Exact 60s boundary -> skipped
        LibraryUpdateScheduler.nextRun(
            now = slot - 60.seconds,
            intervalHours = 24,
            anchorMinuteOfDay = anchor,
            timeZone = utc,
            isReschedule = true,
        ) shouldBe utcInstant("2026-03-02T07:00:00")

        // +61s away -> kept
        LibraryUpdateScheduler.nextRun(
            now = slot - 61.seconds,
            intervalHours = 24,
            anchorMinuteOfDay = anchor,
            timeZone = utc,
            isReschedule = true,
        ) shouldBe slot

        LibraryUpdateScheduler.nextRun(
            now = slot - 61.seconds,
            intervalHours = 12,
            anchorMinuteOfDay = anchor,
            timeZone = utc,
            isReschedule = true,
        ) shouldBe slot
    }

    @Test
    fun `DST spring-forward gap resolves cleanly without crash`() {
        // America/New_York springs forward on 2026-03-08 at 02:00 -> 03:00
        val anchor = 2 * 60 + 30
        val beforeGap = LocalDateTime.parse("2026-03-08T01:00:00").toInstant(newYork)

        val scheduled = LibraryUpdateScheduler.nextRun(
            now = beforeGap,
            intervalHours = 24,
            anchorMinuteOfDay = anchor,
            timeZone = newYork,
        )

        scheduled shouldBe LocalDateTime.parse("2026-03-08T02:30:00").toInstant(newYork)

        val next = LibraryUpdateScheduler.nextRun(
            now = scheduled,
            intervalHours = 24,
            anchorMinuteOfDay = anchor,
            timeZone = newYork,
            isReschedule = true,
        )

        next shouldBe LocalDateTime.parse("2026-03-09T02:30:00").toInstant(newYork)
    }

    @Test
    fun `DST fall-back overlap resolves to earlier offset once without double-triggering`() {
        // America/New_York falls back on 2026-11-01 at 02:00 -> 01:00 (01:30 occurs at 05:30Z and 06:30Z)
        val anchor = 1 * 60 + 30
        val first0130Utc = Instant.parse("2026-11-01T05:30:00Z")
        val second0115Utc = Instant.parse("2026-11-01T06:15:00Z")
        val nextDay0130Utc = Instant.parse("2026-11-02T06:30:00Z")

        val beforeOverlap = Instant.parse("2026-11-01T05:00:00Z")
        LibraryUpdateScheduler.nextRun(
            now = beforeOverlap,
            intervalHours = 24,
            anchorMinuteOfDay = anchor,
            timeZone = newYork,
        ) shouldBe first0130Utc

        // Rescheduling from the first 01:30 must jump to next day instead of the repeated 01:30
        LibraryUpdateScheduler.nextRun(
            now = first0130Utc,
            intervalHours = 24,
            anchorMinuteOfDay = anchor,
            timeZone = newYork,
            isReschedule = true,
        ) shouldBe nextDay0130Utc

        // Even during the repeated 01:xx hour after the first 01:30 passed, it must not re-trigger today
        LibraryUpdateScheduler.nextRun(
            now = second0115Utc,
            intervalHours = 24,
            anchorMinuteOfDay = anchor,
            timeZone = newYork,
            isReschedule = false,
        ) shouldBe nextDay0130Utc
    }

    private fun utcInstant(isoLocalDateTime: String): Instant {
        return LocalDateTime.parse(isoLocalDateTime).toInstant(utc)
    }
}
