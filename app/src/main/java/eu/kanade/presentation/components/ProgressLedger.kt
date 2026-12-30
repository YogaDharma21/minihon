package eu.kanade.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.theme.emerald
import kotlin.math.floor

internal enum class LedgerCellState { READ, PARTIAL, UNREAD }

internal fun resolveLedgerCellStates(fraction: Float, cellCount: Int = 10): List<LedgerCellState> {
    val safeCount = cellCount.coerceAtLeast(0)
    val clamped = if (fraction.isNaN()) 0f else fraction.coerceIn(0f, 1f)
    val scaled = clamped * safeCount
    val fullCells = floor(scaled.toDouble()).toInt()
    return List(safeCount) { index ->
        when {
            index + 1 <= fullCells -> LedgerCellState.READ
            index < scaled -> LedgerCellState.PARTIAL
            else -> LedgerCellState.UNREAD
        }
    }
}

@Composable
internal fun LedgerProgressRow(
    fraction: Float,
    cellSize: Dp,
    cellSpacing: Dp,
    unreadColor: Color,
    modifier: Modifier = Modifier,
    cellCount: Int = 10,
) {
    val cells = remember(fraction, cellCount) { resolveLedgerCellStates(fraction, cellCount) }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(cellSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        cells.forEach { cellState ->
            val cellColor = when (cellState) {
                LedgerCellState.READ -> MaterialTheme.colorScheme.emerald.copy(alpha = 0.78f)
                LedgerCellState.PARTIAL -> MaterialTheme.colorScheme.emerald.copy(alpha = 0.34f)
                LedgerCellState.UNREAD -> unreadColor
            }
            Box(
                modifier = Modifier
                    .size(cellSize)
                    .clip(RoundedCornerShape(2.dp))
                    .background(cellColor),
            )
        }
    }
}
