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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.more.stats.components.ChaptersFunnelCard
import eu.kanade.presentation.more.stats.components.LibraryHealthCard
import eu.kanade.presentation.more.stats.components.ReadingPulseCard
import eu.kanade.presentation.more.stats.components.StatsIconBadge
import eu.kanade.presentation.more.stats.components.StatsMatteCard
import eu.kanade.presentation.more.stats.components.StatsMetricColumn
import eu.kanade.presentation.more.stats.components.StatsSectionHeader
import eu.kanade.presentation.more.stats.components.TopSourcesCard
import eu.kanade.presentation.more.stats.data.StatsData
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.QueryStats
import mihon.icons.materialsymbols.rounded.Sync
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ObserveScrollChromeBoundary
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.steelBlue
import tachiyomi.presentation.core.theme.tabular
import java.util.Locale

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
        item {
            Spacer(modifier = Modifier.height(4.dp))
        }

        item {
            ReadingPulseCard(data = state.readingPulse)
        }

        item {
            ChaptersFunnelCard(data = state.chapters)
        }

        item {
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

        item {
            TrackerStatsCard(data = state.trackers)
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun StatsScreenState.Success.isCompletelyEmpty(): Boolean {
    return libraryHealth.totalTitles == 0 &&
        chapters.totalChapterCount == 0 &&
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

@Composable
private fun TrackerStatsCard(
    data: StatsData.Trackers,
) {
    val notApplicable = stringResource(MR.strings.not_applicable)
    val meanScoreStr = remember(data.trackedTitleCount, data.meanScore, notApplicable) {
        if (data.trackedTitleCount > 0 && !data.meanScore.isNaN()) {
            "%.2f".format(Locale.ENGLISH, data.meanScore)
        } else {
            notApplicable
        }
    }

    StatsMatteCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
    ) {
        StatsSectionHeader(
            title = stringResource(MR.strings.label_tracker_section),
            icon = MaterialSymbols.Rounded.Sync,
            iconTint = MaterialTheme.colorScheme.amber,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatsMetricColumn(
                label = stringResource(MR.strings.label_mean_score),
                value = if (meanScoreStr != notApplicable) "$meanScoreStr ★" else notApplicable,
            )

            StatsMetricColumn(
                label = stringResource(MR.strings.label_tracked_titles),
                value = data.trackedTitleCount.toString(),
            )

            StatsMetricColumn(
                label = stringResource(MR.strings.label_used),
                value = data.trackerCount.toString(),
            )
        }
    }
}
