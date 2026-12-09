package com.example

import com.example.data.IslamicLibraryCatalog
import com.example.data.ProphetsStoriesData
import com.example.domain.BookContentStatus
import com.example.domain.ChapterBookmarkRecord
import com.example.domain.LibraryCategory
import com.example.domain.LibraryRecommendationEngine
import com.example.domain.LibrarySourceType
import com.example.domain.LibraryUserStateCodec
import com.example.domain.NetworkResilienceRegistry
import com.example.domain.QuranVerseTextFormatter
import com.example.domain.ReadingListCollection
import com.example.domain.ReadingProgressRecord
import com.example.domain.SavedLibraryQuote
import com.example.domain.WikisourceParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenLibraryTest {

    @Test
    fun qisas_al_anbiya_and_priority_books_present_with_honest_content_status() {
        val qisas = IslamicLibraryCatalog.findBook("book_qisas_anbiya_ibn_kathir")
        assertNotNull("Qisas al-Anbiya by Ibn Kathir must be present", qisas)
        qisas!!
        assertEquals(LibraryCategory.SEERAH_HISTORY, qisas.category)
        assertEquals(LibrarySourceType.WIKISOURCE_BOOK, qisas.sourceType)
        assertEquals(BookContentStatus.PARTIAL_CONTENT, qisas.contentStatus)
        assertEquals(ProphetsStoriesData.ARCHIVE_PDF_ID, qisas.alternateArchiveKey)

        // All 18 verified prophet chapters exist and carry verbatim Quranic anchors
        assertEquals(18, ProphetsStoriesData.chapters.size)
        ProphetsStoriesData.chapters.forEach { spec ->
            assertTrue(spec.anchorQuranVerse.contains('﴿') && spec.anchorQuranVerse.contains('﴾'))
            val offline = ProphetsStoriesData.offlineVerifiedEntries(spec)
            assertTrue(offline.size >= 2)
        }

        // Priority titles requested in Hidden Library expansion are all present
        val requiredIds = listOf(
            "book_qisas_anbiya_ibn_kathir",
            "seerah_raheeq_makhtum",
            "seerah_zad_al_maad",
            "hadith_shamail_muhammadiyah",
            "hadith_riyad_assalihin",
            "hadith_nawawi40",
            "tafsir_saadi",
            "tazkiyah_daa_wa_dawaa",
            "tazkiyah_wabil_sayyib",
            "history_bidaya_nihaya",
            "history_siyar_alam_nubala",
            "history_isabah_sahaba",
            "history_usud_ghabah"
        )
        requiredIds.forEach { id ->
            assertNotNull("Missing priority book $id", IslamicLibraryCatalog.findBook(id))
        }

        // Verify strict zero-fiction status mapping: Archive PDF books cannot claim FULL_TEXT_AVAILABLE
        IslamicLibraryCatalog.books.forEach { book ->
            if (book.sourceType == LibrarySourceType.ARCHIVE_PDF) {
                assertEquals(BookContentStatus.EXTERNAL_REFERENCE, book.contentStatus)
            }
        }
    }

    @Test
    fun quran_verse_formatter_detects_ornate_brackets_verbatim() {
        val sample = "قال الله تعالى: ﴿وَلَقَدْ أَرْسَلْنَا نُوحًا إِلَىٰ قَوْمِهِ﴾ ثم ذكّرهم بنعمته."
        val spans = QuranVerseTextFormatter.detectVerseSpans(sample)
        assertEquals(1, spans.size)
        assertEquals("﴿وَلَقَدْ أَرْسَلْنَا نُوحًا إِلَىٰ قَوْمِهِ﴾", spans.first().verseWithDelimiters)
        assertEquals("وَلَقَدْ أَرْسَلْنَا نُوحًا إِلَىٰ قَوْمِهِ", spans.first().innerText)
        assertEquals(
            spans.first().verseWithDelimiters,
            sample.substring(spans.first().start, spans.first().endExclusive)
        )

        assertTrue(QuranVerseTextFormatter.detectVerseSpans("نص عادي بلا آيات قرآنية").isEmpty())
    }

    @Test
    fun wikisource_html_parser_extracts_clean_prose_and_slices_sections() {
        val html = """
            <div class="ws-noexport">قائمة تصفح ويكي مصدر</div>
            <h2><span class="mw-headline">قصة نوح عليه السلام</span><span class="mw-editsection">[عدل]</span></h2>
            <p>أرسل الله نبيه نوحاً عليه السلام إلى قومه عندما عبدوا الأصنام<sup>[١]</sup> ودعاهم إلى التوحيد.</p>
            <p>﴿إِنَّا أَرْسَلْنَا نُوحًا إِلَىٰ قَوْمِهِ أَنْ أَنذِرْ قَوْمَكَ مِن قَبْلِ أَن يَأْتِيَهُمْ عَذَابٌ أَلِيمٌ﴾</p>
            <h2><span class="mw-headline">قصة هود عليه السلام</span></h2>
            <p>وكانت عاد يسكنون بالأحقاف بين اليمن وعمان ويعبدون الأوثان.</p>
        """.trimIndent()

        val nuhEntries = WikisourceParser.parseHtmlToEntries(
            html = html,
            chapterKeywords = listOf("نوح")
        )
        assertEquals(2, nuhEntries.size)
        assertTrue(nuhEntries[0].body.contains("أرسل الله نبيه نوحاً"))
        assertFalse(nuhEntries[0].body.contains("[١]"))
        assertFalse(nuhEntries[0].body.contains("قائمة تصفح"))
        assertTrue(nuhEntries[1].body.contains("﴿إِنَّا أَرْسَلْنَا نُوحًا"))

        val json = WikisourceParser.serializeEntriesToJson(nuhEntries)
        val roundTripped = WikisourceParser.deserializeEntriesFromJson(json)
        assertEquals(nuhEntries, roundTripped)
    }

    @Test
    fun library_user_state_codec_round_trips_progress_bookmarks_quotes_and_lists() {
        val progress = mapOf(
            "book_qisas_anbiya_ibn_kathir" to ReadingProgressRecord(
                bookId = "book_qisas_anbiya_ibn_kathir",
                chapterId = "qisas_03_nuh",
                chapterTitle = "قصة نوح عليه السلام",
                entryIndex = 4,
                chapterIndex = 2,
                totalChapters = 18,
                updatedAtMillis = 1_760_000_000_000L
            )
        )
        val decodedProg = LibraryUserStateCodec.decodeProgressMap(LibraryUserStateCodec.encodeProgressMap(progress))
        assertEquals(progress, decodedProg)

        val bookmarks = listOf(
            ChapterBookmarkRecord("book_qisas_anbiya_ibn_kathir", "qisas_06_ibrahim", "قصة إبراهيم الخليل عليه السلام", "١", 1000L)
        )
        assertEquals(bookmarks, LibraryUserStateCodec.decodeBookmarks(LibraryUserStateCodec.encodeBookmarks(bookmarks)))

        val quotes = listOf(
            SavedLibraryQuote(
                id = "q1",
                bookId = "book_qisas_anbiya_ibn_kathir",
                bookTitle = "قصص الأنبياء",
                author = "الحافظ ابن كثير",
                chapterTitle = "قصة يوسف عليه السلام",
                text = "﴿نَحْنُ نَقُصُّ عَلَيْكَ أَحْسَنَ الْقَصَصِ﴾",
                savedAtMillis = 2000L
            )
        )
        assertEquals(quotes, LibraryUserStateCodec.decodeQuotes(LibraryUserStateCodec.encodeQuotes(quotes)))

        val lists = listOf(
            ReadingListCollection("list_1", "قصص القرآن", listOf("book_qisas_anbiya_ibn_kathir", "tafsir_ibn_kathir"))
        )
        assertEquals(lists, LibraryUserStateCodec.decodeReadingLists(LibraryUserStateCodec.encodeReadingLists(lists)))
    }

    @Test
    fun recommendation_engine_and_wikisource_network_policy_work_accurately() {
        val qisas = IslamicLibraryCatalog.findBook("book_qisas_anbiya_ibn_kathir")!!
        val related = LibraryRecommendationEngine.recommendRelatedBooks(
            target = qisas,
            catalog = IslamicLibraryCatalog.books,
            limit = 4
        )
        assertTrue(related.isNotEmpty())
        val relatedIds = related.map { it.book.id }
        assertTrue(
            "Related works to Qisas al-Anbiya should include Ibn Kathir's Bidaya or Tafsir",
            "history_bidaya_nihaya" in relatedIds || "tafsir_ibn_kathir" in relatedIds
        )

        val userRecs = LibraryRecommendationEngine.recommendForUser(
            catalog = IslamicLibraryCatalog.books,
            historyIds = listOf("book_qisas_anbiya_ibn_kathir"),
            favoriteIds = emptySet(),
            limit = 5
        )
        assertTrue(userRecs.isNotEmpty())
        assertTrue(userRecs.none { it.book.id == "book_qisas_anbiya_ibn_kathir" })

        assertEquals(
            "wikisource",
            NetworkResilienceRegistry.classifyServiceId("https://ar.wikisource.org/w/api.php?action=parse")
        )
    }
}
