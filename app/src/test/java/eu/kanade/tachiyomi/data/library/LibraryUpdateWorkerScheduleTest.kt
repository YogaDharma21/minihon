package eu.kanade.tachiyomi.data.library

import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.library.service.LibraryUpdateScheduler
import java.util.concurrent.TimeUnit
import kotlin.time.Instant

class LibraryUpdateWorkerScheduleTest {

    private val timeZone = TimeZone.UTC
    private val testConstraints = Constraints.Builder()
        .setRequiresCharging(true)
        .setRequiresBatteryNotLow(true)
        .build()

    @Test
    fun `disabled interval cancels auto and both exact works without enqueuing`() {
        val workManager = mockk<WorkManager>(relaxed = true)
        var constraintsBuilt = false

        LibraryUpdateWorker.scheduleAutoUpdate(
            workManager = workManager,
            interval = 0,
            timeMinutes = 9 * 60,
            restrictions = emptySet(),
            constraintsBuilder = {
                constraintsBuilt = true
                testConstraints
            },
        )

        constraintsBuilt shouldBe false
        verify(exactly = 1) { workManager.cancelUniqueWork(LibraryUpdateWorker.WORK_NAME_AUTO) }
        verify(exactly = 1) { workManager.cancelUniqueWork(LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_A) }
        verify(exactly = 1) { workManager.cancelUniqueWork(LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_B) }
        verify(exactly = 0) { workManager.enqueueUniquePeriodicWork(any(), any(), any()) }
        verify(exactly = 0) { workManager.enqueueUniqueWork(any(), any(), any<OneTimeWorkRequest>()) }
    }

    @Test
    fun `flexible mode cancels exact works and enqueues periodic work`() {
        val workManager = mockk<WorkManager>(relaxed = true)
        val requestSlot = slot<PeriodicWorkRequest>()

        LibraryUpdateWorker.scheduleAutoUpdate(
            workManager = workManager,
            interval = 12,
            timeMinutes = LibraryPreferences.AUTO_UPDATE_TIME_FLEXIBLE,
            restrictions = emptySet(),
            constraintsBuilder = { testConstraints },
        )

        verify(exactly = 1) { workManager.cancelUniqueWork(LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_A) }
        verify(exactly = 1) { workManager.cancelUniqueWork(LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_B) }
        verify(exactly = 0) { workManager.cancelUniqueWork(LibraryUpdateWorker.WORK_NAME_AUTO) }
        verify(exactly = 1) {
            workManager.enqueueUniquePeriodicWork(
                LibraryUpdateWorker.WORK_NAME_AUTO,
                ExistingPeriodicWorkPolicy.UPDATE,
                capture(requestSlot),
            )
        }
        verify(exactly = 0) { workManager.enqueueUniqueWork(any(), any(), any<OneTimeWorkRequest>()) }

        val request = requestSlot.captured
        request.tags shouldContain LibraryUpdateWorker.TAG
        request.tags shouldContain LibraryUpdateWorker.WORK_NAME_AUTO
        request.workSpec.intervalDuration shouldBe TimeUnit.HOURS.toMillis(12)
        request.workSpec.flexDuration shouldBe TimeUnit.MINUTES.toMillis(10)
        request.workSpec.backoffPolicy shouldBe BackoffPolicy.LINEAR
        request.workSpec.backoffDelayDuration shouldBe TimeUnit.MINUTES.toMillis(10)
        request.workSpec.constraints shouldBe testConstraints
    }

    @Test
    fun `pinned fresh schedule targets exact A, cancels periodic and stale exact B`() {
        val workManager = mockk<WorkManager>(relaxed = true)
        val requestSlot = slot<OneTimeWorkRequest>()
        val now = Instant.parse("2026-03-10T08:00:00Z")
        val timeMinutes = 9 * 60 + 30
        val expectedDelay = (
            LibraryUpdateScheduler.nextRun(now, 24, timeMinutes, timeZone, isReschedule = false) - now
            ).inWholeMilliseconds

        LibraryUpdateWorker.scheduleAutoUpdate(
            workManager = workManager,
            interval = 24,
            timeMinutes = timeMinutes,
            restrictions = emptySet(),
            now = now,
            timeZone = timeZone,
            excludeWorkName = null,
            isReschedule = false,
            constraintsBuilder = { testConstraints },
        )

        verify(exactly = 1) { workManager.cancelUniqueWork(LibraryUpdateWorker.WORK_NAME_AUTO) }
        verify(exactly = 1) { workManager.cancelUniqueWork(LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_B) }
        verify(exactly = 0) { workManager.cancelUniqueWork(LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_A) }
        verify(exactly = 1) {
            workManager.enqueueUniqueWork(
                LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_A,
                ExistingWorkPolicy.REPLACE,
                capture(requestSlot),
            )
        }
        verify(exactly = 0) { workManager.enqueueUniquePeriodicWork(any(), any(), any()) }

        val request = requestSlot.captured
        request.tags shouldContain LibraryUpdateWorker.TAG
        request.tags shouldContain LibraryUpdateWorker.WORK_NAME_AUTO
        request.tags shouldContain LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_A
        request.tags shouldNotContain LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_B
        request.workSpec.initialDelay shouldBe expectedDelay
        request.workSpec.backoffPolicy shouldBe BackoffPolicy.LINEAR
        request.workSpec.backoffDelayDuration shouldBe TimeUnit.MINUTES.toMillis(10)
        request.workSpec.constraints shouldBe testConstraints
    }

    @Test
    fun `rescheduling from exact A targets exact B without cancelling either exact slot`() {
        val workManager = mockk<WorkManager>(relaxed = true)
        val requestSlot = slot<OneTimeWorkRequest>()
        val now = Instant.parse("2026-03-10T09:00:00Z")
        val timeMinutes = 9 * 60
        val expectedDelay = (
            LibraryUpdateScheduler.nextRun(now, 24, timeMinutes, timeZone, isReschedule = true) - now
            ).inWholeMilliseconds

        LibraryUpdateWorker.scheduleAutoUpdate(
            workManager = workManager,
            interval = 24,
            timeMinutes = timeMinutes,
            restrictions = emptySet(),
            now = now,
            timeZone = timeZone,
            excludeWorkName = LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_A,
            isReschedule = true,
            constraintsBuilder = { testConstraints },
        )

        verify(exactly = 1) { workManager.cancelUniqueWork(LibraryUpdateWorker.WORK_NAME_AUTO) }
        verify(exactly = 0) { workManager.cancelUniqueWork(LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_A) }
        verify(exactly = 0) { workManager.cancelUniqueWork(LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_B) }
        verify(exactly = 1) {
            workManager.enqueueUniqueWork(
                LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_B,
                ExistingWorkPolicy.REPLACE,
                capture(requestSlot),
            )
        }

        val request = requestSlot.captured
        request.tags shouldContain LibraryUpdateWorker.TAG
        request.tags shouldContain LibraryUpdateWorker.WORK_NAME_AUTO
        request.tags shouldContain LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_B
        request.tags shouldNotContain LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_A
        request.workSpec.initialDelay shouldBe expectedDelay
    }

    @Test
    fun `rescheduling from exact B targets exact A without cancelling either exact slot`() {
        val workManager = mockk<WorkManager>(relaxed = true)
        val requestSlot = slot<OneTimeWorkRequest>()
        val now = Instant.parse("2026-03-10T08:59:30Z")
        val timeMinutes = 9 * 60
        val expectedDelay = (
            LibraryUpdateScheduler.nextRun(now, 12, timeMinutes, timeZone, isReschedule = true) - now
            ).inWholeMilliseconds

        LibraryUpdateWorker.scheduleAutoUpdate(
            workManager = workManager,
            interval = 12,
            timeMinutes = timeMinutes,
            restrictions = emptySet(),
            now = now,
            timeZone = timeZone,
            excludeWorkName = LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_B,
            isReschedule = true,
            constraintsBuilder = { testConstraints },
        )

        verify(exactly = 1) { workManager.cancelUniqueWork(LibraryUpdateWorker.WORK_NAME_AUTO) }
        verify(exactly = 0) { workManager.cancelUniqueWork(LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_A) }
        verify(exactly = 0) { workManager.cancelUniqueWork(LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_B) }
        verify(exactly = 1) {
            workManager.enqueueUniqueWork(
                LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_A,
                ExistingWorkPolicy.REPLACE,
                capture(requestSlot),
            )
        }

        val request = requestSlot.captured
        request.tags shouldContain LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_A
        request.tags shouldNotContain LibraryUpdateWorker.WORK_NAME_AUTO_EXACT_B
        request.workSpec.initialDelay shouldBe expectedDelay
    }

    @Test
    fun `reconcilePinnedSchedule skips query when disabled or flexible`() = runTest {
        val workManager = mockk<WorkManager>()
        var scheduled = false

        LibraryUpdateWorker.reconcilePinnedSchedule(
            workManager = workManager,
            interval = 0,
            timeMinutes = 540,
            onSchedule = { scheduled = true },
        )
        LibraryUpdateWorker.reconcilePinnedSchedule(
            workManager = workManager,
            interval = 24,
            timeMinutes = LibraryPreferences.AUTO_UPDATE_TIME_FLEXIBLE,
            onSchedule = { scheduled = true },
        )

        scheduled shouldBe false
        verify(exactly = 0) { workManager.getWorkInfosByTagFlow(any()) }
    }

    @ParameterizedTest
    @EnumSource(value = WorkInfo.State::class, names = ["ENQUEUED", "BLOCKED", "RUNNING"])
    fun `reconcilePinnedSchedule does not reschedule when active work exists`(state: WorkInfo.State) = runTest {
        val info = mockk<WorkInfo> { every { this@mockk.state } returns state }
        val workManager = mockk<WorkManager> {
            every { getWorkInfosByTagFlow(LibraryUpdateWorker.WORK_NAME_AUTO) } returns flowOf(listOf(info))
        }
        var scheduled = false

        LibraryUpdateWorker.reconcilePinnedSchedule(
            workManager = workManager,
            interval = 24,
            timeMinutes = 540,
            onSchedule = { scheduled = true },
        )

        scheduled shouldBe false
    }

    @ParameterizedTest
    @EnumSource(value = WorkInfo.State::class, names = ["SUCCEEDED", "FAILED", "CANCELLED"])
    fun `reconcilePinnedSchedule reschedules when only terminal work exists`(state: WorkInfo.State) = runTest {
        val info = mockk<WorkInfo> { every { this@mockk.state } returns state }
        val workManager = mockk<WorkManager> {
            every { getWorkInfosByTagFlow(LibraryUpdateWorker.WORK_NAME_AUTO) } returns flowOf(listOf(info))
        }
        var scheduled = false

        LibraryUpdateWorker.reconcilePinnedSchedule(
            workManager = workManager,
            interval = 24,
            timeMinutes = 540,
            onSchedule = { scheduled = true },
        )

        scheduled shouldBe true
    }

    @Test
    fun `reconcilePinnedSchedule reschedules when no work exists`() = runTest {
        val workManager = mockk<WorkManager> {
            every { getWorkInfosByTagFlow(LibraryUpdateWorker.WORK_NAME_AUTO) } returns flowOf(emptyList())
        }
        var scheduled = false

        LibraryUpdateWorker.reconcilePinnedSchedule(
            workManager = workManager,
            interval = 24,
            timeMinutes = 540,
            onSchedule = { scheduled = true },
        )

        scheduled shouldBe true
    }

    @Test
    fun `receiver guard skips when disabled, flexible, or auto work is running`() = runTest {
        val runningInfo = mockk<WorkInfo> { every { state } returns WorkInfo.State.RUNNING }
        val runningWorkManager = mockk<WorkManager> {
            every { getWorkInfosByTagFlow(LibraryUpdateWorker.WORK_NAME_AUTO) } returns flowOf(listOf(runningInfo))
        }
        var rescheduled = false

        LibraryUpdateScheduleReceiver.rescheduleIfPinnedAndIdle(
            workManager = runningWorkManager,
            interval = 0,
            timeMinutes = 540,
            onReschedule = { rescheduled = true },
        )
        LibraryUpdateScheduleReceiver.rescheduleIfPinnedAndIdle(
            workManager = runningWorkManager,
            interval = 24,
            timeMinutes = LibraryPreferences.AUTO_UPDATE_TIME_FLEXIBLE,
            onReschedule = { rescheduled = true },
        )
        LibraryUpdateScheduleReceiver.rescheduleIfPinnedAndIdle(
            workManager = runningWorkManager,
            interval = 24,
            timeMinutes = 540,
            onReschedule = { rescheduled = true },
        )

        rescheduled shouldBe false
    }

    @Test
    fun `receiver guard reschedules when pinned and auto work is idle`() = runTest {
        val enqueuedInfo = mockk<WorkInfo> { every { state } returns WorkInfo.State.ENQUEUED }
        val idleWorkManager = mockk<WorkManager> {
            every { getWorkInfosByTagFlow(LibraryUpdateWorker.WORK_NAME_AUTO) } returns flowOf(listOf(enqueuedInfo))
        }
        var rescheduled = false

        LibraryUpdateScheduleReceiver.rescheduleIfPinnedAndIdle(
            workManager = idleWorkManager,
            interval = 24,
            timeMinutes = 540,
            onReschedule = { rescheduled = true },
        )

        rescheduled shouldBe true
    }
}
