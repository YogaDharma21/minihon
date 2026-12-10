package eu.kanade.presentation.browse

import eu.kanade.presentation.browse.components.formatVersionTag
import eu.kanade.tachiyomi.util.system.LocaleHelper
import tachiyomi.domain.source.model.Source

enum class SourcesFilterChip(val id: String) {
    All("all"),
    Enabled("enabled"),
    Disabled("disabled"),
    ;

    companion object {
        fun fromId(id: String): SourcesFilterChip = entries.firstOrNull { it.id == id } ?: All
    }
}

data class SourcesFilterLanguageGroup(
    val language: String,
    val displayName: String,
    val isEnabled: Boolean,
    val allSources: List<Source>,
    val visibleSources: List<Source>,
    val enabledSourceCount: Int,
    val totalSourceCount: Int,
)

data class SourcesFilterResult(
    val visibleSourcesCount: Int,
    val totalLanguagesCount: Int,
    val enabledLanguagesCount: Int,
    val disabledLanguagesCount: Int,
    val activeGroups: List<SourcesFilterLanguageGroup>,
    val inactiveGroups: List<SourcesFilterLanguageGroup>,
) {
    val isEmpty: Boolean
        get() = activeGroups.isEmpty() && inactiveGroups.isEmpty()
}

fun countVisibleSources(
    items: Map<String, List<Source>>,
    enabledLanguages: Set<String>,
    disabledSources: Set<String>,
): Int {
    var visibleCount = 0
    for ((language, sources) in items) {
        if (language in enabledLanguages) {
            visibleCount += sources.count { it.id.toString() !in disabledSources }
        }
    }
    return visibleCount
}

fun formatSourceVersionLabel(rawVersion: String?): String? = formatVersionTag(rawVersion)

fun formatLanguageIsoCode(language: String): String {
    return LocaleHelper.getShortDisplayName(language, uppercase = true)
}

fun buildSourcesFilterResult(
    items: Map<String, List<Source>>,
    enabledLanguages: Set<String>,
    disabledSources: Set<String>,
    selectedChip: SourcesFilterChip,
    query: String,
    languageNameProvider: (String) -> String = { it },
): SourcesFilterResult {
    val trimmedQuery = query.trim()
    val visibleSourcesCount = countVisibleSources(
        items = items,
        enabledLanguages = enabledLanguages,
        disabledSources = disabledSources,
    )
    val totalLanguagesCount = items.size
    val enabledLanguagesCount = items.keys.count { it in enabledLanguages }
    val disabledLanguagesCount = totalLanguagesCount - enabledLanguagesCount

    val groups = buildList {
        for ((language, sources) in items) {
            val isEnabled = language in enabledLanguages
            val passesChip = when (selectedChip) {
                SourcesFilterChip.All -> true
                SourcesFilterChip.Enabled -> isEnabled
                SourcesFilterChip.Disabled -> !isEnabled
            }
            if (!passesChip) continue

            val displayName = languageNameProvider(language)
            val shortCode = formatLanguageIsoCode(language)
            val languageMatches = trimmedQuery.isEmpty() ||
                displayName.contains(trimmedQuery, ignoreCase = true) ||
                language.contains(trimmedQuery, ignoreCase = true) ||
                shortCode.contains(trimmedQuery, ignoreCase = true)
            val visibleSources = if (languageMatches) {
                sources
            } else {
                sources.filter { it.name.contains(trimmedQuery, ignoreCase = true) }
            }
            if (trimmedQuery.isNotEmpty() && !languageMatches && visibleSources.isEmpty()) continue

            val enabledSourceCount = sources.count { it.id.toString() !in disabledSources }
            add(
                SourcesFilterLanguageGroup(
                    language = language,
                    displayName = displayName,
                    isEnabled = isEnabled,
                    allSources = sources,
                    visibleSources = visibleSources,
                    enabledSourceCount = enabledSourceCount,
                    totalSourceCount = sources.size,
                ),
            )
        }
    }

    val (activeGroups, inactiveGroups) = groups.partition { it.isEnabled }
    return SourcesFilterResult(
        visibleSourcesCount = visibleSourcesCount,
        totalLanguagesCount = totalLanguagesCount,
        enabledLanguagesCount = enabledLanguagesCount,
        disabledLanguagesCount = disabledLanguagesCount,
        activeGroups = activeGroups,
        inactiveGroups = inactiveGroups,
    )
}
