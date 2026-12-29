package eu.kanade.presentation.manga.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.model.markdownAnnotatorConfig
import com.mikepenz.markdown.utils.getUnescapedTextInNode
import eu.kanade.presentation.components.DropdownMenu
import eu.kanade.presentation.components.DropdownMenuItem
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.util.system.copyToClipboard
import mihon.app.di.appGraph
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.findChildOfType
import tachiyomi.domain.manga.model.Manga
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.util.clickableNoIndication

private val SmallCoverWidth = 100.dp
private val CoverRadius = 6.dp
private val PrimaryActionShape = RoundedCornerShape(6.dp)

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
    @Suppress("UNUSED_PARAMETER")
    chapterCount: Int = 0,
    @Suppress("UNUSED_PARAMETER")
    unreadChapterCount: Int = 0,
    hasChapters: Boolean = false,
    hasReadChapters: Boolean = false,
    onContinueReading: (() -> Unit)? = null,
    favorite: Boolean = manga.favorite,
    onAddToLibraryClicked: (() -> Unit)? = null,
    onEditCategory: (() -> Unit)? = null,
    trackingCount: Int = 0,
    onTrackingClicked: (() -> Unit)? = null,
    onEditNotesClicked: (() -> Unit)? = null,
    onWebViewClicked: (() -> Unit)? = null,
    onWebViewLongClicked: (() -> Unit)? = null,
    coverModifier: Modifier = Modifier,
    titlesModifier: Modifier = Modifier,
    actionsModifier: Modifier = Modifier,
) {
    val year = remember(manga.description) {
        splitLeadingMetadataLines(manga.description).year
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = appBarPadding + 12.dp, bottom = 12.dp),
    ) {
        if (!isTabletUi) {
            MangaCardContentSmall(
                manga = manga,
                source = source,
                sourceName = sourceName,
                isStubSource = isStubSource,
                year = year,
                hasChapters = hasChapters,
                hasReadChapters = hasReadChapters,
                onContinueReading = onContinueReading,
                favorite = favorite,
                onAddToLibraryClicked = onAddToLibraryClicked,
                onEditCategory = onEditCategory,
                trackingCount = trackingCount,
                onTrackingClicked = onTrackingClicked,
                onEditNotesClicked = onEditNotesClicked,
                onWebViewClicked = onWebViewClicked,
                onWebViewLongClicked = onWebViewLongClicked,
                onCoverClick = onCoverClick,
                doSearch = doSearch,
                coverModifier = coverModifier,
                titlesModifier = titlesModifier,
                actionsModifier = actionsModifier,
            )
        } else {
            MangaCardContentLarge(
                manga = manga,
                source = source,
                sourceName = sourceName,
                isStubSource = isStubSource,
                year = year,
                hasChapters = hasChapters,
                hasReadChapters = hasReadChapters,
                onContinueReading = onContinueReading,
                favorite = favorite,
                onAddToLibraryClicked = onAddToLibraryClicked,
                onEditCategory = onEditCategory,
                trackingCount = trackingCount,
                onTrackingClicked = onTrackingClicked,
                onEditNotesClicked = onEditNotesClicked,
                onWebViewClicked = onWebViewClicked,
                onWebViewLongClicked = onWebViewLongClicked,
                onCoverClick = onCoverClick,
                doSearch = doSearch,
                coverModifier = coverModifier,
                titlesModifier = titlesModifier,
                actionsModifier = actionsModifier,
            )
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
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeroTextAction(
            text = stringResource(if (favorite) MR.strings.in_library else MR.strings.add_to_library),
            highlighted = favorite,
            onClick = onAddToLibraryClicked,
            onLongClick = onEditCategory,
        )
        HeroTextAction(
            text = if (trackingCount == 0) {
                stringResource(MR.strings.manga_tracking_tab)
            } else {
                pluralStringResource(MR.plurals.num_trackers, count = trackingCount, trackingCount)
            },
            highlighted = trackingCount > 0,
            onClick = onTrackingClicked,
        )
        if (onWebViewClicked != null) {
            HeroTextAction(
                text = stringResource(MR.strings.action_web_view),
                onClick = onWebViewClicked,
                onLongClick = onWebViewLongClicked,
            )
        }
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
    val tags = tagsProvider().orEmpty()
    val (expanded, onExpanded) = rememberSaveable { mutableStateOf(defaultExpandState) }
    var showMenu by remember { mutableStateOf(false) }
    var tagSelected by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickableNoIndication { onExpanded(!expanded) }
                .padding(top = 6.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MangaNotesSection(
                content = notes,
                expanded = expanded,
                onEditNotes = onEditNotes,
            )

            SelectionContainer {
                if (expanded) {
                    val context = LocalContext.current
                    val preferences = remember { context.appGraph.uiPreferences }
                    val loadImages = remember { preferences.imagesInDescription.get() }
                    MarkdownRender(
                        content = bodyDescription,
                        annotator = descriptionAnnotator(
                            loadImages = loadImages,
                            linkStyle = getMarkdownLinkStyle().toSpanStyle(),
                        ),
                        loadImages = loadImages,
                    )
                } else {
                    Text(
                        text = bodyDescription,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }

            if (expanded && !synopsis.leadingMetadata.isNullOrBlank()) {
                Text(
                    text = synopsis.leadingMetadata,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        fontFeatureSettings = "tnum",
                        color = MaterialTheme.colorScheme.subtle,
                    ),
                )
            }

            if (expanded && tags.isNotEmpty()) {
                Box {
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
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        tags.forEachIndexed { index, tag ->
                            Text(
                                text = if (index < tags.lastIndex) "$tag, " else tag,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.subtle,
                                ),
                                modifier = Modifier.clickable {
                                    tagSelected = tag
                                    showMenu = true
                                },
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.borderHairline,
        )
    }
}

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

@Composable
private fun MangaCardContentSmall(
    manga: Manga,
    source: Source,
    sourceName: String,
    isStubSource: Boolean,
    year: String?,
    hasChapters: Boolean,
    hasReadChapters: Boolean,
    onContinueReading: (() -> Unit)?,
    favorite: Boolean,
    onAddToLibraryClicked: (() -> Unit)?,
    onEditCategory: (() -> Unit)?,
    trackingCount: Int,
    onTrackingClicked: (() -> Unit)?,
    onEditNotesClicked: (() -> Unit)?,
    onWebViewClicked: (() -> Unit)?,
    onWebViewLongClicked: (() -> Unit)?,
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
    coverModifier: Modifier = Modifier,
    titlesModifier: Modifier = Modifier,
    actionsModifier: Modifier = Modifier,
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
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        MangaCover.Book(
            modifier = Modifier
                .width(SmallCoverWidth)
                .then(coverModifier),
            data = coverRequest,
            contentDescription = stringResource(MR.strings.manga_cover),
            shape = coverShape,
            onClick = onCoverClick,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .then(titlesModifier),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MangaHeaderTitles(
                title = manga.title,
                author = manga.author,
                artist = manga.artist,
                year = year,
                source = source,
                sourceName = sourceName,
                isStubSource = isStubSource,
                doSearch = doSearch,
            )

            MangaHeroActions(
                hasChapters = hasChapters,
                hasReadChapters = hasReadChapters,
                onContinueReading = onContinueReading,
                favorite = favorite,
                onAddToLibraryClicked = onAddToLibraryClicked,
                onEditCategory = onEditCategory,
                trackingCount = trackingCount,
                onTrackingClicked = onTrackingClicked,
                onEditNotesClicked = onEditNotesClicked,
                onWebViewClicked = onWebViewClicked,
                onWebViewLongClicked = onWebViewLongClicked,
                modifier = actionsModifier.padding(top = 6.dp),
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
    year: String?,
    hasChapters: Boolean,
    hasReadChapters: Boolean,
    onContinueReading: (() -> Unit)?,
    favorite: Boolean,
    onAddToLibraryClicked: (() -> Unit)?,
    onEditCategory: (() -> Unit)?,
    trackingCount: Int,
    onTrackingClicked: (() -> Unit)?,
    onEditNotesClicked: (() -> Unit)?,
    onWebViewClicked: (() -> Unit)?,
    onWebViewLongClicked: (() -> Unit)?,
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
    coverModifier: Modifier = Modifier,
    titlesModifier: Modifier = Modifier,
    actionsModifier: Modifier = Modifier,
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
                .then(coverModifier),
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
            MangaHeaderTitles(
                title = manga.title,
                author = manga.author,
                artist = manga.artist,
                year = year,
                source = source,
                sourceName = sourceName,
                isStubSource = isStubSource,
                doSearch = doSearch,
                textAlign = TextAlign.Center,
            )

            MangaHeroActions(
                hasChapters = hasChapters,
                hasReadChapters = hasReadChapters,
                onContinueReading = onContinueReading,
                favorite = favorite,
                onAddToLibraryClicked = onAddToLibraryClicked,
                onEditCategory = onEditCategory,
                trackingCount = trackingCount,
                onTrackingClicked = onTrackingClicked,
                onEditNotesClicked = onEditNotesClicked,
                onWebViewClicked = onWebViewClicked,
                onWebViewLongClicked = onWebViewLongClicked,
                centered = true,
                modifier = actionsModifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun MangaHeaderTitles(
    title: String,
    author: String?,
    artist: String?,
    year: String?,
    source: Source,
    sourceName: String,
    isStubSource: Boolean,
    doSearch: (query: String, global: Boolean) -> Unit,
    textAlign: TextAlign? = null,
) {
    val context = LocalContext.current
    val resolvedAuthor = author?.takeIf { it.isNotBlank() }
    val resolvedArtist = artist?.takeIf { it.isNotBlank() && it != resolvedAuthor }
    val creditsLine = remember(resolvedAuthor, resolvedArtist, year) {
        buildList {
            if (resolvedAuthor != null) add(resolvedAuthor)
            if (resolvedArtist != null) add(resolvedArtist)
            if (!year.isNullOrBlank()) add(year)
        }.joinToString(", ")
    }

    Text(
        text = title.ifBlank { stringResource(MR.strings.unknown_title) },
        style = MaterialTheme.typography.titleLarge.copy(
            fontSize = 22.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = (-0.02).em,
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

    if (creditsLine.isNotBlank()) {
        Text(
            text = creditsLine,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.sp,
                fontFeatureSettings = "tnum",
                color = MaterialTheme.colorScheme.subtle,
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
    }

    if (isStubSource) {
        Text(
            text = stringResource(MR.strings.source_not_installed, sourceName),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.crimson,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign,
            modifier = Modifier
                .fillMaxWidth()
                .clickableNoIndication {
                    doSearch(source.query(), false)
                },
        )
    }
}

@Composable
private fun MangaHeroActions(
    hasChapters: Boolean,
    hasReadChapters: Boolean,
    onContinueReading: (() -> Unit)?,
    favorite: Boolean,
    onAddToLibraryClicked: (() -> Unit)?,
    onEditCategory: (() -> Unit)?,
    trackingCount: Int,
    onTrackingClicked: (() -> Unit)?,
    onEditNotesClicked: (() -> Unit)?,
    onWebViewClicked: (() -> Unit)?,
    onWebViewLongClicked: (() -> Unit)?,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
) {
    val rowArrangement = if (centered) {
        Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)
    } else {
        Arrangement.spacedBy(14.dp)
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if ((hasChapters && onContinueReading != null) || onAddToLibraryClicked != null) {
            Row(
                horizontalArrangement = rowArrangement,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (hasChapters && onContinueReading != null) {
                    Surface(
                        onClick = onContinueReading,
                        shape = PrimaryActionShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shadowElevation = 0.dp,
                    ) {
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(
                                    if (hasReadChapters) MR.strings.action_resume else MR.strings.action_start,
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
                if (onAddToLibraryClicked != null) {
                    HeroTextAction(
                        text = stringResource(
                            if (favorite) MR.strings.in_library else MR.strings.add_to_library,
                        ),
                        highlighted = favorite,
                        onClick = onAddToLibraryClicked,
                        onLongClick = onEditCategory,
                    )
                }
            }
        }

        if (onTrackingClicked != null || onEditNotesClicked != null || onWebViewClicked != null) {
            FlowRow(
                horizontalArrangement = rowArrangement,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (onTrackingClicked != null) {
                    HeroTextAction(
                        text = if (trackingCount == 0) {
                            stringResource(MR.strings.manga_tracking_tab)
                        } else {
                            pluralStringResource(MR.plurals.num_trackers, count = trackingCount, trackingCount)
                        },
                        highlighted = trackingCount > 0,
                        onClick = onTrackingClicked,
                    )
                }
                if (onEditNotesClicked != null) {
                    HeroTextAction(
                        text = stringResource(MR.strings.action_notes),
                        onClick = onEditNotesClicked,
                    )
                }
                if (onWebViewClicked != null) {
                    HeroTextAction(
                        text = stringResource(MR.strings.action_web_view),
                        onClick = onWebViewClicked,
                        onLongClick = onWebViewLongClicked,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroTextAction(
    text: String,
    onClick: () -> Unit,
    highlighted: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    val color = if (highlighted) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.subtle
    }
    Text(
        text = text,
        maxLines = 1,
        style = MaterialTheme.typography.bodySmall.copy(
            fontSize = 12.sp,
            fontWeight = if (highlighted) FontWeight.Medium else FontWeight.Normal,
            fontFeatureSettings = "tnum",
            color = color,
        ),
        modifier = Modifier
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(vertical = 4.dp),
    )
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
