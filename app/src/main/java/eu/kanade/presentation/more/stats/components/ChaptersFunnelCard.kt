package eu.kanade.presentation.more.stats.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.more.stats.data.StatsData
import eu.kanade.presentation.util.toDurationString
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.ChromeReaderMode
import mihon.icons.materialsymbols.rounded.Bookmark
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.steelBlue
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.surfaceInset
import tachiyomi.presentation.core.theme.tabular
import kotlin.math.roundToInt
import kotlin.time.DurationUnit
import kotlin.time.toDuration

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChaptersFunnelCard(
    data: StatsData.Chapters,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val none = stringResource(MR.strings.none)
    val steelBlue = MaterialTheme.colorScheme.steelBlue
    val emerald = MaterialTheme.colorScheme.emerald
    val amber = MaterialTheme.colorScheme.amber
    val surfaceInset = MaterialTheme.colorScheme.surfaceInset

    val completionPercentInt = remember(data.completionPercent) {
        data.completionPercent.roundToInt().coerceIn(0, 100)
    }

    val backlogDurationText = remember(data.estimatedBacklogMs, none) {
        data.estimatedBacklogMs?.let { backlogMs ->
            backlogMs
                .toDuration(DurationUnit.MILLISECONDS)
                .toDurationString(context, fallback = none)
        }
    }

    StatsMatteCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
    ) {
        StatsSectionHeader(
            title = stringResource(MR.strings.stats_chapters_backlog),
            icon = MaterialSymbols.AutoMirroredRounded.ChromeReaderMode,
            iconTint = steelBlue,
            trailingContent = {
                StatsPillBadge(
                    text = stringResource(MR.strings.stats_total_count, data.totalChapterCount),
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    containerColor = surfaceInset,
                )
            },
        )

        Spacer(modifier = Modifier.height(14.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(MR.strings.stats_completion_percent, completionPercentInt),
                style = MaterialTheme.typography.tabular.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (backlogDurationText != null) {
                BacklogPill(
                    durationText = backlogDurationText,
                    accentColor = steelBlue,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        StatsSegmentedBar(
            segments = listOf(
                StatsBarSegment(
                    value = data.readChapterCount.coerceAtLeast(0).toFloat(),
                    color = emerald,
                ),
                StatsBarSegment(
                    value = data.unreadChapterCount.coerceAtLeast(0).toFloat(),
                    color = surfaceInset,
                ),
            ),
            height = 8.dp,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatsMetricColumn(
                label = stringResource(MR.strings.label_read_chapters),
                value = data.readChapterCount.toString(),
                dotColor = emerald,
                modifier = Modifier.weight(1f),
            )
            StatsMetricColumn(
                label = stringResource(MR.strings.action_filter_unread),
                value = data.unreadChapterCount.toString(),
                dotColor = MaterialTheme.colorScheme.subtle,
                modifier = Modifier.weight(1f),
            )
            StatsMetricColumn(
                label = stringResource(MR.strings.label_downloaded),
                value = data.downloadCount.toString(),
                dotColor = steelBlue,
                modifier = Modifier.weight(1f),
            )
        }

        if (data.bookmarkedCount > 0) {
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(surfaceInset)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Bookmark,
                        contentDescription = null,
                        tint = amber,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(MR.strings.action_filter_bookmarked),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = data.bookmarkedCount.toString(),
                    style = MaterialTheme.typography.tabular.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun BacklogPill(
    durationText: String,
    accentColor: Color,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(MR.strings.stats_estimated_backlog),
            style = MaterialTheme.typography.labelSmall,
            color = accentColor.copy(alpha = 0.85f),
            maxLines = 1,
        )
        Text(
            text = durationText,
            style = MaterialTheme.typography.tabular.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = accentColor,
            maxLines = 1,
        )
    }
}
