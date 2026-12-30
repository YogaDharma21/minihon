package eu.kanade.presentation.browse

import java.util.Locale

enum class ExtensionFilterChip(val id: String) {
    All("all"),
    Enabled("enabled"),
    Popular("popular"),
    ;

    companion object {
        fun fromId(id: String): ExtensionFilterChip = entries.firstOrNull { it.id == id } ?: All
    }
}

private val POPULAR_EXTENSION_LANGUAGES = setOf(
    "all",
    "en",
    "ja",
    "es",
    "es-419",
    "fr",
    "pt-br",
    "id",
    "ko",
    "zh-hans",
    "zh-cn",
)

fun isPopularExtensionLanguage(language: String): Boolean {
    return language.trim().lowercase(Locale.ROOT) in POPULAR_EXTENSION_LANGUAGES
}

data class ExtensionFilterLanguageItem(
    val code: String,
    val displayName: String,
    val isoCode: String,
    val isEnabled: Boolean,
    val isPopular: Boolean,
)

data class ExtensionFilterResult(
    val totalCount: Int,
    val enabledInCatalogCount: Int,
    val popularCount: Int,
    val showKeepEnglishOnly: Boolean,
    val enabledItems: List<ExtensionFilterLanguageItem>,
    val otherItems: List<ExtensionFilterLanguageItem>,
) {
    val isEmpty: Boolean
        get() = enabledItems.isEmpty() && otherItems.isEmpty()
}

private val extensionLanguageComparator =
    compareBy<ExtensionFilterLanguageItem> { it.code != "all" }
        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.displayName }
        .thenBy { it.code }

fun buildExtensionFilterResult(
    languages: List<String>,
    enabledLanguages: Set<String>,
    selectedChip: ExtensionFilterChip,
    query: String,
    languageNameProvider: (String) -> String = { it },
): ExtensionFilterResult {
    val distinctLanguages = languages.distinct()
    val enabledInCatalog = distinctLanguages.filter { it in enabledLanguages }
    val enabledInCatalogCount = enabledInCatalog.size
    val popularCount = distinctLanguages.count(::isPopularExtensionLanguage)
    val showKeepEnglishOnly =
        "en" in distinctLanguages &&
            enabledInCatalog.isNotEmpty() &&
            enabledInCatalog.toSet() != setOf("en")

    val trimmedQuery = query.trim()
    val filteredItems = buildList {
        for (language in distinctLanguages) {
            val isEnabled = language in enabledLanguages
            val isPopular = isPopularExtensionLanguage(language)
            val passesChip = when (selectedChip) {
                ExtensionFilterChip.All -> true
                ExtensionFilterChip.Enabled -> isEnabled
                ExtensionFilterChip.Popular -> isPopular
            }
            if (!passesChip) continue

            val displayName = languageNameProvider(language)
            val isoCode = formatLanguageIsoCode(language)
            val matchesQuery = trimmedQuery.isEmpty() ||
                displayName.contains(trimmedQuery, ignoreCase = true) ||
                language.contains(trimmedQuery, ignoreCase = true) ||
                isoCode.contains(trimmedQuery, ignoreCase = true)
            if (!matchesQuery) continue

            add(
                ExtensionFilterLanguageItem(
                    code = language,
                    displayName = displayName,
                    isoCode = isoCode,
                    isEnabled = isEnabled,
                    isPopular = isPopular,
                ),
            )
        }
    }.sortedWith(extensionLanguageComparator)

    val (enabledItems, otherItems) = filteredItems.partition { it.isEnabled }
    return ExtensionFilterResult(
        totalCount = distinctLanguages.size,
        enabledInCatalogCount = enabledInCatalogCount,
        popularCount = popularCount,
        showKeepEnglishOnly = showKeepEnglishOnly,
        enabledItems = enabledItems,
        otherItems = otherItems,
    )
}
