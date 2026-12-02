package eu.kanade.presentation.more.stats.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.more.stats.data.StatsData
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Label
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.tabular

@Composable
internal fun TopGenresCard(
    genres: List<StatsData.GenreStat>,
    modifier: Modifier = Modifier,
) {
    val amber = MaterialTheme.colorScheme.amber

    StatsMatteCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
    ) {
        StatsSectionHeader(
            title = stringResource(MR.strings.stats_top_genres),
            icon = MaterialSymbols.AutoMirroredRounded.Label,
            iconTint = amber,
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (genres.isEmpty()) {
            Text(
                text = stringResource(MR.strings.stats_no_genres_data),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                genres.take(MAX_VISIBLE_GENRES).forEach { genre ->
                    GenreStatRow(
                        name = genre.name,
                        chaptersRead = genre.chaptersRead,
                        proportion = genre.proportion,
                        barColor = amber,
                    )
                }
            }
        }
    }
}

@Composable
private fun GenreStatRow(
    name: String,
    chaptersRead: Int,
    proportion: Float,
    barColor: Color,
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
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = pluralStringResource(
                    MR.plurals.stats_chapters_read_count,
                    chaptersRead,
                    chaptersRead,
                ),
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

private const val MAX_VISIBLE_GENRES = 5
