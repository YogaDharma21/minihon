package eu.kanade.presentation.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.AppBarTitle
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.presentation.components.relativeDateText
import eu.kanade.presentation.history.components.HistoryItem
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.presentation.util.ProvideCascadeScrollDirection
import eu.kanade.presentation.util.cascadeItemMotion
import eu.kanade.presentation.util.rememberIs24HourSystem
import eu.kanade.tachiyomi.ui.history.HistoryViewModel
import kotlinx.datetime.LocalDate
import mihon.app.di.appGraph
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.DeleteSweep
import mihon.icons.materialsymbols.rounded.Settings
import tachiyomi.domain.history.model.HistoryWithRelations
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.presentation.core.util.plus

@Composable
fun HistoryScreen(
    state: HistoryViewModel.State,
    snackbarHostState: SnackbarHostState,
    onSearchQueryChange: (String?) -> Unit,
    onClickCover: (mangaId: Long) -> Unit,
    onClickResume: (mangaId: Long, chapterId: Long) -> Unit,
    onClickFavorite: (mangaId: Long) -> Unit,
    onDialogChange: (HistoryViewModel.Dialog?) -> Unit,
    onClickSettings: (() -> Unit)? = null,
    showTopBar: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    Scaffold(
        topBar = { scrollBehavior ->
            if (showTopBar) {
                SearchToolbar(
                    titleContent = { AppBarTitle(stringResource(MR.strings.history)) },
                    searchQuery = state.searchQuery,
                    onChangeSearchQuery = onSearchQueryChange,
                    actions = {
                        AppBarActions(
                            buildList {
                                if (onClickSettings != null) {
                                    add(
                                        AppBar.Action(
                                            title = stringResource(MR.strings.label_settings),
                                            icon = MaterialSymbols.Rounded.Settings,
                                            onClick = onClickSettings,
                                        ),
                                    )
                                }
                                add(
                                    AppBar.Action(
                                        title = stringResource(MR.strings.pref_clear_history),
                                        icon = MaterialSymbols.Rounded.DeleteSweep,
                                        onClick = {
                                            onDialogChange(HistoryViewModel.Dialog.DeleteAll)
                                        },
                                    ),
                                )
                            },
                        )
                    },
                    scrollBehavior = scrollBehavior,
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        val effectivePadding = contentPadding + innerPadding
        state.list.let {
            if (it == null) {
                LoadingScreen(Modifier.padding(effectivePadding))
            } else if (it.isEmpty()) {
                val msg = if (!state.searchQuery.isNullOrEmpty()) {
                    MR.strings.no_results_found
                } else {
                    MR.strings.information_no_recent_manga
                }
                EmptyScreen(
                    stringRes = msg,
                    modifier = Modifier.padding(effectivePadding),
                )
            } else {
                HistoryScreenContent(
                    history = it,
                    contentPadding = effectivePadding,
                    onClickCover = { history -> onClickCover(history.mangaId) },
                    onClickResume = { history -> onClickResume(history.mangaId, history.chapterId) },
                    onClickDelete = { item -> onDialogChange(HistoryViewModel.Dialog.Delete(item)) },
                    onClickFavorite = { history -> onClickFavorite(history.mangaId) },
                )
            }
        }
    }
}

@Composable
private fun HistoryScreenContent(
    history: List<HistoryUiModel>,
    contentPadding: PaddingValues,
    onClickCover: (HistoryWithRelations) -> Unit,
    onClickResume: (HistoryWithRelations) -> Unit,
    onClickDelete: (HistoryWithRelations) -> Unit,
    onClickFavorite: (HistoryWithRelations) -> Unit,
) {
    val context = LocalContext.current
    val locale = LocalLocale.current
    val is24HourSystem = rememberIs24HourSystem()
    val timeFormat by remember { context.appGraph.uiPreferences.timeFormat }.collectAsState()
    val timeFormatter = remember(timeFormat, locale, is24HourSystem) {
        UiPreferences.timeFormat(timeFormat, locale.platformLocale, is24HourSystem)
    }

    val groups = remember(history) { groupHistoryUiModels(history) }

    ProvideCascadeScrollDirection { cascadeScrollModifier ->
        FastScrollLazyColumn(
            modifier = cascadeScrollModifier,
            contentPadding = contentPadding + PaddingValues(bottom = 96.dp),
        ) {
            groups.forEach { group ->
                val date = group.date
                val items = group.items
                if (date != null) {
                    item(
                        key = "history-header-$date",
                        contentType = "header",
                    ) {
                        HistorySectionHeader(
                            text = relativeDateText(date),
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
                itemsIndexed(
                    items = items,
                    key = { _, item -> "history-row-${item.id}" },
                    contentType = { _, _ -> "row" },
                ) { offset, value ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .cascadeItemMotion(index = group.startIndex + offset)
                            .animateItem(),
                    ) {
                        HistoryItem(
                            history = value,
                            timeFormatter = timeFormatter,
                            onClickCover = { onClickCover(value) },
                            onClickResume = { onClickResume(value) },
                            onClickDelete = { onClickDelete(value) },
                            onClickFavorite = { onClickFavorite(value) },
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
}

@Composable
private fun HistorySectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.subtle,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 6.dp),
    )
}

internal data class HistoryGroup(
    val date: LocalDate?,
    val items: List<HistoryWithRelations>,
    val startIndex: Int,
)

internal fun groupHistoryUiModels(history: List<HistoryUiModel>): List<HistoryGroup> = buildList {
    var currentDate: LocalDate? = null
    val currentItems = mutableListOf<HistoryWithRelations>()
    var nextStartIndex = 0

    fun flushGroup() {
        if (currentItems.isNotEmpty()) {
            val groupItems = currentItems.toList()
            add(HistoryGroup(date = currentDate, items = groupItems, startIndex = nextStartIndex))
            nextStartIndex += groupItems.size
            currentItems.clear()
        }
    }

    for (uiModel in history) {
        when (uiModel) {
            is HistoryUiModel.Header -> {
                flushGroup()
                currentDate = uiModel.date
            }
            is HistoryUiModel.Item -> {
                currentItems.add(uiModel.item)
            }
        }
    }
    flushGroup()
}

sealed interface HistoryUiModel {
    data class Header(val date: LocalDate) : HistoryUiModel
    data class Item(val item: HistoryWithRelations) : HistoryUiModel
}

@PreviewLightDark
@Composable
internal fun HistoryScreenPreviews(
    @PreviewParameter(HistoryviewModelStateProvider::class)
    historyState: HistoryViewModel.State,
) {
    TachiyomiPreviewTheme {
        HistoryScreen(
            state = historyState,
            snackbarHostState = SnackbarHostState(),
            onSearchQueryChange = {},
            onClickCover = {},
            onClickResume = { _, _ -> run {} },
            onDialogChange = {},
            onClickFavorite = {},
        )
    }
}
