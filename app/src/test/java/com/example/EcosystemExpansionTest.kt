package com.example

import com.example.data.AzkarSeedData
import com.example.data.IslamicExtraData
import com.example.data.IslamicLibraryCatalog
import com.example.data.QuranSeedData
import com.example.domain.ApiCircuitState
import com.example.domain.HidayatBackupCodec
import com.example.domain.HidayatBackupPayload
import com.example.domain.HidayatDeepLinkDestination
import com.example.domain.HidayatDeepLinkParser
import com.example.domain.KhatmaPlannerEngine
import com.example.domain.NetworkResilienceRegistry
import com.example.domain.RemoteQuranSearchMatch
import com.example.domain.UnifiedSearchEngine
import com.example.domain.UnifiedSearchScope
import com.example.domain.UnifiedSearchTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EcosystemExpansionTest {

    @Test
    fun unified_search_normalizes_arabic_and_returns_ranked_cross_corpus_hits() {
        val offlineAyahs = QuranSeedData.initialOfflineAyahs

        // Numeric surah lookup (Surah 112 Al-Ikhlas)
        val surahByNumber = UnifiedSearchEngine.search(
            rawQuery = "112",
            scope = UnifiedSearchScope.QURAN,
            surahs = QuranSeedData.allSurahsMetadata
        )
        assertTrue(surahByNumber.isNotEmpty())
        val firstSurah = surahByNumber.first().target as UnifiedSearchTarget.OpenSurahPage
        assertEquals(112, firstSurah.surahId)
        assertEquals(604, firstSurah.startPage)

        // Diacritic-insensitive + Hamza-normalized search across Quran + Library + Azkar + Names
        val broadHits = UnifiedSearchEngine.search(
            rawQuery = "الإخلآص",
            scope = UnifiedSearchScope.ALL,
            surahs = QuranSeedData.allSurahsMetadata,
            cachedAyahs = offlineAyahs,
            books = IslamicLibraryCatalog.books,
            azkarCategories = AzkarSeedData.categories,
            azkar = AzkarSeedData.azkar,
            namesOfAllah = IslamicExtraData.namesOfAllah
        )
        assertTrue("Normalized Arabic search must match Surah Al-Ikhlas", broadHits.any { it.id == "surah_112" })

        val ayahHits = UnifiedSearchEngine.search(
            rawQuery = "الصمد",
            scope = UnifiedSearchScope.QURAN,
            surahs = QuranSeedData.allSurahsMetadata,
            cachedAyahs = offlineAyahs
        )
        assertTrue("Normalized Arabic search must match Ayah text", ayahHits.any { it.id.startsWith("ayah_") })

        // Library book search by author / title
        val libraryHits = UnifiedSearchEngine.search(
            rawQuery = "ابن كثير",
            scope = UnifiedSearchScope.LIBRARY,
            books = IslamicLibraryCatalog.books
        )
        assertTrue(libraryHits.isNotEmpty())
        assertTrue(libraryHits.all { it.scope == UnifiedSearchScope.LIBRARY })

        // Azkar & Names of Allah scoped searches
        val namesHits = UnifiedSearchEngine.search(
            rawQuery = "الرحمن",
            scope = UnifiedSearchScope.NAMES,
            namesOfAllah = IslamicExtraData.namesOfAllah
        )
        assertTrue(namesHits.isNotEmpty())

        // Too-short non-numeric queries safely return empty
        assertTrue(UnifiedSearchEngine.search("ا", books = IslamicLibraryCatalog.books).isEmpty())
    }

    @Test
    fun khatma_planner_calculates_quotas_juz_boundaries_and_completion_estimates() {
        assertEquals(41, KhatmaPlannerEngine.calculateDailyQuota(15))
        assertEquals(21, KhatmaPlannerEngine.calculateDailyQuota(30))
        assertEquals(11, KhatmaPlannerEngine.calculateDailyQuota(60))
        assertEquals(7, KhatmaPlannerEngine.calculateDailyQuota(90))
        assertEquals(2, KhatmaPlannerEngine.calculateDailyQuota(5000)) // Clamped to max 365 days (ceil(604/365) = 2)

        assertEquals(1, KhatmaPlannerEngine.juzForPage(1))
        assertEquals(1, KhatmaPlannerEngine.juzForPage(21))
        assertEquals(15, KhatmaPlannerEngine.juzForPage(300))
        assertEquals(30, KhatmaPlannerEngine.juzForPage(582))
        assertEquals(30, KhatmaPlannerEngine.juzForPage(604))

        val midSummary = KhatmaPlannerEngine.summarize(
            isActive = true,
            targetDays = 30,
            currentPage = 302,
            pagesReadToday = 21,
            streakDays = 14
        )
        assertTrue(midSummary.isTodayGoalMet)
        assertEquals(50, midSummary.completionPercent)
        assertEquals(302, midSummary.pagesRemaining)
        assertEquals(14, midSummary.streakDays)
        assertTrue(midSummary.recommendedTodayRangeLabel.contains("أتممت ورد اليوم"))
    }

    @Test
    fun backup_codec_round_trips_validates_headers_and_clamps_out_of_range_values() {
        val original = HidayatBackupPayload(
            exportedAtMillis = 1_760_000_000_000L,
            themeMode = 2,
            selectedCity = "القاهرة",
            cityLat = 30.0444,
            cityLon = 31.2357,
            cityTz = 2.0,
            calcMethod = 1,
            asrMadhab = 1,
            muezzinId = "husary",
            perPrayerMuezzins = mapOf(
                "fajr" to "alafasy",
                "dhuhr" to "husary",
                "asr" to "",
                "maghrib" to "abdulbasit",
                "isha" to ""
            ),
            prayerAlertModes = mapOf(
                "fajr" to 0,
                "sunrise" to 2,
                "dhuhr" to 0,
                "asr" to 1,
                "maghrib" to 0,
                "isha" to 0
            ),
            offsetFajr = -2,
            offsetMaghrib = 3,
            quranReciter = "ar.alafasy",
            lastMushafPage = 412,
            mushafSepiaDark = true,
            mushafEdition = 1,
            mushafBookmarkPages = setOf(1, 255, 604),
            tasbihTotal = 990,
            tasbihTarget = 100,
            libraryFavorites = setOf("tafsir_ibn_kathir", "sahih_bukhari"),
            libraryLastBookId = "tafsir_ibn_kathir",
            libraryFontSize = 24f,
            khatmaActive = true,
            khatmaTargetDays = 60,
            khatmaStreakDays = 9,
            khatmaLastReadDate = "2026-12-03"
        )

        val json = HidayatBackupCodec.encode(original)
        val decodedResult = HidayatBackupCodec.decode(json)
        assertTrue("Encoded JSON should decode cleanly", decodedResult.isSuccess)
        val decoded = decodedResult.getOrThrow()

        assertEquals(original.selectedCity, decoded.selectedCity)
        assertEquals(original.perPrayerMuezzins["dhuhr"], decoded.perPrayerMuezzins["dhuhr"])
        assertEquals(original.lastMushafPage, decoded.lastMushafPage)
        assertEquals(original.mushafBookmarkPages, decoded.mushafBookmarkPages)
        assertEquals(original.libraryFavorites, decoded.libraryFavorites)
        assertEquals(original.khatmaTargetDays, decoded.khatmaTargetDays)
        assertEquals(original.khatmaStreakDays, decoded.khatmaStreakDays)

        // Malformed & foreign JSON rejection
        assertTrue(HidayatBackupCodec.decode("not json").isFailure)
        assertTrue(HidayatBackupCodec.decode("""{"app":"OtherApp","schemaVersion":1}""").isFailure)
        assertTrue(HidayatBackupCodec.decode("""{"app":"Hidayat","schemaVersion":99}""").isFailure)

        // Out-of-bounds values must be safely clamped
        val maliciousJson = """
            {
              "app": "Hidayat",
              "schemaVersion": 1,
              "quran": { "lastMushafPage": 9999, "khatmaTargetDays": 2, "bookmarkPages": [0, 50, 999] },
              "adhan": { "offsets": { "fajr": -99, "isha": 99 }, "volume": 9.5 }
            }
        """.trimIndent()
        val clamped = HidayatBackupCodec.decode(maliciousJson).getOrThrow()
        assertEquals(604, clamped.lastMushafPage)
        assertEquals(7, clamped.khatmaTargetDays)
        assertEquals(setOf(50), clamped.mushafBookmarkPages)
        assertEquals(-30, clamped.offsetFajr)
        assertEquals(30, clamped.offsetIsha)
        assertEquals(1.0f, clamped.adhanVolume)
    }

    @Test
    fun network_resilience_circuit_breaker_opens_after_three_failures_and_recovers() {
        NetworkResilienceRegistry.resetAll()
        val t0 = 1_000_000L
        assertTrue(NetworkResilienceRegistry.allowRequest("alquran_cloud", t0))

        NetworkResilienceRegistry.recordFailure("alquran_cloud", t0)
        NetworkResilienceRegistry.recordFailure("alquran_cloud", t0 + 100)
        val degradedSnap = NetworkResilienceRegistry.snapshots(t0 + 200).first { it.serviceId == "alquran_cloud" }
        assertEquals(ApiCircuitState.DEGRADED, degradedSnap.state)
        assertTrue(NetworkResilienceRegistry.allowRequest("alquran_cloud", t0 + 200))

        // 3rd consecutive failure opens the circuit for 60s
        NetworkResilienceRegistry.recordFailure("alquran_cloud", t0 + 300)
        assertFalse(NetworkResilienceRegistry.allowRequest("alquran_cloud", t0 + 1_000))
        val openSnap = NetworkResilienceRegistry.snapshots(t0 + 1_000).first { it.serviceId == "alquran_cloud" }
        assertEquals(ApiCircuitState.OPEN_OFFLINE_FALLBACK, openSnap.state)

        // After 60_000ms cooldown, request is permitted again
        assertTrue(NetworkResilienceRegistry.allowRequest("alquran_cloud", t0 + 61_000))

        NetworkResilienceRegistry.resetAll()
        val healthySnap = NetworkResilienceRegistry.snapshots(t0 + 61_000).first { it.serviceId == "alquran_cloud" }
        assertEquals(ApiCircuitState.HEALTHY, healthySnap.state)
    }

    @Test
    fun deep_link_parser_handles_all_routes_and_clamps_bounds() {
        assertNull(HidayatDeepLinkParser.parse(null))
        assertNull(HidayatDeepLinkParser.parse("https://example.com/mushaf"))
        assertNull(HidayatDeepLinkParser.parse("hidayat://unknown/route"))

        assertEquals(HidayatDeepLinkDestination.Search, HidayatDeepLinkParser.parse("hidayat://search"))
        assertEquals(HidayatDeepLinkDestination.Khatma, HidayatDeepLinkParser.parse("hidayat://open/khatma"))
        assertEquals(HidayatDeepLinkDestination.Adhan, HidayatDeepLinkParser.parse("hidayat://adhan"))

        val mushaf = HidayatDeepLinkParser.parse("hidayat://open/mushaf?page=999&surah=2") as HidayatDeepLinkDestination.Quran
        assertEquals(604, mushaf.page)
        assertEquals(2, mushaf.surahId)
        assertFalse(mushaf.muallim)

        val muallim = HidayatDeepLinkParser.parse("hidayat://open/muallim?page=50") as HidayatDeepLinkDestination.Quran
        assertEquals(50, muallim.page)
        assertTrue(muallim.muallim)

        val library = HidayatDeepLinkParser.parse("hidayat://open/library?book=tafsir_ibn_kathir") as HidayatDeepLinkDestination.Library
        assertEquals("tafsir_ibn_kathir", library.bookId)
    }

    @Test
    fun unified_search_matches_quran_landmarks_utility_intents_and_deduplicates_remote_hits() {
        val kursiHits = UnifiedSearchEngine.search(
            rawQuery = "آية الكرسي",
            scope = UnifiedSearchScope.ALL,
            surahs = QuranSeedData.allSurahsMetadata
        )
        val kursiTarget = kursiHits.firstOrNull { it.id == "landmark_kursi" }?.target as? UnifiedSearchTarget.OpenSurahPage
        assertTrue("Expected landmark_kursi hit", kursiTarget != null)
        assertEquals(2, kursiTarget!!.surahId)
        assertEquals(42, kursiTarget.startPage)

        val qiblaHits = UnifiedSearchEngine.search(rawQuery = "القبلة", scope = UnifiedSearchScope.ALL)
        val qiblaTarget = qiblaHits.firstOrNull { it.id == "util_qibla" }?.target as? UnifiedSearchTarget.OpenUtility
        assertEquals("qibla", qiblaTarget?.routeKey)

        val khatmaHits = UnifiedSearchEngine.search(rawQuery = "الختمة", scope = UnifiedSearchScope.ALL)
        val khatmaTarget = khatmaHits.firstOrNull { it.id == "util_khatma" }?.target as? UnifiedSearchTarget.OpenUtility
        assertEquals("khatma", khatmaTarget?.routeKey)

        // Ensure remote merge deduplicates matching global ayah IDs and appends novel ones
        val existing = listOf(
            com.example.domain.UnifiedSearchHit(
                id = "ayah_262",
                scope = UnifiedSearchScope.QURAN,
                badge = "البقرة : 255",
                title = "آية الكرسي المحلية",
                subtitle = "سورة البقرة",
                snippet = "",
                relevanceScore = 88,
                target = UnifiedSearchTarget.OpenSurahPage(2, 42)
            )
        )
        val remote = listOf(
            RemoteQuranSearchMatch(262, 2, "البقرة", 255, "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ"),
            RemoteQuranSearchMatch(286, 2, "البقرة", 279, "فَأْذَنُوا بِحَرْبٍ مِنَ اللَّهِ")
        )
        val merged = UnifiedSearchEngine.mergeRemoteQuranMatches(existing, remote)
        assertEquals(1, merged.count { it.id == "ayah_262" })
        assertTrue(merged.any { it.id == "ayah_286" })
    }

    @Test
    fun network_resilience_classifies_cdn_urls_and_validates_pdf_magic_header() {
        assertEquals(
            "hadith_api",
            NetworkResilienceRegistry.classifyServiceId("https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-bukhari.min.json")
        )
        assertEquals(
            "hadith_api",
            NetworkResilienceRegistry.classifyServiceId("https://cdn.jsdelivr.net/gh/AhmedBaset/hadith-json@main/db/by_book/the_9_books/bukhari.json")
        )
        assertEquals(
            "tafsir_api",
            NetworkResilienceRegistry.classifyServiceId("https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/ar-tafsir-ibn-kathir/1.json")
        )
        assertEquals(
            "archive_org",
            NetworkResilienceRegistry.classifyServiceId("https://archive.org/download/example/book.pdf")
        )
        assertEquals(
            "alquran_cloud",
            NetworkResilienceRegistry.classifyServiceId("https://api.alquran.cloud/v1/search/الصبر/all/quran-simple-clean")
        )
        assertEquals(
            "quran_com_v4",
            NetworkResilienceRegistry.classifyServiceId("https://api.quran.com/api/v4/verses/by_page/1")
        )

        val validPdf = "%PDF-1.7\n...".toByteArray(Charsets.US_ASCII)
        val fakeHtml = "<!DOCTYPE html><html>404</html>".toByteArray(Charsets.US_ASCII)
        val tooShort = "%PDF".toByteArray(Charsets.US_ASCII)
        assertTrue(NetworkResilienceRegistry.isValidPdfHeader(validPdf))
        assertFalse(NetworkResilienceRegistry.isValidPdfHeader(fakeHtml))
        assertFalse(NetworkResilienceRegistry.isValidPdfHeader(tooShort))
    }
}
