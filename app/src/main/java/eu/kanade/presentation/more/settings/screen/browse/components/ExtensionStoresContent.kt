package eu.kanade.presentation.more.settings.screen.browse.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.browse.components.BentoCircularActionButton
import eu.kanade.presentation.browse.components.LedgerBadgePill
import eu.kanade.presentation.browse.components.LedgerIconWell
import eu.kanade.presentation.browse.components.LedgerSectionHeader
import eu.kanade.presentation.browse.components.LedgerTone
import eu.kanade.presentation.browse.components.extractSourceHost
import eu.kanade.presentation.browse.components.isHttpWebUrl
import eu.kanade.presentation.browse.components.rememberMatteLedgerPalette
import eu.kanade.presentation.more.settings.screen.browse.StoreBadgeKind
import eu.kanade.presentation.more.settings.screen.browse.formatStoreSigningKey
import eu.kanade.presentation.more.settings.screen.browse.resolveStoreBadge
import mihon.domain.extension.model.ExtensionStore
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Label
import mihon.icons.materialsymbols.rounded.ContentCopy
import mihon.icons.materialsymbols.rounded.Delete
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.simpleicons.Discord
import mihon.icons.simpleicons.SimpleIcons
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.i18n.stringResource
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
    ScrollbarLazyColumn(
        state = lazyListState,
        contentPadding = paddingValues + PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier,
    ) {
        item(
            key = "stores-header",
            contentType = "section-header",
        ) {
            LedgerSectionHeader(
                title = stringResource(MR.strings.extension_stores_configured_header),
                count = repos.size,
                modifier = Modifier.animateItem(),
            )
        }

        items(
            items = repos,
            key = { it.indexUrl },
            contentType = { "store-card" },
        ) { store ->
            ExtensionStoresListItem(
                modifier = Modifier.animateItem(),
                store = store,
                onOpenWebsite = { onOpenWebsite(store) },
                onOpenDiscord = { onOpenDiscord(store) },
                onCopy = { onCopy(store) },
                onDelete = { onClickDelete(store) },
            )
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
    val palette = rememberMatteLedgerPalette()
    val badgeKind = remember(store) { resolveStoreBadge(store) }
    val (badgeText, badgeTone) = when (badgeKind) {
        StoreBadgeKind.Legacy -> stringResource(MR.strings.extension_stores_badge_legacy) to LedgerTone.Amber
        StoreBadgeKind.Unverified -> {
            stringResource(MR.strings.extension_stores_badge_unverified) to LedgerTone.Neutral
        }
        StoreBadgeKind.Verified -> stringResource(MR.strings.extension_stores_badge_verified) to LedgerTone.Emerald
        is StoreBadgeKind.Custom -> badgeKind.label to LedgerTone.Emerald
    }
    val hostSubtitle = remember(store.indexUrl) { extractSourceHost(store.indexUrl) ?: store.indexUrl }
    val formattedKey = remember(store.signingKey) { formatStoreSigningKey(store.signingKey) }
    val showWebsite = remember(store.contact.website) { isHttpWebUrl(store.contact.website) }
    val showDiscord = remember(store.contact.discord) { isHttpWebUrl(store.contact.discord) }
    val deleteDescription = stringResource(MR.strings.action_delete)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.hairline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LedgerIconWell {
                    Icon(
                        imageVector = MaterialSymbols.AutoMirroredRounded.Label,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = palette.foreground,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = store.name,
                            modifier = Modifier.weight(1f, fill = false),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = palette.foreground,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        LedgerBadgePill(
                            text = badgeText,
                            tone = badgeTone,
                        )
                    }
                    Text(
                        text = hostSubtitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = palette.muted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }

                // Expand the 28.dp visual circle to a 40.dp touch target with a single TalkBack node.
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Button,
                            onClick = onDelete,
                        )
                        .semantics {
                            contentDescription = deleteDescription
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    BentoCircularActionButton(
                        icon = MaterialSymbols.Rounded.Delete,
                        contentDescription = deleteDescription,
                        onClick = onDelete,
                        modifier = Modifier.clearAndSetSemantics {},
                        tint = palette.crimson,
                        containerColor = palette.crimsonBg,
                        border = BorderStroke(1.dp, palette.crimsonBorder),
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = palette.surfaceInset,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = store.indexUrl,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = palette.foreground,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                        ),
                    )
                    if (formattedKey != null) {
                        Text(
                            text = formattedKey,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = palette.muted,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.5.sp,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = palette.divider,
            )

            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 36.dp) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (showWebsite) {
                        StoreActionPill(
                            icon = MaterialSymbols.Rounded.Public,
                            label = stringResource(MR.strings.website),
                            onClick = onOpenWebsite,
                        )
                    }
                    if (showDiscord) {
                        StoreActionPill(
                            icon = SimpleIcons.Discord,
                            label = stringResource(MR.strings.extension_stores_discord),
                            onClick = onOpenDiscord,
                        )
                    }
                    StoreActionPill(
                        icon = MaterialSymbols.Rounded.ContentCopy,
                        label = stringResource(MR.strings.extension_stores_copy_url),
                        onClick = onCopy,
                    )
                }
            }
        }
    }
}

@Composable
private fun StoreActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val palette = rememberMatteLedgerPalette()
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = palette.surfaceInset,
        border = BorderStroke(1.dp, palette.hairline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = palette.foreground,
            )
            Text(
                text = label,
                maxLines = 1,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = palette.foreground,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }
    }
}
