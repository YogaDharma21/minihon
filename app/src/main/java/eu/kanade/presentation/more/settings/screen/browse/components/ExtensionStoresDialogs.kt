package eu.kanade.presentation.more.settings.screen.browse.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.browse.components.BentoSheetButton
import eu.kanade.presentation.browse.components.MatteLedgerPalette
import eu.kanade.presentation.browse.components.resolveMatteLedgerPalette
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.more.settings.screen.browse.StoreUrlValidation
import eu.kanade.presentation.more.settings.screen.browse.validateStoreUrlInput
import eu.kanade.presentation.theme.colorscheme.MinimalistDarkColorScheme
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
private fun rememberSheetPalette(): MatteLedgerPalette {
    // AdaptiveSheetImpl always renders on #121316 regardless of app theme.
    return remember { resolveMatteLedgerPalette(MinimalistDarkColorScheme.getColorScheme()) }
}

@Composable
fun ExtensionStoreCreateDialog(
    onDismissRequest: () -> Unit,
    onCreate: (String) -> Unit,
    storeIndexUrls: Set<String>,
    processing: Boolean,
    errorMessage: String?,
) {
    val sheetPalette = rememberSheetPalette()
    val state = rememberTextFieldState()
    val validation by remember(storeIndexUrls) {
        derivedStateOf {
            validateStoreUrlInput(state.text.toString(), storeIndexUrls)
        }
    }
    val isDuplicate = validation == StoreUrlValidation.AlreadyExists
    val isError = !processing && (isDuplicate || errorMessage != null)
    val canSubmit = !processing && validation == StoreUrlValidation.Valid
    val focusRequester = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }

    val submit = {
        if (canSubmit) {
            onCreate(state.text.toString().trim())
        }
    }

    AdaptiveSheet(
        onDismissRequest = onDismissRequest,
        enableImplicitDismiss = !processing,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(MR.strings.extensionStoresScreen_addStore_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = sheetPalette.foreground,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.3).sp,
                    ),
                )
                Text(
                    text = stringResource(MR.strings.extension_stores_add_desc),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = sheetPalette.muted,
                        fontSize = 13.sp,
                    ),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val borderColor = when {
                    isError -> sheetPalette.crimsonBorder
                    isFocused -> sheetPalette.subtle
                    else -> sheetPalette.hairline
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = sheetPalette.surfaceInset,
                    border = BorderStroke(1.dp, borderColor),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (state.text.isEmpty()) {
                            Text(
                                text = stringResource(MR.strings.extensionStoresScreen_addStoreInput_inputLabel),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = sheetPalette.subtle,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                ),
                            )
                        }
                        BasicTextField(
                            state = state,
                            enabled = !processing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .onFocusChanged { isFocused = it.isFocused },
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                color = sheetPalette.foreground,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                            ),
                            cursorBrush = SolidColor(sheetPalette.foreground),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Done,
                            ),
                            onKeyboardAction = { submit() },
                            lineLimits = TextFieldLineLimits.SingleLine,
                        )
                    }
                }

                val helperText = when {
                    processing -> stringResource(MR.strings.extensionStoresScreen_addStore_processing)
                    isDuplicate -> stringResource(MR.strings.extensionStoresScreen_addStore_alreadyExists)
                    errorMessage != null -> errorMessage
                    validation == StoreUrlValidation.Blank -> stringResource(MR.strings.information_required_plain)
                    else -> stringResource(MR.strings.extension_stores_valid_url)
                }
                Text(
                    text = helperText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isError) sheetPalette.crimson else sheetPalette.muted,
                        fontSize = 11.5.sp,
                    ),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BentoSheetButton(
                    text = stringResource(MR.strings.action_cancel),
                    onClick = onDismissRequest,
                    containerColor = sheetPalette.raised,
                    contentColor = sheetPalette.foreground,
                    border = BorderStroke(1.dp, sheetPalette.hairline),
                    modifier = Modifier.weight(1f),
                )
                BentoSheetButton(
                    text = stringResource(
                        resource = if (processing) {
                            MR.strings.extensionStoresScreen_addStore_processing
                        } else {
                            MR.strings.action_add
                        },
                    ),
                    onClick = submit,
                    containerColor = sheetPalette.primary.copy(alpha = if (canSubmit) 1f else 0.4f),
                    contentColor = sheetPalette.onPrimary.copy(alpha = if (canSubmit) 1f else 0.7f),
                    modifier = Modifier
                        .weight(1f)
                        .semantics {
                            if (!canSubmit) disabled()
                        },
                )
            }
        }
    }

    LaunchedEffect(focusRequester) {
        focusRequester.requestFocus()
    }
}

@Composable
fun ExtensionStoreDeleteDialog(
    onDismissRequest: () -> Unit,
    onDelete: () -> Unit,
    storeName: String,
    storeIndexUrl: String,
) {
    val sheetPalette = rememberSheetPalette()

    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(MR.strings.extensionStoresScreen_deleteStore_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = sheetPalette.foreground,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.3).sp,
                    ),
                )
                Text(
                    text = stringResource(
                        MR.strings.extensionStoresScreen_deleteStore_body,
                        storeName,
                        storeIndexUrl,
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = sheetPalette.muted,
                        fontSize = 13.sp,
                    ),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BentoSheetButton(
                    text = stringResource(MR.strings.action_cancel),
                    onClick = onDismissRequest,
                    containerColor = sheetPalette.raised,
                    contentColor = sheetPalette.foreground,
                    border = BorderStroke(1.dp, sheetPalette.hairline),
                    modifier = Modifier.weight(1f),
                )
                BentoSheetButton(
                    text = stringResource(MR.strings.action_remove),
                    onClick = {
                        onDelete()
                        onDismissRequest()
                    },
                    containerColor = sheetPalette.crimsonBg,
                    contentColor = sheetPalette.crimson,
                    border = BorderStroke(1.dp, sheetPalette.crimsonBorder),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun ExtensionStoreConfirmDialog(
    onDismissRequest: () -> Unit,
    onCreate: () -> Unit,
    storeIndexUrl: String,
    storeAlreadyExists: Boolean,
    processing: Boolean,
    errorMessage: String?,
) {
    val sheetPalette = rememberSheetPalette()
    val trimmedUrl = remember(storeIndexUrl) { storeIndexUrl.trim() }
    val isBlank = trimmedUrl.isEmpty()
    val isError = !processing && (storeAlreadyExists || errorMessage != null)
    val canSubmit = !processing && !storeAlreadyExists && !isBlank

    AdaptiveSheet(
        onDismissRequest = onDismissRequest,
        enableImplicitDismiss = !processing,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(MR.strings.extensionStoresScreen_addStore_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = sheetPalette.foreground,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.3).sp,
                    ),
                )
                Text(
                    text = stringResource(MR.strings.extensionStoresScreen_addStoreDeeplink_bodyText),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = sheetPalette.muted,
                        fontSize = 13.sp,
                    ),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = sheetPalette.surfaceInset,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isError) sheetPalette.crimsonBorder else sheetPalette.hairline,
                    ),
                ) {
                    Text(
                        text = trimmedUrl.ifEmpty { storeIndexUrl },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = sheetPalette.foreground,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                        ),
                    )
                }

                val helperText = when {
                    processing -> stringResource(MR.strings.extensionStoresScreen_addStore_processing)
                    storeAlreadyExists -> stringResource(MR.strings.extensionStoresScreen_addStore_alreadyExists)
                    errorMessage != null -> errorMessage
                    isBlank -> stringResource(MR.strings.information_required_plain)
                    else -> stringResource(MR.strings.extension_stores_valid_url)
                }
                Text(
                    text = helperText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isError) sheetPalette.crimson else sheetPalette.muted,
                        fontSize = 11.5.sp,
                    ),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BentoSheetButton(
                    text = stringResource(MR.strings.action_cancel),
                    onClick = onDismissRequest,
                    containerColor = sheetPalette.raised,
                    contentColor = sheetPalette.foreground,
                    border = BorderStroke(1.dp, sheetPalette.hairline),
                    modifier = Modifier.weight(1f),
                )
                BentoSheetButton(
                    text = stringResource(
                        resource = if (processing) {
                            MR.strings.extensionStoresScreen_addStore_processing
                        } else {
                            MR.strings.action_add
                        },
                    ),
                    onClick = { if (canSubmit) onCreate() },
                    containerColor = sheetPalette.primary.copy(alpha = if (canSubmit) 1f else 0.4f),
                    contentColor = sheetPalette.onPrimary.copy(alpha = if (canSubmit) 1f else 0.7f),
                    modifier = Modifier
                        .weight(1f)
                        .semantics {
                            if (!canSubmit) disabled()
                        },
                )
            }
        }
    }
}
