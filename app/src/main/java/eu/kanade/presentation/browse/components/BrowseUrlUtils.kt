package eu.kanade.presentation.browse.components

import java.net.URI
import java.util.Locale

private fun parseHttpUri(url: String?): URI? {
    val trimmed = url?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
    val scheme = uri.scheme ?: return null
    if (!scheme.equals("http", ignoreCase = true) && !scheme.equals("https", ignoreCase = true)) {
        return null
    }
    if (uri.host.isNullOrBlank()) return null
    return uri
}

/**
 * Returns true if [url] is a well-formed http or https URI with a non-blank host.
 */
fun isHttpWebUrl(url: String?): Boolean = parseHttpUri(url) != null

/**
 * Extracts a normalized lowercase host without a leading `www.` prefix from an http or https [url],
 * or returns null when [url] is blank, malformed, lacks a host, or uses another scheme.
 */
fun extractSourceHost(url: String?): String? {
    val host = parseHttpUri(url)?.host ?: return null
    val withoutWww = if (host.startsWith("www.", ignoreCase = true)) {
        host.substring(4)
    } else {
        host
    }
    return withoutWww
        .takeIf { it.isNotBlank() }
        ?.lowercase(Locale.ROOT)
}
