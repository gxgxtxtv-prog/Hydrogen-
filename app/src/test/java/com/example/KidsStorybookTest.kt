package com.example

import com.example.data.KidsStoryCatalog
import com.example.domain.HidayatDeepLinkDestination
import com.example.domain.HidayatDeepLinkParser
import com.example.domain.KidsAgeGroup
import com.example.domain.KidsBookmarkRecord
import com.example.domain.KidsIllustrationCoverageAudit
import com.example.domain.KidsOrderStep
import com.example.domain.KidsReadingProgressRecord
import com.example.domain.KidsStoryCategory
import com.example.domain.KidsStoryContentCache
import com.example.domain.KidsStoryOrderingEvaluator
import com.example.domain.KidsStoryStateCodec
import com.example.domain.StoryCompletionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KidsStorybookTest {

    @Test
    fun all25QuranicProphetsPresentWithoutOmission() {
        val prophets = KidsStoryCatalog.booksByCategory(KidsStoryCategory.PROPHETS)
        assertEquals(25, prophets.size)
        assertEquals((1..25).toList(), prophets.mapNotNull { it.prophetRankNumber })

        val expectedKeywords = listOf(
            "آدم", "إدريس", "نوح", "هود", "صالح",
            "إبراهيم", "لوط", "إسماعيل", "إسحاق", "يعقوب",
            "يوسف", "أيوب", "شعيب", "موسى", "هارون",
            "ذو الكفل", "داود", "سليمان", "إلياس", "اليسع",
            "يونس", "زكريا", "يحيى", "عيسى", "محمد"
        )
        expectedKeywords.forEachIndexed { idx, keyword ->
            assertTrue(
                "Missing prophet #${idx + 1}: $keyword",
                prophets[idx].titleAr.contains(keyword)
            )
        }
    }

    @Test
    fun all10QuranStoriesExistIndependentlyFromProphets() {
        val quranStories = KidsStoryCatalog.booksByCategory(KidsStoryCategory.QURAN_STORIES)
        assertEquals(10, quranStories.size)

        val expectedIds = setOf(
            "kids_quran_ashab_al_kahf",
            "kids_quran_ashab_al_ukhdud",
            "kids_quran_ashab_al_fil",
            "kids_quran_yusuf",
            "kids_quran_musa_khidr",
            "kids_quran_sulayman_hoopoe",
            "kids_quran_yunus_whale",
            "kids_quran_maryam",
            "kids_quran_dhul_qarnayn",
            "kids_quran_luqman"
        )
        assertEquals(expectedIds, quranStories.map { it.id }.toSet())

        val prophetIds = KidsStoryCatalog.booksByCategory(KidsStoryCategory.PROPHETS).map { it.id }.toSet()
        assertTrue(expectedIds.intersect(prophetIds).isEmpty())
    }

    @Test
    fun allFiveCategoriesPopulatedAndUniqueIds() {
        KidsStoryCategory.entries.forEach { category ->
            val items = KidsStoryCatalog.booksByCategory(category)
            assertTrue("Category $category should not be empty", items.isNotEmpty())
        }
        val all = KidsStoryCatalog.books
        assertEquals(all.size, all.map { it.id }.distinct().size)
    }

    @Test
    fun completeBooksHaveDistinctThreeAgeContentQuizzesAndVerifiedSources() {
        val completeBooks = KidsStoryCatalog.books.filter { it.status == StoryCompletionStatus.COMPLETE }
        assertTrue("Expected at least 42 complete multi-age books", completeBooks.size >= 42)

        completeBooks.forEach { book ->
            assertTrue("${book.id} missing sources", book.verifiedSources.isNotEmpty())
            assertTrue("${book.id} should have genuinely distinct text across 3 ages", book.hasDistinctAllAges())

            KidsAgeGroup.entries.forEach { age ->
                val content = book.ageContents[age]
                assertNotNull("${book.id} missing $age content", content)
                assertTrue("${book.id} $age has no chapters", content!!.chapters.isNotEmpty())
                assertTrue("${book.id} $age totalPages < 2", content.totalPages >= 2)
                assertTrue("${book.id} $age missing lessons", content.lessonsLearned.isNotEmpty())
                assertTrue("${book.id} $age missing quiz", content.quizQuestions.isNotEmpty())
                content.quizQuestions.forEach { q ->
                    assertTrue(q.correctIndex in q.options.indices)
                }
                assertTrue("${book.id} $age ordering steps < 3", content.orderingSteps.size >= 3)
            }
        }
    }

    @Test
    fun partialProphetBooksAreHonestAndHaveVerifiedSources() {
        val partialBooks = KidsStoryCatalog.books.filter { it.status == StoryCompletionStatus.PARTIAL }
        assertEquals(3, partialBooks.size)
        assertEquals(
            setOf("kids_prophet_02_idris", "kids_prophet_16_dhul_kifl", "kids_prophet_20_alyasa"),
            partialBooks.map { it.id }.toSet()
        )
        partialBooks.forEach { book ->
            assertTrue("${book.id} missing verified source", book.verifiedSources.isNotEmpty())
            val (_, resolved) = book.resolveContent(KidsAgeGroup.AGE_7_9)
            assertNotNull("${book.id} missing summary content", resolved)
            assertTrue(resolved!!.chapters.first().pages.first().textAr.isNotBlank())
        }
    }

    @Test
    fun kidsProgressAndBookmarkCodecsRoundTripCleanly() {
        val progressMap = mapOf(
            "kids_quran_ashab_al_kahf" to KidsReadingProgressRecord(
                bookId = "kids_quran_ashab_al_kahf",
                ageGroupName = KidsAgeGroup.AGE_7_9.name,
                chapterIndex = 0,
                pageIndex = 1,
                totalPages = 2,
                activityCompleted = true,
                quizScore = 1,
                quizTotal = 1,
                updatedAtMillis = 123456789L
            )
        )
        val encoded = KidsStoryStateCodec.encodeProgressMap(progressMap)
        val decoded = KidsStoryStateCodec.decodeProgressMap(encoded)
        assertEquals(progressMap, decoded)

        val bookmarks = listOf(
            KidsBookmarkRecord(
                bookId = "kids_prophet_03_nuh",
                bookTitleAr = "نوح عليه السلام",
                chapterId = "nuh_79_c1",
                pageNumber = 2,
                ageGroupName = KidsAgeGroup.AGE_7_9.name,
                savedAtMillis = 99887766L
            )
        )
        val bmEncoded = KidsStoryStateCodec.encodeBookmarks(bookmarks)
        val bmDecoded = KidsStoryStateCodec.decodeBookmarks(bmEncoded)
        assertEquals(bookmarks, bmDecoded)
    }

    @Test
    fun orderingEvaluatorShufflesAndValidatesCorrectly() {
        val sorted = listOf(
            KidsOrderStep("s1", 1, "أول حدث"),
            KidsOrderStep("s2", 2, "ثاني حدث"),
            KidsOrderStep("s3", 3, "ثالث حدث")
        )
        val mixed = KidsStoryOrderingEvaluator.initialMixedSteps(sorted)
        assertFalse(KidsStoryOrderingEvaluator.isCorrectOrder(mixed))
        assertTrue(KidsStoryOrderingEvaluator.isCorrectOrder(sorted))
        assertEquals(3, KidsStoryOrderingEvaluator.countMatchedPositions(sorted))

        val swapped = KidsStoryOrderingEvaluator.swapSteps(sorted, 0, 1)
        assertFalse(KidsStoryOrderingEvaluator.isCorrectOrder(swapped))
        assertEquals(1, KidsStoryOrderingEvaluator.countMatchedPositions(swapped))
    }

    @Test
    fun kidsDeepLinkParsesCorrectly() {
        val dest = HidayatDeepLinkParser.parse("hidayat://kids?book=kids_quran_ashab_al_kahf")
        assertEquals(
            HidayatDeepLinkDestination.KidsStorybooks(bookId = "kids_quran_ashab_al_kahf"),
            dest
        )
    }

    @Test
    fun artworkCoverageAuditEnforcesZeroUnrelatedDrawableSharingAndHonestInventory() {
        val books = KidsStoryCatalog.books
        assertEquals(45, books.size)
        val summary = KidsIllustrationCoverageAudit.analyze(books)

        assertEquals(45, summary.totalBooks)
        assertEquals(summary.totalBooks, summary.booksWithRasterCover + summary.booksAwaitingCustomRaster.size)
        assertTrue("Expected at least 11 books with dedicated raster artwork", summary.booksWithRasterCover >= 11)
        assertTrue("Expected at least 14 unique raster illustrations", summary.uniqueRasterDrawablesCount >= 14)

        assertEquals(
            listOf("kids_prophet_03_nuh"),
            summary.drawableToBookIds[R.drawable.kids_ark_waves_1796443254700]
        )
        assertEquals(
            listOf("kids_quran_ashab_al_kahf"),
            summary.drawableToBookIds[R.drawable.kids_cave_stars_1796443255910]
        )
        assertEquals(
            listOf("kids_quran_ashab_al_fil"),
            summary.drawableToBookIds[R.drawable.kids_kaaba_elephant_1796443256000]
        )
        assertEquals(
            listOf("kids_prophet_01_adam"),
            summary.drawableToBookIds[R.drawable.img_kids_adam_paradise_1796660725228]
        )
        assertEquals(
            listOf("kids_prophet_14_musa"),
            summary.drawableToBookIds[R.drawable.img_kids_musa_sea_1796660726159]
        )
        assertEquals(
            setOf("kids_prophet_18_sulayman", "kids_quran_sulayman_hoopoe"),
            summary.drawableToBookIds[R.drawable.kids_garden_hoopoe_1796443255740]?.toSet()
        )
        assertEquals(
            setOf("kids_prophet_06_ibrahim", "kids_prophet_08_ismail"),
            summary.drawableToBookIds[R.drawable.img_kids_ibrahim_makkah_1796660725842]?.toSet()
        )
        assertEquals(
            setOf("kids_prophet_11_yusuf", "kids_quran_yusuf"),
            summary.drawableToBookIds[R.drawable.img_kids_yusuf_egypt_1796660726895]?.toSet()
        )
        assertEquals(
            setOf("kids_prophet_21_yunus", "kids_quran_yunus_whale"),
            summary.drawableToBookIds[R.drawable.img_kids_yunus_whale_1796660727672]?.toSet()
        )
    }

    @Test
    fun allStoryCaptionsAndHeadingsAreCleanArabicWithoutStrayAsciiWords() {
        val asciiWordRegex = Regex("\\b[A-Za-z]{2,}\\b")
        KidsStoryCatalog.books.forEach { book ->
            assertFalse("${book.id} cover caption has stray English: ${book.coverIllustration.captionAr}", asciiWordRegex.containsMatchIn(book.coverIllustration.captionAr))
            book.ageContents.values.forEach { age ->
                age.flattenedPages().forEach { (_, page) ->
                    assertFalse("${book.id} page ${page.pageNumber} caption has stray English: ${page.illustration.captionAr}", asciiWordRegex.containsMatchIn(page.illustration.captionAr))
                }
            }
        }
    }

    @Test
    fun all45BooksHaveAllThreeAgeLevelsIdenticalEventCountAndDistinctEgyptianAdaptation() {
        val books = KidsStoryCatalog.books
        assertEquals(45, books.size)

        books.forEach { book ->
            assertEquals("${book.id} must define all 3 age levels", KidsAgeGroup.entries.toSet(), book.ageContents.keys)
            assertTrue("${book.id} must preserve identical event count across all 3 ages", book.hasIdenticalEventCountAcrossAges())
            assertTrue("${book.id} must tailor wording across all 3 age groups", book.hasDistinctAllAges())

            KidsAgeGroup.entries.forEach { age ->
                val content = book.ageContents[age]!!
                val pages = content.flattenedPages().map { it.second }
                assertTrue("${book.id} $age must have at least 2 pages", pages.size >= 2)

                val signatures = pages.map {
                    Triple(it.illustration.drawableResId, it.illustration.sceneMotif, it.illustration.sceneBeat)
                }
                assertEquals(
                    "${book.id} $age must have a unique scene signature per page",
                    pages.size,
                    signatures.distinct().size
                )

                pages.forEach { page ->
                    if (!page.referenceVerseOrHadithAr.isNullOrBlank()) {
                        assertFalse(
                            "${book.id} $age page ${page.pageNumber} must include 'يعني إيه؟' explanation for sacred citation",
                            page.verseExplanationAr.isNullOrBlank()
                        )
                    }
                }
            }
        }
    }

    @Test
    fun lazyCatalogInitializationDoesNotEagerlyMaterializeAgeContentCache() {
        KidsStoryContentCache.evictAll()
        assertEquals(0, KidsStoryContentCache.cachedSize())

        val books = KidsStoryCatalog.books
        assertEquals(45, books.size)
        val shelfRasterCount = KidsIllustrationCoverageAudit.countCoverRasterBooks(books)
        assertTrue(shelfRasterCount >= 11)
        assertEquals(
            "Shelf browsing & metadata inspection must keep materialized content cache at 0",
            0,
            KidsStoryContentCache.cachedSize()
        )

        val firstNuh = books.first { it.id == "kids_prophet_03_nuh" }.ageContents[KidsAgeGroup.AGE_7_9]
        assertNotNull(firstNuh)
        assertEquals(1, KidsStoryContentCache.cachedSize())

        KidsStoryContentCache.evictAll()
        assertEquals(0, KidsStoryContentCache.cachedSize())
    }
}

