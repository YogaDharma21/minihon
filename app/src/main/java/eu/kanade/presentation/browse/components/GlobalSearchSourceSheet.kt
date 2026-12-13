package eu.kanade.presentation.browse.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SearchItemResult
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.restoreFilterStates
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.snapshotFilterStates
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.FilterList
import mihon.icons.materialsymbols.rounded.Search
import tachiyomi.core.common.i18n.pluralStringResource
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.asMangaCover
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.subtle

private val SheetTopShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

fun filterSourceSheetItems(
    items: List<Manga>,
    query: String,
): List<Manga> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return items
    return items.filter { it.title.contains(trimmed, ignoreCase = true) }
}

fun resolveSheetCountText(
    result: SearchItemResult,
    filteredCount: Int,
    searchingText: String,
    formatCount: (Int) -> String,
): String {
    return when (result) {
        SearchItemResult.Loading -> searchingText
        is SearchItemResult.Error -> formatCount(0)
        is SearchItemResult.Success -> formatCount(filteredCount)
    }
}

fun discardFilterDraft(
    filters: FilterList,
    baseline: List<Any?>,
    onUpdate: (FilterList) -> Unit,
) {
    restoreFilterStates(filters, baseline)
    onUpdate(filters)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchSourceSheet(
    source: Source,
    getManga: @Composable (Manga) -> State<Manga>,
    onDismissRequest: () -> Unit,
    onClickSource: (Source) -> Unit,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
    items: List<Manga> = emptyList(),
    displayTitle: String = source.name,
    result: SearchItemResult = SearchItemResult.Success(items),
    filters: FilterList = FilterList(),
    hasActiveFilters: Boolean = false,
    onUpdateFilters: (FilterList) -> Unit = {},
    onResetFilters: () -> Unit = {},
    onApplyFilters: (FilterList) -> Unit = {},
    onRetrySource: () -> Unit = {},
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val filterFieldState = key(source.id) { rememberTextFieldState() }
    val filterQuery = filterFieldState.text.toString()

    var showFilters by rememberSaveable(source.id) { mutableStateOf(false) }
    var draftBaseline by remember(source.id) { mutableStateOf<List<Any?>>(emptyList()) }
    var filterRevision by remember(filters) { mutableIntStateOf(0) }

    LaunchedEffect(showFilters, source.id) {
        if (showFilters && draftBaseline.isEmpty() && filters.isNotEmpty()) {
            draftBaseline = snapshotFilterStates(filters)
        }
    }

    val exitFilterMode = {
        discardFilterDraft(filters, draftBaseline, onUpdateFilters)
        showFilters = false
    }
    val dismissSheet = {
        if (showFilters) {
            discardFilterDraft(filters, draftBaseline, onUpdateFilters)
            showFilters = false
        }
        onDismissRequest()
    }

    val filteredItems = when (result) {
        is SearchItemResult.Success -> filterSourceSheetItems(result.result, filterQuery)
        SearchItemResult.Loading, is SearchItemResult.Error -> emptyList()
    }
    val countText = resolveSheetCountText(
        result = result,
        filteredCount = filteredItems.size,
        searchingText = context.stringResource(MR.strings.global_search_searching),
        formatCount = { count ->
            context.pluralStringResource(MR.plurals.global_search_result_count, count, count)
        },
    )

    ModalBottomSheet(
        onDismissRequest = dismissSheet,
        sheetState = sheetState,
        shape = SheetTopShape,
        containerColor = BentoCardDefaults.SurfaceColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.subtle)
        },
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = !showFilters),
    ) {
        BackHandler(enabled = showFilters) {
            exitFilterMode()
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SourceHeaderIdentity(
                    title = displayTitle,
                    langCode = source.lang,
                    countText = countText,
                    modifier = Modifier.weight(1f),
                )

                Surface(
                    onClick = {
                        dismissSheet()
                        onClickSource(source)
                    },
                    shape = BentoCardDefaults.PillShape,
                    color = BentoCardDefaults.IconWellColor,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
                ) {
                    Text(
                        text = stringResource(MR.strings.browse),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        maxLines = 1,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                }

                BentoCardActionContainer(
                    onClick = dismissSheet,
                    color = BentoCardDefaults.IconWellColor,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Close,
                        contentDescription = stringResource(MR.strings.action_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            if (showFilters) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.borderHairline)

                SourceFilterActionRow(
                    onReset = onResetFilters,
                    onCancel = exitFilterMode,
                    onFilter = {
                        showFilters = false
                        onApplyFilters(filters)
                    },
                )
                HorizontalDivider(color = FilterHairlineColor)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    items(filters) { filter ->
                        @Suppress("UNUSED_VARIABLE")
                        val revision = filterRevision
                        SourceFilterItem(filter) {
                            filterRevision++
                            onUpdateFilters(filters)
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SheetFilterField(
                        state = filterFieldState,
                        placeholder = stringResource(
                            MR.strings.global_search_sheet_filter_hint,
                            displayTitle.removePrefix("▶ "),
                        ),
                        modifier = Modifier.weight(1f),
                    )

                    if (filters.isNotEmpty()) {
                        val containerColor = if (hasActiveFilters) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            BentoCardDefaults.IconWellColor
                        }
                        val contentColor = if (hasActiveFilters) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                        Surface(
                            onClick = {
                                draftBaseline = snapshotFilterStates(filters)
                                showFilters = true
                            },
                            modifier = Modifier.height(42.dp),
                            shape = BentoCardDefaults.PillShape,
                            color = containerColor,
                            contentColor = contentColor,
                            border = if (hasActiveFilters) {
                                null
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline)
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = MaterialSymbols.Rounded.FilterList,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(MR.strings.action_filter),
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.borderHairline)

                when (result) {
                    SearchItemResult.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(strokeWidth = 2.dp)
                        }
                    }

                    is SearchItemResult.Error -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = result.throwable.message?.takeIf { it.isNotBlank() }
                                    ?: stringResource(MR.strings.unknown_error),
                                color = MaterialTheme.colorScheme.crimson,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                onClick = onRetrySource,
                                shape = BentoCardDefaults.PillShape,
                                color = BentoCardDefaults.IconWellColor,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
                            ) {
                                Text(
                                    text = stringResource(MR.strings.action_retry),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                )
                            }
                        }
                    }

                    is SearchItemResult.Success -> {
                        if (filteredItems.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(horizontal = 24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(MR.strings.no_results_found),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(
                                    items = filteredItems,
                                    key = { it.url },
                                ) { item ->
                                    val manga by getManga(item)
                                    BentoSearchMangaCard(
                                        title = manga.title,
                                        cover = manga.asMangaCover(),
                                        isFavorite = manga.favorite,
                                        onClick = {
                                            dismissSheet()
                                            onClickItem(manga)
                                        },
                                        onLongClick = {
                                            dismissSheet()
                                            onLongClickItem(manga)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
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

@Composable
private fun SheetFilterField(
    state: TextFieldState,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.heightIn(min = 42.dp),
        shape = BentoCardDefaults.PillShape,
        color = BentoCardDefaults.IconWellColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.subtle,
                modifier = Modifier.size(16.dp),
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (state.text.isEmpty()) {
                    Text(
                        text = placeholder,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.subtle,
                        ),
                    )
                }
                BasicTextField(
                    state = state,
                    modifier = Modifier.fillMaxWidth(),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                )
            }
            if (state.text.isNotEmpty()) {
                IconButton(
                    onClick = { state.clearText() },
                    modifier = Modifier.size(22.dp),
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Close,
                        contentDescription = stringResource(MR.strings.action_cancel),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
