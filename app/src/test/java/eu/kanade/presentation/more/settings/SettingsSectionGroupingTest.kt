package eu.kanade.presentation.more.settings

import androidx.compose.ui.graphics.Color
import eu.kanade.presentation.more.DownloadQueueVisualStyle
import eu.kanade.presentation.more.resolveDownloadQueueVisualStyle
import eu.kanade.presentation.more.settings.screen.SettingsAdvancedScreen
import eu.kanade.presentation.more.settings.screen.SettingsAppearanceScreen
import eu.kanade.presentation.more.settings.screen.SettingsBrowseScreen
import eu.kanade.presentation.more.settings.screen.SettingsDataScreen
import eu.kanade.presentation.more.settings.screen.SettingsDownloadScreen
import eu.kanade.presentation.more.settings.screen.SettingsLibraryScreen
import eu.kanade.presentation.more.settings.screen.SettingsMainScreen
import eu.kanade.presentation.more.settings.screen.SettingsReaderScreen
import eu.kanade.presentation.more.settings.screen.SettingsSecurityScreen
import eu.kanade.presentation.more.settings.screen.SettingsTrackingScreen
import eu.kanade.presentation.more.settings.screen.about.AboutScreen
import eu.kanade.tachiyomi.ui.more.DownloadQueueState
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.i18n.MR

class SettingsSectionGroupingTest {

    @Test
    fun `settings main sections have expected count and ordering`() {
        val sections = partitionSettingsMainSections()

        sections.size shouldBe 3
        sections.map { it.section } shouldContainExactly listOf(
            SettingsCategorySection.Core,
            SettingsCategorySection.ServicesAndSources,
            SettingsCategorySection.System,
        )
    }

    @Test
    fun `settings main sections cover all 10 items without duplicates or omissions`() {
        val sections = partitionSettingsMainSections()

        sections[0].items shouldContainExactly listOf(
            SettingsMainDestination.Appearance,
            SettingsMainDestination.Library,
            SettingsMainDestination.Reader,
            SettingsMainDestination.Downloads,
        )
        sections[1].items shouldContainExactly listOf(
            SettingsMainDestination.Tracking,
            SettingsMainDestination.Browse,
            SettingsMainDestination.DataAndStorage,
        )
        sections[2].items shouldContainExactly listOf(
            SettingsMainDestination.Security,
            SettingsMainDestination.Advanced,
            SettingsMainDestination.About,
        )

        val flattened = sections.flatMap { it.items }
        flattened.size shouldBe 10
        flattened.distinct().size shouldBe 10
        flattened.toSet() shouldBe SettingsMainDestination.entries.toSet()
    }

    @Test
    fun `more screen stacks have expected count, ordering, and complete coverage`() {
        val sections = partitionMoreHubSections()

        sections.size shouldBe 4
        sections.map { it.section } shouldContainExactly listOf(
            SettingsCategorySection.Core,
            SettingsCategorySection.ServicesAndSources,
            SettingsCategorySection.System,
            SettingsCategorySection.Resources,
        )

        val settingsEntries = sections
            .take(3)
            .flatMap { it.items }
            .filterIsInstance<MoreHubEntry.Settings>()
            .map { it.destination }
        settingsEntries.size shouldBe 10
        settingsEntries.distinct().size shouldBe 10
        settingsEntries.toSet() shouldBe SettingsMainDestination.entries.toSet()

        val resourceEntries = sections[3].items
            .filterIsInstance<MoreHubEntry.Resource>()
            .map { it.resource }
        resourceEntries shouldContainExactly listOf(
            MoreResourceItem.SupportUs,
            MoreResourceItem.Help,
        )

        val allItems = sections.flatMap { it.items }
        allItems.size shouldBe 12
        allItems.distinct().size shouldBe 12
    }

    @Test
    fun `findSectionItemIndex accounts for headers and inter-section spacers across all 3 sections`() {
        val sections = partitionSettingsMainSections()

        // Core: header at 0, items at 1..4, spacer at 5
        findSectionItemIndex(sections, SettingsAppearanceScreen::class) shouldBe 1
        findSectionItemIndex(sections, SettingsLibraryScreen::class) shouldBe 2
        findSectionItemIndex(sections, SettingsReaderScreen::class) shouldBe 3
        findSectionItemIndex(sections, SettingsDownloadScreen::class) shouldBe 4

        // Services & Sources: header at 6, items at 7..9, spacer at 10
        findSectionItemIndex(sections, SettingsTrackingScreen::class) shouldBe 7
        findSectionItemIndex(sections, SettingsBrowseScreen::class) shouldBe 8
        findSectionItemIndex(sections, SettingsDataScreen::class) shouldBe 9

        // System: header at 11, items at 12..14
        findSectionItemIndex(sections, SettingsSecurityScreen::class) shouldBe 12
        findSectionItemIndex(sections, SettingsAdvancedScreen::class) shouldBe 13
        findSectionItemIndex(sections, AboutScreen::class) shouldBe 14

        // Unmatched screen returns -1
        findSectionItemIndex(sections, SettingsMainScreen::class) shouldBe -1
    }

    @Test
    fun `more utility items have expected order and resource mappings`() {
        MoreUtilityItem.entries shouldContainExactly listOf(
            MoreUtilityItem.DownloadQueue,
            MoreUtilityItem.Categories,
            MoreUtilityItem.Statistics,
        )

        MoreUtilityItem.DownloadQueue.titleRes shouldBe MR.strings.label_download_queue
        MoreUtilityItem.DownloadQueue.subtitleRes shouldBe null

        MoreUtilityItem.Categories.titleRes shouldBe MR.strings.categories
        MoreUtilityItem.Categories.subtitleRes shouldBe MR.strings.pref_categories_summary

        MoreUtilityItem.Statistics.titleRes shouldBe MR.strings.label_stats
        MoreUtilityItem.Statistics.subtitleRes shouldBe MR.strings.pref_stats_summary
    }

    @Test
    fun `download queue presentation maps stopped, paused, and downloading states`() {
        resolveDownloadQueuePresentation(DownloadQueueState.Stopped) shouldBe DownloadQueuePresentation(
            tone = DownloadQueueTone.Neutral,
            pillCount = null,
            subtitle = DownloadQueueSubtitle.Text(MR.strings.pref_download_queue_idle),
        ).also {
            it.showPill shouldBe false
            it.pillText shouldBe null
        }

        resolveDownloadQueuePresentation(DownloadQueueState.Paused(0)) shouldBe DownloadQueuePresentation(
            tone = DownloadQueueTone.Amber,
            pillCount = null,
            subtitle = DownloadQueueSubtitle.Text(MR.strings.paused),
        ).also {
            it.showPill shouldBe false
            it.pillText shouldBe null
        }

        resolveDownloadQueuePresentation(DownloadQueueState.Paused(4)) shouldBe DownloadQueuePresentation(
            tone = DownloadQueueTone.Amber,
            pillCount = 4,
            subtitle = DownloadQueueSubtitle.FormattedPlural(
                formatRes = MR.strings.pref_download_queue_paused_summary,
                countRes = MR.plurals.download_queue_summary,
                count = 4,
            ),
        ).also {
            it.showPill shouldBe true
            it.pillText shouldBe "4"
        }

        resolveDownloadQueuePresentation(DownloadQueueState.Downloading(12)) shouldBe DownloadQueuePresentation(
            tone = DownloadQueueTone.Emerald,
            pillCount = 12,
            subtitle = DownloadQueueSubtitle.Plural(
                res = MR.plurals.download_queue_summary,
                count = 12,
            ),
        ).also {
            it.showPill shouldBe true
            it.pillText shouldBe "12"
        }
    }

    @Test
    fun `download queue visual styles use borderless icon wells and retain pill borders`() {
        val onSurface = Color(0xFFF4F4F2)
        val surfaceInset = Color(0x09FFFFFF)
        val emerald = Color(0xFFA9BFA9)
        val amber = Color(0xFFD2BD93)

        resolveDownloadQueueVisualStyle(
            tone = DownloadQueueTone.Neutral,
            onSurface = onSurface,
            surfaceInset = surfaceInset,
            emerald = emerald,
            amber = amber,
        ) shouldBe DownloadQueueVisualStyle(
            iconTint = onSurface,
            iconContainerColor = surfaceInset,
            iconBorderColor = null,
            pillBorderColor = null,
        )

        resolveDownloadQueueVisualStyle(
            tone = DownloadQueueTone.Emerald,
            onSurface = onSurface,
            surfaceInset = surfaceInset,
            emerald = emerald,
            amber = amber,
        ) shouldBe DownloadQueueVisualStyle(
            iconTint = emerald,
            iconContainerColor = emerald.copy(alpha = 0.12f),
            iconBorderColor = null,
            pillBorderColor = emerald.copy(alpha = 0.18f),
        )

        resolveDownloadQueueVisualStyle(
            tone = DownloadQueueTone.Amber,
            onSurface = onSurface,
            surfaceInset = surfaceInset,
            emerald = emerald,
            amber = amber,
        ) shouldBe DownloadQueueVisualStyle(
            iconTint = amber,
            iconContainerColor = amber.copy(alpha = 0.12f),
            iconBorderColor = null,
            pillBorderColor = amber.copy(alpha = 0.18f),
        )
    }
}
