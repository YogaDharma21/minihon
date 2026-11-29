package eu.kanade.presentation.more.settings

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test

class PreferenceGroupingTest {

    private fun item(title: String, visible: Boolean = true): Preference.PreferenceItem.TextPreference {
        return Preference.PreferenceItem.TextPreference(
            title = title,
            visible = visible,
        )
    }

    private fun group(
        title: String,
        visible: Boolean = true,
        items: List<Preference.PreferenceItem<out Any, out Any>>,
    ): Preference.PreferenceGroup {
        return Preference.PreferenceGroup(
            title = title,
            visible = visible,
            preferenceItems = items,
        )
    }

    @Test
    fun `consecutive ungrouped items coalesce into a single stack`() {
        val result = buildPreferenceContainers(
            listOf(
                item("Storage location"),
                item("Storage info"),
                item("Extra"),
            ),
        )

        result.size shouldBe 1
        val stack = result[0].shouldBeInstanceOf<PreferenceContainer.Stack>()
        stack.items.map { it.title } shouldBe listOf("Storage location", "Storage info", "Extra")
        stack.dividerCount shouldBe 2
    }

    @Test
    fun `preference group boundaries stay distinct`() {
        val result = buildPreferenceContainers(
            listOf(
                item("Top A"),
                item("Top B"),
                group("General", items = listOf(item("G1"), item("G2"))),
                group("Advanced", items = listOf(item("A1"))),
                item("Bottom A"),
                item("Bottom B"),
            ),
        )

        result.size shouldBe 4
        val topStack = result[0].shouldBeInstanceOf<PreferenceContainer.Stack>()
        topStack.items.map { it.title } shouldBe listOf("Top A", "Top B")

        val generalGroup = result[1].shouldBeInstanceOf<PreferenceContainer.Group>()
        generalGroup.title shouldBe "General"
        generalGroup.items.map { it.title } shouldBe listOf("G1", "G2")

        val advancedGroup = result[2].shouldBeInstanceOf<PreferenceContainer.Group>()
        advancedGroup.title shouldBe "Advanced"
        advancedGroup.items.map { it.title } shouldBe listOf("A1")

        val bottomStack = result[3].shouldBeInstanceOf<PreferenceContainer.Stack>()
        bottomStack.items.map { it.title } shouldBe listOf("Bottom A", "Bottom B")
    }

    @Test
    fun `groups with zero visible items are omitted`() {
        val result = buildPreferenceContainers(
            listOf(
                group("Hidden group", visible = false, items = listOf(item("X"))),
                group("All items hidden", visible = true, items = listOf(item("Y", visible = false))),
                group("Empty group", visible = true, items = emptyList()),
                group("Visible group", visible = true, items = listOf(item("Hidden", visible = false), item("Shown"))),
            ),
        )

        result.size shouldBe 1
        val visibleGroup = result[0].shouldBeInstanceOf<PreferenceContainer.Group>()
        visibleGroup.title shouldBe "Visible group"
        visibleGroup.items.map { it.title } shouldBe listOf("Shown")
        visibleGroup.dividerCount shouldBe 0
    }

    @Test
    fun `internal divider count equals visible items minus one when non empty`() {
        val singleItemGroup = buildPreferenceContainers(
            listOf(
                group(
                    "Single",
                    items = listOf(
                        item("Hidden 1", visible = false),
                        item("Visible 1", visible = true),
                        item("Hidden 2", visible = false),
                    ),
                ),
            ),
        ).single()
        singleItemGroup.items.size shouldBe 1
        singleItemGroup.dividerCount shouldBe 0

        val multiItemStack = buildPreferenceContainers(
            listOf(
                item("Visible 1", visible = true),
                item("Hidden", visible = false),
                item("Visible 2", visible = true),
                item("Visible 3", visible = true),
            ),
        ).single()
        multiItemStack.items.size shouldBe 3
        multiItemStack.dividerCount shouldBe 2
    }

    @Test
    fun `findHighlightedIndex accounts for headers and inter-container spacers across stacks and groups`() {
        val containers = buildPreferenceContainers(
            listOf(
                item("Top A"),
                item("Top B"),
                group("General", items = listOf(item("G1"), item("G2"))),
                group("Advanced", items = listOf(item("A1"))),
                item("Bottom A"),
            ),
        )

        // Stack 0: card at 0, spacer at 1
        containers.findHighlightedIndex("Top A") shouldBe 0
        containers.findHighlightedIndex("Top B") shouldBe 0

        // Group 1 (General): header at 2, card at 3, spacer at 4
        containers.findHighlightedIndex("General") shouldBe 2
        containers.findHighlightedIndex("G1") shouldBe 3
        containers.findHighlightedIndex("G2") shouldBe 3

        // Group 2 (Advanced): header at 5, card at 6, spacer at 7
        containers.findHighlightedIndex("Advanced") shouldBe 5
        containers.findHighlightedIndex("A1") shouldBe 6

        // Stack 3: card at 8
        containers.findHighlightedIndex("Bottom A") shouldBe 8

        // Missing key
        containers.findHighlightedIndex("Nonexistent") shouldBe -1
    }
}
