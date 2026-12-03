package eu.kanade.presentation.browse

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.browse.components.BentoCard
import eu.kanade.presentation.browse.components.BentoCardActionContainer
import eu.kanade.presentation.browse.components.BentoCardDefaults
import eu.kanade.presentation.browse.components.BentoCardIconWell
import eu.kanade.presentation.browse.components.BrowseSkeletonScreen
import eu.kanade.presentation.browse.components.SourceIcon
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.util.ProvideCascadeScrollDirection
import eu.kanade.presentation.util.cascadeItemMotion
import eu.kanade.tachiyomi.ui.browse.source.SourcesViewModel
import eu.kanade.tachiyomi.ui.browse.source.browse.BrowseSourceViewModel.Listing
import eu.kanade.tachiyomi.util.system.LocaleHelper
import kotlinx.coroutines.flow.emptyFlow
import mihon.app.di.appGraph
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Keep
import mihon.icons.materialsymbols.rounded.Verified
import mihon.icons.materialsymbols.roundedfilled.Favorite
import mihon.icons.materialsymbols.roundedfilled.Keep
import mihon.icons.materialsymbols.roundedfilled.VisibilityOff
import tachiyomi.domain.source.model.Pin
import tachiyomi.domain.source.model.Source
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.components.material.topSmallPaddingValues
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.theme.header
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
) {
    val unpinned: List<Source> get() = catalog
}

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

fun formatSourceVersion(versionName: String?): String? {
    if (versionName.isNullOrBlank()) return null
    val trimmed = versionName.trim()
    return if (trimmed.startsWith("v", ignoreCase = true)) {
        trimmed
    } else {
        "v$trimmed"
    }
}

fun formatSourceMetadata(
    lang: String?,
    version: String?,
    isPinned: Boolean = true,
): String {
    return buildList {
        if (isPinned) {
            add("Pinned")
        }
        val langTag = formatSourceLanguage(lang)
        if (langTag != null) {
            add(langTag)
        }
        val versionTag = formatSourceVersion(version)
        if (versionTag != null) {
            add(versionTag)
        }
    }.joinToString(" • ")
}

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

data class SourceFilterChip(
    val id: String,
    val label: String,
    val count: Int,
)

const val SOURCE_FILTER_ALL = "all"
const val SOURCE_FILTER_PINNED = "pinned"
const val SOURCE_FILTER_LAST_USED = "last_used"

fun buildSourceFilterChips(
    sources: List<Source>,
    context: Context? = null,
    languageNameResolver: (String) -> String = { it },
): List<SourceFilterChip> {
    val chips = mutableListOf<SourceFilterChip>()

    chips.add(
        SourceFilterChip(
            id = SOURCE_FILTER_ALL,
            label = "All (${sources.size})",
            count = sources.size,
        ),
    )

    val pinnedCount = sources.count { isPinnedSource(it) }
    if (pinnedCount > 0) {
        chips.add(
            SourceFilterChip(
                id = SOURCE_FILTER_PINNED,
                label = "Pinned ($pinnedCount)",
                count = pinnedCount,
            ),
        )
    }

    val lastUsedCount = sources.count { it.isUsedLast }
    if (lastUsedCount > 0) {
        chips.add(
            SourceFilterChip(
                id = SOURCE_FILTER_LAST_USED,
                label = "Last Used ($lastUsedCount)",
                count = lastUsedCount,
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
            SourceFilterChip(
                id = id,
                label = "$displayName (${langSources.size})",
                count = langSources.size,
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

private val SourcePillShape = RoundedCornerShape(9999.dp)
private val SourcePinnedBorder = BorderStroke(1.dp, Color(0x40D2BD93))
private val SourceDisableBorder = BorderStroke(1.dp, Color(0x40C99A90))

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
            val loadedExtensions by context.appGraph.extensionManager.loadedExtensionsFlow.collectAsState(
                initial = emptyList(),
            )
            val sourceVersions = remember(loadedExtensions) {
                buildMap {
                    for (ext in loadedExtensions) {
                        for (s in ext.sources) {
                            put(s.id, ext.versionName)
                        }
                    }
                }
            }

            val allSources = remember(state.items) {
                state.items.filterIsInstance<SourceUiModel.Item>()
                    .map { it.source }
                    .distinctBy { it.id }
            }
            val filterChips = remember(allSources, context) {
                buildSourceFilterChips(
                    sources = allSources,
                    context = context,
                )
            }
            var selectedFilterId by remember { mutableStateOf(SOURCE_FILTER_ALL) }
            val effectiveFilterId = if (filterChips.any { it.id == selectedFilterId }) {
                selectedFilterId
            } else {
                SOURCE_FILTER_ALL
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
                    contentPadding = contentPadding + topSmallPaddingValues + PaddingValues(bottom = 96.dp),
                ) {
                    if (filterChips.isNotEmpty()) {
                        item(
                            contentType = "filter-rail",
                            key = "source-filter-rail",
                        ) {
                            SourcesFilterRail(
                                chips = filterChips,
                                selectedFilterId = effectiveFilterId,
                                onSelectFilter = { selectedFilterId = it.id },
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    }

                    sections.forEach { section ->
                        bentoSourceSection(
                            section = section,
                            sourceVersions = sourceVersions,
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

private fun LazyListScope.bentoSourceSection(
    section: SourceSection,
    sourceVersions: Map<Long, String>,
    onClickItem: (Source, Listing) -> Unit,
    onClickPin: (Source) -> Unit,
    onLongClickItem: (Source) -> Unit,
) {
    item(
        contentType = "header",
        key = "${section.key}-header",
    ) {
        SourceHeader(text = section.title)
    }

    val chunkedRows = section.sources.chunked(2)
    itemsIndexed(
        items = chunkedRows,
        contentType = { _, _ -> "bento-deck-row" },
        key = { _, row -> "${section.key}-row-" + row.joinToString("-") { it.id.toString() } },
    ) { rowIndex, row ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .cascadeItemMotion(index = rowIndex),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (source in row) {
                BentoSourceCard(
                    source = source,
                    version = sourceVersions[source.id],
                    isLastUsedSection = section.isLastUsed,
                    onClickItem = onClickItem,
                    onClickPin = onClickPin,
                    onLongClickItem = onLongClickItem,
                    modifier = Modifier.weight(1f),
                )
            }
            if (row.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SourcesFilterRail(
    chips: List<SourceFilterChip>,
    selectedFilterId: String,
    onSelectFilter: (SourceFilterChip) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = chips,
            key = { it.id },
        ) { chip ->
            val isSelected = chip.id == selectedFilterId
            Surface(
                onClick = { onSelectFilter(chip) },
                shape = SourcePillShape,
                color = if (isSelected) Color(0xFFF2F1EC) else Color(0x0AFFFFFF),
                border = if (isSelected) null else BorderStroke(1.dp, Color(0x12FFFFFF)),
            ) {
                Text(
                    text = chip.label,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (isSelected) Color(0xFF0A0A0B) else Color(0xFF8A8C92),
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                    ),
                )
            }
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
            .padding(horizontal = 24.dp, vertical = MaterialTheme.padding.small),
        style = MaterialTheme.typography.header.copy(
            color = Color(0xFF8A8C92),
        ),
    )
}

@Composable
private fun BentoSourceCard(
    source: Source,
    version: String?,
    isLastUsedSection: Boolean,
    onClickItem: (Source, Listing) -> Unit,
    onClickPin: (Source) -> Unit,
    onLongClickItem: (Source) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isLocal = source.isLocal()
    val isPinned = isPinnedSource(source)
    val languageDisplayName = if (isLocal || source.lang.isBlank()) {
        null
    } else {
        LocaleHelper.getSourceDisplayName(source.lang, context)
    }
    val sublabelText = formatSourceSublabel(
        languageDisplayName = languageDisplayName,
        isLocal = isLocal,
        isPinned = isPinned,
    )
    val langCode = if (isLocal) {
        "Local"
    } else {
        formatSourceLanguage(source.lang, localizedFallback = languageDisplayName)
    }
    val versionTag = formatSourceVersion(version)
    val statusDotTone = resolveSourceStatusTone(
        isPinned = isPinned,
        isUsedLast = source.isUsedLast,
        isLastUsedSection = isLastUsedSection,
    )

    val typography = MaterialTheme.typography
    val titleStyle = remember(typography.bodyMedium) {
        typography.bodyMedium.copy(
            color = Color(0xFFF4F4F2),
            fontWeight = FontWeight.Bold,
        )
    }
    val sublabelStyle = remember(typography.bodySmall) {
        typography.bodySmall.copy(
            color = Color(0xFF8A8C92),
            fontFeatureSettings = "tnum",
        )
    }
    val footerLangStyle = remember(typography.labelSmall) {
        typography.labelSmall.copy(
            color = Color(0xFFA6B0BD),
            fontWeight = FontWeight.Medium,
        )
    }
    val footerMetaStyle = remember(typography.labelSmall) {
        typography.labelSmall.copy(
            color = Color(0xFF8A8C92),
            fontFeatureSettings = "tnum",
        )
    }

    val hasFooter = langCode != null || versionTag != null || statusDotTone != null

    BentoCard(
        modifier = modifier,
        onClick = { onClickItem(source, Listing.Popular) },
        onLongClick = { onLongClickItem(source) },
        icon = {
            BentoCardIconWell {
                SourceIcon(
                    source = source,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp)),
                )
            }
        },
        action = {
            if (isPinned && source.supportsLatest) {
                BentoCardActionContainer(
                    onClick = { onClickItem(source, Listing.Latest) },
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Verified,
                        contentDescription = stringResource(MR.strings.latest),
                        modifier = Modifier.size(15.dp),
                        tint = Color(0xFFF2F1EC),
                    )
                }
            } else {
                BentoCardActionContainer(
                    onClick = { onClickPin(source) },
                    color = if (isPinned) Color(0x1FD2BD93) else BentoCardDefaults.ActionContainerColor,
                    border = if (isPinned) SourcePinnedBorder else BentoCardDefaults.ActionContainerBorder,
                ) {
                    val pinIcon = if (isPinned) {
                        MaterialSymbols.RoundedFilled.Keep
                    } else {
                        MaterialSymbols.Rounded.Keep
                    }
                    Icon(
                        imageVector = pinIcon,
                        contentDescription = stringResource(
                            if (isPinned) MR.strings.action_unpin else MR.strings.action_pin,
                        ),
                        modifier = Modifier.size(15.dp),
                        tint = if (isPinned) Color(0xFFD2BD93) else Color(0xFF8A8C92),
                    )
                }
            }
        },
        title = {
            Text(
                text = source.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = titleStyle,
            )
        },
        subtitle = {
            if (sublabelText.isNotBlank()) {
                Text(
                    text = sublabelText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = sublabelStyle,
                )
            }
        },
        footer = if (hasFooter) {
            {
                if (langCode != null) {
                    Text(
                        text = langCode,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = footerLangStyle,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (versionTag != null) {
                        Text(
                            text = versionTag,
                            maxLines = 1,
                            style = footerMetaStyle,
                        )
                    }
                    if (statusDotTone != null) {
                        val dotColor = when (statusDotTone) {
                            SourceStatusTone.Pinned -> Color(0xFFD2BD93)
                            SourceStatusTone.LastUsed -> Color(0xFFA9BFA9)
                        }
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                    }
                }
            }
        } else {
            null
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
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

    AdaptiveSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = BentoCardDefaults.IconWellColor,
                    border = BentoCardDefaults.IconWellBorder,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        SourceIcon(
                            source = source,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = source.visualName,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color(0xFFF4F4F2),
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                    val sublabel = formatSourceSublabel(
                        languageDisplayName = languageDisplayName,
                        isLocal = isLocal,
                        isPinned = isPinned,
                    )
                    if (sublabel.isNotBlank()) {
                        Text(
                            text = sublabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFF8A8C92),
                            ),
                        )
                    }
                }
            }

            if (langCode != null || versionTag != null || isPinned || source.isUsedLast) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (langCode != null) {
                        SourceSheetBadgePill(
                            text = langCode,
                            containerColor = Color(0x0AFFFFFF),
                            contentColor = Color(0xFF8A8C92),
                            border = BentoCardDefaults.HairlineBorderColor,
                        )
                    }
                    if (versionTag != null) {
                        SourceSheetBadgePill(
                            text = versionTag,
                            containerColor = Color(0x0AFFFFFF),
                            contentColor = Color(0xFF8A8C92),
                            border = BentoCardDefaults.HairlineBorderColor,
                        )
                    }
                    if (isPinned) {
                        SourceSheetBadgePill(
                            text = stringResource(MR.strings.pinned_sources),
                            containerColor = Color(0x1FD2BD93),
                            contentColor = Color(0xFFD2BD93),
                            border = Color(0x40D2BD93),
                        )
                    }
                    if (source.isUsedLast) {
                        SourceSheetBadgePill(
                            text = stringResource(MR.strings.last_used_source),
                            containerColor = Color(0x1FA9BFA9),
                            contentColor = Color(0xFFA9BFA9),
                            border = Color(0x40A9BFA9),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val showLatest = source.supportsLatest && onClickLatest != null
                if (onClickPopular != null || showLatest) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (onClickPopular != null) {
                            SourceSheetButton(
                                text = "Browse Popular",
                                onClick = onClickPopular,
                                containerColor = Color(0xFFF2F1EC),
                                contentColor = Color(0xFF0A0A0B),
                                leadingIcon = MaterialSymbols.RoundedFilled.Favorite,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (showLatest) {
                            SourceSheetButton(
                                text = "Browse Latest",
                                onClick = onClickLatest,
                                containerColor = Color(0xFF17181C),
                                contentColor = Color(0xFFF4F4F2),
                                border = BorderStroke(1.dp, BentoCardDefaults.HairlineBorderColor),
                                leadingIcon = MaterialSymbols.Rounded.Verified,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val pinIcon = if (isPinned) {
                        MaterialSymbols.RoundedFilled.Keep
                    } else {
                        MaterialSymbols.Rounded.Keep
                    }
                    SourceSheetButton(
                        text = stringResource(if (isPinned) MR.strings.action_unpin else MR.strings.action_pin),
                        onClick = onClickPin,
                        containerColor = if (isPinned) Color(0x1FD2BD93) else Color(0xFF17181C),
                        contentColor = if (isPinned) Color(0xFFD2BD93) else Color(0xFFF4F4F2),
                        border = if (isPinned) {
                            SourcePinnedBorder
                        } else {
                            BorderStroke(1.dp, BentoCardDefaults.HairlineBorderColor)
                        },
                        leadingIcon = pinIcon,
                        modifier = Modifier.weight(1f),
                    )
                    if (!isLocal) {
                        SourceSheetButton(
                            text = stringResource(MR.strings.action_disable),
                            onClick = onClickDisable,
                            containerColor = Color(0x21C99A90),
                            contentColor = Color(0xFFC99A90),
                            border = SourceDisableBorder,
                            leadingIcon = MaterialSymbols.RoundedFilled.VisibilityOff,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceSheetBadgePill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    border: Color? = null,
) {
    Surface(
        shape = SourcePillShape,
        color = containerColor,
        border = border?.let { BorderStroke(1.dp, it) },
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall.copy(
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
        )
    }
}

@Composable
private fun SourceSheetButton(
    text: String,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    border: BorderStroke? = null,
    leadingIcon: ImageVector? = null,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = border,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = contentColor,
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = contentColor,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
        }
    }
}

sealed interface SourceUiModel {
    data class Item(val source: Source) : SourceUiModel
    data class Header(val language: String) : SourceUiModel
}
