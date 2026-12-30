package eu.kanade.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.theme.HorizontalSwipeConnection
import eu.kanade.presentation.theme.LocalScrollChromeState
import eu.kanade.presentation.theme.rememberScrollChromeState
import eu.kanade.presentation.theme.topAppBarEnterTransition
import eu.kanade.presentation.theme.topAppBarExitTransition
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.ArrowBack
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.Search
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.LocalScrollChromeActive
import tachiyomi.presentation.core.components.LocalScrollChromeObserver
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.util.clearFocusOnSoftKeyboardHide
import tachiyomi.presentation.core.util.runOnEnterKeyPressed
import tachiyomi.presentation.core.util.showSoftKeyboard

private var cachedTabbedHeaderHeightPx: Int = 0

@Composable
fun TabbedScreen(
    titleRes: StringResource,
    tabs: List<TabContent>,
    state: PagerState = rememberPagerState { tabs.size },
    searchQuery: String? = null,
    onChangeSearchQuery: (String?) -> Unit = {},
    onSwipePastStart: (() -> Unit)? = null,
    onSwipePastEnd: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { contentPadding ->
        var baseHeaderHeightPx by rememberSaveable { mutableIntStateOf(cachedTabbedHeaderHeightPx) }
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val fallbackHeight = statusBarTop + 61.dp
        val headerHeight = if (baseHeaderHeightPx > 0) {
            with(LocalDensity.current) { baseHeaderHeightPx.toDp() }
        } else {
            fallbackHeight
        }
        val parentChromeState = LocalScrollChromeState.current
        val chromeState = parentChromeState ?: rememberScrollChromeState()
        val tab = tabs[state.currentPage]
        val searchEnabled = tab.searchEnabled
        val isSearching = searchEnabled && searchQuery != null
        val isChromePinned by rememberUpdatedState(isSearching || tab.isActionMode)
        val currentIsActive by rememberUpdatedState(LocalScrollChromeActive.current)

        DisposableEffect(chromeState) {
            val unregister = chromeState.registerPin { currentIsActive() && isChromePinned }
            onDispose(unregister)
        }

        // Keyed on page only so fling start/stop doesn't re-show the header mid scroll.
        LaunchedEffect(state.currentPage) {
            if (currentIsActive()) {
                chromeState.reveal()
                chromeState.notifyBoundaryChanged()
            }
        }

        LaunchedEffect(isSearching, tab.isActionMode) {
            if (currentIsActive()) {
                chromeState.reveal()
                chromeState.notifyBoundaryChanged()
            }
        }

        val swipeConnection = remember(onSwipePastStart, onSwipePastEnd, state, tab.isActionMode, isSearching) {
            if (tab.isActionMode || isSearching || (onSwipePastStart == null && onSwipePastEnd == null)) {
                null
            } else {
                HorizontalSwipeConnection(
                    onSwipeLeft = {
                        if (state.currentPage == tabs.size - 1) {
                            onSwipePastEnd?.invoke()
                        }
                    },
                    onSwipeRight = {
                        if (state.currentPage == 0) {
                            onSwipePastStart?.invoke()
                        }
                    },
                )
            }
        }

        CompositionLocalProvider(
            LocalScrollChromeState provides chromeState,
            LocalScrollChromeObserver provides chromeState,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (parentChromeState == null) {
                            Modifier.nestedScroll(chromeState.nestedScrollConnection)
                        } else {
                            Modifier
                        },
                    )
                    .then(
                        if (swipeConnection != null) {
                            Modifier.nestedScroll(swipeConnection)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                HorizontalPager(
                    modifier = Modifier.fillMaxSize(),
                    state = state,
                    userScrollEnabled = !tab.isActionMode,
                    verticalAlignment = Alignment.Top,
                ) { page ->
                    val parentActive = LocalScrollChromeActive.current
                    val isPageActive = remember(state, page, parentActive) {
                        { parentActive() && state.currentPage == page }
                    }
                    CompositionLocalProvider(LocalScrollChromeActive provides isPageActive) {
                        tabs[page].content(
                            PaddingValues(
                                top = headerHeight,
                                bottom = contentPadding.calculateBottomPadding(),
                            ),
                            snackbarHostState,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .zIndex(10f),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    AnimatedVisibility(
                        visible = chromeState.isVisible || isSearching || tab.isActionMode,
                        enter = topAppBarEnterTransition,
                        exit = topAppBarExitTransition,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background)
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .onSizeChanged {
                                    if (it.height > 0) {
                                        baseHeaderHeightPx = it.height
                                        cachedTabbedHeaderHeightPx = it.height
                                    }
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp)
                                    .padding(start = if (tab.isActionMode || isSearching) 4.dp else 20.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (tab.isActionMode) {
                                    IconButton(onClick = { tab.onCancelActionMode?.invoke() }) {
                                        Icon(
                                            imageVector = MaterialSymbols.Rounded.Close,
                                            contentDescription = stringResource(MR.strings.action_cancel),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Text(
                                        text = "${tab.actionModeCounter}",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Normal,
                                            fontSize = 20.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(start = 8.dp),
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        AppBarActions(tab.actionModeActions)
                                    }
                                } else if (isSearching) {
                                    SearchRow(
                                        searchQuery = searchQuery.orEmpty(),
                                        onChangeSearchQuery = onChangeSearchQuery,
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        tabs.forEachIndexed { index, tabItem ->
                                            SegmentedTabButton(
                                                selected = state.currentPage == index,
                                                onClick = {
                                                    if (tab.isActionMode) {
                                                        tab.onCancelActionMode?.invoke()
                                                    }
                                                    scope.launch { state.animateScrollToPage(index) }
                                                },
                                                title = stringResource(tabItem.titleRes),
                                                badgeCount = tabItem.badgeNumber,
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (searchEnabled) {
                                            IconButton(onClick = { onChangeSearchQuery("") }) {
                                                Icon(
                                                    imageVector = MaterialSymbols.Rounded.Search,
                                                    contentDescription = stringResource(MR.strings.action_search),
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        }
                                        AppBarActions(tab.actions)
                                    }
                                }
                            }
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.borderHairline,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchRow(
    searchQuery: String,
    onChangeSearchQuery: (String?) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val searchFieldState = rememberTextFieldState(searchQuery)
    val currentOnChangeSearchQuery by rememberUpdatedState(onChangeSearchQuery)

    LaunchedEffect(searchFieldState) {
        snapshotFlow { searchFieldState.text.toString() }
            .drop(1)
            .collect { currentOnChangeSearchQuery(it) }
    }
    LaunchedEffect(searchQuery) {
        if (searchQuery != searchFieldState.text.toString()) {
            searchFieldState.setTextAndPlaceCursorAtEnd(searchQuery)
        }
    }

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { onChangeSearchQuery(null) }) {
            Icon(
                imageVector = MaterialSymbols.AutoMirroredRounded.ArrowBack,
                contentDescription = stringResource(MR.strings.action_cancel),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }

        BasicTextField(
            state = searchFieldState,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .runOnEnterKeyPressed {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
                .showSoftKeyboard(searchQuery.isEmpty())
                .clearFocusOnSoftKeyboardHide(),
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = {
                focusManager.clearFocus()
                keyboardController?.hide()
            },
            lineLimits = TextFieldLineLimits.SingleLine,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorator = { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (searchFieldState.text.isEmpty()) {
                        Text(
                            text = stringResource(MR.strings.action_search_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        )
                    }
                    innerTextField()
                }
            },
        )

        if (searchFieldState.text.isNotEmpty()) {
            IconButton(onClick = { searchFieldState.clearText() }) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Close,
                    contentDescription = stringResource(MR.strings.action_reset),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        } else {
            Spacer(modifier = Modifier.width(12.dp))
        }
    }
}

@Composable
fun SegmentedTabButton(
    selected: Boolean,
    onClick: () -> Unit,
    title: String,
    badgeCount: Int? = null,
    modifier: Modifier = Modifier,
) {
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.subtle
    }
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .width(IntrinsicSize.Max)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                color = contentColor,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (badgeCount != null && badgeCount > 0) {
                Text(
                    text = "$badgeCount",
                    color = MaterialTheme.colorScheme.subtle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent),
        )
    }
}

data class TabContent(
    val titleRes: StringResource,
    val badgeNumber: Int? = null,
    val searchEnabled: Boolean = false,
    val actions: List<AppBar.AppBarAction> = listOf(),
    val isActionMode: Boolean = false,
    val actionModeCounter: Int = 0,
    val onCancelActionMode: (() -> Unit)? = null,
    val actionModeActions: List<AppBar.AppBarAction> = listOf(),
    val content: @Composable (contentPadding: PaddingValues, snackbarHostState: SnackbarHostState) -> Unit,
)
