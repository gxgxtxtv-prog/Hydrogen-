package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HidayatDao {
    // Azkar
    @Query("SELECT * FROM azkar_category ORDER BY id ASC")
    suspend fun getCategories(): List<AzkarCategory>

    @Query("SELECT * FROM azkar_category ORDER BY id ASC")
    fun getCategoriesFlow(): Flow<List<AzkarCategory>>

    @Query("SELECT COUNT(*) FROM azkar_category")
    suspend fun getAzkarCategoryCount(): Int

    @Query("SELECT * FROM azkar WHERE categoryId = :categoryId ORDER BY id ASC")
    suspend fun getAzkarByCategory(categoryId: Int): List<DhikrEntity>

    @Query("SELECT * FROM azkar WHERE categoryId = :categoryId ORDER BY id ASC")
    fun getAzkarByCategoryFlow(categoryId: Int): Flow<List<DhikrEntity>>

    @Query("SELECT * FROM azkar WHERE categoryId IN (1, 2) ORDER BY id ASC")
    fun getMorningEveningAzkarFlow(): Flow<List<DhikrEntity>>

    @Query("SELECT * FROM azkar ORDER BY id ASC")
    suspend fun getAllAzkar(): List<DhikrEntity>

    @Query("SELECT * FROM azkar ORDER BY id ASC")
    fun getAllAzkarFlow(): Flow<List<DhikrEntity>>

    @Query("SELECT COUNT(*) FROM azkar")
    suspend fun getAzkarCount(): Int

    @Query("SELECT * FROM azkar_progress WHERE date = :date")
    fun getProgressForDate(date: String): Flow<List<AzkarProgress>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgress(progress: AzkarProgress)

    @Query("DELETE FROM azkar_progress WHERE date = :date AND dhikrId IN (SELECT id FROM azkar WHERE categoryId = :categoryId)")
    suspend fun resetCategoryProgress(categoryId: Int, date: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAzkarCategories(categories: List<AzkarCategory>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAzkar(azkar: List<DhikrEntity>)

    // Quran
    @Query("SELECT * FROM quran_surah ORDER BY id ASC")
    fun getAllSurahs(): Flow<List<QuranSurah>>

    @Query("SELECT COUNT(*) FROM quran_surah")
    suspend fun getSurahCount(): Int

    @Query("SELECT * FROM quran_ayah WHERE surahId = :surahId ORDER BY ayahNumber ASC")
    fun getAyahsForSurah(surahId: Int): Flow<List<QuranAyah>>

    @Query("SELECT * FROM quran_ayah WHERE text LIKE '%' || :query || '%' OR tafsir LIKE '%' || :query || '%' ORDER BY id ASC LIMIT 50")
    fun searchAyahs(query: String): Flow<List<QuranAyah>>

    @Query("SELECT COUNT(*) FROM quran_ayah WHERE surahId = :surahId")
    suspend fun getAyahCountForSurah(surahId: Int): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(surahs: List<QuranSurah>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<QuranAyah>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: QuranBookmark)

    @Query("DELETE FROM quran_bookmark WHERE ayahId = :ayahId")
    suspend fun removeBookmark(ayahId: Int)

    @Query("SELECT ayahId FROM quran_bookmark")
    fun getBookmarkedAyahIds(): Flow<List<Int>>

    @Query("SELECT quran_ayah.* FROM quran_bookmark INNER JOIN quran_ayah ON quran_bookmark.ayahId = quran_ayah.id ORDER BY quran_bookmark.timestamp DESC")
    fun getBookmarkedAyahs(): Flow<List<QuranAyah>>

    // Prayers
    @Query("SELECT * FROM prayer_times_cache WHERE date = :date AND city = :city LIMIT 1")
    fun getPrayerTimesForDate(date: String, city: String): Flow<PrayerTimesCache?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrayerTimes(cache: PrayerTimesCache)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrayerProgress(progress: PrayerProgress)

    @Query("SELECT * FROM prayer_progress WHERE date = :date")
    fun getPrayerProgressForDate(date: String): Flow<PrayerProgress?>

    @Query("SELECT * FROM prayer_progress WHERE date IN (:dates)")
    fun getRecentPrayerProgress(dates: List<String>): Flow<List<PrayerProgress>>

    // Radio
    @Query("SELECT * FROM radio_station ORDER BY id ASC")
    fun getRadioStations(): Flow<List<RadioStation>>

    @Query("SELECT COUNT(*) FROM radio_station")
    suspend fun getRadioStationCount(): Int

    @Query("SELECT id FROM radio_station WHERE isFavorite = 1")
    suspend fun getFavoriteRadioIds(): List<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRadioStations(stations: List<RadioStation>)

    @Query("UPDATE radio_station SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateRadioFavorite(id: Int, isFavorite: Boolean)

    // Mushaf Book Pages (1..604)
    @Query("SELECT * FROM mushaf_ayah WHERE pageNumber = :pageNumber ORDER BY globalAyahId ASC")
    fun getMushafPageFlow(pageNumber: Int): Flow<List<MushafAyahEntity>>

    @Query("SELECT COUNT(*) FROM mushaf_ayah WHERE pageNumber = :pageNumber")
    suspend fun getMushafPageCount(pageNumber: Int): Int

    @Query("SELECT DISTINCT pageNumber FROM mushaf_ayah ORDER BY pageNumber ASC")
    fun getCachedMushafPagesFlow(): Flow<List<Int>>

    @Query("SELECT COUNT(DISTINCT pageNumber) FROM mushaf_ayah")
    fun getCachedMushafPageCountFlow(): Flow<Int>

    @Query("SELECT COUNT(DISTINCT pageNumber) FROM mushaf_ayah")
    suspend fun getCachedMushafPageCountSync(): Int

    @Query("SELECT COUNT(*) FROM quran_ayah")
    suspend fun getTotalQuranAyahsCountSync(): Int

    @Query("SELECT * FROM quran_ayah ORDER BY id ASC")
    suspend fun getAllAyahsSync(): List<QuranAyah>

    @Query("SELECT * FROM quran_surah ORDER BY id ASC")
    suspend fun getAllSurahsSync(): List<QuranSurah>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMushafAyahs(ayahs: List<MushafAyahEntity>)
}


