package eu.kanade.presentation.more.settings.screen.about

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.ScrollChromeScaffold
import eu.kanade.presentation.more.settings.MatteGroupedCard
import eu.kanade.presentation.more.settings.SettingsHubRow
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
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.Code
import mihon.icons.materialsymbols.rounded.ContentCopy
import mihon.icons.materialsymbols.rounded.Newspaper
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.Refresh
import mihon.icons.materialsymbols.rounded.VerifiedUser
import mihon.icons.simpleicons.Discord
import mihon.icons.simpleicons.Facebook
import mihon.icons.simpleicons.Github
import mihon.icons.simpleicons.Reddit
import mihon.icons.simpleicons.SimpleIcons
import mihon.icons.simpleicons.X
import tachiyomi.core.common.Constants
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.release.interactor.GetApplicationRelease
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.steelBlue
import tachiyomi.presentation.core.theme.subtle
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
        val docItems = remember(metadata) { buildAboutDocItems(metadata) }
        val communityRows = remember { buildAboutCommunityRows() }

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
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "bento_header") {
                    AboutBentoHeader(
                        metadata = metadata,
                        buildTime = buildTime,
                        updaterEnabled = updaterEnabled,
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
                    )
                }

                item(key = "docs_card") {
                    MatteGroupedCard(items = docItems) { item ->
                        AboutDocRow(
                            item = item,
                            palette = palette,
                            onOpenUrl = uriHandler::openUri,
                            onOpenLicenses = { navigator.push(OpenSourceLicensesScreen()) },
                        )
                    }
                }

                item(key = "community_card") {
                    MatteGroupedCard(
                        items = communityRows,
                        footer = {
                            AboutCommunityFooter(
                                dividerColor = palette.divider,
                                onOpenUrl = uriHandler::openUri,
                            )
                        },
                    ) { item ->
                        SettingsHubRow(
                            title = when (item) {
                                AboutCommunityRow.Website -> stringResource(MR.strings.website)
                                AboutCommunityRow.GitHub -> "GitHub"
                            },
                            subtitle = item.subtitle,
                            icon = item.icon,
                            onClick = { uriHandler.openUri(item.url) },
                            showChevron = false,
                            trailingContent = { ExternalLinkTrailingIcon() },
                        )
                    }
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
    val steelBlue: Color,
    val hairline: Color,
    val divider: Color,
)

@Composable
private fun rememberAboutPalette(): AboutPalette {
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val colorScheme = MaterialTheme.colorScheme
    return remember(isLight, colorScheme) {
        if (isLight) {
            AboutPalette(
                emerald = Color(0xFF4F7357),
                crimson = Color(0xFFA2544A),
                steelBlue = Color(0xFF5C6B7A),
                hairline = Color(0xFF151514).copy(alpha = 0.09f),
                divider = Color(0xFF151514).copy(alpha = 0.06f),
            )
        } else {
            AboutPalette(
                emerald = colorScheme.emerald,
                crimson = colorScheme.crimson,
                steelBlue = colorScheme.steelBlue,
                hairline = colorScheme.borderHairline,
                divider = Color(0x0AFFFFFF),
            )
        }
    }
}

@Composable
private fun AboutBentoHeader(
    metadata: AboutBuildMetadata,
    buildTime: String,
    updaterEnabled: Boolean,
    updateState: AboutUpdateState,
    copied: Boolean,
    palette: AboutPalette,
    onCheckUpdates: () -> Unit,
    onCopyDebugInfo: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AboutIdentityCard(
            metadata = metadata,
            hairline = palette.hairline,
            modifier = Modifier
                .weight(1.15f)
                .fillMaxHeight(),
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (updaterEnabled) {
                val (statusText, statusColor) = when (updateState) {
                    AboutUpdateState.Idle -> {
                        stringResource(MR.strings.about_tap_to_check) to MaterialTheme.colorScheme.onSurface
                    }
                    AboutUpdateState.Checking -> {
                        stringResource(MR.strings.about_checking_updates) to MaterialTheme.colorScheme.onSurfaceVariant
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

                AboutUtilityTile(
                    label = stringResource(MR.strings.about_updates_label),
                    primaryText = statusText,
                    subtext = buildTime,
                    hairline = palette.hairline,
                    primaryColor = statusColor,
                    enabled = updateState != AboutUpdateState.Checking,
                    onClick = onCheckUpdates,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    trailingIcon = {
                        if (updateState == AboutUpdateState.Checking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = MaterialSymbols.Rounded.Refresh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    },
                )
            }

            AboutUtilityTile(
                label = stringResource(MR.strings.about_diagnostics_label),
                primaryText = if (copied) {
                    stringResource(MR.strings.about_copied_debug_info)
                } else {
                    stringResource(MR.strings.about_copy_debug_info)
                },
                subtext = if (updaterEnabled) metadata.commitSha else "${metadata.commitSha}\n$buildTime",
                subtextMaxLines = if (updaterEnabled) 2 else 3,
                hairline = palette.hairline,
                primaryColor = if (copied) palette.emerald else MaterialTheme.colorScheme.onSurface,
                onClick = onCopyDebugInfo,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                trailingIcon = {
                    Icon(
                        imageVector = if (copied) {
                            MaterialSymbols.Rounded.Check
                        } else {
                            MaterialSymbols.Rounded.ContentCopy
                        },
                        contentDescription = null,
                        tint = if (copied) palette.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                },
            )
        }
    }
}

@Composable
private fun AboutIdentityCard(
    metadata: AboutBuildMetadata,
    hairline: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, hairline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, hairline),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_mihon),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(MR.strings.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = metadata.versionLine,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, hairline),
                ) {
                    Text(
                        text = metadata.channelLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutUtilityTile(
    label: String,
    primaryText: String,
    subtext: String,
    hairline: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    subtextMaxLines: Int = 2,
    primaryColor: Color = MaterialTheme.colorScheme.onSurface,
    trailingIcon: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, hairline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label.uppercase(),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                trailingIcon()
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = primaryText,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = primaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = subtext,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum",
                        fontSize = 11.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = subtextMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private sealed interface AboutDocItem {
    data class WhatsNew(val releaseTag: String) : AboutDocItem
    data object Licenses : AboutDocItem
    data object PrivacyPolicy : AboutDocItem
}

private fun buildAboutDocItems(metadata: AboutBuildMetadata): List<AboutDocItem> {
    return buildList {
        if (shouldShowWhatsNew(BuildConfig.DEBUG)) {
            add(AboutDocItem.WhatsNew(metadata.releaseTag))
        }
        add(AboutDocItem.Licenses)
        add(AboutDocItem.PrivacyPolicy)
    }
}

@Composable
private fun AboutDocRow(
    item: AboutDocItem,
    palette: AboutPalette,
    onOpenUrl: (String) -> Unit,
    onOpenLicenses: () -> Unit,
) {
    when (item) {
        is AboutDocItem.WhatsNew -> {
            SettingsHubRow(
                title = stringResource(MR.strings.whats_new),
                subtitle = null,
                icon = MaterialSymbols.Rounded.Newspaper,
                iconTint = palette.steelBlue,
                iconContainerColor = palette.steelBlue.copy(alpha = 0.12f),
                iconBorderColor = palette.steelBlue.copy(alpha = 0.22f),
                showChevron = false,
                trailingContent = {
                    Text(
                        text = item.releaseTag,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                },
                onClick = { onOpenUrl(RELEASE_URL) },
            )
        }
        AboutDocItem.Licenses -> {
            SettingsHubRow(
                title = stringResource(MR.strings.licenses),
                subtitle = null,
                icon = MaterialSymbols.Rounded.Code,
                onClick = onOpenLicenses,
            )
        }
        AboutDocItem.PrivacyPolicy -> {
            SettingsHubRow(
                title = stringResource(MR.strings.privacy_policy),
                subtitle = null,
                icon = MaterialSymbols.Rounded.VerifiedUser,
                iconTint = palette.emerald,
                iconContainerColor = palette.emerald.copy(alpha = 0.12f),
                iconBorderColor = palette.emerald.copy(alpha = 0.22f),
                showChevron = false,
                trailingContent = { ExternalLinkTrailingIcon() },
                onClick = { onOpenUrl("https://mihon.app/privacy/") },
            )
        }
    }
}

private sealed class AboutCommunityRow(
    val subtitle: String,
    val icon: ImageVector,
    val url: String,
) {
    data object Website : AboutCommunityRow(
        subtitle = "mihon.app",
        icon = MaterialSymbols.Rounded.Public,
        url = "https://mihon.app",
    )

    data object GitHub : AboutCommunityRow(
        subtitle = "github.com/mihonapp",
        icon = SimpleIcons.Github,
        url = "https://github.com/mihonapp",
    )
}

private fun buildAboutCommunityRows(): List<AboutCommunityRow> = listOf(
    AboutCommunityRow.Website,
    AboutCommunityRow.GitHub,
)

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
private fun AboutCommunityFooter(
    dividerColor: Color,
    onOpenUrl: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        AboutSocialLinks.fastForEachIndexed { index, social ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 48.dp)
                    .clickable { onOpenUrl(social.url) }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = social.icon,
                    contentDescription = social.label,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (index < AboutSocialLinks.lastIndex) {
                VerticalDivider(
                    thickness = 1.dp,
                    color = dividerColor,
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
        modifier = Modifier.size(18.dp),
    )
}
