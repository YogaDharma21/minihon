package eu.kanade.presentation.more.stats.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.stats.data.StatsData
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Explore
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.steelBlue

@Composable
internal fun TopSourcesCard(
    sources: List<StatsData.SourceStat>,
    modifier: Modifier = Modifier,
) {
    val steelBlue = MaterialTheme.colorScheme.steelBlue

    StatsMatteCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        StatsSectionHeader(
            title = stringResource(MR.strings.stats_top_sources),
            icon = MaterialSymbols.Rounded.Explore,
            iconTint = steelBlue,
            compact = true,
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (sources.isEmpty()) {
            Text(
                text = stringResource(MR.strings.none),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                sources.take(MAX_VISIBLE_SOURCES).forEach { source ->
                    StatsLabeledBarRow(
                        label = if (source.isLocal) {
                            stringResource(MR.strings.local_source)
                        } else {
                            source.name
                        },
                        value = source.titleCount.toString(),
                        progress = source.proportion,
                        barColor = steelBlue,
                    )
                }
            }
        }
    }
}

private const val MAX_VISIBLE_SOURCES = 3
