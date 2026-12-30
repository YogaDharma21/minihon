package eu.kanade.presentation.manga.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.ui.manga.ChapterList
import me.saket.swipe.SwipeableActionsBox
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.BookmarkAdd
import mihon.icons.materialsymbols.rounded.BookmarkRemove
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.Delete
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.FileDownloadOff
import mihon.icons.materialsymbols.rounded.RemoveDone
import mihon.icons.materialsymbols.roundedfilled.Bookmark
import mihon.icons.materialsymbols.roundedfilled.CheckCircle
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.emerald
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
    @Suppress("UNUSED_PARAMETER")
    previewData: Any? = null,
    @Suppress("UNUSED_PARAMETER")
    fallbackPreviewData: Any? = null,
    lastPageRead: Int = 0,
    @Suppress("UNUSED_PARAMETER")
    totalPages: Int = 0,
    versions: List<ChapterList.Item> = emptyList(),
    isExpanded: Boolean = false,
    onToggleExpand: (() -> Unit)? = null,
    onVersionClick: ((ChapterList.Item) -> Unit)? = null,
    onVersionLongClick: ((ChapterList.Item) -> Unit)? = null,
) {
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

    val downloadState = downloadStateProvider()
    val hasMultiVersions = versions.size > 1 && onToggleExpand != null
    val progressLabel = formatChapterPageProgress(
        read = read,
        lastPageRead = lastPageRead,
    )
    val metaText = remember(scanlator, date, hasMultiVersions) {
        listOfNotNull(
            scanlator?.takeIf { !hasMultiVersions && it.isNotBlank() },
            date?.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
    }
    val titleColor = if (read) {
        MaterialTheme.colorScheme.subtle
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Column(modifier = modifier.fillMaxWidth()) {
        SwipeableActionsBox(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds(),
            startActions = listOfNotNull(start),
            endActions = listOfNotNull(end),
            swipeThreshold = swipeActionThreshold,
            backgroundUntilSwipeThreshold = MaterialTheme.colorScheme.background,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectedBackground(selected)
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                    )
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (bookmark) {
                        Icon(
                            imageVector = MaterialSymbols.RoundedFilled.Bookmark,
                            contentDescription = stringResource(MR.strings.action_filter_bookmarked),
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Text(
                        text = title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = titleColor,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            fontFeatureSettings = "tnum",
                        ),
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (hasMultiVersions) {
                        Text(
                            text = "+${versions.size - 1}",
                            maxLines = 1,
                            color = MaterialTheme.colorScheme.subtle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            modifier = Modifier
                                .clickable(onClick = onToggleExpand)
                                .padding(horizontal = 2.dp),
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (progressLabel != null) {
                        Text(
                            text = progressLabel,
                            maxLines = 1,
                            color = MaterialTheme.colorScheme.subtle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                    when (downloadState) {
                        Download.State.DOWNLOADED -> Icon(
                            imageVector = MaterialSymbols.RoundedFilled.CheckCircle,
                            contentDescription = stringResource(MR.strings.label_downloaded),
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.emerald,
                        )
                        Download.State.QUEUE, Download.State.DOWNLOADING -> Icon(
                            imageVector = MaterialSymbols.Rounded.Download,
                            contentDescription = stringResource(MR.strings.manga_download),
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.amber,
                        )
                        else -> Unit
                    }
                    if (metaText.isNotBlank()) {
                        Text(
                            text = metaText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.subtle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                }
            }
        }

        if (isExpanded && versions.size > 1) {
            versions.forEach { version ->
                HorizontalDivider(
                    modifier = Modifier.padding(start = 36.dp, end = 20.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.borderHairline,
                )
                ChapterVersionRow(
                    scanlator = version.chapter.scanlator,
                    dateUpload = version.chapter.dateUpload,
                    bookmark = version.chapter.bookmark,
                    selected = version.selected,
                    isStoryRead = version.isStoryRead,
                    onClick = { onVersionClick?.invoke(version) },
                    onLongClick = { onVersionLongClick?.invoke(version) },
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 20.dp),
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.borderHairline,
        )
    }
}

@Composable
private fun ChapterVersionRow(
    scanlator: String?,
    dateUpload: Instant?,
    bookmark: Boolean,
    selected: Boolean,
    isStoryRead: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scanlatorText = scanlator.takeIf { !it.isNullOrBlank() }
        ?: stringResource(MR.strings.unknown)
    val ageText = remember(dateUpload) { formatVersionAge(dateUpload) }
    val textColor = if (isStoryRead) {
        MaterialTheme.colorScheme.subtle
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectedBackground(selected)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(start = 36.dp, end = 20.dp, top = 11.dp, bottom = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (bookmark) {
                Icon(
                    imageVector = MaterialSymbols.RoundedFilled.Bookmark,
                    contentDescription = stringResource(MR.strings.action_filter_bookmarked),
                    modifier = Modifier.size(12.dp),
                    tint = MaterialTheme.colorScheme.secondary,
                )
            }
            Text(
                text = scanlatorText,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    color = textColor,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (ageText.isNotBlank()) {
            Text(
                text = ageText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontFeatureSettings = "tnum",
                    color = MaterialTheme.colorScheme.subtle,
                ),
                maxLines = 1,
            )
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
