package eu.kanade.presentation.browse

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ExtensionFilterHelpersTest {

    private fun languageLabel(lang: String): String = when (lang) {
        "all" -> "Multi"
        "en" -> "English"
        "ja" -> "日本語"
        "es" -> "Español"
        "es-419" -> "Español (Latinoamérica)"
        "fr" -> "Français"
        "pt-BR" -> "Português (Brasil)"
        "id" -> "Bahasa Indonesia"
        "ko" -> "한국어"
        "zh-Hans", "zh-CN" -> "中文 (简体)"
        "de" -> "Deutsch"
        "ar" -> "العربية"
        else -> lang
    }

    @Test
    fun `isPopularExtensionLanguage matches popular language codes and excludes others`() {
        val popular = listOf("all", "en", "ja", "es", "es-419", "fr", "pt-BR", "pt-br", "id", "ko", "zh-Hans", "zh-CN")
        popular.forEach { code ->
            isPopularExtensionLanguage(code) shouldBe true
        }
        isPopularExtensionLanguage("  en ") shouldBe true

        val nonPopular = listOf("de", "ar", "vi", "it", "zh-Hant", "other", "")
        nonPopular.forEach { code ->
            isPopularExtensionLanguage(code) shouldBe false
        }
    }

    @Test
    fun `ExtensionFilterChip fromId resolves known ids and defaults to All`() {
        ExtensionFilterChip.fromId("all") shouldBe ExtensionFilterChip.All
        ExtensionFilterChip.fromId("enabled") shouldBe ExtensionFilterChip.Enabled
        ExtensionFilterChip.fromId("popular") shouldBe ExtensionFilterChip.Popular
        ExtensionFilterChip.fromId("unknown") shouldBe ExtensionFilterChip.All
    }

    @Test
    fun `buildExtensionFilterResult partitions disjoint sorted sections and deduplicates inputs`() {
        val languages = listOf("ja", "en", "de", "all", "en", "es-419", "fr")
        val enabled = setOf("en", "all", "zz-stale")

        val result = buildExtensionFilterResult(
            languages = languages,
            enabledLanguages = enabled,
            selectedChip = ExtensionFilterChip.All,
            query = "",
            languageNameProvider = ::languageLabel,
        )

        result.totalCount shouldBe 6
        result.enabledInCatalogCount shouldBe 2
        result.popularCount shouldBe 5
        result.showKeepEnglishOnly shouldBe true
        result.isEmpty shouldBe false

        result.enabledItems.map { it.code } shouldContainExactly listOf("all", "en")
        result.otherItems.map { it.code } shouldContainExactly listOf("de", "es-419", "fr", "ja")

        val enabledCodes = result.enabledItems.map { it.code }.toSet()
        val otherCodes = result.otherItems.map { it.code }.toSet()
        (enabledCodes intersect otherCodes).shouldBeEmpty()
        (enabledCodes + otherCodes) shouldHaveSize 6
    }

    @Test
    fun `buildExtensionFilterResult matches localized display names, raw codes, and short ISO codes`() {
        val languages = listOf("all", "en", "ja", "es-419", "zh-CN", "pt-BR", "de")
        val enabled = setOf("all", "en")

        buildExtensionFilterResult(
            languages = languages,
            enabledLanguages = enabled,
            selectedChip = ExtensionFilterChip.All,
            query = "  eng ",
            languageNameProvider = ::languageLabel,
        ).let { result ->
            result.enabledItems.map { it.code } shouldContainExactly listOf("en")
            result.otherItems.shouldBeEmpty()
        }

        buildExtensionFilterResult(
            languages = languages,
            enabledLanguages = enabled,
            selectedChip = ExtensionFilterChip.All,
            query = "multi",
            languageNameProvider = ::languageLabel,
        ).let { result ->
            result.enabledItems.map { it.code } shouldContainExactly listOf("all")
            result.otherItems.shouldBeEmpty()
        }

        buildExtensionFilterResult(
            languages = languages,
            enabledLanguages = enabled,
            selectedChip = ExtensionFilterChip.All,
            query = "日本",
            languageNameProvider = ::languageLabel,
        ).otherItems.map { it.code } shouldContainExactly listOf("ja")

        buildExtensionFilterResult(
            languages = languages,
            enabledLanguages = enabled,
            selectedChip = ExtensionFilterChip.All,
            query = "es-la",
            languageNameProvider = ::languageLabel,
        ).otherItems.map { it.code } shouldContainExactly listOf("es-419")

        buildExtensionFilterResult(
            languages = languages,
            enabledLanguages = enabled,
            selectedChip = ExtensionFilterChip.All,
            query = "zh-hans",
            languageNameProvider = ::languageLabel,
        ).otherItems.map { it.code } shouldContainExactly listOf("zh-CN")

        buildExtensionFilterResult(
            languages = languages,
            enabledLanguages = enabled,
            selectedChip = ExtensionFilterChip.All,
            query = "PT-BR",
            languageNameProvider = ::languageLabel,
        ).otherItems.map { it.code } shouldContainExactly listOf("pt-BR")

        val noMatches = buildExtensionFilterResult(
            languages = languages,
            enabledLanguages = enabled,
            selectedChip = ExtensionFilterChip.All,
            query = "klingon",
            languageNameProvider = ::languageLabel,
        )
        noMatches.isEmpty shouldBe true
        noMatches.totalCount shouldBe 7
        noMatches.enabledInCatalogCount shouldBe 2
    }

    @Test
    fun `buildExtensionFilterResult filters by All, Enabled, and Popular chips`() {
        val languages = listOf("all", "en", "de", "ja", "ar")
        val enabled = setOf("en", "de")

        val enabledOnly = buildExtensionFilterResult(
            languages = languages,
            enabledLanguages = enabled,
            selectedChip = ExtensionFilterChip.Enabled,
            query = "",
            languageNameProvider = ::languageLabel,
        )
        enabledOnly.enabledItems.map { it.code } shouldContainExactly listOf("de", "en")
        enabledOnly.otherItems.shouldBeEmpty()
        enabledOnly.totalCount shouldBe 5
        enabledOnly.enabledInCatalogCount shouldBe 2
        enabledOnly.popularCount shouldBe 3

        val popularOnly = buildExtensionFilterResult(
            languages = languages,
            enabledLanguages = enabled,
            selectedChip = ExtensionFilterChip.Popular,
            query = "",
            languageNameProvider = ::languageLabel,
        )
        popularOnly.enabledItems.map { it.code } shouldContainExactly listOf("en")
        popularOnly.otherItems.map { it.code } shouldContainExactly listOf("all", "ja")

        val popularFiltered = buildExtensionFilterResult(
            languages = languages,
            enabledLanguages = enabled,
            selectedChip = ExtensionFilterChip.Popular,
            query = "de",
            languageNameProvider = ::languageLabel,
        )
        popularFiltered.isEmpty shouldBe true
    }

    @Test
    fun `showKeepEnglishOnly is true only when English is present and non-English catalog languages are enabled`() {
        val languages = listOf("all", "en", "ja")

        buildExtensionFilterResult(
            languages = languages,
            enabledLanguages = setOf("all", "en"),
            selectedChip = ExtensionFilterChip.All,
            query = "",
        ).showKeepEnglishOnly shouldBe true

        buildExtensionFilterResult(
            languages = languages,
            enabledLanguages = setOf("ja"),
            selectedChip = ExtensionFilterChip.All,
            query = "",
        ).showKeepEnglishOnly shouldBe true

        buildExtensionFilterResult(
            languages = languages,
            enabledLanguages = setOf("en"),
            selectedChip = ExtensionFilterChip.All,
            query = "",
        ).showKeepEnglishOnly shouldBe false

        // Stale enabled language absent from the catalog should not trigger Keep English only.
        buildExtensionFilterResult(
            languages = languages,
            enabledLanguages = setOf("en", "zz-stale"),
            selectedChip = ExtensionFilterChip.All,
            query = "",
        ).showKeepEnglishOnly shouldBe false

        buildExtensionFilterResult(
            languages = languages,
            enabledLanguages = emptySet(),
            selectedChip = ExtensionFilterChip.All,
            query = "",
        ).showKeepEnglishOnly shouldBe false

        buildExtensionFilterResult(
            languages = listOf("all", "ja"),
            enabledLanguages = setOf("all", "ja"),
            selectedChip = ExtensionFilterChip.All,
            query = "",
        ).showKeepEnglishOnly shouldBe false
    }
}
