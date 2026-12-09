package eu.kanade.presentation.browse.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.manga.components.MangaCover
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.asMangaCover
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.surfaceInset
import tachiyomi.domain.manga.model.MangaCover as MangaCoverModel

const val GLOBAL_SEARCH_PREVIEW_CAP = 6

private val CarouselCardWidth = 136.dp
private val CarouselCardHeight = 252.dp
private val ViewAllCardWidth = 124.dp
private val CarouselCardShape = RoundedCornerShape(14.dp)
private val CarouselCoverShape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
private val InLibraryPillBackdrop = Color(0xE60A0A0B)
private val PrimaryTextColor = Color(0xFFF4F4F2)
private val SecondaryTextColor = Color(0xFF9CA3AF)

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
    focusedSourceId: Long?,
    previewCap: Int = GLOBAL_SEARCH_PREVIEW_CAP,
): SearchCarouselPreview {
    val total = items.size
    if (focusedSourceId != null || total <= previewCap) {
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
    focusedSourceId: Long? = null,
    onClickViewAll: () -> Unit = {},
) {
    if (titles.isEmpty()) {
        EmptyResultItem()
        return
    }

    val preview = buildSearchCarouselPreview(
        items = titles,
        focusedSourceId = focusedSourceId,
    )

    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(
            items = preview.visibleItems,
            key = { it.url },
        ) { item ->
            val title by getManga(item)
            BentoSearchMangaCard(
                title = title.title,
                cover = title.asMangaCover(),
                isFavorite = title.favorite,
                onClick = { onClick(title) },
                onLongClick = { onLongClick(title) },
                modifier = Modifier.width(CarouselCardWidth),
            )
        }

        if (preview.hasOverflow) {
            item(key = "view-all") {
                ViewAllCard(
                    remainingCount = preview.remainingCount,
                    totalCount = preview.totalCount,
                    onClick = onClickViewAll,
                )
            }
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
    val borderColor = if (isFavorite) {
        MaterialTheme.colorScheme.emerald
    } else {
        MaterialTheme.colorScheme.borderHairline
    }

    Surface(
        modifier = modifier
            .clip(CarouselCardShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        shape = CarouselCardShape,
        color = BentoCardDefaults.IconWellColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth()) {
                MangaCover.Book(
                    modifier = Modifier.fillMaxWidth(),
                    data = cover,
                    shape = CarouselCoverShape,
                )
                if (isFavorite) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                        shape = BentoCardDefaults.PillShape,
                        color = InLibraryPillBackdrop,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.emerald),
                    ) {
                        Text(
                            text = stringResource(MR.strings.in_library),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.emerald,
                            ),
                        )
                    }
                }
            }

            Text(
                text = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 8.dp),
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = PrimaryTextColor,
                ),
            )
        }
    }
}

@Composable
private fun ViewAllCard(
    remainingCount: Int,
    totalCount: Int,
    onClick: () -> Unit,
) {
    val borderColor = MaterialTheme.colorScheme.borderHairline
    Box(
        modifier = Modifier
            .width(ViewAllCardWidth)
            .height(CarouselCardHeight)
            .clip(CarouselCardShape)
            .background(MaterialTheme.colorScheme.surfaceInset)
            .drawBehind {
                val strokeWidth = 1.dp.toPx()
                val radius = 14.dp.toPx()
                drawRoundRect(
                    color = borderColor,
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(
                        width = strokeWidth,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f),
                    ),
                )
            }
            .combinedClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "+$remainingCount",
                maxLines = 1,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 22.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                    color = PrimaryTextColor,
                ),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(MR.strings.global_search_view_all_count, totalCount),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                    color = SecondaryTextColor,
                ),
            )
        }
    }
}

@Composable
private fun EmptyResultItem() {
    Text(
        text = stringResource(MR.strings.no_results_found),
        modifier = Modifier
            .padding(
                horizontal = 14.dp,
                vertical = 8.dp,
            ),
        style = MaterialTheme.typography.bodySmall.copy(
            color = SecondaryTextColor,
        ),
    )
}
