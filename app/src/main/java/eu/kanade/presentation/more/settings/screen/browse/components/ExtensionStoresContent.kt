package eu.kanade.presentation.more.settings.screen.browse.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.browse.components.isHttpWebUrl
import eu.kanade.presentation.more.settings.screen.browse.StoreBadgeKind
import eu.kanade.presentation.more.settings.screen.browse.formatStoreSigningKey
import eu.kanade.presentation.more.settings.screen.browse.resolveStoreBadge
import eu.kanade.presentation.more.settings.widget.PrefsHorizontalPadding
import mihon.domain.extension.model.ExtensionStore
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.tabular
import tachiyomi.presentation.core.util.plus

@Composable
fun ExtensionStoresContent(
    repos: List<ExtensionStore>,
    paddingValues: PaddingValues,
    onCopy: (ExtensionStore) -> Unit,
    onOpenWebsite: (ExtensionStore) -> Unit,
    onOpenDiscord: (ExtensionStore) -> Unit,
    onClickDelete: (ExtensionStore) -> Unit,
    modifier: Modifier = Modifier,
    lazyListState: LazyListState = rememberLazyListState(),
) {
    val colorScheme = MaterialTheme.colorScheme
    ScrollbarLazyColumn(
        state = lazyListState,
        contentPadding = paddingValues + PaddingValues(bottom = 24.dp),
        modifier = modifier,
    ) {
        item(
            key = "stores-header",
            contentType = "section-header",
        ) {
            Row(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .padding(horizontal = PrefsHorizontalPadding, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(MR.strings.extension_stores_configured_header),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = colorScheme.subtle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.01.sp,
                    ),
                )
                Text(
                    text = repos.size.toString(),
                    style = MaterialTheme.typography.tabular.copy(
                        color = colorScheme.subtle,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                    ),
                )
            }
        }

        itemsIndexed(
            items = repos,
            key = { _, store -> store.indexUrl },
            contentType = { _, _ -> "store-row" },
        ) { index, store ->
            ExtensionStoresListItem(
                modifier = Modifier.animateItem(),
                store = store,
                onOpenWebsite = { onOpenWebsite(store) },
                onOpenDiscord = { onOpenDiscord(store) },
                onCopy = { onCopy(store) },
                onDelete = { onClickDelete(store) },
            )
            if (index < repos.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = PrefsHorizontalPadding),
                    thickness = 1.dp,
                    color = colorScheme.borderHairline,
                )
            }
        }
    }
}

@Composable
private fun ExtensionStoresListItem(
    store: ExtensionStore,
    onOpenWebsite: () -> Unit,
    onOpenDiscord: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val badgeKind = remember(store) { resolveStoreBadge(store) }
    val (badgeText, badgeColor) = when (badgeKind) {
        StoreBadgeKind.Legacy -> stringResource(MR.strings.extension_stores_badge_legacy) to colorScheme.amber
        StoreBadgeKind.Unverified -> {
            stringResource(MR.strings.extension_stores_badge_unverified) to colorScheme.subtle
        }
        StoreBadgeKind.Verified -> stringResource(MR.strings.extension_stores_badge_verified) to colorScheme.emerald
        is StoreBadgeKind.Custom -> badgeKind.label to colorScheme.emerald
    }
    val formattedKey = remember(store.signingKey) { formatStoreSigningKey(store.signingKey) }
    val showWebsite = remember(store.contact.website) { isHttpWebUrl(store.contact.website) }
    val showDiscord = remember(store.contact.discord) { isHttpWebUrl(store.contact.discord) }
    val deleteDescription = stringResource(MR.strings.action_delete)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PrefsHorizontalPadding, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = store.name,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .alignByBaseline(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = colorScheme.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                )
                Text(
                    text = badgeText,
                    modifier = Modifier.alignByBaseline(),
                    maxLines = 1,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = badgeColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                )
            }

            Text(
                text = stringResource(MR.strings.action_remove),
                modifier = Modifier
                    .heightIn(min = 32.dp)
                    .clickable(
                        role = Role.Button,
                        onClick = onDelete,
                    )
                    .semantics {
                        contentDescription = deleteDescription
                    }
                    .padding(vertical = 6.dp),
                maxLines = 1,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colorScheme.crimson,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                ),
            )
        }

        Text(
            text = store.indexUrl,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall.copy(
                color = colorScheme.subtle,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
            ),
        )

        if (formattedKey != null) {
            Text(
                text = formattedKey,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.tabular.copy(
                    color = colorScheme.subtle,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                ),
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (showWebsite) {
                StoreTextAction(
                    label = stringResource(MR.strings.website),
                    onClick = onOpenWebsite,
                )
            }
            if (showDiscord) {
                StoreTextAction(
                    label = stringResource(MR.strings.extension_stores_discord),
                    onClick = onOpenDiscord,
                )
            }
            StoreTextAction(
                label = stringResource(MR.strings.extension_stores_copy_url),
                onClick = onCopy,
            )
        }
    }
}

@Composable
private fun StoreTextAction(
    label: String,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        maxLines = 1,
        style = MaterialTheme.typography.bodySmall.copy(
            color = MaterialTheme.colorScheme.subtle,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
        ),
    )
}
