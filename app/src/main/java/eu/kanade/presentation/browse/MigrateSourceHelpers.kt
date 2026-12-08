package eu.kanade.presentation.browse

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tachiyomi.domain.source.model.Source

/**
 * Filters migration source rows by source name, numeric ID, or localized language display name.
 */
fun filterMigrateSources(
    items: List<Pair<Source, Long>>,
    query: String,
    languageNameProvider: (String) -> String = { it },
): ImmutableList<Pair<Source, Long>> {
    val trimmedQuery = query.trim()
    if (trimmedQuery.isEmpty()) {
        return items as? ImmutableList<Pair<Source, Long>> ?: items.toImmutableList()
    }
    val hashStrippedQuery = trimmedQuery.removePrefix("#").takeIf {
        trimmedQuery.startsWith("#") && it.isNotEmpty()
    }
    return items.filter { (source, _) ->
        val sourceIdText = source.id.toString()
        val languageName = if (source.lang.isNotBlank()) languageNameProvider(source.lang) else ""
        source.name.contains(trimmedQuery, ignoreCase = true) ||
            sourceIdText.contains(trimmedQuery, ignoreCase = true) ||
            (hashStrippedQuery != null && sourceIdText.contains(hashStrippedQuery, ignoreCase = true)) ||
            (languageName.isNotBlank() && languageName.contains(trimmedQuery, ignoreCase = true))
    }.toImmutableList()
}

fun countMigrateTitles(items: List<Pair<Source, Long>>): Long {
    return items.sumOf { (_, count) -> count.coerceAtLeast(0L) }
}

fun formatMigrateSourceShortId(sourceId: Long): String {
    return "#${sourceId.toString().take(6)}"
}
