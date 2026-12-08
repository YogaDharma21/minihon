package eu.kanade.presentation.more.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import dev.icerock.moko.resources.PluralsResource
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.more.settings.screen.SettingsAdvancedScreen
import eu.kanade.presentation.more.settings.screen.SettingsAppearanceScreen
import eu.kanade.presentation.more.settings.screen.SettingsBrowseScreen
import eu.kanade.presentation.more.settings.screen.SettingsDataScreen
import eu.kanade.presentation.more.settings.screen.SettingsDownloadScreen
import eu.kanade.presentation.more.settings.screen.SettingsLibraryScreen
import eu.kanade.presentation.more.settings.screen.SettingsReaderScreen
import eu.kanade.presentation.more.settings.screen.SettingsSecurityScreen
import eu.kanade.presentation.more.settings.screen.SettingsTrackingScreen
import eu.kanade.presentation.more.settings.screen.about.AboutScreen
import eu.kanade.presentation.more.settings.widget.TextPreferenceWidget
import eu.kanade.tachiyomi.ui.more.DownloadQueueState
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.ChromeReaderMode
import mihon.icons.materialsymbols.automirroredrounded.Help
import mihon.icons.materialsymbols.automirroredrounded.Label
import mihon.icons.materialsymbols.rounded.Code
import mihon.icons.materialsymbols.rounded.CollectionsBookmark
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.Explore
import mihon.icons.materialsymbols.rounded.Info
import mihon.icons.materialsymbols.rounded.KeyboardArrowRight
import mihon.icons.materialsymbols.rounded.Palette
import mihon.icons.materialsymbols.rounded.QueryStats
import mihon.icons.materialsymbols.rounded.Security
import mihon.icons.materialsymbols.rounded.Storage
import mihon.icons.materialsymbols.rounded.Sync
import mihon.icons.materialsymbols.roundedfilled.VolunteerActivism
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.surfaceInset
import kotlin.reflect.KClass
import cafe.adriel.voyager.core.screen.Screen as VoyagerScreen

internal enum class SettingsCategorySection(
    val titleRes: StringResource,
) {
    Core(MR.strings.pref_section_core),
    ServicesAndSources(MR.strings.pref_section_services_sources),
    System(MR.strings.pref_section_system),
    Resources(MR.strings.pref_section_resources),
}

internal enum class SettingsMainDestination(
    val section: SettingsCategorySection,
    val titleRes: StringResource,
    val subtitleRes: StringResource?,
    val icon: ImageVector,
    val screen: VoyagerScreen,
) {
    Appearance(
        section = SettingsCategorySection.Core,
        titleRes = MR.strings.pref_category_appearance,
        subtitleRes = MR.strings.pref_appearance_summary,
        icon = MaterialSymbols.Rounded.Palette,
        screen = SettingsAppearanceScreen,
    ),
    Library(
        section = SettingsCategorySection.Core,
        titleRes = MR.strings.pref_category_library,
        subtitleRes = MR.strings.pref_library_summary,
        icon = MaterialSymbols.Rounded.CollectionsBookmark,
        screen = SettingsLibraryScreen,
    ),
    Reader(
        section = SettingsCategorySection.Core,
        titleRes = MR.strings.pref_category_reader,
        subtitleRes = MR.strings.pref_reader_summary,
        icon = MaterialSymbols.AutoMirroredRounded.ChromeReaderMode,
        screen = SettingsReaderScreen,
    ),
    Downloads(
        section = SettingsCategorySection.Core,
        titleRes = MR.strings.pref_category_downloads,
        subtitleRes = MR.strings.pref_downloads_summary,
        icon = MaterialSymbols.Rounded.Download,
        screen = SettingsDownloadScreen,
    ),
    Tracking(
        section = SettingsCategorySection.ServicesAndSources,
        titleRes = MR.strings.pref_category_tracking,
        subtitleRes = MR.strings.pref_tracking_summary,
        icon = MaterialSymbols.Rounded.Sync,
        screen = SettingsTrackingScreen,
    ),
    Browse(
        section = SettingsCategorySection.ServicesAndSources,
        titleRes = MR.strings.browse,
        subtitleRes = MR.strings.pref_browse_summary,
        icon = MaterialSymbols.Rounded.Explore,
        screen = SettingsBrowseScreen,
    ),
    DataAndStorage(
        section = SettingsCategorySection.ServicesAndSources,
        titleRes = MR.strings.label_data_storage,
        subtitleRes = MR.strings.pref_backup_summary,
        icon = MaterialSymbols.Rounded.Storage,
        screen = SettingsDataScreen,
    ),
    Security(
        section = SettingsCategorySection.System,
        titleRes = MR.strings.pref_category_security,
        subtitleRes = MR.strings.pref_security_summary,
        icon = MaterialSymbols.Rounded.Security,
        screen = SettingsSecurityScreen,
    ),
    Advanced(
        section = SettingsCategorySection.System,
        titleRes = MR.strings.pref_category_advanced,
        subtitleRes = MR.strings.pref_advanced_summary,
        icon = MaterialSymbols.Rounded.Code,
        screen = SettingsAdvancedScreen,
    ),
    About(
        section = SettingsCategorySection.System,
        titleRes = MR.strings.pref_category_about,
        subtitleRes = null,
        icon = MaterialSymbols.Rounded.Info,
        screen = AboutScreen,
    ),
}

internal enum class MoreResourceItem(
    val titleRes: StringResource,
    val icon: ImageVector,
) {
    SupportUs(
        titleRes = MR.strings.label_support_us,
        icon = MaterialSymbols.RoundedFilled.VolunteerActivism,
    ),
    Help(
        titleRes = MR.strings.label_help,
        icon = MaterialSymbols.AutoMirroredRounded.Help,
    ),
}

internal enum class MoreUtilityItem(
    val titleRes: StringResource,
    val subtitleRes: StringResource?,
    val icon: ImageVector,
) {
    DownloadQueue(
        titleRes = MR.strings.label_download_queue,
        subtitleRes = null,
        icon = MaterialSymbols.Rounded.Download,
    ),
    Categories(
        titleRes = MR.strings.categories,
        subtitleRes = MR.strings.pref_categories_summary,
        icon = MaterialSymbols.AutoMirroredRounded.Label,
    ),
    Statistics(
        titleRes = MR.strings.label_stats,
        subtitleRes = MR.strings.pref_stats_summary,
        icon = MaterialSymbols.Rounded.QueryStats,
    ),
}

internal enum class DownloadQueueTone {
    Neutral,
    Amber,
    Emerald,
}

internal sealed interface DownloadQueueSubtitle {
    data class Text(val res: StringResource) : DownloadQueueSubtitle
    data class Plural(val res: PluralsResource, val count: Int) : DownloadQueueSubtitle
    data class FormattedPlural(
        val formatRes: StringResource,
        val countRes: PluralsResource,
        val count: Int,
    ) : DownloadQueueSubtitle
}

internal data class DownloadQueuePresentation(
    val tone: DownloadQueueTone,
    val pillCount: Int?,
    val subtitle: DownloadQueueSubtitle,
) {
    val showPill: Boolean
        get() = pillCount != null

    val pillText: String?
        get() = pillCount?.toString()
}

internal fun resolveDownloadQueuePresentation(state: DownloadQueueState): DownloadQueuePresentation {
    return when (state) {
        DownloadQueueState.Stopped -> DownloadQueuePresentation(
            tone = DownloadQueueTone.Neutral,
            pillCount = null,
            subtitle = DownloadQueueSubtitle.Text(MR.strings.pref_download_queue_idle),
        )
        is DownloadQueueState.Paused -> {
            val count = state.pending.coerceAtLeast(0)
            if (count == 0) {
                DownloadQueuePresentation(
                    tone = DownloadQueueTone.Amber,
                    pillCount = null,
                    subtitle = DownloadQueueSubtitle.Text(MR.strings.paused),
                )
            } else {
                DownloadQueuePresentation(
                    tone = DownloadQueueTone.Amber,
                    pillCount = count,
                    subtitle = DownloadQueueSubtitle.FormattedPlural(
                        formatRes = MR.strings.pref_download_queue_paused_summary,
                        countRes = MR.plurals.download_queue_summary,
                        count = count,
                    ),
                )
            }
        }
        is DownloadQueueState.Downloading -> {
            val count = state.pending.coerceAtLeast(0)
            DownloadQueuePresentation(
                tone = DownloadQueueTone.Emerald,
                pillCount = count.takeIf { it > 0 },
                subtitle = if (count == 0) {
                    DownloadQueueSubtitle.Text(MR.strings.pref_download_queue_idle)
                } else {
                    DownloadQueueSubtitle.Plural(
                        res = MR.plurals.download_queue_summary,
                        count = count,
                    )
                },
            )
        }
    }
}

@Composable
internal fun DownloadQueueSubtitle.asString(): String {
    return when (this) {
        is DownloadQueueSubtitle.Text -> stringResource(res)
        is DownloadQueueSubtitle.Plural -> pluralStringResource(res, count = count, count)
        is DownloadQueueSubtitle.FormattedPlural -> stringResource(
            formatRes,
            pluralStringResource(countRes, count = count, count),
        )
    }
}

internal sealed interface MoreHubEntry {
    data class Settings(val destination: SettingsMainDestination) : MoreHubEntry
    data class Resource(val resource: MoreResourceItem) : MoreHubEntry
}

internal data class SettingsHubSection<out T>(
    val section: SettingsCategorySection,
    val items: List<T>,
)

internal fun partitionSettingsMainSections(): List<SettingsHubSection<SettingsMainDestination>> {
    val grouped = SettingsMainDestination.entries.groupBy { it.section }
    return SettingsCategorySection.entries.mapNotNull { section ->
        val items = grouped[section].orEmpty()
        if (items.isEmpty()) null else SettingsHubSection(section, items)
    }
}

internal fun partitionMoreHubSections(): List<SettingsHubSection<MoreHubEntry>> {
    val settingsSections = partitionSettingsMainSections().map { section ->
        SettingsHubSection(
            section = section.section,
            items = section.items.map { MoreHubEntry.Settings(it) },
        )
    }
    val resourcesSection = SettingsHubSection(
        section = SettingsCategorySection.Resources,
        items = MoreResourceItem.entries.map { MoreHubEntry.Resource(it) },
    )
    return settingsSections + resourcesSection
}

internal fun findSectionItemIndex(
    sections: List<SettingsHubSection<SettingsMainDestination>>,
    screenClass: KClass<out VoyagerScreen>,
): Int {
    var index = 0
    sections.forEachIndexed { sectionIndex, section ->
        index++ // header
        val matchOffset = section.items.indexOfFirst { it.screen::class == screenClass }
        if (matchOffset >= 0) {
            return index + matchOffset
        }
        index += section.items.size
        if (sectionIndex < sections.lastIndex) {
            index++ // spacer
        }
    }
    return -1
}

@Composable
internal fun SettingsMainDestination.subtitleText(): String? {
    return when (this) {
        SettingsMainDestination.About -> {
            "${stringResource(MR.strings.app_name)} ${AboutScreen.getVersionName(buildTime = null)}"
        }
        else -> subtitleRes?.let { stringResource(it) }
    }
}

internal val SettingsCardCornerRadius = 20.dp

@Composable
internal fun <T> MatteGroupedCard(
    items: List<T>,
    modifier: Modifier = Modifier,
    footer: (@Composable () -> Unit)? = null,
    itemContent: @Composable (T) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(SettingsCardCornerRadius),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
        modifier = modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column {
            items.fastForEachIndexed { index, item ->
                itemContent(item)
                if (index < items.lastIndex || footer != null) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = Color(0x0AFFFFFF),
                    )
                }
            }
            footer?.invoke()
        }
    }
}

@Composable
internal fun SettingsHubRow(
    title: String,
    subtitle: String?,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    iconContainerColor: Color = MaterialTheme.colorScheme.surfaceInset,
    iconBorderColor: Color? = null,
    titleMaxLines: Int = 2,
    trailingContent: (@Composable () -> Unit)? = null,
    showChevron: Boolean = true,
) {
    val widget: (@Composable () -> Unit)? = if (trailingContent != null || showChevron) {
        {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                trailingContent?.invoke()
                if (showChevron) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.subtle,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    } else {
        null
    }

    TextPreferenceWidget(
        modifier = modifier,
        title = title,
        subtitle = subtitle,
        icon = icon,
        iconTint = iconTint,
        iconContainerColor = iconContainerColor,
        iconBorderColor = iconBorderColor,
        titleMaxLines = titleMaxLines,
        widget = widget,
        onPreferenceClick = onClick,
    )
}
