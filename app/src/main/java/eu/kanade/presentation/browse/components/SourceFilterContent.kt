package eu.kanade.presentation.browse.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import tachiyomi.core.common.preference.TriState
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.CheckboxItem
import tachiyomi.presentation.core.components.CollapsibleBox
import tachiyomi.presentation.core.components.HeadingItem
import tachiyomi.presentation.core.components.SelectItem
import tachiyomi.presentation.core.components.SortItem
import tachiyomi.presentation.core.components.TextItem
import tachiyomi.presentation.core.components.TriStateItem
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.subtle

@Composable
fun SourceFilterActionRow(
    onReset: () -> Unit,
    onFilter: () -> Unit,
    modifier: Modifier = Modifier,
    onCancel: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(MR.strings.action_reset),
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onReset)
                .padding(vertical = 4.dp),
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.subtle,
            ),
        )

        Spacer(modifier = Modifier.weight(1f))

        if (onCancel != null) {
            Text(
                text = stringResource(MR.strings.action_cancel),
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = onCancel)
                    .padding(vertical = 4.dp),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.subtle,
                ),
            )
            Spacer(modifier = Modifier.width(20.dp))
        }

        Text(
            text = stringResource(MR.strings.action_filter),
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onFilter)
                .padding(vertical = 4.dp),
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                textDecoration = TextDecoration.Underline,
                color = MaterialTheme.colorScheme.onSurface,
            ),
        )
    }
}

@Composable
fun SourceFilterListContent(
    filters: FilterList,
    onReset: () -> Unit,
    onFilter: () -> Unit,
    onUpdate: (FilterList) -> Unit,
    modifier: Modifier = Modifier,
    onCancel: (() -> Unit)? = null,
) {
    // Filter<T>.state is mutated in place, so a local tick forces LazyColumn items to recompose.
    var filterRevision by remember { mutableIntStateOf(0) }
    val updateFilters = {
        filterRevision++
        onUpdate(filters)
    }

    LazyColumn(modifier = modifier) {
        stickyHeader {
            SourceFilterActionRow(
                onReset = {
                    filterRevision++
                    onReset()
                },
                onFilter = onFilter,
                onCancel = onCancel,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.borderHairline)
        }

        items(filters) { filter ->
            SourceFilterItem(
                filter = filter,
                revision = filterRevision,
                onUpdate = updateFilters,
            )
        }
    }
}

@Composable
fun SourceFilterItem(
    filter: Filter<*>,
    revision: Int = 0,
    onUpdate: () -> Unit,
) {
    when (filter) {
        is Filter.Header -> {
            HeadingItem(filter.name)
        }
        is Filter.Separator -> {
            HorizontalDivider(color = MaterialTheme.colorScheme.borderHairline)
        }
        is Filter.CheckBox -> {
            CheckboxItem(
                label = filter.name,
                checked = filter.state,
            ) {
                filter.state = !filter.state
                onUpdate()
            }
        }
        is Filter.TriState -> {
            TriStateItem(
                label = filter.name,
                state = filter.state.toTriStateFilter(),
            ) {
                filter.state = filter.state.toTriStateFilter().next().toTriStateInt()
                onUpdate()
            }
        }
        is Filter.Text -> {
            TextItem(
                label = filter.name,
                value = filter.state,
            ) {
                filter.state = it
                onUpdate()
            }
        }
        is Filter.Select<*> -> {
            SelectItem(
                label = filter.name,
                options = filter.values,
                selectedIndex = filter.state,
            ) {
                filter.state = it
                onUpdate()
            }
        }
        is Filter.Sort -> {
            CollapsibleBox(
                heading = filter.name,
            ) {
                SortFilterContent(
                    filter = filter,
                    revision = revision,
                    onUpdate = onUpdate,
                )
            }
        }
        is Filter.Group<*> -> {
            CollapsibleBox(
                heading = filter.name,
            ) {
                Column {
                    filter.state
                        .filterIsInstance<Filter<*>>()
                        .map { SourceFilterItem(filter = it, revision = revision, onUpdate = onUpdate) }
                }
            }
        }
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
private fun SortFilterContent(
    filter: Filter.Sort,
    revision: Int,
    onUpdate: () -> Unit,
) {
    Column {
        filter.values.forEachIndexed { index, item ->
            val sortAscending = filter.state?.ascending
                ?.takeIf { index == filter.state?.index }
            SortItem(
                label = item,
                sortDescending = if (sortAscending != null) !sortAscending else null,
                onClick = {
                    val ascending = if (index == filter.state?.index) {
                        !filter.state!!.ascending
                    } else {
                        filter.state?.ascending ?: true
                    }
                    filter.state = Filter.Sort.Selection(
                        index = index,
                        ascending = ascending,
                    )
                    onUpdate()
                },
            )
        }
    }
}

private fun Int.toTriStateFilter(): TriState {
    return when (this) {
        Filter.TriState.STATE_IGNORE -> TriState.DISABLED
        Filter.TriState.STATE_INCLUDE -> TriState.ENABLED_IS
        Filter.TriState.STATE_EXCLUDE -> TriState.ENABLED_NOT
        else -> TriState.DISABLED
    }
}

private fun TriState.toTriStateInt(): Int {
    return when (this) {
        TriState.DISABLED -> Filter.TriState.STATE_IGNORE
        TriState.ENABLED_IS -> Filter.TriState.STATE_INCLUDE
        TriState.ENABLED_NOT -> Filter.TriState.STATE_EXCLUDE
    }
}

fun snapshotFilterStates(filters: List<*>): List<Any?> {
    return filters.map { filter ->
        when (filter) {
            is Filter.Group<*> -> snapshotFilterStates(filter.state)
            is Filter<*> -> filter.state
            else -> filter
        }
    }
}

fun restoreFilterStates(filters: List<*>, snapshot: List<Any?>) {
    filters.forEachIndexed { index, filter ->
        if (index >= snapshot.size) return@forEachIndexed
        val saved = snapshot[index]
        if (filter is Filter<*>) {
            when (filter) {
                is Filter.Group<*> -> {
                    if (saved is List<*>) {
                        restoreFilterStates(filter.state, saved)
                    }
                }
                is Filter.Select<*> -> if (saved is Int) filter.state = saved
                is Filter.Text -> if (saved is String) filter.state = saved
                is Filter.CheckBox -> if (saved is Boolean) filter.state = saved
                is Filter.TriState -> if (saved is Int) filter.state = saved
                is Filter.Sort -> if (saved == null || saved is Filter.Sort.Selection) filter.state = saved
                is Filter.Header, is Filter.Separator -> Unit
            }
        }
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

@Stable
class SourceFilterDraftState internal constructor(
    initialShowFilters: Boolean = false,
) {
    var showFilters by mutableStateOf(initialShowFilters)
        internal set
    internal var draftBaseline by mutableStateOf<List<Any?>>(emptyList())

    fun open(filters: FilterList) {
        draftBaseline = snapshotFilterStates(filters)
        showFilters = true
    }

    fun syncBaselineIfNeeded(filters: FilterList) {
        if (showFilters && draftBaseline.isEmpty() && filters.isNotEmpty()) {
            draftBaseline = snapshotFilterStates(filters)
        }
    }

    fun cancel(filters: FilterList, onUpdateFilters: (FilterList) -> Unit) {
        discardFilterDraft(filters, draftBaseline, onUpdateFilters)
        draftBaseline = emptyList()
        showFilters = false
    }

    fun apply(filters: FilterList, onApplyFilters: (FilterList) -> Unit) {
        draftBaseline = emptyList()
        showFilters = false
        onApplyFilters(filters)
    }

    fun dismiss(
        filters: FilterList,
        onUpdateFilters: (FilterList) -> Unit,
        onDismissRequest: () -> Unit,
    ) {
        if (showFilters) {
            cancel(filters, onUpdateFilters)
        }
        onDismissRequest()
    }
}

@Composable
fun rememberSourceFilterDraftState(
    sourceId: Long?,
    filters: FilterList,
): SourceFilterDraftState {
    val state = rememberSaveable(
        sourceId,
        saver = Saver(
            save = { it.showFilters },
            restore = { SourceFilterDraftState(initialShowFilters = it) },
        ),
    ) {
        SourceFilterDraftState()
    }
    LaunchedEffect(state.showFilters, sourceId, filters.isNotEmpty()) {
        state.syncBaselineIfNeeded(filters)
    }
    return state
}
