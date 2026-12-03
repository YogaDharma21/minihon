package tachiyomi.domain.library.service

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

object LibraryUpdateScheduler {

    private const val MINUTES_PER_DAY = 1440
    private val RESCHEDULE_GRACE = 60.seconds

    fun slotsForDay(intervalHours: Int, anchorMinuteOfDay: Int): List<Int> {
        validateInputs(intervalHours, anchorMinuteOfDay)
        return if (intervalHours == 12) {
            listOf(anchorMinuteOfDay, (anchorMinuteOfDay + 720) % MINUTES_PER_DAY)
                .distinct()
                .sorted()
        } else {
            listOf(anchorMinuteOfDay)
        }
    }

    fun nextRun(
        now: Instant,
        intervalHours: Int,
        anchorMinuteOfDay: Int,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
        isReschedule: Boolean = false,
    ): Instant {
        validateInputs(intervalHours, anchorMinuteOfDay)

        val grace = if (isReschedule) RESCHEDULE_GRACE else 0.seconds
        val threshold = now + grace
        val today = now.toLocalDateTime(timeZone).date

        if (intervalHours == 12) {
            val slots = slotsForDay(intervalHours, anchorMinuteOfDay)
            return (-1..2)
                .asSequence()
                .map { offset -> today.plus(DatePeriod(days = offset)) }
                .flatMap { date -> slots.asSequence().map { mins -> date.toInstantAtMinute(mins, timeZone) } }
                .sorted()
                .first { it > threshold }
        }

        val intervalDays = (intervalHours / 24).coerceAtLeast(1)
        val earliestDate = (-1..2)
            .asSequence()
            .map { offset -> today.plus(DatePeriod(days = offset)) }
            .first { date -> date.toInstantAtMinute(anchorMinuteOfDay, timeZone) > threshold }

        val targetDate = if (isReschedule) {
            earliestDate.plus(DatePeriod(days = intervalDays - 1))
        } else {
            earliestDate
        }
        return targetDate.toInstantAtMinute(anchorMinuteOfDay, timeZone)
    }

    private fun LocalDate.toInstantAtMinute(minuteOfDay: Int, timeZone: TimeZone): Instant {
        return atTime(minuteOfDay / 60, minuteOfDay % 60).toInstant(timeZone)
    }

    private fun validateInputs(intervalHours: Int, anchorMinuteOfDay: Int) {
        require(intervalHours > 0) { "intervalHours must be positive: $intervalHours" }
        require(anchorMinuteOfDay in 0 until MINUTES_PER_DAY) {
            "anchorMinuteOfDay must be in 0..1439: $anchorMinuteOfDay"
        }
    }
}
