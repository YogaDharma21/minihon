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

@Composable
internal fun TopGenresCard(
    genres: List<StatsData.GenreStat>,
    modifier: Modifier = Modifier,
) {
    val barColor = MaterialTheme.colorScheme.secondary
    val visible = genres.take(MAX_VISIBLE_GENRES)

    Column(modifier = modifier.fillMaxWidth()) {
        StatsSectionLabel(title = stringResource(MR.strings.stats_top_genres))
        Spacer(modifier = Modifier.height(6.dp))
        visible.forEachIndexed { index, genre ->
            StatsLabeledBarRow(
                label = genre.name,
                value = pluralStringResource(
                    MR.plurals.stats_chapters_read_count,
                    genre.chaptersRead,
                    genre.chaptersRead,
                ),
                progress = genre.proportion,
                barColor = barColor,
                showDivider = index < visible.lastIndex,
            )
        }
    }
}

private const val MAX_VISIBLE_GENRES = 5
