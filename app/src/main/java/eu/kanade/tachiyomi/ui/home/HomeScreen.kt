package eu.kanade.tachiyomi.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.TabNavigator
import eu.kanade.presentation.theme.LocalScrollChromeState
import eu.kanade.presentation.theme.bottomAppBarEnterTransition
import eu.kanade.presentation.theme.bottomAppBarExitTransition
import eu.kanade.presentation.theme.rememberScrollChromeState
import eu.kanade.presentation.util.Screen
import eu.kanade.presentation.util.rememberAnimatedVectorPainter
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.activity.ActivityTab
import eu.kanade.tachiyomi.ui.browse.BrowseTab
import eu.kanade.tachiyomi.ui.download.DownloadQueueScreen
import eu.kanade.tachiyomi.ui.library.LibraryTab
import eu.kanade.tachiyomi.ui.manga.MangaScreen
import eu.kanade.tachiyomi.ui.more.MoreTab
import eu.kanade.tachiyomi.ui.updates.UpdatesTab
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.LocalScrollChromeActive
import tachiyomi.presentation.core.components.LocalScrollChromeObserver
import tachiyomi.presentation.core.components.material.LocalFloatingDockBottomPadding
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.util.collectAsState

object HomeScreen : Screen() {

    enum class TabTransitionDirection { Forward, Backward }

    private val librarySearchEvent = Channel<String>()
    private val openTabEvent = Channel<Tab>()
    private val showBottomNavEvent = Channel<Boolean>()

    @Suppress("ConstPropertyName")
    private const val TabNavigatorKey = "HomeTabs"

    private val BottomBarHeight = 58.dp

    internal val TABS = listOf(
        LibraryTab,
        ActivityTab,
        BrowseTab,
        MoreTab,
    )

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        TabNavigator(
            tab = LibraryTab,
            key = TabNavigatorKey,
        ) { tabNavigator ->
            var transitionDirection by remember { mutableStateOf(TabTransitionDirection.Forward) }
            val scrollChromeState = rememberScrollChromeState()
            var isBottomNavSuppressed by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                showBottomNavEvent.receiveAsFlow().collectLatest { show ->
                    isBottomNavSuppressed = !show
                    if (show) {
                        scrollChromeState.reveal()
                    }
                }
            }
            LaunchedEffect(tabNavigator.current) {
                isBottomNavSuppressed = false
                scrollChromeState.reveal()
            }

            val context = LocalContext.current
            val graph = remember { context.appGraph }
            val showNavLabels by graph.uiPreferences.showNavLabels.collectAsState()

            val updatesBadgeCount by remember(graph) {
                combine(
                    graph.libraryPreferences.newShowUpdatesCount.changes(),
                    graph.libraryPreferences.newUpdatesCount.changes(),
                ) { show, count ->
                    if (show) count else 0
                }
            }.collectAsState(initial = 0)
            val extensionBadgeCount by remember(graph) {
                graph.sourcePreferences.extensionUpdatesCount.changes()
            }.collectAsState(initial = 0)

            val libraryImage = AnimatedImageVector.animatedVectorResource(R.drawable.animated_library)
            val activityImage = AnimatedImageVector.animatedVectorResource(R.drawable.animated_updates)
            val browseEnter = AnimatedImageVector.animatedVectorResource(R.drawable.animated_browse_enter)
            val browseExit = AnimatedImageVector.animatedVectorResource(R.drawable.animated_browse_exit)
            val moreEnter = AnimatedImageVector.animatedVectorResource(R.drawable.animated_more_enter)
            val moreExit = AnimatedImageVector.animatedVectorResource(R.drawable.animated_more_exit)

            val libraryTitle = stringResource(MR.strings.label_library)
            val activityTitle = stringResource(MR.strings.label_activity)
            val browseTitle = stringResource(MR.strings.browse)
            val settingsTitle = stringResource(MR.strings.label_settings)

            CompositionLocalProvider(
                LocalNavigator provides navigator,
                LocalFloatingDockBottomPadding provides BottomBarHeight,
                LocalScrollChromeState provides scrollChromeState,
                LocalScrollChromeObserver provides scrollChromeState,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollChromeState.nestedScrollConnection),
                ) {
                    AnimatedContent(
                        targetState = tabNavigator.current,
                        transitionSpec = {
                            val duration = 700
                            val tabEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
                            val slideSpec = tween<IntOffset>(durationMillis = duration, easing = tabEasing)
                            val fadeSpec = tween<Float>(durationMillis = 450, easing = tabEasing)
                            if (transitionDirection == TabTransitionDirection.Forward) {
                                (slideInHorizontally(slideSpec) { it } + fadeIn(fadeSpec)) togetherWith
                                    (slideOutHorizontally(slideSpec) { -it } + fadeOut(fadeSpec))
                            } else {
                                (slideInHorizontally(slideSpec) { -it } + fadeIn(fadeSpec)) togetherWith
                                    (slideOutHorizontally(slideSpec) { it } + fadeOut(fadeSpec))
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        label = "tabContent",
                    ) {
                        val isTabActive = remember(tabNavigator, it) {
                            { tabNavigator.current::class == it::class }
                        }
                        CompositionLocalProvider(
                            LocalScrollChromeActive provides isTabActive,
                        ) {
                            tabNavigator.saveableState(key = it.key, it) {
                                it.Content()
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = scrollChromeState.isVisible && !isBottomNavSuppressed,
                        enter = bottomAppBarEnterTransition,
                        exit = bottomAppBarExitTransition,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    ) {
                        Surface(
                            shape = RectangleShape,
                            color = MaterialTheme.colorScheme.background,
                            shadowElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = MaterialTheme.colorScheme.borderHairline,
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .height(BottomBarHeight),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TABS.fastForEach { tab ->
                                        val isSelected = tabNavigator.current::class == tab::class
                                        val badgeCount = when (tab) {
                                            is ActivityTab -> updatesBadgeCount
                                            is UpdatesTab -> updatesBadgeCount
                                            is BrowseTab -> extensionBadgeCount
                                            else -> 0
                                        }
                                        val (title, painter) = when (tab) {
                                            is LibraryTab ->
                                                libraryTitle to
                                                    rememberAnimatedVectorPainter(libraryImage, isSelected)
                                            is ActivityTab ->
                                                activityTitle to
                                                    rememberAnimatedVectorPainter(activityImage, isSelected)
                                            is BrowseTab ->
                                                browseTitle to
                                                    rememberAnimatedVectorPainter(browseEnter, browseExit, isSelected)
                                            is MoreTab ->
                                                settingsTitle to
                                                    rememberAnimatedVectorPainter(moreEnter, moreExit, isSelected)
                                            else -> tab.options.title to tab.options.icon!!
                                        }
                                        BottomNavItem(
                                            title = title,
                                            painter = painter,
                                            tab = tab,
                                            badgeCount = badgeCount,
                                            isSelected = isSelected,
                                            showLabel = showNavLabels,
                                            onClick = {
                                                if (!isSelected) {
                                                    val currentIdx = TABS.indexOfFirst {
                                                        it::class == tabNavigator.current::class
                                                    }
                                                    val targetIdx = TABS.indexOfFirst {
                                                        it::class == tab::class
                                                    }
                                                    transitionDirection = if (targetIdx >= currentIdx) {
                                                        TabTransitionDirection.Forward
                                                    } else {
                                                        TabTransitionDirection.Backward
                                                    }
                                                    tabNavigator.current = tab
                                                } else {
                                                    scope.launch { tab.onReselect(navigator) }
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val goToLibraryTab = {
                transitionDirection = TabTransitionDirection.Backward
                tabNavigator.current = LibraryTab
            }

            BackHandler(
                enabled = navigator.lastItem == this && tabNavigator.current != LibraryTab,
                onBack = goToLibraryTab,
            )

            LaunchedEffect(Unit) {
                launch {
                    librarySearchEvent.receiveAsFlow().collectLatest {
                        goToLibraryTab()
                        LibraryTab.search(it)
                    }
                }
                launch {
                    openTabEvent.receiveAsFlow().collectLatest {
                        when (it) {
                            is Tab.Library -> {
                                transitionDirection = if (it.fromBrowse) {
                                    TabTransitionDirection.Forward
                                } else {
                                    TabTransitionDirection.Backward
                                }
                                tabNavigator.current = LibraryTab
                                if (it.mangaIdToOpen != null) {
                                    navigator.push(MangaScreen(it.mangaIdToOpen))
                                }
                            }
                            Tab.Updates -> {
                                transitionDirection = TabTransitionDirection.Forward
                                tabNavigator.current = ActivityTab
                                ActivityTab.showUpdates()
                            }
                            Tab.History -> {
                                transitionDirection = TabTransitionDirection.Backward
                                tabNavigator.current = ActivityTab
                                ActivityTab.showHistory()
                            }
                            is Tab.Browse -> {
                                transitionDirection = if (it.toExtensions && tabNavigator.current == LibraryTab) {
                                    TabTransitionDirection.Backward
                                } else {
                                    TabTransitionDirection.Forward
                                }
                                if (it.toExtensions) {
                                    BrowseTab.showExtension()
                                } else {
                                    BrowseTab.showSources()
                                }
                                tabNavigator.current = BrowseTab
                            }
                            is Tab.More -> {
                                if (it.toDownloads) {
                                    navigator.push(DownloadQueueScreen)
                                } else {
                                    transitionDirection = TabTransitionDirection.Forward
                                    tabNavigator.current = MoreTab
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    internal fun formatDockBadgeCount(count: Int): String? = when {
        count <= 0 -> null
        count >= 100 -> "99+"
        else -> count.toString()
    }

    @Composable
    private fun BottomNavItem(
        title: String,
        painter: Painter,
        tab: eu.kanade.presentation.util.Tab,
        badgeCount: Int,
        isSelected: Boolean,
        showLabel: Boolean,
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
    ) {
        val contentColor = if (isSelected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.subtle
        }
        val interactionSource = remember { MutableInteractionSource() }

        Column(
            modifier = modifier
                .fillMaxHeight()
                .semantics { selected = isSelected }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Tab,
                    onClick = onClick,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painter,
                    contentDescription = title,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp),
                )
                val badge = tabBadge(tab, badgeCount)
                if (badge != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 10.dp, y = (-6).dp),
                    ) {
                        badge()
                    }
                }
            }
            if (showLabel) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    color = contentColor,
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    @Composable
    private fun tabBadge(tab: eu.kanade.presentation.util.Tab, count: Int): (@Composable () -> Unit)? {
        val badgeText = formatDockBadgeCount(count) ?: return null
        return {
            Badge {
                val desc = when (tab) {
                    is ActivityTab -> pluralStringResource(
                        MR.plurals.notification_chapters_generic,
                        count = count,
                        count,
                    )

                    is UpdatesTab -> pluralStringResource(
                        MR.plurals.notification_chapters_generic,
                        count = count,
                        count,
                    )

                    is BrowseTab -> pluralStringResource(
                        MR.plurals.update_check_notification_ext_updates,
                        count = count,
                        count,
                    )

                    else -> null
                }
                Text(
                    text = badgeText,
                    maxLines = 1,
                    softWrap = false,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.semantics {
                        if (desc != null) contentDescription = desc
                    },
                )
            }
        }
    }

    suspend fun search(query: String) {
        librarySearchEvent.send(query)
    }

    suspend fun openTab(tab: Tab) {
        openTabEvent.send(tab)
    }

    suspend fun showBottomNav(show: Boolean) {
        showBottomNavEvent.send(show)
    }

    sealed interface Tab {
        data class Library(val mangaIdToOpen: Long? = null, val fromBrowse: Boolean = false) : Tab
        data object Updates : Tab
        data object History : Tab
        data class Browse(val toExtensions: Boolean = false) : Tab
        data class More(val toDownloads: Boolean = false) : Tab
    }
}
