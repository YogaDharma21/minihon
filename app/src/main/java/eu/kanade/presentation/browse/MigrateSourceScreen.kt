package eu.kanade.presentation.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.domain.source.interactor.SetMigrateSorting
import eu.kanade.presentation.browse.components.LedgerEmptyCard
import eu.kanade.presentation.browse.components.LedgerSearchPill
import eu.kanade.presentation.browse.components.LedgerSectionHeader
import eu.kanade.tachiyomi.ui.browse.migration.sources.MigrateSourceViewModel
import eu.kanade.tachiyomi.util.system.LocaleHelper
import eu.kanade.tachiyomi.util.system.copyToClipboard
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.ArrowDownward
import mihon.icons.materialsymbols.rounded.ArrowUpward
import mihon.icons.materialsymbols.rounded.ContentCopy
import tachiyomi.domain.source.model.Source
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.util.plus

@Composable
fun MigrateSourceScreen(
    state: MigrateSourceViewModel.State,
    contentPadding: PaddingValues,
    onClickItem: (Source) -> Unit,
    onToggleSortingDirection: () -> Unit,
    onToggleSortingMode: () -> Unit,
) {
    val context = LocalContext.current
    when {
        state.isLoading -> LoadingScreen(Modifier.padding(contentPadding))
        state.isEmpty -> EmptyScreen(
            stringRes = MR.strings.information_empty_library,
            modifier = Modifier.padding(contentPadding),
        )
        else ->
            MigrateSourceList(
                list = state.items,
                contentPadding = contentPadding,
                onClickItem = onClickItem,
                onLongClickItem = { source ->
                    val sourceId = source.id.toString()
                    context.copyToClipboard(sourceId, sourceId)
                },
                sortingMode = state.sortingMode,
                onToggleSortingMode = onToggleSortingMode,
                sortingDirection = state.sortingDirection,
                onToggleSortingDirection = onToggleSortingDirection,
            )
    }
}

@Composable
private fun MigrateSourceList(
    list: List<Pair<Source, Long>>,
    contentPadding: PaddingValues,
    onClickItem: (Source) -> Unit,
    onLongClickItem: (Source) -> Unit,
    sortingMode: SetMigrateSorting.Mode,
    onToggleSortingMode: () -> Unit,
    sortingDirection: SetMigrateSorting.Direction,
    onToggleSortingDirection: () -> Unit,
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val languageDisplayNames = remember(list, context) {
        list.asSequence()
            .map { (source, _) -> source.lang }
            .filter { it.isNotBlank() }
            .distinct()
            .associateWith { lang -> LocaleHelper.getSourceDisplayName(lang, context) }
    }
    val filteredItems = remember(list, searchQuery, languageDisplayNames) {
        filterMigrateSources(
            items = list,
            query = searchQuery,
            languageNameProvider = { lang -> languageDisplayNames[lang].orEmpty() },
        )
    }
    val totalTitles = remember(filteredItems) {
        countMigrateTitles(filteredItems)
    }

    ScrollbarLazyColumn(
        state = listState,
        contentPadding = contentPadding + PaddingValues(top = 8.dp, bottom = 32.dp),
    ) {
        item(
            key = "migrate-search",
            contentType = "search",
        ) {
            LedgerSearchPill(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = stringResource(MR.strings.migrate_search_hint),
                modifier = Modifier
                    .animateItem()
                    .padding(horizontal = 20.dp),
            )
        }

        item(
            key = "migrate-sort-rail",
            contentType = "sort-rail",
        ) {
            MigrateSortBar(
                sortingMode = sortingMode,
                sortingDirection = sortingDirection,
                onToggleSortingMode = onToggleSortingMode,
                onToggleSortingDirection = onToggleSortingDirection,
                modifier = Modifier
                    .animateItem()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            )
        }

        item(
            key = "migrate-header",
            contentType = "section-header",
        ) {
            LedgerSectionHeader(
                title = stringResource(MR.strings.migrate_select_source_count),
                count = filteredItems.size,
                trailingMeta = pluralStringResource(
                    MR.plurals.migrate_titles_count,
                    totalTitles.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                    totalTitles,
                ),
                modifier = Modifier
                    .animateItem()
                    .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 6.dp),
            )
        }

        if (filteredItems.isEmpty()) {
            item(
                key = "migrate-empty-filter",
                contentType = "empty-card",
            ) {
                LedgerEmptyCard(
                    message = stringResource(MR.strings.migrate_filter_no_matches),
                    actionLabel = stringResource(MR.strings.action_clear_filters),
                    onAction = { searchQuery = "" },
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 20.dp),
                )
            }
            return@ScrollbarLazyColumn
        }

        itemsIndexed(
            items = filteredItems,
            key = { _, (source, _) -> "migrate-${source.id}" },
            contentType = { _, _ -> "migrate-source-row" },
        ) { _, (source, count) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(),
            ) {
                MigrateSourceRow(
                    source = source,
                    count = count,
                    languageDisplayName = languageDisplayNames[source.lang],
                    onClickItem = { onClickItem(source) },
                    onLongClickItem = { onLongClickItem(source) },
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

@Composable
private fun MigrateSortBar(
    sortingMode: SetMigrateSorting.Mode,
    sortingDirection: SetMigrateSorting.Direction,
    onToggleSortingMode: () -> Unit,
    onToggleSortingDirection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isAscending = sortingDirection == SetMigrateSorting.Direction.ASCENDING
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            MigrateSortTab(
                label = stringResource(MR.strings.migrate_sort_name),
                selected = sortingMode == SetMigrateSorting.Mode.ALPHABETICAL,
                onClick = {
                    if (sortingMode != SetMigrateSorting.Mode.ALPHABETICAL) {
                        onToggleSortingMode()
                    }
                },
            )
            MigrateSortTab(
                label = stringResource(MR.strings.migrate_sort_count),
                selected = sortingMode == SetMigrateSorting.Mode.TOTAL,
                onClick = {
                    if (sortingMode != SetMigrateSorting.Mode.TOTAL) {
                        onToggleSortingMode()
                    }
                },
            )
        }

        Row(
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onToggleSortingDirection)
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isAscending) {
                    MaterialSymbols.Rounded.ArrowUpward
                } else {
                    MaterialSymbols.Rounded.ArrowDownward
                },
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.subtle,
            )
            Text(
                text = stringResource(if (isAscending) MR.strings.action_asc else MR.strings.action_desc),
                maxLines = 1,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.subtle,
                ),
            )
        }
    }
}

@Composable
private fun MigrateSortTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.subtle
    }
    Column(
        modifier = Modifier
            .width(IntrinsicSize.Max)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = label,
            maxLines = 1,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                color = contentColor,
            ),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(if (selected) contentColor else Color.Transparent),
        )
    }
}

@Composable
private fun MigrateSourceRow(
    source: Source,
    count: Long,
    languageDisplayName: String?,
    onClickItem: () -> Unit,
    onLongClickItem: () -> Unit,
) {
    val copyDescription = stringResource(MR.strings.action_copy_to_clipboard)
    val countText = pluralStringResource(
        MR.plurals.migrate_titles_count,
        count.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
        count,
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .combinedClickable(
                onClick = onClickItem,
                onLongClick = onLongClickItem,
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = source.name.ifBlank { source.id.toString() },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                ),
            )
            val metaText = if (source.isStub) {
                stringResource(MR.strings.not_installed)
            } else {
                languageDisplayName.orEmpty()
            }
            if (metaText.isNotBlank()) {
                Text(
                    text = metaText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (source.isStub) {
                            MaterialTheme.colorScheme.crimson
                        } else {
                            MaterialTheme.colorScheme.subtle
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                )
            }
        }

        Text(
            text = countText,
            maxLines = 1,
            style = MaterialTheme.typography.bodySmall.copy(
                color = if (source.isStub) {
                    MaterialTheme.colorScheme.crimson
                } else {
                    MaterialTheme.colorScheme.subtle
                },
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                fontFeatureSettings = "tnum",
            ),
        )

        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
            IconButton(
                onClick = onLongClickItem,
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.ContentCopy,
                    contentDescription = copyDescription,
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.subtle,
                )
            }
        }
    }
}
