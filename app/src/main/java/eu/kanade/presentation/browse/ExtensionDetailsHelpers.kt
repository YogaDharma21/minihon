package eu.kanade.presentation.browse

import eu.kanade.domain.extension.interactor.ExtensionSourceItem
import eu.kanade.presentation.browse.components.BentoFilterChip
import eu.kanade.presentation.browse.components.extractSourceHost
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.online.HttpSource
import mihon.domain.extension.model.ContentWarning
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.DoneAll
import mihon.icons.materialsymbols.rounded.Settings

internal const val EXTENSION_SOURCE_FILTER_ALL = "all"
internal const val EXTENSION_SOURCE_FILTER_ACTIVE = "active"
internal const val EXTENSION_SOURCE_FILTER_SETTINGS = "settings"

internal enum class ExtensionAdvisoryTone {
    SAFE,
    MIXED,
    NSFW,
}

internal fun extractCookieDomains(urls: List<String>): List<String> {
    return urls
        .mapNotNull(::extractSourceHost)
        .filter { it.isNotBlank() }
        .distinct()
}

internal fun formatCoverageCount(enabledCount: Int, totalCount: Int): String {
    return "$enabledCount / $totalCount"
}

internal fun buildExtensionSourceFilterChips(
    totalCount: Int,
    enabledCount: Int,
    configurableCount: Int,
): List<BentoFilterChip> {
    return buildList {
        add(
            BentoFilterChip(
                id = EXTENSION_SOURCE_FILTER_ALL,
                label = "All ($totalCount)",
                count = totalCount,
                leadingIcon = MaterialSymbols.Rounded.DoneAll,
            ),
        )
        if (enabledCount > 0) {
            add(
                BentoFilterChip(
                    id = EXTENSION_SOURCE_FILTER_ACTIVE,
                    label = "Active ($enabledCount)",
                    count = enabledCount,
                    leadingIcon = MaterialSymbols.Rounded.Check,
                ),
            )
        }
        if (configurableCount > 0) {
            add(
                BentoFilterChip(
                    id = EXTENSION_SOURCE_FILTER_SETTINGS,
                    label = "Settings ($configurableCount)",
                    count = configurableCount,
                    leadingIcon = MaterialSymbols.Rounded.Settings,
                ),
            )
        }
    }
}

internal fun filterExtensionSources(
    sources: List<ExtensionSourceItem>,
    filterId: String,
    query: String,
    labelProvider: (ExtensionSourceItem) -> String,
): List<ExtensionSourceItem> {
    val filteredByChip = when (filterId) {
        EXTENSION_SOURCE_FILTER_ALL -> sources
        EXTENSION_SOURCE_FILTER_ACTIVE -> sources.filter { it.enabled }
        EXTENSION_SOURCE_FILTER_SETTINGS -> sources.filter { it.source is ConfigurableSource }
        else -> emptyList()
    }
    val trimmedQuery = query.trim()
    if (trimmedQuery.isEmpty()) return filteredByChip

    return filteredByChip.filter { item ->
        val label = labelProvider(item)
        val source = item.source
        if (label.contains(trimmedQuery, ignoreCase = true) ||
            source.name.contains(trimmedQuery, ignoreCase = true) ||
            source.lang.contains(trimmedQuery, ignoreCase = true)
        ) {
            return@filter true
        }
        val httpSource = source as? HttpSource ?: return@filter false
        val homeUrl = runCatching { httpSource.getHomeUrl() }.getOrNull()
        val hostCandidates = listOfNotNull(
            httpSource.baseUrl,
            homeUrl,
            extractSourceHost(httpSource.baseUrl),
            extractSourceHost(homeUrl),
        )
        hostCandidates.any { it.contains(trimmedQuery, ignoreCase = true) }
    }
}

internal fun resolveExtensionAdvisoryTone(warning: ContentWarning): ExtensionAdvisoryTone {
    return when (warning) {
        ContentWarning.SAFE -> ExtensionAdvisoryTone.SAFE
        ContentWarning.MIXED -> ExtensionAdvisoryTone.MIXED
        ContentWarning.NSFW -> ExtensionAdvisoryTone.NSFW
    }
}

internal fun resolveEffectiveSourceFilterId(
    chips: List<BentoFilterChip>,
    selectedFilterId: String,
): String {
    return if (chips.any { it.id == selectedFilterId }) {
        selectedFilterId
    } else {
        EXTENSION_SOURCE_FILTER_ALL
    }
}

internal fun buildExtensionDebugInfo(extension: Extension.Installed): String {
    return buildString {
        append(
            """
            Extension name: ${extension.name} (lang: ${extension.lang}; package: ${extension.pkgName})
            Extension version: ${extension.versionName} (lib: ${extension.libVersion}; version code: ${extension.versionCode})
            Content warning: ${extension.contentWarning}
            """.trimIndent(),
        )

        if (extension is Extension.Loaded) {
            append("\n\n")
            appendLine(
                """
                Update available: ${extension.hasUpdate}
                Orphaned: ${extension.isObsolete}
                Shared: ${extension.isShared}
                """.trimIndent(),
            )
            val store = extension.store
            if (store != null) {
                append("Repository: ${store.indexUrl}")
            }
        }
    }
}
