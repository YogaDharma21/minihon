package eu.kanade.presentation.more.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.stats.components.ChaptersFunnelCard
import eu.kanade.presentation.more.stats.components.LibraryHealthCard
import eu.kanade.presentation.more.stats.components.MostReadTitlesCard
import eu.kanade.presentation.more.stats.components.ReadingPulseCard
import eu.kanade.presentation.more.stats.components.StatsIconBadge
import eu.kanade.presentation.more.stats.components.StatsMatteCard
import eu.kanade.presentation.more.stats.components.TopGenresCard
import eu.kanade.presentation.more.stats.components.TopSourcesCard
import eu.kanade.presentation.more.stats.components.TrackerStatsCard
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.QueryStats
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ObserveScrollChromeBoundary
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.steelBlue

@Composable
fun StatsScreenContent(
    state: StatsScreenState.Success,
    contentPadding: PaddingValues,
) {
    if (state.isCompletelyEmpty()) {
        StatsEmptyState(contentPadding = contentPadding)
        return
    }

    val listState = rememberLazyListState()

    ScrollbarLazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "top_spacer") {
            Spacer(modifier = Modifier.height(4.dp))
        }

        item(key = "reading_pulse") {
            ReadingPulseCard(data = state.readingPulse)
        }

        item(key = "chapters_funnel") {
            ChaptersFunnelCard(data = state.chapters)
        }

        item(key = "library_sources_row") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LibraryHealthCard(
                    data = state.libraryHealth,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                TopSourcesCard(
                    sources = state.topSources,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        }

        if (state.topGenres.isNotEmpty()) {
            item(key = "top_genres") {
                TopGenresCard(genres = state.topGenres)
            }
        }

        if (state.mostReadTitles.isNotEmpty()) {
            item(key = "most_read_titles") {
                MostReadTitlesCard(titles = state.mostReadTitles)
            }
        }

        item(key = "trackers") {
            TrackerStatsCard(data = state.trackers)
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun StatsScreenState.Success.isCompletelyEmpty(): Boolean {
    return libraryHealth.totalTitles == 0 &&
        chapters.totalChapterCount == 0 &&
        !hasAnyReadingHistory &&
        readingPulse.totalReadDurationMs == 0L &&
        readingPulse.chaptersRead == 0 &&
        readingPulse.heatmapDays.all { it.durationMs == 0L && it.chaptersRead == 0 } &&
        trackers.trackedTitleCount == 0
}

@Composable
private fun StatsEmptyState(
    contentPadding: PaddingValues,
) {
    val scrollState = rememberScrollState()
    ObserveScrollChromeBoundary(state = scrollState)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(contentPadding)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        StatsMatteCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(24.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatsIconBadge(
                    icon = MaterialSymbols.Rounded.QueryStats,
                    tint = MaterialTheme.colorScheme.steelBlue,
                    size = 44.dp,
                    iconSize = 24.dp,
                )
                Text(
                    text = stringResource(MR.strings.stats_empty_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(MR.strings.stats_empty_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
