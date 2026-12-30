package eu.kanade.presentation.browse.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.surfaceInset

object BentoCardDefaults {
    val SurfaceColor: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainer
    val HairlineBorderColor: Color
        @Composable get() = MaterialTheme.colorScheme.borderHairline
    val UpdateAccentBorderColor: Color
        @Composable get() = MaterialTheme.colorScheme.amber.copy(alpha = 0.35f)
    val Shape = RoundedCornerShape(12.dp)

    val IconWellColor: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainerHigh
    val IconSize = 36.dp
    val IconShape = RoundedCornerShape(8.dp)
    val IconWellBorder: BorderStroke
        @Composable get() = BorderStroke(1.dp, HairlineBorderColor)

    val ActionContainerSize = 28.dp
    val ActionContainerShape = CircleShape
    val ActionContainerColor: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceInset
    val ActionContainerBorder: BorderStroke
        @Composable get() = BorderStroke(1.dp, HairlineBorderColor)

    val FooterDividerColor: Color
        @Composable get() = MaterialTheme.colorScheme.borderHairline
    val FooterDividerThickness = 1.dp
    val PillShape = RoundedCornerShape(9999.dp)

    @Composable
    fun border(hasUpdate: Boolean): BorderStroke = BorderStroke(
        width = 1.dp,
        color = if (hasUpdate) UpdateAccentBorderColor else HairlineBorderColor,
    )
}

@Composable
fun BentoCardActionContainer(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = BentoCardDefaults.ActionContainerColor,
    border: BorderStroke? = BentoCardDefaults.ActionContainerBorder,
    content: @Composable BoxScope.() -> Unit,
) {
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    Surface(
        modifier = modifier
            .size(BentoCardDefaults.ActionContainerSize)
            .clip(BentoCardDefaults.ActionContainerShape)
            .then(clickableModifier),
        shape = BentoCardDefaults.ActionContainerShape,
        color = color,
        border = border,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

@Composable
fun BentoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    hasUpdate: Boolean = false,
    shape: Shape = BentoCardDefaults.Shape,
    color: Color = BentoCardDefaults.SurfaceColor,
    border: BorderStroke = BentoCardDefaults.border(hasUpdate),
    icon: @Composable () -> Unit = {},
    action: @Composable () -> Unit = {},
    title: @Composable () -> Unit = {},
    subtitle: @Composable () -> Unit = {},
    content: (@Composable ColumnScope.() -> Unit)? = null,
    footer: (@Composable RowScope.() -> Unit)? = null,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = color,
        border = border,
    ) {
        val clickableModifier = if (onClick != null || onLongClick != null) {
            Modifier.combinedClickable(
                onClick = { onClick?.invoke() },
                onLongClick = onLongClick,
            )
        } else {
            Modifier
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(clickableModifier)
                .padding(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.weight(1f, fill = false),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    icon()
                }
                Box(
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    action()
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                title()
                subtitle()
            }

            if (content != null) {
                Spacer(modifier = Modifier.height(8.dp))
                content()
            }

            if (footer != null) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(
                    thickness = BentoCardDefaults.FooterDividerThickness,
                    color = BentoCardDefaults.FooterDividerColor,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    content = footer,
                )
            }
        }
    }
}

@Composable
fun BentoCircularActionButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color = BentoCardDefaults.ActionContainerColor,
    border: BorderStroke? = BentoCardDefaults.ActionContainerBorder,
) {
    BentoCardActionContainer(
        modifier = modifier,
        onClick = onClick,
        color = containerColor,
        border = border,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(15.dp),
            tint = tint,
        )
    }
}

data class BentoFilterChip(
    val id: String,
    val label: String,
    val count: Int,
    val leadingIcon: ImageVector? = null,
)

@Composable
fun BentoFilterRail(
    chips: List<BentoFilterChip>,
    selectedFilterId: String,
    onSelectFilter: (BentoFilterChip) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        items(
            items = chips,
            key = { it.id },
        ) { chip ->
            val isSelected = chip.id == selectedFilterId
            val contentColor = if (isSelected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.subtle
            }
            Column(
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .clickable(role = Role.Tab, onClick = { onSelectFilter(chip) })
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = chip.label,
                    maxLines = 1,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        fontFeatureSettings = "tnum",
                        color = contentColor,
                    ),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(if (isSelected) contentColor else Color.Transparent),
                )
            }
        }
    }
}

@Composable
fun BentoSheetBadgePill(
    text: String,
    @Suppress("UNUSED_PARAMETER") containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") border: Color? = null,
) {
    Text(
        text = text,
        modifier = modifier,
        maxLines = 1,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 12.sp,
            color = contentColor,
            fontWeight = FontWeight.Normal,
            fontFeatureSettings = "tnum",
        ),
    )
}

@Composable
fun BentoSheetButton(
    text: String,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    border: BorderStroke? = null,
    leadingIcon: ImageVector? = null,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = border,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = contentColor,
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = contentColor,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
        }
    }
}

fun formatVersionTag(rawVersion: String?): String? {
    val trimmed = rawVersion?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return if (trimmed.startsWith("v", ignoreCase = true)) trimmed else "v$trimmed"
}
