package eu.kanade.presentation.more.settings.screen.data

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.ScrollChromeScaffold
import eu.kanade.presentation.components.WarningBanner
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.data.backup.BackupFileValidator
import eu.kanade.tachiyomi.data.backup.restore.BackupRestoreWorker
import eu.kanade.tachiyomi.data.backup.restore.RestoreOptions
import eu.kanade.tachiyomi.util.system.DeviceUtil
import eu.kanade.tachiyomi.util.system.workManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Label
import mihon.icons.materialsymbols.rounded.CollectionsBookmark
import mihon.icons.materialsymbols.rounded.KeyboardArrowDown
import mihon.icons.materialsymbols.rounded.KeyboardArrowUp
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.Settings
import mihon.icons.materialsymbols.roundedfilled.Error
import mihon.icons.materialsymbols.roundedfilled.Extension
import mihon.icons.materialsymbols.roundedfilled.Warning
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ObserveScrollChromeBoundary
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.steelBlue
import tachiyomi.presentation.core.theme.subtle

class RestoreBackupScreen(
    private val uri: String,
) : Screen() {

    @Composable
    override fun Content() {
        val colorScheme = MaterialTheme.colorScheme
        val canvasColor = colorScheme.background
        val navigator = LocalNavigator.currentOrThrow
        val viewModel =
            assistedMetroViewModel<RestoreBackupViewModel, RestoreBackupViewModel.Factory> { create(uri = uri) }
        val state by viewModel.state.collectAsState()

        ScrollChromeScaffold(
            topBar = {
                AppBar(
                    title = stringResource(MR.strings.pref_restore_backup),
                    navigateUp = navigator::pop,
                    backgroundColor = canvasColor,
                )
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(canvasColor)
                        .windowInsetsPadding(WindowInsets.navigationBars),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colorScheme.borderHairline),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Button(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            onClick = {
                                viewModel.startRestore()
                                navigator.pop()
                            },
                            enabled = state.canRestore && state.options.canRestore(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.primary,
                                contentColor = colorScheme.onPrimary,
                                disabledContainerColor = colorScheme.surfaceContainerHigh,
                                disabledContentColor = colorScheme.subtle,
                            ),
                        ) {
                            Text(
                                text = stringResource(MR.strings.pref_restore_backup),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            },
            containerColor = canvasColor,
        ) { contentPadding ->
            val listState = rememberLazyListState()
            ObserveScrollChromeBoundary(state = listState)
            val layoutDirection = LocalLayoutDirection.current
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp + contentPadding.calculateStartPadding(layoutDirection),
                    top = contentPadding.calculateTopPadding() + 16.dp,
                    end = 16.dp + contentPadding.calculateEndPadding(layoutDirection),
                    bottom = contentPadding.calculateBottomPadding() + 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (DeviceUtil.isMiui && DeviceUtil.isMiuiOptimizationDisabled()) {
                    item {
                        WarningBanner(MR.strings.restore_miui_warning)
                    }
                }

                if (!state.canRestore && state.error == null) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                color = colorScheme.emerald,
                                modifier = Modifier.size(32.dp),
                                strokeWidth = 2.5.dp,
                            )
                        }
                    }
                }

                if (state.error != null) {
                    item {
                        when (val err = state.error) {
                            is MissingRestoreComponents -> MissingComponentsCard(err)
                            is InvalidRestore -> InvalidRestoreCard(err)
                            else -> GenericErrorCard(err)
                        }
                    }
                }

                if (state.canRestore) {
                    item {
                        OptionsCard(
                            options = state.options,
                            onToggle = viewModel::toggle,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionsCard(
    options: RestoreOptions,
    onToggle: ((RestoreOptions, Boolean) -> RestoreOptions, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardBorder = colorScheme.borderHairline
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colorScheme.surfaceContainer)
            .border(BorderStroke(1.dp, cardBorder), RoundedCornerShape(18.dp)),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "BACKUP DATA",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurfaceVariant,
                        letterSpacing = 1.2.sp,
                    ),
                )
            }

            RestoreOptions.options.forEachIndexed { index, option ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = cardBorder,
                        thickness = 1.dp,
                    )
                }

                val isChecked = option.getter(options)
                val visuals = getOptionVisuals(option)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Switch) {
                            onToggle(option.setter, !isChecked)
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colorScheme.surfaceContainerHigh)
                            .border(BorderStroke(1.dp, cardBorder), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(visuals.iconBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = visuals.icon,
                                contentDescription = null,
                                tint = visuals.iconTint,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Text(
                        text = stringResource(option.label),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface,
                        ),
                        modifier = Modifier.weight(1f),
                    )

                    Switch(
                        checked = isChecked,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colorScheme.onPrimary,
                            checkedTrackColor = colorScheme.primary,
                            checkedBorderColor = Color.Transparent,
                            uncheckedThumbColor = colorScheme.subtle,
                            uncheckedTrackColor = colorScheme.surfaceContainerHigh,
                            uncheckedBorderColor = cardBorder,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun MissingComponentsCard(
    error: MissingRestoreComponents,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val amber = colorScheme.amber
    val steelBlue = colorScheme.steelBlue
    val emerald = colorScheme.emerald
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val totalCount = error.sources.size + error.trackers.size
    val isLongList = totalCount > 6

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colorScheme.surfaceContainer)
            .border(BorderStroke(1.dp, colorScheme.borderHairline), RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(amber.copy(alpha = 0.12f))
                        .border(BorderStroke(1.dp, amber.copy(alpha = 0.25f)), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MaterialSymbols.RoundedFilled.Warning,
                        contentDescription = null,
                        tint = amber,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Text(
                    text = "Missing extensions or trackers",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                    ),
                )
            }

            Text(
                text = stringResource(MR.strings.backup_restore_content_full),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = colorScheme.onSurfaceVariant,
                ),
            )

            if (error.sources.isNotEmpty()) {
                val visibleSources = if (!isLongList || isExpanded) {
                    error.sources
                } else {
                    error.sources.take(6)
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(MR.strings.backup_restore_missing_sources).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = steelBlue,
                            letterSpacing = 1.2.sp,
                        ),
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        visibleSources.forEach { sourceName ->
                            MineralBadgeChip(
                                text = sourceName,
                                tintColor = steelBlue,
                            )
                        }
                    }
                }
            }

            if (error.trackers.isNotEmpty()) {
                val remainingSlots = if (!isLongList || isExpanded) {
                    error.trackers.size
                } else {
                    (6 - error.sources.size).coerceAtLeast(0)
                }

                val visibleTrackers = if (!isLongList || isExpanded) {
                    error.trackers
                } else {
                    error.trackers.take(remainingSlots)
                }

                if (visibleTrackers.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(MR.strings.backup_restore_missing_trackers).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = emerald,
                                letterSpacing = 1.2.sp,
                            ),
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            visibleTrackers.forEach { trackerName ->
                                MineralBadgeChip(
                                    text = trackerName,
                                    tintColor = emerald,
                                )
                            }
                        }
                    }
                }
            }

            if (isLongList) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { isExpanded = !isExpanded }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (isExpanded) {
                            "Show less"
                        } else {
                            "Show all $totalCount missing"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = amber,
                        ),
                    )
                    Icon(
                        imageVector = if (isExpanded) {
                            MaterialSymbols.Rounded.KeyboardArrowUp
                        } else {
                            MaterialSymbols.Rounded.KeyboardArrowDown
                        },
                        contentDescription = null,
                        tint = amber,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MineralBadgeChip(
    text: String,
    tintColor: Color,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colorScheme.surfaceContainerHigh)
            .border(BorderStroke(1.dp, colorScheme.borderHairline), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(tintColor),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = tintColor,
                ),
            )
        }
    }
}

@Composable
private fun InvalidRestoreCard(
    error: InvalidRestore,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val crimson = colorScheme.crimson
    val crimsonBg = crimson.copy(alpha = 0.13f)
    val crimsonBorder = crimson.copy(alpha = 0.34f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colorScheme.surfaceContainer)
            .border(BorderStroke(1.dp, crimsonBorder), RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(crimsonBg)
                        .border(BorderStroke(1.dp, crimsonBorder), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MaterialSymbols.RoundedFilled.Error,
                        contentDescription = null,
                        tint = crimson,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Text(
                    text = stringResource(MR.strings.invalid_backup_file),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                    ),
                )
            }

            if (error.uri != null) {
                SelectionContainer {
                    Text(
                        text = error.uri.toString(),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(crimsonBg)
                    .padding(12.dp),
            ) {
                SelectionContainer {
                    Text(
                        text = error.message,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = crimson,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun GenericErrorCard(
    error: Any?,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val crimson = colorScheme.crimson
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colorScheme.surfaceContainer)
            .border(BorderStroke(1.dp, crimson.copy(alpha = 0.34f)), RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        SelectionContainer {
            Text(
                text = error.toString(),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = crimson,
                ),
            )
        }
    }
}

private data class OptionVisuals(
    val icon: ImageVector,
    val iconTint: Color,
    val iconBg: Color,
)

@Composable
private fun getOptionVisuals(option: RestoreOptions.Entry): OptionVisuals {
    val colorScheme = MaterialTheme.colorScheme
    val emerald = colorScheme.emerald
    val amber = colorScheme.amber
    val steelBlue = colorScheme.steelBlue
    return when (option.label) {
        MR.strings.label_library -> OptionVisuals(
            icon = MaterialSymbols.Rounded.CollectionsBookmark,
            iconTint = emerald,
            iconBg = emerald.copy(alpha = 0.12f),
        )
        MR.strings.categories -> OptionVisuals(
            icon = MaterialSymbols.AutoMirroredRounded.Label,
            iconTint = amber,
            iconBg = amber.copy(alpha = 0.12f),
        )
        MR.strings.app_settings -> OptionVisuals(
            icon = MaterialSymbols.Rounded.Settings,
            iconTint = steelBlue,
            iconBg = steelBlue.copy(alpha = 0.12f),
        )
        MR.strings.extensionStores -> OptionVisuals(
            icon = MaterialSymbols.RoundedFilled.Extension,
            iconTint = emerald,
            iconBg = emerald.copy(alpha = 0.12f),
        )
        MR.strings.source_settings -> OptionVisuals(
            icon = MaterialSymbols.Rounded.Public,
            iconTint = steelBlue,
            iconBg = steelBlue.copy(alpha = 0.12f),
        )
        else -> OptionVisuals(
            icon = MaterialSymbols.Rounded.Settings,
            iconTint = steelBlue,
            iconBg = steelBlue.copy(alpha = 0.12f),
        )
    }
}

@AssistedInject
class RestoreBackupViewModel(
    @Assisted private val uri: String,
    private val backupFileValidator: BackupFileValidator,
    private val context: Context,
) : ViewModel() {

    val state: StateFlow<RestoreBackupViewModel.State>
        field = MutableStateFlow<RestoreBackupViewModel.State>(State())

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(uri: String): RestoreBackupViewModel
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            validate(uri.toUri())
        }
    }

    fun toggle(setter: (RestoreOptions, Boolean) -> RestoreOptions, enabled: Boolean) {
        state.update {
            it.copy(
                options = setter(it.options, enabled),
            )
        }
    }

    fun startRestore() {
        BackupRestoreWorker.start(
            workManager = context.workManager,
            uri = uri.toUri(),
            options = state.value.options,
        )
    }

    private suspend fun validate(uri: Uri) {
        val results = try {
            backupFileValidator.validate(uri)
        } catch (e: Exception) {
            setError(
                error = InvalidRestore(uri, e.message.toString()),
                canRestore = false,
            )
            return
        }

        if (results.missingSources.isNotEmpty() || results.missingTrackers.isNotEmpty()) {
            setError(
                error = MissingRestoreComponents(uri, results.missingSources, results.missingTrackers),
                canRestore = true,
            )
            return
        }

        setError(error = null, canRestore = true)
    }

    private fun setError(error: Any?, canRestore: Boolean) {
        state.update {
            it.copy(
                error = error,
                canRestore = canRestore,
            )
        }
    }

    @Immutable
    data class State(
        val error: Any? = null,
        val canRestore: Boolean = false,
        val options: RestoreOptions = RestoreOptions(),
    )
}

private data class MissingRestoreComponents(
    val uri: Uri,
    val sources: List<String>,
    val trackers: List<String>,
)

private data class InvalidRestore(
    val uri: Uri? = null,
    val message: String,
)
