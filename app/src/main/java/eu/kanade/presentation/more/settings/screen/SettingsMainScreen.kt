package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.ScrollChromeScaffold
import eu.kanade.presentation.more.settings.SettingsHubRow
import eu.kanade.presentation.more.settings.SettingsMainDestination
import eu.kanade.presentation.more.settings.SettingsSectionList
import eu.kanade.presentation.more.settings.findSectionItemIndex
import eu.kanade.presentation.more.settings.partitionSettingsMainSections
import eu.kanade.presentation.more.settings.screen.about.AboutScreen
import eu.kanade.presentation.more.settings.widget.PreferenceGroupHeader
import eu.kanade.presentation.more.settings.widget.PrefsHorizontalPadding
import eu.kanade.presentation.util.LocalBackPress
import eu.kanade.presentation.util.Screen
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Search
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ObserveScrollChromeBoundary
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.surfaceInset
import tachiyomi.presentation.core.theme.tabular
import cafe.adriel.voyager.core.screen.Screen as VoyagerScreen

object SettingsMainScreen : Screen() {

    @Composable
    override fun Content() {
        Content(twoPane = false)
    }

    @Composable
    fun Content(twoPane: Boolean) {
        val navigator = LocalNavigator.currentOrThrow
        val backPress = LocalBackPress.currentOrThrow
        val containerColor = MaterialTheme.colorScheme.surface
        val sections = remember { partitionSettingsMainSections() }

        ScrollChromeScaffold(
            topBar = {
                AppBar(
                    title = stringResource(MR.strings.label_settings),
                    navigateUp = backPress::invoke,
                    actions = {
                        AppBarActions(
                            listOf(
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_search),
                                    icon = MaterialSymbols.Rounded.Search,
                                    onClick = { navigator.navigate(SettingsSearchScreen(), twoPane) },
                                ),
                            ),
                        )
                    },
                )
            },
            containerColor = containerColor,
            content = { contentPadding ->
                val state = rememberLazyListState()
                val currentScreenClass = navigator.items.firstOrNull()?.let { it::class }

                if (twoPane && currentScreenClass != null) {
                    val selectedListIndex = remember(sections, currentScreenClass) {
                        findSectionItemIndex(sections, currentScreenClass)
                    }
                    LaunchedEffect(selectedListIndex) {
                        if (selectedListIndex >= 0) {
                            state.animateScrollToItem(selectedListIndex)
                        }
                    }
                }

                ObserveScrollChromeBoundary(state = state)

                val indicatorColor = MaterialTheme.colorScheme.primary
                val selectedBackground = MaterialTheme.colorScheme.surfaceInset
                val dividerColor = MaterialTheme.colorScheme.borderHairline

                LazyColumn(
                    state = state,
                    contentPadding = contentPadding,
                ) {
                    if (twoPane) {
                        sections.fastForEachIndexed { sectionIndex, group ->
                            item(key = "header_${group.section.name}") {
                                PreferenceGroupHeader(title = stringResource(group.section.titleRes))
                            }
                            itemsIndexed(
                                items = group.items,
                                key = { _, item -> item.name },
                            ) { itemIndex, item ->
                                val selected = item.screen::class == currentScreenClass
                                val itemModifier = Modifier
                                    .then(
                                        if (selected) {
                                            Modifier
                                                .background(selectedBackground)
                                                .drawBehind {
                                                    drawRect(
                                                        color = indicatorColor,
                                                        size = Size(2.dp.toPx(), size.height),
                                                    )
                                                }
                                        } else {
                                            Modifier
                                        },
                                    )
                                SettingsDestinationRow(
                                    destination = item,
                                    modifier = itemModifier,
                                    onClick = { navigator.navigate(item.screen, twoPane = true) },
                                )
                                if (itemIndex < group.items.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = PrefsHorizontalPadding),
                                        thickness = 1.dp,
                                        color = dividerColor,
                                    )
                                }
                            }
                            if (sectionIndex < sections.lastIndex) {
                                item(key = "spacer_${group.section.name}") {
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                            }
                        }
                    } else {
                        sections.fastForEachIndexed { sectionIndex, group ->
                            item(key = "header_${group.section.name}") {
                                PreferenceGroupHeader(title = stringResource(group.section.titleRes))
                            }
                            item(key = "card_${group.section.name}") {
                                SettingsSectionList(items = group.items) { item ->
                                    SettingsDestinationRow(
                                        destination = item,
                                        onClick = { navigator.navigate(item.screen, twoPane = false) },
                                    )
                                }
                            }
                            if (sectionIndex < sections.lastIndex) {
                                item(key = "spacer_${group.section.name}") {
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                            }
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            },
        )
    }

    @Composable
    private fun SettingsDestinationRow(
        destination: SettingsMainDestination,
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
    ) {
        val versionLabel = if (destination == SettingsMainDestination.About) {
            AboutScreen.getVersionName(buildTime = null)
        } else {
            null
        }
        SettingsHubRow(
            modifier = modifier,
            title = stringResource(destination.titleRes),
            trailingContent = if (versionLabel != null) {
                {
                    Text(
                        text = versionLabel,
                        color = MaterialTheme.colorScheme.subtle,
                        style = MaterialTheme.typography.tabular.copy(
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                        ),
                        maxLines = 1,
                    )
                }
            } else {
                null
            },
            onClick = onClick,
        )
    }

    private fun Navigator.navigate(screen: VoyagerScreen, twoPane: Boolean) {
        if (twoPane) replaceAll(screen) else push(screen)
    }
}
