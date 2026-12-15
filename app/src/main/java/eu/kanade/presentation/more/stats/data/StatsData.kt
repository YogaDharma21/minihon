package eu.kanade.presentation.more.stats.data

import androidx.compose.runtime.Immutable
import tachiyomi.domain.manga.model.MangaCover
import java.time.LocalDate

sealed interface StatsData {

    @Immutable
    data class ReadingPulse(
        val totalReadDurationMs: Long,
        val chaptersRead: Int,
        val dailyAvgDurationMs: Long,
        val currentStreakDays: Int,
        val heatmapDays: List<HeatmapDay>,
    ) : StatsData

    @Immutable
    data class HeatmapDay(
        val date: LocalDate,
        val durationMs: Long,
        val chaptersRead: Int,
        val intensityLevel: Int,
    ) : StatsData

    @Immutable
    data class Chapters(
        val totalChapterCount: Int,
        val readChapterCount: Int,
        val unreadChapterCount: Int,
        val downloadCount: Int,
        val bookmarkedCount: Int,
        val completionPercent: Float,
        val estimatedBacklogMs: Long?,
    ) : StatsData

    @Immutable
    data class LibraryHealth(
        val totalTitles: Int,
        val startedCount: Int,
        val ongoingCount: Int,
        val completedCount: Int,
        val hiatusCount: Int,
        val unstartedCount: Int,
        val localCount: Int,
    ) : StatsData

    @Immutable
    data class SourceStat(
        val sourceId: Long,
        val name: String,
        val isLocal: Boolean,
        val titleCount: Int,
        val proportion: Float,
    ) : StatsData

    @Immutable
    data class GenreStat(
        val name: String,
        val chaptersRead: Int,
        val proportion: Float,
    ) : StatsData

    @Immutable
    data class MostReadTitle(
        val mangaId: Long,
        val title: String,
        val cover: MangaCover,
        val chaptersRead: Int,
        val durationMs: Long,
    ) : StatsData

    @Immutable
    data class Trackers(
        val trackedTitleCount: Int,
        val trackerCount: Int,
        val meanScore: Double,
        val scoreHistogram: List<Int>,
        val statusCounts: TrackerStatusCounts,
    ) : StatsData

    @Immutable
    data class TrackerStatusCounts(
        val reading: Int,
        val completed: Int,
        val onHold: Int,
        val dropped: Int,
    ) : StatsData
}
