package eu.kanade.presentation.more.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class PreferencePaddingTest {

    @Test
    fun `withSettingsBottomPadding preserves start top and end across layout directions`() {
        val base = PaddingValues(start = 12.dp, top = 8.dp, end = 20.dp, bottom = 0.dp)

        val padded = base.withSettingsBottomPadding()

        for (direction in listOf(LayoutDirection.Ltr, LayoutDirection.Rtl)) {
            padded.calculateStartPadding(direction) shouldBe 12.dp
            padded.calculateTopPadding() shouldBe 8.dp
            padded.calculateEndPadding(direction) shouldBe 20.dp
        }
    }

    @Test
    fun `withSettingsBottomPadding adds 16dp to zero base bottom padding`() {
        val padded = PaddingValues(0.dp).withSettingsBottomPadding()

        padded.calculateBottomPadding() shouldBe 16.dp
    }

    @Test
    fun `withSettingsBottomPadding adds 16dp to existing navigation bar bottom inset`() {
        val padded = PaddingValues(bottom = 24.dp).withSettingsBottomPadding()

        padded.calculateBottomPadding() shouldBe 40.dp
    }
}
