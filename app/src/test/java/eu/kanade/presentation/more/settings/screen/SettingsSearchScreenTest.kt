package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Composable
import eu.kanade.presentation.more.settings.Preference
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import cafe.adriel.voyager.core.screen.Screen as VoyagerScreen

class SettingsSearchScreenTest {

    private class FakeScreen : VoyagerScreen {
        @Composable
        override fun Content() {}
    }

    @Test
    fun `resolveSettingsSearchNavigateUp returns callback only when canPop is true`() {
        var popped = false
        val onPop = { popped = true }

        resolveSettingsSearchNavigateUp(canPop = false, onPop = onPop).shouldBeNull()

        val action = resolveSettingsSearchNavigateUp(canPop = true, onPop = onPop)
        action?.invoke()
        popped shouldBe true
    }

    @Test
    fun `TextFieldState clearText resets non-empty query`() {
        val state = TextFieldState(initialText = "reader")

        state.text.toString() shouldBe "reader"
        state.clearText()
        state.text.toString() shouldBe ""
    }

    @Test
    fun `getLocalizedBreadcrumb formats null, LTR, and RTL paths`() {
        getLocalizedBreadcrumb(path = "Appearance", node = null, isLtr = true) shouldBe "Appearance"
        getLocalizedBreadcrumb(path = "Appearance", node = "Theme", isLtr = true) shouldBe "Appearance > Theme"
        getLocalizedBreadcrumb(path = "Appearance", node = "Theme", isLtr = false) shouldBe "Theme < Appearance"
    }

    @Test
    fun `search matches visible titles and subtitles while skipping info and hidden items`() {
        val route = FakeScreen()
        val index = listOf(
            SettingsData(
                title = "Appearance",
                route = route,
                contents = listOf(
                    Preference.PreferenceItem.TextPreference(
                        title = "Theme",
                        subtitle = "Choose dark mode",
                    ),
                    Preference.PreferenceItem.TextPreference(
                        title = "Hidden Theme",
                        visible = false,
                    ),
                    Preference.PreferenceItem.InfoPreference(
                        title = "Theme info note",
                    ),
                    Preference.PreferenceGroup(
                        title = "Display",
                        preferenceItems = listOf(
                            Preference.PreferenceItem.TextPreference(
                                title = "Dark mode",
                                subtitle = "AMOLED",
                            ),
                        ),
                    ),
                ),
            ),
        )

        val results = search(index = index, searchKey = "dark", isLtr = true)

        results shouldBe listOf(
            SearchResultItem(
                route = route,
                title = "Theme",
                breadcrumbs = "Appearance",
                highlightKey = "Theme",
            ),
            SearchResultItem(
                route = route,
                title = "Dark mode",
                breadcrumbs = "Appearance > Display",
                highlightKey = "Dark mode",
            ),
        )
    }

    @Test
    fun `search caps results at ten items`() {
        val route = FakeScreen()
        val items = (1..15).map { idx ->
            Preference.PreferenceItem.TextPreference(title = "Option $idx")
        }
        val index = listOf(SettingsData(title = "General", route = route, contents = items))

        val results = search(index = index, searchKey = "Option", isLtr = true)

        results shouldHaveSize 10
    }
}
