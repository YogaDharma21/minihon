package eu.kanade.tachiyomi.ui.browse.source.browse

import androidx.compose.runtime.Composable
import eu.kanade.presentation.browse.components.SourceFilterListContent
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.tachiyomi.source.model.FilterList

@Composable
fun SourceFilterDialog(
    onDismissRequest: () -> Unit,
    filters: FilterList,
    onReset: () -> Unit,
    onFilter: () -> Unit,
    onUpdate: (FilterList) -> Unit,
) {
    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        SourceFilterListContent(
            filters = filters,
            onReset = onReset,
            onFilter = {
                onFilter()
                onDismissRequest()
            },
            onUpdate = onUpdate,
        )
    }
}
