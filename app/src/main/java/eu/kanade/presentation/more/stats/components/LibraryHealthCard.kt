package eu.kanade.presentation.more.stats.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.stats.data.StatsData
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.steelBlue
import tachiyomi.presentation.core.theme.subtle

@Composable
internal fun LibraryHealthCard(
    data: StatsData.LibraryHealth,
    modifier: Modifier = Modifier,
) {
    val steelBlue = MaterialTheme.colorScheme.steelBlue
    val emerald = MaterialTheme.colorScheme.emerald
    val amber = MaterialTheme.colorScheme.amber
    val subtle = MaterialTheme.colorScheme.subtle
    val localSummary = pluralStringResource(
        MR.plurals.stats_local_titles_count,
        data.localCount,
        data.localCount,
    )

    Column(modifier = modifier.fillMaxWidth()) {
        StatsSectionLabel(
            title = stringResource(MR.strings.stats_library_health),
            trailingText = "${data.totalTitles} · $localSummary",
        )
        Spacer(modifier = Modifier.height(10.dp))
        StatsSegmentedBar(
            segments = listOf(
                StatsBarSegment(data.ongoingCount.coerceAtLeast(0).toFloat(), steelBlue),
                StatsBarSegment(data.completedCount.coerceAtLeast(0).toFloat(), emerald),
                StatsBarSegment(data.hiatusCount.coerceAtLeast(0).toFloat(), amber),
                StatsBarSegment(data.unstartedCount.coerceAtLeast(0).toFloat(), subtle),
            ),
            height = 2.dp,
        )
        Spacer(modifier = Modifier.height(4.dp))
        StatsKeyValueRow(
            label = stringResource(MR.strings.ongoing),
            value = data.ongoingCount.toString(),
        )
        StatsKeyValueRow(
            label = stringResource(MR.strings.completed),
            value = data.completedCount.toString(),
        )
        StatsKeyValueRow(
            label = stringResource(MR.strings.on_hiatus),
            value = data.hiatusCount.toString(),
        )
        StatsKeyValueRow(
            label = stringResource(MR.strings.stats_unstarted),
            value = data.unstartedCount.toString(),
            showDivider = false,
        )
    }
}
