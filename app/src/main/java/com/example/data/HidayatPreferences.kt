package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hidayat_prefs")

class HidayatPreferences(private val context: Context) {

    companion object {
        val THEME_MODE = intPreferencesKey("theme_mode") // 0: Auto, 1: Light, 2: Dark Emerald, 3: AMOLED Obsidian
        val SELECTED_CITY = stringPreferencesKey("selected_city")
        val CITY_LAT = doublePreferencesKey("city_lat")
        val CITY_LON = doublePreferencesKey("city_lon")
        val CITY_TZ = doublePreferencesKey("city_tz")
        val CALC_METHOD = intPreferencesKey("calc_method") // 0: Umm al-Qura, 1: Egyptian, 2: MWL, 3: ISNA
        val RADIO_URL = stringPreferencesKey("radio_url")
        val RADIO_STATION_ID = intPreferencesKey("radio_station_id")
        val QURAN_FONT_SIZE = floatPreferencesKey("quran_font_size")
        val SHOW_TRANSLATION = booleanPreferencesKey("show_translation")
        val SHOW_TAFSIR = booleanPreferencesKey("show_tafsir")
        val LAST_READ_SURAH = intPreferencesKey("last_read_surah")
        val LAST_READ_AYAH = intPreferencesKey("last_read_ayah")
        val TASBIH_TOTAL = intPreferencesKey("tasbih_total")
        val TASBIH_TODAY = intPreferencesKey("tasbih_today")
        val TASBIH_DATE = stringPreferencesKey("tasbih_date")
        val TASBIH_TARGET = intPreferencesKey("tasbih_target")
        val TASBIH_PRESET_INDEX = intPreferencesKey("tasbih_preset_index")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val PRE_ADHAN_ENABLED = booleanPreferencesKey("pre_adhan_enabled")
        val QURAN_RECITER = stringPreferencesKey("quran_reciter")
        val LAST_MUSHAF_PAGE = intPreferencesKey("last_mushaf_page")
        val MUSHAF_SEPIA_DARK = booleanPreferencesKey("mushaf_sepia_dark")
        val MUSHAF_EDITION = intPreferencesKey("mushaf_edition") // 0: Madani HD, 1: Tajweed Color
        val MUSHAF_DISPLAY_MODE = intPreferencesKey("mushaf_display_mode") // 0: Auto, 1: Fit Page, 2: Fit Width, 3: Dual Spread
        val MUSHAF_BOOKMARK_PAGES = stringPreferencesKey("mushaf_bookmark_pages")
        val SEED_VERSION = intPreferencesKey("seed_version")

        // Adhan & Prayer Smart Preferences
        val ASR_MADHAB = intPreferencesKey("asr_madhab") // 0: Shafi/Majority, 1: Hanafi
        val MUEZZIN_ID = stringPreferencesKey("muezzin_id")
        val MUEZZIN_FAJR = stringPreferencesKey("muezzin_fajr")
        val MUEZZIN_DHUHR = stringPreferencesKey("muezzin_dhuhr")
        val MUEZZIN_ASR = stringPreferencesKey("muezzin_asr")
        val MUEZZIN_MAGHRIB = stringPreferencesKey("muezzin_maghrib")
        val MUEZZIN_ISHA = stringPreferencesKey("muezzin_isha")
        val ADHAN_OVERLAY_ENABLED = booleanPreferencesKey("adhan_overlay_enabled")
        val PRE_ADHAN_MINUTES = intPreferencesKey("pre_adhan_minutes")
        val IQAMA_MINUTES = intPreferencesKey("iqama_minutes")
        val ADHAN_VOLUME = floatPreferencesKey("adhan_volume")
        val RESPECT_SILENT_MODE = booleanPreferencesKey("respect_silent_mode")
        val ADHAN_DUA_ENABLED = booleanPreferencesKey("adhan_dua_enabled")
        val MODE_FAJR = intPreferencesKey("adhan_mode_fajr")
        val MODE_SUNRISE = intPreferencesKey("adhan_mode_sunrise")
        val MODE_DHUHR = intPreferencesKey("adhan_mode_dhuhr")
        val MODE_ASR = intPreferencesKey("adhan_mode_asr")
        val MODE_MAGHRIB = intPreferencesKey("adhan_mode_maghrib")
        val MODE_ISHA = intPreferencesKey("adhan_mode_isha")
        val OFFSET_FAJR = intPreferencesKey("offset_fajr")
        val OFFSET_SUNRISE = intPreferencesKey("offset_sunrise")
        val OFFSET_DHUHR = intPreferencesKey("offset_dhuhr")
        val OFFSET_ASR = intPreferencesKey("offset_asr")
        val OFFSET_MAGHRIB = intPreferencesKey("offset_maghrib")
        val OFFSET_ISHA = intPreferencesKey("offset_isha")

        // Islamic Library Preferences
        val LIBRARY_FAVORITES = stringPreferencesKey("library_favorites")
        val LIBRARY_FONT_SIZE = floatPreferencesKey("library_font_size")
        val LIBRARY_LINE_HEIGHT = floatPreferencesKey("library_line_height")
        val LIBRARY_FONT_FAMILY = intPreferencesKey("library_font_family")
        val LIBRARY_PAPER_THEME = intPreferencesKey("library_paper_theme")
        val LIBRARY_LAST_BOOK_ID = stringPreferencesKey("library_last_book_id")
        val LIBRARY_HISTORY_IDS = stringPreferencesKey("library_history_ids")
        val LIBRARY_PROGRESS_JSON = stringPreferencesKey("library_progress_json")
        val LIBRARY_BOOKMARKS_JSON = stringPreferencesKey("library_bookmarks_json")
        val LIBRARY_QUOTES_JSON = stringPreferencesKey("library_quotes_json")
        val LIBRARY_LISTS_JSON = stringPreferencesKey("library_lists_json")

        // Khatma Planner & Daily Consistency Preferences
        val KHATMA_ACTIVE = booleanPreferencesKey("khatma_active")
        val KHATMA_TARGET_DAYS = intPreferencesKey("khatma_target_days")
        val KHATMA_PAGES_TODAY = intPreferencesKey("khatma_pages_today")
        val KHATMA_TODAY_DATE = stringPreferencesKey("khatma_today_date")
        val KHATMA_STREAK_DAYS = intPreferencesKey("khatma_streak_days")
        val KHATMA_LAST_READ_DATE = stringPreferencesKey("khatma_last_read_date")

        // Kids Illustrated Storybooks Preferences
        val KIDS_AGE_GROUP = stringPreferencesKey("kids_age_group")
        val KIDS_FONT_SIZE = floatPreferencesKey("kids_font_size")
        val KIDS_PAPER_WARM = booleanPreferencesKey("kids_paper_warm")
        val KIDS_FAVORITES = stringPreferencesKey("kids_favorites")
        val KIDS_PROGRESS_JSON = stringPreferencesKey("kids_progress_json")
        val KIDS_BOOKMARKS_JSON = stringPreferencesKey("kids_bookmarks_json")

        // Daily Spiritual Companion & Audio Reminder Center
        val COMPANION_SETTINGS_JSON = stringPreferencesKey("companion_settings_json")
        val COMPANION_RUNTIME_JSON = stringPreferencesKey("companion_runtime_json")

        // Network Sync TTL & Caches
        val RADIO_LAST_SYNC_MILLIS = longPreferencesKey("radio_last_sync_millis")
        val ALADHAN_LAST_SYNC_SIG = stringPreferencesKey("aladhan_last_sync_sig")
        val ALADHAN_LAST_SYNC_TIMINGS = stringPreferencesKey("aladhan_last_sync_timings")
    }

    val themeMode: Flow<Int> = context.dataStore.data.map { it[THEME_MODE] ?: 0 }.distinctUntilChanged() // Auto daylight/dark
    val selectedCity: Flow<String> = context.dataStore.data.map { it[SELECTED_CITY] ?: "مكة المكرمة" }.distinctUntilChanged()
    val cityLat: Flow<Double> = context.dataStore.data.map { it[CITY_LAT] ?: 21.4225 }.distinctUntilChanged()
    val cityLon: Flow<Double> = context.dataStore.data.map { it[CITY_LON] ?: 39.8262 }.distinctUntilChanged()
    val cityTz: Flow<Double> = context.dataStore.data.map { it[CITY_TZ] ?: 3.0 }.distinctUntilChanged()
    val calcMethod: Flow<Int> = context.dataStore.data.map { it[CALC_METHOD] ?: 0 }.distinctUntilChanged()
    val radioUrl: Flow<String> = context.dataStore.data.map { it[RADIO_URL] ?: "https://stream.radiojar.com/8s5u5tpdtwzuv" }.distinctUntilChanged()
    val radioStationId: Flow<Int> = context.dataStore.data.map { it[RADIO_STATION_ID] ?: 1 }.distinctUntilChanged()
    val radioLastSyncMillis: Flow<Long> = context.dataStore.data.map { it[RADIO_LAST_SYNC_MILLIS] ?: 0L }.distinctUntilChanged()
    val quranFontSize: Flow<Float> = context.dataStore.data.map { it[QURAN_FONT_SIZE] ?: 26f }.distinctUntilChanged()
    val showTranslation: Flow<Boolean> = context.dataStore.data.map { it[SHOW_TRANSLATION] ?: false }.distinctUntilChanged()
    val showTafsir: Flow<Boolean> = context.dataStore.data.map { it[SHOW_TAFSIR] ?: true }.distinctUntilChanged()
    val lastReadSurah: Flow<Int> = context.dataStore.data.map { it[LAST_READ_SURAH] ?: 1 }.distinctUntilChanged()
    val lastReadAyah: Flow<Int> = context.dataStore.data.map { it[LAST_READ_AYAH] ?: 1 }.distinctUntilChanged()
    val tasbihTotal: Flow<Int> = context.dataStore.data.map { it[TASBIH_TOTAL] ?: 0 }.distinctUntilChanged()
    val tasbihToday: Flow<Int> = context.dataStore.data.map { it[TASBIH_TODAY] ?: 0 }.distinctUntilChanged()
    val tasbihDate: Flow<String> = context.dataStore.data.map { it[TASBIH_DATE] ?: "" }.distinctUntilChanged()
    val tasbihTarget: Flow<Int> = context.dataStore.data.map { it[TASBIH_TARGET] ?: 33 }.distinctUntilChanged()
    val tasbihPresetIndex: Flow<Int> = context.dataStore.data.map { it[TASBIH_PRESET_INDEX] ?: 0 }.distinctUntilChanged()
    val notificationsEnabled: Flow<Boolean> = context.dataStore.data.map { it[NOTIFICATIONS_ENABLED] ?: true }.distinctUntilChanged()
    val preAdhanEnabled: Flow<Boolean> = context.dataStore.data.map { it[PRE_ADHAN_ENABLED] ?: true }.distinctUntilChanged()
    val quranReciter: Flow<String> = context.dataStore.data.map { it[QURAN_RECITER] ?: "ar.alafasy" }.distinctUntilChanged()
    val lastMushafPage: Flow<Int> = context.dataStore.data.map { (it[LAST_MUSHAF_PAGE] ?: 1).coerceIn(1, 604) }.distinctUntilChanged()
    val mushafSepiaDark: Flow<Boolean> = context.dataStore.data.map { it[MUSHAF_SEPIA_DARK] ?: false }.distinctUntilChanged()
    val mushafEdition: Flow<Int> = context.dataStore.data.map { (it[MUSHAF_EDITION] ?: 0).coerceIn(0, 1) }.distinctUntilChanged()
    val mushafDisplayMode: Flow<Int> = context.dataStore.data.map { (it[MUSHAF_DISPLAY_MODE] ?: 0).coerceIn(0, 3) }.distinctUntilChanged()
    val mushafBookmarkPages: Flow<Set<Int>> = context.dataStore.data
        .map { it[MUSHAF_BOOKMARK_PAGES] ?: "" }
        .distinctUntilChanged()
        .map { raw ->
            raw.split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 1..604 }
                .toSortedSet()
        }
        .distinctUntilChanged()
    val seedVersion: Flow<Int> = context.dataStore.data.map { it[SEED_VERSION] ?: 0 }.distinctUntilChanged()

    val asrMadhab: Flow<Int> = context.dataStore.data.map { it[ASR_MADHAB] ?: 0 }.distinctUntilChanged()
    val muezzinId: Flow<String> = context.dataStore.data.map { it[MUEZZIN_ID] ?: "alafasy" }.distinctUntilChanged()
    val adhanOverlayEnabled: Flow<Boolean> = context.dataStore.data.map { it[ADHAN_OVERLAY_ENABLED] ?: true }.distinctUntilChanged()
    val preAdhanMinutes: Flow<Int> = context.dataStore.data.map { (it[PRE_ADHAN_MINUTES] ?: 10).coerceIn(0, 60) }.distinctUntilChanged()
    val iqamaMinutes: Flow<Int> = context.dataStore.data.map { (it[IQAMA_MINUTES] ?: 15).coerceIn(5, 35) }.distinctUntilChanged()
    val adhanVolume: Flow<Float> = context.dataStore.data.map { (it[ADHAN_VOLUME] ?: 0.90f).coerceIn(0.2f, 1f) }.distinctUntilChanged()
    val respectSilentMode: Flow<Boolean> = context.dataStore.data.map { it[RESPECT_SILENT_MODE] ?: true }.distinctUntilChanged()
    val adhanDuaEnabled: Flow<Boolean> = context.dataStore.data.map { it[ADHAN_DUA_ENABLED] ?: false }.distinctUntilChanged()

    val perPrayerMuezzins: Flow<Map<String, String>> = context.dataStore.data.map { prefs ->
        mapOf(
            "fajr" to (prefs[MUEZZIN_FAJR] ?: ""),
            "dhuhr" to (prefs[MUEZZIN_DHUHR] ?: ""),
            "asr" to (prefs[MUEZZIN_ASR] ?: ""),
            "maghrib" to (prefs[MUEZZIN_MAGHRIB] ?: ""),
            "isha" to (prefs[MUEZZIN_ISHA] ?: "")
        )
    }.distinctUntilChanged()

    val prayerAlertModes: Flow<Map<String, Int>> = context.dataStore.data.map { prefs ->
        mapOf(
            "fajr" to (prefs[MODE_FAJR] ?: 0),
            "sunrise" to (prefs[MODE_SUNRISE] ?: 2),
            "dhuhr" to (prefs[MODE_DHUHR] ?: 0),
            "asr" to (prefs[MODE_ASR] ?: 0),
            "maghrib" to (prefs[MODE_MAGHRIB] ?: 0),
            "isha" to (prefs[MODE_ISHA] ?: 0)
        )
    }.distinctUntilChanged()

    val prayerOffsets: Flow<com.example.domain.PrayerOffsets> = context.dataStore.data.map { prefs ->
        com.example.domain.PrayerOffsets(
            fajr = prefs[OFFSET_FAJR] ?: 0,
            sunrise = prefs[OFFSET_SUNRISE] ?: 0,
            dhuhr = prefs[OFFSET_DHUHR] ?: 0,
            asr = prefs[OFFSET_ASR] ?: 0,
            maghrib = prefs[OFFSET_MAGHRIB] ?: 0,
            isha = prefs[OFFSET_ISHA] ?: 0
        )
    }.distinctUntilChanged()

    val libraryFavorites: Flow<Set<String>> = context.dataStore.data
        .map { it[LIBRARY_FAVORITES] ?: "" }
        .distinctUntilChanged()
        .map { raw ->
            raw.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
        }
        .distinctUntilChanged()
    val libraryFontSize: Flow<Float> = context.dataStore.data.map { (it[LIBRARY_FONT_SIZE] ?: 20f).coerceIn(15f, 30f) }.distinctUntilChanged()
    val libraryLineHeightMultiplier: Flow<Float> = context.dataStore.data.map { (it[LIBRARY_LINE_HEIGHT] ?: 1.75f).coerceIn(1.45f, 2.25f) }.distinctUntilChanged()
    val libraryFontFamily: Flow<com.example.domain.ReaderFontFamily> = context.dataStore.data
        .map { (it[LIBRARY_FONT_FAMILY] ?: 0).coerceIn(0, com.example.domain.ReaderFontFamily.entries.lastIndex) }
        .distinctUntilChanged()
        .map { com.example.domain.ReaderFontFamily.entries[it] }
    val libraryPaperTheme: Flow<com.example.domain.ReaderPaperTheme> = context.dataStore.data
        .map { (it[LIBRARY_PAPER_THEME] ?: 0).coerceIn(0, com.example.domain.ReaderPaperTheme.entries.lastIndex) }
        .distinctUntilChanged()
        .map { com.example.domain.ReaderPaperTheme.entries[it] }
    val libraryLastBookId: Flow<String> = context.dataStore.data.map { it[LIBRARY_LAST_BOOK_ID] ?: "" }.distinctUntilChanged()
    val libraryHistoryIds: Flow<List<String>> = context.dataStore.data
        .map { it[LIBRARY_HISTORY_IDS] ?: "" }
        .distinctUntilChanged()
        .map { raw ->
            raw.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }
        .distinctUntilChanged()
    val libraryProgressMap: Flow<Map<String, com.example.domain.ReadingProgressRecord>> = context.dataStore.data
        .map { it[LIBRARY_PROGRESS_JSON] ?: "" }
        .distinctUntilChanged()
        .map { com.example.domain.LibraryUserStateCodec.decodeProgressMap(it) }
        .distinctUntilChanged()
    val libraryBookmarks: Flow<List<com.example.domain.ChapterBookmarkRecord>> = context.dataStore.data
        .map { it[LIBRARY_BOOKMARKS_JSON] ?: "" }
        .distinctUntilChanged()
        .map { com.example.domain.LibraryUserStateCodec.decodeBookmarks(it) }
        .distinctUntilChanged()
    val libraryQuotes: Flow<List<com.example.domain.SavedLibraryQuote>> = context.dataStore.data
        .map { it[LIBRARY_QUOTES_JSON] ?: "" }
        .distinctUntilChanged()
        .map { com.example.domain.LibraryUserStateCodec.decodeQuotes(it) }
        .distinctUntilChanged()
    val libraryReadingLists: Flow<List<com.example.domain.ReadingListCollection>> = context.dataStore.data
        .map { it[LIBRARY_LISTS_JSON] ?: "" }
        .distinctUntilChanged()
        .map { com.example.domain.LibraryUserStateCodec.decodeReadingLists(it) }
        .distinctUntilChanged()

    val khatmaActive: Flow<Boolean> = context.dataStore.data.map { it[KHATMA_ACTIVE] ?: true }.distinctUntilChanged()
    val khatmaTargetDays: Flow<Int> = context.dataStore.data.map { (it[KHATMA_TARGET_DAYS] ?: 30).coerceIn(7, 365) }.distinctUntilChanged()
    val khatmaPagesToday: Flow<Int> = context.dataStore.data.map { it[KHATMA_PAGES_TODAY] ?: 0 }.distinctUntilChanged()
    val khatmaTodayDate: Flow<String> = context.dataStore.data.map { it[KHATMA_TODAY_DATE] ?: "" }.distinctUntilChanged()
    val khatmaStreakDays: Flow<Int> = context.dataStore.data.map { (it[KHATMA_STREAK_DAYS] ?: 0).coerceAtLeast(0) }.distinctUntilChanged()
    val khatmaLastReadDate: Flow<String> = context.dataStore.data.map { it[KHATMA_LAST_READ_DATE] ?: "" }.distinctUntilChanged()

    val kidsAgeGroup: Flow<com.example.domain.KidsAgeGroup> = context.dataStore.data
        .map { it[KIDS_AGE_GROUP] ?: com.example.domain.KidsAgeGroup.AGE_7_9.name }
        .distinctUntilChanged()
        .map { raw ->
            runCatching { com.example.domain.KidsAgeGroup.valueOf(raw) }
                .getOrDefault(com.example.domain.KidsAgeGroup.AGE_7_9)
        }
    val kidsFontSize: Flow<Float> = context.dataStore.data.map { (it[KIDS_FONT_SIZE] ?: 21f).coerceIn(16f, 30f) }.distinctUntilChanged()
    val kidsPaperWarm: Flow<Boolean> = context.dataStore.data.map { it[KIDS_PAPER_WARM] ?: true }.distinctUntilChanged()
    val kidsFavorites: Flow<Set<String>> = context.dataStore.data
        .map { it[KIDS_FAVORITES] ?: "" }
        .distinctUntilChanged()
        .map { raw ->
            raw.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
        }
        .distinctUntilChanged()
    val kidsProgressMap: Flow<Map<String, com.example.domain.KidsReadingProgressRecord>> = context.dataStore.data
        .map { it[KIDS_PROGRESS_JSON] ?: "" }
        .distinctUntilChanged()
        .map { com.example.domain.KidsStoryStateCodec.decodeProgressMap(it) }
        .distinctUntilChanged()
    val kidsBookmarks: Flow<List<com.example.domain.KidsBookmarkRecord>> = context.dataStore.data
        .map { it[KIDS_BOOKMARKS_JSON] ?: "" }
        .distinctUntilChanged()
        .map { com.example.domain.KidsStoryStateCodec.decodeBookmarks(it) }
        .distinctUntilChanged()

    val companionSettings: Flow<com.example.domain.CompanionSettings> = context.dataStore.data
        .map { it[COMPANION_SETTINGS_JSON] ?: "" }
        .distinctUntilChanged()
        .map { com.example.domain.CompanionStateCodec.decodeSettings(it) }
        .distinctUntilChanged()

    val companionRuntimeState: Flow<com.example.domain.CompanionRuntimeState> = context.dataStore.data
        .map { it[COMPANION_RUNTIME_JSON] ?: "" }
        .distinctUntilChanged()
        .map { com.example.domain.CompanionStateCodec.decodeRuntimeState(it) }
        .distinctUntilChanged()

    suspend fun setThemeMode(mode: Int) {
        context.dataStore.edit { it[THEME_MODE] = mode }
    }

    suspend fun setCityLocation(city: String, lat: Double, lon: Double, tz: Double, method: Int? = null) {
        context.dataStore.edit { prefs ->
            prefs[SELECTED_CITY] = city
            prefs[CITY_LAT] = lat
            prefs[CITY_LON] = lon
            prefs[CITY_TZ] = tz
            if (method != null) prefs[CALC_METHOD] = method
        }
    }

    suspend fun setCalcMethod(method: Int) {
        context.dataStore.edit { it[CALC_METHOD] = method }
    }

    suspend fun setRadioStation(id: Int, url: String) {
        context.dataStore.edit {
            it[RADIO_STATION_ID] = id
            it[RADIO_URL] = url
        }
    }

    suspend fun setRadioLastSyncMillis(millis: Long) {
        context.dataStore.edit { it[RADIO_LAST_SYNC_MILLIS] = millis }
    }

    suspend fun getCachedAladhanTimings(signature: String): String? {
        val prefs = context.dataStore.data.first()
        return if (prefs[ALADHAN_LAST_SYNC_SIG] == signature) {
            prefs[ALADHAN_LAST_SYNC_TIMINGS]?.takeIf { it.isNotBlank() }
        } else {
            null
        }
    }

    suspend fun saveCachedAladhanTimings(signature: String, timingsCsv: String) {
        context.dataStore.edit {
            it[ALADHAN_LAST_SYNC_SIG] = signature
            it[ALADHAN_LAST_SYNC_TIMINGS] = timingsCsv
        }
    }

    suspend fun setQuranFontSize(size: Float) {
        context.dataStore.edit { it[QURAN_FONT_SIZE] = size }
    }

    suspend fun setShowTranslation(show: Boolean) {
        context.dataStore.edit { it[SHOW_TRANSLATION] = show }
    }

    suspend fun setShowTafsir(show: Boolean) {
        context.dataStore.edit { it[SHOW_TAFSIR] = show }
    }

    suspend fun setLastReadLocation(surahId: Int, ayahNumber: Int) {
        context.dataStore.edit {
            it[LAST_READ_SURAH] = surahId
            it[LAST_READ_AYAH] = ayahNumber
        }
    }

    suspend fun updateTasbihStats(todayCount: Int, totalCount: Int, date: String) {
        context.dataStore.edit {
            it[TASBIH_TODAY] = todayCount
            it[TASBIH_TOTAL] = totalCount
            it[TASBIH_DATE] = date
        }
    }

    suspend fun setTasbihTarget(target: Int) {
        context.dataStore.edit { it[TASBIH_TARGET] = target }
    }

    suspend fun setTasbihPresetIndex(index: Int) {
        context.dataStore.edit { it[TASBIH_PRESET_INDEX] = index }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setPreAdhanEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PRE_ADHAN_ENABLED] = enabled }
    }

    suspend fun setQuranReciter(reciterId: String) {
        context.dataStore.edit { it[QURAN_RECITER] = reciterId }
    }

    suspend fun setLastMushafPage(page: Int) {
        context.dataStore.edit { it[LAST_MUSHAF_PAGE] = page.coerceIn(1, 604) }
    }

    suspend fun setMushafSepiaDark(dark: Boolean) {
        context.dataStore.edit { it[MUSHAF_SEPIA_DARK] = dark }
    }

    suspend fun setMushafEdition(editionCode: Int) {
        context.dataStore.edit { it[MUSHAF_EDITION] = editionCode.coerceIn(0, 1) }
    }

    suspend fun setMushafDisplayMode(modeCode: Int) {
        context.dataStore.edit { it[MUSHAF_DISPLAY_MODE] = modeCode.coerceIn(0, 3) }
    }

    suspend fun toggleMushafBookmarkPage(page: Int) {
        val target = page.coerceIn(1, 604)
        context.dataStore.edit { prefs ->
            val current = (prefs[MUSHAF_BOOKMARK_PAGES] ?: "")
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .toMutableSet()
            if (!current.add(target)) {
                current.remove(target)
            }
            prefs[MUSHAF_BOOKMARK_PAGES] = current.sorted().joinToString(",")
        }
    }

    suspend fun setSeedVersion(version: Int) {
        context.dataStore.edit { it[SEED_VERSION] = version }
    }

    suspend fun setAsrMadhab(madhab: Int) {
        context.dataStore.edit { it[ASR_MADHAB] = madhab.coerceIn(0, 1) }
    }

    suspend fun setMuezzinId(id: String) {
        context.dataStore.edit { it[MUEZZIN_ID] = id }
    }

    suspend fun setPrayerMuezzin(prayerKey: String, muezzinId: String) {
        val key = when (prayerKey) {
            "fajr" -> MUEZZIN_FAJR
            "dhuhr" -> MUEZZIN_DHUHR
            "asr" -> MUEZZIN_ASR
            "maghrib" -> MUEZZIN_MAGHRIB
            "isha" -> MUEZZIN_ISHA
            else -> return
        }
        context.dataStore.edit { it[key] = muezzinId.trim() }
    }

    suspend fun setAdhanOverlayEnabled(enabled: Boolean) {
        context.dataStore.edit { it[ADHAN_OVERLAY_ENABLED] = enabled }
    }

    suspend fun setPreAdhanMinutes(minutes: Int) {
        context.dataStore.edit { prefs ->
            val clamped = minutes.coerceIn(0, 60)
            prefs[PRE_ADHAN_MINUTES] = clamped
            if (clamped == 0) {
                prefs[PRE_ADHAN_ENABLED] = false
            } else {
                prefs[PRE_ADHAN_ENABLED] = true
            }
        }
    }

    suspend fun setIqamaMinutes(minutes: Int) {
        context.dataStore.edit { it[IQAMA_MINUTES] = minutes.coerceIn(5, 35) }
    }

    suspend fun setAdhanVolume(volume: Float) {
        context.dataStore.edit { it[ADHAN_VOLUME] = volume.coerceIn(0.2f, 1f) }
    }

    suspend fun setRespectSilentMode(respect: Boolean) {
        context.dataStore.edit { it[RESPECT_SILENT_MODE] = respect }
    }

    suspend fun setAdhanDuaEnabled(enabled: Boolean) {
        context.dataStore.edit { it[ADHAN_DUA_ENABLED] = enabled }
    }

    suspend fun setPrayerAlertMode(prayerKey: String, mode: Int) {
        val key = when (prayerKey) {
            "fajr" -> MODE_FAJR
            "sunrise" -> MODE_SUNRISE
            "dhuhr" -> MODE_DHUHR
            "asr" -> MODE_ASR
            "maghrib" -> MODE_MAGHRIB
            "isha" -> MODE_ISHA
            else -> return
        }
        context.dataStore.edit { it[key] = mode.coerceIn(0, 3) }
    }

    suspend fun adjustPrayerOffset(prayerKey: String, deltaMinutes: Int) {
        val key = when (prayerKey) {
            "fajr" -> OFFSET_FAJR
            "sunrise" -> OFFSET_SUNRISE
            "dhuhr" -> OFFSET_DHUHR
            "asr" -> OFFSET_ASR
            "maghrib" -> OFFSET_MAGHRIB
            "isha" -> OFFSET_ISHA
            else -> return
        }
        context.dataStore.edit { prefs ->
            val current = prefs[key] ?: 0
            prefs[key] = (current + deltaMinutes).coerceIn(-30, 30)
        }
    }

    suspend fun resetPrayerOffsets() {
        context.dataStore.edit { prefs ->
            prefs[OFFSET_FAJR] = 0
            prefs[OFFSET_SUNRISE] = 0
            prefs[OFFSET_DHUHR] = 0
            prefs[OFFSET_ASR] = 0
            prefs[OFFSET_MAGHRIB] = 0
            prefs[OFFSET_ISHA] = 0
        }
    }

    suspend fun toggleLibraryFavorite(bookId: String) {
        context.dataStore.edit { prefs ->
            val current = (prefs[LIBRARY_FAVORITES] ?: "")
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            if (!current.add(bookId)) {
                current.remove(bookId)
            }
            prefs[LIBRARY_FAVORITES] = current.sorted().joinToString(",")
        }
    }

    suspend fun setLibraryFontSize(size: Float) {
        context.dataStore.edit { it[LIBRARY_FONT_SIZE] = size.coerceIn(15f, 30f) }
    }

    suspend fun setLibraryLineHeight(multiplier: Float) {
        context.dataStore.edit { it[LIBRARY_LINE_HEIGHT] = multiplier.coerceIn(1.45f, 2.25f) }
    }

    suspend fun setLibraryFontFamily(family: com.example.domain.ReaderFontFamily) {
        context.dataStore.edit { it[LIBRARY_FONT_FAMILY] = family.ordinal }
    }

    suspend fun setLibraryPaperTheme(theme: com.example.domain.ReaderPaperTheme) {
        context.dataStore.edit { it[LIBRARY_PAPER_THEME] = theme.ordinal }
    }

    suspend fun setLibraryLastBookId(bookId: String) {
        context.dataStore.edit { prefs ->
            prefs[LIBRARY_LAST_BOOK_ID] = bookId
            val existing = (prefs[LIBRARY_HISTORY_IDS] ?: "")
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != bookId }
            val updated = (listOf(bookId) + existing).take(20)
            prefs[LIBRARY_HISTORY_IDS] = updated.joinToString(",")
        }
    }

    suspend fun saveLibraryProgress(record: com.example.domain.ReadingProgressRecord) {
        context.dataStore.edit { prefs ->
            val current = com.example.domain.LibraryUserStateCodec
                .decodeProgressMap(prefs[LIBRARY_PROGRESS_JSON] ?: "")
                .toMutableMap()
            current[record.bookId] = record
            prefs[LIBRARY_PROGRESS_JSON] = com.example.domain.LibraryUserStateCodec.encodeProgressMap(current)
        }
    }

    suspend fun toggleChapterBookmark(bookmark: com.example.domain.ChapterBookmarkRecord) {
        context.dataStore.edit { prefs ->
            val current = com.example.domain.LibraryUserStateCodec
                .decodeBookmarks(prefs[LIBRARY_BOOKMARKS_JSON] ?: "")
                .toMutableList()
            val idx = current.indexOfFirst { it.bookId == bookmark.bookId && it.chapterId == bookmark.chapterId }
            if (idx >= 0) current.removeAt(idx) else current.add(0, bookmark)
            prefs[LIBRARY_BOOKMARKS_JSON] = com.example.domain.LibraryUserStateCodec.encodeBookmarks(current)
        }
    }

    suspend fun saveLibraryQuote(quote: com.example.domain.SavedLibraryQuote) {
        context.dataStore.edit { prefs ->
            val current = com.example.domain.LibraryUserStateCodec
                .decodeQuotes(prefs[LIBRARY_QUOTES_JSON] ?: "")
                .toMutableList()
            if (current.none { it.bookId == quote.bookId && it.text == quote.text }) {
                current.add(0, quote)
                prefs[LIBRARY_QUOTES_JSON] = com.example.domain.LibraryUserStateCodec.encodeQuotes(current)
            }
        }
    }

    suspend fun deleteLibraryQuote(quoteId: String) {
        context.dataStore.edit { prefs ->
            val current = com.example.domain.LibraryUserStateCodec
                .decodeQuotes(prefs[LIBRARY_QUOTES_JSON] ?: "")
                .filterNot { it.id == quoteId }
            prefs[LIBRARY_QUOTES_JSON] = com.example.domain.LibraryUserStateCodec.encodeQuotes(current)
        }
    }

    suspend fun createReadingList(title: String, initialBookId: String? = null) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = com.example.domain.LibraryUserStateCodec
                .decodeReadingLists(prefs[LIBRARY_LISTS_JSON] ?: "")
                .toMutableList()
            val newId = "list_${System.currentTimeMillis()}"
            current.add(
                0,
                com.example.domain.ReadingListCollection(
                    id = newId,
                    title = clean,
                    bookIds = listOfNotNull(initialBookId)
                )
            )
            prefs[LIBRARY_LISTS_JSON] = com.example.domain.LibraryUserStateCodec.encodeReadingLists(current)
        }
    }

    suspend fun toggleBookInReadingList(listId: String, bookId: String) {
        context.dataStore.edit { prefs ->
            val current = com.example.domain.LibraryUserStateCodec
                .decodeReadingLists(prefs[LIBRARY_LISTS_JSON] ?: "")
                .map { col ->
                    if (col.id != listId) col
                    else {
                        val nextIds = if (bookId in col.bookIds) col.bookIds - bookId else col.bookIds + bookId
                        col.copy(bookIds = nextIds)
                    }
                }
            prefs[LIBRARY_LISTS_JSON] = com.example.domain.LibraryUserStateCodec.encodeReadingLists(current)
        }
    }

    suspend fun setKhatmaPlan(active: Boolean, targetDays: Int) {
        context.dataStore.edit {
            it[KHATMA_ACTIVE] = active
            it[KHATMA_TARGET_DAYS] = targetDays.coerceIn(7, 365)
        }
    }

    suspend fun recordMushafPageRead(
        pageNumber: Int,
        todayKey: String,
        yesterdayKey: String
    ) {
        val clampedPage = pageNumber.coerceIn(1, 604)
        context.dataStore.edit { prefs ->
            val prevPage = prefs[LAST_MUSHAF_PAGE] ?: 1
            val storedDate = prefs[KHATMA_TODAY_DATE] ?: ""
            val currentTodayCount = if (storedDate == todayKey) (prefs[KHATMA_PAGES_TODAY] ?: 0) else 0
            val lastReadDate = prefs[KHATMA_LAST_READ_DATE] ?: ""
            if (prevPage == clampedPage &&
                storedDate == todayKey &&
                currentTodayCount > 0 &&
                lastReadDate == todayKey
            ) {
                return@edit
            }

            prefs[LAST_MUSHAF_PAGE] = clampedPage
            val pageIncrement = if (clampedPage != prevPage || currentTodayCount == 0) 1 else 0
            prefs[KHATMA_TODAY_DATE] = todayKey
            prefs[KHATMA_PAGES_TODAY] = currentTodayCount + pageIncrement

            val currentStreak = prefs[KHATMA_STREAK_DAYS] ?: 0
            if (lastReadDate != todayKey) {
                val nextStreak = if (lastReadDate == yesterdayKey) currentStreak + 1 else 1
                prefs[KHATMA_STREAK_DAYS] = nextStreak
                prefs[KHATMA_LAST_READ_DATE] = todayKey
            }
        }
    }

    suspend fun setKidsAgeGroup(ageGroup: com.example.domain.KidsAgeGroup) {
        context.dataStore.edit { it[KIDS_AGE_GROUP] = ageGroup.name }
    }

    suspend fun setKidsFontSize(sizeSp: Float) {
        context.dataStore.edit { it[KIDS_FONT_SIZE] = sizeSp.coerceIn(16f, 30f) }
    }

    suspend fun setKidsPaperWarm(warm: Boolean) {
        context.dataStore.edit { it[KIDS_PAPER_WARM] = warm }
    }

    suspend fun toggleKidsFavorite(bookId: String) {
        context.dataStore.edit { prefs ->
            val current = (prefs[KIDS_FAVORITES] ?: "")
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            if (!current.add(bookId)) current.remove(bookId)
            prefs[KIDS_FAVORITES] = current.sorted().joinToString(",")
        }
    }

    suspend fun saveKidsProgress(record: com.example.domain.KidsReadingProgressRecord) {
        context.dataStore.edit { prefs ->
            val current = com.example.domain.KidsStoryStateCodec
                .decodeProgressMap(prefs[KIDS_PROGRESS_JSON] ?: "")
                .toMutableMap()
            val prev = current[record.bookId]
            val merged = record.copy(
                activityCompleted = record.activityCompleted || (prev?.activityCompleted == true),
                quizScore = maxOf(record.quizScore, prev?.quizScore ?: 0),
                quizTotal = maxOf(record.quizTotal, prev?.quizTotal ?: 0)
            )
            current[record.bookId] = merged
            prefs[KIDS_PROGRESS_JSON] = com.example.domain.KidsStoryStateCodec.encodeProgressMap(current)
        }
    }

    suspend fun toggleKidsBookmark(bookmark: com.example.domain.KidsBookmarkRecord) {
        context.dataStore.edit { prefs ->
            val current = com.example.domain.KidsStoryStateCodec
                .decodeBookmarks(prefs[KIDS_BOOKMARKS_JSON] ?: "")
                .toMutableList()
            val idx = current.indexOfFirst {
                it.bookId == bookmark.bookId &&
                    it.chapterId == bookmark.chapterId &&
                    it.pageNumber == bookmark.pageNumber &&
                    it.ageGroupName == bookmark.ageGroupName
            }
            if (idx >= 0) current.removeAt(idx) else current.add(0, bookmark)
            prefs[KIDS_BOOKMARKS_JSON] = com.example.domain.KidsStoryStateCodec.encodeBookmarks(current)
        }
    }

    suspend fun updateCompanionSettings(
        transform: (com.example.domain.CompanionSettings) -> com.example.domain.CompanionSettings
    ): com.example.domain.CompanionSettings {
        var result = com.example.domain.CompanionSettings()
        context.dataStore.edit { prefs ->
            val current = com.example.domain.CompanionStateCodec.decodeSettings(prefs[COMPANION_SETTINGS_JSON] ?: "")
            result = transform(current)
            prefs[COMPANION_SETTINGS_JSON] = com.example.domain.CompanionStateCodec.encodeSettings(result)
        }
        return result
    }

    suspend fun updateCompanionRuntimeState(
        transform: (com.example.domain.CompanionRuntimeState) -> com.example.domain.CompanionRuntimeState
    ): com.example.domain.CompanionRuntimeState {
        var result = com.example.domain.CompanionRuntimeState()
        context.dataStore.edit { prefs ->
            val current = com.example.domain.CompanionStateCodec.decodeRuntimeState(prefs[COMPANION_RUNTIME_JSON] ?: "")
            result = transform(current)
            prefs[COMPANION_RUNTIME_JSON] = com.example.domain.CompanionStateCodec.encodeRuntimeState(result)
        }
        return result
    }

    suspend fun exportBackupPayload(): com.example.domain.HidayatBackupPayload {
        var snapshot = com.example.domain.HidayatBackupPayload()
        context.dataStore.edit { prefs ->
            val bookmarks = (prefs[MUSHAF_BOOKMARK_PAGES] ?: "")
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 1..604 }
                .toSet()
            val libFavs = (prefs[LIBRARY_FAVORITES] ?: "")
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
            snapshot = com.example.domain.HidayatBackupPayload(
                themeMode = prefs[THEME_MODE] ?: 0,
                selectedCity = prefs[SELECTED_CITY] ?: "مكة المكرمة",
                cityLat = prefs[CITY_LAT] ?: 21.4225,
                cityLon = prefs[CITY_LON] ?: 39.8262,
                cityTz = prefs[CITY_TZ] ?: 3.0,
                calcMethod = prefs[CALC_METHOD] ?: 0,
                asrMadhab = prefs[ASR_MADHAB] ?: 0,
                muezzinId = prefs[MUEZZIN_ID] ?: "alafasy",
                perPrayerMuezzins = mapOf(
                    "fajr" to (prefs[MUEZZIN_FAJR] ?: ""),
                    "dhuhr" to (prefs[MUEZZIN_DHUHR] ?: ""),
                    "asr" to (prefs[MUEZZIN_ASR] ?: ""),
                    "maghrib" to (prefs[MUEZZIN_MAGHRIB] ?: ""),
                    "isha" to (prefs[MUEZZIN_ISHA] ?: "")
                ),
                prayerAlertModes = mapOf(
                    "fajr" to (prefs[MODE_FAJR] ?: 0),
                    "sunrise" to (prefs[MODE_SUNRISE] ?: 2),
                    "dhuhr" to (prefs[MODE_DHUHR] ?: 0),
                    "asr" to (prefs[MODE_ASR] ?: 0),
                    "maghrib" to (prefs[MODE_MAGHRIB] ?: 0),
                    "isha" to (prefs[MODE_ISHA] ?: 0)
                ),
                offsetFajr = prefs[OFFSET_FAJR] ?: 0,
                offsetSunrise = prefs[OFFSET_SUNRISE] ?: 0,
                offsetDhuhr = prefs[OFFSET_DHUHR] ?: 0,
                offsetAsr = prefs[OFFSET_ASR] ?: 0,
                offsetMaghrib = prefs[OFFSET_MAGHRIB] ?: 0,
                offsetIsha = prefs[OFFSET_ISHA] ?: 0,
                notificationsEnabled = prefs[NOTIFICATIONS_ENABLED] ?: true,
                preAdhanEnabled = prefs[PRE_ADHAN_ENABLED] ?: true,
                preAdhanMinutes = prefs[PRE_ADHAN_MINUTES] ?: 10,
                iqamaMinutes = prefs[IQAMA_MINUTES] ?: 15,
                adhanVolume = prefs[ADHAN_VOLUME] ?: 0.90f,
                respectSilentMode = prefs[RESPECT_SILENT_MODE] ?: true,
                adhanDuaEnabled = prefs[ADHAN_DUA_ENABLED] ?: false,
                adhanOverlayEnabled = prefs[ADHAN_OVERLAY_ENABLED] ?: true,
                quranReciter = prefs[QURAN_RECITER] ?: "ar.alafasy",
                lastMushafPage = (prefs[LAST_MUSHAF_PAGE] ?: 1).coerceIn(1, 604),
                mushafSepiaDark = prefs[MUSHAF_SEPIA_DARK] ?: false,
                mushafEdition = (prefs[MUSHAF_EDITION] ?: 0).coerceIn(0, 1),
                mushafBookmarkPages = bookmarks,
                tasbihTotal = prefs[TASBIH_TOTAL] ?: 0,
                tasbihTarget = prefs[TASBIH_TARGET] ?: 33,
                libraryFavorites = libFavs,
                libraryLastBookId = prefs[LIBRARY_LAST_BOOK_ID] ?: "",
                libraryFontSize = prefs[LIBRARY_FONT_SIZE] ?: 20f,
                khatmaActive = prefs[KHATMA_ACTIVE] ?: true,
                khatmaTargetDays = prefs[KHATMA_TARGET_DAYS] ?: 30,
                khatmaStreakDays = prefs[KHATMA_STREAK_DAYS] ?: 0,
                khatmaLastReadDate = prefs[KHATMA_LAST_READ_DATE] ?: ""
            )
        }
        return snapshot
    }

    suspend fun restoreBackupPayload(payload: com.example.domain.HidayatBackupPayload) {
        context.dataStore.edit { prefs ->
            prefs[THEME_MODE] = payload.themeMode.coerceIn(0, 3)
            prefs[SELECTED_CITY] = payload.selectedCity
            prefs[CITY_LAT] = payload.cityLat
            prefs[CITY_LON] = payload.cityLon
            prefs[CITY_TZ] = payload.cityTz
            prefs[CALC_METHOD] = payload.calcMethod.coerceIn(0, 3)
            prefs[ASR_MADHAB] = payload.asrMadhab.coerceIn(0, 1)
            prefs[MUEZZIN_ID] = payload.muezzinId
            prefs[MUEZZIN_FAJR] = payload.perPrayerMuezzins["fajr"] ?: ""
            prefs[MUEZZIN_DHUHR] = payload.perPrayerMuezzins["dhuhr"] ?: ""
            prefs[MUEZZIN_ASR] = payload.perPrayerMuezzins["asr"] ?: ""
            prefs[MUEZZIN_MAGHRIB] = payload.perPrayerMuezzins["maghrib"] ?: ""
            prefs[MUEZZIN_ISHA] = payload.perPrayerMuezzins["isha"] ?: ""
            prefs[MODE_FAJR] = (payload.prayerAlertModes["fajr"] ?: 0).coerceIn(0, 3)
            prefs[MODE_SUNRISE] = (payload.prayerAlertModes["sunrise"] ?: 2).coerceIn(0, 3)
            prefs[MODE_DHUHR] = (payload.prayerAlertModes["dhuhr"] ?: 0).coerceIn(0, 3)
            prefs[MODE_ASR] = (payload.prayerAlertModes["asr"] ?: 0).coerceIn(0, 3)
            prefs[MODE_MAGHRIB] = (payload.prayerAlertModes["maghrib"] ?: 0).coerceIn(0, 3)
            prefs[MODE_ISHA] = (payload.prayerAlertModes["isha"] ?: 0).coerceIn(0, 3)
            prefs[OFFSET_FAJR] = payload.offsetFajr.coerceIn(-30, 30)
            prefs[OFFSET_SUNRISE] = payload.offsetSunrise.coerceIn(-30, 30)
            prefs[OFFSET_DHUHR] = payload.offsetDhuhr.coerceIn(-30, 30)
            prefs[OFFSET_ASR] = payload.offsetAsr.coerceIn(-30, 30)
            prefs[OFFSET_MAGHRIB] = payload.offsetMaghrib.coerceIn(-30, 30)
            prefs[OFFSET_ISHA] = payload.offsetIsha.coerceIn(-30, 30)
            prefs[NOTIFICATIONS_ENABLED] = payload.notificationsEnabled
            prefs[PRE_ADHAN_ENABLED] = payload.preAdhanEnabled
            prefs[PRE_ADHAN_MINUTES] = payload.preAdhanMinutes.coerceIn(0, 60)
            prefs[IQAMA_MINUTES] = payload.iqamaMinutes.coerceIn(5, 35)
            prefs[ADHAN_VOLUME] = payload.adhanVolume.coerceIn(0.2f, 1f)
            prefs[RESPECT_SILENT_MODE] = payload.respectSilentMode
            prefs[ADHAN_DUA_ENABLED] = payload.adhanDuaEnabled
            prefs[ADHAN_OVERLAY_ENABLED] = payload.adhanOverlayEnabled
            prefs[QURAN_RECITER] = payload.quranReciter
            prefs[LAST_MUSHAF_PAGE] = payload.lastMushafPage.coerceIn(1, 604)
            prefs[MUSHAF_SEPIA_DARK] = payload.mushafSepiaDark
            prefs[MUSHAF_EDITION] = payload.mushafEdition.coerceIn(0, 1)
            prefs[MUSHAF_BOOKMARK_PAGES] = payload.mushafBookmarkPages.filter { it in 1..604 }.sorted().joinToString(",")
            prefs[TASBIH_TOTAL] = payload.tasbihTotal.coerceAtLeast(0)
            prefs[TASBIH_TARGET] = payload.tasbihTarget.coerceIn(7, 1000)
            prefs[LIBRARY_FAVORITES] = payload.libraryFavorites.sorted().joinToString(",")
            prefs[LIBRARY_LAST_BOOK_ID] = payload.libraryLastBookId
            prefs[LIBRARY_FONT_SIZE] = payload.libraryFontSize.coerceIn(15f, 30f)
            prefs[KHATMA_ACTIVE] = payload.khatmaActive
            prefs[KHATMA_TARGET_DAYS] = payload.khatmaTargetDays.coerceIn(7, 365)
            prefs[KHATMA_STREAK_DAYS] = payload.khatmaStreakDays.coerceAtLeast(0)
            prefs[KHATMA_LAST_READ_DATE] = payload.khatmaLastReadDate
        }
    }
}
