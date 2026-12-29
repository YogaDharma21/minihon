package eu.kanade.presentation.browse.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.drop
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.Search
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.StatusLineIndicator
import tachiyomi.presentation.core.components.rememberStatusLineColors
import tachiyomi.presentation.core.components.resolveStatusLineColors
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.steelBlue
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.surfaceInset
import java.util.Locale
import kotlin.math.min

enum class LedgerTone {
    Neutral,
    Emerald,
    Amber,
    Crimson,
    Blue,
}

data class MatteLedgerPalette(
    val isLight: Boolean,
    val canvas: Color,
    val card: Color,
    val raised: Color,
    val surfaceInset: Color,
    val hairline: Color,
    val divider: Color,
    val foreground: Color,
    val muted: Color,
    val subtle: Color,
    val primary: Color,
    val onPrimary: Color,
    val inactiveBar: Color,
    val emerald: Color,
    val emeraldBg: Color,
    val emeraldBorder: Color,
    val amber: Color,
    val amberBg: Color,
    val amberBorder: Color,
    val crimson: Color,
    val crimsonBg: Color,
    val crimsonBorder: Color,
    val steelBlue: Color,
    val steelBlueBg: Color,
    val steelBlueBorder: Color,
)

fun resolveMatteLedgerPalette(colorScheme: ColorScheme): MatteLedgerPalette {
    val isLight = colorScheme.surface.luminance() > 0.5f
    val statusColors = resolveStatusLineColors(colorScheme)
    val dividerAlpha = if (isLight) 0.06f else 0.045f
    return MatteLedgerPalette(
        isLight = isLight,
        canvas = colorScheme.background,
        card = colorScheme.surfaceContainer,
        raised = colorScheme.surfaceContainerHigh,
        surfaceInset = colorScheme.surfaceInset,
        hairline = colorScheme.borderHairline,
        divider = colorScheme.onSurface.copy(alpha = dividerAlpha),
        foreground = colorScheme.onSurface,
        muted = colorScheme.onSurfaceVariant,
        subtle = colorScheme.subtle,
        primary = colorScheme.primary,
        onPrimary = colorScheme.onPrimary,
        inactiveBar = statusColors.inactiveBar,
        emerald = colorScheme.emerald,
        emeraldBg = colorScheme.emerald.copy(alpha = 0.12f),
        emeraldBorder = colorScheme.emerald.copy(alpha = 0.25f),
        amber = colorScheme.amber,
        amberBg = colorScheme.amber.copy(alpha = 0.12f),
        amberBorder = colorScheme.amber.copy(alpha = 0.35f),
        crimson = colorScheme.crimson,
        crimsonBg = colorScheme.crimson.copy(alpha = 0.13f),
        crimsonBorder = colorScheme.crimson.copy(alpha = 0.34f),
        steelBlue = colorScheme.steelBlue,
        steelBlueBg = colorScheme.steelBlue.copy(alpha = 0.12f),
        steelBlueBorder = colorScheme.steelBlue.copy(alpha = 0.24f),
    )
}

@Composable
fun rememberMatteLedgerPalette(): MatteLedgerPalette {
    val colorScheme = MaterialTheme.colorScheme
    return remember(colorScheme) { resolveMatteLedgerPalette(colorScheme) }
}

private fun MatteLedgerPalette.badgeColors(tone: LedgerTone): Triple<Color, Color, Color> {
    return when (tone) {
        LedgerTone.Neutral -> Triple(surfaceInset, muted, hairline)
        LedgerTone.Emerald -> Triple(emeraldBg, emerald, emeraldBorder)
        LedgerTone.Amber -> Triple(amberBg, amber, amberBorder)
        LedgerTone.Crimson -> Triple(crimsonBg, crimson, crimsonBorder)
        LedgerTone.Blue -> Triple(steelBlueBg, steelBlue, steelBlueBorder)
    }
}

@Composable
fun LedgerSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val palette = rememberMatteLedgerPalette()
    val focusManager = LocalFocusManager.current
    val searchFieldState = rememberTextFieldState(query)
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)
    // Track recent emissions so async StateFlow echoes don't clobber faster typing.
    val pendingEmits = remember { ArrayDeque<String>() }

    LaunchedEffect(searchFieldState) {
        snapshotFlow { searchFieldState.text.toString() }
            .drop(1)
            .collect { text ->
                pendingEmits.addLast(text)
                if (pendingEmits.size > 16) pendingEmits.removeFirst()
                currentOnQueryChange(text)
            }
    }
    LaunchedEffect(query) {
        val currentText = searchFieldState.text.toString()
        if (query == currentText) {
            pendingEmits.clear()
        } else {
            val matchIndex = pendingEmits.indexOf(query)
            if (matchIndex >= 0) {
                repeat(matchIndex + 1) { pendingEmits.removeFirst() }
            } else {
                pendingEmits.clear()
                searchFieldState.setTextAndPlaceCursorAtEnd(query)
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Search,
                contentDescription = null,
                tint = palette.subtle,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (searchFieldState.text.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = palette.subtle,
                            fontSize = 14.sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    state = searchFieldState,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = palette.foreground,
                        fontSize = 14.sp,
                    ),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    cursorBrush = SolidColor(palette.foreground),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = { focusManager.clearFocus() },
                )
            }
            if (searchFieldState.text.isNotEmpty()) {
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                    IconButton(
                        onClick = {
                            searchFieldState.clearText()
                            pendingEmits.clear()
                            currentOnQueryChange("")
                        },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Close,
                            contentDescription = stringResource(MR.strings.action_reset),
                            tint = palette.subtle,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = palette.hairline,
        )
    }
}

@Composable
fun LedgerSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    count: Int? = null,
    trailingMeta: String? = null,
    actionLabel: String? = null,
    actionMuted: Boolean = true,
    onActionClick: (() -> Unit)? = null,
) {
    val palette = rememberMatteLedgerPalette()
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f, fill = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = palette.subtle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                ),
            )
            if (count != null) {
                Text(
                    text = count.toString(),
                    maxLines = 1,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = palette.subtle,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        fontFeatureSettings = "tnum",
                    ),
                )
            }
        }

        if (trailingMeta != null || (actionLabel != null && onActionClick != null)) {
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (trailingMeta != null) {
                    Text(
                        text = trailingMeta,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = palette.subtle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
                if (actionLabel != null && onActionClick != null) {
                    Text(
                        text = actionLabel,
                        maxLines = 1,
                        modifier = Modifier
                            .clickable(role = Role.Button, onClick = onActionClick)
                            .padding(vertical = 2.dp),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            color = if (actionMuted) palette.subtle else palette.foreground,
                            fontWeight = FontWeight.Normal,
                            textDecoration = TextDecoration.Underline,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun LedgerBadgePill(
    text: String,
    tone: LedgerTone = LedgerTone.Neutral,
    modifier: Modifier = Modifier,
) {
    val palette = rememberMatteLedgerPalette()
    val (_, contentColor, _) = palette.badgeColors(tone)
    Text(
        text = text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall.copy(
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            fontFeatureSettings = "tnum",
        ),
    )
}

@Composable
fun LedgerIsoChip(
    code: String,
    modifier: Modifier = Modifier,
) {
    val palette = rememberMatteLedgerPalette()
    Text(
        text = code.uppercase(Locale.ROOT),
        maxLines = 1,
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall.copy(
            color = palette.subtle,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = FontWeight.Normal,
        ),
    )
}

@Composable
fun LedgerStatusBar(
    tone: LedgerTone,
    modifier: Modifier = Modifier,
    width: Dp = 3.dp,
    height: Dp = 20.dp,
    contentDescription: String? = null,
) {
    val statusColors = rememberStatusLineColors()
    val color = when (tone) {
        LedgerTone.Neutral -> statusColors.inactiveBar
        LedgerTone.Emerald -> statusColors.emerald
        LedgerTone.Amber -> statusColors.amber
        LedgerTone.Crimson -> statusColors.crimson
        LedgerTone.Blue -> statusColors.steelBlue
    }
    StatusLineIndicator(
        color = color,
        modifier = modifier,
        width = width,
        height = height,
        contentDescription = contentDescription,
    )
}

@Composable
fun LedgerEmptyCard(
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = rememberMatteLedgerPalette()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = message,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = palette.subtle,
                fontSize = 14.sp,
            ),
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(vertical = 4.dp),
                style = MaterialTheme.typography.labelLarge.copy(
                    color = palette.foreground,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    textDecoration = TextDecoration.Underline,
                ),
            )
        }
    }
}

@Composable
fun LedgerCardRow(
    index: Int,
    lastIndex: Int,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") cornerRadius: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = rememberMatteLedgerPalette()
    Column(modifier = modifier.fillMaxWidth()) {
        content()
        if (index < lastIndex) {
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.hairline,
            )
        }
    }
}

fun ledgerRowRoundedShape(
    index: Int,
    lastIndex: Int,
    cornerRadius: Dp = 18.dp,
): Shape {
    val isFirst = index <= 0
    val isLast = index >= lastIndex
    return when {
        isFirst && isLast -> RoundedCornerShape(cornerRadius)
        isFirst -> RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius)
        isLast -> RoundedCornerShape(bottomStart = cornerRadius, bottomEnd = cornerRadius)
        else -> RectangleShape
    }
}

/**
 * Draws the outer hairline of a virtualized ledger card row without double-stroking seams between adjacent items.
 */
fun Modifier.ledgerItemBorder(
    index: Int,
    lastIndex: Int,
    hairlineColor: Color,
    cornerRadius: Dp = 18.dp,
    strokeWidth: Dp = 1.dp,
    dividerColor: Color? = null,
): Modifier = drawWithContent {
    drawContent()
    val stroke = strokeWidth.toPx()
    if (stroke <= 0f || size.width <= stroke || size.height <= stroke) return@drawWithContent
    val half = stroke / 2f
    val w = size.width
    val h = size.height
    val isFirst = index <= 0
    val isLast = index >= lastIndex
    val maxRadius = if (isFirst && isLast) {
        min(w - stroke, h - stroke) / 2f
    } else {
        min((w - stroke) / 2f, h - half)
    }.coerceAtLeast(0f)
    val r = cornerRadius.toPx().coerceAtMost(maxRadius)

    if (!isFirst && dividerColor != null) {
        drawLine(
            color = dividerColor,
            start = Offset(stroke, half),
            end = Offset(w - stroke, half),
            strokeWidth = stroke,
        )
    }

    when {
        isFirst && isLast -> {
            drawRoundRect(
                color = hairlineColor,
                topLeft = Offset(half, half),
                size = Size(w - stroke, h - stroke),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = stroke),
            )
        }
        isFirst -> {
            val path = Path().apply {
                moveTo(half, h)
                lineTo(half, half + r)
                if (r > 0f) {
                    arcTo(
                        rect = Rect(half, half, half + 2 * r, half + 2 * r),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false,
                    )
                }
                lineTo(w - half - r, half)
                if (r > 0f) {
                    arcTo(
                        rect = Rect(w - half - 2 * r, half, w - half, half + 2 * r),
                        startAngleDegrees = 270f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false,
                    )
                }
                lineTo(w - half, h)
            }
            drawPath(path = path, color = hairlineColor, style = Stroke(width = stroke))
        }
        isLast -> {
            val path = Path().apply {
                moveTo(half, 0f)
                lineTo(half, h - half - r)
                if (r > 0f) {
                    arcTo(
                        rect = Rect(half, h - half - 2 * r, half + 2 * r, h - half),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = -90f,
                        forceMoveTo = false,
                    )
                }
                lineTo(w - half - r, h - half)
                if (r > 0f) {
                    arcTo(
                        rect = Rect(w - half - 2 * r, h - half - 2 * r, w - half, h - half),
                        startAngleDegrees = 90f,
                        sweepAngleDegrees = -90f,
                        forceMoveTo = false,
                    )
                }
                lineTo(w - half, 0f)
            }
            drawPath(path = path, color = hairlineColor, style = Stroke(width = stroke))
        }
        else -> {
            drawLine(
                color = hairlineColor,
                start = Offset(half, 0f),
                end = Offset(half, h),
                strokeWidth = stroke,
            )
            drawLine(
                color = hairlineColor,
                start = Offset(w - half, 0f),
                end = Offset(w - half, h),
                strokeWidth = stroke,
            )
        }
    }
}
