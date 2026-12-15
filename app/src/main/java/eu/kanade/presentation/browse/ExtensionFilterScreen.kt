package eu.kanade.presentation.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.browse.components.BentoFilterChip
import eu.kanade.presentation.browse.components.BentoFilterRail
import eu.kanade.presentation.browse.components.BrowseFilterDrawer
import eu.kanade.presentation.browse.components.LedgerBadgePill
import eu.kanade.presentation.browse.components.LedgerCardRow
import eu.kanade.presentation.browse.components.LedgerEmptyCard
import eu.kanade.presentation.browse.components.LedgerIsoChip
import eu.kanade.presentation.browse.components.LedgerSearchPill
import eu.kanade.presentation.browse.components.LedgerSectionHeader
import eu.kanade.presentation.browse.components.LedgerStatusBar
import eu.kanade.presentation.browse.components.LedgerTone
import eu.kanade.presentation.browse.components.browseViewFilterSection
import eu.kanade.presentation.browse.components.rememberMatteLedgerPalette
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.more.settings.widget.minihonSwitchColors
import eu.kanade.tachiyomi.ui.browse.extension.ExtensionFilterState
import eu.kanade.tachiyomi.util.system.LocaleHelper
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.util.plus

@Composable
fun ExtensionFilterScreen(
    navigateUp: () -> Unit,
    state: ExtensionFilterState.Success,
    onClickToggle: (String) -> Unit,
    onKeepEnglishOnly: () -> Unit,
) {
    val palette = rememberMatteLedgerPalette()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(ExtensionFilterChip.All) }

    val filterResult = rememberExtensionFilterResult(
        state = state,
        selectedFilter = selectedFilter,
        searchQuery = searchQuery,
    )

    Scaffold(
        containerColor = palette.canvas,
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.extension_filter_title),
                navigateUp = navigateUp,
                actions = {
                    LedgerBadgePill(
                        text = stringResource(
                            MR.strings.extension_filter_enabled_count,
                            filterResult.enabledInCatalogCount,
                        ),
                        tone = LedgerTone.Emerald,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        if (state.isEmpty) {
            EmptyScreen(
                stringRes = MR.strings.empty_screen,
                modifier = Modifier.padding(contentPadding),
            )
            return@Scaffold
        }
        ExtensionFilterContent(
            contentPadding = contentPadding,
            filterResult = filterResult,
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            selectedFilter = selectedFilter,
            onSelectFilter = { selectedFilter = it },
            onClearFilters = {
                searchQuery = ""
                selectedFilter = ExtensionFilterChip.All
            },
            onClickLang = onClickToggle,
            onKeepEnglishOnly = onKeepEnglishOnly,
        )
    }
}

@Composable
fun ExtensionFilterSheet(
    state: ExtensionFilterState,
    viewFilterChips: List<BentoFilterChip>,
    selectedViewFilterId: String,
    hasActiveViewFilter: Boolean,
    onSelectViewFilter: (BentoFilterChip) -> Unit,
    onResetViewFilter: () -> Unit,
    onClickToggle: (String) -> Unit,
    onKeepEnglishOnly: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(ExtensionFilterChip.All) }

    val filterResult = if (state is ExtensionFilterState.Success) {
        rememberExtensionFilterResult(
            state = state,
            selectedFilter = selectedFilter,
            searchQuery = searchQuery,
        )
    } else {
        null
    }

    BrowseFilterDrawer(
        title = stringResource(MR.strings.extension_filter_title),
        onDismissRequest = onDismissRequest,
        badgeText = filterResult?.let {
            stringResource(MR.strings.extension_filter_enabled_count, it.enabledInCatalogCount)
        },
    ) {
        when (state) {
            ExtensionFilterState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            ExtensionFilterState.Error -> {
                EmptyScreen(
                    stringRes = MR.strings.internal_error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 280.dp),
                    observeScrollChrome = false,
                )
            }
            is ExtensionFilterState.Success -> {
                if (state.isEmpty) {
                    EmptyScreen(
                        stringRes = MR.strings.empty_screen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 280.dp),
                        observeScrollChrome = false,
                    )
                } else {
                    ExtensionFilterContent(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        contentPadding = PaddingValues(0.dp),
                        observeScrollChrome = false,
                        topContent = if (viewFilterChips.isNotEmpty()) {
                            {
                                browseViewFilterSection(
                                    chips = viewFilterChips,
                                    selectedFilterId = selectedViewFilterId,
                                    hasActiveFilter = hasActiveViewFilter,
                                    onSelectFilter = onSelectViewFilter,
                                    onResetFilter = onResetViewFilter,
                                )
                            }
                        } else {
                            null
                        },
                        filterResult = filterResult!!,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        selectedFilter = selectedFilter,
                        onSelectFilter = { selectedFilter = it },
                        onClearFilters = {
                            searchQuery = ""
                            selectedFilter = ExtensionFilterChip.All
                        },
                        onClickLang = onClickToggle,
                        onKeepEnglishOnly = onKeepEnglishOnly,
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberExtensionFilterResult(
    state: ExtensionFilterState.Success,
    selectedFilter: ExtensionFilterChip,
    searchQuery: String,
): ExtensionFilterResult {
    val context = LocalContext.current
    val languageDisplayNames = remember(state.languages, context) {
        state.languages.associateWith { lang ->
            LocaleHelper.getSourceDisplayName(lang, context)
        }
    }
    return remember(
        state.languages,
        state.enabledLanguages,
        selectedFilter,
        searchQuery,
        languageDisplayNames,
    ) {
        buildExtensionFilterResult(
            languages = state.languages,
            enabledLanguages = state.enabledLanguages,
            selectedChip = selectedFilter,
            query = searchQuery,
            languageNameProvider = { lang -> languageDisplayNames[lang] ?: lang },
        )
    }
}

@Composable
internal fun ExtensionFilterContent(
    filterResult: ExtensionFilterResult,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedFilter: ExtensionFilterChip,
    onSelectFilter: (ExtensionFilterChip) -> Unit,
    onClearFilters: () -> Unit,
    onClickLang: (String) -> Unit,
    onKeepEnglishOnly: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    observeScrollChrome: Boolean = true,
    topContent: (LazyListScope.() -> Unit)? = null,
) {
    val listState = rememberLazyListState()
    val allLabel = stringResource(MR.strings.sources_filter_all_count, filterResult.totalCount)
    val enabledLabel = stringResource(MR.strings.sources_filter_enabled_count, filterResult.enabledInCatalogCount)
    val popularLabel = stringResource(MR.strings.extension_filter_popular_count, filterResult.popularCount)
    val filterChips = remember(
        filterResult.totalCount,
        filterResult.enabledInCatalogCount,
        filterResult.popularCount,
        allLabel,
        enabledLabel,
        popularLabel,
    ) {
        listOf(
            BentoFilterChip(
                id = ExtensionFilterChip.All.id,
                label = allLabel,
                count = filterResult.totalCount,
            ),
            BentoFilterChip(
                id = ExtensionFilterChip.Enabled.id,
                label = enabledLabel,
                count = filterResult.enabledInCatalogCount,
            ),
            BentoFilterChip(
                id = ExtensionFilterChip.Popular.id,
                label = popularLabel,
                count = filterResult.popularCount,
            ),
        )
    }

    FastScrollLazyColumn(
        modifier = modifier,
        state = listState,
        contentPadding = contentPadding + PaddingValues(top = 4.dp, bottom = 24.dp),
        observeScrollChrome = observeScrollChrome,
    ) {
        topContent?.invoke(this)

        item(
            key = "ext-filter-search",
            contentType = "search",
        ) {
            LedgerSearchPill(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = stringResource(MR.strings.extension_filter_search_hint, filterResult.totalCount),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
            )
        }

        item(
            key = "ext-filter-rail",
            contentType = "filter-rail",
        ) {
            BentoFilterRail(
                chips = filterChips,
                selectedFilterId = selectedFilter.id,
                onSelectFilter = { onSelectFilter(ExtensionFilterChip.fromId(it.id)) },
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }

        if (filterResult.isEmpty) {
            item(
                key = "ext-filter-empty",
                contentType = "empty-card",
            ) {
                LedgerEmptyCard(
                    message = stringResource(MR.strings.extension_filter_no_matches),
                    actionLabel = stringResource(MR.strings.action_clear_filters),
                    onAction = onClearFilters,
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 16.dp),
                )
            }
            return@FastScrollLazyColumn
        }

        if (filterResult.enabledItems.isNotEmpty()) {
            item(
                key = "ext-filter-enabled-header",
                contentType = "section-header",
            ) {
                LedgerSectionHeader(
                    title = stringResource(MR.strings.extension_filter_enabled_header),
                    count = filterResult.enabledItems.size,
                    actionLabel = if (filterResult.showKeepEnglishOnly) {
                        stringResource(MR.strings.extension_filter_keep_english)
                    } else {
                        null
                    },
                    actionMuted = true,
                    onActionClick = if (filterResult.showKeepEnglishOnly) onKeepEnglishOnly else null,
                    modifier = Modifier
                        .animateItem()
                        .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                )
            }

            itemsIndexed(
                items = filterResult.enabledItems,
                key = { _, item -> "ext-lang-${item.code}" },
                contentType = { _, _ -> "extension-lang-row" },
            ) { index, item ->
                LedgerCardRow(
                    index = index,
                    lastIndex = filterResult.enabledItems.lastIndex,
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 16.dp),
                ) {
                    ExtensionLanguageRow(
                        item = item,
                        onClick = { onClickLang(item.code) },
                    )
                }
            }
        }

        if (filterResult.otherItems.isNotEmpty()) {
            item(
                key = "ext-filter-all-header",
                contentType = "section-header",
            ) {
                LedgerSectionHeader(
                    title = stringResource(MR.strings.extension_filter_all_header),
                    count = filterResult.otherItems.size,
                    modifier = Modifier
                        .animateItem()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = if (filterResult.enabledItems.isNotEmpty()) 16.dp else 0.dp,
                            bottom = 8.dp,
                        ),
                )
            }

            itemsIndexed(
                items = filterResult.otherItems,
                key = { _, item -> "ext-lang-${item.code}" },
                contentType = { _, _ -> "extension-lang-row" },
            ) { index, item ->
                LedgerCardRow(
                    index = index,
                    lastIndex = filterResult.otherItems.lastIndex,
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 16.dp),
                ) {
                    ExtensionLanguageRow(
                        item = item,
                        onClick = { onClickLang(item.code) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ExtensionLanguageRow(
    item: ExtensionFilterLanguageItem,
    onClick: () -> Unit,
) {
    val palette = rememberMatteLedgerPalette()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .toggleable(
                value = item.isEnabled,
                role = Role.Switch,
                onValueChange = { onClick() },
            )
            .padding(horizontal = 13.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (item.isEnabled) {
            LedgerStatusBar(tone = LedgerTone.Emerald)
        }
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.displayName,
                modifier = Modifier.weight(1f, fill = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = palette.foreground,
                    fontSize = 13.5.sp,
                    fontWeight = if (item.isEnabled) FontWeight.SemiBold else FontWeight.Medium,
                ),
            )
            if (item.isoCode.isNotBlank()) {
                LedgerIsoChip(code = item.isoCode)
            }
        }
        Switch(
            checked = item.isEnabled,
            onCheckedChange = null,
            colors = minihonSwitchColors(),
        )
    }
}
