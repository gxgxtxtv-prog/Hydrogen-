package com.example.domain

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi

data class HidayatBackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val themeMode: Int = 0,
    val selectedCity: String = "مكة المكرمة",
    val cityLat: Double = 21.4225,
    val cityLon: Double = 39.8262,
    val cityTz: Double = 3.0,
    val calcMethod: Int = 0,
    val asrMadhab: Int = 0,
    val muezzinId: String = "alafasy",
    val perPrayerMuezzins: Map<String, String> = emptyMap(),
    val prayerAlertModes: Map<String, Int> = emptyMap(),
    val offsetFajr: Int = 0,
    val offsetSunrise: Int = 0,
    val offsetDhuhr: Int = 0,
    val offsetAsr: Int = 0,
    val offsetMaghrib: Int = 0,
    val offsetIsha: Int = 0,
    val notificationsEnabled: Boolean = true,
    val preAdhanEnabled: Boolean = true,
    val preAdhanMinutes: Int = 10,
    val iqamaMinutes: Int = 15,
    val adhanVolume: Float = 0.90f,
    val respectSilentMode: Boolean = true,
    val adhanDuaEnabled: Boolean = false,
    val adhanOverlayEnabled: Boolean = true,
    val quranReciter: String = "ar.alafasy",
    val lastMushafPage: Int = 1,
    val mushafSepiaDark: Boolean = false,
    val mushafEdition: Int = 0,
    val mushafBookmarkPages: Set<Int> = emptySet(),
    val tasbihTotal: Int = 0,
    val tasbihTarget: Int = 33,
    val libraryFavorites: Set<String> = emptySet(),
    val libraryLastBookId: String = "",
    val libraryFontSize: Float = 20f,
    val khatmaActive: Boolean = true,
    val khatmaTargetDays: Int = 30,
    val khatmaStreakDays: Int = 0,
    val khatmaLastReadDate: String = ""
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@JsonClass(generateAdapter = true)
internal data class BackupRootDto(
    val app: String? = null,
    val schemaVersion: Int? = null,
    val exportedAtMillis: Long? = null,
    val location: BackupLocationDto? = null,
    val adhan: BackupAdhanDto? = null,
    val quran: BackupQuranDto? = null,
    val library: BackupLibraryDto? = null,
    val appearanceAndTasbih: BackupMiscDto? = null
)

@JsonClass(generateAdapter = true)
internal data class BackupLocationDto(
    val city: String? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    val tz: Double? = null,
    val calcMethod: Int? = null,
    val asrMadhab: Int? = null
)

@JsonClass(generateAdapter = true)
internal data class BackupOffsetsDto(
    val fajr: Int? = null,
    val sunrise: Int? = null,
    val dhuhr: Int? = null,
    val asr: Int? = null,
    val maghrib: Int? = null,
    val isha: Int? = null
)

@JsonClass(generateAdapter = true)
internal data class BackupAdhanDto(
    val muezzinId: String? = null,
    val notificationsEnabled: Boolean? = null,
    val preAdhanEnabled: Boolean? = null,
    val preAdhanMinutes: Int? = null,
    val iqamaMinutes: Int? = null,
    val volume: Double? = null,
    val respectSilentMode: Boolean? = null,
    val adhanDuaEnabled: Boolean? = null,
    val overlayEnabled: Boolean? = null,
    val perPrayerMuezzins: Map<String, String>? = null,
    val prayerAlertModes: Map<String, Int>? = null,
    val offsets: BackupOffsetsDto? = null
)

@JsonClass(generateAdapter = true)
internal data class BackupQuranDto(
    val reciter: String? = null,
    val lastMushafPage: Int? = null,
    val mushafSepiaDark: Boolean? = null,
    val mushafEdition: Int? = null,
    val bookmarkPages: List<Int>? = null,
    val khatmaActive: Boolean? = null,
    val khatmaTargetDays: Int? = null,
    val khatmaStreakDays: Int? = null,
    val khatmaLastReadDate: String? = null
)

@JsonClass(generateAdapter = true)
internal data class BackupLibraryDto(
    val favorites: List<String>? = null,
    val lastBookId: String? = null,
    val fontSize: Double? = null
)

@JsonClass(generateAdapter = true)
internal data class BackupMiscDto(
    val themeMode: Int? = null,
    val tasbihTotal: Int? = null,
    val tasbihTarget: Int? = null
)

object HidayatBackupCodec {

    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val adapter by lazy {
        moshi.adapter(BackupRootDto::class.java).indent("  ")
    }

    fun encode(payload: HidayatBackupPayload): String {
        val dto = BackupRootDto(
            app = "Hidayat",
            schemaVersion = HidayatBackupPayload.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = payload.exportedAtMillis,
            location = BackupLocationDto(
                city = payload.selectedCity,
                lat = payload.cityLat,
                lon = payload.cityLon,
                tz = payload.cityTz,
                calcMethod = payload.calcMethod,
                asrMadhab = payload.asrMadhab
            ),
            adhan = BackupAdhanDto(
                muezzinId = payload.muezzinId,
                notificationsEnabled = payload.notificationsEnabled,
                preAdhanEnabled = payload.preAdhanEnabled,
                preAdhanMinutes = payload.preAdhanMinutes,
                iqamaMinutes = payload.iqamaMinutes,
                volume = payload.adhanVolume.toDouble(),
                respectSilentMode = payload.respectSilentMode,
                adhanDuaEnabled = payload.adhanDuaEnabled,
                overlayEnabled = payload.adhanOverlayEnabled,
                perPrayerMuezzins = payload.perPrayerMuezzins,
                prayerAlertModes = payload.prayerAlertModes,
                offsets = BackupOffsetsDto(
                    fajr = payload.offsetFajr,
                    sunrise = payload.offsetSunrise,
                    dhuhr = payload.offsetDhuhr,
                    asr = payload.offsetAsr,
                    maghrib = payload.offsetMaghrib,
                    isha = payload.offsetIsha
                )
            ),
            quran = BackupQuranDto(
                reciter = payload.quranReciter,
                lastMushafPage = payload.lastMushafPage,
                mushafSepiaDark = payload.mushafSepiaDark,
                mushafEdition = payload.mushafEdition,
                bookmarkPages = payload.mushafBookmarkPages.sorted(),
                khatmaActive = payload.khatmaActive,
                khatmaTargetDays = payload.khatmaTargetDays,
                khatmaStreakDays = payload.khatmaStreakDays,
                khatmaLastReadDate = payload.khatmaLastReadDate
            ),
            library = BackupLibraryDto(
                favorites = payload.libraryFavorites.sorted(),
                lastBookId = payload.libraryLastBookId,
                fontSize = payload.libraryFontSize.toDouble()
            ),
            appearanceAndTasbih = BackupMiscDto(
                themeMode = payload.themeMode,
                tasbihTotal = payload.tasbihTotal,
                tasbihTarget = payload.tasbihTarget
            )
        )
        return adapter.toJson(dto)
    }

    fun decode(rawJson: String): Result<HidayatBackupPayload> = runCatching {
        val trimmed = rawJson.trim()
        require(trimmed.startsWith("{")) { "صيغة ملف النسخ الاحتياطي غير صالحة" }
        val root = requireNotNull(adapter.fromJson(trimmed)) { "تعذرت قراءة ملف النسخ الاحتياطي" }
        val appTag = root.app.orEmpty()
        require(appTag == "Hidayat") { "هذا الملف لا يخص نسخة هداية الاحتياطية" }
        val version = root.schemaVersion ?: 0
        require(version in 1..HidayatBackupPayload.CURRENT_SCHEMA_VERSION) {
            "إصدار النسخة الاحتياطية غير مدعوم ($version)"
        }

        val loc = root.location ?: BackupLocationDto()
        val adhan = root.adhan ?: BackupAdhanDto()
        val offsets = adhan.offsets ?: BackupOffsetsDto()
        val perMuezzinsRaw = adhan.perPrayerMuezzins ?: emptyMap()
        val alertModesRaw = adhan.prayerAlertModes ?: emptyMap()
        val quran = root.quran ?: BackupQuranDto()
        val library = root.library ?: BackupLibraryDto()
        val misc = root.appearanceAndTasbih ?: BackupMiscDto()

        val bookmarkSet = (quran.bookmarkPages ?: emptyList())
            .filter { it in 1..604 }
            .toSet()

        val favSet = (library.favorites ?: emptyList())
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        val validPrayerKeys = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
        val perMuezzinsMap = validPrayerKeys.associateWith { k ->
            perMuezzinsRaw[k].orEmpty().trim().take(64)
        }
        val allModeKeys = listOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")
        val modesMap = allModeKeys.associateWith { k ->
            (alertModesRaw[k] ?: if (k == "sunrise") 2 else 0).coerceIn(0, 3)
        }

        HidayatBackupPayload(
            schemaVersion = version,
            exportedAtMillis = root.exportedAtMillis ?: System.currentTimeMillis(),
            themeMode = (misc.themeMode ?: 0).coerceIn(0, 3),
            selectedCity = loc.city.orEmpty().trim().ifBlank { "مكة المكرمة" }.take(80),
            cityLat = (loc.lat ?: 21.4225).coerceIn(-90.0, 90.0),
            cityLon = (loc.lon ?: 39.8262).coerceIn(-180.0, 180.0),
            cityTz = (loc.tz ?: 3.0).coerceIn(-12.0, 14.0),
            calcMethod = (loc.calcMethod ?: 0).coerceIn(0, 3),
            asrMadhab = (loc.asrMadhab ?: 0).coerceIn(0, 1),
            muezzinId = adhan.muezzinId.orEmpty().trim().ifBlank { "alafasy" }.take(64),
            perPrayerMuezzins = perMuezzinsMap,
            prayerAlertModes = modesMap,
            offsetFajr = (offsets.fajr ?: 0).coerceIn(-30, 30),
            offsetSunrise = (offsets.sunrise ?: 0).coerceIn(-30, 30),
            offsetDhuhr = (offsets.dhuhr ?: 0).coerceIn(-30, 30),
            offsetAsr = (offsets.asr ?: 0).coerceIn(-30, 30),
            offsetMaghrib = (offsets.maghrib ?: 0).coerceIn(-30, 30),
            offsetIsha = (offsets.isha ?: 0).coerceIn(-30, 30),
            notificationsEnabled = adhan.notificationsEnabled ?: true,
            preAdhanEnabled = adhan.preAdhanEnabled ?: true,
            preAdhanMinutes = (adhan.preAdhanMinutes ?: 10).coerceIn(0, 60),
            iqamaMinutes = (adhan.iqamaMinutes ?: 15).coerceIn(5, 35),
            adhanVolume = (adhan.volume ?: 0.90).toFloat().coerceIn(0.2f, 1f),
            respectSilentMode = adhan.respectSilentMode ?: true,
            adhanDuaEnabled = adhan.adhanDuaEnabled ?: false,
            adhanOverlayEnabled = adhan.overlayEnabled ?: true,
            quranReciter = quran.reciter.orEmpty().trim().ifBlank { "ar.alafasy" }.take(40),
            lastMushafPage = (quran.lastMushafPage ?: 1).coerceIn(1, 604),
            mushafSepiaDark = quran.mushafSepiaDark ?: false,
            mushafEdition = (quran.mushafEdition ?: 0).coerceIn(0, 1),
            mushafBookmarkPages = bookmarkSet,
            tasbihTotal = (misc.tasbihTotal ?: 0).coerceAtLeast(0),
            tasbihTarget = (misc.tasbihTarget ?: 33).coerceIn(7, 1000),
            libraryFavorites = favSet,
            libraryLastBookId = library.lastBookId.orEmpty().trim().take(80),
            libraryFontSize = (library.fontSize ?: 20.0).toFloat().coerceIn(15f, 30f),
            khatmaActive = quran.khatmaActive ?: true,
            khatmaTargetDays = (quran.khatmaTargetDays ?: 30).coerceIn(7, 365),
            khatmaStreakDays = (quran.khatmaStreakDays ?: 0).coerceAtLeast(0),
            khatmaLastReadDate = quran.khatmaLastReadDate.orEmpty().trim().take(16)
        )
    }
}
