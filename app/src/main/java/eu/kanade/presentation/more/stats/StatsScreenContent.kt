package eu.kanade.presentation.more.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.more.stats.components.ChaptersFunnelCard
import eu.kanade.presentation.more.stats.components.LibraryHealthCard
import eu.kanade.presentation.more.stats.components.MostReadTitlesCard
import eu.kanade.presentation.more.stats.components.ReadingPulseCard
import eu.kanade.presentation.more.stats.components.StatsSectionDivider
import eu.kanade.presentation.more.stats.components.TopGenresCard
import eu.kanade.presentation.more.stats.components.TopSourcesCard
import eu.kanade.presentation.more.stats.components.TrackerStatsCard
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ObserveScrollChromeBoundary
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.subtle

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
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        item(key = "top_spacer") {
            Spacer(modifier = Modifier.height(28.dp))
        }

        item(key = "reading_pulse") {
            ReadingPulseCard(
                data = state.readingPulse,
                modifier = Modifier.widthIn(max = 640.dp),
            )
        }

        if (state.mostReadTitles.isNotEmpty()) {
            item(key = "divider_top_series") {
                StatsSectionDivider(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .padding(top = 40.dp, bottom = 20.dp),
                )
            }
            item(key = "most_read_titles") {
                MostReadTitlesCard(
                    titles = state.mostReadTitles,
                    modifier = Modifier.widthIn(max = 640.dp),
                )
            }
        }

        item(key = "divider_chapters") {
            StatsSectionDivider(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .padding(top = 32.dp, bottom = 20.dp),
            )
        }
        item(key = "chapters_funnel") {
            ChaptersFunnelCard(
                data = state.chapters,
                modifier = Modifier.widthIn(max = 640.dp),
            )
        }

        item(key = "divider_library") {
            StatsSectionDivider(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .padding(top = 32.dp, bottom = 20.dp),
            )
        }
        item(key = "library_health") {
            LibraryHealthCard(
                data = state.libraryHealth,
                modifier = Modifier.widthIn(max = 640.dp),
            )
        }

        if (state.topSources.isNotEmpty()) {
            item(key = "divider_sources") {
                StatsSectionDivider(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .padding(top = 32.dp, bottom = 20.dp),
                )
            }
            item(key = "top_sources") {
                TopSourcesCard(
                    sources = state.topSources,
                    modifier = Modifier.widthIn(max = 640.dp),
                )
            }
        }

        if (state.topGenres.isNotEmpty()) {
            item(key = "divider_genres") {
                StatsSectionDivider(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .padding(top = 32.dp, bottom = 20.dp),
                )
            }
            item(key = "top_genres") {
                TopGenresCard(
                    genres = state.topGenres,
                    modifier = Modifier.widthIn(max = 640.dp),
                )
            }
        }

        item(key = "divider_trackers") {
            StatsSectionDivider(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .padding(top = 32.dp, bottom = 20.dp),
            )
        }
        item(key = "trackers") {
            TrackerStatsCard(
                data = state.trackers,
                modifier = Modifier.widthIn(max = 640.dp),
            )
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(32.dp))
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
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(MR.strings.stats_empty_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(MR.strings.stats_empty_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.subtle,
                textAlign = TextAlign.Center,
            )
        }
    }
}
