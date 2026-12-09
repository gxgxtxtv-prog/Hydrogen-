package com.example.domain

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi

@JsonClass(generateAdapter = true)
internal data class ReadingProgressItemDto(
    val bookId: String = "",
    val chapterId: String = "",
    val chapterTitle: String = "",
    val entryIndex: Int = 0,
    val chapterIndex: Int = 0,
    val totalChapters: Int = 1,
    val updatedAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
internal data class ReadingProgressWrapperDto(
    val items: List<ReadingProgressItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
internal data class ChapterBookmarkItemDto(
    val bookId: String = "",
    val chapterId: String = "",
    val chapterTitle: String = "",
    val entryNumber: String = "",
    val savedAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
internal data class ChapterBookmarksWrapperDto(
    val items: List<ChapterBookmarkItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
internal data class SavedQuoteItemDto(
    val id: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val author: String = "",
    val chapterTitle: String = "",
    val text: String = "",
    val savedAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
internal data class SavedQuotesWrapperDto(
    val items: List<SavedQuoteItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
internal data class ReadingListItemDto(
    val id: String = "",
    val title: String = "",
    val bookIds: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
internal data class ReadingListsWrapperDto(
    val items: List<ReadingListItemDto> = emptyList()
)

/**
 * Pure Kotlin Moshi JSON codec and deterministic recommendation engine for persistent library reader state.
 */
object LibraryUserStateCodec {

    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val progressAdapter by lazy { moshi.adapter(ReadingProgressWrapperDto::class.java) }
    private val bookmarksAdapter by lazy { moshi.adapter(ChapterBookmarksWrapperDto::class.java) }
    private val quotesAdapter by lazy { moshi.adapter(SavedQuotesWrapperDto::class.java) }
    private val listsAdapter by lazy { moshi.adapter(ReadingListsWrapperDto::class.java) }

    fun encodeProgressMap(map: Map<String, ReadingProgressRecord>): String {
        val wrapper = ReadingProgressWrapperDto(
            items = map.values.sortedByDescending { it.updatedAtMillis }.take(40).map {
                ReadingProgressItemDto(
                    bookId = it.bookId,
                    chapterId = it.chapterId,
                    chapterTitle = it.chapterTitle,
                    entryIndex = it.entryIndex,
                    chapterIndex = it.chapterIndex,
                    totalChapters = it.totalChapters,
                    updatedAtMillis = it.updatedAtMillis
                )
            }
        )
        return progressAdapter.toJson(wrapper)
    }

    fun decodeProgressMap(raw: String): Map<String, ReadingProgressRecord> {
        if (raw.isBlank()) return emptyMap()
        val parsed = runCatching { progressAdapter.fromJson(raw) }.getOrNull() ?: return emptyMap()
        val result = linkedMapOf<String, ReadingProgressRecord>()
        for (item in parsed.items) {
            if (item.bookId.isBlank() || item.chapterId.isBlank()) continue
            result[item.bookId] = ReadingProgressRecord(
                bookId = item.bookId,
                chapterId = item.chapterId,
                chapterTitle = item.chapterTitle,
                entryIndex = item.entryIndex.coerceAtLeast(0),
                chapterIndex = item.chapterIndex.coerceAtLeast(0),
                totalChapters = item.totalChapters.coerceAtLeast(1),
                updatedAtMillis = item.updatedAtMillis
            )
        }
        return result
    }

    fun encodeBookmarks(list: List<ChapterBookmarkRecord>): String {
        val wrapper = ChapterBookmarksWrapperDto(
            items = list.take(80).map {
                ChapterBookmarkItemDto(
                    bookId = it.bookId,
                    chapterId = it.chapterId,
                    chapterTitle = it.chapterTitle,
                    entryNumber = it.entryNumber,
                    savedAtMillis = it.savedAtMillis
                )
            }
        )
        return bookmarksAdapter.toJson(wrapper)
    }

    fun decodeBookmarks(raw: String): List<ChapterBookmarkRecord> {
        if (raw.isBlank()) return emptyList()
        val parsed = runCatching { bookmarksAdapter.fromJson(raw) }.getOrNull() ?: return emptyList()
        return parsed.items
            .filter { it.bookId.isNotBlank() && it.chapterId.isNotBlank() }
            .map {
                ChapterBookmarkRecord(
                    bookId = it.bookId,
                    chapterId = it.chapterId,
                    chapterTitle = it.chapterTitle,
                    entryNumber = it.entryNumber,
                    savedAtMillis = it.savedAtMillis
                )
            }
    }

    fun encodeQuotes(list: List<SavedLibraryQuote>): String {
        val wrapper = SavedQuotesWrapperDto(
            items = list.take(100).map {
                SavedQuoteItemDto(
                    id = it.id,
                    bookId = it.bookId,
                    bookTitle = it.bookTitle,
                    author = it.author,
                    chapterTitle = it.chapterTitle,
                    text = it.text,
                    savedAtMillis = it.savedAtMillis
                )
            }
        )
        return quotesAdapter.toJson(wrapper)
    }

    fun decodeQuotes(raw: String): List<SavedLibraryQuote> {
        if (raw.isBlank()) return emptyList()
        val parsed = runCatching { quotesAdapter.fromJson(raw) }.getOrNull() ?: return emptyList()
        return parsed.items
            .filter { it.id.isNotBlank() && it.text.isNotBlank() }
            .map {
                SavedLibraryQuote(
                    id = it.id,
                    bookId = it.bookId,
                    bookTitle = it.bookTitle,
                    author = it.author,
                    chapterTitle = it.chapterTitle,
                    text = it.text,
                    savedAtMillis = it.savedAtMillis
                )
            }
    }

    fun encodeReadingLists(lists: List<ReadingListCollection>): String {
        val wrapper = ReadingListsWrapperDto(
            items = lists.take(25).map {
                ReadingListItemDto(
                    id = it.id,
                    title = it.title,
                    bookIds = it.bookIds.filter { id -> id.isNotBlank() }.distinct()
                )
            }
        )
        return listsAdapter.toJson(wrapper)
    }

    fun decodeReadingLists(raw: String): List<ReadingListCollection> {
        if (raw.isBlank()) return defaultReadingLists()
        val parsed = runCatching { listsAdapter.fromJson(raw) }.getOrNull() ?: return defaultReadingLists()
        val result = parsed.items
            .filter { it.id.isNotBlank() && it.title.isNotBlank() }
            .map {
                ReadingListCollection(
                    id = it.id,
                    title = it.title,
                    bookIds = it.bookIds.filter { id -> id.isNotBlank() }.distinct()
                )
            }
        return result.ifEmpty { defaultReadingLists() }
    }

    fun defaultReadingLists(): List<ReadingListCollection> = listOf(
        ReadingListCollection(
            id = "list_prophets_seerah",
            title = "مسار الأنبياء والسيرة",
            bookIds = listOf("book_qisas_anbiya_ibn_kathir", "seerah_raheeq_makhtum", "hadith_shamail_muhammadiyah")
        ),
        ReadingListCollection(
            id = "list_daily_study",
            title = "ورد القراءة اليومي",
            bookIds = listOf("tafsir_saadi", "hadith_riyad_assalihin", "tazkiyah_wabil_sayyib")
        )
    )
}

/**
 * Deterministic, explainable recommendation engine strictly grounded in real catalog metadata,
 * shared topics/authors, and the user's actual reading history / favorites.
 */
object LibraryRecommendationEngine {

    data class BookRecommendation(
        val book: IslamicBook,
        val reasonAr: String
    )

    fun recommendRelatedBooks(
        target: IslamicBook,
        catalog: List<IslamicBook>,
        limit: Int = 5
    ): List<BookRecommendation> {
        val targetTopics = target.keyTopics.map { ArabicSearchNormalizer.normalize(it) }.toSet()
        val normAuthor = ArabicSearchNormalizer.normalize(target.author)

        return catalog
            .asSequence()
            .filter { it.id != target.id }
            .map { candidate ->
                var score = 0
                var reason = candidate.subCategory
                val candAuthor = ArabicSearchNormalizer.normalize(candidate.author)
                if (candAuthor == normAuthor || candAuthor.contains("ابن كثير") && normAuthor.contains("ابن كثير") ||
                    candAuthor.contains("ابن قيم") && normAuthor.contains("ابن قيم")
                ) {
                    score += 45
                    reason = "من مصنفات ${candidate.author}"
                }
                if (candidate.category == target.category) {
                    score += 24
                }
                val sharedTopics = candidate.keyTopics.count {
                    ArabicSearchNormalizer.normalize(it) in targetTopics
                }
                if (sharedTopics > 0) {
                    score += sharedTopics * 18
                    reason = "مشترك في: ${candidate.keyTopics.firstOrNull().orEmpty()}"
                }
                if (candidate.isLiveTextReader) score += 6
                if (target.id == "book_qisas_anbiya_ibn_kathir" && candidate.id in setOf(
                        "history_bidaya_nihaya",
                        "tafsir_ibn_kathir",
                        "seerah_raheeq_makhtum",
                        "seerah_zad_al_maad"
                    )
                ) {
                    score += 40
                    reason = when (candidate.id) {
                        "history_bidaya_nihaya" -> "الأصل التاريخي الذي استُلّ منه قصص الأنبياء"
                        "tafsir_ibn_kathir" -> "تفسير المؤلف لآيات القصص القرآني"
                        else -> "امتداد مسار السيرة النبوية"
                    }
                }
                Triple(candidate, score, reason)
            }
            .sortedByDescending { it.second }
            .take(limit)
            .map { BookRecommendation(it.first, it.third) }
            .toList()
    }

    fun recommendForUser(
        catalog: List<IslamicBook>,
        historyIds: List<String>,
        favoriteIds: Set<String>,
        limit: Int = 6
    ): List<BookRecommendation> {
        val seedIds = (historyIds + favoriteIds).distinct()
        if (seedIds.isEmpty()) {
            val curatedStarter = listOf(
                "book_qisas_anbiya_ibn_kathir" to "ابدأ رحلتك بسير الأنبياء لابن كثير",
                "tafsir_saadi" to "تفسير ميسر واضح العبارة للقراءة اليومية",
                "hadith_riyad_assalihin" to "أجمع كتاب في الآداب والرقائق من السنة",
                "seerah_raheeq_makhtum" to "مدخل متسلسل في السيرة النبوية",
                "tazkiyah_daa_wa_dawaa" to "عمدة كتب التزكية وطب القلوب",
                "hadith_shamail_muhammadiyah" to "تأمل في صفات النبي ﷺ وأخلاقه"
            )
            return curatedStarter.mapNotNull { (id, reason) ->
                catalog.firstOrNull { it.id == id }?.let { BookRecommendation(it, reason) }
            }.take(limit)
        }

        val seedBooks = seedIds.mapNotNull { id -> catalog.firstOrNull { it.id == id } }
        val scored = linkedMapOf<String, Pair<Int, String>>()

        for (seed in seedBooks.take(4)) {
            val related = recommendRelatedBooks(seed, catalog, limit = 6)
            for (rec in related) {
                if (rec.book.id in seedIds) continue
                val existing = scored[rec.book.id]
                val nextScore = (existing?.first ?: 0) + 30
                scored[rec.book.id] = nextScore to "مرتبط بقراءتك لـ «${seed.title}»"
            }
        }

        return scored.entries
            .sortedByDescending { it.value.first }
            .mapNotNull { (id, meta) ->
                catalog.firstOrNull { it.id == id }?.let { BookRecommendation(it, meta.second) }
            }
            .take(limit)
    }
}
