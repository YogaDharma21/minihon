package eu.kanade.presentation.manga.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.transformations
import eu.kanade.tachiyomi.data.coil.ChapterPreview
import eu.kanade.tachiyomi.data.coil.VerticalFocalWindowTransformation
import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.ui.manga.ChapterList
import me.saket.swipe.SwipeableActionsBox
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Book
import mihon.icons.materialsymbols.rounded.BookmarkAdd
import mihon.icons.materialsymbols.rounded.BookmarkRemove
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.Delete
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.FileDownloadOff
import mihon.icons.materialsymbols.rounded.RemoveDone
import mihon.icons.materialsymbols.roundedfilled.Bookmark
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.manga.model.asMangaCover
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import tachiyomi.presentation.core.components.material.SECONDARY_ALPHA
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.util.selectedBackground
import kotlin.time.Clock
import kotlin.time.Instant

@Composable
fun MangaChapterListItem(
    title: String,
    date: String?,
    scanlator: String?,
    read: Boolean,
    bookmark: Boolean,
    selected: Boolean,
    downloadStateProvider: () -> Download.State,
    chapterSwipeStartAction: LibraryPreferences.ChapterSwipeAction,
    chapterSwipeEndAction: LibraryPreferences.ChapterSwipeAction,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
    onChapterSwipe: (LibraryPreferences.ChapterSwipeAction) -> Unit,
    modifier: Modifier = Modifier,
    previewData: Any? = null,
    fallbackPreviewData: Any? = null,
    lastPageRead: Int = 0,
    totalPages: Int = 0,
    versions: List<ChapterList.Item> = emptyList(),
    isExpanded: Boolean = false,
    onToggleExpand: (() -> Unit)? = null,
    onVersionClick: ((ChapterList.Item) -> Unit)? = null,
    onVersionLongClick: ((ChapterList.Item) -> Unit)? = null,
) {
    val bodyMedium = MaterialTheme.typography.bodyMedium
    val titleStyle = remember(bodyMedium) {
        bodyMedium.copy(
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
        )
    }
    val bodySmall = MaterialTheme.typography.bodySmall
    val contentColor = LocalContentColor.current
    val subtitleStyle = remember(bodySmall, contentColor, read) {
        bodySmall
            .merge(
                color = contentColor
                    .copy(alpha = if (read) DISABLED_ALPHA else SECONDARY_ALPHA),
            )
            .copy(fontFeatureSettings = "tnum")
    }

    val start = getSwipeAction(
        action = chapterSwipeStartAction,
        read = read,
        bookmark = bookmark,
        downloadStateProvider = downloadStateProvider,
        background = MaterialTheme.colorScheme.primaryContainer,
        onSwipe = { onChapterSwipe(chapterSwipeStartAction) },
    )
    val end = getSwipeAction(
        action = chapterSwipeEndAction,
        read = read,
        bookmark = bookmark,
        downloadStateProvider = downloadStateProvider,
        background = MaterialTheme.colorScheme.primaryContainer,
        onSwipe = { onChapterSwipe(chapterSwipeEndAction) },
    )

    val dotState = resolveChapterThumbnailDotState(
        read = read,
        lastPageRead = lastPageRead,
    )
    val progressFraction = computeChapterPreviewProgress(
        read = read,
        lastPageRead = lastPageRead,
        totalPages = totalPages,
    )
    val progressLabel = formatChapterPageProgress(
        read = read,
        lastPageRead = lastPageRead,
    )

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        SwipeableActionsBox(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds(),
            startActions = listOfNotNull(start),
            endActions = listOfNotNull(end),
            swipeThreshold = swipeActionThreshold,
            backgroundUntilSwipeThreshold = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectedBackground(selected)
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChapterPreviewThumbnail(
                    previewData = previewData,
                    fallbackPreviewData = fallbackPreviewData,
                    read = read,
                    dotState = dotState,
                    progressFraction = progressFraction,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (bookmark) {
                            Icon(
                                imageVector = MaterialSymbols.RoundedFilled.Bookmark,
                                contentDescription = stringResource(MR.strings.action_filter_bookmarked),
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            text = title,
                            style = titleStyle,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = LocalContentColor.current.copy(
                                alpha = if (read) DISABLED_ALPHA else 1f,
                            ),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val hasDate = !date.isNullOrBlank()
                        val hasMultiVersions = versions.size > 1 && onToggleExpand != null
                        val singleScanlator = scanlator?.takeIf { !hasMultiVersions && it.isNotBlank() }

                        ProvideTextStyle(value = subtitleStyle) {
                            if (hasDate) {
                                Text(
                                    text = date,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (progressLabel != null || singleScanlator != null) {
                                    DotSeparatorText()
                                }
                            }
                            if (progressLabel != null) {
                                Text(
                                    text = progressLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.amber,
                                )
                                if (singleScanlator != null) {
                                    DotSeparatorText()
                                }
                            }
                            if (singleScanlator != null) {
                                Text(
                                    text = singleScanlator,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            }
                        }

                        if (hasMultiVersions) {
                            if (hasDate || progressLabel != null) {
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            val summaryText = formatScanlatorSummaryPill(
                                primaryScanlator = scanlator ?: versions.firstOrNull()?.chapter?.scanlator,
                                versionCount = versions.size,
                                fallbackScanlator = stringResource(MR.strings.unknown),
                            )
                            ScanlatorSummaryPill(
                                text = summaryText,
                                isExpanded = isExpanded,
                                read = read,
                                onClick = onToggleExpand,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                    }
                }
            }
        }

        if (isExpanded && versions.size > 1) {
            val primaryVersionId = versions.firstOrNull()?.id
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                versions.forEach { version ->
                    ScanlatorVersionPill(
                        scanlator = version.chapter.scanlator,
                        dateUpload = version.chapter.dateUpload,
                        bookmark = version.chapter.bookmark,
                        selected = version.selected,
                        isStoryRead = version.isStoryRead,
                        isPrimary = version.id == primaryVersionId,
                        onClick = { onVersionClick?.invoke(version) },
                        onLongClick = { onVersionLongClick?.invoke(version) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun ChapterPreviewThumbnail(
    previewData: Any?,
    fallbackPreviewData: Any?,
    read: Boolean,
    dotState: ChapterThumbnailDotState,
    progressFraction: Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val previewModel = remember(context, previewData) {
        if (previewData == null || previewData is ImageRequest) {
            previewData
        } else {
            ImageRequest.Builder(context)
                .data(previewData)
                .transformations(VerticalFocalWindowTransformation())
                .build()
        }
    }
    val resolvedFallbackData = fallbackPreviewData ?: (previewData as? ChapterPreview)?.manga?.asMangaCover()
    var previewFailed by remember(previewData) { mutableStateOf(false) }
    var fallbackFailed by remember(resolvedFallbackData) { mutableStateOf(false) }
    val imageAlpha = if (read) READ_THUMBNAIL_ALPHA else 1f
    val placeholderColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val dotHaloColor = MaterialTheme.colorScheme.background.copy(alpha = 0.8f)

    Box(
        modifier = modifier
            .size(width = PREVIEW_WIDTH, height = PREVIEW_HEIGHT)
            .clip(PreviewThumbnailShape)
            .background(placeholderColor)
            .border(1.dp, MaterialTheme.colorScheme.borderHairline, PreviewThumbnailShape),
    ) {
        when {
            previewModel != null && !previewFailed -> {
                AsyncImage(
                    model = previewModel,
                    placeholder = ColorPainter(placeholderColor),
                    error = ColorPainter(placeholderColor),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onSuccess = { previewFailed = false },
                    onError = { previewFailed = true },
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(imageAlpha),
                )
            }
            resolvedFallbackData != null && !fallbackFailed -> {
                AsyncImage(
                    model = resolvedFallbackData,
                    placeholder = ColorPainter(placeholderColor),
                    error = ColorPainter(placeholderColor),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onSuccess = { fallbackFailed = false },
                    onError = { fallbackFailed = true },
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(imageAlpha * 0.72f),
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(imageAlpha),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Book,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.subtle,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        if (dotState != ChapterThumbnailDotState.HIDDEN) {
            val dotColor = when (dotState) {
                ChapterThumbnailDotState.UNREAD -> MaterialTheme.colorScheme.primary
                ChapterThumbnailDotState.IN_PROGRESS -> MaterialTheme.colorScheme.amber
                ChapterThumbnailDotState.HIDDEN -> Color.Transparent
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(8.dp)
                    .background(color = dotColor, shape = CircleShape)
                    .border(1.dp, dotHaloColor, CircleShape),
            )
        }

        if (!read && progressFraction > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.amber),
                )
            }
        }
    }
}

@Composable
internal fun ScanlatorSummaryPill(
    text: String,
    isExpanded: Boolean,
    read: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (isExpanded) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val textColor = if (isExpanded) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(
            alpha = if (read) DISABLED_ALPHA else 1f,
        )
    }
    val border = if (isExpanded) {
        null
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline)
    }

    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = PillShape,
        color = containerColor,
        border = border,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.Medium,
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
internal fun ScanlatorVersionPill(
    scanlator: String?,
    dateUpload: Instant?,
    bookmark: Boolean,
    selected: Boolean,
    isStoryRead: Boolean,
    isPrimary: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val isHighlighted = selected || isPrimary
    val scanlatorText = scanlator.takeIf { !it.isNullOrBlank() }
        ?: stringResource(MR.strings.unknown)
    val ageText = remember(dateUpload) {
        formatVersionAge(dateUpload)
    }
    val borderColor = if (isHighlighted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.borderHairline
    }
    val textAlpha = versionTitleAlpha(isStoryRead)

    Surface(
        modifier = modifier,
        shape = PillShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .selectedBackground(selected)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (bookmark) {
                Icon(
                    imageVector = MaterialSymbols.RoundedFilled.Bookmark,
                    contentDescription = stringResource(MR.strings.action_filter_bookmarked),
                    modifier = Modifier.size(12.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = scanlatorText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = LocalContentColor.current.copy(alpha = textAlpha),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (ageText.isNotBlank()) {
                Text(
                    text = ageText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                        color = if (isHighlighted) {
                            MaterialTheme.colorScheme.amber.copy(alpha = textAlpha)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = textAlpha)
                        },
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

private fun getSwipeAction(
    action: LibraryPreferences.ChapterSwipeAction,
    read: Boolean,
    bookmark: Boolean,
    downloadStateProvider: () -> Download.State,
    background: Color,
    onSwipe: () -> Unit,
): me.saket.swipe.SwipeAction? {
    return when (action) {
        LibraryPreferences.ChapterSwipeAction.ToggleRead -> swipeAction(
            icon = if (!read) MaterialSymbols.Rounded.Check else MaterialSymbols.Rounded.RemoveDone,
            background = background,
            isUndo = read,
            onSwipe = onSwipe,
        )
        LibraryPreferences.ChapterSwipeAction.ToggleBookmark -> swipeAction(
            icon = if (!bookmark) MaterialSymbols.Rounded.BookmarkAdd else MaterialSymbols.Rounded.BookmarkRemove,
            background = background,
            isUndo = bookmark,
            onSwipe = onSwipe,
        )
        LibraryPreferences.ChapterSwipeAction.Download -> swipeAction(
            icon = when (downloadStateProvider()) {
                Download.State.NOT_DOWNLOADED, Download.State.ERROR -> MaterialSymbols.Rounded.Download
                Download.State.QUEUE, Download.State.DOWNLOADING -> MaterialSymbols.Rounded.FileDownloadOff
                Download.State.DOWNLOADED -> MaterialSymbols.Rounded.Delete
            },
            background = background,
            onSwipe = onSwipe,
        )
        LibraryPreferences.ChapterSwipeAction.Disabled -> null
    }
}

private fun swipeAction(
    onSwipe: () -> Unit,
    icon: ImageVector,
    background: Color,
    isUndo: Boolean = false,
): me.saket.swipe.SwipeAction {
    return me.saket.swipe.SwipeAction(
        icon = {
            Icon(
                modifier = Modifier.padding(16.dp),
                imageVector = icon,
                tint = contentColorFor(background),
                contentDescription = null,
            )
        },
        background = background,
        onSwipe = onSwipe,
        isUndo = isUndo,
    )
}

private val PREVIEW_WIDTH = 76.dp
private val PREVIEW_HEIGHT = 108.dp
private val PreviewThumbnailShape = RoundedCornerShape(10.dp)
private val PillShape = RoundedCornerShape(9999.dp)
private const val READ_THUMBNAIL_ALPHA = 0.44f
private val swipeActionThreshold = 56.dp

internal enum class ChapterThumbnailDotState {
    HIDDEN,
    UNREAD,
    IN_PROGRESS,
}

internal fun resolveChapterThumbnailDotState(
    read: Boolean,
    lastPageRead: Int,
): ChapterThumbnailDotState {
    return when {
        read -> ChapterThumbnailDotState.HIDDEN
        lastPageRead > 0 -> ChapterThumbnailDotState.IN_PROGRESS
        else -> ChapterThumbnailDotState.UNREAD
    }
}

internal fun computeChapterPreviewProgress(
    read: Boolean,
    lastPageRead: Int,
    totalPages: Int = 0,
): Float {
    if (read || lastPageRead <= 0) return 0f
    if (totalPages > 0) {
        return ((lastPageRead + 1f) / totalPages.toFloat()).coerceIn(0f, 1f)
    }
    return (0.15f + (lastPageRead - 1) * 0.03f).coerceIn(0.15f, 0.92f)
}

internal fun formatChapterPageProgress(
    read: Boolean,
    lastPageRead: Int,
): String? {
    if (read || lastPageRead <= 0) return null
    return "p.${lastPageRead + 1}"
}

internal fun formatScanlatorSummaryPill(
    primaryScanlator: String?,
    versionCount: Int,
    fallbackScanlator: String,
): String {
    val label = primaryScanlator?.takeIf { it.isNotBlank() } ?: fallbackScanlator
    val extraCount = (versionCount - 1).coerceAtLeast(0)
    return if (extraCount > 0) "$label +$extraCount" else label
}

internal fun formatVersionAge(
    dateUpload: Instant?,
    now: Instant = Clock.System.now(),
): String {
    if (dateUpload == null || dateUpload.toEpochMilliseconds() <= 0L) return ""
    val diffSeconds = (now.epochSeconds - dateUpload.epochSeconds).coerceAtLeast(0L)
    val minutes = diffSeconds / 60L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        days >= 365L -> "${days / 365L}y"
        days >= 30L -> "${days / 30L}mo"
        days >= 7L -> "${days / 7L}w"
        days >= 1L -> "${days}d"
        hours >= 1L -> "${hours}h"
        minutes >= 1L -> "${minutes}m"
        else -> "now"
    }
}

internal fun versionTitleAlpha(isStoryRead: Boolean): Float =
    if (isStoryRead) DISABLED_ALPHA else 1f

internal fun versionTitleAlpha(version: ChapterList.Item): Float =
    versionTitleAlpha(version.isStoryRead)
