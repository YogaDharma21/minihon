package eu.kanade.presentation.updates

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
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
import mihon.icons.materialsymbols.rounded.KeyboardArrowDown
import mihon.icons.materialsymbols.roundedfilled.Bookmark
import mihon.icons.materialsymbols.roundedfilled.CheckCircle
import tachiyomi.domain.updates.model.UpdatesWithRelations
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ListGroupHeader
import tachiyomi.presentation.core.components.StatusLineIndicator
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.components.rememberStatusLineColors
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.surfaceInset
import tachiyomi.presentation.core.util.selectedBackground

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
            .padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.small),
    ) {
        Text(
            text = stringResource(MR.strings.updates_last_update_info, relativeTimeSpanString(lastUpdated)),
            fontStyle = FontStyle.Italic,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
        )
    }
}

internal fun LazyListScope.updatesUiItems(
    uiModels: List<UpdatesUiModel>,
    selectionMode: Boolean,
    onUpdateSelected: (UpdatesItem, Boolean, Boolean) -> Unit,
    onClickCover: (UpdatesItem) -> Unit,
    onClickUpdate: (UpdatesItem) -> Unit,
    @Suppress("UNUSED_PARAMETER")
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
                ListGroupHeader(
                    modifier = Modifier.animateItem(),
                    text = relativeDateText(date),
                )
            }
        }
        val mangaGroups = groupUpdatesByManga(items)
        mangaGroups.forEach { mangaGroup ->
            val firstItem = mangaGroup.first()
            val mangaId = firstItem.update.mangaId
            val cardIndex = itemIndex++
            item(
                key = "updates-manga-${date ?: "nodate"}-$mangaId-${firstItem.update.chapterId}",
                contentType = "card",
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .cascadeItemMotion(index = cardIndex)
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
                        UpdatesMangaGroupCard(
                            mangaGroup = mangaGroup,
                            isCollapsed = mangaId in collapsedMangaIds,
                            selectionMode = selectionMode,
                            onUpdateSelected = onUpdateSelected,
                            onClickCover = { onClickCover(firstItem) }.takeIf { !selectionMode },
                            onClickUpdate = onClickUpdate,
                            onToggleCollapse = { onToggleMangaCollapse(mangaId) },
                        )
                    }
                }
            }
        }
    }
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
private fun UpdatesCardHeaderRow(
    mangaTitle: String,
    relativeTime: String,
    textAlpha: Float,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = mangaTitle,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall.copy(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = textAlpha),
                fontWeight = FontWeight.Medium,
                lineHeight = 18.sp,
            ),
        )

        Text(
            text = relativeTime,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.subtle,
        )
    }
}

@Composable
private fun UpdatesInsetContextDeck(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceInset,
        shape = RoundedCornerShape(11.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content,
        )
    }
}

@Composable
private fun UpdatesMangaGroupCard(
    mangaGroup: List<UpdatesItem>,
    isCollapsed: Boolean,
    selectionMode: Boolean,
    onUpdateSelected: (UpdatesItem, Boolean, Boolean) -> Unit,
    onClickCover: (() -> Unit)?,
    onClickUpdate: (UpdatesItem) -> Unit,
    onToggleCollapse: () -> Unit,
) {
    val firstItem = mangaGroup.first()
    val hasUnread = mangaGroup.any { !it.update.read }
    val textAlpha = if (!hasUnread) DISABLED_ALPHA else 1f
    val relativeTime = relativeTimeSpanString(firstItem.update.dateFetch.toEpochMilliseconds())
    val (previewChapters, overflowChapters) = splitUpdateGroupChapters(mangaGroup)

    val rotation by animateFloatAsState(
        targetValue = if (isCollapsed) -90f else 0f,
        label = "collapse_chevron_rotation",
    )

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .heightIn(min = 136.dp),
            verticalAlignment = Alignment.Top,
        ) {
            UpdatesShowcaseCover(
                coverData = firstItem.update.coverData,
                onClick = onClickCover,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 136.dp)
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                UpdatesCardHeaderRow(
                    mangaTitle = firstItem.update.mangaTitle,
                    relativeTime = relativeTime,
                    textAlpha = textAlpha,
                )

                UpdatesInsetContextDeck {
                    previewChapters.forEachIndexed { index, updatesItem ->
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
                            downloadStateProvider = updatesItem.downloadStateProvider,
                            compact = true,
                        )
                        if (index < previewChapters.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.borderHairline,
                                thickness = 0.5.dp,
                            )
                        }
                    }

                    if (overflowChapters.isNotEmpty()) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.borderHairline,
                            thickness = 0.5.dp,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    role = Role.Button,
                                    onClick = onToggleCollapse,
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (isCollapsed) {
                                    stringResource(MR.strings.updates_more_chapters, overflowChapters.size)
                                } else {
                                    stringResource(MR.strings.global_search_empty_sources_hide)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = if (hasUnread) {
                                    MaterialTheme.colorScheme.emerald
                                } else {
                                    MaterialTheme.colorScheme.subtle
                                },
                            )
                            Icon(
                                imageVector = MaterialSymbols.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.subtle,
                                modifier = Modifier
                                    .size(16.dp)
                                    .rotate(rotation),
                            )
                        }
                    }
                }
            }
        }

        if (!isCollapsed && overflowChapters.isNotEmpty()) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.borderHairline,
                thickness = 1.dp,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceInset),
            ) {
                overflowChapters.forEachIndexed { index, updatesItem ->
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
                        downloadStateProvider = updatesItem.downloadStateProvider,
                    )
                    if (index < overflowChapters.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.borderHairline,
                            thickness = 0.5.dp,
                        )
                    }
                }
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
    downloadStateProvider: () -> Download.State,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val haptic = LocalHapticFeedback.current
    val statusColors = rememberStatusLineColors()
    val textAlpha = if (update.read) DISABLED_ALPHA else 1f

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
            .then(
                if (compact) {
                    Modifier
                        .heightIn(min = 34.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                } else {
                    Modifier
                        .height(40.dp)
                        .padding(horizontal = 12.dp)
                },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusLineIndicator(
                color = if (!update.read) statusColors.emerald else statusColors.inactiveBar,
                width = 3.dp,
                height = 16.dp,
                contentDescription = if (!update.read) stringResource(MR.strings.unread) else null,
            )
            Spacer(modifier = Modifier.width(6.dp))
            if (update.bookmark) {
                Icon(
                    imageVector = MaterialSymbols.RoundedFilled.Bookmark,
                    contentDescription = stringResource(MR.strings.action_filter_bookmarked),
                    modifier = Modifier.size(13.dp),
                    tint = MaterialTheme.colorScheme.amber,
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = update.chapterName,
                maxLines = 1,
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = LocalContentColor.current.copy(alpha = textAlpha),
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(weight = 1f, fill = false),
            )
            if (readProgress != null) {
                DotSeparatorText()
                Text(
                    text = readProgress,
                    maxLines = 1,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = LocalContentColor.current.copy(alpha = DISABLED_ALPHA),
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (downloadStateProvider() == Download.State.DOWNLOADED) {
            Icon(
                imageVector = MaterialSymbols.RoundedFilled.CheckCircle,
                contentDescription = stringResource(MR.strings.label_downloaded),
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(13.dp),
                tint = MaterialTheme.colorScheme.emerald,
            )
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
    val statusColors = rememberStatusLineColors()
    val textAlpha = if (update.read) DISABLED_ALPHA else 1f
    val relativeTime = relativeTimeSpanString(update.dateFetch.toEpochMilliseconds())
    val isDownloaded = downloadStateProvider() == Download.State.DOWNLOADED
    val statusLabel = when {
        isDownloaded -> stringResource(MR.strings.label_downloaded)
        update.bookmark -> stringResource(MR.strings.action_filter_bookmarked)
        !update.read -> stringResource(MR.strings.unread)
        else -> stringResource(MR.strings.label_read_chapters)
    }
    val contextText = buildUpdateContextText(
        readProgress = readProgress,
        scanlator = update.scanlator,
        statusLabel = statusLabel,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = 136.dp)
            .selectedBackground(selected)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    onLongClick()
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
            ),
        verticalAlignment = Alignment.Top,
    ) {
        UpdatesShowcaseCover(
            coverData = update.coverData,
            onClick = onClickCover,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .heightIn(min = 136.dp)
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            UpdatesCardHeaderRow(
                mangaTitle = update.mangaTitle,
                relativeTime = relativeTime,
                textAlpha = textAlpha,
            )

            UpdatesInsetContextDeck {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!update.read) {
                        StatusLineIndicator(
                            color = statusColors.emerald,
                            width = 3.dp,
                            height = 14.dp,
                            contentDescription = stringResource(MR.strings.unread),
                        )
                    }
                    if (update.bookmark) {
                        Icon(
                            imageVector = MaterialSymbols.RoundedFilled.Bookmark,
                            contentDescription = stringResource(MR.strings.action_filter_bookmarked),
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.amber,
                        )
                    }
                    Text(
                        text = update.chapterName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = textAlpha),
                        modifier = Modifier.weight(1f),
                    )
                    if (isDownloaded) {
                        Icon(
                            imageVector = MaterialSymbols.RoundedFilled.CheckCircle,
                            contentDescription = stringResource(MR.strings.label_downloaded),
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.emerald,
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.borderHairline,
                    thickness = 0.5.dp,
                )

                Text(
                    text = contextText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.subtle,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun UpdatesShowcaseCover(
    coverData: tachiyomi.domain.manga.model.MangaCover,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val minHeight = 136.dp
    val measurePolicy = remember {
        object : MeasurePolicy {
            override fun MeasureScope.measure(
                measurables: List<Measurable>,
                constraints: Constraints,
            ): MeasureResult {
                val minHeightPx = minHeight.roundToPx()
                val placeables = measurables.map { it.measure(constraints) }
                val width = constraints.constrainWidth(placeables.maxOfOrNull { it.width } ?: 96.dp.roundToPx())
                val height = if (constraints.hasBoundedHeight) {
                    constraints.maxHeight
                } else {
                    constraints.constrainHeight(maxOf(minHeightPx, placeables.maxOfOrNull { it.height } ?: 0))
                }
                return layout(width, height) {
                    placeables.forEach { it.placeRelative(0, 0) }
                }
            }

            // Prevents tall cover bitmaps from inflating short cards under Row(IntrinsicSize.Min).
            override fun IntrinsicMeasureScope.minIntrinsicHeight(
                measurables: List<IntrinsicMeasurable>,
                width: Int,
            ): Int = minHeight.roundToPx()

            override fun IntrinsicMeasureScope.maxIntrinsicHeight(
                measurables: List<IntrinsicMeasurable>,
                width: Int,
            ): Int = minHeight.roundToPx()
        }
    }

    Layout(
        modifier = modifier
            .width(96.dp)
            .fillMaxHeight()
            .heightIn(min = minHeight)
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
        content = {
            AsyncImage(
                model = coverData,
                placeholder = ColorPainter(Color(0x1F888888)),
                error = rememberResourceBitmapPainter(id = R.drawable.cover_error),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        },
        measurePolicy = measurePolicy,
    )
}
