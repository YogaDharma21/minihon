package eu.kanade.presentation.browse.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class BentoEngineBayPrimitivesTest {

    @Test
    fun `bento card defaults match design specification`() {
        BentoCardDefaults.Shape shouldBe RoundedCornerShape(12.dp)
        BentoCardDefaults.IconSize shouldBe 36.dp
        BentoCardDefaults.IconShape shouldBe RoundedCornerShape(8.dp)
        BentoCardDefaults.FooterDividerThickness shouldBe 1.dp
    }

    @Test
    fun `catalog container defaults match design specification`() {
        CatalogContainerDefaults.Shape shouldBe RoundedCornerShape(14.dp)
        CatalogContainerDefaults.DividerStartIndent shouldBe 58.dp
        CatalogContainerDefaults.DividerThickness shouldBe 1.dp
    }
}
