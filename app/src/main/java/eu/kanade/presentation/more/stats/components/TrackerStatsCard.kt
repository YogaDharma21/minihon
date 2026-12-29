package eu.kanade.presentation.more.stats.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.more.stats.data.StatsData
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.steelBlue
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.tabular
import java.util.Locale

@Composable
internal fun TrackerStatsCard(
    data: StatsData.Trackers,
    modifier: Modifier = Modifier,
) {
    val amber = MaterialTheme.colorScheme.amber
    val emerald = MaterialTheme.colorScheme.emerald
    val steelBlue = MaterialTheme.colorScheme.steelBlue
    val crimson = MaterialTheme.colorScheme.crimson
    val subtle = MaterialTheme.colorScheme.subtle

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

    val trailing = if (data.trackerCount > 0) {
        pluralStringResource(
            MR.plurals.stats_tracked_across_services,
            data.trackerCount,
            data.trackedTitleCount,
            data.trackerCount,
        )
    } else {
        null
    }

    Column(modifier = modifier.fillMaxWidth()) {
        StatsSectionLabel(
            title = stringResource(MR.strings.label_tracker_section),
            trailingText = trailing,
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (data.trackerCount == 0) {
            Text(
                text = stringResource(MR.strings.stats_no_trackers_logged_in),
                style = MaterialTheme.typography.bodySmall,
                color = subtle,
            )
            return
        }

        StatsKeyValueRow(
            label = stringResource(MR.strings.label_mean_score),
            value = meanScoreStr,
            valueColor = MaterialTheme.colorScheme.onSurface,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(MR.strings.stats_score_distribution),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = subtle,
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (maxBucketCount == 0) {
            Text(
                text = stringResource(MR.strings.stats_no_scored_entries),
                style = MaterialTheme.typography.bodySmall,
                color = subtle,
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                buckets.forEachIndexed { index, count ->
                    ScoreHistogramBar(
                        score = index + 1,
                        count = count,
                        maxCount = maxBucketCount,
                        barColor = steelBlue,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            StatsSectionDivider()
        }

        val totalStatusCount = data.statusCounts.reading +
            data.statusCounts.completed +
            data.statusCounts.onHold +
            data.statusCounts.dropped

        if (totalStatusCount > 0) {
            Spacer(modifier = Modifier.height(16.dp))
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
                height = 2.dp,
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        StatsKeyValueRow(
            label = stringResource(MR.strings.reading),
            value = data.statusCounts.reading.toString(),
        )
        StatsKeyValueRow(
            label = stringResource(MR.strings.completed),
            value = data.statusCounts.completed.toString(),
        )
        StatsKeyValueRow(
            label = stringResource(MR.strings.on_hold),
            value = data.statusCounts.onHold.toString(),
        )
        StatsKeyValueRow(
            label = stringResource(MR.strings.dropped),
            value = data.statusCounts.dropped.toString(),
            showDivider = false,
        )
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
                            fontWeight = FontWeight.Normal,
                        ),
                        color = MaterialTheme.colorScheme.subtle,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    val barHeight = (HISTOGRAM_MAX_BAR_HEIGHT * (count.toFloat() / maxCount.toFloat()))
                        .coerceAtLeast(HISTOGRAM_MIN_BAR_HEIGHT)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.58f)
                            .height(barHeight)
                            .background(barColor),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.58f)
                            .height(1.dp)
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
                fontWeight = FontWeight.Normal,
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

private const val SCORE_BUCKETS = 10
private val HISTOGRAM_MAX_BAR_HEIGHT = 56.dp
private val HISTOGRAM_MIN_BAR_HEIGHT = 3.dp
private val HISTOGRAM_AREA_HEIGHT = 76.dp
