package eu.kanade.tachiyomi.ui.stats

import eu.kanade.presentation.more.stats.StatsScreenState
import eu.kanade.presentation.more.stats.StatsTimeframe
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.source.Source
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import tachiyomi.domain.history.interactor.GetReadingPulseEntries
import tachiyomi.domain.history.model.ReadingPulseEntry
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.domain.manga.interactor.GetLibraryManga
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.MangaCover
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.domain.track.interactor.GetTracksPerManga
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModelTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 1)
    private val fixedClock: Clock = Clock.fixed(
        today.atTime(12, 0).toInstant(ZoneOffset.UTC),
        ZoneOffset.UTC,
    )

    private fun instantDaysAgo(days: Long): Instant {
        val millis = today.minusDays(days).atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        return Instant.fromEpochMilliseconds(millis)
    }

    private fun createViewModel(
        library: List<LibraryManga>,
        pulseEntries: List<ReadingPulseEntry>,
        downloadCount: Int = 4,
        testDispatcher: TestDispatcher,
    ): Pair<StatsViewModel, Dependencies> {
        val downloadManager = mockk<DownloadManager> {
            every { getDownloadCount() } returns downloadCount
        }
        val getLibraryManga = mockk<GetLibraryManga> {
            coEvery { await() } returns library
        }
        val getReadingPulseEntries = mockk<GetReadingPulseEntries> {
            coEvery { await() } returns pulseEntries
        }
        val getTracksPerManga = mockk<GetTracksPerManga> {
            coEvery { await() } returns emptyMap()
        }
        val source = mockk<Source> {
            every { name } returns "TestSource"
        }
        val sourceManager = mockk<SourceManager> {
            coEvery { getOrStub(any()) } returns source
        }
        val trackerManager = mockk<TrackerManager> {
            every { loggedInTrackers() } returns emptyList()
        }

        val viewModel = StatsViewModel(
            downloadManager = downloadManager,
            getLibraryManga = getLibraryManga,
            getReadingPulseEntries = getReadingPulseEntries,
            getTracksPerManga = getTracksPerManga,
            sourceManager = sourceManager,
            trackerManager = trackerManager,
            calculator = StatsCalculator(fixedClock),
            ioDispatcher = testDispatcher,
        )

        return viewModel to Dependencies(
            downloadManager = downloadManager,
            getLibraryManga = getLibraryManga,
            getReadingPulseEntries = getReadingPulseEntries,
            getTracksPerManga = getTracksPerManga,
            sourceManager = sourceManager,
            trackerManager = trackerManager,
        )
    }

    private data class Dependencies(
        val downloadManager: DownloadManager,
        val getLibraryManga: GetLibraryManga,
        val getReadingPulseEntries: GetReadingPulseEntries,
        val getTracksPerManga: GetTracksPerManga,
        val sourceManager: SourceManager,
        val trackerManager: TrackerManager,
    )

    @Test
    fun `initial load emits Loading then Success and caches snapshot across timeframe switches`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val library = listOf(
            LibraryManga(
                manga = Manga.create().copy(
                    id = 1L,
                    source = 10L,
                    title = "One Piece",
                    genre = listOf("Action", "Adventure"),
                    favoriteAt = instantDaysAgo(100),
                ),
                categories = listOf(0L),
                totalChapters = 100L,
                readCount = 50L,
                bookmarkCount = 3L,
                latestUpload = null,
                chapterFetchedAt = null,
                lastRead = null,
            ),
        )
        val entries = listOf(
            ReadingPulseEntry(
                mangaId = 1L,
                title = "One Piece",
                readAt = instantDaysAgo(1),
                readDuration = 120_000L,
                coverData = MangaCover(1L, 10L, true, null, null),
            ),
            ReadingPulseEntry(
                mangaId = 1L,
                title = "One Piece",
                readAt = instantDaysAgo(15),
                readDuration = 180_000L,
                coverData = MangaCover(1L, 10L, true, null, null),
            ),
            ReadingPulseEntry(
                mangaId = 1L,
                title = "One Piece",
                readAt = instantDaysAgo(45),
                readDuration = 300_000L,
                coverData = MangaCover(1L, 10L, true, null, null),
            ),
        )

        val (viewModel, deps) = createViewModel(library, entries, downloadCount = 8, testDispatcher = dispatcher)

        viewModel.state.value shouldBe StatsScreenState.Loading

        advanceUntilIdle()

        val initial = viewModel.state.value.shouldBeInstanceOf<StatsScreenState.Success>()
        initial.timeframe shouldBe StatsTimeframe.ALL
        initial.readingPulse.totalReadDurationMs shouldBe 600_000L
        initial.readingPulse.chaptersRead shouldBe 3
        initial.topSources.single().name shouldBe "TestSource"
        initial.chapters.downloadCount shouldBe 8

        viewModel.setTimeframe(StatsTimeframe.THIRTY_DAYS)
        val thirtyDays = viewModel.state.value.shouldBeInstanceOf<StatsScreenState.Success>()
        thirtyDays.timeframe shouldBe StatsTimeframe.THIRTY_DAYS
        thirtyDays.readingPulse.totalReadDurationMs shouldBe 300_000L
        thirtyDays.readingPulse.chaptersRead shouldBe 2

        viewModel.setTimeframe(StatsTimeframe.SEVEN_DAYS)
        val sevenDays = viewModel.state.value.shouldBeInstanceOf<StatsScreenState.Success>()
        sevenDays.timeframe shouldBe StatsTimeframe.SEVEN_DAYS
        sevenDays.readingPulse.totalReadDurationMs shouldBe 120_000L
        sevenDays.readingPulse.chaptersRead shouldBe 1

        // Verify all data sources were queried strictly once (in-memory recomputation)
        coVerify(exactly = 1) { deps.getLibraryManga.await() }
        coVerify(exactly = 1) { deps.getReadingPulseEntries.await() }
        coVerify(exactly = 1) { deps.getTracksPerManga.await() }
        coVerify(exactly = 1) { deps.sourceManager.getOrStub(10L) }
        verify(exactly = 1) { deps.downloadManager.getDownloadCount() }
        verify(exactly = 1) { deps.trackerManager.loggedInTrackers() }
    }

    @Test
    fun `setTimeframe while loading applies selected timeframe once snapshot resolves`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val entries = listOf(
            ReadingPulseEntry(
                mangaId = 1L,
                title = "Title",
                readAt = instantDaysAgo(2),
                readDuration = 60_000L,
                coverData = MangaCover(1L, 10L, true, null, null),
            ),
            ReadingPulseEntry(
                mangaId = 1L,
                title = "Title",
                readAt = instantDaysAgo(20),
                readDuration = 120_000L,
                coverData = MangaCover(1L, 10L, true, null, null),
            ),
        )

        val (viewModel, _) = createViewModel(emptyList(), entries, testDispatcher = dispatcher)

        viewModel.setTimeframe(StatsTimeframe.SEVEN_DAYS)
        viewModel.state.value shouldBe StatsScreenState.Loading

        advanceUntilIdle()

        val loaded = viewModel.state.value.shouldBeInstanceOf<StatsScreenState.Success>()
        loaded.timeframe shouldBe StatsTimeframe.SEVEN_DAYS
        loaded.readingPulse.totalReadDurationMs shouldBe 60_000L
        loaded.readingPulse.chaptersRead shouldBe 1

        // Idempotent switch keeps same Success instance
        viewModel.setTimeframe(StatsTimeframe.SEVEN_DAYS)
        (viewModel.state.value === loaded) shouldBe true
    }
}
