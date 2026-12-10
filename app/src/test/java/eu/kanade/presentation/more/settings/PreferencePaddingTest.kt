package eu.kanade.presentation.more.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.settings.widget.PreferenceIconStartPadding
import eu.kanade.presentation.more.settings.widget.PreferenceIconTextGap
import eu.kanade.presentation.more.settings.widget.PrefsHorizontalPadding
import eu.kanade.presentation.more.settings.widget.PrefsVerticalPadding
import eu.kanade.presentation.more.settings.widget.SettingsIconBadgeCornerRadius
import eu.kanade.presentation.more.settings.widget.SettingsIconBadgeSize
import eu.kanade.presentation.more.settings.widget.SettingsIconGlyphSize
import eu.kanade.presentation.more.settings.widget.resolvePreferenceTextStartPadding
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

    @Test
    fun `resolvePreferenceTextStartPadding omits duplicate start padding when icon is present`() {
        resolvePreferenceTextStartPadding(hasIcon = true) shouldBe 0.dp
        resolvePreferenceTextStartPadding(hasIcon = false) shouldBe PrefsHorizontalPadding
    }

    @Test
    fun `preference spacing constants match variant A spec`() {
        PreferenceIconStartPadding shouldBe 14.dp
        PreferenceIconTextGap shouldBe 12.dp
        PrefsVerticalPadding shouldBe 12.dp
    }

    @Test
    fun `settings icon badge and card geometry match variant A spec`() {
        SettingsIconBadgeSize shouldBe 34.dp
        SettingsIconBadgeCornerRadius shouldBe 10.dp
        SettingsIconGlyphSize shouldBe 18.dp
        SettingsCardCornerRadius shouldBe 20.dp
    }
}
