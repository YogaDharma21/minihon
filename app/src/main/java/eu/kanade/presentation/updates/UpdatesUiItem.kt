package eu.kanade.presentation.updates

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import eu.kanade.presentation.components.relativeDateText
import eu.kanade.presentation.manga.components.ChapterDownloadAction
import eu.kanade.presentation.manga.components.DotSeparatorText
import eu.kanade.presentation.util.cascadeItemMotion
import eu.kanade.presentation.util.relativeTimeSpanString
import eu.kanade.presentation.util.rememberResourceBitmapPainter
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.ui.updates.UpdatesItem
import kotlinx.datetime.LocalDate
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.KeyboardArrowDown
import mihon.icons.materialsymbols.roundedfilled.Bookmark
import mihon.icons.materialsymbols.roundedfilled.CheckCircle
import tachiyomi.domain.updates.model.UpdatesWithRelations
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.surfaceInset
import tachiyomi.presentation.core.util.selectedBackground

private val UpdateCoverShape = RoundedCornerShape(6.dp)
private val UpdateCoverWidth = 42.dp
private val UpdateCoverHeight = 63.dp

internal fun LazyListScope.updatesLastUpdatedItem(
    lastUpdated: Long,
) {
    item(key = "updates-lastUpdated") {
        UpdatesLastUpdatedHeader(
            lastUpdated = lastUpdated,
            modifier = Modifier
                .cascadeItemMotion(index = 0)
                .animateItem(fadeInSpec = null, fadeOutSpec = null),
        )
    }
}

@Composable
internal fun UpdatesLastUpdatedHeader(
    lastUpdated: Long,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Text(
            text = stringResource(MR.strings.updates_last_update_info, relativeTimeSpanString(lastUpdated)),
            color = MaterialTheme.colorScheme.subtle,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp,
                fontFeatureSettings = "tnum",
            ),
        )
    }
}

internal fun LazyListScope.updatesUiItems(
    uiModels: List<UpdatesUiModel>,
    selectionMode: Boolean,
    onUpdateSelected: (UpdatesItem, Boolean, Boolean) -> Unit,
    onClickCover: (UpdatesItem) -> Unit,
    onClickUpdate: (UpdatesItem) -> Unit,
    onDownloadChapter: (List<UpdatesItem>, ChapterDownloadAction) -> Unit,
    collapsedMangaIds: Set<Long> = emptySet(),
    onToggleMangaCollapse: (Long) -> Unit = {},
) {
    val groups = buildList<Pair<LocalDate?, List<UpdatesItem>>> {
        var currentDate: LocalDate? = null
        val currentItems = mutableListOf<UpdatesItem>()
        for (uiModel in uiModels) {
            when (uiModel) {
                is UpdatesUiModel.Header -> {
                    if (currentItems.isNotEmpty()) {
                        add(currentDate to currentItems.toList())
                        currentItems.clear()
                    }
                    currentDate = uiModel.date
                }
                is UpdatesUiModel.Item -> {
                    currentItems.add(uiModel.item)
                }
            }
        }
        if (currentItems.isNotEmpty()) {
            add(currentDate to currentItems.toList())
        }
    }

    var itemIndex = 1
    groups.forEach { (date, items) ->
        if (date != null) {
            item(
                key = "updatesHeader-$date",
                contentType = "header",
            ) {
                UpdatesSectionHeader(
                    text = relativeDateText(date),
                    modifier = Modifier.animateItem(),
                )
            }
        }
        val mangaGroups = groupUpdatesByManga(items)
        mangaGroups.forEach { mangaGroup ->
            val firstItem = mangaGroup.first()
            val mangaId = firstItem.update.mangaId
            val rowIndex = itemIndex++
            item(
                key = "updates-manga-${date ?: "nodate"}-$mangaId-${firstItem.update.chapterId}",
                contentType = "row",
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .cascadeItemMotion(index = rowIndex)
                        .animateItem(),
                ) {
                    if (mangaGroup.size == 1) {
                        val updatesItem = mangaGroup.first()
                        UpdatesUiItem(
                            update = updatesItem.update,
                            selected = updatesItem.selected,
                            readProgress = updatesItem.readProgressText(),
                            onLongClick = {
                                onUpdateSelected(updatesItem, !updatesItem.selected, true)
                            },
                            onClick = {
                                handleUpdateClick(updatesItem, selectionMode, onUpdateSelected, onClickUpdate)
                            },
                            onClickCover = { onClickCover(updatesItem) }.takeIf { !selectionMode },
                            downloadStateProvider = updatesItem.downloadStateProvider,
                        )
                    } else {
                        UpdatesMangaGroupRow(
                            mangaGroup = mangaGroup,
                            isCollapsed = mangaId in collapsedMangaIds,
                            selectionMode = selectionMode,
                            onUpdateSelected = onUpdateSelected,
                            onClickCover = { onClickCover(firstItem) }.takeIf { !selectionMode },
                            onClickUpdate = onClickUpdate,
                            onDownloadChapter = onDownloadChapter,
                            onToggleCollapse = { onToggleMangaCollapse(mangaId) },
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.borderHairline,
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdatesSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.subtle,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 6.dp),
    )
}

private fun handleUpdateClick(
    updatesItem: UpdatesItem,
    selectionMode: Boolean,
    onUpdateSelected: (UpdatesItem, Boolean, Boolean) -> Unit,
    onClickUpdate: (UpdatesItem) -> Unit,
) {
    if (selectionMode) {
        onUpdateSelected(updatesItem, !updatesItem.selected, false)
    } else {
        onClickUpdate(updatesItem)
    }
}

@Composable
private fun UpdatesItem.readProgressText(): String? {
    return update.lastPageRead
        .takeIf { !update.read && it > 0L }
        ?.let {
            stringResource(
                MR.strings.chapter_progress,
                it + 1,
            )
        }
}

internal fun groupUpdatesByManga(items: List<UpdatesItem>): List<List<UpdatesItem>> {
    return buildList {
        var currentMangaId: Long? = null
        val currentMangaItems = mutableListOf<UpdatesItem>()
        for (item in items) {
            if (currentMangaId != null && item.update.mangaId != currentMangaId) {
                add(currentMangaItems.toList())
                currentMangaItems.clear()
            }
            currentMangaId = item.update.mangaId
            currentMangaItems.add(item)
        }
        if (currentMangaItems.isNotEmpty()) {
            add(currentMangaItems.toList())
        }
    }
}

internal fun splitUpdateGroupChapters(items: List<UpdatesItem>): Pair<List<UpdatesItem>, List<UpdatesItem>> {
    return items.take(2) to items.drop(2)
}

internal fun buildUpdateContextText(
    readProgress: String?,
    scanlator: String?,
    statusLabel: String,
): String {
    return listOfNotNull(
        readProgress?.takeIf { it.isNotBlank() },
        scanlator?.takeIf { it.isNotBlank() },
        statusLabel.takeIf { it.isNotBlank() },
    ).joinToString(" · ")
}

@Composable
private fun UpdatesMangaGroupRow(
    mangaGroup: List<UpdatesItem>,
    isCollapsed: Boolean,
    selectionMode: Boolean,
    onUpdateSelected: (UpdatesItem, Boolean, Boolean) -> Unit,
    onClickCover: (() -> Unit)?,
    onClickUpdate: (UpdatesItem) -> Unit,
    onDownloadChapter: (List<UpdatesItem>, ChapterDownloadAction) -> Unit,
    onToggleCollapse: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val firstItem = mangaGroup.first()
    val hasUnread = mangaGroup.any { !it.update.read }
    val textAlpha = if (!hasUnread) DISABLED_ALPHA else 1f
    val rotation by animateFloatAsState(
        targetValue = if (isCollapsed) -90f else 0f,
        label = "collapse_chevron_rotation",
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectedBackground(firstItem.selected)
                .combinedClickable(
                    onClick = onToggleCollapse,
                    onLongClick = {
                        onUpdateSelected(firstItem, !firstItem.selected, true)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                )
                .padding(horizontal = 20.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            UpdatesRowCover(
                coverData = firstItem.update.coverData,
                onClick = onClickCover,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = firstItem.update.mangaTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = textAlpha),
                    ),
                )
                Text(
                    text = firstItem.update.chapterName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum",
                        color = MaterialTheme.colorScheme.subtle.copy(alpha = textAlpha),
                    ),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "${mangaGroup.size} ch",
                    maxLines = 1,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.subtle,
                )
                Icon(
                    imageVector = MaterialSymbols.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.subtle,
                    modifier = Modifier
                        .size(14.dp)
                        .rotate(rotation),
                )
            }
        }

        if (!isCollapsed) {
            mangaGroup.forEach { updatesItem ->
                HorizontalDivider(
                    modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.borderHairline,
                )
                UpdatesChapterUiItem(
                    update = updatesItem.update,
                    selected = updatesItem.selected,
                    readProgress = updatesItem.readProgressText(),
                    onLongClick = {
                        onUpdateSelected(updatesItem, !updatesItem.selected, true)
                    },
                    onClick = {
                        handleUpdateClick(updatesItem, selectionMode, onUpdateSelected, onClickUpdate)
                    },
                    onDownloadClick = {
                        onDownloadChapter(listOf(updatesItem), ChapterDownloadAction.START)
                    }.takeIf {
                        !selectionMode &&
                            updatesItem.downloadStateProvider() == Download.State.NOT_DOWNLOADED
                    },
                    downloadStateProvider = updatesItem.downloadStateProvider,
                )
            }
        }
    }
}

@Composable
private fun UpdatesChapterUiItem(
    update: UpdatesWithRelations,
    selected: Boolean,
    readProgress: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDownloadClick: (() -> Unit)?,
    downloadStateProvider: () -> Download.State,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val textAlpha = if (update.read) DISABLED_ALPHA else 1f
    val downloadState = downloadStateProvider()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectedBackground(selected)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    onLongClick()
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
            )
            .padding(start = 76.dp, end = 20.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (update.bookmark) {
                Icon(
                    imageVector = MaterialSymbols.RoundedFilled.Bookmark,
                    contentDescription = stringResource(MR.strings.action_filter_bookmarked),
                    modifier = Modifier.size(13.dp),
                    tint = MaterialTheme.colorScheme.amber,
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = update.chapterName,
                maxLines = 1,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = textAlpha),
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(weight = 1f, fill = false),
            )
            if (readProgress != null) {
                DotSeparatorText()
                Text(
                    text = readProgress,
                    maxLines = 1,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.subtle,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (downloadState == Download.State.DOWNLOADED) {
            Icon(
                imageVector = MaterialSymbols.RoundedFilled.CheckCircle,
                contentDescription = stringResource(MR.strings.label_downloaded),
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(14.dp),
                tint = MaterialTheme.colorScheme.emerald,
            )
        } else if (onDownloadClick != null) {
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                IconButton(
                    onClick = onDownloadClick,
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(24.dp),
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Download,
                        contentDescription = stringResource(MR.strings.action_download),
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.subtle,
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdatesUiItem(
    update: UpdatesWithRelations,
    selected: Boolean,
    readProgress: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onClickCover: (() -> Unit)?,
    downloadStateProvider: () -> Download.State,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val textAlpha = if (update.read) DISABLED_ALPHA else 1f
    val relativeTime = relativeTimeSpanString(update.dateFetch.toEpochMilliseconds())
    val isDownloaded = downloadStateProvider() == Download.State.DOWNLOADED

    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectedBackground(selected)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    onLongClick()
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
            )
            .padding(horizontal = 20.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        UpdatesRowCover(
            coverData = update.coverData,
            onClick = onClickCover,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = update.mangaTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = textAlpha),
                ),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (update.bookmark) {
                    Icon(
                        imageVector = MaterialSymbols.RoundedFilled.Bookmark,
                        contentDescription = stringResource(MR.strings.action_filter_bookmarked),
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.amber,
                    )
                }
                Text(
                    text = update.chapterName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum",
                        color = MaterialTheme.colorScheme.subtle.copy(alpha = textAlpha),
                    ),
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (readProgress != null) {
                    DotSeparatorText()
                    Text(
                        text = readProgress,
                        maxLines = 1,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.subtle,
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (isDownloaded) {
                Icon(
                    imageVector = MaterialSymbols.RoundedFilled.CheckCircle,
                    contentDescription = stringResource(MR.strings.label_downloaded),
                    modifier = Modifier.size(13.dp),
                    tint = MaterialTheme.colorScheme.emerald,
                )
            }
            Text(
                text = relativeTime,
                maxLines = 1,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.subtle,
            )
        }
    }
}

@Composable
private fun UpdatesRowCover(
    coverData: tachiyomi.domain.manga.model.MangaCover,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val placeholderColor = MaterialTheme.colorScheme.surfaceInset
    val placeholderPainter = remember(placeholderColor) { ColorPainter(placeholderColor) }
    AsyncImage(
        model = coverData,
        placeholder = placeholderPainter,
        error = rememberResourceBitmapPainter(id = R.drawable.cover_error),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(width = UpdateCoverWidth, height = UpdateCoverHeight)
            .clip(UpdateCoverShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
    )
}
