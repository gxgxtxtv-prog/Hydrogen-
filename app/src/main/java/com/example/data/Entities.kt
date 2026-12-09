package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "azkar_category")
data class AzkarCategory(
    @PrimaryKey val id: Int,
    val name: String,
    val subtitle: String = ""
)

@Entity(
    tableName = "azkar",
    foreignKeys = [
        ForeignKey(
            entity = AzkarCategory::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("categoryId")]
)
data class DhikrEntity(
    @PrimaryKey val id: Int,
    val categoryId: Int,
    val title: String,
    val text: String,
    val maxCount: Int,
    val virtue: String = ""
)

@Entity(
    tableName = "azkar_progress",
    primaryKeys = ["dhikrId", "date"],
    foreignKeys = [
        ForeignKey(
            entity = DhikrEntity::class,
            parentColumns = ["id"],
            childColumns = ["dhikrId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class AzkarProgress(
    val dhikrId: Int,
    val currentCount: Int,
    val date: String // YYYY-MM-DD
)

@Entity(tableName = "quran_surah")
data class QuranSurah(
    @PrimaryKey val id: Int,
    val name: String,
    val englishName: String = "",
    val type: String, // مكية or مدنية
    val totalAyahs: Int,
    val juzStart: Int = 1
)

@Entity(
    tableName = "quran_ayah",
    foreignKeys = [
        ForeignKey(
            entity = QuranSurah::class,
            parentColumns = ["id"],
            childColumns = ["surahId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["surahId", "ayahNumber"], unique = true)]
)
data class QuranAyah(
    @PrimaryKey val id: Int, // global ayah number (1..6236)
    val surahId: Int,
    val ayahNumber: Int,
    val text: String,
    val translation: String,
    val tafsir: String = ""
)

@Entity(
    tableName = "quran_bookmark",
    foreignKeys = [
        ForeignKey(
            entity = QuranAyah::class,
            parentColumns = ["id"],
            childColumns = ["ayahId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class QuranBookmark(
    @PrimaryKey val ayahId: Int,
    val surahId: Int,
    val ayahNumber: Int,
    val timestamp: Long
)

@Entity(tableName = "prayer_times_cache")
data class PrayerTimesCache(
    @PrimaryKey val date: String, // YYYY-MM-DD
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val city: String
)

@Entity(tableName = "prayer_progress")
data class PrayerProgress(
    @PrimaryKey val date: String,
    val fajrDone: Boolean = false,
    val dhuhrDone: Boolean = false,
    val asrDone: Boolean = false,
    val maghribDone: Boolean = false,
    val ishaDone: Boolean = false
)

@Entity(tableName = "radio_station")
data class RadioStation(
    @PrimaryKey val id: Int,
    val name: String,
    val subtitle: String = "",
    val url: String,
    val isFavorite: Boolean = false
)

@Entity(tableName = "favorites")
data class FavoriteItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String,
    val referenceId: String
)

@Entity(
    tableName = "mushaf_ayah",
    indices = [Index("pageNumber"), Index("surahId")]
)
data class MushafAyahEntity(
    @PrimaryKey val globalAyahId: Int,
    val pageNumber: Int,
    val surahId: Int,
    val surahName: String,
    val ayahNumber: Int,
    val text: String,
    val juzNumber: Int
)

