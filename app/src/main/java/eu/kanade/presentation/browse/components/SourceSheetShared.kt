package eu.kanade.presentation.browse.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.components.DropdownMenu
import eu.kanade.presentation.components.DropdownMenuItem
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.online.HttpSource
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Help
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.FilterList
import mihon.icons.materialsymbols.rounded.MoreVert
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.Search
import mihon.icons.materialsymbols.rounded.Settings
import tachiyomi.domain.source.model.StubSource
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.surfaceInset
import tachiyomi.source.local.LocalSource
import java.util.Locale
import tachiyomi.domain.source.model.Source as DomainSource

private val SheetTopShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
private val ActiveFilterTriggerFillColor = Color(0xFFF2F1EC)
private val ActiveFilterTriggerIconColor = Color(0xFF0A0A0B)

internal val SourceDrawerGridContentPadding = PaddingValues(
    start = 16.dp,
    top = 14.dp,
    end = 16.dp,
    bottom = 24.dp,
)
internal val SourceDrawerGridSpacing = 10.dp
internal val SourceDrawerGridAdaptiveMinSize = 128.dp

data class SourceSheetOverflowOptions(
    val showWebView: Boolean = false,
    val showSettings: Boolean = false,
    val showLocalSourceHelp: Boolean = false,
    val showHelp: Boolean = false,
) {
    val hasAny: Boolean
        get() = showWebView || showSettings || showLocalSourceHelp || showHelp
}

fun resolveSourceSheetOverflowOptions(
    source: Source?,
    hasWebViewAction: Boolean,
    hasSettingsAction: Boolean,
    hasLocalSourceHelpAction: Boolean,
    hasHelpAction: Boolean,
): SourceSheetOverflowOptions {
    if (source == null) return SourceSheetOverflowOptions()
    return SourceSheetOverflowOptions(
        showWebView = source is HttpSource && hasWebViewAction,
        showSettings = source is ConfigurableSource && hasSettingsAction,
        showLocalSourceHelp = source is LocalSource && hasLocalSourceHelpAction,
        showHelp = hasHelpAction,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourceDrawerShell(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    shouldDismissOnBackPress: Boolean = true,
    properties: ModalBottomSheetProperties = ModalBottomSheetProperties(
        shouldDismissOnBackPress = shouldDismissOnBackPress,
    ),
    content: @Composable BoxScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = SheetTopShape,
        containerColor = BentoCardDefaults.SurfaceColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.subtle)
        },
        properties = properties,
    ) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .fillMaxHeight(0.90f),
            content = content,
        )
    }
}

@Composable
fun SourceSheetHeader(
    source: Source?,
    statusText: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    displayTitle: String = source?.name.orEmpty(),
    onWebViewClick: (() -> Unit)? = null,
    onSettingsClick: (() -> Unit)? = null,
    onLocalSourceHelpClick: (() -> Unit)? = null,
    onHelpClick: (() -> Unit)? = null,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val overflowOptions = resolveSourceSheetOverflowOptions(
        source = source,
        hasWebViewAction = onWebViewClick != null,
        hasSettingsAction = onSettingsClick != null,
        hasLocalSourceHelpAction = onLocalSourceHelpClick != null,
        hasHelpAction = onHelpClick != null,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (source != null) {
            SourceIcon(
                source = source.toDomainSource(),
                modifier = Modifier
                    .size(BentoCardDefaults.IconSize)
                    .clip(BentoCardDefaults.IconShape),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = displayTitle,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                )
                val lang = source?.lang.orEmpty()
                if (lang.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceInset,
                    ) {
                        Text(
                            text = lang.uppercase(Locale.ROOT),
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }

            Text(
                text = statusText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFeatureSettings = "tnum",
                ),
            )
        }

        if (overflowOptions.hasAny) {
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.MoreVert,
                        contentDescription = stringResource(MR.strings.label_more),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    offset = DpOffset(0.dp, 4.dp),
                    containerColor = BentoCardDefaults.IconWellColor,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
                ) {
                    if (overflowOptions.showWebView) {
                        DropdownMenuItem(
                            text = { Text(stringResource(MR.strings.action_open_in_web_view)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = MaterialSymbols.Rounded.Public,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onWebViewClick?.invoke()
                            },
                        )
                    }
                    if (overflowOptions.showSettings) {
                        DropdownMenuItem(
                            text = { Text(stringResource(MR.strings.action_settings)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = MaterialSymbols.Rounded.Settings,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onSettingsClick?.invoke()
                            },
                        )
                    }
                    if (overflowOptions.showLocalSourceHelp) {
                        DropdownMenuItem(
                            text = { Text(stringResource(MR.strings.local_source_help_guide)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = MaterialSymbols.AutoMirroredRounded.Help,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onLocalSourceHelpClick?.invoke()
                            },
                        )
                    }
                    if (overflowOptions.showHelp) {
                        DropdownMenuItem(
                            text = { Text(stringResource(MR.strings.label_help)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = MaterialSymbols.AutoMirroredRounded.Help,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onHelpClick?.invoke()
                            },
                        )
                    }
                }
            }
        }

        BentoCardActionContainer(
            onClick = onDismissRequest,
            color = BentoCardDefaults.IconWellColor,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Close,
                contentDescription = stringResource(MR.strings.action_close),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
fun SourceSheetSearchPill(
    state: TextFieldState,
    placeholder: String,
    showFilterButton: Boolean,
    hasActiveFilters: Boolean,
    onOpenFilter: () -> Unit,
    modifier: Modifier = Modifier,
    showClearButton: Boolean = state.text.isNotEmpty(),
    onClear: () -> Unit = { state.clearText() },
    onSearch: ((String) -> Unit)? = null,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    Surface(
        modifier = modifier.heightIn(min = 42.dp),
        shape = BentoCardDefaults.PillShape,
        color = BentoCardDefaults.IconWellColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.subtle,
                modifier = Modifier.size(16.dp),
            )

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (state.text.isEmpty()) {
                    Text(
                        text = placeholder,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.subtle,
                        ),
                    )
                }
                BasicTextField(
                    state = state,
                    modifier = Modifier.fillMaxWidth(),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = {
                        onSearch?.invoke(state.text.toString().trim())
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    },
                )
            }

            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                if (showClearButton) {
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.size(26.dp),
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Close,
                            contentDescription = stringResource(MR.strings.action_cancel),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                if (showFilterButton) {
                    val filterSurfaceColor = if (hasActiveFilters) {
                        ActiveFilterTriggerFillColor
                    } else {
                        Color.Transparent
                    }
                    val filterTint = if (hasActiveFilters) {
                        ActiveFilterTriggerIconColor
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        onClick = onOpenFilter,
                        shape = CircleShape,
                        color = filterSurfaceColor,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = MaterialSymbols.Rounded.FilterList,
                                contentDescription = stringResource(MR.strings.action_filter),
                                tint = filterTint,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun Source.toDomainSource(): DomainSource = DomainSource(
    id = id,
    lang = lang,
    name = name,
    supportsLatest = supportsLatest,
    isStub = this is StubSource,
)
