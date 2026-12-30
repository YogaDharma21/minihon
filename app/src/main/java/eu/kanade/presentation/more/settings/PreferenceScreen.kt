package eu.kanade.presentation.more.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.more.settings.widget.PreferenceGroupHeader
import kotlinx.coroutines.delay
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import kotlin.time.Duration.Companion.seconds

internal sealed interface PreferenceContainer {
    val items: List<Preference.PreferenceItem<*, *>>

    val dividerCount: Int
        get() = (items.size - 1).coerceAtLeast(0)

    data class Group(
        val title: String,
        override val items: List<Preference.PreferenceItem<*, *>>,
    ) : PreferenceContainer

    data class Stack(
        override val items: List<Preference.PreferenceItem<*, *>>,
    ) : PreferenceContainer
}

internal fun buildPreferenceContainers(items: List<Preference>): List<PreferenceContainer> {
    val containers = mutableListOf<PreferenceContainer>()
    val pendingUngrouped = mutableListOf<Preference.PreferenceItem<*, *>>()

    fun flushUngrouped() {
        if (pendingUngrouped.isNotEmpty()) {
            containers.add(PreferenceContainer.Stack(pendingUngrouped.toList()))
            pendingUngrouped.clear()
        }
    }

    for (preference in items) {
        when (preference) {
            is Preference.PreferenceGroup -> {
                if (!preference.visible) continue
                val visibleItems = preference.preferenceItems.filter { it.visible }
                if (visibleItems.isEmpty()) continue
                flushUngrouped()
                containers.add(
                    PreferenceContainer.Group(
                        title = preference.title,
                        items = visibleItems,
                    ),
                )
            }
            is Preference.PreferenceItem<*, *> -> {
                if (preference.visible) {
                    pendingUngrouped.add(preference)
                }
            }
        }
    }
    flushUngrouped()
    return containers
}

/**
 * Preference Screen composable which contains a list of [Preference] items
 * @param items [Preference] items which should be displayed on the preference screen. An item can be a single [PreferenceItem] or a group ([Preference.PreferenceGroup])
 * @param modifier [Modifier] to be applied to the preferenceScreen layout
 */
@Composable
fun PreferenceScreen(
    items: List<Preference>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val containers = remember(items) { buildPreferenceContainers(items) }
    val state = rememberLazyListState()
    val highlightKey = SearchableSettings.highlightKey
    if (highlightKey != null) {
        LaunchedEffect(Unit) {
            val i = containers.findHighlightedIndex(highlightKey)
            if (i >= 0) {
                delay(0.5.seconds)
                state.animateScrollToItem(i)
            }
            SearchableSettings.highlightKey = null
        }
    }

    ScrollbarLazyColumn(
        modifier = modifier,
        state = state,
        contentPadding = remember(contentPadding) { contentPadding.withSettingsBottomPadding() },
    ) {
        containers.fastForEachIndexed { i, container ->
            when (container) {
                is PreferenceContainer.Group -> {
                    item {
                        PreferenceGroupHeader(
                            title = container.title,
                            highlighted = container.title == highlightKey,
                        )
                    }
                    item {
                        PreferenceCard(
                            items = container.items,
                            highlightKey = highlightKey,
                        )
                    }
                }

                is PreferenceContainer.Stack -> {
                    item {
                        PreferenceCard(
                            items = container.items,
                            highlightKey = highlightKey,
                        )
                    }
                }
            }
            if (i < containers.lastIndex) {
                item {
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun PreferenceCard(
    items: List<Preference.PreferenceItem<*, *>>,
    highlightKey: String?,
) {
    SettingsSectionList(items = items) { item ->
        PreferenceItem(
            item = item,
            highlightKey = highlightKey,
        )
    }
}

internal val SettingsBottomPadding = 16.dp

private data class SettingsBottomPaddingValues(
    private val base: PaddingValues,
) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp =
        base.calculateLeftPadding(layoutDirection)

    override fun calculateTopPadding(): Dp = base.calculateTopPadding()

    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp =
        base.calculateRightPadding(layoutDirection)

    override fun calculateBottomPadding(): Dp = base.calculateBottomPadding() + SettingsBottomPadding
}

internal fun PaddingValues.withSettingsBottomPadding(): PaddingValues =
    SettingsBottomPaddingValues(this)

internal fun List<PreferenceContainer>.findHighlightedIndex(highlightKey: String): Int {
    var index = 0
    forEachIndexed { i, container ->
        when (container) {
            is PreferenceContainer.Group -> {
                if (container.title == highlightKey) return index
                index++
                if (container.items.any { it.title == highlightKey }) return index
                index++
            }
            is PreferenceContainer.Stack -> {
                if (container.items.any { it.title == highlightKey }) return index
                index++
            }
        }
        if (i < lastIndex) {
            index++
        }
    }
    return -1
}
