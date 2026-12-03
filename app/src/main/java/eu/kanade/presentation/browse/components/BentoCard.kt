package eu.kanade.presentation.browse.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

object BentoCardDefaults {
    val SurfaceColor = Color(0xFF121316)
    val HairlineBorderColor = Color(0x12FFFFFF)
    val UpdateAccentBorderColor = Color(0x59D2BD93)
    val Shape = RoundedCornerShape(12.dp)

    val IconWellColor = Color(0xFF17181C)
    val IconWellSize = 38.dp
    val IconWellShape = RoundedCornerShape(10.dp)
    val IconWellBorder = BorderStroke(1.dp, HairlineBorderColor)

    val ActionContainerSize = 28.dp
    val ActionContainerShape = CircleShape
    val ActionContainerColor = Color(0x0AFFFFFF)
    val ActionContainerBorder = BorderStroke(1.dp, HairlineBorderColor)

    val FooterDividerColor = Color(0x0AFFFFFF)
    val FooterDividerThickness = 1.dp

    fun border(hasUpdate: Boolean): BorderStroke = BorderStroke(
        width = 1.dp,
        color = if (hasUpdate) UpdateAccentBorderColor else HairlineBorderColor,
    )
}

@Composable
fun BentoCardIconWell(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Surface(
        modifier = modifier.size(BentoCardDefaults.IconWellSize),
        shape = BentoCardDefaults.IconWellShape,
        color = BentoCardDefaults.IconWellColor,
        border = BentoCardDefaults.IconWellBorder,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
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
fun BentoCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    hasUpdate: Boolean = false,
    icon: @Composable () -> Unit = {},
    action: @Composable () -> Unit = {},
    metadata: (@Composable () -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
    footer: (@Composable RowScope.() -> Unit)? = null,
) {
    BentoCard(
        modifier = modifier,
        onClick = onClick,
        onLongClick = onLongClick,
        hasUpdate = hasUpdate,
        icon = icon,
        action = action,
        title = {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = Color(0xFFF4F4F2),
                    fontWeight = FontWeight.SemiBold,
                ),
            )
        },
        subtitle = {
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color(0xFF8A8C92),
                        fontFeatureSettings = "tnum",
                    ),
                )
            }
            if (metadata != null) {
                metadata()
            }
        },
        content = content,
        footer = footer,
    )
}
