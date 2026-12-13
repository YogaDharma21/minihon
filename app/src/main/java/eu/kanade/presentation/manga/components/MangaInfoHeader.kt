package eu.kanade.presentation.manga.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults.rememberTooltipPositionProvider
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.model.markdownAnnotatorConfig
import com.mikepenz.markdown.utils.getUnescapedTextInNode
import eu.kanade.presentation.components.DropdownMenu
import eu.kanade.presentation.components.DropdownMenuItem
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.util.system.copyToClipboard
import mihon.app.di.appGraph
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.OpenInNew
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.Favorite
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.Sync
import mihon.icons.materialsymbols.roundedfilled.Favorite
import mihon.icons.materialsymbols.roundedfilled.Warning
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.findChildOfType
import tachiyomi.domain.manga.model.Manga
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.steelBlue
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.util.clickableNoIndication
import tachiyomi.presentation.core.util.secondaryItemAlpha
import kotlin.math.floor
import kotlin.math.roundToInt
import tachiyomi.presentation.core.components.material.Surface as TachiyomiSurface

@Composable
fun MangaInfoBox(
    isTabletUi: Boolean,
    appBarPadding: Dp,
    manga: Manga,
    source: Source,
    sourceName: String,
    isStubSource: Boolean,
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    chapterCount: Int = 0,
    unreadChapterCount: Int = 0,
    coverModifier: Modifier = Modifier,
    titlesModifier: Modifier = Modifier,
) {
    val progress = remember(chapterCount, unreadChapterCount) {
        computeChapterProgress(total = chapterCount, unread = unreadChapterCount)
    }
    val year = remember(manga.description) {
        splitLeadingMetadataLines(manga.description).year
    }

    Box(modifier = modifier.fillMaxWidth()) {
        val context = LocalContext.current
        val canvasColor = MaterialTheme.colorScheme.background
        val backdropRequest = remember(context, manga) {
            ImageRequest.Builder(context)
                .data(manga)
                .crossfade(true)
                .build()
        }
        val backdropScrim = remember(canvasColor) {
            Brush.verticalGradient(
                0.0f to canvasColor.copy(alpha = 0.18f),
                0.32f to canvasColor.copy(alpha = 0.12f),
                0.76f to canvasColor.copy(alpha = 0.85f),
                1.0f to canvasColor,
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .clipToBounds(),
        ) {
            AsyncImage(
                model = backdropRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .blur(2.dp)
                    .alpha(0.20f),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(brush = backdropScrim),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = appBarPadding + 8.dp, bottom = 10.dp),
        ) {
            if (!isTabletUi) {
                MangaCardContentSmall(
                    manga = manga,
                    source = source,
                    sourceName = sourceName,
                    isStubSource = isStubSource,
                    progress = progress,
                    year = year,
                    onCoverClick = onCoverClick,
                    doSearch = doSearch,
                    coverModifier = coverModifier,
                    titlesModifier = titlesModifier,
                )
            } else {
                MangaCardContentLarge(
                    manga = manga,
                    source = source,
                    sourceName = sourceName,
                    isStubSource = isStubSource,
                    progress = progress,
                    year = year,
                    onCoverClick = onCoverClick,
                    doSearch = doSearch,
                    coverModifier = coverModifier,
                    titlesModifier = titlesModifier,
                )
            }
        }
    }
}

@Composable
fun MangaActionRow(
    favorite: Boolean,
    trackingCount: Int,
    onAddToLibraryClicked: () -> Unit,
    onWebViewClicked: (() -> Unit)?,
    onWebViewLongClicked: (() -> Unit)?,
    onTrackingClicked: () -> Unit,
    onEditCategory: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MangaActionButton(
            title = if (favorite) {
                stringResource(MR.strings.in_library)
            } else {
                stringResource(MR.strings.add_to_library)
            },
            icon = if (favorite) MaterialSymbols.RoundedFilled.Favorite else MaterialSymbols.Rounded.Favorite,
            active = favorite,
            onClick = onAddToLibraryClicked,
            onLongClick = onEditCategory,
        )
        MangaActionButton(
            title = if (trackingCount == 0) {
                stringResource(MR.strings.manga_tracking_tab)
            } else {
                pluralStringResource(MR.plurals.num_trackers, count = trackingCount, trackingCount)
            },
            icon = if (trackingCount == 0) MaterialSymbols.Rounded.Sync else MaterialSymbols.Rounded.Check,
            active = trackingCount > 0,
            onClick = onTrackingClicked,
        )
        MangaActionButton(
            title = stringResource(MR.strings.action_web_view),
            icon = MaterialSymbols.Rounded.Public,
            active = false,
            enabled = onWebViewClicked != null,
            onClick = onWebViewClicked ?: {},
            onLongClick = onWebViewLongClicked,
        )
    }
}

@Composable
fun ExpandableMangaDescription(
    defaultExpandState: Boolean,
    description: String?,
    tagsProvider: () -> List<String>?,
    notes: String,
    onTagSearch: (String) -> Unit,
    onCopyTagToClipboard: (tag: String) -> Unit,
    onEditNotes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val synopsis = remember(description) { splitLeadingMetadataLines(description) }
    val bodyDescription = synopsis.body ?: stringResource(MR.strings.description_placeholder)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 6.dp),
    ) {
        val (expanded, onExpanded) = rememberSaveable {
            mutableStateOf(defaultExpandState)
        }

        MangaSummary(
            description = bodyDescription,
            leadingMetadata = synopsis.leadingMetadata,
            expanded = expanded,
            notes = notes,
            onEditNotesClicked = onEditNotes,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 10.dp, end = 16.dp)
                .clickableNoIndication { onExpanded(!expanded) },
        )
        val tags = tagsProvider()
        if (!tags.isNullOrEmpty()) {
            Box(
                modifier = Modifier
                    .padding(top = 8.dp, bottom = 4.dp)
                    .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                    .fillMaxWidth(),
            ) {
                var showMenu by remember { mutableStateOf(false) }
                var tagSelected by remember { mutableStateOf("") }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(text = stringResource(MR.strings.action_search)) },
                        onClick = {
                            onTagSearch(tagSelected)
                            showMenu = false
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(MR.strings.action_copy_to_clipboard)) },
                        onClick = {
                            onCopyTagToClipboard(tagSelected)
                            showMenu = false
                        },
                    )
                }
                if (expanded) {
                    FlowRow(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        tags.forEach {
                            TagsChip(
                                modifier = DefaultTagChipModifier,
                                text = it,
                                onClick = {
                                    tagSelected = it
                                    showMenu = true
                                },
                            )
                        }
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(items = tags) {
                            TagsChip(
                                modifier = DefaultTagChipModifier,
                                text = it,
                                onClick = {
                                    tagSelected = it
                                    showMenu = true
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

private val SmallCoverWidth = 104.dp
private val SmallCoverMinHeight = 156.dp
private val CoverRadius = 10.dp

internal data class ChapterProgress(
    val total: Int,
    val read: Int,
    val unread: Int,
    val fraction: Float,
    val showProgressBar: Boolean,
    val showUnreadRemaining: Boolean,
)

internal fun computeChapterProgress(total: Int, unread: Int): ChapterProgress {
    val safeTotal = total.coerceAtLeast(0)
    val safeUnread = unread.coerceIn(0, safeTotal)
    val read = safeTotal - safeUnread
    val fraction = if (safeTotal > 0) (read.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f) else 0f
    return ChapterProgress(
        total = safeTotal,
        read = read,
        unread = safeUnread,
        fraction = fraction,
        showProgressBar = safeTotal > 0 && read > 0,
        showUnreadRemaining = safeUnread > 0 && read > 0,
    )
}

internal enum class LedgerCellState { READ, PARTIAL, UNREAD }

internal fun resolveLedgerCellStates(fraction: Float, cellCount: Int = 10): List<LedgerCellState> {
    val safeCount = cellCount.coerceAtLeast(0)
    val clamped = if (fraction.isNaN()) 0f else fraction.coerceIn(0f, 1f)
    val scaled = clamped * safeCount
    val fullCells = floor(scaled.toDouble()).toInt()
    return List(safeCount) { index ->
        when {
            index + 1 <= fullCells -> LedgerCellState.READ
            index < scaled -> LedgerCellState.PARTIAL
            else -> LedgerCellState.UNREAD
        }
    }
}

@Composable
private fun MangaCardContentSmall(
    manga: Manga,
    source: Source,
    sourceName: String,
    isStubSource: Boolean,
    progress: ChapterProgress,
    year: String?,
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
    coverModifier: Modifier = Modifier,
    titlesModifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coverRequest = remember(context, manga) {
        ImageRequest.Builder(context)
            .data(manga)
            .crossfade(true)
            .build()
    }
    val coverShape = RoundedCornerShape(CoverRadius)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        MangaCover.Book(
            modifier = Modifier
                .width(SmallCoverWidth)
                .then(coverModifier)
                .shadow(
                    elevation = 16.dp,
                    shape = coverShape,
                    clip = false,
                    ambientColor = Color(0xD9000000),
                    spotColor = Color(0xD9000000),
                )
                .border(
                    BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
                    shape = coverShape,
                ),
            data = coverRequest,
            contentDescription = stringResource(MR.strings.manga_cover),
            shape = coverShape,
            onClick = onCoverClick,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = SmallCoverMinHeight)
                .then(titlesModifier),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                MangaHeaderEyebrow(
                    status = manga.status,
                    source = source,
                    sourceName = sourceName,
                    isStubSource = isStubSource,
                    doSearch = doSearch,
                )
                MangaHeaderTitles(
                    title = manga.title,
                    author = manga.author,
                    artist = manga.artist,
                    year = year,
                    doSearch = doSearch,
                )
            }

            MangaChapterProgressFooter(
                progress = progress,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun MangaCardContentLarge(
    manga: Manga,
    source: Source,
    sourceName: String,
    isStubSource: Boolean,
    progress: ChapterProgress,
    year: String?,
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
    coverModifier: Modifier = Modifier,
    titlesModifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coverRequest = remember(context, manga) {
        ImageRequest.Builder(context)
            .data(manga)
            .crossfade(true)
            .build()
    }
    val coverShape = RoundedCornerShape(CoverRadius)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        MangaCover.Book(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .then(coverModifier)
                .shadow(
                    elevation = 18.dp,
                    shape = coverShape,
                    clip = false,
                    ambientColor = Color(0xD9000000),
                    spotColor = Color(0xD9000000),
                )
                .border(
                    BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
                    shape = coverShape,
                ),
            data = coverRequest,
            contentDescription = stringResource(MR.strings.manga_cover),
            shape = coverShape,
            onClick = onCoverClick,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(titlesModifier),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MangaHeaderEyebrow(
                status = manga.status,
                source = source,
                sourceName = sourceName,
                isStubSource = isStubSource,
                doSearch = doSearch,
                centered = true,
            )
            MangaHeaderTitles(
                title = manga.title,
                author = manga.author,
                artist = manga.artist,
                year = year,
                doSearch = doSearch,
                textAlign = TextAlign.Center,
            )
            MangaChapterProgressFooter(
                progress = progress,
                centered = true,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MangaHeaderEyebrow(
    status: Long,
    source: Source,
    sourceName: String,
    isStubSource: Boolean,
    doSearch: (query: String, global: Boolean) -> Unit,
    centered: Boolean = false,
) {
    val statusConfig = rememberStatusConfig(status)
    val sourceColor = if (isStubSource) {
        MaterialTheme.colorScheme.crimson
    } else {
        MaterialTheme.colorScheme.steelBlue
    }
    val horizontalArrangement = if (centered) {
        Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    } else {
        Arrangement.spacedBy(6.dp)
    }

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(statusConfig.color, CircleShape),
            )
            Text(
                text = statusConfig.text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = statusConfig.color,
                ),
                maxLines = 1,
            )
        }

        Text(
            text = "/",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            ),
            modifier = Modifier.clearAndSetSemantics {},
        )

        val sourceLabel: @Composable () -> Unit = {
            Row(
                modifier = Modifier.clickableNoIndication {
                    doSearch(source.query(), false)
                },
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isStubSource) {
                    Icon(
                        imageVector = MaterialSymbols.RoundedFilled.Warning,
                        contentDescription = stringResource(MR.strings.not_installed),
                        tint = sourceColor,
                        modifier = Modifier.size(12.dp),
                    )
                }
                Text(
                    text = sourceName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = sourceColor,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = MaterialSymbols.AutoMirroredRounded.OpenInNew,
                    contentDescription = null,
                    tint = sourceColor,
                    modifier = Modifier.size(11.dp),
                )
            }
        }

        if (isStubSource) {
            TooltipBox(
                positionProvider = rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                tooltip = {
                    PlainTooltip {
                        Text(text = stringResource(MR.strings.source_not_installed, sourceName))
                    }
                },
                state = rememberTooltipState(),
                focusable = false,
            ) {
                sourceLabel()
            }
        } else {
            sourceLabel()
        }
    }
}

@Composable
private fun MangaHeaderTitles(
    title: String,
    author: String?,
    artist: String?,
    year: String?,
    doSearch: (query: String, global: Boolean) -> Unit,
    textAlign: TextAlign? = null,
) {
    val context = LocalContext.current

    Text(
        text = title.ifBlank { stringResource(MR.strings.unknown_title) },
        style = MaterialTheme.typography.titleMedium.copy(
            fontSize = 18.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.025).em,
            color = MaterialTheme.colorScheme.onBackground,
        ),
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .clickableNoIndication(
                onLongClick = {
                    if (title.isNotBlank()) context.copyToClipboard(title, title)
                },
                onClick = { if (title.isNotBlank()) doSearch(title, true) },
            ),
        textAlign = textAlign,
    )

    MangaHeaderCredits(
        author = author,
        artist = artist,
        year = year,
        doSearch = doSearch,
        textAlign = textAlign,
    )
}

@Composable
private fun MangaHeaderCredits(
    author: String?,
    artist: String?,
    year: String?,
    doSearch: (query: String, global: Boolean) -> Unit,
    textAlign: TextAlign? = null,
) {
    val context = LocalContext.current
    val resolvedAuthor = author?.takeIf { it.isNotBlank() }
    val resolvedArtist = artist?.takeIf { it.isNotBlank() }
    val showSeparateArtist = resolvedArtist != null && resolvedAuthor != resolvedArtist

    if (!showSeparateArtist) {
        Text(
            text = resolvedAuthor ?: stringResource(MR.strings.unknown_author),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign,
            modifier = Modifier
                .fillMaxWidth()
                .clickableNoIndication(
                    onLongClick = {
                        if (resolvedAuthor != null) context.copyToClipboard(resolvedAuthor, resolvedAuthor)
                    },
                    onClick = { if (resolvedAuthor != null) doSearch(resolvedAuthor, true) },
                ),
        )
    } else {
        MangaCreditLine(
            label = if (resolvedAuthor != null) stringResource(MR.strings.author) else null,
            value = resolvedAuthor ?: stringResource(MR.strings.unknown_author),
            isSearchable = resolvedAuthor != null,
            doSearch = doSearch,
            textAlign = textAlign,
        )
        MangaCreditLine(
            label = stringResource(MR.strings.artist),
            value = resolvedArtist,
            isSearchable = true,
            doSearch = doSearch,
            textAlign = textAlign,
        )
    }
    if (!year.isNullOrBlank()) {
        MangaCreditLine(
            label = stringResource(MR.strings.year),
            value = year,
            isSearchable = false,
            doSearch = doSearch,
            textAlign = textAlign,
        )
    }
}

@Composable
private fun MangaCreditLine(
    label: String?,
    value: String,
    isSearchable: Boolean,
    doSearch: (query: String, global: Boolean) -> Unit,
    textAlign: TextAlign? = null,
) {
    val context = LocalContext.current
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    val valueColor = MaterialTheme.colorScheme.onSurfaceVariant
    Text(
        text = buildAnnotatedString {
            if (label != null) {
                withStyle(SpanStyle(color = labelColor, fontSize = 10.5.sp)) {
                    append(label)
                    append("  ")
                }
            }
            withStyle(SpanStyle(color = valueColor, fontSize = 12.sp)) {
                append(value)
            }
        },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isSearchable) {
                    Modifier.clickableNoIndication(
                        onLongClick = { context.copyToClipboard(value, value) },
                        onClick = { doSearch(value, true) },
                    )
                } else {
                    Modifier
                },
            ),
    )
}

@Composable
private fun MangaChapterProgressFooter(
    progress: ChapterProgress,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.borderHairline),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = if (centered && !progress.showProgressBar) {
                Arrangement.Center
            } else {
                Arrangement.SpaceBetween
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val totalColor = MaterialTheme.colorScheme.onBackground
            val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
            val totalLabel = pluralStringResource(
                MR.plurals.manga_num_chapters,
                count = progress.total,
                progress.total,
            )
            val unreadLabel = if (progress.showUnreadRemaining) {
                pluralStringResource(
                    MR.plurals.chapters_unread_count,
                    count = progress.unread,
                    progress.unread,
                )
            } else {
                null
            }
            Text(
                text = buildAnnotatedString {
                    val totalText = progress.total.toString()
                    val numberStart = totalLabel.indexOf(totalText)
                    if (numberStart >= 0) {
                        append(totalLabel.substring(0, numberStart))
                        withStyle(SpanStyle(color = totalColor, fontWeight = FontWeight.SemiBold)) {
                            append(totalText)
                        }
                        append(totalLabel.substring(numberStart + totalText.length))
                    } else {
                        append(totalLabel)
                    }
                    if (unreadLabel != null) {
                        append(" · ")
                        append(unreadLabel)
                    }
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum",
                    color = mutedColor,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(end = if (progress.showProgressBar) 8.dp else 0.dp),
            )

            if (progress.showProgressBar) {
                val cells = remember(progress.fraction) { resolveLedgerCellStates(progress.fraction) }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    cells.forEach { cellState ->
                        val cellColor = when (cellState) {
                            LedgerCellState.READ -> MaterialTheme.colorScheme.emerald.copy(alpha = 0.78f)
                            LedgerCellState.PARTIAL -> MaterialTheme.colorScheme.emerald.copy(alpha = 0.34f)
                            LedgerCellState.UNREAD -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
                        }
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(cellColor),
                        )
                    }
                }
            }
        }
    }
}

private data class StatusConfig(
    val text: String,
    val color: Color,
)

@Composable
private fun rememberStatusConfig(status: Long): StatusConfig {
    val emerald = MaterialTheme.colorScheme.emerald
    val amber = MaterialTheme.colorScheme.amber
    val crimson = MaterialTheme.colorScheme.crimson
    val steelBlue = MaterialTheme.colorScheme.steelBlue
    val subtle = MaterialTheme.colorScheme.subtle

    val text = when (status) {
        SManga.ONGOING.toLong() -> stringResource(MR.strings.ongoing)
        SManga.COMPLETED.toLong() -> stringResource(MR.strings.completed)
        SManga.LICENSED.toLong() -> stringResource(MR.strings.licensed)
        SManga.PUBLISHING_FINISHED.toLong() -> stringResource(MR.strings.publishing_finished)
        SManga.CANCELLED.toLong() -> stringResource(MR.strings.cancelled)
        SManga.ON_HIATUS.toLong() -> stringResource(MR.strings.on_hiatus)
        else -> stringResource(MR.strings.unknown)
    }

    val color = when (status) {
        SManga.COMPLETED.toLong(),
        SManga.PUBLISHING_FINISHED.toLong(),
        -> emerald

        SManga.ONGOING.toLong(),
        SManga.ON_HIATUS.toLong(),
        -> amber

        SManga.CANCELLED.toLong() -> crimson

        SManga.LICENSED.toLong() -> steelBlue

        else -> subtle
    }

    return remember(status, text, color) {
        StatusConfig(text, color)
    }
}

private fun Source.query(): String = """src:"$name" lang:$lang""".takeIf { name.isNotBlank() } ?: "srcid:$id"

@Composable
private fun descriptionAnnotator(loadImages: Boolean, linkStyle: SpanStyle) = remember(loadImages, linkStyle) {
    markdownAnnotator(
        annotate = { content, child ->
            if (!loadImages && child.type == MarkdownElementTypes.IMAGE) {
                val inlineLink = child.findChildOfType(MarkdownElementTypes.INLINE_LINK)

                val url = inlineLink?.findChildOfType(MarkdownElementTypes.LINK_DESTINATION)
                    ?.getUnescapedTextInNode(content)
                    ?: inlineLink?.findChildOfType(MarkdownElementTypes.AUTOLINK)
                        ?.findChildOfType(MarkdownTokenTypes.AUTOLINK)
                        ?.getUnescapedTextInNode(content)
                    ?: return@markdownAnnotator false

                val textNode = inlineLink?.findChildOfType(MarkdownElementTypes.LINK_TITLE)
                    ?: inlineLink?.findChildOfType(MarkdownElementTypes.LINK_TEXT)
                val altText = textNode?.findChildOfType(MarkdownTokenTypes.TEXT)
                    ?.getUnescapedTextInNode(content).orEmpty()

                withLink(LinkAnnotation.Url(url = url)) {
                    pushStyle(linkStyle)
                    appendInlineContent(MARKDOWN_INLINE_IMAGE_TAG)
                    append(altText)
                    pop()
                }

                return@markdownAnnotator true
            }

            if (child.type in DISALLOWED_MARKDOWN_TYPES) {
                append(content.substring(child.startOffset, child.endOffset))
                return@markdownAnnotator true
            }

            false
        },
        config = markdownAnnotatorConfig(
            eolAsNewLine = true,
        ),
    )
}

internal data class MangaSynopsisSplit(
    val body: String?,
    val leadingMetadata: String?,
    val year: String? = null,
)

private data class ExtractedMetadata(
    val leadingMetadata: String?,
    val year: String?,
)

private val METADATA_STAR_REGEX = Regex("[★☆⭐]")
private val METADATA_KEY_VALUE_REGEX = Regex(
    """^(?:year|views?|rank(?:ing)?|status|alternative(?:\s+(?:titles?|names?))?|alt\.?(?:\s+(?:titles?|names?))?|authors?|artists?|score|rating|type|genres?|tags?|serialization|magazine|published|released?|demographic|original\s+(?:title|work)|raw|source|chapters?)\s*[:：]\s*\S.*$""",
    RegexOption.IGNORE_CASE,
)
private val METADATA_SCORE_REGEX =
    Regex("""^(?:\d+\.\d+(?:\s*/\s*\d+(?:\.\d+)?)?|\d+(?:\.\d+)?\s*/\s*\d+(?:\.\d+)?)$""")
private val METADATA_DELIM_REGEX = Regex("""\s*[·•|]\s*|\s+/\s+""")
private val METADATA_INLINE_DELIM_REGEX = Regex("""\s*[·•|]\s*""")
private val METADATA_SLASH_DELIM_REGEX = Regex("""\s+/\s+""")
private val METADATA_TOKEN_SIMPLE_REGEX = Regex(
    """^(?:#?\d+(?:\.\d+)?[kKmMbB]?|\d+(?:\.\d+)?\s*/\s*\d+(?:\.\d+)?|(?:19|20)\d{2}|ongoing|completed|hiatus|on\s+hiatus|cancelled|canceled|licensed)$""",
    RegexOption.IGNORE_CASE,
)
private val YEAR_KEY_VALUE_REGEX = Regex("""^year\s*[:：]\s*((?:19|20)\d{2})$""", RegexOption.IGNORE_CASE)
private val YEAR_TOKEN_REGEX = Regex("""^(?:19|20)\d{2}$""")
private val HORIZONTAL_RULE_REGEX = Regex("""^[ ]{0,3}([-*_])(?:\s*\1){2,}\s*$""")
private val WHITESPACE_REGEX = Regex("""\s+""")
private val HORIZONTAL_WHITESPACE_REGEX = Regex("""[ \t]+""")
private val MARKDOWN_BACKTICK_REGEX = Regex("""(`+)([^`\n]+?)\1""")
private val MARKDOWN_TRIPLE_ASTERISK_REGEX = Regex("""\*\*\*([^\n*]+?)\*\*\*""")
private val MARKDOWN_DOUBLE_ASTERISK_REGEX = Regex("""\*\*([^\n*]+?)\*\*""")
private val MARKDOWN_SINGLE_ASTERISK_REGEX = Regex("""\*([^\n*]+?)\*""")
private val MARKDOWN_TRIPLE_UNDERSCORE_REGEX =
    Regex("""(?<![\p{L}\p{N}])___([^\n_]+?)___(?![\p{L}\p{N}])""")
private val MARKDOWN_DOUBLE_UNDERSCORE_REGEX =
    Regex("""(?<![\p{L}\p{N}])__([^\n_]+?)__(?![\p{L}\p{N}])""")
private val MARKDOWN_SINGLE_UNDERSCORE_REGEX =
    Regex("""(?<![\p{L}\p{N}])_([^\n_]+?)_(?![\p{L}\p{N}])""")
private val MARKDOWN_EMPHASIS_REGEXES = listOf(
    MARKDOWN_TRIPLE_ASTERISK_REGEX,
    MARKDOWN_DOUBLE_ASTERISK_REGEX,
    MARKDOWN_SINGLE_ASTERISK_REGEX,
    MARKDOWN_TRIPLE_UNDERSCORE_REGEX,
    MARKDOWN_DOUBLE_UNDERSCORE_REGEX,
    MARKDOWN_SINGLE_UNDERSCORE_REGEX,
)

private fun unwrapMarkdownEmphasis(match: MatchResult): String {
    val inner = match.groupValues[1]
    return if (inner.isNotBlank() && !inner.first().isWhitespace() && !inner.last().isWhitespace()) {
        inner
    } else {
        match.value
    }
}

private fun stripInlineMarkdown(text: String): String {
    var current = text
    repeat(4) {
        var next = current.replace(MARKDOWN_BACKTICK_REGEX) { match ->
            val inner = match.groupValues[2]
            if (inner.isNotBlank()) inner else match.value
        }
        for (regex in MARKDOWN_EMPHASIS_REGEXES) {
            next = next.replace(regex, ::unwrapMarkdownEmphasis)
        }
        if (next == current) return current
        current = next
    }
    return current
}

private fun normalizeMetadataText(text: String): String =
    stripInlineMarkdown(text).trim().replace(HORIZONTAL_WHITESPACE_REGEX, " ")

private fun isHorizontalRule(line: String): Boolean = HORIZONTAL_RULE_REGEX.matches(line)

private fun isStrongMetadataToken(token: String): Boolean {
    if (token.isBlank() || token.length > 256) return false
    val trimmed = normalizeMetadataText(token)
    if (trimmed.isEmpty() || trimmed.length > 80) return false
    return METADATA_STAR_REGEX.containsMatchIn(trimmed) ||
        METADATA_KEY_VALUE_REGEX.matches(trimmed) ||
        METADATA_SCORE_REGEX.matches(trimmed)
}

private fun isMetadataToken(token: String): Boolean {
    if (token.isBlank() || token.length > 256) return false
    val trimmed = normalizeMetadataText(token)
    if (trimmed.isEmpty() || trimmed.length > 80) return false
    return isStrongMetadataToken(trimmed) || METADATA_TOKEN_SIMPLE_REGEX.matches(trimmed)
}

private fun isMetadataLine(line: String): Boolean {
    if (line.length > 512 || isHorizontalRule(line)) return false
    val trimmed = normalizeMetadataText(line)
    if (trimmed.isEmpty() || trimmed.length > 240) return false
    val parts = trimmed.split(METADATA_DELIM_REGEX)
    if (parts.size >= 2) {
        return parts.all(::isMetadataToken) && parts.any(::isStrongMetadataToken)
    }
    val isCompactStarLine = METADATA_STAR_REGEX.containsMatchIn(trimmed) &&
        trimmed.length <= 60 &&
        trimmed.split(WHITESPACE_REGEX).size <= 6
    return METADATA_KEY_VALUE_REGEX.matches(trimmed) ||
        METADATA_SCORE_REGEX.matches(trimmed) ||
        isCompactStarLine
}

private fun tokenizeNormalizedMetadataLine(normalizedLine: String): List<String> {
    val tokens = mutableListOf<String>()
    for (chunk in normalizedLine.split(METADATA_INLINE_DELIM_REGEX)) {
        val trimmedChunk = chunk.trim()
        if (trimmedChunk.isEmpty()) continue
        if (METADATA_SLASH_DELIM_REGEX.containsMatchIn(trimmedChunk) && !METADATA_SCORE_REGEX.matches(trimmedChunk)) {
            val slashParts = trimmedChunk.split(METADATA_SLASH_DELIM_REGEX).map { it.trim() }
            val isKeyWithNumericDenominator = slashParts.size == 2 &&
                METADATA_KEY_VALUE_REGEX.matches(slashParts[0]) &&
                slashParts[1].all { it.isDigit() || it == '.' } &&
                !YEAR_TOKEN_REGEX.matches(slashParts[1])
            if (!isKeyWithNumericDenominator && slashParts.all(::isMetadataToken)) {
                tokens.addAll(slashParts.filter { it.isNotEmpty() })
                continue
            }
        }
        tokens.add(trimmedChunk)
    }
    return tokens
}

private fun extractYearFromTokens(tokens: List<String>): ExtractedMetadata {
    val isMultiTokenLine = tokens.size >= 2
    var year: String? = null
    val remainingTokens = mutableListOf<String>()
    for (token in tokens) {
        val keyMatch = YEAR_KEY_VALUE_REGEX.matchEntire(token)
        val tokenYear = when {
            keyMatch != null -> keyMatch.groupValues[1].trim()
            isMultiTokenLine && YEAR_TOKEN_REGEX.matches(token) -> token
            else -> null
        }
        if (tokenYear != null) {
            if (year == null) year = tokenYear
        } else {
            remainingTokens.add(token)
        }
    }
    val line = if (remainingTokens.isEmpty()) null else remainingTokens.joinToString(" · ")
    return ExtractedMetadata(leadingMetadata = line, year = year)
}

private fun extractYearAndNormalizeMetadata(lines: List<String>): ExtractedMetadata {
    var year: String? = null
    val normalizedLines = mutableListOf<String>()
    for (rawLine in lines) {
        val tokens = tokenizeNormalizedMetadataLine(normalizeMetadataText(rawLine))
        val extracted = extractYearFromTokens(tokens)
        if (year == null && extracted.year != null) {
            year = extracted.year
        }
        if (extracted.leadingMetadata != null) {
            normalizedLines.add(extracted.leadingMetadata)
        }
    }
    return ExtractedMetadata(
        leadingMetadata = if (normalizedLines.isEmpty()) null else normalizedLines.joinToString("\n"),
        year = year,
    )
}

private fun splitInlineMetadataPrefix(text: String): MangaSynopsisSplit? {
    if ('\n' in text || isMetadataLine(text)) return null
    val delimiters = METADATA_INLINE_DELIM_REGEX.findAll(text).toList()
    if (delimiters.isEmpty()) return null

    for (i in delimiters.indices.reversed()) {
        if (delimiters[i].range.first > 512) continue
        val prefix = text.substring(0, delimiters[i].range.first)
        val normalizedPrefix = normalizeMetadataText(prefix)
        if (normalizedPrefix.isEmpty()) continue
        val tokens = tokenizeNormalizedMetadataLine(normalizedPrefix)
        if (tokens.all(::isMetadataToken) && tokens.any(::isStrongMetadataToken)) {
            val body = text.substring(delimiters[i].range.last + 1).trimStart()
            if (body.isBlank()) continue
            val extracted = extractYearFromTokens(tokens)
            return MangaSynopsisSplit(
                body = body,
                leadingMetadata = extracted.leadingMetadata,
                year = extracted.year,
            )
        }
    }

    return null
}

internal fun splitLeadingMetadataLines(description: String?): MangaSynopsisSplit {
    if (description.isNullOrBlank()) {
        return MangaSynopsisSplit(body = null, leadingMetadata = null, year = null)
    }

    val normalized = description.replace("\r\n", "\n").replace('\r', '\n')
    val lines = normalized.split('\n')

    val metadataLines = mutableListOf<String>()
    var index = 0
    while (index < lines.size) {
        val current = lines[index]
        if (current.isBlank()) {
            index++
            continue
        }
        if (isMetadataLine(current)) {
            metadataLines.add(current.trim())
            index++
        } else {
            break
        }
    }

    if (metadataLines.isNotEmpty()) {
        // Skip trailing blank lines and CommonMark horizontal rules only after matching leading metadata.
        while (index < lines.size && (lines[index].isBlank() || isHorizontalRule(lines[index]))) {
            index++
        }
        if (index < lines.size) {
            val remainingBody = lines.subList(index, lines.size)
                .joinToString("\n")
                .trimStart('\n')
            if (remainingBody.isNotBlank()) {
                val extracted = extractYearAndNormalizeMetadata(metadataLines)
                return MangaSynopsisSplit(
                    body = remainingBody,
                    leadingMetadata = extracted.leadingMetadata,
                    year = extracted.year,
                )
            }
        }
    }

    if (metadataLines.isEmpty()) {
        val inlineSplit = splitInlineMetadataPrefix(normalized.trim())
        if (inlineSplit != null) {
            return inlineSplit
        }
    }

    return MangaSynopsisSplit(body = description, leadingMetadata = null, year = null)
}

@Composable
private fun MangaSummary(
    description: String,
    leadingMetadata: String?,
    notes: String,
    expanded: Boolean,
    onEditNotesClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val preferences = remember { context.appGraph.uiPreferences }
    val loadImages = remember { preferences.imagesInDescription.get() }
    val animProgress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "summary",
    )
    var infoHeight by remember { mutableIntStateOf(0) }
    Layout(
        modifier = modifier.clipToBounds(),
        contents = listOf(
            {
                Text(
                    // Shows at least 3 lines if no notes
                    // when there are notes show 6
                    text = if (notes.isBlank()) "\n\n" else "\n\n\n\n\n",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            {
                Column(
                    modifier = Modifier.onSizeChanged { size ->
                        infoHeight = size.height
                    },
                ) {
                    MangaNotesSection(
                        content = notes,
                        expanded = expanded,
                        onEditNotes = onEditNotesClicked,
                    )
                    SelectionContainer {
                        MarkdownRender(
                            content = description,
                            modifier = Modifier.secondaryItemAlpha(),
                            annotator = descriptionAnnotator(
                                loadImages = loadImages,
                                linkStyle = getMarkdownLinkStyle().toSpanStyle(),
                            ),
                            loadImages = loadImages,
                        )
                    }
                    if (!leadingMetadata.isNullOrBlank() && (expanded || animProgress > 0f)) {
                        Text(
                            text = leadingMetadata,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                fontFeatureSettings = "tnum",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            ),
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .alpha(animProgress),
                        )
                    }
                }
            },
            {
                val colors = listOf(Color.Transparent, MaterialTheme.colorScheme.background)
                Box(
                    modifier = Modifier.background(Brush.verticalGradient(colors = colors)),
                    contentAlignment = Alignment.Center,
                ) {
                    val image = AnimatedImageVector.animatedVectorResource(R.drawable.animated_caret_flip)
                    Icon(
                        painter = rememberAnimatedVectorPainter(image, !expanded),
                        contentDescription = stringResource(
                            if (expanded) MR.strings.manga_info_collapse else MR.strings.manga_info_expand,
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.background(Brush.radialGradient(colors = colors.asReversed())),
                    )
                }
            },
        ),
    ) { (shrunk, actual, scrim), constraints ->
        val shrunkHeight = shrunk.single()
            .measure(constraints)
            .height
        val heightDelta = infoHeight - shrunkHeight
        val scrimHeight = 24.dp.roundToPx()

        val actualPlaceable = actual.single()
            .measure(constraints)
        val scrimPlaceable = scrim.single()
            .measure(Constraints.fixed(width = constraints.maxWidth, height = scrimHeight))

        val currentHeight = shrunkHeight + ((heightDelta + scrimHeight) * animProgress).roundToInt()
        layout(constraints.maxWidth, currentHeight) {
            actualPlaceable.place(0, 0)

            val scrimY = currentHeight - scrimHeight
            scrimPlaceable.place(0, scrimY)
        }
    }
}

private val DefaultTagChipModifier = Modifier.padding(vertical = 4.dp)

@Composable
private fun TagsChip(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
        SuggestionChip(
            modifier = modifier,
            onClick = onClick,
            label = {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        fontFeatureSettings = "tnum",
                    ),
                )
            },
            shape = RoundedCornerShape(6.dp),
            colors = SuggestionChipDefaults.suggestionChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            border = null,
        )
    }
}

internal enum class ActionButtonColorRole {
    EMERALD,
    SURFACE_CONTAINER_HIGH,
    ON_SURFACE,
    BORDER_HAIRLINE,
}

internal data class ActionButtonStyleTokens(
    val containerRole: ActionButtonColorRole,
    val containerAlpha: Float,
    val contentRole: ActionButtonColorRole,
    val contentAlpha: Float,
    val borderRole: ActionButtonColorRole,
    val borderAlpha: Float,
)

internal fun resolveActionButtonStyleTokens(
    isActive: Boolean,
    isEnabled: Boolean,
): ActionButtonStyleTokens {
    val enabledFactor = if (isEnabled) 1f else DISABLED_ALPHA
    return if (isActive) {
        ActionButtonStyleTokens(
            containerRole = ActionButtonColorRole.EMERALD,
            containerAlpha = 0.12f * enabledFactor,
            contentRole = ActionButtonColorRole.EMERALD,
            contentAlpha = enabledFactor,
            borderRole = ActionButtonColorRole.EMERALD,
            borderAlpha = 0.22f * enabledFactor,
        )
    } else {
        ActionButtonStyleTokens(
            containerRole = ActionButtonColorRole.SURFACE_CONTAINER_HIGH,
            containerAlpha = enabledFactor,
            contentRole = ActionButtonColorRole.ON_SURFACE,
            contentAlpha = enabledFactor,
            borderRole = ActionButtonColorRole.BORDER_HAIRLINE,
            borderAlpha = enabledFactor,
        )
    }
}

@Composable
private fun ActionButtonColorRole.toColor(): Color = when (this) {
    ActionButtonColorRole.EMERALD -> MaterialTheme.colorScheme.emerald
    ActionButtonColorRole.SURFACE_CONTAINER_HIGH -> MaterialTheme.colorScheme.surfaceContainerHigh
    ActionButtonColorRole.ON_SURFACE -> MaterialTheme.colorScheme.onSurface
    ActionButtonColorRole.BORDER_HAIRLINE -> MaterialTheme.colorScheme.borderHairline
}

@Composable
private fun RowScope.MangaActionButton(
    title: String,
    icon: ImageVector,
    active: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "pill_scale",
    )

    val styleTokens = remember(active, enabled) {
        resolveActionButtonStyleTokens(isActive = active, isEnabled = enabled)
    }
    val baseContainerColor = styleTokens.containerRole.toColor()
    val baseContentColor = styleTokens.contentRole.toColor()
    val baseBorderColor = styleTokens.borderRole.toColor()

    val containerColor = baseContainerColor.copy(alpha = baseContainerColor.alpha * styleTokens.containerAlpha)
    val contentColor = baseContentColor.copy(alpha = baseContentColor.alpha * styleTokens.contentAlpha)
    val borderColor = baseBorderColor.copy(alpha = baseBorderColor.alpha * styleTokens.borderAlpha)

    TachiyomiSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = Modifier
            .weight(1f)
            .height(44.dp)
            .scale(scale),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = title,
                color = contentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
