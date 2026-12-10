package eu.kanade.presentation.more.settings.widget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimeInputDefaults
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import eu.kanade.domain.ui.model.TimeFormat
import eu.kanade.presentation.util.rememberIs24HourSystem
import mihon.app.di.appGraph
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Edit
import mihon.icons.materialsymbols.rounded.Schedule
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.util.collectAsState
import java.time.LocalTime
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateTimePreferenceDialog(
    initialTimeMinutes: Int,
    onDismissRequest: () -> Unit,
    onSelectFlexible: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val context = LocalContext.current
    val locale = LocalLocale.current
    val is24HourSystem = rememberIs24HourSystem()
    val uiPreferences = remember { context.appGraph.uiPreferences }
    val timeFormat by uiPreferences.timeFormat.collectAsState()
    val is24Hour = remember(timeFormat, locale, is24HourSystem) {
        resolveIs24Hour(timeFormat, locale.platformLocale, is24HourSystem)
    }

    val (initialHour, initialMinute) = remember(initialTimeMinutes) {
        if (initialTimeMinutes in 0 until 1440) {
            initialTimeMinutes / 60 to initialTimeMinutes % 60
        } else {
            val now = LocalTime.now()
            now.hour to now.minute
        }
    }
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = is24Hour,
    )
    var showInput by rememberSaveable { mutableStateOf(false) }

    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .width(IntrinsicSize.Min)
                .widthIn(min = 280.dp),
            shape = PreferenceDialogDefaults.shape,
            color = PreferenceDialogDefaults.containerColor,
            contentColor = PreferenceDialogDefaults.textContentColor,
            tonalElevation = AlertDialogDefaults.TonalElevation,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(MR.strings.pref_library_update_time),
                        style = MaterialTheme.typography.titleMedium,
                        color = PreferenceDialogDefaults.titleContentColor,
                    )
                    IconButton(onClick = { showInput = !showInput }) {
                        Icon(
                            imageVector = if (showInput) {
                                MaterialSymbols.Rounded.Schedule
                            } else {
                                MaterialSymbols.Rounded.Edit
                            },
                            contentDescription = stringResource(
                                if (showInput) {
                                    MR.strings.update_time_switch_to_picker
                                } else {
                                    MR.strings.update_time_switch_to_input
                                },
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (showInput) {
                    val inputColors = TimeInputDefaults.colors(
                        periodSelectorBorderColor = MaterialTheme.colorScheme.borderHairline,
                        periodSelectorSelectedContainerColor = MaterialTheme.colorScheme.primary,
                        periodSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                        periodSelectorContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        periodSelectorContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        timeTextFieldColors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.primary,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            focusedTextColor = MaterialTheme.colorScheme.onPrimary,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                    TimeInput(state = state, colors = inputColors)
                } else {
                    val pickerColors = TimePickerDefaults.colors(
                        clockDialColor = MaterialTheme.colorScheme.surfaceContainer,
                        selectorColor = MaterialTheme.colorScheme.primary,
                        clockDialSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                        clockDialContentColor = MaterialTheme.colorScheme.onSurface,
                        periodSelectorBorderColor = MaterialTheme.colorScheme.borderHairline,
                        periodSelectorSelectedContainerColor = MaterialTheme.colorScheme.primary,
                        periodSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                        periodSelectorContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        periodSelectorContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        timeSelectorSelectedContainerColor = MaterialTheme.colorScheme.primary,
                        timeSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                        timeSelectorContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        timeSelectorContentColor = MaterialTheme.colorScheme.onSurface,
                    )
                    TimePicker(state = state, colors = pickerColors)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            onSelectFlexible()
                            onDismissRequest()
                        },
                        colors = PreferenceDialogDefaults.dismissButtonColors(),
                    ) {
                        Text(text = stringResource(MR.strings.update_time_flexible))
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = onDismissRequest,
                        colors = PreferenceDialogDefaults.dismissButtonColors(),
                    ) {
                        Text(text = stringResource(MR.strings.action_cancel))
                    }
                    TextButton(
                        onClick = {
                            onConfirm(state.hour * 60 + state.minute)
                            onDismissRequest()
                        },
                        colors = PreferenceDialogDefaults.confirmButtonColors(),
                    ) {
                        Text(text = stringResource(MR.strings.action_ok))
                    }
                }
            }
        }
    }
}

private fun resolveIs24Hour(
    timeFormat: TimeFormat,
    locale: Locale,
    is24HourSystem: Boolean,
): Boolean = when (timeFormat) {
    TimeFormat.FOLLOW_LANGUAGE -> {
        val pattern = DateTimeFormatterBuilder.getLocalizedDateTimePattern(
            null,
            FormatStyle.SHORT,
            IsoChronology.INSTANCE,
            locale,
        )
        pattern.contains('H') || pattern.contains('k')
    }
    TimeFormat.FOLLOW_SYSTEM -> is24HourSystem
    TimeFormat.HOURS_24 -> true
    TimeFormat.HOURS_12 -> false
}
