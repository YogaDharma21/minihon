package eu.kanade.presentation.library.components

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class CommonMangaItemTest {

    @Test
    fun `shouldShowReadingProgress returns false for null`() {
        shouldShowReadingProgress(null) shouldBe false
    }

    @Test
    fun `shouldShowReadingProgress returns false for zero`() {
        shouldShowReadingProgress(0f) shouldBe false
    }

    @Test
    fun `shouldShowReadingProgress returns false for negative progress`() {
        shouldShowReadingProgress(-0.1f) shouldBe false
    }

    @Test
    fun `shouldShowReadingProgress returns false for NaN`() {
        shouldShowReadingProgress(Float.NaN) shouldBe false
    }

    @Test
    fun `shouldShowReadingProgress returns true for positive progress`() {
        shouldShowReadingProgress(0.01f) shouldBe true
        shouldShowReadingProgress(0.5f) shouldBe true
        shouldShowReadingProgress(1f) shouldBe true
    }
}
