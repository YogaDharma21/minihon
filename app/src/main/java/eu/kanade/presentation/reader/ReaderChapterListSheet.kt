package eu.kanade.presentation.reader

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.transformations
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.components.relativeDateText
import eu.kanade.presentation.manga.components.ChapterGroupHeader
import eu.kanade.presentation.manga.components.ChapterThumbnailDotState
import eu.kanade.presentation.manga.components.DotSeparatorText
import eu.kanade.presentation.manga.components.computeChapterPreviewProgress
import eu.kanade.presentation.manga.components.formatChapterPageProgress
import eu.kanade.presentation.manga.components.formatScanlatorSummaryPill
import eu.kanade.presentation.manga.components.formatVersionAge
import eu.kanade.presentation.manga.components.resolveChapterThumbnailDotState
import eu.kanade.presentation.manga.components.versionTitleAlpha
import eu.kanade.presentation.util.formatChapterNumber
import eu.kanade.tachiyomi.data.coil.ChapterPreview
import eu.kanade.tachiyomi.data.coil.VerticalFocalWindowTransformation
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.ui.reader.model.ReaderChapter
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import eu.kanade.tachiyomi.ui.reader.resolveAdjacentReaderChapters
import eu.kanade.tachiyomi.ui.reader.selectPreferredChapterVersion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.ArrowBack
import mihon.icons.materialsymbols.automirroredrounded.ArrowForward
import mihon.icons.materialsymbols.automirroredrounded.FormatListBulleted
import mihon.icons.materialsymbols.rounded.Book
import mihon.icons.materialsymbols.rounded.Bookmark
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.KeyboardArrowDown
import mihon.icons.materialsymbols.rounded.Search
import mihon.icons.materialsymbols.roundedfilled.Bookmark
import mihon.icons.materialsymbols.roundedfilled.ViewModule
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.asMangaCover
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import tachiyomi.presentation.core.components.material.SECONDARY_ALPHA
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.surfaceInset
import tachiyomi.presentation.core.util.selectedBackground
import kotlin.time.Instant

data class ReaderChapterGroup(
    val primary: ReaderChapter,
    val versions: List<ReaderChapter> = emptyList(),
    val isStoryRead: Boolean = primary.chapter.read ||
        (primary.chapter.chapterNumber > 0.0 && versions.any { it.chapter.read }),
    val isSubChapter: Boolean = false,
    val isFirstSubChapter: Boolean = false,
    val isLastSubChapter: Boolean = false,
    val hasParentAbove: Boolean = false,
    val hasSubChaptersBelow: Boolean = false,
) {
    val id: Long = primary.chapter.id
}

sealed interface ReaderChapterListItem {
    data class Header(
        val id: String,
        val baseNumber: Double,
        val label: String,
        val partCount: Int,
        val isSplit: Boolean,
    ) : ReaderChapterListItem

    data class Chapter(
        val group: ReaderChapterGroup,
    ) : ReaderChapterListItem
}

internal sealed interface ReaderChapterDisplayEntry {
    val key: Any

    data class Single(
        val group: ReaderChapterGroup,
    ) : ReaderChapterDisplayEntry {
        override val key: Any
            get() = group.id
    }

    data class SplitGroup(
        val header: ReaderChapterListItem.Header,
        val items: List<ReaderChapterGroup>,
    ) : ReaderChapterDisplayEntry {
        override val key: Any
            get() = items.firstOrNull()?.id?.let { "${header.id}-$it" } ?: header.id
    }
}

internal fun buildReaderChapterDisplayEntries(
    items: List<ReaderChapterListItem>,
): List<ReaderChapterDisplayEntry> {
    if (items.isEmpty()) return emptyList()

    val entries = ArrayList<ReaderChapterDisplayEntry>(items.size)
    var index = 0
    while (index < items.size) {
        when (val current = items[index]) {
            is ReaderChapterListItem.Header -> {
                val groupItems = mutableListOf<ReaderChapterGroup>()
                var cursor = index + 1
                while (cursor < items.size) {
                    val candidate = items[cursor]
                    if (
                        candidate is ReaderChapterListItem.Chapter &&
                        candidate.group.primary.chapter.chapterNumber > 0.0 &&
                        kotlin.math.floor(candidate.group.primary.chapter.chapterNumber) == current.baseNumber
                    ) {
                        groupItems.add(candidate.group)
                        cursor++
                    } else {
                        break
                    }
                }
                if (groupItems.isNotEmpty()) {
                    entries.add(
                        ReaderChapterDisplayEntry.SplitGroup(
                            header = current,
                            items = groupItems,
                        ),
                    )
                }
                index = cursor
            }
            is ReaderChapterListItem.Chapter -> {
                entries.add(ReaderChapterDisplayEntry.Single(current.group))
                index++
            }
        }
    }
    return entries
}

private fun ReaderChapterGroup.containsChapter(chapterId: Long): Boolean {
    return primary.chapter.id == chapterId || versions.any { it.chapter.id == chapterId }
}

internal fun findReaderChapterDisplayIndex(
    entries: List<ReaderChapterDisplayEntry>,
    currentChapterId: Long?,
): Int {
    if (currentChapterId == null) return 0
    return entries.indexOfFirst { entry ->
        when (entry) {
            is ReaderChapterDisplayEntry.Single -> entry.group.containsChapter(currentChapterId)
            is ReaderChapterDisplayEntry.SplitGroup -> entry.items.any { it.containsChapter(currentChapterId) }
        }
    }.coerceAtLeast(0)
}

internal fun countBookmarkedReaderChapters(chapters: List<ReaderChapter>): Int {
    return chapters.count { it.chapter.bookmark }
}

internal fun insertReaderEncapsulatedGroupHeaders(groups: List<ReaderChapterGroup>): List<ReaderChapterListItem> {
    if (groups.isEmpty()) return emptyList()

    val result = ArrayList<ReaderChapterListItem>(groups.size * 2)
    var i = 0
    while (i < groups.size) {
        val current = groups[i]
        val num = current.primary.chapter.chapterNumber
        if (num > 0.0) {
            val baseNum = kotlin.math.floor(num)
            val cluster = mutableListOf<ReaderChapterGroup>()
            var j = i
            while (j < groups.size) {
                val item = groups[j]
                val itemNum = item.primary.chapter.chapterNumber
                if (itemNum > 0.0 && kotlin.math.floor(itemNum) == baseNum) {
                    cluster.add(item)
                    j++
                } else {
                    break
                }
            }
            val isSplit = cluster.any { it.primary.chapter.chapterNumber != baseNum }
            if (isSplit) {
                result.add(
                    ReaderChapterListItem.Header(
                        id = "reader-group-${baseNum.toInt()}",
                        baseNumber = baseNum,
                        label = "Chapter ${baseNum.toInt()}",
                        partCount = cluster.size,
                        isSplit = true,
                    ),
                )
            }
            for (item in cluster) {
                result.add(ReaderChapterListItem.Chapter(item))
            }
            i = j
        } else {
            result.add(ReaderChapterListItem.Chapter(current))
            i++
        }
    }
    return result
}

@Composable
fun ReaderChapterListSheet(
    chapters: List<ReaderChapter>,
    currentChapterId: Long?,
    pages: List<ReaderPage> = emptyList(),
    currentPageIndex: Int = 0,
    manga: Manga? = null,
    bookmarkRevision: Int = 0,
    onDismissRequest: () -> Unit,
    onChapterClicked: (ReaderChapter) -> Unit,
    onPageClicked: (Int) -> Unit = {},
    onToggleBookmark: (ReaderChapter) -> Unit = {},
    onSelectChapterForPreview: ((ReaderChapter) -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    var searchQuery by remember { mutableStateOf("") }
    var bookmarkedOnly by remember { mutableStateOf(false) }
    var expandedGroupIds by remember { mutableStateOf(setOf<Long>()) }

    val bookmarkedCount = remember(chapters, bookmarkRevision) {
        countBookmarkedReaderChapters(chapters)
    }

    val filteredChapters = remember(chapters, searchQuery, bookmarkedOnly, bookmarkRevision) {
        filterReaderChapters(chapters, searchQuery, bookmarkedOnly)
    }

    val groupedChapters = remember(filteredChapters) {
        groupReaderChapters(filteredChapters)
    }

    val readerChapterListItems = remember(groupedChapters) {
        insertReaderEncapsulatedGroupHeaders(groupedChapters)
    }

    val readerDisplayEntries = remember(readerChapterListItems) {
        buildReaderChapterDisplayEntries(readerChapterListItems)
    }

    val initialIndex = remember(readerDisplayEntries, currentChapterId) {
        findReaderChapterDisplayIndex(readerDisplayEntries, currentChapterId)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    var previousSearchQuery by remember { mutableStateOf(searchQuery) }
    var previousBookmarkedOnly by remember { mutableStateOf(bookmarkedOnly) }
    LaunchedEffect(searchQuery, bookmarkedOnly) {
        if (previousSearchQuery != searchQuery || previousBookmarkedOnly != bookmarkedOnly) {
            previousSearchQuery = searchQuery
            previousBookmarkedOnly = bookmarkedOnly
            listState.scrollToItem(0)
        }
    }
    val gridState = rememberLazyGridState(initialFirstVisibleItemIndex = currentPageIndex.coerceAtLeast(0))
    var lastGridChapterId by remember { mutableStateOf(currentChapterId) }
    LaunchedEffect(currentChapterId) {
        if (lastGridChapterId != currentChapterId) {
            lastGridChapterId = currentChapterId
            gridState.scrollToItem(0)
        }
    }
    val thumbnailCache = remember {
        object : LruCache<String, ImageBitmap>(32 * 1024 * 1024) {
            override fun sizeOf(key: String, value: ImageBitmap): Int {
                return value.asAndroidBitmap().allocationByteCount.coerceAtLeast(1)
            }
        }
    }
    val decodeSemaphore = remember { Semaphore(4) }
    val loadSemaphore = remember { Semaphore(4) }

    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp),
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)),
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Header with segmented pill tabs and close button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Segmented Tab Selector
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceInset,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Tab 0: Chapters
                            SegmentedTabButton(
                                selected = pagerState.currentPage == 0,
                                icon = MaterialSymbols.AutoMirroredRounded.FormatListBulleted,
                                contentDescription = stringResource(MR.strings.chapters),
                                onClick = { scope.launch { pagerState.animateScrollToPage(0) } },
                            )

                            // Tab 1: Pages Grid
                            SegmentedTabButton(
                                selected = pagerState.currentPage == 1,
                                icon = MaterialSymbols.RoundedFilled.ViewModule,
                                contentDescription = "Pages",
                                onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    val headerTitle = when (pagerState.currentPage) {
                        0 -> if (bookmarkedOnly) {
                            stringResource(MR.strings.action_filter_bookmarked)
                        } else {
                            stringResource(MR.strings.chapters)
                        }
                        else -> "${pages.size} pages"
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.5.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (pagerState.currentPage == 0) {
                            Text(
                                text = "${groupedChapters.size}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Close,
                            contentDescription = stringResource(MR.strings.action_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(),
                    verticalAlignment = Alignment.Top,
                ) { page ->
                    when (page) {
                        0 -> {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ChapterSearchBar(
                                        query = searchQuery,
                                        onQueryChange = { searchQuery = it },
                                        modifier = Modifier.weight(1f),
                                    )
                                    BookmarkFilterPill(
                                        bookmarkedOnly = bookmarkedOnly,
                                        bookmarkedCount = bookmarkedCount,
                                        onClick = { bookmarkedOnly = !bookmarkedOnly },
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                if (readerDisplayEntries.isEmpty()) {
                                    val isBookmarkEmpty = bookmarkedOnly && searchQuery.isBlank()
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(240.dp),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Icon(
                                            imageVector = if (isBookmarkEmpty) {
                                                MaterialSymbols.Rounded.Bookmark
                                            } else {
                                                MaterialSymbols.Rounded.Search
                                            },
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                            modifier = Modifier.size(40.dp),
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = if (isBookmarkEmpty) {
                                                "No bookmarked chapters"
                                            } else {
                                                "No matching chapters"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 420.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        items(
                                            items = readerDisplayEntries,
                                            key = { it.key },
                                        ) { entry ->
                                            when (entry) {
                                                is ReaderChapterDisplayEntry.Single -> {
                                                    val group = entry.group
                                                    val isGroupExpanded = group.id in expandedGroupIds
                                                    ReaderChapterRow(
                                                        manga = manga,
                                                        group = group,
                                                        currentChapterId = currentChapterId,
                                                        bookmarkRevision = bookmarkRevision,
                                                        isExpanded = isGroupExpanded,
                                                        onToggleExpand = {
                                                            expandedGroupIds = if (isGroupExpanded) {
                                                                expandedGroupIds - group.id
                                                            } else {
                                                                expandedGroupIds + group.id
                                                            }
                                                        },
                                                        onChapterClicked = onChapterClicked,
                                                        onToggleBookmark = onToggleBookmark,
                                                    )
                                                }
                                                is ReaderChapterDisplayEntry.SplitGroup -> {
                                                    Surface(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 4.dp),
                                                        shape = RoundedCornerShape(16.dp),
                                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                                        border = BorderStroke(
                                                            1.dp,
                                                            MaterialTheme.colorScheme.borderHairline,
                                                        ),
                                                    ) {
                                                        Column(modifier = Modifier.fillMaxWidth()) {
                                                            ChapterGroupHeader(
                                                                title = entry.header.label,
                                                                partCount = entry.header.partCount,
                                                            )
                                                            entry.items.forEach { childGroup ->
                                                                HorizontalDivider(
                                                                    thickness = 1.dp,
                                                                    color = MaterialTheme.colorScheme.borderHairline,
                                                                )
                                                                val isGroupExpanded = childGroup.id in expandedGroupIds
                                                                ReaderChapterRow(
                                                                    manga = manga,
                                                                    group = childGroup,
                                                                    currentChapterId = currentChapterId,
                                                                    bookmarkRevision = bookmarkRevision,
                                                                    isExpanded = isGroupExpanded,
                                                                    onToggleExpand = {
                                                                        expandedGroupIds = if (isGroupExpanded) {
                                                                            expandedGroupIds - childGroup.id
                                                                        } else {
                                                                            expandedGroupIds + childGroup.id
                                                                        }
                                                                    },
                                                                    onChapterClicked = onChapterClicked,
                                                                    onToggleBookmark = onToggleBookmark,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        1 -> {
                            // Pages Scrub Preview with Chapter Switcher
                            val currChapter = chapters.firstOrNull { it.chapter.id == currentChapterId }
                            val (prevChapter, nextChapter) = remember(chapters, currChapter) {
                                currChapter?.let { resolveAdjacentReaderChapters(chapters, it) } ?: (null to null)
                            }
                            var chapterPickerOpen by remember { mutableStateOf(false) }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(440.dp),
                            ) {
                                // Chapter Switcher Controls
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (prevChapter != null) {
                                                onSelectChapterForPreview?.invoke(prevChapter)
                                            }
                                        },
                                        enabled = prevChapter != null,
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            imageVector = MaterialSymbols.AutoMirroredRounded.ArrowBack,
                                            contentDescription = "Previous Chapter",
                                            tint = if (prevChapter != null) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                            },
                                        )
                                    }

                                    Box {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceInset,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
                                            onClick = { chapterPickerOpen = true },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = currChapter?.chapter?.name ?: "Select Chapter",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.widthIn(max = 200.dp),
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = MaterialSymbols.Rounded.KeyboardArrowDown,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }

                                        if (chapterPickerOpen) {
                                            ChapterPickerDialog(
                                                chapters = chapters,
                                                currentChapterId = currentChapterId,
                                                onDismissRequest = { chapterPickerOpen = false },
                                                onSelectChapter = { chapter ->
                                                    chapterPickerOpen = false
                                                    scope.launch { gridState.scrollToItem(0) }
                                                    onSelectChapterForPreview?.invoke(chapter)
                                                },
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            if (nextChapter != null) {
                                                onSelectChapterForPreview?.invoke(nextChapter)
                                            }
                                        },
                                        enabled = nextChapter != null,
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            imageVector = MaterialSymbols.AutoMirroredRounded.ArrowForward,
                                            contentDescription = "Next Chapter",
                                            tint = if (nextChapter != null) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                            },
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Pages Thumbnail Grid
                                if (pages.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(200.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(MR.strings.information_no_recent),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    LazyVerticalGrid(
                                        state = gridState,
                                        columns = GridCells.Adaptive(minSize = 92.dp),
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        items(
                                            items = pages,
                                            key = { "${currentChapterId ?: -1L}:${it.index}" },
                                        ) { page ->
                                            PageThumbnailItem(
                                                page = page,
                                                chapterId = currentChapterId,
                                                isCurrent = page.index == currentPageIndex,
                                                thumbnailCache = thumbnailCache,
                                                decodeSemaphore = decodeSemaphore,
                                                loadSemaphore = loadSemaphore,
                                                onClick = { onPageClicked(page.index) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentedTabButton(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "tabBackground",
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "tabIconTint",
    )
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun BookmarkFilterPill(
    bookmarkedOnly: Boolean,
    bookmarkedCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (bookmarkedOnly) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val contentColor = if (bookmarkedOnly) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val border = if (bookmarkedOnly) {
        null
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline)
    }

    Surface(
        onClick = onClick,
        modifier = modifier.height(SEARCH_BAR_HEIGHT),
        shape = CircleShape,
        color = containerColor,
        border = border,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = if (bookmarkedOnly) {
                    MaterialSymbols.RoundedFilled.Bookmark
                } else {
                    MaterialSymbols.Rounded.Bookmark
                },
                contentDescription = stringResource(MR.strings.action_filter_bookmarked),
                tint = contentColor,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "$bookmarkedCount",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ReaderChapterRow(
    manga: Manga?,
    group: ReaderChapterGroup,
    currentChapterId: Long?,
    bookmarkRevision: Int,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onChapterClicked: (ReaderChapter) -> Unit,
    onToggleBookmark: (ReaderChapter) -> Unit,
) {
    val readerChapter = group.primary
    val chapter = readerChapter.chapter
    val isCurrent = chapter.id == currentChapterId ||
        group.versions.any { it.chapter.id == currentChapterId }
    val isRead = group.isStoryRead
    val isDimmed = shouldDimReaderVersion(isStoryRead = isRead, isCurrent = isCurrent)
    val isBookmarked = remember(chapter.id, chapter.bookmark, bookmarkRevision) {
        chapter.bookmark
    }
    val fallbackPreviewData = remember(
        manga?.id,
        manga?.source,
        manga?.favorite,
        manga?.thumbnailUrl,
        manga?.coverLastModified,
    ) {
        manga?.asMangaCover()
    }
    val dotState = resolveChapterThumbnailDotState(
        read = isRead,
        lastPageRead = chapter.lastPageRead,
    )
    val progressFraction = computeChapterPreviewProgress(
        read = isRead,
        lastPageRead = chapter.lastPageRead,
        totalPages = readerChapter.pages?.size ?: 0,
    )
    val progressLabel = formatChapterPageProgress(
        read = isRead,
        lastPageRead = chapter.lastPageRead,
    )
    val title = if (manga?.displayMode == Manga.CHAPTER_DISPLAY_NUMBER) {
        stringResource(
            MR.strings.display_mode_chapter,
            formatChapterNumber(chapter.chapterNumber),
        )
    } else {
        chapter.name
    }
    val dateText = relativeDateText(chapter.dateUpload)
    val hasDate = dateText.isNotBlank()
    val hasMultiVersions = group.versions.size > 1
    val singleScanlator = chapter.scanlator?.takeIf { !hasMultiVersions && it.isNotBlank() }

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
    val subtitleStyle = remember(bodySmall, contentColor, isDimmed) {
        bodySmall
            .merge(
                color = contentColor.copy(
                    alpha = if (isDimmed) DISABLED_ALPHA else SECONDARY_ALPHA,
                ),
            )
            .copy(fontFeatureSettings = "tnum")
    }

    val rowShape = RoundedCornerShape(14.dp)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(rowShape)
                .then(
                    if (isCurrent) {
                        Modifier
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                            .border(1.dp, MaterialTheme.colorScheme.borderHairline, rowShape)
                    } else {
                        Modifier
                    },
                )
                .clickable { onChapterClicked(readerChapter) }
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChapterPreviewThumbnail(
                previewData = manga?.let { ChapterPreview(manga = it, chapter = chapter) },
                fallbackPreviewData = fallbackPreviewData,
                read = isDimmed,
                dotState = dotState,
                progressFraction = progressFraction,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isBookmarked) {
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
                        color = contentColor.copy(
                            alpha = if (isDimmed) DISABLED_ALPHA else 1f,
                        ),
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isCurrent) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.amber.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = "READING",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.08.em,
                                ),
                                color = MaterialTheme.colorScheme.amber,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProvideTextStyle(value = subtitleStyle) {
                        if (hasDate) {
                            Text(
                                text = dateText,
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
                            primaryScanlator = chapter.scanlator ?: group.versions.firstOrNull()?.chapter?.scanlator,
                            versionCount = group.versions.size,
                            fallbackScanlator = stringResource(MR.strings.unknown),
                        )
                        ScanlatorSummaryPill(
                            text = summaryText,
                            isExpanded = isExpanded,
                            read = isDimmed,
                            onClick = onToggleExpand,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }

            IconButton(
                onClick = { onToggleBookmark(readerChapter) },
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = if (isBookmarked) {
                        MaterialSymbols.RoundedFilled.Bookmark
                    } else {
                        MaterialSymbols.Rounded.Bookmark
                    },
                    contentDescription = stringResource(MR.strings.action_filter_bookmarked),
                    tint = if (isBookmarked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    },
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        if (isExpanded && group.versions.size > 1) {
            val primaryVersionId = group.versions.firstOrNull()?.chapter?.id
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                group.versions.forEach { version ->
                    val versionIsCurrent = version.chapter.id == currentChapterId
                    val versionBookmarked = remember(
                        version.chapter.id,
                        version.chapter.bookmark,
                        bookmarkRevision,
                    ) {
                        version.chapter.bookmark
                    }
                    ScanlatorVersionPill(
                        scanlator = version.chapter.scanlator,
                        dateUpload = version.chapter.dateUpload,
                        bookmark = versionBookmarked,
                        selected = versionIsCurrent,
                        isStoryRead = shouldDimReaderVersion(
                            isStoryRead = group.isStoryRead,
                            isCurrent = versionIsCurrent,
                        ),
                        isPrimary = version.chapter.id == primaryVersionId,
                        onClick = { onChapterClicked(version) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PageThumbnailItem(
    page: ReaderPage,
    chapterId: Long?,
    isCurrent: Boolean,
    thumbnailCache: LruCache<String, ImageBitmap>,
    decodeSemaphore: Semaphore,
    loadSemaphore: Semaphore,
    onClick: () -> Unit,
) {
    val cacheKey = remember(chapterId, page.index) {
        thumbnailCacheKey(chapterId, page)
    }
    var bitmap by remember(cacheKey, page) {
        mutableStateOf(thumbnailCache.get(cacheKey))
    }

    LaunchedEffect(chapterId, page.index, page) {
        if (bitmap != null) return@LaunchedEffect

        supervisorScope {
            if (page.status != Page.State.Ready || page.stream == null) {
                launch(Dispatchers.IO) {
                    loadSemaphore.withPermit {
                        if (page.status == Page.State.Ready && page.stream != null) return@withPermit
                        try {
                            page.chapter.pageLoader?.ensurePageLoaded(page)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                        }
                    }
                }
            }

            page.statusFlow.collectLatest { status ->
                if (status != Page.State.Ready) return@collectLatest

                val cached = thumbnailCache.get(cacheKey)
                if (cached != null) {
                    bitmap = cached
                    return@collectLatest
                }

                val streamFn = page.stream ?: return@collectLatest
                try {
                    val decodedBitmap = withContext(Dispatchers.IO) {
                        decodeSemaphore.withPermit {
                            val boundsOpts = BitmapFactory.Options().apply {
                                inJustDecodeBounds = true
                            }
                            streamFn().use { BitmapFactory.decodeStream(it, null, boundsOpts) }
                            val sampleSize = calculateThumbnailSampleSize(
                                width = boundsOpts.outWidth,
                                height = boundsOpts.outHeight,
                            )
                            val decodeOpts = BitmapFactory.Options().apply {
                                inSampleSize = sampleSize
                                inPreferredConfig = Bitmap.Config.RGB_565
                            }
                            streamFn().use { BitmapFactory.decodeStream(it, null, decodeOpts) }?.asImageBitmap()
                        }
                    }
                    if (decodedBitmap != null) {
                        thumbnailCache.put(cacheKey, decodedBitmap)
                        bitmap = decodedBitmap
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .aspectRatio(3f / 4.2f)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(
                if (isCurrent) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                } else {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.borderHairline, RoundedCornerShape(8.dp))
                },
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "${page.index + 1}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                )
            }
        }

        // Page number badge at bottom right
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(4.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black.copy(alpha = 0.8f))
                .padding(horizontal = 5.dp, vertical = 2.dp),
        ) {
            Text(
                text = "${page.index + 1}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = Color.White,
            )
        }
    }
}

internal fun calculateThumbnailSampleSize(
    width: Int,
    height: Int,
    targetWidth: Int = 240,
    maxHeight: Int = 2000,
): Int {
    if (width <= 0 || height <= 0 || targetWidth <= 0 || maxHeight <= 0) return 1
    var sampleSize = 1
    while (
        (width / (sampleSize * 2)) >= targetWidth ||
        ((height / sampleSize) > maxHeight && (width / (sampleSize * 2)) >= 120)
    ) {
        sampleSize *= 2
    }
    return sampleSize
}

internal fun thumbnailCacheKey(chapterId: Long?, page: ReaderPage): String {
    return "${chapterId ?: -1L}:${page.index}"
}

internal fun shouldDimReaderVersion(
    isStoryRead: Boolean,
    isCurrent: Boolean,
): Boolean = isStoryRead && !isCurrent

internal fun groupReaderChapters(chapters: List<ReaderChapter>): List<ReaderChapterGroup> {
    if (chapters.isEmpty()) return emptyList()

    val isDescending = chapters.size >= 2 &&
        chapters.first().chapter.chapterNumber > chapters.last().chapter.chapterNumber

    val duplicatesByNumber = chapters.filter { it.chapter.chapterNumber > 0.0 }
        .groupBy { it.chapter.chapterNumber }
        .filterValues { it.size > 1 }

    val handledNumbers = HashSet<Double>()
    val deduplicated = ArrayList<ReaderChapterGroup>(chapters.size)

    for (rc in chapters) {
        val number = rc.chapter.chapterNumber
        if (number <= 0.0 || number !in duplicatesByNumber) {
            deduplicated.add(
                ReaderChapterGroup(
                    primary = rc,
                    isStoryRead = rc.chapter.read,
                ),
            )
            continue
        }

        if (handledNumbers.add(number)) {
            val group = duplicatesByNumber.getValue(number)
            val primary = selectPreferredChapterVersion(group) ?: rc
            val orderedVersions = listOf(primary) + group.filter { it.chapter.id != primary.chapter.id }
            val isStoryRead = primary.chapter.read || orderedVersions.any { it.chapter.read }
            deduplicated.add(
                ReaderChapterGroup(
                    primary = primary,
                    versions = orderedVersions,
                    isStoryRead = isStoryRead,
                ),
            )
        }
    }

    val positioned = if (isDescending) {
        val result = ArrayList<ReaderChapterGroup>(deduplicated.size)
        var i = 0
        while (i < deduplicated.size) {
            val current = deduplicated[i]
            val num = current.primary.chapter.chapterNumber
            if (num > 0.0) {
                val baseNum = kotlin.math.floor(num)
                val group = mutableListOf<ReaderChapterGroup>()
                var j = i
                while (j < deduplicated.size) {
                    val item = deduplicated[j]
                    val itemNum = item.primary.chapter.chapterNumber
                    if (itemNum > 0.0 && kotlin.math.floor(itemNum) == baseNum) {
                        group.add(item)
                        j++
                    } else {
                        break
                    }
                }
                val parentItem = group.firstOrNull { it.primary.chapter.chapterNumber == baseNum }
                val subChapters = group.filter { it.primary.chapter.chapterNumber != baseNum }
                    .sortedByDescending { it.primary.chapter.chapterNumber }

                if (parentItem != null) {
                    result.add(parentItem)
                }
                result.addAll(subChapters)
                i = j
            } else {
                result.add(current)
                i++
            }
        }
        result
    } else {
        deduplicated
    }

    return positioned.mapIndexed { index, group ->
        val num = group.primary.chapter.chapterNumber
        val isSub = num > 0.0 && (num % 1.0 != 0.0)
        val baseNum = if (isSub) kotlin.math.floor(num) else num
        val prevItem = positioned.getOrNull(index - 1)
        val nextItem = positioned.getOrNull(index + 1)
        val prevNum = prevItem?.primary?.chapter?.chapterNumber ?: -1.0
        val nextNum = nextItem?.primary?.chapter?.chapterNumber ?: -1.0

        val isFirst = isSub &&
            (prevItem == null || prevNum <= 0.0 || kotlin.math.floor(prevNum) != baseNum)
        val isLast = !isSub ||
            (nextItem == null || nextNum <= 0.0 || (nextNum % 1.0 == 0.0) || kotlin.math.floor(nextNum) != baseNum)
        val hasParent = isSub && prevItem != null && prevNum == baseNum
        val hasSubBelow = !isSub && nextItem != null && nextNum > 0.0 &&
            (nextNum % 1.0 != 0.0) && kotlin.math.floor(nextNum) == num

        group.copy(
            isSubChapter = isSub,
            isFirstSubChapter = isFirst,
            isLastSubChapter = isLast,
            hasParentAbove = hasParent,
            hasSubChaptersBelow = hasSubBelow,
        )
    }
}

internal fun filterReaderChapters(
    chapters: List<ReaderChapter>,
    query: String,
    bookmarkedOnly: Boolean = false,
): List<ReaderChapter> {
    val hasQuery = query.isNotBlank()
    if (!hasQuery && !bookmarkedOnly) return chapters
    return chapters.filter { readerChapter ->
        (!bookmarkedOnly || readerChapter.chapter.bookmark) &&
            (
                !hasQuery ||
                    readerChapter.chapter.name.contains(query, ignoreCase = true) ||
                    readerChapter.chapter.scanlator?.contains(query, ignoreCase = true) == true
                )
    }
}

private val SEARCH_BAR_HEIGHT = 40.dp

@Composable
private fun ChapterSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(SEARCH_BAR_HEIGHT),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceInset,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                singleLine = true,
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(MR.strings.action_search_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                alpha = 0.6f,
                            ),
                        )
                    }
                    innerTextField()
                },
            )
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(20.dp),
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChapterPickerDialog(
    chapters: List<ReaderChapter>,
    currentChapterId: Long?,
    onDismissRequest: () -> Unit,
    onSelectChapter: (ReaderChapter) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var pickerExpandedGroupIds by remember { mutableStateOf(emptySet<Long>()) }

    val filteredChapters = remember(chapters, searchQuery) {
        filterReaderChapters(chapters, searchQuery)
    }
    val groupedChapters = remember(filteredChapters) {
        groupReaderChapters(filteredChapters)
    }

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                Text(
                    text = stringResource(MR.strings.chapters),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                ChapterSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                val pickerInitialIndex = remember(groupedChapters, currentChapterId) {
                    groupedChapters.indexOfFirst { group ->
                        group.primary.chapter.id == currentChapterId ||
                            group.versions.any { it.chapter.id == currentChapterId }
                    }.coerceAtLeast(0)
                }
                val pickerListState = rememberLazyListState(
                    initialFirstVisibleItemIndex = pickerInitialIndex,
                )
                var previousSearchQuery by remember { mutableStateOf(searchQuery) }
                LaunchedEffect(searchQuery) {
                    if (previousSearchQuery != searchQuery) {
                        previousSearchQuery = searchQuery
                        pickerListState.scrollToItem(0)
                    }
                }
                LazyColumn(
                    state = pickerListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(
                        items = groupedChapters,
                        key = { it.id },
                    ) { group ->
                        val isGroupExpanded = group.id in pickerExpandedGroupIds
                        val isPrimarySelected = if (isGroupExpanded && group.versions.size > 1) {
                            group.primary.chapter.id == currentChapterId
                        } else {
                            group.primary.chapter.id == currentChapterId ||
                                group.versions.any { it.chapter.id == currentChapterId }
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isPrimarySelected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                                },
                                onClick = {
                                    onDismissRequest()
                                    onSelectChapter(group.primary)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = group.primary.chapter.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isPrimarySelected) {
                                                    FontWeight.Bold
                                                } else {
                                                    FontWeight.Normal
                                                },
                                            ),
                                            color = if (isPrimarySelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (!group.primary.chapter.scanlator.isNullOrBlank()) {
                                            Text(
                                                text = group.primary.chapter.scanlator.orEmpty(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    .copy(alpha = 0.6f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }

                                    if (group.versions.size > 1) {
                                        Surface(
                                            shape = RoundedCornerShape(9999.dp),
                                            color = MaterialTheme.colorScheme.surfaceInset,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
                                            modifier = Modifier
                                                .padding(end = 6.dp)
                                                .clickable {
                                                    pickerExpandedGroupIds = if (isGroupExpanded) {
                                                        pickerExpandedGroupIds - group.id
                                                    } else {
                                                        pickerExpandedGroupIds + group.id
                                                    }
                                                },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = "${group.versions.size} versions",
                                                    style = MaterialTheme.typography.labelSmall
                                                        .copy(fontFeatureSettings = "tnum"),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Icon(
                                                    imageVector = MaterialSymbols.Rounded.KeyboardArrowDown,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                    }

                                    if (isPrimarySelected) {
                                        Icon(
                                            imageVector = MaterialSymbols.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }

                            if (isGroupExpanded && group.versions.size > 1) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 2.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceInset,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        group.versions.forEach { version ->
                                            val isVersionSelected = version.chapter.id == currentChapterId
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isVersionSelected) {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                                } else {
                                                    Color.Transparent
                                                },
                                                onClick = {
                                                    onDismissRequest()
                                                    onSelectChapter(version)
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = version.chapter.name,
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontWeight = if (isVersionSelected) {
                                                                    FontWeight.Bold
                                                                } else {
                                                                    FontWeight.Normal
                                                                },
                                                            ),
                                                            color = if (isVersionSelected) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurface
                                                            },
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        if (!version.chapter.scanlator.isNullOrBlank()) {
                                                            Text(
                                                                text = version.chapter.scanlator.orEmpty(),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                    .copy(alpha = 0.6f),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        }
                                                    }

                                                    if (isVersionSelected) {
                                                        Icon(
                                                            imageVector = MaterialSymbols.Rounded.Check,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val ReaderPreviewWidth = 76.dp
private val ReaderPreviewHeight = 108.dp
private val ReaderPreviewThumbnailShape = RoundedCornerShape(10.dp)
private val ReaderPillShape = RoundedCornerShape(9999.dp)
private const val READER_READ_THUMBNAIL_ALPHA = 0.44f

@Composable
private fun ChapterPreviewThumbnail(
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
    val imageAlpha = if (read) READER_READ_THUMBNAIL_ALPHA else 1f
    val placeholderColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val dotHaloColor = MaterialTheme.colorScheme.background.copy(alpha = 0.8f)

    Box(
        modifier = modifier
            .size(width = ReaderPreviewWidth, height = ReaderPreviewHeight)
            .clip(ReaderPreviewThumbnailShape)
            .background(placeholderColor)
            .border(1.dp, MaterialTheme.colorScheme.borderHairline, ReaderPreviewThumbnailShape),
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
private fun ScanlatorSummaryPill(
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
        shape = ReaderPillShape,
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
private fun ScanlatorVersionPill(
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
        shape = ReaderPillShape,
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
