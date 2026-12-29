package eu.kanade.presentation.more.stats.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.stats.data.StatsData
import eu.kanade.presentation.util.toDurationString
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.time.DurationUnit
import kotlin.time.toDuration

@Composable
internal fun MostReadTitlesCard(
    titles: List<StatsData.MostReadTitle>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val none = stringResource(MR.strings.none)

    Column(modifier = modifier.fillMaxWidth()) {
        StatsSectionLabel(title = stringResource(MR.strings.stats_most_read_titles))
        Spacer(modifier = Modifier.height(6.dp))
        val visible = titles.take(MAX_VISIBLE_TITLES)
        visible.forEach { item ->
            val durationText = remember(item.durationMs, none) {
                item.durationMs
                    .toDuration(DurationUnit.MILLISECONDS)
                    .toDurationString(context, fallback = none)
            }
            StatsKeyValueRow(
                label = item.title,
                value = durationText,
            )
        }
    }
}

private const val MAX_VISIBLE_TITLES = 5
