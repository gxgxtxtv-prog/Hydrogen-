package com.example

import com.example.data.AzkarSeedData
import com.example.data.IslamicExtraData
import com.example.data.QuranSeedData
import com.example.domain.PrayerCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun quran_seed_data_is_complete() {
        assertEquals(114, QuranSeedData.allSurahsMetadata.size)
        assertEquals(114, QuranSeedData.surahStartPages.size)
        assertEquals(1, QuranSeedData.startPageForSurah(1))
        assertEquals(604, QuranSeedData.startPageForSurah(114))
        assertEquals(30, QuranSeedData.juzStartPages.size)
        assertTrue(QuranSeedData.initialOfflineAyahs.isNotEmpty())
        assertTrue(QuranSeedData.buildOfflineMushafAyahs().any { it.pageNumber == 1 })
        assertTrue(QuranSeedData.buildOfflineMushafAyahs().any { it.pageNumber == 604 })
        assertEquals(7, QuranSeedData.initialOfflineAyahs.count { it.surahId == 1 })
        // Verify Surahs 105..114 are pre-seeded offline
        for (surahId in listOf(103, 105, 106, 107, 108, 109, 110, 111, 112, 113, 114)) {
            assertTrue("Missing offline ayahs for surah $surahId", QuranSeedData.initialOfflineAyahs.any { it.surahId == surahId })
        }
    }

    @Test
    fun azkar_radio_and_names_seed_data_are_valid() {
        assertEquals(7, AzkarSeedData.categories.size)
        assertTrue("Expected complete Hisn al-Muslim azkar >= 100", AzkarSeedData.azkar.size >= 100)
        assertTrue("Expected morning azkar >= 28", AzkarSeedData.azkar.count { it.categoryId == 1 } >= 28)
        assertTrue("Expected evening azkar >= 28", AzkarSeedData.azkar.count { it.categoryId == 2 } >= 28)
        assertTrue("Expected post-prayer azkar >= 12", AzkarSeedData.azkar.count { it.categoryId == 3 } >= 12)
        assertTrue("Expected sleep azkar >= 14", AzkarSeedData.azkar.count { it.categoryId == 4 } >= 14)

        // Ensure no summarized Surahs remain, full Surahs exist separately, and numbered verse markers are used
        assertTrue(AzkarSeedData.azkar.none { it.text.contains("قراءة سورة الإخلاص") })
        assertTrue("Empty Unicode verse circle ۝ must not appear in Azkar text", AzkarSeedData.azkar.none { it.text.contains("۝") })
        for (catId in listOf(1, 2, 3, 4)) {
            val catAzkar = AzkarSeedData.azkar.filter { it.categoryId == catId }
            assertTrue("Cat $catId missing full Al-Ikhlas", catAzkar.any { it.text.contains("قُلْ هُوَ اللَّهُ أَحَدٌ") && it.text.contains("كُفُوًا أَحَدٌ") && it.text.contains("﴿١﴾") })
            assertTrue("Cat $catId missing full Al-Falaq", catAzkar.any { it.text.contains("قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ") && it.text.contains("إِذَا حَسَدَ") && it.text.contains("﴿٥﴾") })
            assertTrue("Cat $catId missing full An-Nas", catAzkar.any { it.text.contains("قُلْ أَعُوذُ بِرَبِّ النَّاسِ") && it.text.contains("مِنَ الْجِنَّةِ وَالنَّاسِ") && it.text.contains("﴿٦﴾") })
        }
        assertTrue(
            "Sleep Azkar must contain full Al-Baqarah 285-286",
            AzkarSeedData.azkar.any { it.categoryId == 4 && it.text.contains("فَانصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ") && it.text.contains("﴿٢٨٦﴾") }
        )

        // Verify every category has azkar
        for (cat in AzkarSeedData.categories) {
            assertTrue("Category ${cat.id} should not be empty", AzkarSeedData.azkar.any { it.categoryId == cat.id })
        }
        assertTrue(AzkarSeedData.radioStations.size >= 6)
        assertTrue(AzkarSeedData.radioStations.first().name.contains("القاهرة"))
        assertTrue(AzkarSeedData.radioStations.first().url.startsWith("https://"))
        assertEquals(99, IslamicExtraData.namesOfAllah.size)
        val hijriMonth = IslamicExtraData.getCurrentHijriMonthSummary()
        assertTrue(hijriMonth.days.size in 29..30)
        assertEquals(3, hijriMonth.days.count { it.isWhiteDay })
    }

    @Test
    fun prayer_calculator_and_qibla_bearing_are_accurate() {
        val schedule = PrayerCalculator.calculate(
            year = 2026,
            month = 6,
            day = 15,
            lat = 30.0444,
            lon = 31.2357,
            tzOffsetHours = 2.0,
            method = 1
        )
        assertTrue(schedule.fajrMinutes < schedule.sunriseMinutes)
        assertTrue(schedule.sunriseMinutes < schedule.dhuhrMinutes)
        assertTrue(schedule.dhuhrMinutes < schedule.asrMinutes)
        assertTrue(schedule.asrMinutes < schedule.maghribMinutes)
        assertTrue(schedule.maghribMinutes < schedule.ishaMinutes)

        val bearing = PrayerCalculator.calculateQiblaBearing(30.0444, 31.2357)
        assertTrue("Expected bearing around 136 deg, got $bearing", bearing in 125.0..145.0)
        assertEquals(0, PrayerCalculator.calculateDistanceToKaabaKm(21.4225, 39.8262))
    }

    @Test
    fun adhan_engine_madhab_offsets_windows_and_catalog_are_accurate() {
        val shafi = PrayerCalculator.calculate(2026, 6, 15, 30.0444, 31.2357, 2.0, 1, asrMadhab = 0)
        val hanafi = PrayerCalculator.calculate(2026, 6, 15, 30.0444, 31.2357, 2.0, 1, asrMadhab = 1)
        assertTrue("Hanafi Asr must be later than Shafi Asr", hanafi.asrMinutes > shafi.asrMinutes + 30)

        val offsetted = PrayerCalculator.calculate(
            2026, 6, 15, 30.0444, 31.2357, 2.0, 1,
            offsets = com.example.domain.PrayerOffsets(fajr = -3, dhuhr = 5)
        )
        assertEquals(shafi.fajrMinutes - 3, offsetted.fajrMinutes)
        assertEquals(shafi.dhuhrMinutes + 5, offsetted.dhuhrMinutes)

        val windows = PrayerCalculator.calculateSacredWindows(shafi, isFriday = true)
        assertTrue(windows.isFriday)
        assertTrue(windows.duhaStartMinutes > shafi.sunriseMinutes)
        assertTrue(windows.lastThirdStartMinutes != windows.islamicMidnightMinutes)

        val monthly = PrayerCalculator.calculateMonthlySchedule(2026, 6, 21.4225, 39.8262, 3.0, 0)
        assertEquals(30, monthly.size)
        assertEquals(1, monthly.first().dayOfMonth)
        assertEquals(30, monthly.last().dayOfMonth)

        assertTrue(com.example.domain.AdhanCatalog.muezzins.none { it.id == "offline_chime" })
        assertTrue(com.example.domain.AdhanCatalog.curatedMuezzins.none { it.archiveItemId == "90_Azan" || it.archiveItemId == "151_Azan" })
        assertTrue(com.example.domain.AdhanCatalog.curatedMuezzins.size >= 30)
        assertEquals(10, com.example.domain.AdhanCatalog.top10Muezzins.size)
        assertTrue(
            "Default Sheikh alafasy must ship with a verified direct https URL",
            com.example.domain.AdhanCatalog.findMuezzin("alafasy").streamUrl.startsWith("https://")
        )

        val nonBlankUrls = com.example.domain.AdhanCatalog.curatedMuezzins
            .map { it.streamUrl }
            .filter { it.isNotBlank() }
        assertTrue(nonBlankUrls.all { it.startsWith("https://") })
        assertEquals("Every non-blank curated streamUrl must belong strictly 1-to-1 to a single Muezzin", nonBlankUrls.size, nonBlankUrls.distinct().size)
        assertTrue(
            "All Top 10 featured voices must either have a direct https URL or single-artist Archive item",
            com.example.domain.AdhanCatalog.top10Muezzins.all {
                it.streamUrl.startsWith("https://") || (it.archiveItemId.isNotBlank() && it.singleArtistArchive)
            }
        )

        assertTrue(com.example.domain.AdhanCatalog.preAdhanMinuteOptions.containsAll(listOf(5, 10, 15, 20, 30, 45)))
        assertEquals(7, com.example.domain.AdhanCatalog.sunnahPhrases.size)
        assertTrue(com.example.domain.AdhanCatalog.AFTER_ADHAN_DUA.contains("اللَّهُمَّ رَبَّ هَذِهِ الدَّعْوَةِ التَّامَّةِ"))
    }

    @Test
    fun mushaf_editions_and_tajweed_catalog_are_complete() {
        val madaniUrls = com.example.domain.MushafUrlResolver.urlsForPage(1, com.example.domain.MushafEdition.MADANI_HD)
        val tajweedUrls = com.example.domain.MushafUrlResolver.urlsForPage(604, com.example.domain.MushafEdition.TAJWEED_COLOR)
        assertTrue(madaniUrls.first().contains("width_1920/page001.png"))
        assertTrue(madaniUrls.size >= 4)
        assertTrue(tajweedUrls.size >= 4)
        assertTrue(tajweedUrls.all { it.startsWith("https://") })
        assertTrue(com.example.domain.TajweedGuideCatalog.rules.size >= 14)
        assertEquals(4, com.example.domain.TajweedCategory.entries.size)

        val parsed = com.example.domain.TajweedAnnotatedParser.parseToAnnotatedString(
            "بِسْمِ اللَّهِ [n:[مَن يَعْمَلْ]]",
            isNightPaper = false
        )
        assertTrue(parsed.text.contains("مَن يَعْمَلْ"))
        assertTrue(!parsed.text.contains("[n:"))
    }

    @Test
    fun adhan_audio_has_zero_platform_promos_and_supports_shaarawy_pre_adhan_and_gps_method() {
        val voices = com.example.domain.AdhanCatalog.curatedMuezzins
        assertTrue(
            "islamcan URLs and Karl Jenkins a3.mp3 must never appear",
            voices.none {
                it.streamUrl.contains("islamcan", ignoreCase = true) ||
                    it.fallbackUrl.contains("islamcan", ignoreCase = true) ||
                    it.streamUrl.endsWith("/a3.mp3", ignoreCase = true)
            }
        )
        assertTrue(com.example.domain.AdhanCatalog.SHAARAWY_ARCHIVE_ITEM.isNotBlank())
        assertTrue(com.example.domain.AdhanCatalog.shaarawyArchiveItems.isNotEmpty())
        assertEquals("دعاء ما بعد الاذان", com.example.domain.AdhanCatalog.normalizeForMatch("دعاء ما بعد الآذان"))

        assertEquals("اقتربت صلاة الفجر", com.example.domain.PreAdhanAudioManager.displayAnnouncementForPrayer("fajr", "الفجر"))
        assertEquals("اقتربت صلاة الظهر", com.example.domain.PreAdhanAudioManager.displayAnnouncementForPrayer("dhuhr", "الظهر"))
        assertEquals("اقتربت صلاة العصر", com.example.domain.PreAdhanAudioManager.displayAnnouncementForPrayer("asr", "العصر"))
        assertEquals("اقتربت صلاة المغرب", com.example.domain.PreAdhanAudioManager.displayAnnouncementForPrayer("maghrib", "المغرب"))
        assertEquals("اقتربت صلاة العشاء", com.example.domain.PreAdhanAudioManager.displayAnnouncementForPrayer("isha", "العشاء"))

        assertEquals(1, com.example.domain.LocationHelper.detectCalculationMethod("EG", 30.0, 31.2))
        assertEquals(0, com.example.domain.LocationHelper.detectCalculationMethod("SA", 21.4, 39.8))
        assertEquals(3, com.example.domain.LocationHelper.detectCalculationMethod("US", 40.7, -74.0))
        assertEquals(2, com.example.domain.LocationHelper.detectCalculationMethod("DE", 52.5, 13.4))
    }

    @Test
    fun muallim_page_layout_mapper_preserves_rtl_and_hit_testing() {
        val sampleVerses = listOf(
            com.example.data.remote.QuranComVerseDto(
                verseKey = "1:1",
                words = listOf(
                    com.example.data.remote.QuranComWordDto(textUthmani = "بِسْمِ", lineNumber = 2, charTypeName = "word"),
                    com.example.data.remote.QuranComWordDto(textUthmani = "اللَّهِ", lineNumber = 2, charTypeName = "word"),
                    com.example.data.remote.QuranComWordDto(textUthmani = "الرَّحْمَنِ", lineNumber = 3, charTypeName = "word")
                )
            ),
            com.example.data.remote.QuranComVerseDto(
                verseKey = "1:2",
                words = listOf(
                    com.example.data.remote.QuranComWordDto(textUthmani = "الْحَمْدُ", lineNumber = 3, charTypeName = "word")
                )
            )
        )
        val offlinePage1 = com.example.data.QuranSeedData.buildOfflineMushafAyahs().filter { it.pageNumber == 1 }
        val map = com.example.domain.MuallimPageLayoutMapper.mapFromQuranComVerses(1, sampleVerses, offlinePage1)
        val boxes1 = map.boxesForAyah(1, 1)
        val boxes2 = map.boxesForAyah(1, 2)
        assertEquals(2, boxes1.size)
        assertEquals(1, boxes2.size)
        // Line 3 is shared RTL: Ayah 1:1 occupies the right side, Ayah 1:2 occupies the left side
        val ayah1Line3 = boxes1.first { it.lineNumber == 3 }
        val ayah2Line3 = boxes2.first { it.lineNumber == 3 }
        assertTrue("Earlier Arabic ayah on same line must sit further right in RTL", ayah1Line3.rightFraction > ayah2Line3.rightFraction)
        assertEquals(1 to 1, map.hitTest((ayah1Line3.leftFraction + ayah1Line3.rightFraction) / 2f, (ayah1Line3.topFraction + ayah1Line3.bottomFraction) / 2f))
        assertEquals(1 to 2, map.hitTest((ayah2Line3.leftFraction + ayah2Line3.rightFraction) / 2f, (ayah2Line3.topFraction + ayah2Line3.bottomFraction) / 2f))

        // Offline fallback should map page 1 cleanly
        val fallbackMap = com.example.domain.MuallimPageLayoutMapper.buildOfflineFallbackMap(1, offlinePage1)
        assertTrue(fallbackMap.boxesForAyah(1, 1).isNotEmpty())
        assertTrue(fallbackMap.wordBoxesForAyah(1, 1).isNotEmpty())

        // Edition awareness: Tajweed vs Madani must produce distinct inner frame coordinates and word boxes
        val tajweedPage1 = com.example.domain.MuallimPageLayoutMapper.mapFromQuranComVerses(
            1, sampleVerses, offlinePage1, edition = com.example.domain.MushafEdition.TAJWEED_COLOR
        )
        val madaniPage1 = com.example.domain.MuallimPageLayoutMapper.mapFromQuranComVerses(
            1, sampleVerses, offlinePage1, edition = com.example.domain.MushafEdition.MADANI_HD
        )
        val tajweedAyah6 = tajweedPage1.wordBoxesForAyah(1, 6)
        val madaniAyah1 = madaniPage1.wordBoxesForAyah(1, 1)
        assertTrue(tajweedAyah6.isNotEmpty())
        assertTrue(madaniAyah1.isNotEmpty())
        assertTrue(
            "Tajweed ornate frame must sit inside narrower bounds than Madani",
            tajweedAyah6.first().rightFraction < 0.76f
        )

        // Word-by-word and letter-by-letter timeline progression
        val words = tajweedPage1.wordBoxesForAyah(1, 7)
        assertTrue(words.size >= 5)
        val earlyCursor = com.example.domain.MuallimPageLayoutMapper.resolveWordCursor(300L, 6000L, words)
        val lateCursor = com.example.domain.MuallimPageLayoutMapper.resolveWordCursor(5200L, 6000L, words)
        assertTrue("Later timestamp must advance to later word", lateCursor.activeWordIndex > earlyCursor.activeWordIndex)
        assertTrue(earlyCursor.activeWordCharProgress in 0f..1f)
    }

    @Test
    fun islamic_library_catalog_meets_size_uniqueness_and_category_requirements() {
        val books = com.example.data.IslamicLibraryCatalog.books
        assertTrue("Expected at least 100 Islamic library books, found ${books.size}", books.size >= 100)
        assertEquals("Every book id must be unique", books.size, books.map { it.id }.distinct().size)

        val fiqhCount = books.count { it.category == com.example.domain.LibraryCategory.FIQH }
        val hadithCount = books.count { it.category == com.example.domain.LibraryCategory.HADITH }
        val tafsirCount = books.count { it.category == com.example.domain.LibraryCategory.TAFSIR }

        assertTrue("Expected >= 35 Fiqh books, got $fiqhCount", fiqhCount >= 35)
        assertTrue("Expected >= 35 Hadith books, got $hadithCount", hadithCount >= 35)
        assertTrue("Expected >= 35 Tafsir books, got $tafsirCount", tafsirCount >= 35)
        assertTrue(books.all { it.sourceKey.isNotBlank() && it.author.isNotBlank() && it.keyTopics.isNotEmpty() })

        assertEquals("تفسير ابن كثير", com.example.domain.ArabicSearchNormalizer.normalize("تَفْسِيرُ ابْنِ كَثِير"))
        assertEquals("احكام الصلاه", com.example.domain.ArabicSearchNormalizer.normalize("أحكام الصلاة"))
    }
}
