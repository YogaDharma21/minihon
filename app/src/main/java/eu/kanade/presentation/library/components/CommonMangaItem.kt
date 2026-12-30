package eu.kanade.presentation.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.manga.components.MangaCover
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.roundedfilled.PlayArrow
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.BadgeGroup
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.util.selectedBackground
import tachiyomi.domain.manga.model.MangaCover as MangaCoverModel

object CommonMangaItemDefaults {
    val GridHorizontalSpacer = 8.dp
    val GridVerticalSpacer = 8.dp

    @Suppress("ConstPropertyName")
    const val BrowseFavoriteCoverAlpha = 0.34f
}

private val ContinueReadingButtonSizeSmall = 28.dp
private val ContinueReadingButtonSizeLarge = 32.dp

private val ContinueReadingButtonIconSizeSmall = 16.dp
private val ContinueReadingButtonIconSizeLarge = 20.dp

private val ContinueReadingButtonGridPadding = 6.dp
private val ContinueReadingButtonListSpacing = 8.dp

private const val GRID_SELECTED_COVER_ALPHA = 0.76f

private val CoverCornerShape = RoundedCornerShape(6.dp)

internal fun shouldShowReadingProgress(progress: Float?): Boolean =
    progress != null && !progress.isNaN() && progress > 0f

private fun isProgressBarVisible(progress: Float?): Boolean =
    shouldShowReadingProgress(progress) && progress != null && progress < 1f

@Composable
private fun HairlineProgressBar(
    progress: Float?,
    modifier: Modifier = Modifier,
) {
    val activeProgress = progress?.takeIf { isProgressBarVisible(it) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
            .then(
                if (activeProgress != null) {
                    Modifier.background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                } else {
                    Modifier
                },
            ),
    ) {
        if (activeProgress != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(activeProgress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.secondary),
            )
        }
    }
}

/**
 * Layout of grid item with title below the cover.
 * Accepts null [title] for a cover-only view.
 */
@Composable
fun MangaCompactGridItem(
    coverData: MangaCoverModel,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    isSelected: Boolean = false,
    title: String? = null,
    onClickContinueReading: (() -> Unit)? = null,
    coverAlpha: Float = 1f,
    unreadCount: Long = 0L,
    readProgress: Float? = null,
    coverBadgeStart: @Composable (RowScope.() -> Unit)? = null,
    coverBadgeEnd: @Composable (RowScope.() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    ZenGridMangaItem(
        modifier = modifier,
        coverData = coverData,
        title = title,
        titleMaxLines = 1,
        isSelected = isSelected,
        coverAlpha = coverAlpha,
        readProgress = readProgress,
        coverBadgeStart = coverBadgeStart,
        coverBadgeEnd = coverBadgeEnd,
        onClick = onClick,
        onLongClick = onLongClick,
        onClickContinueReading = onClickContinueReading,
    )
}

/**
 * Layout of grid item with bare cover, title, and optional hairline progress bar.
 */
@Composable
fun MangaComfortableGridItem(
    coverData: MangaCoverModel,
    title: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    isSelected: Boolean = false,
    titleMaxLines: Int = 1,
    coverAlpha: Float = 1f,
    unreadCount: Long = 0L,
    readProgress: Float? = null,
    coverBadgeStart: (@Composable RowScope.() -> Unit)? = null,
    coverBadgeEnd: (@Composable RowScope.() -> Unit)? = null,
    onClickContinueReading: (() -> Unit)? = null,
    cardColor: Color = Color.Transparent,
    modifier: Modifier = Modifier,
) {
    ZenGridMangaItem(
        modifier = modifier,
        coverData = coverData,
        title = title,
        titleMaxLines = titleMaxLines,
        isSelected = isSelected,
        coverAlpha = coverAlpha,
        readProgress = readProgress,
        coverBadgeStart = coverBadgeStart,
        coverBadgeEnd = coverBadgeEnd,
        onClick = onClick,
        onLongClick = onLongClick,
        onClickContinueReading = onClickContinueReading,
    )
}

@Composable
private fun ZenGridMangaItem(
    coverData: MangaCoverModel,
    title: String?,
    titleMaxLines: Int,
    isSelected: Boolean,
    coverAlpha: Float,
    readProgress: Float?,
    coverBadgeStart: (@Composable RowScope.() -> Unit)?,
    coverBadgeEnd: (@Composable RowScope.() -> Unit)?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onClickContinueReading: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        MangaGridCover(
            cover = {
                MangaCover.Book(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isSelected) GRID_SELECTED_COVER_ALPHA else coverAlpha)
                        .then(
                            if (isSelected) {
                                Modifier.border(2.dp, MaterialTheme.colorScheme.secondary, CoverCornerShape)
                            } else {
                                Modifier
                            },
                        ),
                    data = coverData,
                    shape = CoverCornerShape,
                )
            },
            badgesStart = coverBadgeStart,
            badgesEnd = coverBadgeEnd,
            content = {
                if (onClickContinueReading != null) {
                    ContinueReadingButton(
                        size = ContinueReadingButtonSizeLarge,
                        iconSize = ContinueReadingButtonIconSizeLarge,
                        onClick = onClickContinueReading,
                        modifier = Modifier
                            .padding(ContinueReadingButtonGridPadding)
                            .align(Alignment.BottomEnd),
                    )
                }
            },
        )
        if (title != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Normal,
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            HairlineProgressBar(progress = readProgress)
        } else if (isProgressBarVisible(readProgress)) {
            Spacer(modifier = Modifier.height(6.dp))
            HairlineProgressBar(progress = readProgress)
        }
    }
}

/**
 * Common cover layout to add contents to be drawn on top of the cover.
 */
@Composable
private fun MangaGridCover(
    modifier: Modifier = Modifier,
    cover: @Composable BoxScope.() -> Unit = {},
    badgesStart: (@Composable RowScope.() -> Unit)? = null,
    badgesEnd: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable (BoxScope.() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(MangaCover.Book.ratio),
    ) {
        cover()

        if (badgesStart != null) {
            BadgeGroup(
                modifier = Modifier
                    .padding(start = 6.dp, top = 6.dp)
                    .align(Alignment.TopStart),
                content = badgesStart,
            )
        }

        if (badgesEnd != null) {
            BadgeGroup(
                modifier = Modifier
                    .padding(top = 6.dp, end = 6.dp)
                    .align(Alignment.TopEnd),
                content = badgesEnd,
            )
        }

        content?.invoke(this)
    }
}

/**
 * Layout of list item.
 */
@Composable
fun MangaListItem(
    coverData: MangaCoverModel,
    title: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    badge: @Composable (RowScope.() -> Unit),
    isSelected: Boolean = false,
    coverAlpha: Float = 1f,
    onClickContinueReading: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    readProgress: Float? = null,
    readCount: Long? = null,
    totalChapters: Long? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectedBackground(isSelected)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MangaCover.Book(
            modifier = Modifier
                .width(40.dp)
                .height(60.dp)
                .alpha(coverAlpha),
            data = coverData,
            shape = CoverCornerShape,
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val showBar = isProgressBarVisible(readProgress)
            val showCounts = readCount != null && totalChapters != null && totalChapters > 0L
            if (showBar || showCounts) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (showBar) {
                        HairlineProgressBar(
                            progress = readProgress,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (showCounts) {
                        Text(
                            text = "$readCount / $totalChapters",
                            color = MaterialTheme.colorScheme.subtle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        BadgeGroup(content = badge)
        if (onClickContinueReading != null) {
            ContinueReadingButton(
                size = ContinueReadingButtonSizeSmall,
                iconSize = ContinueReadingButtonIconSizeSmall,
                onClick = onClickContinueReading,
                modifier = Modifier.padding(start = ContinueReadingButtonListSpacing),
            )
        }
    }
}

@Composable
private fun ContinueReadingButton(
    size: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        FilledIconButton(
            onClick = onClick,
            shape = MaterialTheme.shapes.small,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                contentColor = contentColorFor(MaterialTheme.colorScheme.primaryContainer),
            ),
            modifier = Modifier.size(size),
        ) {
            Icon(
                imageVector = MaterialSymbols.RoundedFilled.PlayArrow,
                contentDescription = stringResource(MR.strings.action_resume),
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
