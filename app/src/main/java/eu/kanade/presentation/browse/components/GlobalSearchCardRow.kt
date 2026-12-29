package eu.kanade.presentation.browse.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.library.components.CommonMangaItemDefaults
import eu.kanade.presentation.manga.components.MangaCover
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.asMangaCover
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.domain.manga.model.MangaCover as MangaCoverModel

const val GLOBAL_SEARCH_PREVIEW_CAP = 6

private val CoverShape = RoundedCornerShape(6.dp)
private val ThumbWidth = 32.dp
private val ThumbHeight = 48.dp

data class SearchCarouselPreview(
    val visibleItems: List<Manga>,
    val remainingCount: Int,
    val totalCount: Int,
) {
    val hasOverflow: Boolean
        get() = remainingCount > 0
}

fun buildSearchCarouselPreview(
    items: List<Manga>,
    previewCap: Int = GLOBAL_SEARCH_PREVIEW_CAP,
): SearchCarouselPreview {
    val total = items.size
    if (total <= previewCap) {
        return SearchCarouselPreview(
            visibleItems = items,
            remainingCount = 0,
            totalCount = total,
        )
    }
    return SearchCarouselPreview(
        visibleItems = items.take(previewCap),
        remainingCount = total - previewCap,
        totalCount = total,
    )
}

@Composable
fun GlobalSearchCardRow(
    titles: List<Manga>,
    getManga: @Composable (Manga) -> State<Manga>,
    onClick: (Manga) -> Unit,
    onLongClick: (Manga) -> Unit,
    onClickViewAll: () -> Unit = {},
) {
    if (titles.isEmpty()) {
        EmptyResultItem()
        return
    }

    val preview = buildSearchCarouselPreview(
        items = titles,
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        preview.visibleItems.forEach { item ->
            val title by getManga(item)
            GlobalSearchSeriesRow(
                title = title.title,
                cover = title.asMangaCover(),
                isFavorite = title.favorite,
                onClick = { onClick(title) },
                onLongClick = { onLongClick(title) },
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.borderHairline,
            )
        }

        if (preview.hasOverflow) {
            ViewAllRow(
                remainingCount = preview.remainingCount,
                totalCount = preview.totalCount,
                onClick = onClickViewAll,
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.borderHairline,
            )
        }
    }
}

@Composable
private fun GlobalSearchSeriesRow(
    title: String,
    cover: MangaCoverModel,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MangaCover.Book(
            modifier = Modifier
                .width(ThumbWidth)
                .height(ThumbHeight)
                .alpha(if (isFavorite) CommonMangaItemDefaults.BrowseFavoriteCoverAlpha else 1f),
            data = cover,
            shape = CoverShape,
        )

        Text(
            text = title,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
            ),
        )

        if (isFavorite) {
            Text(
                text = stringResource(MR.strings.in_library),
                maxLines = 1,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.subtle,
                ),
            )
        }
    }
}

@Composable
internal fun BentoSearchMangaCard(
    title: String,
    cover: MangaCoverModel,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        MangaCover.Book(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (isFavorite) CommonMangaItemDefaults.BrowseFavoriteCoverAlpha else 1f),
            data = cover,
            shape = CoverShape,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
            ),
        )
    }
}

@Composable
private fun ViewAllRow(
    remainingCount: Int,
    totalCount: Int,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(MR.strings.global_search_view_all_count, totalCount),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                fontFeatureSettings = "tnum",
                color = MaterialTheme.colorScheme.subtle,
            ),
        )
        Text(
            text = "+$remainingCount",
            maxLines = 1,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                fontFeatureSettings = "tnum",
                color = MaterialTheme.colorScheme.subtle,
            ),
        )
    }
}

@Composable
private fun EmptyResultItem() {
    Text(
        text = stringResource(MR.strings.no_results_found),
        modifier = Modifier
            .padding(
                horizontal = 20.dp,
                vertical = 10.dp,
            ),
        style = MaterialTheme.typography.bodySmall.copy(
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.subtle,
        ),
    )
}
