package eu.kanade.presentation.browse.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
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
import tachiyomi.presentation.core.theme.subtle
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
    return if (isLight) {
        val ink = Color(0xFF151514)
        MatteLedgerPalette(
            isLight = true,
            canvas = Color(0xFFF2F1ED),
            card = Color(0xFFFAF9F6),
            raised = Color(0xFFE8E6E0),
            surfaceInset = ink.copy(alpha = 0.035f),
            hairline = ink.copy(alpha = 0.09f),
            divider = ink.copy(alpha = 0.06f),
            foreground = colorScheme.onSurface,
            muted = colorScheme.onSurfaceVariant,
            subtle = Color(0xFF9A9890),
            primary = colorScheme.primary,
            onPrimary = colorScheme.onPrimary,
            inactiveBar = statusColors.inactiveBar,
            emerald = statusColors.emerald,
            emeraldBg = statusColors.emerald.copy(alpha = 0.12f),
            emeraldBorder = statusColors.emerald.copy(alpha = 0.25f),
            amber = statusColors.amber,
            amberBg = statusColors.amber.copy(alpha = 0.12f),
            amberBorder = statusColors.amber.copy(alpha = 0.35f),
            crimson = statusColors.crimson,
            crimsonBg = statusColors.crimson.copy(alpha = 0.13f),
            crimsonBorder = statusColors.crimson.copy(alpha = 0.34f),
            steelBlue = statusColors.steelBlue,
            steelBlueBg = statusColors.steelBlue.copy(alpha = 0.12f),
            steelBlueBorder = statusColors.steelBlue.copy(alpha = 0.24f),
        )
    } else {
        MatteLedgerPalette(
            isLight = false,
            canvas = Color(0xFF08090B),
            card = Color(0xFF121316),
            raised = Color(0xFF17181C),
            surfaceInset = Color.White.copy(alpha = 0.035f),
            hairline = Color.White.copy(alpha = 0.07f),
            divider = Color.White.copy(alpha = 0.045f),
            foreground = colorScheme.onSurface,
            muted = colorScheme.onSurfaceVariant,
            subtle = colorScheme.subtle,
            primary = colorScheme.primary,
            onPrimary = colorScheme.onPrimary,
            inactiveBar = statusColors.inactiveBar,
            emerald = statusColors.emerald,
            emeraldBg = statusColors.emerald.copy(alpha = 0.12f),
            emeraldBorder = statusColors.emerald.copy(alpha = 0.25f),
            amber = statusColors.amber,
            amberBg = statusColors.amber.copy(alpha = 0.12f),
            amberBorder = statusColors.amber.copy(alpha = 0.35f),
            crimson = statusColors.crimson,
            crimsonBg = Color(0xFFC2857B).copy(alpha = 0.13f),
            crimsonBorder = statusColors.crimson.copy(alpha = 0.34f),
            steelBlue = statusColors.steelBlue,
            steelBlueBg = statusColors.steelBlue.copy(alpha = 0.12f),
            steelBlueBorder = statusColors.steelBlue.copy(alpha = 0.24f),
        )
    }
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

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp),
        shape = CircleShape,
        color = palette.surfaceInset,
        border = null,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Search,
                contentDescription = null,
                tint = palette.subtle,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (searchFieldState.text.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = palette.subtle,
                            fontSize = 13.sp,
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
                        fontSize = 13.sp,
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
                        modifier = Modifier.size(24.dp),
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Close,
                            contentDescription = stringResource(MR.strings.action_reset),
                            tint = palette.subtle,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }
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
                text = title.uppercase(Locale.ROOT),
                modifier = Modifier.weight(1f, fill = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = palette.muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.6.sp,
                ),
            )
            if (count != null) {
                Text(
                    text = "($count)",
                    maxLines = 1,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = palette.muted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    ),
                )
            }
        }

        if (trailingMeta != null || (actionLabel != null && onActionClick != null)) {
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (trailingMeta != null) {
                    Text(
                        text = trailingMeta,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = palette.muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
                if (actionLabel != null && onActionClick != null) {
                    Text(
                        text = actionLabel,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button, onClick = onActionClick)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (actionMuted) palette.muted else palette.foreground,
                            fontWeight = if (actionMuted) FontWeight.Medium else FontWeight.SemiBold,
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
    val (containerColor, contentColor, borderColor) = palette.badgeColors(tone)
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Text(
            text = text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall.copy(
                color = contentColor,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
        )
    }
}

@Composable
fun LedgerIsoChip(
    code: String,
    modifier: Modifier = Modifier,
) {
    val palette = rememberMatteLedgerPalette()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = palette.surfaceInset,
        border = BorderStroke(1.dp, palette.hairline),
    ) {
        Text(
            text = code.uppercase(Locale.ROOT),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall.copy(
                color = palette.muted,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
            ),
        )
    }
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
fun LedgerIconWell(
    size: Dp = 36.dp,
    cornerRadius: Dp = 10.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = rememberMatteLedgerPalette()
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(cornerRadius),
        color = palette.raised,
        border = BorderStroke(1.dp, palette.hairline),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

@Composable
fun LedgerEmptyCard(
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = rememberMatteLedgerPalette()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.hairline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = message,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = palette.muted,
                    fontSize = 12.5.sp,
                ),
            )
            if (actionLabel != null && onAction != null) {
                Surface(
                    onClick = onAction,
                    shape = CircleShape,
                    color = palette.surfaceInset,
                    border = BorderStroke(1.dp, palette.hairline),
                ) {
                    Text(
                        text = actionLabel,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = palette.foreground,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun LedgerCardRow(
    index: Int,
    lastIndex: Int,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = rememberMatteLedgerPalette()
    val shape = ledgerRowRoundedShape(
        index = index,
        lastIndex = lastIndex,
        cornerRadius = cornerRadius,
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .ledgerItemBorder(
                index = index,
                lastIndex = lastIndex,
                hairlineColor = palette.hairline,
                cornerRadius = cornerRadius,
            ),
    ) {
        if (index > 0) {
            // Inset divider by 1.dp so it does not double-blend under the left/right outer hairlines.
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 1.dp),
                thickness = 1.dp,
                color = palette.divider,
            )
        }
        content()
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
