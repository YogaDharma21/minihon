package eu.kanade.presentation.manga.components

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class MangaBottomActionMenuTest {

    @Test
    fun `ActionConfigHolder defaults all seven flags to false`() {
        val holder = ActionConfigHolder()

        holder.bookmark shouldBe false
        holder.removeBookmark shouldBe false
        holder.markAsRead shouldBe false
        holder.markAsUnread shouldBe false
        holder.markPreviousAsRead shouldBe false
        holder.download shouldBe false
        holder.delete shouldBe false
    }

    @Test
    fun `set records active action flags`() {
        val holder = ActionConfigHolder()

        holder.set(
            bookmark = true,
            removeBookmark = false,
            markAsRead = true,
            markAsUnread = false,
            markPreviousAsRead = false,
            download = true,
            delete = false,
        )

        holder.bookmark shouldBe true
        holder.removeBookmark shouldBe false
        holder.markAsRead shouldBe true
        holder.markAsUnread shouldBe false
        holder.markPreviousAsRead shouldBe false
        holder.download shouldBe true
        holder.delete shouldBe false
    }

    @Test
    fun `set overwrites all seven flags when selection changes`() {
        val holder = ActionConfigHolder()

        holder.set(
            bookmark = true,
            removeBookmark = false,
            markAsRead = true,
            markAsUnread = true,
            markPreviousAsRead = true,
            download = true,
            delete = false,
        )

        holder.set(
            bookmark = false,
            removeBookmark = true,
            markAsRead = false,
            markAsUnread = false,
            markPreviousAsRead = false,
            download = false,
            delete = true,
        )

        holder.bookmark shouldBe false
        holder.removeBookmark shouldBe true
        holder.markAsRead shouldBe false
        holder.markAsUnread shouldBe false
        holder.markPreviousAsRead shouldBe false
        holder.download shouldBe false
        holder.delete shouldBe true
    }
}
