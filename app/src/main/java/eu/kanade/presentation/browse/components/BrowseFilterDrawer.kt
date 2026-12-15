package eu.kanade.presentation.browse.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.Settings
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.subtle

private val FilterDrawerTopShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseFilterDrawer(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    onClickSettings: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = rememberMatteLedgerPalette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = FilterDrawerTopShape,
        containerColor = palette.canvas,
        contentColor = palette.foreground,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.subtle)
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = palette.foreground,
                    ),
                )

                if (!badgeText.isNullOrBlank()) {
                    LedgerBadgePill(
                        text = badgeText,
                        tone = LedgerTone.Emerald,
                    )
                }

                if (onClickSettings != null) {
                    BentoCardActionContainer(
                        onClick = onClickSettings,
                        color = palette.raised,
                        border = BorderStroke(1.dp, palette.hairline),
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Settings,
                            contentDescription = stringResource(MR.strings.label_settings),
                            tint = palette.muted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                BentoCardActionContainer(
                    onClick = onDismissRequest,
                    color = palette.raised,
                    border = BorderStroke(1.dp, palette.hairline),
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Close,
                        contentDescription = stringResource(MR.strings.action_close),
                        tint = palette.muted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = palette.hairline)

            content()
        }
    }
}

fun LazyListScope.browseViewFilterSection(
    chips: List<BentoFilterChip>,
    selectedFilterId: String,
    hasActiveFilter: Boolean,
    onSelectFilter: (BentoFilterChip) -> Unit,
    onResetFilter: () -> Unit,
) {
    item(
        key = "browse-view-filter-header",
        contentType = "section-header",
    ) {
        LedgerSectionHeader(
            title = "Browse view",
            count = null,
            actionLabel = if (hasActiveFilter) stringResource(MR.strings.action_reset) else null,
            actionMuted = false,
            onActionClick = if (hasActiveFilter) onResetFilter else null,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        )
    }

    item(
        key = "browse-view-filter-rail",
        contentType = "browse-view-filter-rail",
    ) {
        BentoFilterRail(
            chips = chips,
            selectedFilterId = selectedFilterId,
            onSelectFilter = onSelectFilter,
            modifier = Modifier.padding(bottom = 12.dp),
        )
    }

    item(
        key = "browse-view-filter-divider",
        contentType = "divider",
    ) {
        val palette = rememberMatteLedgerPalette()
        HorizontalDivider(
            color = palette.hairline,
            modifier = Modifier.padding(bottom = 12.dp),
        )
    }
}
