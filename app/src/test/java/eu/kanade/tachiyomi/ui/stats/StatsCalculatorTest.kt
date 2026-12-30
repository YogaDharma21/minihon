package eu.kanade.tachiyomi.ui.stats

import eu.kanade.presentation.more.stats.StatsTimeframe
import eu.kanade.tachiyomi.data.track.Tracker
import eu.kanade.tachiyomi.source.model.SManga
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.doubles.shouldBeNaN
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import tachiyomi.domain.history.model.ReadingPulseEntry
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.MangaCover
import tachiyomi.domain.track.model.Track
import tachiyomi.i18n.MR
import tachiyomi.source.local.LocalSource
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.time.Instant

class StatsCalculatorTest {

    private val zone: ZoneId = ZoneOffset.UTC
    private val today: LocalDate = LocalDate.of(2026, 12, 1)
    private val fixedClock: Clock = Clock.fixed(
        today.atTime(12, 0).toInstant(ZoneOffset.UTC),
        zone,
    )
    private val calculator = StatsCalculator(clock = fixedClock)

    private fun instantOn(date: LocalDate, hour: Int = 12, zoneId: ZoneId = zone): Instant {
        val epochMillis = date.atTime(hour, 0).atZone(zoneId).toInstant().toEpochMilli()
        return Instant.fromEpochMilliseconds(epochMillis)
    }

    private fun createLibraryManga(
        id: Long,
        title: String = "Manga $id",
        source: Long = 100L,
        status: Int = SManga.ONGOING,
        genres: List<String>? = null,
        totalChapters: Long = 10L,
        readCount: Long = 5L,
        bookmarkCount: Long = 0L,
        categories: List<Long> = listOf(0L),
    ): LibraryManga {
        return LibraryManga(
            manga = Manga.create().copy(
                id = id,
                source = source,
                title = title,
                status = status.toLong(),
                genre = genres,
                favoriteAt = Instant.fromEpochMilliseconds(1_700_000_000_000L),
            ),
            categories = categories,
            totalChapters = totalChapters,
            readCount = readCount,
            bookmarkCount = bookmarkCount,
            latestUpload = null,
            chapterFetchedAt = null,
            lastRead = null,
        )
    }

    private fun createPulseEntry(
        mangaId: Long,
        title: String = "Manga $mangaId",
        sourceId: Long = 100L,
        readAt: Instant? = instantOn(today),
        readDuration: Long = 60_000L,
    ): ReadingPulseEntry {
        return ReadingPulseEntry(
            mangaId = mangaId,
            title = title,
            readAt = readAt,
            readDuration = readDuration,
            coverData = MangaCover(
                mangaId = mangaId,
                sourceId = sourceId,
                isMangaFavorite = true,
                url = "https://example.com/$mangaId.jpg",
                lastModified = null,
            ),
        )
    }

    private fun createTrack(
        id: Long,
        mangaId: Long,
        trackerId: Long,
        status: Long,
        score: Double = 0.0,
    ): Track {
        return Track(
            id = id,
            mangaId = mangaId,
            trackerId = trackerId,
            remoteId = id,
            libraryId = null,
            title = "Track $id",
            lastChapterRead = 1.0,
            totalChapters = 10L,
            status = status,
            score = score,
            remoteUrl = "",
            startDate = null,
            finishDate = null,
            private = false,
        )
    }

    @Test
    fun `empty library and history returns zeroed state`() {
        val result = calculator.compute(
            libraryManga = emptyList(),
            pulseEntries = emptyList(),
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.ALL,
        )

        result.timeframe shouldBe StatsTimeframe.ALL
        result.hasAnyReadingHistory shouldBe false
        result.readingPulse.totalReadDurationMs shouldBe 0L
        result.readingPulse.chaptersRead shouldBe 0
        result.readingPulse.dailyAvgDurationMs shouldBe 0L
        result.readingPulse.currentStreakDays shouldBe 0
        result.readingPulse.heatmapDays shouldHaveSize 84
        result.readingPulse.heatmapDays.first().date shouldBe today.minusDays(83)
        result.readingPulse.heatmapDays.last().date shouldBe today
        result.readingPulse.heatmapDays.all {
            it.intensityLevel == 0 && it.durationMs == 0L && it.chaptersRead == 0
        } shouldBe true

        result.chapters.totalChapterCount shouldBe 0
        result.chapters.readChapterCount shouldBe 0
        result.chapters.unreadChapterCount shouldBe 0
        result.chapters.downloadCount shouldBe 0
        result.chapters.bookmarkedCount shouldBe 0
        result.chapters.completionPercent shouldBe 0f
        result.chapters.estimatedBacklogMs shouldBe null

        result.libraryHealth.totalTitles shouldBe 0
        result.libraryHealth.startedCount shouldBe 0
        result.libraryHealth.ongoingCount shouldBe 0
        result.libraryHealth.completedCount shouldBe 0
        result.libraryHealth.hiatusCount shouldBe 0
        result.libraryHealth.unstartedCount shouldBe 0
        result.libraryHealth.localCount shouldBe 0

        result.topSources shouldBe emptyList()
        result.topGenres shouldBe emptyList()
        result.mostReadTitles shouldBe emptyList()

        result.trackers.trackedTitleCount shouldBe 0
        result.trackers.trackerCount shouldBe 0
        result.trackers.meanScore.shouldBeNaN()
        result.trackers.scoreHistogram shouldBe List(10) { 0 }
        result.trackers.statusCounts.reading shouldBe 0
        result.trackers.statusCounts.completed shouldBe 0
        result.trackers.statusCounts.onHold shouldBe 0
        result.trackers.statusCounts.dropped shouldBe 0
    }

    @Test
    fun `timeframe filtering respects inclusive local day bounds and timezone`() {
        val tokyoZone = ZoneId.of("Asia/Tokyo")
        val tokyoToday = LocalDate.of(2026, 12, 1)
        // 2026-11-30 16:00 UTC is 2026-12-01 01:00 JST (today in Tokyo)
        val justAfterTokyoMidnight = Instant.parse("2026-11-30T16:00:00Z")
        val sixDaysAgo = instantOn(tokyoToday.minusDays(6), 10, tokyoZone)
        val sevenDaysAgo = instantOn(tokyoToday.minusDays(7), 23, tokyoZone)
        val twentyNineDaysAgo = instantOn(tokyoToday.minusDays(29), 0, tokyoZone)
        val thirtyDaysAgo = instantOn(tokyoToday.minusDays(30), 23, tokyoZone)
        val undatedEntry = createPulseEntry(mangaId = 5L, readAt = null, readDuration = 50_000L)

        val entries = listOf(
            createPulseEntry(mangaId = 1L, readAt = justAfterTokyoMidnight, readDuration = 70_000L),
            createPulseEntry(mangaId = 1L, readAt = sixDaysAgo, readDuration = 70_000L),
            createPulseEntry(mangaId = 2L, readAt = sevenDaysAgo, readDuration = 160_000L),
            createPulseEntry(mangaId = 3L, readAt = twentyNineDaysAgo, readDuration = 300_000L),
            createPulseEntry(mangaId = 4L, readAt = thirtyDaysAgo, readDuration = 400_000L),
            undatedEntry,
        )

        val sevenDays = calculator.compute(
            libraryManga = emptyList(),
            pulseEntries = entries,
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.SEVEN_DAYS,
            today = tokyoToday,
            zoneId = tokyoZone,
        )
        sevenDays.readingPulse.totalReadDurationMs shouldBe 140_000L
        sevenDays.readingPulse.chaptersRead shouldBe 2
        sevenDays.readingPulse.dailyAvgDurationMs shouldBe 20_000L

        val thirtyDays = calculator.compute(
            libraryManga = emptyList(),
            pulseEntries = entries,
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.THIRTY_DAYS,
            today = tokyoToday,
            zoneId = tokyoZone,
        )
        thirtyDays.readingPulse.totalReadDurationMs shouldBe 600_000L
        thirtyDays.readingPulse.chaptersRead shouldBe 4
        thirtyDays.readingPulse.dailyAvgDurationMs shouldBe 20_000L

        val allTime = calculator.compute(
            libraryManga = emptyList(),
            pulseEntries = entries,
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.ALL,
            today = tokyoToday,
            zoneId = tokyoZone,
        )
        allTime.readingPulse.totalReadDurationMs shouldBe 1_050_000L
        allTime.readingPulse.chaptersRead shouldBe 5
        // Span from 30 days ago to today is 31 inclusive days
        allTime.readingPulse.dailyAvgDurationMs shouldBe (1_050_000L / 31L)
    }

    @Test
    fun `hasAnyReadingHistory remains true for old history across narrower timeframes`() {
        val oldEntries = listOf(
            createPulseEntry(mangaId = 1L, readAt = instantOn(today.minusDays(120)), readDuration = 90_000L),
        )

        val sevenDays = calculator.compute(
            libraryManga = emptyList(),
            pulseEntries = oldEntries,
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.SEVEN_DAYS,
        )

        sevenDays.hasAnyReadingHistory shouldBe true
        sevenDays.readingPulse.totalReadDurationMs shouldBe 0L
        sevenDays.readingPulse.chaptersRead shouldBe 0
    }

    @Test
    fun `streak counts consecutive days ending today or yesterday and resets on gap`() {
        val endingToday = calculator.compute(
            libraryManga = emptyList(),
            pulseEntries = listOf(
                createPulseEntry(1L, readAt = instantOn(today)),
                createPulseEntry(1L, readAt = instantOn(today.minusDays(1))),
                createPulseEntry(1L, readAt = instantOn(today.minusDays(2))),
                createPulseEntry(1L, readAt = instantOn(today.minusDays(4))),
            ),
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.ALL,
        )
        endingToday.readingPulse.currentStreakDays shouldBe 3

        val endingYesterday = calculator.compute(
            libraryManga = emptyList(),
            pulseEntries = listOf(
                createPulseEntry(1L, readAt = instantOn(today.minusDays(1))),
                createPulseEntry(1L, readAt = instantOn(today.minusDays(2))),
            ),
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.ALL,
        )
        endingYesterday.readingPulse.currentStreakDays shouldBe 2

        val brokenStreak = calculator.compute(
            libraryManga = emptyList(),
            pulseEntries = listOf(
                createPulseEntry(1L, readAt = instantOn(today.minusDays(2))),
                createPulseEntry(1L, readAt = instantOn(today.minusDays(3))),
            ),
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.ALL,
        )
        brokenStreak.readingPulse.currentStreakDays shouldBe 0
    }

    @Test
    fun `heatmap builds 84 days with 0 to 4 intensity levels`() {
        val entries = listOf(
            createPulseEntry(1L, readAt = instantOn(today), readDuration = 100_000L),
            createPulseEntry(1L, readAt = instantOn(today.minusDays(1)), readDuration = 75_000L),
            createPulseEntry(1L, readAt = instantOn(today.minusDays(2)), readDuration = 50_000L),
            createPulseEntry(1L, readAt = instantOn(today.minusDays(3)), readDuration = 20_000L),
            createPulseEntry(1L, readAt = instantOn(today.minusDays(4)), readDuration = 0L),
        )

        val heatmap = calculator.compute(
            libraryManga = emptyList(),
            pulseEntries = entries,
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.SEVEN_DAYS,
        ).readingPulse.heatmapDays

        heatmap shouldHaveSize 84
        heatmap.last().intensityLevel shouldBe 4
        heatmap[82].intensityLevel shouldBe 3
        heatmap[81].intensityLevel shouldBe 2
        heatmap[80].intensityLevel shouldBe 1
        heatmap[79].intensityLevel shouldBe 1
        heatmap[79].chaptersRead shouldBe 1
        heatmap[78].intensityLevel shouldBe 0
    }

    @Test
    fun `heatmap falls back to chapters read when all durations are zero`() {
        val entries = listOf(
            createPulseEntry(1L, readAt = instantOn(today), readDuration = 0L),
            createPulseEntry(1L, readAt = instantOn(today), readDuration = 0L),
            createPulseEntry(1L, readAt = instantOn(today), readDuration = 0L),
            createPulseEntry(1L, readAt = instantOn(today), readDuration = 0L),
            createPulseEntry(1L, readAt = instantOn(today.minusDays(1)), readDuration = 0L),
            createPulseEntry(1L, readAt = instantOn(today.minusDays(1)), readDuration = 0L),
            createPulseEntry(1L, readAt = instantOn(today.minusDays(2)), readDuration = 0L),
        )

        val heatmap = calculator.compute(
            libraryManga = emptyList(),
            pulseEntries = entries,
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.ALL,
        ).readingPulse.heatmapDays

        heatmap.last().chaptersRead shouldBe 4
        heatmap.last().intensityLevel shouldBe 4
        heatmap[82].chaptersRead shouldBe 2
        heatmap[82].intensityLevel shouldBe 2
        heatmap[81].chaptersRead shouldBe 1
        heatmap[81].intensityLevel shouldBe 1
        heatmap[80].intensityLevel shouldBe 0
    }

    @Test
    fun `chapters and backlog estimate handle normal and null edge cases`() {
        val library = listOf(
            createLibraryManga(id = 1L, totalChapters = 20L, readCount = 10L, bookmarkCount = 3L),
            createLibraryManga(id = 2L, totalChapters = 30L, readCount = 15L, bookmarkCount = 2L),
        )
        val entries = listOf(
            createPulseEntry(1L, readAt = instantOn(today), readDuration = 120_000L),
            createPulseEntry(2L, readAt = instantOn(today.minusDays(10)), readDuration = 240_000L),
        )

        val chapters = calculator.compute(
            libraryManga = library,
            pulseEntries = entries,
            downloadCount = 12,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.SEVEN_DAYS,
        ).chapters

        chapters.totalChapterCount shouldBe 50
        chapters.readChapterCount shouldBe 25
        chapters.unreadChapterCount shouldBe 25
        chapters.downloadCount shouldBe 12
        chapters.bookmarkedCount shouldBe 5
        chapters.completionPercent shouldBe 50f
        // All-time avg = (120_000 + 240_000) / 2 = 180_000ms per chapter; 25 unread -> 4_500_000ms
        chapters.estimatedBacklogMs shouldBe 4_500_000L

        val zeroUnread = calculator.compute(
            libraryManga = listOf(createLibraryManga(id = 1L, totalChapters = 10L, readCount = 10L)),
            pulseEntries = entries,
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.ALL,
        ).chapters
        zeroUnread.estimatedBacklogMs shouldBe null

        val zeroDuration = calculator.compute(
            libraryManga = library,
            pulseEntries = listOf(createPulseEntry(1L, readAt = instantOn(today), readDuration = 0L)),
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.ALL,
        ).chapters
        zeroDuration.estimatedBacklogMs shouldBe null

        val zeroDatedChapters = calculator.compute(
            libraryManga = library,
            pulseEntries = listOf(createPulseEntry(1L, readAt = null, readDuration = 120_000L)),
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.ALL,
        ).chapters
        zeroDatedChapters.estimatedBacklogMs shouldBe null
    }

    @Test
    fun `library health partitions distinct titles into mutually exclusive buckets`() {
        val library = listOf(
            createLibraryManga(id = 1L, status = SManga.COMPLETED, totalChapters = 10, readCount = 10),
            createLibraryManga(
                id = 1L,
                status = SManga.COMPLETED,
                totalChapters = 10,
                readCount = 10,
                categories = listOf(1L),
            ),
            createLibraryManga(id = 2L, status = SManga.COMPLETED, totalChapters = 10, readCount = 5),
            createLibraryManga(id = 3L, status = SManga.ONGOING, totalChapters = 10, readCount = 2),
            createLibraryManga(id = 4L, status = SManga.ON_HIATUS, totalChapters = 10, readCount = 3),
            createLibraryManga(
                id = 5L,
                status = SManga.COMPLETED,
                totalChapters = 10,
                readCount = 0,
                source = LocalSource.ID,
            ),
            createLibraryManga(
                id = 6L,
                status = SManga.PUBLISHING_FINISHED,
                totalChapters = 10,
                readCount = 10,
                source = LocalSource.ID,
            ),
        )

        val health = calculator.compute(
            libraryManga = library,
            pulseEntries = emptyList(),
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.ALL,
        ).libraryHealth

        health.totalTitles shouldBe 6
        health.startedCount shouldBe 5
        health.completedCount shouldBe 2
        health.ongoingCount shouldBe 2
        health.hiatusCount shouldBe 1
        health.unstartedCount shouldBe 1
        health.localCount shouldBe 2
        val partitionedTotal =
            health.ongoingCount + health.completedCount + health.hiatusCount + health.unstartedCount
        partitionedTotal shouldBe health.totalTitles
    }

    @Test
    fun `top sources returns top 3 sorted by title count with local flag and fallback name`() {
        val library = listOf(
            createLibraryManga(1L, source = 10L),
            createLibraryManga(2L, source = 10L),
            createLibraryManga(3L, source = 10L),
            createLibraryManga(4L, source = 10L),
            createLibraryManga(5L, source = LocalSource.ID),
            createLibraryManga(6L, source = LocalSource.ID),
            createLibraryManga(7L, source = 20L),
            createLibraryManga(8L, source = 20L),
            createLibraryManga(9L, source = 30L),
        )

        val topSources = calculator.compute(
            libraryManga = library,
            pulseEntries = emptyList(),
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = mapOf(
                LocalSource.ID to "Local source",
                10L to "MangaDex",
                20L to "",
            ),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.ALL,
        ).topSources

        topSources shouldHaveSize 3
        topSources[0].sourceId shouldBe 10L
        topSources[0].name shouldBe "MangaDex"
        topSources[0].isLocal shouldBe false
        topSources[0].titleCount shouldBe 4
        topSources[0].proportion shouldBe 1f

        topSources[1].sourceId shouldBe 20L
        topSources[1].name shouldBe "20"
        topSources[1].isLocal shouldBe false
        topSources[1].titleCount shouldBe 2
        topSources[1].proportion shouldBe 0.5f

        topSources[2].sourceId shouldBe LocalSource.ID
        topSources[2].name shouldBe "Local source"
        topSources[2].isLocal shouldBe true
        topSources[2].titleCount shouldBe 2
        topSources[2].proportion shouldBe 0.5f
    }

    @Test
    fun `top genres returns top 5 weighted by read count and deduplicated per manga`() {
        val library = listOf(
            createLibraryManga(1L, genres = listOf("Action", "Action", "Drama"), readCount = 20L),
            createLibraryManga(2L, genres = listOf("Action", "Comedy"), readCount = 10L),
            createLibraryManga(3L, genres = listOf("Fantasy", "Romance", "Sci-Fi", "Slice of Life"), readCount = 5L),
            createLibraryManga(4L, genres = listOf("Horror"), readCount = 0L),
            createLibraryManga(5L, genres = listOf("Mystery"), readCount = 2L),
        )

        val topGenres = calculator.compute(
            libraryManga = library,
            pulseEntries = emptyList(),
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.ALL,
        ).topGenres

        topGenres shouldHaveSize 5
        topGenres[0].name shouldBe "Action"
        topGenres[0].chaptersRead shouldBe 30
        topGenres[0].proportion shouldBe 1f

        topGenres[1].name shouldBe "Drama"
        topGenres[1].chaptersRead shouldBe 20
        topGenres[1].proportion shouldBe (20f / 30f)

        topGenres[2].name shouldBe "Comedy"
        topGenres[2].chaptersRead shouldBe 10
        topGenres[2].proportion shouldBe (10f / 30f)

        topGenres.none { it.name == "Horror" } shouldBe true
    }

    @Test
    fun `most read titles sorts by duration desc then chapters desc within timeframe`() {
        val entries = listOf(
            createPulseEntry(1L, title = "Alpha", readAt = instantOn(today), readDuration = 100_000L),
            createPulseEntry(2L, title = "Beta", readAt = instantOn(today), readDuration = 50_000L),
            createPulseEntry(2L, title = "Beta", readAt = instantOn(today.minusDays(1)), readDuration = 50_000L),
            createPulseEntry(3L, title = "Gamma", readAt = instantOn(today.minusDays(2)), readDuration = 200_000L),
            createPulseEntry(4L, title = "Delta", readAt = instantOn(today.minusDays(15)), readDuration = 500_000L),
            createPulseEntry(5L, title = "Epsilon", readAt = instantOn(today.minusDays(3)), readDuration = 30_000L),
        )

        val sevenDaysMostRead = calculator.compute(
            libraryManga = emptyList(),
            pulseEntries = entries,
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.SEVEN_DAYS,
        ).mostReadTitles

        sevenDaysMostRead shouldHaveSize 3
        sevenDaysMostRead.map { it.title } shouldBe listOf("Gamma", "Beta", "Alpha")
        sevenDaysMostRead[1].chaptersRead shouldBe 2
        sevenDaysMostRead[1].durationMs shouldBe 100_000L
        sevenDaysMostRead[2].chaptersRead shouldBe 1

        val thirtyDaysMostRead = calculator.compute(
            libraryManga = emptyList(),
            pulseEntries = entries,
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.THIRTY_DAYS,
        ).mostReadTitles

        thirtyDaysMostRead.map { it.title } shouldBe listOf("Delta", "Gamma", "Beta")
    }

    @Test
    fun `most read titles tie breaks by chapters read desc then mangaId asc`() {
        val entries = listOf(
            createPulseEntry(3L, title = "Third", readAt = instantOn(today), readDuration = 100_000L),
            createPulseEntry(1L, title = "First", readAt = instantOn(today), readDuration = 100_000L),
            createPulseEntry(2L, title = "Second", readAt = instantOn(today), readDuration = 50_000L),
            createPulseEntry(2L, title = "Second", readAt = instantOn(today), readDuration = 50_000L),
        )

        val mostRead = calculator.compute(
            libraryManga = emptyList(),
            pulseEntries = entries,
            downloadCount = 0,
            tracksPerManga = emptyMap(),
            sourceNames = emptyMap(),
            loggedInTrackers = emptyList(),
            timeframe = StatsTimeframe.SEVEN_DAYS,
        ).mostReadTitles

        mostRead.map { it.mangaId } shouldBe listOf(2L, 1L, 3L)
    }

    @Test
    fun `trackers compute mean score, 10-bucket histogram, and status counts for logged in trackers`() {
        val anilist = mockk<Tracker> {
            every { id } returns 2L
            every { get10PointScore(any()) } answers { firstArg<Track>().score / 10.0 }
            every { getStatus(1L) } returns MR.strings.reading
            every { getStatus(2L) } returns MR.strings.completed
            every { getStatus(3L) } returns MR.strings.on_hold
            every { getStatus(4L) } returns MR.strings.dropped
            every { getStatus(5L) } returns MR.strings.plan_to_read
            every { getStatus(6L) } returns MR.strings.repeating
        }
        val mangabaka = mockk<Tracker> {
            every { id } returns 11L
            every { get10PointScore(any()) } answers { firstArg<Track>().score }
            every { getStatus(1L) } returns MR.strings.paused
            every { getStatus(2L) } returns MR.strings.complete_list
            every { getStatus(3L) } returns MR.strings.reading_list
            every { getStatus(4L) } returns MR.strings.unfinished_list
        }

        val library = listOf(
            createLibraryManga(1L),
            createLibraryManga(2L),
            createLibraryManga(3L),
            createLibraryManga(4L),
            createLibraryManga(5L),
        )
        val tracks = mapOf(
            // Two trackers on manga 1: AniList 80 (8.0) and MangaBaka 9.0 -> avg 8.5 -> rounds to bucket 9
            1L to listOf(
                createTrack(1L, 1L, 2L, status = 1L, score = 80.0),
                createTrack(2L, 1L, 11L, status = 1L, score = 9.0),
            ),
            // Manga 2: Completed, score 10.0 (AniList 100) -> bucket 10
            2L to listOf(createTrack(3L, 2L, 2L, status = 2L, score = 100.0)),
            // Manga 3: Rereading (counts as reading), unscored (0.0)
            3L to listOf(createTrack(4L, 3L, 2L, status = 6L, score = 0.0)),
            // Manga 4: Dropped + Plan to read, score 5 (AniList 5 -> 0.5 -> clamped bucket 1)
            4L to listOf(
                createTrack(5L, 4L, 11L, status = 4L, score = 0.0),
                createTrack(6L, 4L, 2L, status = 5L, score = 5.0),
            ),
            // Manga 5: logged-out tracker id 99 -> ignored completely
            5L to listOf(createTrack(7L, 5L, 99L, status = 1L, score = 10.0)),
        )

        val trackerStats = calculator.compute(
            libraryManga = library,
            pulseEntries = emptyList(),
            downloadCount = 0,
            tracksPerManga = tracks,
            sourceNames = emptyMap(),
            loggedInTrackers = listOf(anilist, mangabaka),
            timeframe = StatsTimeframe.ALL,
        ).trackers

        trackerStats.trackedTitleCount shouldBe 4
        trackerStats.trackerCount shouldBe 2
        // Scored titles: 8.5, 10.0, 0.5 -> mean = 19.0 / 3.0
        trackerStats.meanScore shouldBe (19.0 / 3.0)
        trackerStats.scoreHistogram shouldBe listOf(
            1, // 1
            0, // 2
            0, // 3
            0, // 4
            0, // 5
            0, // 6
            0, // 7
            0, // 8
            1, // 9
            1, // 10
        )
        trackerStats.statusCounts.reading shouldBe 2
        trackerStats.statusCounts.completed shouldBe 1
        trackerStats.statusCounts.onHold shouldBe 1
        trackerStats.statusCounts.dropped shouldBe 1
    }
}
