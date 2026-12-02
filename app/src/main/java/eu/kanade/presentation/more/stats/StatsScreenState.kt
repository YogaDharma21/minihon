package eu.kanade.presentation.more.stats

import androidx.compose.runtime.Immutable
import eu.kanade.presentation.more.stats.data.StatsData

enum class StatsTimeframe {
    SEVEN_DAYS,
    THIRTY_DAYS,
    ALL,
}

sealed interface StatsScreenState {
    @Immutable
    data object Loading : StatsScreenState

    @Immutable
    data class Success(
        val timeframe: StatsTimeframe,
        val hasAnyReadingHistory: Boolean,
        val readingPulse: StatsData.ReadingPulse,
        val chapters: StatsData.Chapters,
        val libraryHealth: StatsData.LibraryHealth,
        val topSources: List<StatsData.SourceStat>,
        val topGenres: List<StatsData.GenreStat>,
        val mostReadTitles: List<StatsData.MostReadTitle>,
        val trackers: StatsData.Trackers,
    ) : StatsScreenState
}
