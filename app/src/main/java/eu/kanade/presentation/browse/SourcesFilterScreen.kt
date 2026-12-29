package eu.kanade.presentation.browse

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.browse.components.BentoFilterChip
import eu.kanade.presentation.browse.components.BentoFilterRail
import eu.kanade.presentation.browse.components.BrowseFilterDrawer
import eu.kanade.presentation.browse.components.LedgerEmptyCard
import eu.kanade.presentation.browse.components.LedgerSearchPill
import eu.kanade.presentation.browse.components.LedgerSectionHeader
import eu.kanade.presentation.browse.components.SourceIcon
import eu.kanade.presentation.browse.components.browseViewFilterSection
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.more.settings.widget.minihonSwitchColors
import eu.kanade.tachiyomi.ui.browse.source.SourcesFilterViewModel
import eu.kanade.tachiyomi.util.system.LocaleHelper
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Settings
import tachiyomi.domain.source.model.Source
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.util.plus

@Composable
fun SourcesFilterScreen(
    navigateUp: () -> Unit,
    state: SourcesFilterViewModel.State.Success,
    onClickLanguage: (String) -> Unit,
    onClickSource: (Source) -> Unit,
    onToggleLanguageSources: (List<Source>, Boolean) -> Unit,
    onClickSettings: (() -> Unit)? = null,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(SourcesFilterChip.All) }

    val filterResult = rememberSourcesFilterResult(
        state = state,
        selectedFilter = selectedFilter,
        searchQuery = searchQuery,
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.sources_filter_title),
                navigateUp = navigateUp,
                actions = {
                    Text(
                        text = stringResource(MR.strings.sources_visible_count, filterResult.visibleSourcesCount),
                        modifier = Modifier.padding(end = if (onClickSettings != null) 4.dp else 12.dp),
                        maxLines = 1,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            fontFeatureSettings = "tnum",
                            color = MaterialTheme.colorScheme.subtle,
                        ),
                    )
                    if (onClickSettings != null) {
                        AppBarActions(
                            listOf(
                                AppBar.Action(
                                    title = stringResource(MR.strings.label_settings),
                                    icon = MaterialSymbols.Rounded.Settings,
                                    onClick = onClickSettings,
                                ),
                            ),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        if (state.isEmpty) {
            EmptyScreen(
                stringRes = MR.strings.source_filter_empty_screen,
                modifier = Modifier.padding(contentPadding),
            )
            return@Scaffold
        }
        SourcesFilterContent(
            contentPadding = contentPadding,
            state = state,
            filterResult = filterResult,
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            selectedFilter = selectedFilter,
            onSelectFilter = { selectedFilter = it },
            onClearFilters = {
                searchQuery = ""
                selectedFilter = SourcesFilterChip.All
            },
            onClickLanguage = onClickLanguage,
            onClickSource = onClickSource,
            onToggleLanguageSources = onToggleLanguageSources,
        )
    }
}

@Composable
fun SourcesFilterSheet(
    state: SourcesFilterViewModel.State,
    viewFilterChips: List<BentoFilterChip>,
    selectedViewFilterId: String,
    hasActiveViewFilter: Boolean,
    onSelectViewFilter: (BentoFilterChip) -> Unit,
    onResetViewFilter: () -> Unit,
    onClickLanguage: (String) -> Unit,
    onClickSource: (Source) -> Unit,
    onToggleLanguageSources: (List<Source>, Boolean) -> Unit,
    onClickSettings: (() -> Unit)? = null,
    onDismissRequest: () -> Unit,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(SourcesFilterChip.All) }

    val filterResult = if (state is SourcesFilterViewModel.State.Success) {
        rememberSourcesFilterResult(
            state = state,
            selectedFilter = selectedFilter,
            searchQuery = searchQuery,
        )
    } else {
        null
    }

    BrowseFilterDrawer(
        title = stringResource(MR.strings.sources_filter_title),
        onDismissRequest = onDismissRequest,
        badgeText = filterResult?.let {
            stringResource(MR.strings.sources_visible_count, it.visibleSourcesCount)
        },
        onClickSettings = onClickSettings,
    ) {
        when (state) {
            SourcesFilterViewModel.State.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            is SourcesFilterViewModel.State.Error -> {
                EmptyScreen(
                    stringRes = MR.strings.internal_error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 280.dp),
                    observeScrollChrome = false,
                )
            }
            is SourcesFilterViewModel.State.Success -> {
                if (state.isEmpty) {
                    EmptyScreen(
                        stringRes = MR.strings.source_filter_empty_screen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 280.dp),
                        observeScrollChrome = false,
                    )
                } else {
                    SourcesFilterContent(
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
                        state = state,
                        filterResult = filterResult!!,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        selectedFilter = selectedFilter,
                        onSelectFilter = { selectedFilter = it },
                        onClearFilters = {
                            searchQuery = ""
                            selectedFilter = SourcesFilterChip.All
                        },
                        onClickLanguage = onClickLanguage,
                        onClickSource = onClickSource,
                        onToggleLanguageSources = onToggleLanguageSources,
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberSourcesFilterResult(
    state: SourcesFilterViewModel.State.Success,
    selectedFilter: SourcesFilterChip,
    searchQuery: String,
): SourcesFilterResult {
    val context = LocalContext.current
    val languageDisplayNames = remember(state.items, context) {
        state.items.keys.associateWith { lang ->
            LocaleHelper.getSourceDisplayName(lang, context)
        }
    }
    return remember(
        state.items,
        state.enabledLanguages,
        state.disabledSources,
        selectedFilter,
        searchQuery,
        languageDisplayNames,
    ) {
        buildSourcesFilterResult(
            items = state.items,
            enabledLanguages = state.enabledLanguages,
            disabledSources = state.disabledSources,
            selectedChip = selectedFilter,
            query = searchQuery,
            languageNameProvider = { lang -> languageDisplayNames[lang] ?: lang },
        )
    }
}

@Composable
internal fun SourcesFilterContent(
    state: SourcesFilterViewModel.State.Success,
    filterResult: SourcesFilterResult,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedFilter: SourcesFilterChip,
    onSelectFilter: (SourcesFilterChip) -> Unit,
    onClearFilters: () -> Unit,
    onClickLanguage: (String) -> Unit,
    onClickSource: (Source) -> Unit,
    onToggleLanguageSources: (List<Source>, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    observeScrollChrome: Boolean = true,
    topContent: (LazyListScope.() -> Unit)? = null,
) {
    val listState = rememberLazyListState()
    val allLabel = stringResource(MR.strings.sources_filter_all_count, filterResult.totalLanguagesCount)
    val enabledLabel = stringResource(MR.strings.sources_filter_enabled_count, filterResult.enabledLanguagesCount)
    val disabledLabel = stringResource(MR.strings.sources_filter_disabled_count, filterResult.disabledLanguagesCount)
    val filterChips = remember(
        filterResult.totalLanguagesCount,
        filterResult.enabledLanguagesCount,
        filterResult.disabledLanguagesCount,
        allLabel,
        enabledLabel,
        disabledLabel,
    ) {
        listOf(
            BentoFilterChip(
                id = SourcesFilterChip.All.id,
                label = allLabel,
                count = filterResult.totalLanguagesCount,
            ),
            BentoFilterChip(
                id = SourcesFilterChip.Enabled.id,
                label = enabledLabel,
                count = filterResult.enabledLanguagesCount,
            ),
            BentoFilterChip(
                id = SourcesFilterChip.Disabled.id,
                label = disabledLabel,
                count = filterResult.disabledLanguagesCount,
            ),
        )
    }

    FastScrollLazyColumn(
        modifier = modifier,
        state = listState,
        contentPadding = contentPadding + PaddingValues(top = 8.dp, bottom = 32.dp),
        observeScrollChrome = observeScrollChrome,
    ) {
        topContent?.invoke(this)

        item(
            key = "sources-filter-search",
            contentType = "search",
        ) {
            LedgerSearchPill(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = stringResource(MR.strings.sources_filter_search_hint, filterResult.totalLanguagesCount),
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }

        item(
            key = "sources-filter-rail",
            contentType = "filter-rail",
        ) {
            BentoFilterRail(
                chips = filterChips,
                selectedFilterId = selectedFilter.id,
                onSelectFilter = { onSelectFilter(SourcesFilterChip.fromId(it.id)) },
                modifier = Modifier.padding(top = 14.dp, bottom = 10.dp),
            )
        }

        if (filterResult.isEmpty) {
            item(
                key = "sources-filter-empty",
                contentType = "empty-card",
            ) {
                LedgerEmptyCard(
                    message = stringResource(MR.strings.sources_filter_no_matches),
                    actionLabel = stringResource(MR.strings.action_clear_filters),
                    onAction = onClearFilters,
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 20.dp),
                )
            }
            return@FastScrollLazyColumn
        }

        filterResult.activeGroups.forEach { group ->
            item(
                key = "active-lang-header-${group.language}",
                contentType = "active-lang-header",
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .padding(top = 10.dp),
                ) {
                    ActiveLanguageHeaderRow(
                        group = group,
                        onClickLanguage = { onClickLanguage(group.language) },
                        onToggleLanguageSources = onToggleLanguageSources,
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.borderHairline,
                    )
                }
            }

            itemsIndexed(
                items = group.visibleSources,
                key = { _, source -> "active-source-${group.language}-${source.id}" },
                contentType = { _, _ -> "active-source-row" },
            ) { _, source ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                ) {
                    ActiveSourceRow(
                        source = source,
                        version = state.sourceVersions[source.id],
                        enabled = source.id.toString() !in state.disabledSources,
                        onClick = { onClickSource(source) },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.borderHairline,
                    )
                }
            }
        }

        if (filterResult.inactiveGroups.isNotEmpty()) {
            item(
                key = "inactive-langs-header",
                contentType = "section-header",
            ) {
                LedgerSectionHeader(
                    title = stringResource(MR.strings.sources_filter_inactive_header),
                    count = filterResult.inactiveGroups.size,
                    modifier = Modifier
                        .animateItem()
                        .padding(
                            start = 20.dp,
                            end = 20.dp,
                            top = if (filterResult.activeGroups.isNotEmpty()) 22.dp else 10.dp,
                            bottom = 4.dp,
                        ),
                )
            }

            itemsIndexed(
                items = filterResult.inactiveGroups,
                key = { _, group -> "inactive-lang-${group.language}" },
                contentType = { _, _ -> "inactive-lang-row" },
            ) { _, group ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                ) {
                    InactiveLanguageRow(
                        language = group.language,
                        displayName = group.displayName,
                        sourceCount = group.totalSourceCount,
                        onClick = { onClickLanguage(group.language) },
                    )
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
private fun ActiveLanguageHeaderRow(
    group: SourcesFilterLanguageGroup,
    onClickLanguage: () -> Unit,
    onToggleLanguageSources: (List<Source>, Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(onClick = onClickLanguage)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = group.displayName,
                modifier = Modifier.weight(1f, fill = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                ),
            )
            Text(
                text = "${group.enabledSourceCount}/${group.totalSourceCount}",
                maxLines = 1,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.subtle,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    fontFeatureSettings = "tnum",
                ),
            )
        }

        if (group.totalSourceCount > 0) {
            val enableAll = group.enabledSourceCount < group.totalSourceCount
            Text(
                text = stringResource(
                    if (enableAll) MR.strings.action_enable_all else MR.strings.action_disable_all,
                ),
                modifier = Modifier
                    .clickable(role = Role.Button) {
                        onToggleLanguageSources(group.allSources, enableAll)
                    }
                    .padding(vertical = 4.dp),
                maxLines = 1,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    color = if (enableAll) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.subtle
                    },
                    fontWeight = FontWeight.Normal,
                    textDecoration = TextDecoration.Underline,
                ),
            )
        }

        Switch(
            checked = true,
            onCheckedChange = null,
            colors = minihonSwitchColors(),
        )
    }
}

@Composable
private fun ActiveSourceRow(
    source: Source,
    version: String?,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val formattedVersion = remember(version) { formatSourceVersionLabel(version) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SourceIcon(
            source = source,
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(6.dp)),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = source.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                ),
            )
            if (!formattedVersion.isNullOrBlank()) {
                Text(
                    text = formattedVersion,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.subtle,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontFeatureSettings = "tnum",
                    ),
                )
            }
        }
        Switch(
            checked = enabled,
            onCheckedChange = null,
            colors = minihonSwitchColors(),
        )
    }
}

@Composable
private fun InactiveLanguageRow(
    language: String,
    displayName: String,
    sourceCount: Int,
    onClick: () -> Unit,
) {
    val isoCode = remember(language) { formatLanguageIsoCode(language) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = displayName,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                )
                if (isoCode.isNotBlank()) {
                    Text(
                        text = isoCode,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.subtle,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                    )
                }
            }
            Text(
                text = pluralStringResource(MR.plurals.num_sources, count = sourceCount, sourceCount),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.subtle,
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum",
                ),
            )
        }
        Switch(
            checked = false,
            onCheckedChange = null,
            colors = minihonSwitchColors(),
        )
    }
}
