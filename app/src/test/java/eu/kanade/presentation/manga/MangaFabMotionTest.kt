package eu.kanade.presentation.manga

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.ui.unit.dp
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.Test

class MangaFabMotionTest {

    @Test
    fun `isMangaFabVisible is true only when chapters exist and nothing is selected`() {
        isMangaFabVisible(hasChapters = true, isAnySelected = false) shouldBe true
        isMangaFabVisible(hasChapters = true, isAnySelected = true) shouldBe false
        isMangaFabVisible(hasChapters = false, isAnySelected = false) shouldBe false
        isMangaFabVisible(hasChapters = false, isAnySelected = true) shouldBe false
    }

    @Test
    fun `mangaBottomActionMenuDockPadding reserves dock clearance only during selection`() {
        mangaBottomActionMenuDockPadding(isAnySelected = false) shouldBe 0.dp
        mangaBottomActionMenuDockPadding(isAnySelected = true) shouldBe MANGA_BOTTOM_ACTION_MENU_DOCK_PADDING
        MANGA_BOTTOM_ACTION_MENU_DOCK_PADDING shouldBe 84.dp
    }

    @Test
    fun `resolveMangaListBottomPadding keeps max clearance without double counting FAB and dock`() {
        val navBarPadding = 24.dp
        val fabVisibleScaffoldPadding = navBarPadding + 72.dp

        resolveMangaListBottomPadding(
            scaffoldBottomPadding = fabVisibleScaffoldPadding,
            navigationBarsBottomPadding = navBarPadding,
            isAnySelected = false,
        ) shouldBe fabVisibleScaffoldPadding

        resolveMangaListBottomPadding(
            scaffoldBottomPadding = fabVisibleScaffoldPadding,
            navigationBarsBottomPadding = navBarPadding,
            isAnySelected = true,
        ) shouldBe (navBarPadding + MANGA_BOTTOM_ACTION_MENU_DOCK_PADDING)

        resolveMangaListBottomPadding(
            scaffoldBottomPadding = navBarPadding,
            navigationBarsBottomPadding = navBarPadding,
            isAnySelected = true,
        ) shouldBe (navBarPadding + MANGA_BOTTOM_ACTION_MENU_DOCK_PADDING)

        resolveMangaListBottomPadding(
            scaffoldBottomPadding = navBarPadding,
            navigationBarsBottomPadding = navBarPadding,
            isAnySelected = false,
        ) shouldBe navBarPadding
    }

    @Test
    fun `manga fab enter and exit specs configure expected timings and easing`() {
        mangaFabEnterSpec.durationMillis shouldBe MANGA_FAB_ENTER_DURATION_MS
        mangaFabEnterSpec.delay shouldBe MANGA_FAB_ENTER_DELAY_MS
        mangaFabEnterSpec.easing shouldBe mangaFabEasing

        mangaFabExitSpec.durationMillis shouldBe MANGA_FAB_EXIT_DURATION_MS
        mangaFabExitSpec.delay shouldBe MANGA_FAB_EXIT_DELAY_MS
        mangaFabExitSpec.easing shouldBe mangaFabEasing

        MANGA_FAB_ENTER_DELAY_MS shouldBe 120
        MANGA_FAB_ENTER_DURATION_MS shouldBe 220
        MANGA_FAB_EXIT_DELAY_MS shouldBe 0
        MANGA_FAB_EXIT_DURATION_MS shouldBe 150
        MANGA_FAB_HIDDEN_SCALE shouldBe 0.88f

        mangaFabEasing.transform(0f) shouldBe (0f plusOrMinus 0.001f)
        mangaFabEasing.transform(1f) shouldBe (1f plusOrMinus 0.001f)
    }

    @Test
    fun `manga fab transitions are configured`() {
        mangaFabEnterTransition shouldNotBe EnterTransition.None
        mangaFabExitTransition shouldNotBe ExitTransition.None
    }
}
