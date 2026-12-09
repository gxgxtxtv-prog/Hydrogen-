package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class AlQuranSurahEditionsResponse(
    val code: Int,
    val status: String,
    val data: List<QuranEditionData>
)

@JsonClass(generateAdapter = true)
data class QuranEditionData(
    val number: Int,
    val name: String,
    val englishName: String,
    val numberOfAyahs: Int,
    val ayahs: List<QuranEditionAyah>
)

@JsonClass(generateAdapter = true)
data class QuranEditionAyah(
    val number: Int,
    val text: String,
    val numberInSurah: Int
)

@JsonClass(generateAdapter = true)
data class AlQuranSingleAyahResponse(
    val code: Int,
    val status: String,
    val data: AlQuranSingleAyahData?
)

@JsonClass(generateAdapter = true)
data class AlQuranSingleAyahData(
    val number: Int,
    val text: String,
    val numberInSurah: Int
)

@JsonClass(generateAdapter = true)
data class AladhanResponse(
    val code: Int,
    val data: AladhanData?
)

@JsonClass(generateAdapter = true)
data class AladhanData(
    val timings: AladhanTimings
)

@JsonClass(generateAdapter = true)
data class AladhanTimings(
    val Fajr: String,
    val Sunrise: String,
    val Dhuhr: String,
    val Asr: String,
    val Maghrib: String,
    val Isha: String
)

@JsonClass(generateAdapter = true)
data class AlQuranPageResponse(
    val code: Int,
    val status: String,
    val data: AlQuranPageData?
)

@JsonClass(generateAdapter = true)
data class AlQuranPageData(
    val number: Int,
    val ayahs: List<AlQuranPageAyah>
)

@JsonClass(generateAdapter = true)
data class AlQuranPageAyah(
    val number: Int,
    val text: String,
    val surah: AlQuranPageSurah,
    val numberInSurah: Int,
    val juz: Int,
    val page: Int
)

@JsonClass(generateAdapter = true)
data class AlQuranPageSurah(
    val number: Int,
    val name: String,
    val englishName: String = "",
    val numberOfAyahs: Int = 0,
    val revelationType: String = ""
)

@JsonClass(generateAdapter = true)
data class Mp3QuranRadiosResponse(
    val radios: List<Mp3QuranRadioDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class Mp3QuranRadioDto(
    val id: Int,
    val name: String,
    val url: String
)

@JsonClass(generateAdapter = true)
data class AlQuranFullEditionResponse(
    val code: Int,
    val status: String,
    val data: AlQuranFullData?
)

@JsonClass(generateAdapter = true)
data class AlQuranFullData(
    val surahs: List<AlQuranFullSurah> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AlQuranFullSurah(
    val number: Int,
    val name: String,
    val englishName: String = "",
    val revelationType: String = "",
    val ayahs: List<AlQuranFullAyah> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AlQuranFullAyah(
    val number: Int,
    val text: String,
    val numberInSurah: Int,
    val juz: Int,
    val page: Int
)

// === Quran.com API v4 for Word-by-Line Illustrated Mushaf Highlighting ===
@JsonClass(generateAdapter = true)
data class QuranComPageVersesResponse(
    val verses: List<QuranComVerseDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class QuranComVerseDto(
    val id: Int = 0,
    @param:Json(name = "verse_key") val verseKey: String = "",
    @param:Json(name = "text_uthmani") val textUthmani: String = "",
    val words: List<QuranComWordDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class QuranComWordDto(
    val id: Long = 0L,
    val position: Int = 0,
    @param:Json(name = "line_number") val lineNumber: Int = 0,
    @param:Json(name = "page_number") val pageNumber: Int = 0,
    @param:Json(name = "char_type_name") val charTypeName: String = "word",
    @param:Json(name = "text_uthmani") val textUthmani: String = ""
)

@JsonClass(generateAdapter = true)
data class QuranComAyahRecitationResponse(
    @param:Json(name = "audio_files") val audioFiles: List<QuranComAudioFileDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class QuranComAudioFileDto(
    @param:Json(name = "verse_key") val verseKey: String = "",
    val url: String = "",
    val segments: List<List<Double>> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AlQuranSearchResponse(
    val code: Int = 0,
    val status: String = "",
    val data: AlQuranSearchData? = null
)

@JsonClass(generateAdapter = true)
data class AlQuranSearchData(
    val count: Int = 0,
    val matches: List<AlQuranSearchMatch> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AlQuranSearchMatch(
    val number: Int = 0,
    val text: String = "",
    val surah: AlQuranPageSurah? = null,
    val numberInSurah: Int = 0
)

interface AlQuranApi {
    @GET("v1/surah/{surahNumber}/editions/quran-uthmani,ar.muyassar,en.sahih")
    suspend fun getSurahWithTafsirAndTranslation(
        @Path("surahNumber") surahNumber: Int
    ): AlQuranSurahEditionsResponse

    @GET("v1/ayah/{globalAyahNumber}/ar.muyassar")
    suspend fun getAyahTafsir(
        @Path("globalAyahNumber") globalAyahNumber: Int
    ): AlQuranSingleAyahResponse

    @GET("v1/page/{pageNumber}/quran-uthmani")
    suspend fun getMushafPage(
        @Path("pageNumber") pageNumber: Int
    ): AlQuranPageResponse

    @GET("v1/page/{pageNumber}/quran-tajweed")
    suspend fun getTajweedMushafPage(
        @Path("pageNumber") pageNumber: Int
    ): AlQuranPageResponse

    @GET("v1/quran/quran-uthmani")
    suspend fun getFullQuranUthmani(): AlQuranFullEditionResponse

    @GET("v1/quran/ar.muyassar")
    suspend fun getFullQuranTafsir(): AlQuranFullEditionResponse

    @GET("v1/search/{keyword}/all/quran-simple-clean")
    suspend fun searchQuranText(
        @Path("keyword") keyword: String
    ): AlQuranSearchResponse
}

interface QuranComApi {
    @GET("api/v4/verses/by_page/{pageNumber}")
    suspend fun getVersesByPageWithWords(
        @Path("pageNumber") pageNumber: Int,
        @Query("words") words: Boolean = true,
        @Query("per_page") perPage: Int = 50,
        @Query("fields") fields: String = "text_uthmani",
        @Query("word_fields") wordFields: String = "text_uthmani,line_number,page_number"
    ): QuranComPageVersesResponse

    @GET("api/v4/recitations/{recitationId}/by_ayah/{verseKey}")
    suspend fun getAyahAudioSegments(
        @Path("recitationId") recitationId: Int,
        @Path("verseKey") verseKey: String
    ): QuranComAyahRecitationResponse
}

interface AladhanApi {
    @GET("v1/timings/{date}")
    suspend fun getTimings(
        @Path("date") dateDdMmYyyy: String,
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int,
        @Query("school") school: Int = 0
    ): AladhanResponse
}

interface Mp3QuranRadioApi {
    @GET("api/v3/radios?language=ar")
    suspend fun getArabicRadios(): Mp3QuranRadiosResponse
}

object IslamicNetworkClient {
    private val resilienceInterceptor = okhttp3.Interceptor { chain ->
        val request = chain.request()
        val serviceId = com.example.domain.NetworkResilienceRegistry.classifyServiceId(request.url.toString())
        if (!com.example.domain.NetworkResilienceRegistry.allowRequest(serviceId)) {
            throw java.io.IOException("Circuit open for $serviceId — offline fallback active")
        }
        val startMs = System.currentTimeMillis()
        try {
            val response = chain.proceed(request)
            val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            if (response.isSuccessful) {
                com.example.domain.NetworkResilienceRegistry.recordSuccess(serviceId, latency)
            } else if (response.code >= 500 || response.code == 429) {
                com.example.domain.NetworkResilienceRegistry.recordFailure(serviceId)
            }
            response
        } catch (t: Throwable) {
            com.example.domain.NetworkResilienceRegistry.recordFailure(serviceId)
            throw t
        }
    }

    val sharedOkHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .addInterceptor(resilienceInterceptor)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = if (com.example.BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        })
        .build()

    val quranApi: AlQuranApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.alquran.cloud/")
            .client(sharedOkHttp)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(AlQuranApi::class.java)
    }

    val quranComApi: QuranComApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.quran.com/")
            .client(sharedOkHttp)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(QuranComApi::class.java)
    }

    val aladhanApi: AladhanApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.aladhan.com/")
            .client(sharedOkHttp)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(AladhanApi::class.java)
    }

    val mp3QuranRadioApi: Mp3QuranRadioApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.mp3quran.net/")
            .client(sharedOkHttp)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(Mp3QuranRadioApi::class.java)
    }
}
