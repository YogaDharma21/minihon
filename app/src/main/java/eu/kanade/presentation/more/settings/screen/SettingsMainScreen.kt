package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.ScrollChromeScaffold
import eu.kanade.presentation.more.settings.MatteGroupedCard
import eu.kanade.presentation.more.settings.SettingsHubRow
import eu.kanade.presentation.more.settings.partitionSettingsMainSections
import eu.kanade.presentation.more.settings.subtitleText
import eu.kanade.presentation.more.settings.widget.PreferenceGroupHeader
import eu.kanade.presentation.util.LocalBackPress
import eu.kanade.presentation.util.Screen
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Search
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ObserveScrollChromeBoundary
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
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
        val containerColor = if (twoPane) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surface
        }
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
                        var index = 0
                        for (section in sections) {
                            index++ // header
                            val matchOffset = section.items.indexOfFirst { it.screen::class == currentScreenClass }
                            if (matchOffset >= 0) {
                                return@remember index + matchOffset
                            }
                            index += section.items.size
                        }
                        -1
                    }
                    LaunchedEffect(selectedListIndex) {
                        if (selectedListIndex >= 0) {
                            state.animateScrollToItem(selectedListIndex)
                        }
                    }
                }

                ObserveScrollChromeBoundary(state = state)

                LazyColumn(
                    state = state,
                    contentPadding = contentPadding,
                ) {
                    if (twoPane) {
                        val railItemShape = RoundedCornerShape(12.dp)
                        sections.fastForEachIndexed { sectionIndex, group ->
                            item(key = "header_${group.section.name}") {
                                PreferenceGroupHeader(title = stringResource(group.section.titleRes))
                            }
                            items(
                                items = group.items,
                                key = { it.name },
                            ) { item ->
                                val selected = item.screen::class == currentScreenClass
                                val itemModifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 2.dp)
                                    .clip(railItemShape)
                                    .then(
                                        if (selected) {
                                            Modifier
                                                .background(
                                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    railItemShape,
                                                )
                                                .border(1.dp, MaterialTheme.colorScheme.borderHairline, railItemShape)
                                        } else {
                                            Modifier
                                        },
                                    )
                                SettingsHubRow(
                                    modifier = itemModifier,
                                    title = stringResource(item.titleRes),
                                    subtitle = item.subtitleText(),
                                    icon = item.icon,
                                    showChevron = false,
                                    onClick = { navigator.navigate(item.screen, twoPane = true) },
                                )
                            }
                            if (sectionIndex < sections.lastIndex) {
                                item(key = "spacer_${group.section.name}") {
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }
                        }
                    } else {
                        sections.fastForEachIndexed { sectionIndex, group ->
                            item(key = "header_${group.section.name}") {
                                PreferenceGroupHeader(title = stringResource(group.section.titleRes))
                            }
                            item(key = "card_${group.section.name}") {
                                MatteGroupedCard(items = group.items) { item ->
                                    SettingsHubRow(
                                        title = stringResource(item.titleRes),
                                        subtitle = item.subtitleText(),
                                        icon = item.icon,
                                        onClick = { navigator.navigate(item.screen, twoPane = false) },
                                    )
                                }
                            }
                            if (sectionIndex < sections.lastIndex) {
                                item(key = "spacer_${group.section.name}") {
                                    Spacer(modifier = Modifier.height(12.dp))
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

    private fun Navigator.navigate(screen: VoyagerScreen, twoPane: Boolean) {
        if (twoPane) replaceAll(screen) else push(screen)
    }
}
