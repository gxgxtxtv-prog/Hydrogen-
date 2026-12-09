package com.example.data

import com.example.data.remote.IslamicNetworkClient
import com.example.domain.DailyPrayerSchedule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class HidayatRepository(
    private val dao: HidayatDao,
    val preferences: HidayatPreferences
) {
    private val seedMutex = Mutex()
    private val fullQuranMutex = Mutex()
    private val radioSyncMutex = Mutex()
    private val aladhanSyncMutex = Mutex()

    @Volatile
    private var isSeeded = false

    companion object {
        private const val CURRENT_SEED_VERSION = 5
        private const val RADIO_SYNC_TTL_MS = 24L * 60L * 60L * 1000L
    }

    suspend fun ensureSeeded() {
        if (isSeeded) return
        seedMutex.withLock {
            if (isSeeded) return
            withContext(Dispatchers.IO) {
                if (dao.getSurahCount() < 114) {
                    dao.insertSurahs(QuranSeedData.allSurahsMetadata)
                    dao.insertAyahs(QuranSeedData.initialOfflineAyahs)
                }
                if (dao.getMushafPageCount(1) == 0) {
                    dao.insertMushafAyahs(QuranSeedData.buildOfflineMushafAyahs())
                }
                val savedSeedVersion = preferences.seedVersion.first()
                var seedUpdated = false
                if (savedSeedVersion < CURRENT_SEED_VERSION ||
                    dao.getAzkarCategoryCount() < AzkarSeedData.categories.size ||
                    dao.getAzkarCount() < AzkarSeedData.azkar.size
                ) {
                    dao.insertAzkarCategories(AzkarSeedData.categories)
                    dao.insertAzkar(AzkarSeedData.azkar)
                    seedUpdated = true
                }
                if (savedSeedVersion < CURRENT_SEED_VERSION || dao.getRadioStationCount() == 0) {
                    val favIds = dao.getFavoriteRadioIds().toSet()
                    val pinned = AzkarSeedData.radioStations.map { station ->
                        val keepFav = if (favIds.isEmpty()) station.isFavorite else favIds.contains(station.id)
                        station.copy(isFavorite = keepFav)
                    }
                    dao.insertRadioStations(pinned)
                    seedUpdated = true
                }
                if (seedUpdated && savedSeedVersion < CURRENT_SEED_VERSION) {
                    preferences.setSeedVersion(CURRENT_SEED_VERSION)
                }
                isSeeded = true
            }
        }
    }

    suspend fun downloadFullQuran(force: Boolean = false): Result<Int> = fullQuranMutex.withLock {
        withContext(Dispatchers.IO) {
            ensureSeeded()
            if (!force &&
                dao.getCachedMushafPageCountSync() >= 604 &&
                dao.getTotalQuranAyahsCountSync() >= 6236
            ) {
                return@withContext Result.success(604)
            }
            return@withContext try {
                val uthmaniRes = IslamicNetworkClient.quranApi.getFullQuranUthmani()
                val uthmaniSurahs = uthmaniRes.data?.surahs.orEmpty()
                if (uthmaniRes.code != 200 || uthmaniSurahs.size < 114) {
                    return@withContext Result.failure(Exception("تعذر جلب بيانات المصحف الكامل"))
                }

                val tafsirByGlobalNumber = runCatching {
                    val tafsirRes = IslamicNetworkClient.quranApi.getFullQuranTafsir()
                    buildMap<Int, String>(6300) {
                        tafsirRes.data?.surahs?.forEach { surah ->
                            surah.ayahs.forEach { ayah ->
                                put(ayah.number, ayah.text)
                            }
                        }
                    }
                }.getOrDefault(emptyMap())

                val mushafEntities = ArrayList<MushafAyahEntity>(6300)
                val quranEntities = ArrayList<QuranAyah>(6300)

                for (surah in uthmaniSurahs) {
                    val fallbackName = QuranSeedData.allSurahsMetadata
                        .find { it.id == surah.number }?.name ?: surah.name
                    val cleanSurahName = surah.name
                        .removePrefix("سُورَةُ ")
                        .removePrefix("سورة ")
                        .trim()
                        .ifBlank { fallbackName }

                    for (ayah in surah.ayahs) {
                        val cleanedText = stripLeadingBismillah(surah.number, ayah.numberInSurah, ayah.text)
                            .ifBlank { ayah.text }
                        mushafEntities.add(
                            MushafAyahEntity(
                                globalAyahId = ayah.number,
                                pageNumber = ayah.page.coerceIn(1, 604),
                                surahId = surah.number,
                                surahName = cleanSurahName,
                                ayahNumber = ayah.numberInSurah,
                                text = cleanedText,
                                juzNumber = ayah.juz.coerceIn(1, 30)
                            )
                        )
                        quranEntities.add(
                            QuranAyah(
                                id = ayah.number,
                                surahId = surah.number,
                                ayahNumber = ayah.numberInSurah,
                                text = cleanedText,
                                translation = "",
                                tafsir = tafsirByGlobalNumber[ayah.number].orEmpty()
                            )
                        )
                    }
                }

                mushafEntities.chunked(500).forEach { chunk ->
                    dao.insertMushafAyahs(chunk)
                }
                quranEntities.chunked(500).forEach { chunk ->
                    dao.insertAyahs(chunk)
                }
                Result.success(dao.getCachedMushafPageCountSync())
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun loadSurahFromNetworkIfNeeded(surahId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        ensureSeeded()
        val expectedCount = QuranSeedData.allSurahsMetadata.find { it.id == surahId }?.totalAyahs ?: 0
        val cachedCount = dao.getAyahCountForSurah(surahId)
        if (cachedCount >= expectedCount && expectedCount > 0) {
            return@withContext Result.success(Unit)
        }
        return@withContext try {
            val response = IslamicNetworkClient.quranApi.getSurahWithTafsirAndTranslation(surahId)
            if (response.code == 200 && response.data.size >= 3) {
                val uthmani = response.data[0].ayahs
                val tafsir = response.data[1].ayahs
                val english = response.data[2].ayahs
                val entities = uthmani.mapIndexed { idx, ayah ->
                    val cleanedText = stripLeadingBismillah(surahId, ayah.numberInSurah, ayah.text)
                    QuranAyah(
                        id = ayah.number,
                        surahId = surahId,
                        ayahNumber = ayah.numberInSurah,
                        text = cleanedText.ifBlank { ayah.text },
                        translation = english.getOrNull(idx)?.text.orEmpty(),
                        tafsir = tafsir.getOrNull(idx)?.text.orEmpty()
                    )
                }
                dao.insertAyahs(entities)
                Result.success(Unit)
            } else {
                Result.failure(Exception("تعذر تحميل السورة حاليًا"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loadMushafPageIfNeeded(pageNumber: Int, forceRefresh: Boolean = false): Result<Unit> =
        withContext(Dispatchers.IO) {
            ensureSeeded()
            val targetPage = pageNumber.coerceIn(1, 604)
            if (!forceRefresh && dao.getMushafPageCount(targetPage) > 0) {
                return@withContext Result.success(Unit)
            }
            return@withContext try {
                val response = IslamicNetworkClient.quranApi.getMushafPage(targetPage)
                val pageData = response.data
                if (response.code == 200 && pageData != null && pageData.ayahs.isNotEmpty()) {
                    val entities = pageData.ayahs.map { ayah ->
                        val cleanedText = stripLeadingBismillah(ayah.surah.number, ayah.numberInSurah, ayah.text)
                        val cleanSurahName = ayah.surah.name
                            .removePrefix("سُورَةُ ")
                            .removePrefix("سورة ")
                            .trim()
                        MushafAyahEntity(
                            globalAyahId = ayah.number,
                            pageNumber = targetPage,
                            surahId = ayah.surah.number,
                            surahName = cleanSurahName.ifBlank {
                                QuranSeedData.allSurahsMetadata.find { it.id == ayah.surah.number }?.name ?: ayah.surah.name
                            },
                            ayahNumber = ayah.numberInSurah,
                            text = cleanedText.ifBlank { ayah.text },
                            juzNumber = ayah.juz
                        )
                    }
                    dao.insertMushafAyahs(entities)
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("تعذر تحميل الصفحة $targetPage"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun syncRadiosFromApi(force: Boolean = false): Result<Int> = radioSyncMutex.withLock {
        withContext(Dispatchers.IO) {
            ensureSeeded()
            if (!force) {
                val now = System.currentTimeMillis()
                val lastSync = preferences.radioLastSyncMillis.first()
                val stationCount = dao.getRadioStationCount()
                if (stationCount > AzkarSeedData.radioStations.size &&
                    lastSync > 0L &&
                    (now - lastSync) in 0 until RADIO_SYNC_TTL_MS
                ) {
                    return@withContext Result.success(0)
                }
            }
            return@withContext try {
                val response = IslamicNetworkClient.mp3QuranRadioApi.getArabicRadios()
                val favIds = dao.getFavoriteRadioIds().toSet()
                val pinnedUrls = AzkarSeedData.radioStations.map { it.url.trim().lowercase() }.toSet()
                val remoteStations = response.radios
                    .asSequence()
                    .filter { it.url.startsWith("http", ignoreCase = true) && it.name.isNotBlank() }
                    .filter { dto -> !pinnedUrls.contains(dto.url.trim().lowercase()) }
                    .distinctBy { it.name.trim() }
                    .take(80)
                    .map { dto ->
                        val stableId = 1000 + dto.id
                        val subtitle = when {
                            dto.name.contains("ترجمة") -> "تفسير وترجمة معاني القرآن"
                            dto.name.contains("تفسير") || dto.name.contains("فتاوى") -> "برامج دينية وتفسير مباشر"
                            dto.name.contains("سيرة") || dto.name.contains("أذكار") -> "أذكار وسيرة نبوية"
                            else -> "بث قرآني مباشر عبر شبكة MP3Quran"
                        }
                        RadioStation(
                            id = stableId,
                            name = dto.name.trim(),
                            subtitle = subtitle,
                            url = dto.url.trim(),
                            isFavorite = favIds.contains(stableId)
                        )
                    }
                    .toList()
                if (remoteStations.isNotEmpty()) {
                    dao.insertRadioStations(remoteStations)
                }
                preferences.setRadioLastSyncMillis(System.currentTimeMillis())
                Result.success(remoteStations.size)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun syncAladhanIfStale(
        lat: Double,
        lon: Double,
        method: Int,
        school: Int,
        city: String
    ): DailyPrayerSchedule? = withContext(Dispatchers.IO) {
        val cal = Calendar.getInstance()
        val ddMmYyyy = String.format(
            Locale.US,
            "%02d-%02d-%04d",
            cal.get(Calendar.DAY_OF_MONTH),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.YEAR)
        )
        val signature = String.format(
            Locale.US,
            "%s|%.3f|%.3f|%d|%d",
            ddMmYyyy,
            lat,
            lon,
            method,
            school
        )
        parseTimingsCsv(preferences.getCachedAladhanTimings(signature))?.let {
            return@withContext it
        }

        aladhanSyncMutex.withLock {
            parseTimingsCsv(preferences.getCachedAladhanTimings(signature))?.let {
                return@withLock it
            }
            val aladhanMethod = when (method) {
                0 -> 4
                1 -> 5
                2 -> 3
                else -> 2
            }
            return@withLock try {
                val resp = IslamicNetworkClient.aladhanApi.getTimings(
                    dateDdMmYyyy = ddMmYyyy,
                    latitude = lat,
                    longitude = lon,
                    method = aladhanMethod,
                    school = school
                )
                val t = resp.data?.timings
                if (resp.code == 200 && t != null) {
                    val base = DailyPrayerSchedule(
                        fajrMinutes = parseHm(t.Fajr),
                        sunriseMinutes = parseHm(t.Sunrise),
                        dhuhrMinutes = parseHm(t.Dhuhr),
                        asrMinutes = parseHm(t.Asr),
                        maghribMinutes = parseHm(t.Maghrib),
                        ishaMinutes = parseHm(t.Isha)
                    )
                    val csv = "${base.fajrMinutes},${base.sunriseMinutes},${base.dhuhrMinutes},${base.asrMinutes},${base.maghribMinutes},${base.ishaMinutes}"
                    preferences.saveCachedAladhanTimings(signature, csv)
                    val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
                    dao.insertPrayerTimes(
                        PrayerTimesCache(
                            date = todayKey,
                            fajr = base.formatTime24(base.fajrMinutes),
                            sunrise = base.formatTime24(base.sunriseMinutes),
                            dhuhr = base.formatTime24(base.dhuhrMinutes),
                            asr = base.formatTime24(base.asrMinutes),
                            maghrib = base.formatTime24(base.maghribMinutes),
                            isha = base.formatTime24(base.ishaMinutes),
                            city = city
                        )
                    )
                    base
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun parseTimingsCsv(raw: String?): DailyPrayerSchedule? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split(",").mapNotNull { it.trim().toIntOrNull() }
        if (parts.size != 6) return null
        return DailyPrayerSchedule(
            fajrMinutes = parts[0],
            sunriseMinutes = parts[1],
            dhuhrMinutes = parts[2],
            asrMinutes = parts[3],
            maghribMinutes = parts[4],
            ishaMinutes = parts[5]
        )
    }

    private fun parseHm(raw: String): Int {
        val clean = raw.substringBefore(" ").trim()
        val parts = clean.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }

    private fun stripLeadingBismillah(surahId: Int, ayahNumber: Int, text: String): String {
        if (surahId == 1 || surahId == 9 || ayahNumber != 1) return text
        val prefixes = listOf(
            "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ ",
            "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ",
            "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ "
        )
        var result = text
        for (p in prefixes) {
            if (result.startsWith(p)) {
                result = result.removePrefix(p).trim()
                break
            }
        }
        return result
    }
}

