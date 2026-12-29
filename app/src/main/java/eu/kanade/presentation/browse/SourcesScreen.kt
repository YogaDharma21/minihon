package eu.kanade.presentation.browse

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.browse.components.BentoFilterChip
import eu.kanade.presentation.browse.components.BrowseSkeletonScreen
import eu.kanade.presentation.browse.components.SourceIcon
import eu.kanade.presentation.browse.components.formatVersionTag
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.util.ProvideCascadeScrollDirection
import eu.kanade.presentation.util.cascadeItemMotion
import eu.kanade.tachiyomi.ui.browse.source.SourcesViewModel
import eu.kanade.tachiyomi.ui.browse.source.browse.BrowseSourceViewModel.Listing
import eu.kanade.tachiyomi.util.system.LocaleHelper
import kotlinx.coroutines.flow.emptyFlow
import mihon.app.di.appGraph
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.DoneAll
import mihon.icons.materialsymbols.rounded.Keep
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.Schedule
import mihon.icons.materialsymbols.roundedfilled.Keep
import tachiyomi.domain.source.model.Pin
import tachiyomi.domain.source.model.Source
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.util.plus
import tachiyomi.source.local.isLocal
import java.util.Locale
import java.util.TreeMap

fun isPinnedSource(source: Source): Boolean {
    return Pin.Pinned in source.pin || Pin.Actual in source.pin
}

data class SourcesPartition(
    val pinned: List<Source>,
    val catalog: List<Source>,
)

fun partitionSources(sources: List<Source>): SourcesPartition {
    val (pinned, catalog) = sources.partition { isPinnedSource(it) }
    return SourcesPartition(pinned = pinned, catalog = catalog)
}

fun formatPinnedEnginesHeader(count: Int): String {
    return "Pinned Engines ($count)"
}

fun formatCatalogLanguageHeader(language: String, count: Int): String {
    return "$language ($count)"
}

fun formatSourceLanguage(lang: String?, localizedFallback: String? = null): String? {
    if (lang.isNullOrBlank()) return null
    val trimmed = lang.trim()
    return when {
        trimmed.equals("all", ignoreCase = true) -> "Multi"
        trimmed.length in 2..3 -> trimmed.uppercase(Locale.ROOT)
        else -> localizedFallback ?: trimmed
    }
}

fun formatSourceVersion(versionName: String?): String? = formatVersionTag(versionName)

fun groupSourcesByLanguage(sources: List<Source>): Map<String, List<Source>> {
    val comparator = Comparator<String> { d1, d2 ->
        when {
            d1 == "all" && d2 != "all" -> -1
            d2 == "all" && d1 != "all" -> 1
            d1 == "other" && d2 != "other" -> 1
            d2 == "other" && d1 != "other" -> -1
            d1 == "" && d2 != "" -> 1
            d2 == "" && d1 != "" -> -1
            else -> d1.compareTo(d2, ignoreCase = true)
        }
    }
    val map = TreeMap<String, MutableList<Source>>(comparator)
    return sources.groupByTo(map) { it.lang }
}

const val SOURCE_FILTER_ALL = "all"
const val SOURCE_FILTER_PINNED = "pinned"
const val SOURCE_FILTER_LAST_USED = "last_used"

fun buildSourceFilterChips(
    sources: List<Source>,
    context: Context? = null,
    languageNameResolver: (String) -> String = { it },
): List<BentoFilterChip> {
    val chips = mutableListOf<BentoFilterChip>()

    chips.add(
        BentoFilterChip(
            id = SOURCE_FILTER_ALL,
            label = "All (${sources.size})",
            count = sources.size,
            leadingIcon = MaterialSymbols.Rounded.DoneAll,
        ),
    )

    val pinnedCount = sources.count { isPinnedSource(it) }
    if (pinnedCount > 0) {
        chips.add(
            BentoFilterChip(
                id = SOURCE_FILTER_PINNED,
                label = "Pinned ($pinnedCount)",
                count = pinnedCount,
                leadingIcon = MaterialSymbols.Rounded.Keep,
            ),
        )
    }

    val lastUsedCount = sources.count { it.isUsedLast }
    if (lastUsedCount > 0) {
        chips.add(
            BentoFilterChip(
                id = SOURCE_FILTER_LAST_USED,
                label = "Last Used ($lastUsedCount)",
                count = lastUsedCount,
                leadingIcon = MaterialSymbols.Rounded.Schedule,
            ),
        )
    }

    groupSourcesByLanguage(sources).forEach { (lang, langSources) ->
        if (lang.isBlank() || langSources.isEmpty()) return@forEach
        val isMulti = lang.equals("all", ignoreCase = true)
        val displayName = if (context != null) {
            LocaleHelper.getSourceDisplayName(lang, context)
        } else {
            val resolved = languageNameResolver(lang)
            when {
                resolved != lang -> resolved
                isMulti -> "Multi"
                lang.equals("other", ignoreCase = true) -> "Other"
                else -> resolved
            }
        }
        val id = if (isMulti) "lang-multi" else "lang-${lang.lowercase(Locale.ROOT)}"
        chips.add(
            BentoFilterChip(
                id = id,
                label = "$displayName (${langSources.size})",
                count = langSources.size,
                leadingIcon = MaterialSymbols.Rounded.Public,
            ),
        )
    }

    return chips.distinctBy { it.id }
}

fun filterSources(
    sources: List<Source>,
    selectedFilterId: String,
): List<Source> {
    return when {
        selectedFilterId == SOURCE_FILTER_ALL -> sources
        selectedFilterId == SOURCE_FILTER_PINNED -> sources.filter { isPinnedSource(it) }
        selectedFilterId == SOURCE_FILTER_LAST_USED -> sources.filter { it.isUsedLast }
        selectedFilterId.startsWith("lang-") -> {
            val targetLang = selectedFilterId.removePrefix("lang-")
            if (targetLang.equals("multi", ignoreCase = true)) {
                sources.filter { it.lang.equals("all", ignoreCase = true) }
            } else {
                sources.filter { it.lang.equals(targetLang, ignoreCase = true) }
            }
        }
        else -> emptyList()
    }
}

enum class SourceStatusTone {
    Pinned,
    LastUsed,
}

data class SourceSection(
    val key: String,
    val title: String,
    val sources: List<Source>,
    val isLastUsed: Boolean = false,
)

fun formatLastUsedHeader(count: Int): String {
    return "Last Used ($count)"
}

fun formatSourceSublabel(
    languageDisplayName: String?,
    isLocal: Boolean,
    isPinned: Boolean,
): String {
    return when {
        isLocal && isPinned -> "Pinned · Local"
        isLocal -> "Local"
        isPinned && !languageDisplayName.isNullOrBlank() -> "Pinned · $languageDisplayName"
        isPinned -> "Pinned"
        !languageDisplayName.isNullOrBlank() -> languageDisplayName
        else -> ""
    }
}

fun resolveSourceStatusTone(
    isPinned: Boolean,
    isUsedLast: Boolean,
    isLastUsedSection: Boolean = false,
): SourceStatusTone? {
    return when {
        isLastUsedSection && isUsedLast -> SourceStatusTone.LastUsed
        isPinned -> SourceStatusTone.Pinned
        isUsedLast -> SourceStatusTone.LastUsed
        else -> null
    }
}

fun buildSourceSections(
    sources: List<Source>,
    selectedFilterId: String,
    languageNameResolver: (String) -> String = { it },
): List<SourceSection> {
    val displayedSources = filterSources(sources, selectedFilterId)
    if (displayedSources.isEmpty()) return emptyList()

    return when {
        selectedFilterId == SOURCE_FILTER_PINNED -> listOf(
            SourceSection(
                key = "pinned-sources",
                title = formatPinnedEnginesHeader(displayedSources.size),
                sources = displayedSources,
            ),
        )
        selectedFilterId == SOURCE_FILTER_LAST_USED -> listOf(
            SourceSection(
                key = "last-used",
                title = formatLastUsedHeader(displayedSources.size),
                sources = displayedSources,
                isLastUsed = true,
            ),
        )
        selectedFilterId.startsWith("lang-") -> {
            groupSourcesByLanguage(displayedSources).map { (lang, langSources) ->
                SourceSection(
                    key = "catalog-$lang",
                    title = formatCatalogLanguageHeader(languageNameResolver(lang), langSources.size),
                    sources = langSources,
                )
            }
        }
        else -> buildList {
            val lastUsed = displayedSources.filter { it.isUsedLast }
            if (lastUsed.isNotEmpty()) {
                add(
                    SourceSection(
                        key = "last-used",
                        title = formatLastUsedHeader(lastUsed.size),
                        sources = lastUsed,
                        isLastUsed = true,
                    ),
                )
            }
            val (pinned, catalog) = partitionSources(displayedSources)
            if (pinned.isNotEmpty()) {
                add(
                    SourceSection(
                        key = "pinned-sources",
                        title = formatPinnedEnginesHeader(pinned.size),
                        sources = pinned,
                    ),
                )
            }
            groupSourcesByLanguage(catalog).forEach { (lang, langSources) ->
                add(
                    SourceSection(
                        key = "catalog-$lang",
                        title = formatCatalogLanguageHeader(languageNameResolver(lang), langSources.size),
                        sources = langSources,
                    ),
                )
            }
        }
    }
}

fun extractDistinctSources(items: List<SourceUiModel>): List<Source> {
    return items.filterIsInstance<SourceUiModel.Item>()
        .map { it.source }
        .distinctBy { it.id }
}

fun resolveEffectiveSourceFilter(
    chips: List<BentoFilterChip>,
    selectedFilterId: String,
): String {
    return if (chips.any { it.id == selectedFilterId }) {
        selectedFilterId
    } else {
        SOURCE_FILTER_ALL
    }
}

@Composable
fun SourcesScreen(
    state: SourcesViewModel.State,
    contentPadding: PaddingValues,
    onClickItem: (Source, Listing) -> Unit,
    onClickPin: (Source) -> Unit,
    onLongClickItem: (Source) -> Unit,
) {
    when {
        state.isLoading -> BrowseSkeletonScreen(modifier = Modifier.padding(contentPadding))
        state.isEmpty -> EmptyScreen(
            stringRes = MR.strings.source_empty_screen,
            modifier = Modifier.padding(contentPadding),
        )
        else -> {
            val context = LocalContext.current
            val allSources = remember(state.items) {
                extractDistinctSources(state.items)
            }
            val filterChips = remember(allSources, context) {
                buildSourceFilterChips(
                    sources = allSources,
                    context = context,
                )
            }
            val effectiveFilterId = remember(filterChips, state.selectedFilterId) {
                resolveEffectiveSourceFilter(
                    chips = filterChips,
                    selectedFilterId = state.selectedFilterId,
                )
            }

            val localLabel = stringResource(MR.strings.local_source)
            val sections = remember(allSources, effectiveFilterId, context, localLabel) {
                buildSourceSections(
                    sources = allSources,
                    selectedFilterId = effectiveFilterId,
                    languageNameResolver = { lang ->
                        if (lang.isBlank()) {
                            localLabel
                        } else {
                            LocaleHelper.getSourceDisplayName(lang, context)
                        }
                    },
                )
            }

            ProvideCascadeScrollDirection { cascadeScrollModifier ->
                ScrollbarLazyColumn(
                    modifier = cascadeScrollModifier,
                    contentPadding = contentPadding + PaddingValues(bottom = 96.dp),
                ) {
                    sections.forEach { section ->
                        flatSourceSection(
                            section = section,
                            onClickItem = onClickItem,
                            onClickPin = onClickPin,
                            onLongClickItem = onLongClickItem,
                        )
                    }
                }
            }
        }
    }
}

private fun LazyListScope.flatSourceSection(
    section: SourceSection,
    onClickItem: (Source, Listing) -> Unit,
    onClickPin: (Source) -> Unit,
    onLongClickItem: (Source) -> Unit,
) {
    item(
        contentType = "header",
        key = "${section.key}-header",
    ) {
        val displayTitle = when (section.key) {
            "pinned-sources" -> "Pinned"
            "last-used" -> "Last used"
            else -> section.title.substringBeforeLast(" (")
        }
        SourceHeader(text = displayTitle)
    }

    itemsIndexed(
        items = section.sources,
        contentType = { _, _ -> "source-row" },
        key = { _, source -> "${section.key}-source-${source.id}" },
    ) { index, source ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .cascadeItemMotion(index = index),
        ) {
            SourceLedgerRow(
                source = source,
                onClickItem = onClickItem,
                onClickPin = onClickPin,
                onLongClickItem = onLongClickItem,
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.borderHairline,
            )
        }
    }
}

@Composable
private fun SourceHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 6.dp),
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
            color = MaterialTheme.colorScheme.subtle,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun SourceLedgerRow(
    source: Source,
    onClickItem: (Source, Listing) -> Unit,
    onClickPin: (Source) -> Unit,
    onLongClickItem: (Source) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isLocal = source.isLocal()
    val isPinned = isPinnedSource(source)
    val languageLabel = if (isLocal) {
        stringResource(MR.strings.local_source)
    } else if (source.lang.equals("all", ignoreCase = true)) {
        "Multi"
    } else if (source.lang.isBlank()) {
        ""
    } else {
        LocaleHelper.getSourceDisplayName(source.lang, context)
    }
    val pinIcon = if (isPinned) {
        MaterialSymbols.RoundedFilled.Keep
    } else {
        MaterialSymbols.Rounded.Keep
    }
    val pinTint = if (isPinned) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.subtle.copy(alpha = 0.65f)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { onClickItem(source, Listing.Popular) },
                onLongClick = { onLongClickItem(source) },
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = source.name,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
            ),
        )

        if (languageLabel.isNotBlank()) {
            Text(
                text = languageLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.subtle,
                ),
            )
        }

        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
            IconButton(
                onClick = { onClickPin(source) },
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    imageVector = pinIcon,
                    contentDescription = stringResource(
                        if (isPinned) MR.strings.action_unpin else MR.strings.action_pin,
                    ),
                    tint = pinTint,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
fun SourceOptionsDialog(
    source: Source,
    onClickPin: () -> Unit,
    onClickDisable: () -> Unit,
    onDismiss: () -> Unit,
    onClickPopular: (() -> Unit)? = null,
    onClickLatest: (() -> Unit)? = null,
    version: String? = null,
) {
    val context = LocalContext.current
    val extensionManager = remember { runCatching { context.appGraph.extensionManager }.getOrNull() }
    val loadedExtensions by (extensionManager?.loadedExtensionsFlow ?: emptyFlow()).collectAsState(
        initial = emptyList(),
    )
    val resolvedVersion = version ?: remember(loadedExtensions, source.id) {
        loadedExtensions.find { ext -> ext.sources.any { it.id == source.id } }?.versionName
    }
    val isLocal = source.isLocal()
    val isPinned = isPinnedSource(source)
    val languageDisplayName = if (isLocal || source.lang.isBlank()) {
        null
    } else {
        LocaleHelper.getSourceDisplayName(source.lang, context)
    }
    val langCode = if (isLocal) {
        stringResource(MR.strings.local_source)
    } else {
        formatSourceLanguage(source.lang, localizedFallback = languageDisplayName)
    }
    val versionTag = formatSourceVersion(resolvedVersion)
    val metaLine = listOfNotNull(
        langCode,
        versionTag,
        if (isPinned) stringResource(MR.strings.pinned_sources) else null,
        if (source.isUsedLast) stringResource(MR.strings.last_used_source) else null,
    ).joinToString(" · ")

    AdaptiveSheet(onDismissRequest = onDismiss) {
        val colorScheme = MaterialTheme.colorScheme
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SourceIcon(
                    source = source,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(6.dp)),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = source.visualName,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface,
                        ),
                    )
                    if (metaLine.isNotBlank()) {
                        Text(
                            text = metaLine,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum",
                                color = colorScheme.subtle,
                            ),
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = colorScheme.borderHairline)

            val showLatest = source.supportsLatest && onClickLatest != null
            if (onClickPopular != null) {
                SourceSheetActionRow(
                    text = stringResource(MR.strings.popular),
                    onClick = onClickPopular,
                )
                HorizontalDivider(thickness = 1.dp, color = colorScheme.borderHairline)
            }
            if (showLatest) {
                SourceSheetActionRow(
                    text = stringResource(MR.strings.latest),
                    onClick = onClickLatest,
                )
                HorizontalDivider(thickness = 1.dp, color = colorScheme.borderHairline)
            }
            SourceSheetActionRow(
                text = stringResource(if (isPinned) MR.strings.action_unpin else MR.strings.action_pin),
                onClick = onClickPin,
            )
            if (!isLocal) {
                HorizontalDivider(thickness = 1.dp, color = colorScheme.borderHairline)
                SourceSheetActionRow(
                    text = stringResource(MR.strings.action_disable),
                    onClick = onClickDisable,
                    isDestructive = true,
                )
            }
        }
    }
}

@Composable
private fun SourceSheetActionRow(
    text: String,
    onClick: () -> Unit,
    isDestructive: Boolean = false,
) {
    val color = if (isDestructive) {
        MaterialTheme.colorScheme.crimson
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = color,
            ),
        )
    }
}

sealed interface SourceUiModel {
    data class Item(val source: Source) : SourceUiModel
    data class Header(val language: String) : SourceUiModel
}
