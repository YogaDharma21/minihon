package eu.kanade.presentation.more.stats.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.manga.components.MangaCover
import eu.kanade.presentation.more.stats.data.StatsData
import eu.kanade.presentation.util.toDurationString
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Book
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.surfaceInset
import tachiyomi.presentation.core.theme.tabular
import java.util.Locale
import kotlin.time.DurationUnit
import kotlin.time.toDuration

private val MostReadRowShape = RoundedCornerShape(10.dp)
private val MostReadCoverShape = RoundedCornerShape(6.dp)

@Composable
internal fun MostReadTitlesCard(
    titles: List<StatsData.MostReadTitle>,
    modifier: Modifier = Modifier,
) {
    val emerald = MaterialTheme.colorScheme.emerald
    val surfaceInset = MaterialTheme.colorScheme.surfaceInset

    StatsMatteCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
    ) {
        StatsSectionHeader(
            title = stringResource(MR.strings.stats_most_read_titles),
            icon = MaterialSymbols.Rounded.Book,
            iconTint = emerald,
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (titles.isEmpty()) {
            Text(
                text = stringResource(MR.strings.stats_no_reading_in_period),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                titles.take(MAX_VISIBLE_TITLES).forEachIndexed { index, item ->
                    MostReadTitleRow(
                        rank = index + 1,
                        item = item,
                        emerald = emerald,
                        surfaceInset = surfaceInset,
                    )
                }
            }
        }
    }
}

@Composable
private fun MostReadTitleRow(
    rank: Int,
    item: StatsData.MostReadTitle,
    emerald: Color,
    surfaceInset: Color,
) {
    val context = LocalContext.current
    val none = stringResource(MR.strings.none)

    val rankText = remember(rank) {
        "%02d".format(Locale.ENGLISH, rank)
    }
    val durationText = remember(item.durationMs, none) {
        item.durationMs
            .toDuration(DurationUnit.MILLISECONDS)
            .toDurationString(context, fallback = none)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MostReadRowShape)
            .background(surfaceInset)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = rankText,
            style = MaterialTheme.typography.tabular.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = if (rank == 1) emerald else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )

        MangaCover.Book(
            data = item.cover,
            modifier = Modifier.width(34.dp),
            shape = MostReadCoverShape,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = pluralStringResource(
                    MR.plurals.stats_chapters_read_count,
                    item.chaptersRead,
                    item.chaptersRead,
                ),
                style = MaterialTheme.typography.tabular.copy(
                    fontSize = 11.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        StatsPillBadge(
            text = durationText,
            contentColor = emerald,
        )
    }
}

private const val MAX_VISIBLE_TITLES = 3
