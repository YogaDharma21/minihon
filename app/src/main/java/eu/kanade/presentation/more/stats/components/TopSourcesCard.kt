package eu.kanade.presentation.more.stats.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.more.stats.data.StatsData
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Explore
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.steelBlue
import tachiyomi.presentation.core.theme.tabular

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
                    SourceStatRow(
                        name = if (source.isLocal) {
                            stringResource(MR.strings.local_source)
                        } else {
                            source.name
                        },
                        titleCount = source.titleCount,
                        proportion = source.proportion,
                        barColor = steelBlue,
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceStatRow(
    name: String,
    titleCount: Int,
    proportion: Float,
    barColor: androidx.compose.ui.graphics.Color,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = titleCount.toString(),
                style = MaterialTheme.typography.tabular.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        StatsProportionBar(
            progress = proportion,
            fillColor = barColor,
            height = 5.dp,
        )
    }
}

private const val MAX_VISIBLE_SOURCES = 3
