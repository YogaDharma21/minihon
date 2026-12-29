package eu.kanade.presentation.more.settings.screen.about

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.ScrollChromeScaffold
import eu.kanade.presentation.more.settings.SettingsHubRow
import eu.kanade.presentation.more.settings.SettingsSectionList
import eu.kanade.presentation.more.settings.withSettingsBottomPadding
import eu.kanade.presentation.util.LocalBackPress
import eu.kanade.presentation.util.Screen
import eu.kanade.presentation.util.rememberIs24HourSystem
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.updater.RELEASE_URL
import eu.kanade.tachiyomi.ui.more.NewUpdateScreen
import eu.kanade.tachiyomi.util.lang.toDateTimestampString
import eu.kanade.tachiyomi.util.system.copyToClipboard
import eu.kanade.tachiyomi.util.system.isFossBuildType
import eu.kanade.tachiyomi.util.system.isNightlyBuildType
import eu.kanade.tachiyomi.util.system.toast
import eu.kanade.tachiyomi.util.system.updaterEnabled
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import logcat.LogPriority
import mihon.app.di.appGraph
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.OpenInNew
import mihon.icons.simpleicons.Discord
import mihon.icons.simpleicons.Facebook
import mihon.icons.simpleicons.Reddit
import mihon.icons.simpleicons.SimpleIcons
import mihon.icons.simpleicons.X
import tachiyomi.core.common.Constants
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.release.interactor.GetApplicationRelease
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.tabular
import java.util.Locale
import kotlin.time.Instant

object AboutScreen : Screen() {

    @Composable
    override fun Content() {
        val scope = rememberCoroutineScope()
        val context = LocalContext.current
        val uriHandler = LocalUriHandler.current
        val navigator = LocalNavigator.currentOrThrow
        val handleBack = LocalBackPress.current ?: { if (navigator.canPop) navigator.pop() }
        val crashLogUtil = remember { context.appGraph.crashLogUtil }
        val is24HourSystem = rememberIs24HourSystem()
        val metadata = remember {
            resolveAboutBuildMetadata(
                isDebug = BuildConfig.DEBUG,
                isNightly = isNightlyBuildType,
                isFoss = isFossBuildType,
                versionName = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE,
                commitSha = BuildConfig.COMMIT_SHA,
                commitCount = BuildConfig.COMMIT_COUNT,
            )
        }
        val buildTime = remember(is24HourSystem) { getFormattedBuildTime(context) }

        var updateState by remember { mutableStateOf(AboutUpdateState.Idle) }
        var copied by remember { mutableStateOf(false) }

        LaunchedEffect(copied) {
            if (copied) {
                delay(1800L)
                copied = false
            }
        }

        val palette = rememberAboutPalette()
        val entries = remember(metadata, updaterEnabled) {
            buildAboutRows(metadata = metadata, updaterEnabled = updaterEnabled)
        }

        ScrollChromeScaffold(
            topBar = {
                AppBar(
                    title = stringResource(MR.strings.pref_category_about),
                    navigateUp = handleBack,
                )
            },
        ) { contentPadding ->
            ScrollbarLazyColumn(
                contentPadding = remember(contentPadding) { contentPadding.withSettingsBottomPadding() },
            ) {
                item(key = "identity_header") {
                    AboutIdentityHeader(
                        metadata = metadata,
                        buildTime = buildTime,
                    )
                }

                item(key = "about_rows") {
                    SettingsSectionList(items = entries) { entry ->
                        AboutListRow(
                            entry = entry,
                            updateState = updateState,
                            copied = copied,
                            palette = palette,
                            onCheckUpdates = {
                                if (updateState != AboutUpdateState.Checking) {
                                    scope.launch {
                                        updateState = AboutUpdateState.Checking
                                        val outcome = checkVersion(
                                            context = context,
                                            onAvailableUpdate = { result ->
                                                val updateScreen = NewUpdateScreen(
                                                    versionName = result.release.version,
                                                    changelogInfo = result.release.info,
                                                    releaseLink = result.release.releaseLink,
                                                    downloadLink = result.release.downloadLink,
                                                )
                                                navigator.push(updateScreen)
                                            },
                                        )
                                        updateState = resolveAboutUpdateState(outcome)
                                    }
                                }
                            },
                            onCopyDebugInfo = {
                                val deviceInfo = crashLogUtil.getDebugInfo()
                                context.copyToClipboard("Debug information", deviceInfo)
                                copied = true
                            },
                            onOpenUrl = uriHandler::openUri,
                            onOpenLicenses = { navigator.push(OpenSourceLicensesScreen()) },
                        )
                    }
                }

                item(key = "social_footer") {
                    Spacer(modifier = Modifier.height(24.dp))
                    AboutSocialFooter(onOpenUrl = uriHandler::openUri)
                }
            }
        }
    }

    /**
     * Checks version and shows a user prompt if an update is available.
     */
    private suspend fun checkVersion(
        context: Context,
        onAvailableUpdate: (GetApplicationRelease.Result.NewUpdate) -> Unit,
    ): AboutUpdateOutcome {
        val updateChecker = context.appGraph.updateChecker
        return withContext(Dispatchers.Main) {
            try {
                when (val result = updateChecker.checkForUpdate(forceCheck = true)) {
                    is GetApplicationRelease.Result.NewUpdate -> {
                        onAvailableUpdate(result)
                        AboutUpdateOutcome.NewUpdate
                    }
                    is GetApplicationRelease.Result.NoNewUpdate -> {
                        context.toast(MR.strings.update_check_no_new_updates)
                        AboutUpdateOutcome.NoNewUpdate
                    }
                    is GetApplicationRelease.Result.OsTooOld -> {
                        context.toast(MR.strings.update_check_eol)
                        AboutUpdateOutcome.OsTooOld
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                context.toast(e.message)
                logcat(LogPriority.ERROR, e)
                AboutUpdateOutcome.Error
            }
        }
    }

    fun getVersionName(buildTime: String?): String {
        return when {
            BuildConfig.DEBUG -> {
                "Debug ${BuildConfig.COMMIT_SHA}".let {
                    if (buildTime != null) {
                        "$it ($buildTime)"
                    } else {
                        it
                    }
                }
            }
            isNightlyBuildType -> {
                "Nightly r${BuildConfig.COMMIT_COUNT}".let {
                    if (buildTime != null) {
                        "$it (${BuildConfig.COMMIT_SHA}, $buildTime)"
                    } else {
                        "$it (${BuildConfig.COMMIT_SHA})"
                    }
                }
            }
            else -> {
                val channel = if (isFossBuildType) "FOSS" else "Stable"
                "$channel v${BuildConfig.VERSION_NAME}".let {
                    if (buildTime != null) {
                        "$it ($buildTime)"
                    } else {
                        it
                    }
                }
            }
        }
    }

    internal fun getFormattedBuildTime(context: Context): String {
        return try {
            val uiPreferences = context.appGraph.uiPreferences
            Instant.parse(BuildConfig.BUILD_TIME)
                .toLocalDateTime(TimeZone.currentSystemDefault())
                .toDateTimestampString(
                    UiPreferences.dateTimeFormat(
                        uiPreferences.dateFormat.get(),
                        uiPreferences.timeFormat.get(),
                        Locale.getDefault(),
                        DateFormat.is24HourFormat(context),
                    ),
                )
        } catch (_: Exception) {
            BuildConfig.BUILD_TIME
        }
    }
}

private data class AboutPalette(
    val emerald: Color,
    val crimson: Color,
)

@Composable
private fun rememberAboutPalette(): AboutPalette {
    val colorScheme = MaterialTheme.colorScheme
    return remember(colorScheme) {
        AboutPalette(
            emerald = colorScheme.emerald,
            crimson = colorScheme.crimson,
        )
    }
}

@Composable
private fun AboutIdentityHeader(
    metadata: AboutBuildMetadata,
    buildTime: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_mihon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(34.dp),
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = stringResource(MR.strings.app_name),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 26.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = (-0.5).sp,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )

        Text(
            text = "${metadata.versionLine} · ${metadata.channelLabel}",
            style = MaterialTheme.typography.tabular.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
            ),
            color = MaterialTheme.colorScheme.subtle,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )

        Text(
            text = buildTime,
            style = MaterialTheme.typography.tabular.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
            ),
            color = MaterialTheme.colorScheme.subtle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

private sealed interface AboutRowEntry {
    data object Updates : AboutRowEntry
    data class DebugInfo(val commitSha: String) : AboutRowEntry
    data class WhatsNew(val releaseTag: String) : AboutRowEntry
    data object Licenses : AboutRowEntry
    data object PrivacyPolicy : AboutRowEntry
    data object Website : AboutRowEntry
    data object GitHub : AboutRowEntry
}

private fun buildAboutRows(
    metadata: AboutBuildMetadata,
    updaterEnabled: Boolean,
): List<AboutRowEntry> {
    return buildList {
        if (updaterEnabled) {
            add(AboutRowEntry.Updates)
        }
        add(AboutRowEntry.DebugInfo(metadata.commitSha))
        if (shouldShowWhatsNew(BuildConfig.DEBUG)) {
            add(AboutRowEntry.WhatsNew(metadata.releaseTag))
        }
        add(AboutRowEntry.Licenses)
        add(AboutRowEntry.PrivacyPolicy)
        add(AboutRowEntry.Website)
        add(AboutRowEntry.GitHub)
    }
}

@Composable
private fun AboutListRow(
    entry: AboutRowEntry,
    updateState: AboutUpdateState,
    copied: Boolean,
    palette: AboutPalette,
    onCheckUpdates: () -> Unit,
    onCopyDebugInfo: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenLicenses: () -> Unit,
) {
    when (entry) {
        AboutRowEntry.Updates -> {
            val (statusText, statusColor) = when (updateState) {
                AboutUpdateState.Idle -> {
                    stringResource(MR.strings.about_tap_to_check) to MaterialTheme.colorScheme.subtle
                }
                AboutUpdateState.Checking -> {
                    stringResource(MR.strings.about_checking_updates) to MaterialTheme.colorScheme.subtle
                }
                AboutUpdateState.UpToDate -> {
                    stringResource(MR.strings.about_up_to_date) to palette.emerald
                }
                AboutUpdateState.OsTooOld -> {
                    stringResource(MR.strings.about_os_unsupported) to palette.crimson
                }
                AboutUpdateState.Error -> {
                    stringResource(MR.strings.about_update_check_failed) to palette.crimson
                }
            }
            SettingsHubRow(
                title = stringResource(MR.strings.about_updates_label),
                onClick = { if (updateState != AboutUpdateState.Checking) onCheckUpdates() },
                trailingContent = {
                    if (updateState == AboutUpdateState.Checking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 1.8.dp,
                            color = MaterialTheme.colorScheme.subtle,
                        )
                    } else {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = statusColor,
                            maxLines = 1,
                        )
                    }
                },
            )
        }
        is AboutRowEntry.DebugInfo -> {
            SettingsHubRow(
                title = if (copied) {
                    stringResource(MR.strings.about_copied_debug_info)
                } else {
                    stringResource(MR.strings.about_copy_debug_info)
                },
                onClick = onCopyDebugInfo,
                trailingContent = {
                    Text(
                        text = entry.commitSha,
                        style = MaterialTheme.typography.tabular.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                        ),
                        color = if (copied) palette.emerald else MaterialTheme.colorScheme.subtle,
                        maxLines = 1,
                    )
                },
            )
        }
        is AboutRowEntry.WhatsNew -> {
            SettingsHubRow(
                title = stringResource(MR.strings.whats_new),
                trailingContent = {
                    Text(
                        text = entry.releaseTag,
                        style = MaterialTheme.typography.tabular.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                        ),
                        color = MaterialTheme.colorScheme.subtle,
                        maxLines = 1,
                    )
                },
                onClick = { onOpenUrl(RELEASE_URL) },
            )
        }
        AboutRowEntry.Licenses -> {
            SettingsHubRow(
                title = stringResource(MR.strings.licenses),
                onClick = onOpenLicenses,
            )
        }
        AboutRowEntry.PrivacyPolicy -> {
            SettingsHubRow(
                title = stringResource(MR.strings.privacy_policy),
                trailingContent = { ExternalLinkTrailingIcon() },
                onClick = { onOpenUrl("https://mihon.app/privacy/") },
            )
        }
        AboutRowEntry.Website -> {
            SettingsHubRow(
                title = stringResource(MR.strings.website),
                trailingContent = {
                    Text(
                        text = "mihon.app",
                        style = MaterialTheme.typography.tabular.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                        ),
                        color = MaterialTheme.colorScheme.subtle,
                        maxLines = 1,
                    )
                },
                onClick = { onOpenUrl("https://mihon.app") },
            )
        }
        AboutRowEntry.GitHub -> {
            SettingsHubRow(
                title = "GitHub",
                trailingContent = {
                    Text(
                        text = "github.com/mihonapp",
                        style = MaterialTheme.typography.tabular.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                        ),
                        color = MaterialTheme.colorScheme.subtle,
                        maxLines = 1,
                    )
                },
                onClick = { onOpenUrl("https://github.com/mihonapp") },
            )
        }
    }
}

private data class AboutSocialLink(
    val label: String,
    val icon: ImageVector,
    val url: String,
)

private val AboutSocialLinks = listOf(
    AboutSocialLink("Discord", SimpleIcons.Discord, Constants.URL_DISCORD),
    AboutSocialLink("X", SimpleIcons.X, "https://x.com/mihonapp"),
    AboutSocialLink("Facebook", SimpleIcons.Facebook, "https://facebook.com/mihonapp"),
    AboutSocialLink("Reddit", SimpleIcons.Reddit, "https://www.reddit.com/r/mihonapp"),
)

@Composable
private fun AboutSocialFooter(
    onOpenUrl: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AboutSocialLinks.fastForEach { social ->
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clickable { onOpenUrl(social.url) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = social.icon,
                    contentDescription = social.label,
                    tint = MaterialTheme.colorScheme.subtle,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun ExternalLinkTrailingIcon() {
    Icon(
        imageVector = MaterialSymbols.AutoMirroredRounded.OpenInNew,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.subtle,
        modifier = Modifier.size(16.dp),
    )
}
