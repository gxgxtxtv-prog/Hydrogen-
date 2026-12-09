package com.example.domain

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi

@JsonClass(generateAdapter = true)
internal data class WikisourceEntryDto(
    val number: String = "1",
    val heading: String = "",
    val body: String = ""
)

@JsonClass(generateAdapter = true)
internal data class WikisourceChapterCacheDto(
    val entries: List<WikisourceEntryDto> = emptyList()
)

/**
 * Pure Kotlin MediaWiki Action API (`action=parse&prop=text`) parser and Moshi cache codec
 * for Arabic Wikisource. Converts MediaWiki HTML into clean, structured `BookTextEntry` paragraphs
 * while stripping navigation chrome, edit links, footnote markers `[1]`, and tables.
 */
object WikisourceParser {

    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val cacheAdapter by lazy { moshi.adapter(WikisourceChapterCacheDto::class.java) }

    fun parseHtmlToEntries(
        html: String,
        chapterKeywords: List<String> = emptyList(),
        maxEntries: Int = 120
    ): List<BookTextEntry> {
        if (html.isBlank()) return emptyList()

        val strippedChrome = html
            .replace(Regex("(?is)<style[^>]*>.*?</style>"), " ")
            .replace(Regex("(?is)<script[^>]*>.*?</script>"), " ")
            .replace(Regex("(?is)<table[^>]*class=\"[^\"]*(?:ws-header|ws-noexport|metadata|infobox|navbox)[^\"]*\"[^>]*>.*?</table>"), " ")
            .replace(Regex("(?is)<div[^>]*class=\"[^\"]*(?:ws-noexport|ws-header|toc|printfooter|catlinks|mw-editsection)[^\"]*\"[^>]*>.*?</div>"), " ")
            .replace(Regex("(?is)<span[^>]*class=\"[^\"]*mw-editsection[^\"]*\"[^>]*>.*?</span>"), " ")
            .replace(Regex("(?is)<sup[^>]*>.*?</sup>"), "")

        val scopedHtml = if (chapterKeywords.isNotEmpty()) {
            sliceRelevantSection(strippedChrome, chapterKeywords) ?: strippedChrome
        } else {
            strippedChrome
        }

        val blockRegex = Regex("(?is)<(h[2-4]|p|blockquote|li)[^>]*>(.*?)</\\1>")
        val rawBlocks = mutableListOf<Pair<String, String>>()
        for (match in blockRegex.findAll(scopedHtml)) {
            val tag = match.groupValues[1].lowercase()
            val cleaned = cleanHtmlFragment(match.groupValues[2])
            if (cleaned.length < 18) continue
            if (isWikimediaBoilerplate(cleaned)) continue
            rawBlocks.add(tag to cleaned)
        }

        if (rawBlocks.isEmpty()) return emptyList()

        val entries = mutableListOf<BookTextEntry>()
        var pendingHeading = ""
        var counter = 1

        for ((tag, text) in rawBlocks) {
            if (tag.startsWith("h")) {
                pendingHeading = text
            } else {
                entries.add(
                    BookTextEntry(
                        number = counter.toString(),
                        heading = pendingHeading,
                        body = text
                    )
                )
                pendingHeading = ""
                counter++
                if (entries.size >= maxEntries) break
            }
        }
        return entries
    }

    fun extractWikisourceSubpageLinks(html: String, basePrefix: String): List<String> {
        val linkRegex = Regex("""href="/wiki/([^"#?]+)"""")
        return linkRegex.findAll(html)
            .mapNotNull { match ->
                val raw = runCatching {
                    java.net.URLDecoder.decode(match.groupValues[1], "UTF-8")
                }.getOrNull() ?: return@mapNotNull null
                if (raw.contains(basePrefix) && raw != basePrefix) raw else null
            }
            .distinct()
            .toList()
    }

    fun serializeEntriesToJson(entries: List<BookTextEntry>): String {
        val dto = WikisourceChapterCacheDto(
            entries = entries.map { WikisourceEntryDto(it.number, it.heading, it.body) }
        )
        return cacheAdapter.toJson(dto)
    }

    fun deserializeEntriesFromJson(json: String): List<BookTextEntry> {
        if (json.isBlank()) return emptyList()
        val parsed = runCatching { cacheAdapter.fromJson(json) }.getOrNull() ?: return emptyList()
        return parsed.entries
            .filter { it.body.isNotBlank() }
            .mapIndexed { idx, dto ->
                BookTextEntry(
                    number = dto.number.ifBlank { (idx + 1).toString() },
                    heading = dto.heading,
                    body = dto.body
                )
            }
    }

    private fun sliceRelevantSection(html: String, keywords: List<String>): String? {
        val headingRegex = Regex("(?is)<h([2-3])[^>]*>(.*?)</h\\1>")
        val headings = headingRegex.findAll(html).toList()
        if (headings.size < 2) return null

        val normKeywords = keywords.map { ArabicSearchNormalizer.normalize(it) }.filter { it.length >= 2 }
        if (normKeywords.isEmpty()) return null

        val matchIdx = headings.indexOfFirst { h ->
            val normTitle = ArabicSearchNormalizer.normalize(cleanHtmlFragment(h.groupValues[2]))
            normKeywords.any { kw -> normTitle.contains(kw) }
        }
        if (matchIdx == -1) return null

        val startPos = headings[matchIdx].range.first
        val endPos = headings.getOrNull(matchIdx + 1)?.range?.first ?: html.length
        return if (endPos > startPos) html.substring(startPos, endPos) else null
    }

    private fun cleanHtmlFragment(fragment: String): String {
        return fragment
            .replace(Regex("(?is)<br\\s*/?>"), "\n")
            .replace(Regex("(?is)<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace("&#160;", " ")
            .replace("&laquo;", "«")
            .replace("&raquo;", "»")
            .replace("&amp;", "&")
            .replace(Regex("[\\t ]{2,}"), " ")
            .replace(Regex("\\s*\n\\s*"), "\n")
            .trim()
    }

    private fun isWikimediaBoilerplate(text: String): Boolean {
        val lower = text.lowercase()
        return lower.contains("ويكي مصدر") && text.length < 140 ||
            lower.contains("wikimedia") ||
            lower.contains("الطبعة المستخدمة") && text.length < 100 ||
            text.startsWith("↑") ||
            text.startsWith("تصنيف:")
    }
}
