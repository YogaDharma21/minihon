package eu.kanade.presentation.more.stats.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.stats.data.StatsData
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.subtle

@Composable
internal fun TopSourcesCard(
    sources: List<StatsData.SourceStat>,
    modifier: Modifier = Modifier,
) {
    val barColor = MaterialTheme.colorScheme.secondary
    val visible = sources.take(MAX_VISIBLE_SOURCES)

    Column(modifier = modifier.fillMaxWidth()) {
        StatsSectionLabel(title = stringResource(MR.strings.stats_top_sources))
        Spacer(modifier = Modifier.height(6.dp))
        if (visible.isEmpty()) {
            Text(
                text = stringResource(MR.strings.none),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.subtle,
            )
        } else {
            visible.forEachIndexed { index, source ->
                StatsLabeledBarRow(
                    label = if (source.isLocal) {
                        stringResource(MR.strings.local_source)
                    } else {
                        source.name
                    },
                    value = source.titleCount.toString(),
                    progress = source.proportion,
                    barColor = barColor,
                    showDivider = index < visible.lastIndex,
                )
            }
        }
    }
}

private const val MAX_VISIBLE_SOURCES = 3
