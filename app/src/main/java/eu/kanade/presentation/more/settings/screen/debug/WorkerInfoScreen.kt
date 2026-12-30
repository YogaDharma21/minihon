package eu.kanade.presentation.more.settings.screen.debug

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.fastForEachIndexed
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import androidx.work.WorkQuery
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.ScrollChromeScaffold
import eu.kanade.presentation.more.settings.widget.PreferenceGroupHeader
import eu.kanade.presentation.more.settings.widget.PrefsHorizontalPadding
import eu.kanade.presentation.more.settings.widget.PrefsVerticalPadding
import eu.kanade.presentation.more.settings.withSettingsBottomPadding
import eu.kanade.presentation.util.Screen
import eu.kanade.presentation.util.rememberIs24HourSystem
import eu.kanade.tachiyomi.util.lang.toDateTimestampString
import eu.kanade.tachiyomi.util.system.copyToClipboard
import eu.kanade.tachiyomi.util.system.workManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import mihon.app.di.appGraph
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.ContentCopy
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ObserveScrollChromeBoundary
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.tabular
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.Instant

class WorkerInfoScreen : Screen() {

    companion object {
        const val TITLE = "Worker info"
    }

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow

        val viewModel = metroViewModel<WorkerInfoViewModel>()

        val is24HourSystem = rememberIs24HourSystem()
        // Keyed on the system 12/24h setting, which can change while the app is backgrounded.
        // Date/time prefs only change in Appearance, which recreates this screen on return.
        LaunchedEffect(is24HourSystem) { viewModel.onSystemTimeFormatChanged(is24HourSystem) }

        val enqueued by viewModel.enqueued.collectAsState()
        val finished by viewModel.finished.collectAsState()
        val running by viewModel.running.collectAsState()

        ScrollChromeScaffold(
            topBar = {
                AppBar(
                    title = TITLE,
                    navigateUp = navigator::pop,
                    actions = {
                        AppBarActions(
                            listOf(
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_copy_to_clipboard),
                                    icon = MaterialSymbols.Rounded.ContentCopy,
                                    onClick = {
                                        context.copyToClipboard(TITLE, enqueued + finished + running)
                                    },
                                ),
                            ),
                        )
                    },
                )
            },
        ) { contentPadding ->
            val listState = rememberLazyListState()
            ObserveScrollChromeBoundary(state = listState)
            LazyColumn(
                state = listState,
                contentPadding = remember(contentPadding) { contentPadding.withSettingsBottomPadding() },
            ) {
                item { PreferenceGroupHeader(title = "Enqueued") }
                item { WorkerSection(text = enqueued) }

                item { Spacer(modifier = Modifier.height(12.dp)) }
                item { PreferenceGroupHeader(title = "Finished") }
                item { WorkerSection(text = finished) }

                item { Spacer(modifier = Modifier.height(12.dp)) }
                item { PreferenceGroupHeader(title = "Running") }
                item { WorkerSection(text = running) }
            }
        }
    }

    @Composable
    private fun WorkerSection(text: String) {
        val entries = remember(text) {
            text.split(Regex("""\r?\n\s*\r?\n"""))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }
        if (entries.isEmpty()) return
        Column(modifier = Modifier.fillMaxWidth()) {
            entries.fastForEachIndexed { index, block ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PrefsHorizontalPadding, vertical = PrefsVerticalPadding),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    block.lineSequence().forEach { line ->
                        val trimmed = line.trim()
                        val separator = trimmed.indexOf(':')
                        if (separator > 0 && separator < trimmed.lastIndex) {
                            val key = trimmed.substring(0, separator)
                            val value = trimmed.substring(separator + 1).trim()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.subtle,
                                )
                                Text(
                                    text = value,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.End,
                                    style = MaterialTheme.typography.tabular.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        } else {
                            Text(
                                text = trimmed,
                                style = MaterialTheme.typography.tabular.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                ),
                                color = if (trimmed == "-") {
                                    MaterialTheme.colorScheme.subtle
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
                if (index < entries.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = PrefsHorizontalPadding),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.borderHairline,
                    )
                }
            }
        }
    }

    @Inject
    @ViewModelKey
    @ContributesIntoMap(AppScope::class)
    class WorkerInfoViewModel(
        context: Context,
    ) : ViewModel() {

        private val workManager = context.workManager
        private val dateFormatPref = context.appGraph.uiPreferences.dateFormat
        private val timeFormatPref = context.appGraph.uiPreferences.timeFormat
        private val is24HourSystem = MutableStateFlow(DateFormat.is24HourFormat(context))

        private val dateTimeFormatter = combine(
            dateFormatPref.changes(),
            timeFormatPref.changes(),
            is24HourSystem,
        ) { date, time, is24 ->
            UiPreferences.dateTimeFormat(date, time, Locale.getDefault(), is24)
        }

        fun onSystemTimeFormatChanged(value: Boolean) {
            is24HourSystem.value = value
        }

        val finished = combine(
            workManager.getWorkInfosFlow(
                WorkQuery.fromStates(WorkInfo.State.SUCCEEDED, WorkInfo.State.FAILED, WorkInfo.State.CANCELLED),
            ),
            dateTimeFormatter,
            ::constructString,
        )
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), "")

        val running = combine(
            workManager.getWorkInfosFlow(WorkQuery.fromStates(WorkInfo.State.RUNNING)),
            dateTimeFormatter,
            ::constructString,
        )
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), "")

        val enqueued = combine(
            workManager.getWorkInfosFlow(WorkQuery.fromStates(WorkInfo.State.ENQUEUED)),
            dateTimeFormatter,
            ::constructString,
        )
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), "")

        private fun constructString(
            list: List<WorkInfo>,
            dateTimeFormatter: DateTimeFormatter,
        ) = buildString {
            if (list.isEmpty()) {
                appendLine("-")
            } else {
                list.fastForEach { workInfo ->
                    appendLine("Id: ${workInfo.id}")
                    appendLine("Tags:")
                    workInfo.tags.forEach {
                        appendLine(" - $it")
                    }
                    appendLine("State: ${workInfo.state}")
                    if (workInfo.state == WorkInfo.State.ENQUEUED) {
                        val timestamp = Instant.fromEpochMilliseconds(workInfo.nextScheduleTimeMillis)
                            .toLocalDateTime(TimeZone.currentSystemDefault())
                            .toDateTimestampString(dateTimeFormatter)
                        appendLine("Next scheduled run: $timestamp")
                        appendLine("Attempt #${workInfo.runAttemptCount + 1}")
                    }
                    appendLine()
                }
            }
        }
    }
}
