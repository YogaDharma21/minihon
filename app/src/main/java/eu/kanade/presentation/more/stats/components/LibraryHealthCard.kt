package eu.kanade.presentation.more.stats.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.more.stats.data.StatsData
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.CollectionsBookmark
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.steelBlue
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.surfaceInset
import tachiyomi.presentation.core.theme.tabular

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LibraryHealthCard(
    data: StatsData.LibraryHealth,
    modifier: Modifier = Modifier,
) {
    val steelBlue = MaterialTheme.colorScheme.steelBlue
    val emerald = MaterialTheme.colorScheme.emerald
    val amber = MaterialTheme.colorScheme.amber
    val subtle = MaterialTheme.colorScheme.subtle
    val surfaceInset = MaterialTheme.colorScheme.surfaceInset

    StatsMatteCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        StatsSectionHeader(
            title = stringResource(MR.strings.stats_library_health),
            icon = MaterialSymbols.Rounded.CollectionsBookmark,
            iconTint = emerald,
            compact = true,
        )

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = data.totalTitles.toString(),
                style = MaterialTheme.typography.tabular.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )

            StatsPillBadge(
                text = pluralStringResource(
                    MR.plurals.stats_local_titles_count,
                    data.localCount,
                    data.localCount,
                ),
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                containerColor = surfaceInset,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        StatsSegmentedBar(
            segments = listOf(
                StatsBarSegment(data.ongoingCount.coerceAtLeast(0).toFloat(), steelBlue),
                StatsBarSegment(data.completedCount.coerceAtLeast(0).toFloat(), emerald),
                StatsBarSegment(data.hiatusCount.coerceAtLeast(0).toFloat(), amber),
                StatsBarSegment(data.unstartedCount.coerceAtLeast(0).toFloat(), subtle),
            ),
            height = 6.dp,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            HealthLegendRow(
                label = stringResource(MR.strings.ongoing),
                count = data.ongoingCount,
                color = steelBlue,
            )
            HealthLegendRow(
                label = stringResource(MR.strings.completed),
                count = data.completedCount,
                color = emerald,
            )
            HealthLegendRow(
                label = stringResource(MR.strings.on_hiatus),
                count = data.hiatusCount,
                color = amber,
            )
            HealthLegendRow(
                label = stringResource(MR.strings.stats_unstarted),
                count = data.unstartedCount,
                color = subtle,
            )
        }
    }
}

@Composable
private fun HealthLegendRow(
    label: String,
    count: Int,
    color: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(6.dp))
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
