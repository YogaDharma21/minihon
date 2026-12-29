package eu.kanade.presentation.browse.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import eu.kanade.presentation.library.components.CommonMangaItemDefaults
import eu.kanade.presentation.library.components.MangaComfortableGridItem
import eu.kanade.presentation.util.cascadeItemMotion
import eu.kanade.presentation.util.formattedMessage
import kotlinx.coroutines.flow.StateFlow
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.MangaCover
import tachiyomi.domain.manga.model.asMangaCover
import tachiyomi.presentation.core.theme.borderHairline

internal data class BrowseSourceGridStyle(
    val contentPadding: PaddingValues,
    val horizontalSpacing: Dp,
    val verticalSpacing: Dp,
)

internal fun resolveBrowseSourceGridStyle(
    contentPadding: PaddingValues,
    useBentoCard: Boolean,
    itemSpacing: Dp? = null,
    layoutDirection: LayoutDirection = LayoutDirection.Ltr,
): BrowseSourceGridStyle {
    return BrowseSourceGridStyle(
        contentPadding = if (useBentoCard) {
            contentPadding
        } else {
            PaddingValues(
                start = contentPadding.calculateStartPadding(layoutDirection) + 8.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                end = contentPadding.calculateEndPadding(layoutDirection) + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 8.dp,
            )
        },
        horizontalSpacing = itemSpacing ?: if (useBentoCard) {
            SourceDrawerGridSpacing
        } else {
            CommonMangaItemDefaults.GridHorizontalSpacer
        },
        verticalSpacing = itemSpacing ?: if (useBentoCard) {
            SourceDrawerGridSpacing
        } else {
            CommonMangaItemDefaults.GridVerticalSpacer
        },
    )
}

@Composable
fun BrowseSourceComfortableGrid(
    mangaList: LazyPagingItems<StateFlow<Manga>>,
    columns: GridCells,
    contentPadding: PaddingValues,
    onMangaClick: (Manga) -> Unit,
    onMangaLongClick: (Manga) -> Unit,
    modifier: Modifier = Modifier,
    cardColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    cardBorder: BorderStroke = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
    useBentoCard: Boolean = false,
    itemSpacing: Dp? = null,
) {
    val context = LocalContext.current
    val gridStyle = resolveBrowseSourceGridStyle(
        contentPadding = contentPadding,
        useBentoCard = useBentoCard,
        itemSpacing = itemSpacing,
        layoutDirection = LocalLayoutDirection.current,
    )
    LazyVerticalGrid(
        columns = columns,
        modifier = modifier,
        contentPadding = gridStyle.contentPadding,
        verticalArrangement = Arrangement.spacedBy(gridStyle.verticalSpacing),
        horizontalArrangement = Arrangement.spacedBy(gridStyle.horizontalSpacing),
    ) {
        val prepend = mangaList.loadState.prepend
        if (prepend is LoadState.Loading) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                BrowseSourceLoadingItem()
            }
        } else if (prepend is LoadState.Error) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                BrowseSourceErrorItem(
                    message = with(context) { prepend.error.formattedMessage },
                    onRetry = mangaList::retry,
                )
            }
        }

        items(count = mangaList.itemCount) { index ->
            val manga by mangaList[index]?.collectAsState() ?: return@items
            if (useBentoCard) {
                BentoSearchMangaCard(
                    title = manga.title,
                    cover = manga.asMangaCover(),
                    isFavorite = manga.favorite,
                    onClick = { onMangaClick(manga) },
                    onLongClick = { onMangaLongClick(manga) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .cascadeItemMotion(index = index),
                )
            } else {
                BrowseSourceComfortableGridItem(
                    index = index,
                    manga = manga,
                    cardColor = cardColor,
                    cardBorder = cardBorder,
                    onClick = { onMangaClick(manga) },
                    onLongClick = { onMangaLongClick(manga) },
                )
            }
        }

        val append = mangaList.loadState.append
        if (mangaList.loadState.refresh is LoadState.Loading || append is LoadState.Loading) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                BrowseSourceLoadingItem()
            }
        } else if (append is LoadState.Error) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                BrowseSourceErrorItem(
                    message = with(context) { append.error.formattedMessage },
                    onRetry = mangaList::retry,
                )
            }
        }
    }
}

@Composable
private fun BrowseSourceComfortableGridItem(
    index: Int,
    manga: Manga,
    cardColor: Color,
    cardBorder: BorderStroke,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = onClick,
) {
    Surface(
        modifier = Modifier.cascadeItemMotion(index = index),
        shape = RoundedCornerShape(16.dp),
        color = cardColor,
        border = cardBorder,
    ) {
        MangaComfortableGridItem(
            title = manga.title,
            coverData = MangaCover(
                mangaId = manga.id,
                sourceId = manga.source,
                isMangaFavorite = manga.favorite,
                url = manga.thumbnailUrl,
                lastModified = manga.coverLastModified,
            ),
            coverAlpha = if (manga.favorite) CommonMangaItemDefaults.BrowseFavoriteCoverAlpha else 1f,
            coverBadgeStart = {
                InLibraryBadge(enabled = manga.favorite)
            },
            onLongClick = onLongClick,
            onClick = onClick,
            cardColor = cardColor,
        )
    }
}
