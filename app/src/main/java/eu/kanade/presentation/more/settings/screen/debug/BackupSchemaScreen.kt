package eu.kanade.presentation.more.settings.screen.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.ScrollChromeScaffold
import eu.kanade.presentation.more.settings.widget.PrefsHorizontalPadding
import eu.kanade.presentation.more.settings.widget.PrefsVerticalPadding
import eu.kanade.presentation.more.settings.withSettingsBottomPadding
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.data.backup.models.Backup
import eu.kanade.tachiyomi.util.system.copyToClipboard
import kotlinx.serialization.protobuf.schema.ProtoBufSchemaGenerator
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.ContentCopy
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ObserveScrollChromeBoundary
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.tabular

class BackupSchemaScreen : Screen() {

    companion object {
        const val TITLE = "Backup file schema"
    }

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow

        val schema = remember { ProtoBufSchemaGenerator.generateSchemaText(Backup.serializer().descriptor) }
        val entries = remember(schema) { parseBackupSchemaLines(schema) }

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
                                        context.copyToClipboard(TITLE, schema)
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
                itemsIndexed(entries) { index, entry ->
                    when (entry) {
                        is SchemaLine.Field -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PrefsHorizontalPadding, vertical = PrefsVerticalPadding),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    text = entry.name,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.subtle,
                                )
                                Text(
                                    text = entry.descriptor,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.End,
                                    style = MaterialTheme.typography.tabular.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            if (index < entries.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = PrefsHorizontalPadding),
                                    thickness = 1.dp,
                                    color = MaterialTheme.colorScheme.borderHairline,
                                )
                            }
                        }
                        is SchemaLine.Header -> {
                            Text(
                                text = entry.text,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = PrefsHorizontalPadding,
                                        end = PrefsHorizontalPadding,
                                        top = 18.dp,
                                        bottom = 6.dp,
                                    ),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                ),
                                color = MaterialTheme.colorScheme.subtle,
                            )
                        }
                    }
                }
            }
        }
    }
}

private sealed interface SchemaLine {
    data class Header(val text: String) : SchemaLine
    data class Field(val name: String, val descriptor: String) : SchemaLine
}

private val SchemaFieldRegex = Regex(
    pattern = """^\s*(?:(repeated|optional|required)\s+)?(.+?)\s+([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(\d+)\s*;\s*$""",
)

private fun parseBackupSchemaLines(schema: String): List<SchemaLine> {
    return buildList {
        schema.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed == "}") return@forEach
            val match = SchemaFieldRegex.matchEntire(trimmed)
            if (match != null) {
                val cardinality = match.groupValues[1]
                val type = match.groupValues[2]
                val name = match.groupValues[3]
                val tag = match.groupValues[4]
                val descriptor = buildString {
                    append("tag ")
                    append(tag)
                    if (cardinality.isNotEmpty()) {
                        append(' ')
                        append(cardinality)
                    }
                    append(' ')
                    append(type)
                }
                add(SchemaLine.Field(name = name, descriptor = descriptor))
            } else {
                add(SchemaLine.Header(trimmed.removeSuffix("{").trim()))
            }
        }
    }
}
