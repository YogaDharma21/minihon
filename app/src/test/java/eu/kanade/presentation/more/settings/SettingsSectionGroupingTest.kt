package eu.kanade.presentation.more.settings

import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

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
}
