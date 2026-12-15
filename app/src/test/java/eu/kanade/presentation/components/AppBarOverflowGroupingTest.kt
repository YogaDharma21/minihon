package eu.kanade.presentation.components

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class AppBarOverflowGroupingTest {

    @Test
    fun `buildOverflowMenuEntries returns empty list for empty input`() {
        buildOverflowMenuEntries(emptyList()).shouldBeEmpty()
    }

    @Test
    fun `buildOverflowMenuEntries emits no dividers for single group`() {
        val first = AppBar.OverflowAction(title = "Refresh", onClick = {})
        val second = AppBar.OverflowAction(title = "Share", onClick = {})
        val third = AppBar.OverflowAction(title = "Settings", onClick = {})

        val entries = buildOverflowMenuEntries(listOf(first, second, third))

        entries shouldContainExactly listOf(
            OverflowMenuEntry.Item(first),
            OverflowMenuEntry.Item(second),
            OverflowMenuEntry.Item(third),
        )
    }

    @Test
    fun `buildOverflowMenuEntries inserts dividers between distinct groups and ignores empty groups`() {
        val g0a = AppBar.OverflowAction(title = "Refresh", onClick = {}, group = 0)
        val g0b = AppBar.OverflowAction(title = "Filter", onClick = {}, group = 0)
        val g2 = AppBar.OverflowAction(title = "Migrate", onClick = {}, group = 2)
        val g5 = AppBar.OverflowAction(title = "Remove", onClick = {}, group = 5)

        val entries = buildOverflowMenuEntries(listOf(g0a, g0b, g2, g5))

        entries shouldContainExactly listOf(
            OverflowMenuEntry.Item(g0a),
            OverflowMenuEntry.Item(g0b),
            OverflowMenuEntry.Divider,
            OverflowMenuEntry.Item(g2),
            OverflowMenuEntry.Divider,
            OverflowMenuEntry.Item(g5),
        )
    }

    @Test
    fun `buildOverflowMenuEntries preserves order and inserts dividers around non-contiguous same-group items`() {
        val a = AppBar.OverflowAction(title = "First", onClick = {}, group = 0)
        val b = AppBar.OverflowAction(title = "Middle", onClick = {}, group = 1)
        val c = AppBar.OverflowAction(title = "Last", onClick = {}, group = 0)

        val entries = buildOverflowMenuEntries(listOf(a, b, c))

        entries shouldContainExactly listOf(
            OverflowMenuEntry.Item(a),
            OverflowMenuEntry.Divider,
            OverflowMenuEntry.Item(b),
            OverflowMenuEntry.Divider,
            OverflowMenuEntry.Item(c),
        )
    }

    @Test
    fun `buildOverflowMenuEntries preserves destructive flag and subtitle`() {
        val normal = AppBar.OverflowAction(
            title = "Update",
            onClick = {},
            subtitle = "Checks for new chapters",
            isDestructive = false,
            group = 0,
        )
        val destructive = AppBar.OverflowAction(
            title = "Delete",
            onClick = {},
            subtitle = "Removes downloaded files",
            isDestructive = true,
            group = 1,
        )

        val entries = buildOverflowMenuEntries(listOf(normal, destructive))

        entries shouldContainExactly listOf(
            OverflowMenuEntry.Item(normal),
            OverflowMenuEntry.Divider,
            OverflowMenuEntry.Item(destructive),
        )

        val destructiveItem = entries[2] as OverflowMenuEntry.Item
        destructiveItem.action.subtitle shouldBe "Removes downloaded files"
        destructiveItem.action.isDestructive shouldBe true
    }
}
