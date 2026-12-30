package eu.kanade.tachiyomi.ui.stats

import eu.kanade.presentation.more.stats.StatsScreenState
import eu.kanade.presentation.more.stats.StatsTimeframe
import eu.kanade.presentation.more.stats.data.StatsData
import eu.kanade.tachiyomi.data.track.Tracker
import eu.kanade.tachiyomi.source.model.SManga
import tachiyomi.domain.history.model.ReadingPulseEntry
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.domain.track.model.Track
import tachiyomi.i18n.MR
import tachiyomi.source.local.LocalSource
import tachiyomi.source.local.isLocal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

class StatsCalculator(
    private val clock: Clock = Clock.systemDefaultZone(),
) {

    fun compute(
        libraryManga: List<LibraryManga>,
        pulseEntries: List<ReadingPulseEntry>,
        downloadCount: Int,
        tracksPerManga: Map<Long, List<Track>>,
        sourceNames: Map<Long, String>,
        loggedInTrackers: List<Tracker>,
        timeframe: StatsTimeframe,
        today: LocalDate = LocalDate.now(clock),
        zoneId: ZoneId = clock.zone,
    ): StatsScreenState.Success {
        val distinctManga = libraryManga.distinctBy { it.id }
        val datedEntries = pulseEntries.map { entry ->
            DatedPulseEntry(
                entry = entry,
                localDate = entry.readAt?.let { instant ->
                    Instant.ofEpochMilli(instant.toEpochMilliseconds())
                        .atZone(zoneId)
                        .toLocalDate()
                },
            )
        }
        val filteredEntries = filterByTimeframe(datedEntries, timeframe, today)

        return StatsScreenState.Success(
            timeframe = timeframe,
            hasAnyReadingHistory = pulseEntries.any { it.readAt != null || it.readDuration > 0L },
            readingPulse = computeReadingPulse(
                allDatedEntries = datedEntries,
                filteredEntries = filteredEntries,
                timeframe = timeframe,
                today = today,
            ),
            chapters = computeChapters(
                libraryManga = distinctManga,
                downloadCount = downloadCount,
                allEntries = pulseEntries,
            ),
            libraryHealth = computeLibraryHealth(distinctManga),
            topSources = computeTopSources(distinctManga, sourceNames),
            topGenres = computeTopGenres(distinctManga),
            mostReadTitles = computeMostReadTitles(filteredEntries),
            trackers = computeTrackers(
                libraryManga = distinctManga,
                tracksPerManga = tracksPerManga,
                loggedInTrackers = loggedInTrackers,
            ),
        )
    }

    private fun filterByTimeframe(
        entries: List<DatedPulseEntry>,
        timeframe: StatsTimeframe,
        today: LocalDate,
    ): List<DatedPulseEntry> {
        val startDate = when (timeframe) {
            StatsTimeframe.SEVEN_DAYS -> today.minusDays(6)
            StatsTimeframe.THIRTY_DAYS -> today.minusDays(29)
            StatsTimeframe.ALL -> return entries
        }
        return entries.filter { dated ->
            val date = dated.localDate ?: return@filter false
            !date.isBefore(startDate) && !date.isAfter(today)
        }
    }

    private fun computeReadingPulse(
        allDatedEntries: List<DatedPulseEntry>,
        filteredEntries: List<DatedPulseEntry>,
        timeframe: StatsTimeframe,
        today: LocalDate,
    ): StatsData.ReadingPulse {
        val totalDurationMs = filteredEntries.sumOf { it.entry.readDuration.coerceAtLeast(0L) }
        val chaptersRead = filteredEntries.count { it.entry.readAt != null }

        val dailyAvgDurationMs = when (timeframe) {
            StatsTimeframe.SEVEN_DAYS -> totalDurationMs / 7L
            StatsTimeframe.THIRTY_DAYS -> totalDurationMs / 30L
            StatsTimeframe.ALL -> {
                val earliestDate = allDatedEntries
                    .mapNotNull { it.localDate }
                    .filter { !it.isAfter(today) }
                    .minOrNull()
                if (earliestDate != null) {
                    val spanDays = (ChronoUnit.DAYS.between(earliestDate, today) + 1L).coerceAtLeast(1L)
                    totalDurationMs / spanDays
                } else {
                    totalDurationMs
                }
            }
        }

        val entriesByDate = allDatedEntries
            .filter { it.localDate != null }
            .groupBy { it.localDate!! }

        val currentStreakDays = computeStreakDays(entriesByDate.keys, today)
        val heatmapDays = computeHeatmapDays(entriesByDate, today)

        return StatsData.ReadingPulse(
            totalReadDurationMs = totalDurationMs,
            chaptersRead = chaptersRead,
            dailyAvgDurationMs = dailyAvgDurationMs,
            currentStreakDays = currentStreakDays,
            heatmapDays = heatmapDays,
        )
    }

    private fun computeStreakDays(
        activeDates: Set<LocalDate>,
        today: LocalDate,
    ): Int {
        var cursor = when {
            today in activeDates -> today
            today.minusDays(1) in activeDates -> today.minusDays(1)
            else -> return 0
        }
        var streak = 0
        while (cursor in activeDates) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    private fun computeHeatmapDays(
        entriesByDate: Map<LocalDate, List<DatedPulseEntry>>,
        today: LocalDate,
    ): List<StatsData.HeatmapDay> {
        val rawDays = (HEATMAP_DAYS - 1 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val dayEntries = entriesByDate[date].orEmpty()
            val durationMs = dayEntries.sumOf { it.entry.readDuration.coerceAtLeast(0L) }
            val chaptersRead = dayEntries.size
            Triple(date, durationMs, chaptersRead)
        }

        val maxDurationMs = rawDays.maxOfOrNull { it.second } ?: 0L
        val maxChapters = rawDays.maxOfOrNull { it.third } ?: 0
        val useDurationScale = maxDurationMs > 0L
        val maxMetric = if (useDurationScale) maxDurationMs else maxChapters.toLong()

        return rawDays.map { (date, durationMs, chaptersRead) ->
            val intensityLevel = when {
                durationMs == 0L && chaptersRead == 0 -> 0
                maxMetric <= 0L -> 0
                else -> {
                    val metric = if (useDurationScale) durationMs else chaptersRead.toLong()
                    if (metric <= 0L) {
                        1
                    } else {
                        val ratio = metric.toDouble() / maxMetric.toDouble()
                        when {
                            ratio <= 0.25 -> 1
                            ratio <= 0.50 -> 2
                            ratio <= 0.75 -> 3
                            else -> 4
                        }
                    }
                }
            }
            StatsData.HeatmapDay(
                date = date,
                durationMs = durationMs,
                chaptersRead = chaptersRead,
                intensityLevel = intensityLevel,
            )
        }
    }

    private fun computeChapters(
        libraryManga: List<LibraryManga>,
        downloadCount: Int,
        allEntries: List<ReadingPulseEntry>,
    ): StatsData.Chapters {
        val totalChapterCount = libraryManga.sumOf { it.totalChapters }.toInt()
        val readChapterCount = libraryManga.sumOf { it.readCount }.toInt()
        val unreadChapterCount = libraryManga.sumOf { it.unreadCount.coerceAtLeast(0L) }.toInt()
        val bookmarkedCount = libraryManga.sumOf { it.bookmarkCount }.toInt()

        val completionPercent = if (totalChapterCount > 0) {
            (readChapterCount.toFloat() / totalChapterCount.toFloat()).coerceIn(0f, 1f) * 100f
        } else {
            0f
        }

        val allTimeDurationMs = allEntries.sumOf { it.readDuration.coerceAtLeast(0L) }
        val allTimeReadChapters = allEntries.count { it.readAt != null }
        val estimatedBacklogMs = if (unreadChapterCount <= 0 || allTimeDurationMs <= 0L || allTimeReadChapters <= 0) {
            null
        } else {
            ((allTimeDurationMs.toDouble() / allTimeReadChapters.toDouble()) * unreadChapterCount).toLong()
        }

        return StatsData.Chapters(
            totalChapterCount = totalChapterCount,
            readChapterCount = readChapterCount,
            unreadChapterCount = unreadChapterCount,
            downloadCount = downloadCount.coerceAtLeast(0),
            bookmarkedCount = bookmarkedCount,
            completionPercent = completionPercent,
            estimatedBacklogMs = estimatedBacklogMs,
        )
    }

    private fun computeLibraryHealth(libraryManga: List<LibraryManga>): StatsData.LibraryHealth {
        var ongoingCount = 0
        var completedCount = 0
        var hiatusCount = 0
        var unstartedCount = 0
        var startedCount = 0
        var localCount = 0

        for (item in libraryManga) {
            if (item.manga.isLocal()) {
                localCount++
            }
            if (!item.hasStarted) {
                unstartedCount++
                continue
            }
            startedCount++
            val status = item.manga.status.toInt()
            val isCompletedStatus = status == SManga.COMPLETED || status == SManga.PUBLISHING_FINISHED
            when {
                isCompletedStatus && item.unreadCount == 0L -> completedCount++
                status == SManga.ON_HIATUS -> hiatusCount++
                else -> ongoingCount++
            }
        }

        return StatsData.LibraryHealth(
            totalTitles = libraryManga.size,
            startedCount = startedCount,
            ongoingCount = ongoingCount,
            completedCount = completedCount,
            hiatusCount = hiatusCount,
            unstartedCount = unstartedCount,
            localCount = localCount,
        )
    }

    private fun computeTopSources(
        libraryManga: List<LibraryManga>,
        sourceNames: Map<Long, String>,
    ): List<StatsData.SourceStat> {
        if (libraryManga.isEmpty()) return emptyList()

        val grouped = libraryManga.groupBy { it.manga.source }
        val sorted = grouped.entries
            .map { (sourceId, items) ->
                val name = sourceNames[sourceId]?.takeIf { it.isNotBlank() } ?: sourceId.toString()
                SourceCount(
                    sourceId = sourceId,
                    name = name,
                    isLocal = sourceId == LocalSource.ID,
                    titleCount = items.size,
                )
            }
            .sortedWith(
                compareByDescending<SourceCount> { it.titleCount }
                    .thenBy { it.name.lowercase() }
                    .thenBy { it.sourceId },
            )
            .take(TOP_SOURCES_LIMIT)

        val maxCount = sorted.firstOrNull()?.titleCount ?: return emptyList()
        return sorted.map { source ->
            StatsData.SourceStat(
                sourceId = source.sourceId,
                name = source.name,
                isLocal = source.isLocal,
                titleCount = source.titleCount,
                proportion = (source.titleCount.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f),
            )
        }
    }

    private fun computeTopGenres(libraryManga: List<LibraryManga>): List<StatsData.GenreStat> {
        val countsByGenre = HashMap<String, Int>()
        for (item in libraryManga) {
            val readCount = item.readCount.toInt()
            if (readCount <= 0) continue
            val genres = item.manga.genre.orEmpty()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
            for (genre in genres) {
                countsByGenre[genre] = (countsByGenre[genre] ?: 0) + readCount
            }
        }

        if (countsByGenre.isEmpty()) return emptyList()

        val sorted = countsByGenre.entries
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenBy { it.key.lowercase() },
            )
            .take(TOP_GENRES_LIMIT)

        val maxChapters = sorted.first().value
        return sorted.map { (name, chaptersRead) ->
            StatsData.GenreStat(
                name = name,
                chaptersRead = chaptersRead,
                proportion = (chaptersRead.toFloat() / maxChapters.toFloat()).coerceIn(0f, 1f),
            )
        }
    }

    private fun computeMostReadTitles(
        filteredEntries: List<DatedPulseEntry>,
    ): List<StatsData.MostReadTitle> {
        if (filteredEntries.isEmpty()) return emptyList()

        return filteredEntries
            .groupBy { it.entry.mangaId }
            .map { (mangaId, entries) ->
                val first = entries.first().entry
                val title = entries.firstOrNull { it.entry.title.isNotBlank() }?.entry?.title ?: first.title
                StatsData.MostReadTitle(
                    mangaId = mangaId,
                    title = title,
                    cover = first.coverData,
                    chaptersRead = entries.count { it.entry.readAt != null },
                    durationMs = entries.sumOf { it.entry.readDuration.coerceAtLeast(0L) },
                )
            }
            .sortedWith(
                compareByDescending<StatsData.MostReadTitle> { it.durationMs }
                    .thenByDescending { it.chaptersRead }
                    .thenBy { it.mangaId },
            )
            .take(MOST_READ_LIMIT)
    }

    private fun computeTrackers(
        libraryManga: List<LibraryManga>,
        tracksPerManga: Map<Long, List<Track>>,
        loggedInTrackers: List<Tracker>,
    ): StatsData.Trackers {
        val trackersById = loggedInTrackers.associateBy { it.id }
        val loggedInIds = trackersById.keys
        if (loggedInIds.isEmpty()) {
            return StatsData.Trackers(
                trackedTitleCount = 0,
                trackerCount = 0,
                meanScore = Double.NaN,
                scoreHistogram = List(SCORE_BUCKETS) { 0 },
                statusCounts = StatsData.TrackerStatusCounts(
                    reading = 0,
                    completed = 0,
                    onHold = 0,
                    dropped = 0,
                ),
            )
        }

        var trackedTitleCount = 0
        var readingCount = 0
        var completedCount = 0
        var onHoldCount = 0
        var droppedCount = 0
        val mangaScores = mutableListOf<Double>()
        val histogram = IntArray(SCORE_BUCKETS)

        for (manga in libraryManga) {
            val mangaTracks = tracksPerManga[manga.id].orEmpty()
                .filter { it.trackerId in loggedInIds }
            if (mangaTracks.isEmpty()) continue

            trackedTitleCount++

            for (track in mangaTracks) {
                val tracker = trackersById[track.trackerId] ?: continue
                when (tracker.getStatus(track.status)) {
                    MR.strings.reading,
                    MR.strings.repeating,
                    MR.strings.reading_list,
                    -> readingCount++

                    MR.strings.completed,
                    MR.strings.complete_list,
                    -> completedCount++

                    MR.strings.on_hold,
                    MR.strings.paused,
                    MR.strings.on_hold_list,
                    -> onHoldCount++

                    MR.strings.dropped,
                    MR.strings.unfinished_list,
                    -> droppedCount++

                    else -> Unit
                }
            }

            val scoredTracks = mangaTracks.filter { it.score > 0.0 }
            if (scoredTracks.isNotEmpty()) {
                val mangaAverageScore = scoredTracks
                    .mapNotNull { track -> trackersById[track.trackerId]?.get10PointScore(track) }
                    .average()
                if (!mangaAverageScore.isNaN()) {
                    mangaScores.add(mangaAverageScore)
                    val bucket = mangaAverageScore.roundToInt().coerceIn(1, SCORE_BUCKETS)
                    histogram[bucket - 1]++
                }
            }
        }

        return StatsData.Trackers(
            trackedTitleCount = trackedTitleCount,
            trackerCount = loggedInTrackers.size,
            meanScore = if (mangaScores.isEmpty()) Double.NaN else mangaScores.average(),
            scoreHistogram = histogram.toList(),
            statusCounts = StatsData.TrackerStatusCounts(
                reading = readingCount,
                completed = completedCount,
                onHold = onHoldCount,
                dropped = droppedCount,
            ),
        )
    }

    private data class DatedPulseEntry(
        val entry: ReadingPulseEntry,
        val localDate: LocalDate?,
    )

    private data class SourceCount(
        val sourceId: Long,
        val name: String,
        val isLocal: Boolean,
        val titleCount: Int,
    )

    companion object {
        const val HEATMAP_DAYS = 84
        const val TOP_SOURCES_LIMIT = 3
        const val TOP_GENRES_LIMIT = 5
        const val MOST_READ_LIMIT = 3
        const val SCORE_BUCKETS = 10
    }
}
