package eu.kanade.presentation.more.stats.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.more.stats.data.StatsData
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Sync
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.steelBlue
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.surfaceInset
import tachiyomi.presentation.core.theme.tabular
import java.util.Locale

private val HistogramInsetShape = RoundedCornerShape(12.dp)
private val HistogramBarShape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
private val HistogramEmptyTickShape = RoundedCornerShape(1.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TrackerStatsCard(
    data: StatsData.Trackers,
    modifier: Modifier = Modifier,
) {
    val amber = MaterialTheme.colorScheme.amber
    val emerald = MaterialTheme.colorScheme.emerald
    val steelBlue = MaterialTheme.colorScheme.steelBlue
    val crimson = MaterialTheme.colorScheme.crimson
    val surfaceInset = MaterialTheme.colorScheme.surfaceInset

    val notApplicable = stringResource(MR.strings.not_applicable)
    val meanScoreStr = remember(data.trackedTitleCount, data.meanScore, notApplicable) {
        if (data.trackedTitleCount > 0 && !data.meanScore.isNaN()) {
            "%.2f".format(Locale.ENGLISH, data.meanScore)
        } else {
            notApplicable
        }
    }

    val buckets = remember(data.scoreHistogram) {
        List(SCORE_BUCKETS) { index ->
            data.scoreHistogram.getOrElse(index) { 0 }.coerceAtLeast(0)
        }
    }
    val maxBucketCount = remember(buckets) { buckets.maxOrNull() ?: 0 }

    StatsMatteCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
    ) {
        StatsSectionHeader(
            title = stringResource(MR.strings.label_tracker_section),
            icon = MaterialSymbols.Rounded.Sync,
            iconTint = amber,
            trailingContent = {
                if (data.trackerCount > 0) {
                    StatsPillBadge(
                        text = pluralStringResource(
                            MR.plurals.stats_tracked_across_services,
                            data.trackerCount,
                            data.trackedTitleCount,
                            data.trackerCount,
                        ),
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        containerColor = surfaceInset,
                    )
                }
            },
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (data.trackerCount == 0) {
            Text(
                text = stringResource(MR.strings.stats_no_trackers_logged_in),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    Text(
                        text = stringResource(MR.strings.label_mean_score),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = meanScoreStr,
                        style = MaterialTheme.typography.tabular.copy(
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }

                Text(
                    text = stringResource(MR.strings.stats_score_distribution),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (maxBucketCount == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(HistogramInsetShape)
                        .background(surfaceInset)
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = stringResource(MR.strings.stats_no_scored_entries),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(HistogramInsetShape)
                        .background(surfaceInset)
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    buckets.forEachIndexed { index, count ->
                        ScoreHistogramBar(
                            score = index + 1,
                            count = count,
                            maxCount = maxBucketCount,
                            barColor = amber,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            val totalStatusCount = data.statusCounts.reading +
                data.statusCounts.completed +
                data.statusCounts.onHold +
                data.statusCounts.dropped

            if (totalStatusCount > 0) {
                Spacer(modifier = Modifier.height(14.dp))

                StatsSegmentedBar(
                    segments = listOf(
                        StatsBarSegment(
                            value = data.statusCounts.reading.coerceAtLeast(0).toFloat(),
                            color = steelBlue,
                        ),
                        StatsBarSegment(
                            value = data.statusCounts.completed.coerceAtLeast(0).toFloat(),
                            color = emerald,
                        ),
                        StatsBarSegment(
                            value = data.statusCounts.onHold.coerceAtLeast(0).toFloat(),
                            color = amber,
                        ),
                        StatsBarSegment(
                            value = data.statusCounts.dropped.coerceAtLeast(0).toFloat(),
                            color = crimson,
                        ),
                    ),
                    height = 6.dp,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TrackerStatusLegendItem(
                    label = stringResource(MR.strings.reading),
                    count = data.statusCounts.reading,
                    color = steelBlue,
                )
                TrackerStatusLegendItem(
                    label = stringResource(MR.strings.completed),
                    count = data.statusCounts.completed,
                    color = emerald,
                )
                TrackerStatusLegendItem(
                    label = stringResource(MR.strings.on_hold),
                    count = data.statusCounts.onHold,
                    color = amber,
                )
                TrackerStatusLegendItem(
                    label = stringResource(MR.strings.dropped),
                    count = data.statusCounts.dropped,
                    color = crimson,
                )
            }
        }
    }
}

@Composable
private fun ScoreHistogramBar(
    score: Int,
    count: Int,
    maxCount: Int,
    barColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(HISTOGRAM_AREA_HEIGHT),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                if (count > 0) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.tabular.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    val barHeight = (HISTOGRAM_MAX_BAR_HEIGHT * (count.toFloat() / maxCount.toFloat()))
                        .coerceAtLeast(HISTOGRAM_MIN_BAR_HEIGHT)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .height(barHeight)
                            .clip(HistogramBarShape)
                            .background(barColor),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .height(2.dp)
                            .clip(HistogramEmptyTickShape)
                            .background(MaterialTheme.colorScheme.subtle.copy(alpha = 0.35f)),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = score.toString(),
            style = MaterialTheme.typography.tabular.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = if (count > 0) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.subtle
            },
            maxLines = 1,
        )
    }
}

@Composable
private fun TrackerStatusLegendItem(
    label: String,
    count: Int,
    color: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.tabular.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

private const val SCORE_BUCKETS = 10
private val HISTOGRAM_MAX_BAR_HEIGHT = 64.dp
private val HISTOGRAM_MIN_BAR_HEIGHT = 4.dp
private val HISTOGRAM_AREA_HEIGHT = 84.dp
