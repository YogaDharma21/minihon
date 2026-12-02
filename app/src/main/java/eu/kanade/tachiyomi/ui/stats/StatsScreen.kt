package eu.kanade.tachiyomi.ui.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.ScrollChromeScaffold
import eu.kanade.presentation.more.stats.StatsScreenContent
import eu.kanade.presentation.more.stats.StatsScreenState
import eu.kanade.presentation.more.stats.StatsTimeframe
import eu.kanade.presentation.util.Screen
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.tabular

class StatsScreen : Screen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow

        val viewModel = metroViewModel<StatsViewModel>()
        val state by viewModel.state.collectAsState()

        ScrollChromeScaffold(
            isTopBarPinned = state is StatsScreenState.Loading,
            topBar = {
                AppBar(
                    title = stringResource(MR.strings.label_stats),
                    navigateUp = navigator::pop,
                    actions = {
                        val currentState = state
                        if (currentState is StatsScreenState.Success) {
                            TimeframeSegmentedPill(
                                selected = currentState.timeframe,
                                onSelect = viewModel::setTimeframe,
                                modifier = Modifier.padding(end = 6.dp),
                            )
                        }
                    },
                )
            },
        ) { contentPadding ->
            when (val currentState = state) {
                is StatsScreenState.Loading -> {
                    LoadingScreen(modifier = Modifier.padding(contentPadding))
                }
                is StatsScreenState.Success -> {
                    StatsScreenContent(
                        state = currentState,
                        contentPadding = contentPadding,
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeframeSegmentedPill(
    selected: StatsTimeframe,
    onSelect: (StatsTimeframe) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatsTimeframe.entries.forEach { timeframe ->
                val isSelected = timeframe == selected
                val labelRes = when (timeframe) {
                    StatsTimeframe.SEVEN_DAYS -> MR.strings.stats_timeframe_7d
                    StatsTimeframe.THIRTY_DAYS -> MR.strings.stats_timeframe_30d
                    StatsTimeframe.ALL -> MR.strings.all
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.Transparent
                            },
                        )
                        .clickable(
                            role = Role.Tab,
                            onClick = { onSelect(timeframe) },
                        )
                        .semantics { this.selected = isSelected }
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.tabular.copy(
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
