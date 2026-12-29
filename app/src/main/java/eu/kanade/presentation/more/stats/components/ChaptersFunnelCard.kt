package eu.kanade.presentation.more.stats.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.stats.data.StatsData
import eu.kanade.presentation.util.toDurationString
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.math.roundToInt
import kotlin.time.DurationUnit
import kotlin.time.toDuration

@Composable
internal fun ChaptersFunnelCard(
    data: StatsData.Chapters,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val none = stringResource(MR.strings.none)

    val completionPercentInt = remember(data.completionPercent) {
        data.completionPercent.roundToInt().coerceIn(0, 100)
    }
    val readProgress = remember(data.readChapterCount, data.unreadChapterCount) {
        val read = data.readChapterCount.coerceAtLeast(0).toFloat()
        val unread = data.unreadChapterCount.coerceAtLeast(0).toFloat()
        val total = read + unread
        if (total > 0f) read / total else 0f
    }
    val backlogDurationText = remember(data.estimatedBacklogMs, none) {
        data.estimatedBacklogMs?.let { backlogMs ->
            backlogMs
                .toDuration(DurationUnit.MILLISECONDS)
                .toDurationString(context, fallback = none)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        StatsSectionLabel(
            title = stringResource(MR.strings.stats_chapters_backlog),
            trailingText = stringResource(MR.strings.stats_completion_percent, completionPercentInt),
        )
        Spacer(modifier = Modifier.height(10.dp))
        StatsProportionBar(
            progress = readProgress,
            fillColor = MaterialTheme.colorScheme.secondary,
            height = 2.dp,
        )
        Spacer(modifier = Modifier.height(4.dp))
        StatsKeyValueRow(
            label = stringResource(MR.strings.label_read_chapters),
            value = data.readChapterCount.toString(),
        )
        StatsKeyValueRow(
            label = stringResource(MR.strings.action_filter_unread),
            value = data.unreadChapterCount.toString(),
        )
        StatsKeyValueRow(
            label = stringResource(MR.strings.label_downloaded),
            value = data.downloadCount.toString(),
        )
        if (data.bookmarkedCount > 0) {
            StatsKeyValueRow(
                label = stringResource(MR.strings.action_filter_bookmarked),
                value = data.bookmarkedCount.toString(),
            )
        }
        if (backlogDurationText != null) {
            StatsKeyValueRow(
                label = stringResource(MR.strings.stats_estimated_backlog),
                value = backlogDurationText,
            )
        }
        StatsKeyValueRow(
            label = "Total",
            value = data.totalChapterCount.toString(),
            showDivider = false,
        )
    }
}
