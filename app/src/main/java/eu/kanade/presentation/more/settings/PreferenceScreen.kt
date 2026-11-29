package eu.kanade.presentation.more.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.more.settings.widget.PreferenceGroupHeader
import kotlinx.coroutines.delay
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.theme.borderHairline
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
    val containers = buildPreferenceContainers(items)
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
        contentPadding = contentPadding,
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
                    if (i < containers.lastIndex) {
                        item {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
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
        }
    }
}

@Composable
private fun PreferenceCard(
    items: List<Preference.PreferenceItem<*, *>>,
    highlightKey: String?,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column {
            items.fastForEachIndexed { index, item ->
                PreferenceItem(
                    item = item,
                    highlightKey = highlightKey,
                )
                if (index < items.lastIndex) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = Color(0x0AFFFFFF),
                    )
                }
            }
        }
    }
}

private fun List<PreferenceContainer>.findHighlightedIndex(highlightKey: String): Int {
    var index = 0
    forEachIndexed { i, container ->
        when (container) {
            is PreferenceContainer.Group -> {
                if (container.title == highlightKey) return index
                index++
                if (container.items.any { it.title == highlightKey }) return index
                index++
                if (i < lastIndex) {
                    index++
                }
            }
            is PreferenceContainer.Stack -> {
                if (container.items.any { it.title == highlightKey }) return index
                index++
            }
        }
    }
    return -1
}
