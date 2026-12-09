package com.example.domain

sealed interface HidayatDeepLinkDestination {
    data object Home : HidayatDeepLinkDestination
    data object Adhan : HidayatDeepLinkDestination
    data object Azkar : HidayatDeepLinkDestination
    data object Qibla : HidayatDeepLinkDestination
    data object Radio : HidayatDeepLinkDestination
    data object Search : HidayatDeepLinkDestination
    data object Khatma : HidayatDeepLinkDestination
    data object CompanionCenter : HidayatDeepLinkDestination
    data class Quran(val page: Int? = null, val surahId: Int? = null, val muallim: Boolean = false) : HidayatDeepLinkDestination
    data class Library(val bookId: String? = null) : HidayatDeepLinkDestination
    data class KidsStorybooks(val bookId: String? = null) : HidayatDeepLinkDestination
}

object HidayatDeepLinkParser {

    fun parse(rawUri: String?): HidayatDeepLinkDestination? {
        if (rawUri.isNullOrBlank()) return null
        val trimmed = rawUri.trim()
        if (!trimmed.startsWith("hidayat://", ignoreCase = true)) return null

        val withoutScheme = trimmed.substringAfter("://")
        val pathPart = withoutScheme.substringBefore("?").trim('/').lowercase()
        val queryPart = withoutScheme.substringAfter("?", "")
        val params = parseQueryParams(queryPart)

        val normalizedRoute = pathPart.removePrefix("open/")
        return when (normalizedRoute) {
            "", "home" -> HidayatDeepLinkDestination.Home
            "adhan" -> HidayatDeepLinkDestination.Adhan
            "azkar" -> HidayatDeepLinkDestination.Azkar
            "qibla" -> HidayatDeepLinkDestination.Qibla
            "radio" -> HidayatDeepLinkDestination.Radio
            "search" -> HidayatDeepLinkDestination.Search
            "khatma" -> HidayatDeepLinkDestination.Khatma
            "companion", "companion_center", "audio_reminders" -> HidayatDeepLinkDestination.CompanionCenter
            "library" -> HidayatDeepLinkDestination.Library(
                bookId = params["book"]?.takeIf { it.isNotBlank() }
            )
            "kids", "stories", "kids_library" -> HidayatDeepLinkDestination.KidsStorybooks(
                bookId = params["book"]?.takeIf { it.isNotBlank() }
            )
            "quran", "mushaf", "muallim" -> HidayatDeepLinkDestination.Quran(
                page = params["page"]?.toIntOrNull()?.coerceIn(1, 604),
                surahId = params["surah"]?.toIntOrNull()?.coerceIn(1, 114),
                muallim = normalizedRoute == "muallim" || params["muallim"] == "true"
            )
            else -> null
        }
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        return query.split("&")
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else pair.substring(0, idx).lowercase() to pair.substring(idx + 1)
            }
            .toMap()
    }
}
