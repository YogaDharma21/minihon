package eu.kanade.presentation.more.stats.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.stats.data.StatsData
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Label
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber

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

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            genres.take(MAX_VISIBLE_GENRES).forEach { genre ->
                StatsLabeledBarRow(
                    label = genre.name,
                    value = pluralStringResource(
                        MR.plurals.stats_chapters_read_count,
                        genre.chaptersRead,
                        genre.chaptersRead,
                    ),
                    progress = genre.proportion,
                    barColor = amber,
                )
            }
        }
    }
}

private const val MAX_VISIBLE_GENRES = 5
