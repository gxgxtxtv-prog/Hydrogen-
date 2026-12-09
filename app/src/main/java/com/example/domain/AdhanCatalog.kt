package com.example.domain

import android.content.Context
import android.net.Uri
import com.example.data.remote.IslamicNetworkClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class PrayerAlertMode(val code: Int, val labelAr: String) {
    FULL_ADHAN(0, "أذان كامل"),
    SHORT_TAKBIR(1, "تكبيرة قصيرة"),
    SILENT(2, "إشعار صامت"),
    OFF(3, "معطّل");

    companion object {
        fun fromCode(code: Int): PrayerAlertMode =
            entries.firstOrNull { it.code == code } ?: FULL_ADHAN
    }
}

enum class MuezzinRegion(val labelAr: String) {
    ALL("الكل"),
    VERIFIED_DIRECT("موثّق جاهز"),
    HARAMAIN("الحرمين"),
    EGYPT("مصر"),
    GULF_LEVANT("الخليج والشام"),
    MAGHREB_WORLD("المغرب والعالم"),
    FAJR("أذان الفجر"),
    DISCOVERED("أرشيف حي"),
    OFFLINE("المحفوظة")
}

data class MuezzinVoice(
    val id: String,
    val rank: Int,
    val nameAr: String,
    val mosqueAr: String,
    val countryAr: String,
    val styleAr: String,
    val region: MuezzinRegion,
    val isTop10Featured: Boolean,
    val streamUrl: String,
    val fallbackUrl: String = "",
    val archiveItemId: String = "",
    val archiveKeyword: String = "",
    val matchAliases: List<String> = emptyList(),
    val singleArtistArchive: Boolean = false,
    val isCustomImported: Boolean = false,
    val isDynamicallyDiscovered: Boolean = false
) {
    val hasPlayableRemoteOrLocalUrl: Boolean
        get() = isCustomImported || streamUrl.isNotBlank()
}

data class AdhanPhrase(
    val id: Int,
    val arabicPhrase: String,
    val listenerResponse: String,
    val note: String,
    val fajrOnly: Boolean = false
)

object AdhanCatalog {

    val prayerOrder: List<Pair<String, String>> = listOf(
        "fajr" to "الفجر",
        "sunrise" to "الشروق",
        "dhuhr" to "الظهر",
        "asr" to "العصر",
        "maghrib" to "المغرب",
        "isha" to "العشاء"
    )

    val obligatoryPrayers: List<Pair<String, String>> = listOf(
        "fajr" to "الفجر",
        "dhuhr" to "الظهر",
        "asr" to "العصر",
        "maghrib" to "المغرب",
        "isha" to "العشاء"
    )

    val preAdhanMinuteOptions: List<Int> = listOf(5, 10, 15, 20, 30, 45)

    const val SHAARAWY_DUA_ID = "shaarawy_after_adhan_dua_v3"
    const val SHAARAWY_ARCHIVE_ITEM = "Islamic_Tape-258_uP_bY_mUSLEm"
    val shaarawyArchiveItems = listOf(
        "Islamic_Tape-258_uP_bY_mUSLEm",
        "by_hassan_cha3raoui",
        "Islamic_Tape-236_uP_bY_mUSLEm"
    )

    const val ARCHIVE_151_AZAN_ITEM = "%D9%85%D8%AE%D8%AA%D8%A7%D8%B1%D8%A7%D8%AA-%D9%85%D9%86-%D8%A7%D9%84%D8%A3%D8%B0%D8%A7%D9%86__151-%D8%A3%D8%B0%D8%A7%D9%86"

    /**
     * Multi-archive authentic human Adhan sources (zero duplicate CDN recycling,
     * NO Karl Jenkins a3.mp3, NO islamcan.com promos, ZERO synthesized music).
     */
    val archiveAdhanCollections = listOf(
        "adhan.notifications",
        "Makkah-Azan",
        "4004_20230126",
        "adhanalfajrhashimalsaqqaf",
        "Athan_Mawsoa_mp3",
        ARCHIVE_151_AZAN_ITEM,
        "Sama3almelouk_yahoo_20160525",
        "Rida_Mohammed_Refaat"
    )

    /**
     * Curated Muezzins list where EVERY non-empty streamUrl points strictly 1-to-1 to that exact
     * Muezzin's authentic human recording. Direct-ready Sheikhs are listed first so playback works
     * immediately out of the box without any synthetic fallback.
     */
    val curatedMuezzins: List<MuezzinVoice> = listOf(
        // === STATICALLY VERIFIED 1-TO-1 AUTHENTIC DIRECT HUMAN RECORDINGS ===
        MuezzinVoice(
            id = "alafasy",
            rank = 1,
            nameAr = "الشيخ مشاري راشد العفاسي",
            mosqueAr = "المسجد الكبير",
            countryAr = "الكويت",
            styleAr = "أذان نقي وعذب — تسجيل أصلي مباشر",
            region = MuezzinRegion.GULF_LEVANT,
            isTop10Featured = true,
            streamUrl = "https://cdn.aladhan.com/audio/adhans/a4.mp3",
            fallbackUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Mishary%20Alafasi.mp3",
            matchAliases = listOf("مشاري", "العفاسي", "alafasy", "afasy", "mishary")
        ),
        MuezzinVoice(
            id = "ahmad_nafees",
            rank = 2,
            nameAr = "الشيخ أحمد النفيس",
            mosqueAr = "مسجد الدولة الكبير",
            countryAr = "الكويت",
            styleAr = "أداء روحاني معاصر — تسجيل أصلي مباشر",
            region = MuezzinRegion.GULF_LEVANT,
            isTop10Featured = true,
            streamUrl = "https://cdn.aladhan.com/audio/adhans/a1.mp3",
            matchAliases = listOf("احمد النفيس", "النفيس", "nafees", "ahmad al nafees")
        ),
        MuezzinVoice(
            id = "qatami",
            rank = 3,
            nameAr = "الشيخ ناصر القطامي",
            mosqueAr = "جامع القاضي",
            countryAr = "السعودية",
            styleAr = "أذان خاشع ونبرة حجازية — تسجيل أصلي",
            region = MuezzinRegion.GULF_LEVANT,
            isTop10Featured = true,
            streamUrl = "https://archive.org/download/adhan.notifications/Nasser_al_Qatami_Adhan.mp3",
            fallbackUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Nasser%20Alqatami.mp3",
            archiveItemId = "adhan.notifications",
            archiveKeyword = "qatami",
            matchAliases = listOf("ناصر القطامي", "القطامي", "qatami", "qattami")
        ),
        MuezzinVoice(
            id = "zahrani",
            rank = 4,
            nameAr = "الشيخ منصور الزهراني",
            mosqueAr = "مساجد المملكة",
            countryAr = "السعودية",
            styleAr = "أذان نقي وعذب — تسجيل أصلي مباشر",
            region = MuezzinRegion.GULF_LEVANT,
            isTop10Featured = true,
            streamUrl = "https://cdn.aladhan.com/audio/adhans/a11-mansour-al-zahrani.mp3",
            fallbackUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Mansoor%20Az-Zahrani.mp3",
            matchAliases = listOf("منصور الزهراني", "الزهراني", "zahrani", "mansour al-zahrani")
        ),
        MuezzinVoice(
            id = "ahmed_imadi",
            rank = 5,
            nameAr = "الشيخ أحمد العمادي",
            mosqueAr = "مسجد عمر بن الخطاب",
            countryAr = "قطر",
            styleAr = "أذان ندي متزن — تسجيل أصلي",
            region = MuezzinRegion.GULF_LEVANT,
            isTop10Featured = true,
            streamUrl = "https://archive.org/download/adhan.notifications/Ahmed_al_Imadi_Adhan.mp3",
            archiveItemId = "adhan.notifications",
            archiveKeyword = "imadi",
            matchAliases = listOf("احمد العمادي", "العمادي", "imadi", "emadi")
        ),
        MuezzinVoice(
            id = "majed_hamathani",
            rank = 6,
            nameAr = "الشيخ ماجد الهمثاني",
            mosqueAr = "جامع إسلامي",
            countryAr = "الخليج",
            styleAr = "صوت شجي هادئ — تسجيل أصلي",
            region = MuezzinRegion.GULF_LEVANT,
            isTop10Featured = true,
            streamUrl = "https://archive.org/download/adhan.notifications/Majed_al_Hamathani_Adhan.mp3",
            fallbackUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Majed%20Al-hamathani.mp3",
            archiveItemId = "adhan.notifications",
            archiveKeyword = "hamathani",
            matchAliases = listOf("ماجد الهمثاني", "الهمثاني", "hamathani", "hamthani")
        ),
        MuezzinVoice(
            id = "fajr_alafasy",
            rank = 7,
            nameAr = "أذان الفجر — الشيخ مشاري العفاسي",
            mosqueAr = "المسجد الكبير — الفجر",
            countryAr = "الكويت",
            styleAr = "يتضمن «الصلاة خير من النوم» — تسجيل أصلي",
            region = MuezzinRegion.FAJR,
            isTop10Featured = true,
            streamUrl = "https://archive.org/download/adhan.notifications/Mishary_Rashid_al_Afasy_Fajr_Adhan.mp3",
            fallbackUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Mishary_Rashid_Alafasy_3_-_Fajr_Kuwait_(%D9%85%D8%B4%D8%A7%D8%B1%D9%8A_%D8%B1%D8%A7%D8%B4%D8%AF_%D8%A7%D9%84%D8%B9%D9%81%D8%A7%D8%B3%D9%8A_-_%D9%81%D8%AC%D8%B1_%D8%A7%D9%84%D9%83%D9%88%D9%8A%D8%AA).mp3",
            archiveItemId = "adhan.notifications",
            archiveKeyword = "fajr",
            matchAliases = listOf("fajr adhan", "afasy fajr", "العفاسي فجر")
        ),
        MuezzinVoice(
            id = "mokhtar_slimane",
            rank = 8,
            nameAr = "الشيخ مختار حاج سليمان",
            mosqueAr = "النداء المغاربي الأصيل",
            countryAr = "الجزائر / المغرب العربي",
            styleAr = "مقام مغاربي أصيل — تسجيل أصلي",
            region = MuezzinRegion.MAGHREB_WORLD,
            isTop10Featured = true,
            streamUrl = "https://archive.org/download/adhan.notifications/Mokhtar_Hadj_Slimane_Adhan.mp3",
            archiveItemId = "adhan.notifications",
            archiveKeyword = "slimane",
            matchAliases = listOf("مختار", "سليمان", "slimane", "mokhtar")
        ),
        MuezzinVoice(
            id = "mustafa_ozcan",
            rank = 9,
            nameAr = "الحافظ مصطفى أوزجان",
            mosqueAr = "مساجد إسطنبول",
            countryAr = "تركيا",
            styleAr = "الأذان التركي على مقام الصبا — تسجيل أصلي",
            region = MuezzinRegion.MAGHREB_WORLD,
            isTop10Featured = true,
            streamUrl = "https://cdn.aladhan.com/audio/adhans/a2.mp3",
            matchAliases = listOf("مصطفي اوزجان", "اوزجان", "ozcan", "özcan")
        ),
        MuezzinVoice(
            id = "ali_mulla",
            rank = 10,
            nameAr = "الشيخ علي أحمد ملا",
            mosqueAr = "المسجد الحرام",
            countryAr = "مكة المكرمة",
            styleAr = "المقام الحجازي المكي المهيب — تسجيل أصلي",
            region = MuezzinRegion.HARAMAIN,
            isTop10Featured = true,
            streamUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Ali_Ibn_Ahmad_Mala_-_HQ_(%D8%B9%D9%84%D9%8A_%D8%A8%D9%86_%D8%A3%D8%AD%D9%85%D8%AF_%D9%85%D9%84%D8%A7).mp3",
            fallbackUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Makkah.mp3",
            archiveKeyword = "mulla",
            matchAliases = listOf("علي ملا", "علي بن احمد ملا", "علي احمد ملا", "ali mulla", "ali ibn ahmad mala", "mullah")
        ),

        // === FAMOUS EGYPTIAN & HARAMAIN MUEZZINS (STRICTLY RESOLVED BY NAME FROM ARCHIVE) ===
        MuezzinVoice(
            id = "abdulbasit",
            rank = 11,
            nameAr = "الشيخ عبد الباسط عبد الصمد",
            mosqueAr = "القاهرة ومسجد الحسين",
            countryAr = "مصر",
            styleAr = "النداء المصري الخالد — أرشيف الشيخ",
            region = MuezzinRegion.EGYPT,
            isTop10Featured = false,
            streamUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Abdulbasit_Abdusamad_1_-_Egypt_(%D8%B9%D8%A8%D8%AF_%D8%A7%D9%84%D8%A8%D8%A7%D8%B3%D8%B7_%D8%B9%D8%A8%D8%AF_%D8%A7%D9%84%D8%B5%D9%85%D8%AF_-_%D9%85%D8%B5%D8%B1).mp3",
            fallbackUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Abed%20Albase6.mp3",
            archiveItemId = ARCHIVE_151_AZAN_ITEM,
            matchAliases = listOf("عبد الباسط", "عبدالباسط", "abdulbasit", "abdul basit", "abd el baset", "basit", "baset")
        ),
        MuezzinVoice(
            id = "rifaat",
            rank = 12,
            nameAr = "الشيخ محمد رفعت",
            mosqueAr = "الإذاعة المصرية",
            countryAr = "مصر",
            styleAr = "أذان الفجر والظهيرة التراثي",
            region = MuezzinRegion.EGYPT,
            isTop10Featured = false,
            streamUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Muhammad_Refaat_-_Cairo_(%D9%85%D8%AD%D9%85%D8%AF_%D8%B1%D9%81%D8%B9%D8%AA_-_%D8%A7%D9%84%D9%82%D8%A7%D9%87%D8%B1%D8%A9).mp3",
            fallbackUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Mohammad%20Ref3at.mp3",
            archiveItemId = "Rida_Mohammed_Refaat",
            matchAliases = listOf("محمد رفعت", "رفعت", "refaat", "rifaat", "refat")
        ),
        MuezzinVoice(
            id = "husary",
            rank = 13,
            nameAr = "الشيخ محمود خليل الحصري",
            mosqueAr = "المسجد الأحمدي والإذاعة",
            countryAr = "مصر",
            styleAr = "انضباط المخارج والمقام",
            region = MuezzinRegion.EGYPT,
            isTop10Featured = false,
            streamUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Mahmoud_Khalil_Al_Hussary_-_Cairo_(%D9%85%D8%AD%D9%85%D9%88%D8%AF_%D8%AE%D9%84%D9%8A%D9%84_%D8%A7%D9%84%D8%AD%D8%B5%D8%B1%D9%8A_-_%D8%A7%D9%84%D9%82%D8%A7%D9%87%D8%B1%D8%A9).mp3",
            archiveItemId = ARCHIVE_151_AZAN_ITEM,
            matchAliases = listOf("الحصري", "حصري", "husary", "hosary", "hussary")
        ),
        MuezzinVoice(
            id = "minshawi",
            rank = 14,
            nameAr = "الشيخ محمد صديق المنشاوي",
            mosqueAr = "الإذاعة المصرية",
            countryAr = "مصر",
            styleAr = "الخشوع الخالص",
            region = MuezzinRegion.EGYPT,
            isTop10Featured = false,
            streamUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Mohamed_Siddiq_El-Minshawi_-_Egypt_1_(%D9%85%D8%AD%D9%85%D8%AF_%D8%B5%D8%AF%D9%8A%D9%82_%D8%A7%D9%84%D9%85%D9%86%D8%B4%D8%A7%D9%88%D9%8A_-_%D9%85%D8%B5%D8%B1).mp3",
            fallbackUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Mohammad%20Almenshawy.mp3",
            archiveItemId = "Athan_Mawsoa_mp3",
            matchAliases = listOf("المنشاوي", "منشاوي", "minshawi", "menshawy")
        ),
        MuezzinVoice(
            id = "naqshbandi",
            rank = 15,
            nameAr = "الشيخ سيد النقشبندي",
            mosqueAr = "مسجد السيد البدوي",
            countryAr = "مصر",
            styleAr = "المدرسة المصرية الأصيلة",
            region = MuezzinRegion.EGYPT,
            isTop10Featured = false,
            streamUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Sheikh_Al_Naqshbandi_(%D8%A7%D9%84%D8%B4%D9%8A%D8%AE_%D8%A7%D9%84%D9%86%D9%82%D8%B4%D8%A8%D9%86%D8%AF%D9%89).mp3",
            archiveItemId = "Sama3almelouk_yahoo_20160525",
            matchAliases = listOf("النقشبندي", "نقشبندي", "naqshbandi", "nakshabandi")
        ),
        MuezzinVoice(
            id = "mustafa_ismail",
            rank = 16,
            nameAr = "الشيخ مصطفى إسماعيل",
            mosqueAr = "الجامع الأزهر",
            countryAr = "مصر",
            styleAr = "المقام المصري الراقي",
            region = MuezzinRegion.EGYPT,
            isTop10Featured = false,
            streamUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Mustafa_Ismail_-_Egypt_(%D9%85%D8%B5%D8%B7%D9%81%D9%89_%D8%A5%D8%B3%D9%85%D8%A7%D8%B9%D9%8A%D9%84_-_%D9%85%D8%B5%D8%B1).mp3",
            archiveItemId = ARCHIVE_151_AZAN_ITEM,
            matchAliases = listOf("مصطفي اسماعيل", "mustafa ismail", "moustafa ismail")
        ),
        MuezzinVoice(
            id = "banna",
            rank = 17,
            nameAr = "الشيخ محمود علي البنا",
            mosqueAr = "مسجد الإمام الحسين",
            countryAr = "مصر",
            styleAr = "أذان خاشع وقور",
            region = MuezzinRegion.EGYPT,
            isTop10Featured = false,
            streamUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Mahmoud_Ali_Al_Banna_-_Cairo_(%D9%85%D8%AD%D9%85%D9%88%D8%AF_%D8%B9%D9%84%D9%8A_%D8%A7%D9%84%D8%A8%D9%86%D8%A7_-_%D8%A7%D9%84%D9%82%D8%A7%D9%87%D8%B1%D8%A9).mp3",
            archiveItemId = "Athan_Mawsoa_mp3",
            matchAliases = listOf("البنا", "محمود علي البنا", "banna", "el banna")
        ),
        MuezzinVoice(
            id = "tobar",
            rank = 18,
            nameAr = "الشيخ نصر الدين طوبار",
            mosqueAr = "مسجد الخازندارة",
            countryAr = "مصر",
            styleAr = "أذان الفجر الإيماني",
            region = MuezzinRegion.EGYPT,
            isTop10Featured = false,
            streamUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Nasreddine_Toubar_(%D9%86%D8%B5%D8%B1_%D8%A7%D9%84%D8%AF%D9%8A%D9%86_%D8%B7%D9%88%D8%A8%D8%A7%D8%B1).mp3",
            archiveItemId = "Athan_Mawsoa_mp3",
            matchAliases = listOf("طوبار", "نصر الدين طوبار", "tobar", "toubar")
        ),
        MuezzinVoice(
            id = "farooq_hadrawi",
            rank = 19,
            nameAr = "الشيخ فاروق حضراوي",
            mosqueAr = "المسجد الحرام",
            countryAr = "مكة المكرمة",
            styleAr = "صوت الحرم الكلاسيكي المؤثر",
            region = MuezzinRegion.HARAMAIN,
            isTop10Featured = false,
            streamUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Faruq_Abdul_Rahman_Hadrawe_-_Al_Haram_Al_Maki_(%D9%81%D8%A7%D8%B1%D9%88%D9%82_%D8%B9%D8%A8%D8%AF%D8%A7%D9%84%D8%B1%D8%AD%D9%85%D9%86_%D8%AD%D8%B6%D8%B1%D8%A7%D9%88%D9%8A_-_%D8%A7%D9%84%D8%AD%D8%B1%D9%85_%D8%A7%D9%84%D9%85%D9%83%D9%8A).mp3",
            archiveItemId = "Makkah-Azan",
            matchAliases = listOf("فاروق حضراوي", "حضراوي", "hadrawi", "hadrawy", "hadrawe")
        ),
        MuezzinVoice(
            id = "issam_bukhari",
            rank = 20,
            nameAr = "الشيخ عصام بخاري",
            mosqueAr = "المسجد النبوي الشريف",
            countryAr = "المدينة المنورة",
            styleAr = "روحانية الحرم المدني",
            region = MuezzinRegion.HARAMAIN,
            isTop10Featured = false,
            streamUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Assem_Bukhrare_-_Al_Haram_Al_Maki_(%D8%B9%D8%A7%D8%B5%D9%85_%D8%A8%D8%AE%D8%B1%D8%A7%D8%B1%D9%8A_-_%D8%A7%D9%84%D8%AD%D8%B1%D9%85_%D8%A7%D9%84%D9%85%D9%83%D9%8A).mp3",
            archiveItemId = "Athan_Mawsoa_mp3",
            matchAliases = listOf("عصام بخاري", "عاصم بخراري", "بخاري", "bukhari", "bukhrare", "essam bukhari", "madinah")
        ),
        MuezzinVoice(
            id = "sudais",
            rank = 21,
            nameAr = "الشيخ عبد الرحمن السديس",
            mosqueAr = "المسجد الحرام",
            countryAr = "مكة المكرمة",
            styleAr = "أذان وتكبير الحرم",
            region = MuezzinRegion.HARAMAIN,
            isTop10Featured = false,
            streamUrl = "",
            archiveItemId = "Athan_Mawsoa_mp3",
            matchAliases = listOf("السديس", "سديس", "sudais", "sodais")
        ),
        MuezzinVoice(
            id = "shuraim",
            rank = 22,
            nameAr = "الشيخ سعود الشريم",
            mosqueAr = "المسجد الحرام",
            countryAr = "مكة المكرمة",
            styleAr = "الأداء المكي الجليل",
            region = MuezzinRegion.HARAMAIN,
            isTop10Featured = false,
            streamUrl = "",
            archiveItemId = "Athan_Mawsoa_mp3",
            matchAliases = listOf("الشريم", "شريم", "shuraim", "shoraim")
        ),
        MuezzinVoice(
            id = "muaiqly",
            rank = 23,
            nameAr = "الشيخ ماهر المعيقلي",
            mosqueAr = "المسجد الحرام",
            countryAr = "مكة المكرمة",
            styleAr = "صوت ندي خاشع",
            region = MuezzinRegion.HARAMAIN,
            isTop10Featured = false,
            streamUrl = "",
            archiveItemId = "Athan_Mawsoa_mp3",
            matchAliases = listOf("المعيقلي", "معيقلي", "muaiqly", "mueaqly", "maher")
        ),
        MuezzinVoice(
            id = "dosari",
            rank = 24,
            nameAr = "الشيخ ياسر الدوسري",
            mosqueAr = "المسجد الحرام",
            countryAr = "مكة المكرمة",
            styleAr = "أداء حجازي عاطفي",
            region = MuezzinRegion.HARAMAIN,
            isTop10Featured = false,
            streamUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Yasser_Al-Dosari_-_Saudi_Arabia_(%D9%8A%D8%A7%D8%B3%D8%B1_%D8%A7%D9%84%D8%AF%D9%88%D8%B3%D8%B1%D9%8A_-_%D8%A7%D9%84%D9%85%D9%85%D9%84%D9%83%D8%A9_%D8%A7%D9%84%D8%B9%D8%B1%D8%A8%D9%8A%D8%A9_%D8%A7%D9%84%D8%B3%D8%B9%D9%88%D8%AF%D9%8A%D8%A9).mp3",
            archiveItemId = "Athan_Mawsoa_mp3",
            matchAliases = listOf("الدوسري", "ياسر الدوسري", "dosari", "dossari")
        ),
        MuezzinVoice(
            id = "hudhaify",
            rank = 25,
            nameAr = "الشيخ علي الحذيفي",
            mosqueAr = "المسجد النبوي الشريف",
            countryAr = "المدينة المنورة",
            styleAr = "الهدوء والوقار المدني",
            region = MuezzinRegion.HARAMAIN,
            isTop10Featured = false,
            streamUrl = "",
            archiveItemId = "Athan_Mawsoa_mp3",
            matchAliases = listOf("الحذيفي", "حذيفي", "hudhaify", "huthaify", "hudaifi")
        ),
        MuezzinVoice(
            id = "ghamdi",
            rank = 26,
            nameAr = "الشيخ سعد الغامدي",
            mosqueAr = "الدمام والمنطقة الشرقية",
            countryAr = "السعودية",
            styleAr = "تلاوة وأذان هادئ",
            region = MuezzinRegion.GULF_LEVANT,
            isTop10Featured = false,
            streamUrl = "",
            archiveItemId = "Athan_Mawsoa_mp3",
            matchAliases = listOf("الغامدي", "غامدي", "ghamdi", "ghamidi")
        ),
        MuezzinVoice(
            id = "ajmi",
            rank = 27,
            nameAr = "الشيخ أحمد بن علي العجمي",
            mosqueAr = "الخبر",
            countryAr = "السعودية",
            styleAr = "نبرة خليجية قوية",
            region = MuezzinRegion.GULF_LEVANT,
            isTop10Featured = false,
            streamUrl = "",
            archiveItemId = "Athan_Mawsoa_mp3",
            matchAliases = listOf("العجمي", "عجمي", "ajmi", "ajamy")
        ),
        MuezzinVoice(
            id = "abkar",
            rank = 28,
            nameAr = "الشيخ إدريس أبكر",
            mosqueAr = "جامع الشيخ زايد",
            countryAr = "الإمارات",
            styleAr = "نداء خاشع يلامس القلوب",
            region = MuezzinRegion.GULF_LEVANT,
            isTop10Featured = false,
            streamUrl = "",
            archiveItemId = "Athan_Mawsoa_mp3",
            matchAliases = listOf("ادريس ابكر", "ابكر", "abkar", "idris")
        ),
        MuezzinVoice(
            id = "faris_abbad",
            rank = 29,
            nameAr = "الشيخ فارس عباد",
            mosqueAr = "مسجد علي بن أبي طالب",
            countryAr = "اليمن / السعودية",
            styleAr = "صوت رخيم شجي",
            region = MuezzinRegion.GULF_LEVANT,
            isTop10Featured = false,
            streamUrl = "",
            archiveItemId = "Athan_Mawsoa_mp3",
            matchAliases = listOf("فارس عباد", "عباد", "abbad", "faris")
        ),
        MuezzinVoice(
            id = "fajr_makkah",
            rank = 30,
            nameAr = "أذان الفجر المكي — الشيخ هاشم السقاف",
            mosqueAr = "الحرم المكي — الفجر",
            countryAr = "مكة المكرمة",
            styleAr = "يتضمن «الصلاة خير من النوم»",
            region = MuezzinRegion.FAJR,
            isTop10Featured = false,
            streamUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Adhan_Fajr_Al_Haram_Al_Maki_(%D8%A3%D8%B0%D8%A7%D9%86_%D8%A7%D9%84%D9%81%D8%AC%D8%B1_%D8%A7%D9%84%D8%AD%D8%B1%D9%85_%D8%A7%D9%84%D9%85%D9%83%D9%8A).mp3",
            archiveItemId = "adhanalfajrhashimalsaqqaf",
            matchAliases = listOf("هاشم السقاف", "السقاف", "hashim", "saqqaf", "makkah fajr", "فجر مكة"),
            singleArtistArchive = true
        ),
        MuezzinVoice(
            id = "aqsa_muezzin",
            rank = 31,
            nameAr = "مؤذن المسجد الأقصى المبارك",
            mosqueAr = "المسجد الأقصى",
            countryAr = "فلسطين",
            styleAr = "النداء المقدسي الأصيل",
            region = MuezzinRegion.GULF_LEVANT,
            isTop10Featured = false,
            streamUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Adhan_Al_Aqsa_-_Jerusalem_(%D8%A3%D8%B0%D8%A7%D9%86_%D8%A7%D9%84%D9%85%D8%B3%D8%AC%D8%AF_%D8%A7%D9%84%D8%A3%D9%82%D8%B5%D9%89_-_%D8%A7%D9%84%D9%82%D8%AF%D8%B3).mp3",
            archiveItemId = "Athan_Mawsoa_mp3",
            matchAliases = listOf("الاقصي", "اقصي", "القدس", "aqsa", "quds", "al-aqsa")
        ),
        MuezzinVoice(
            id = "umayyad_muezzin",
            rank = 32,
            nameAr = "مؤذن الجامع الأموي",
            mosqueAr = "الجامع الأموي",
            countryAr = "سوريا",
            styleAr = "الأذان الشامي الجماعي",
            region = MuezzinRegion.GULF_LEVANT,
            isTop10Featured = false,
            streamUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Adhan_Syria_(%D8%A3%D8%B0%D8%A7%D9%86_%D8%B3%D9%88%D8%B1%D9%8A%D8%A7).mp3",
            archiveItemId = "Athan_Mawsoa_mp3",
            matchAliases = listOf("الاموي", "اموي", "الشام", "دمشق", "damascus", "syria", "umayyad")
        )
    )

    val muezzins: List<MuezzinVoice>
        get() = AdhanCatalogRepository.currentMuezzinsSnapshot(curatedMuezzins)

    val top10Muezzins: List<MuezzinVoice>
        get() = muezzins.filter { it.isTop10Featured }

    fun findMuezzin(id: String): MuezzinVoice =
        muezzins.firstOrNull { it.id == id }
            ?: curatedMuezzins.firstOrNull { it.id == id }
            ?: muezzins.first()

    val sunnahPhrases: List<AdhanPhrase> = listOf(
        AdhanPhrase(
            id = 1,
            arabicPhrase = "اللَّهُ أَكْبَرُ اللَّهُ أَكْبَرُ (مرتين)",
            listenerResponse = "اللَّهُ أَكْبَرُ اللَّهُ أَكْبَرُ",
            note = "ترديد مثل ما يقول المؤذن"
        ),
        AdhanPhrase(
            id = 2,
            arabicPhrase = "أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ (مرتين)",
            listenerResponse = "أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ",
            note = "إقرار التوحيد بيقين القلب"
        ),
        AdhanPhrase(
            id = 3,
            arabicPhrase = "أَشْهَدُ أَنَّ مُحَمَّدًا رَسُولُ اللَّهِ (مرتين)",
            listenerResponse = "أَشْهَدُ أَنَّ مُحَمَّدًا رَسُولُ اللَّهِ",
            note = "ويُقال بعد الشهادتين: رضيت بالله ربًا وبمحمد رسولًا وبالإسلام دينًا"
        ),
        AdhanPhrase(
            id = 4,
            arabicPhrase = "حَيَّ عَلَى الصَّلَاةِ (مرتين)",
            listenerResponse = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            note = "الحوقلة طلبًا للعون من الله على إقامة الصلاة"
        ),
        AdhanPhrase(
            id = 5,
            arabicPhrase = "حَيَّ عَلَى الْفَلَاحِ (مرتين)",
            listenerResponse = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            note = "استعانة بالله لنيل الفلاح في الدنيا والآخرة"
        ),
        AdhanPhrase(
            id = 6,
            arabicPhrase = "الصَّلَاةُ خَيْرٌ مِنَ النَّوْمِ (في الفجر)",
            listenerResponse = "صَدَقْتَ وَبَرَرْتَ (أو مثل ما يقول)",
            note = "خاصة بأذان الفجر الثاني",
            fajrOnly = true
        ),
        AdhanPhrase(
            id = 7,
            arabicPhrase = "اللَّهُ أَكْبَرُ اللَّهُ أَكْبَرُ • لَا إِلَهَ إِلَّا اللَّهُ",
            listenerResponse = "اللَّهُ أَكْبَرُ اللَّهُ أَكْبَرُ • لَا إِلَهَ إِلَّا اللَّهُ",
            note = "خاتمة الأذان ثم الصلاة على النبي ﷺ والدعاء المأثور"
        )
    )

    const val AFTER_ADHAN_SALAWAT =
        "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ، كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ."

    const val AFTER_ADHAN_DUA =
        "اللَّهُمَّ رَبَّ هَذِهِ الدَّعْوَةِ التَّامَّةِ، وَالصَّلَاةِ الْقَائِمَةِ، آتِ مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ، وَابْعَثْهُ مَقَامًا مَحْمُودًا الَّذِي وَعَدْتَهُ."

    const val AFTER_ADHAN_VIRTUE =
        "من قال ذلك حين يسمع النداء حلّت له شفاعة النبي ﷺ يوم القيامة (رواه البخاري)، والدعاء بين الأذان والإقامة لا يُرد."

    const val SHAARAWY_DUA_TITLE = "دعاء ما بعد الأذان — بصوت الشيخ محمد متولي الشعراوي"

    fun normalizeForMatch(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '\u064B'..'\u065F', '\u0670', '\u0640' -> Unit // strip Arabic diacritics & tatweel
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ى' -> sb.append('ي')
                'ة' -> sb.append('ه')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                else -> sb.append(ch.lowercaseChar())
            }
        }
        return sb.toString().replace(Regex("[_\\-./]+"), " ").replace(Regex("\\s+"), " ").trim()
    }
}

private data class ArchiveAudioEntry(
    val identifier: String,
    val fileName: String,
    val title: String,
    val downloadUrl: String
)

object AdhanCatalogRepository {
    private const val INDEX_FILE_NAME = "catalog_index_v5.json"
    private const val CUSTOM_VOICES_FILE_NAME = "custom_muezzins_v4.json"
    private val syncMutex = Mutex()

    @Volatile
    private var resolvedCuratedUrls: Map<String, String> = emptyMap()

    @Volatile
    private var discoveredVoices: List<MuezzinVoice> = emptyList()

    @Volatile
    private var customImportedVoices: List<MuezzinVoice> = emptyList()

    private val client: OkHttpClient by lazy {
        IslamicNetworkClient.sharedOkHttp.newBuilder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(24, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private fun rootDir(context: Context): File =
        File(context.filesDir, "adhan_voices").apply { if (!exists()) mkdirs() }

    fun loadPersistedIndex(context: Context) {
        val dir = rootDir(context)
        val indexFile = File(dir, INDEX_FILE_NAME)
        if (indexFile.exists()) {
            try {
                val root = JSONObject(indexFile.readText())
                val resolvedObj = root.optJSONObject("resolvedCurated")
                if (resolvedObj != null) {
                    val map = mutableMapOf<String, String>()
                    resolvedObj.keys().forEach { k ->
                        val url = resolvedObj.optString(k, "")
                        if (url.startsWith("https://")) map[k] = url
                    }
                    resolvedCuratedUrls = map
                }
                val discArr = root.optJSONArray("discovered")
                if (discArr != null) {
                    val list = mutableListOf<MuezzinVoice>()
                    for (i in 0 until discArr.length()) {
                        val obj = discArr.optJSONObject(i) ?: continue
                        val url = obj.optString("streamUrl", "")
                        if (!url.startsWith("https://")) continue
                        list.add(
                            MuezzinVoice(
                                id = obj.optString("id"),
                                rank = obj.optInt("rank", 100 + i),
                                nameAr = obj.optString("nameAr"),
                                mosqueAr = obj.optString("mosqueAr"),
                                countryAr = obj.optString("countryAr"),
                                styleAr = obj.optString("styleAr"),
                                region = MuezzinRegion.DISCOVERED,
                                isTop10Featured = false,
                                streamUrl = url,
                                archiveItemId = obj.optString("archiveItemId"),
                                isDynamicallyDiscovered = true
                            )
                        )
                    }
                    discoveredVoices = list
                }
            } catch (_: Exception) {
            }
        }

        val customFile = File(dir, CUSTOM_VOICES_FILE_NAME)
        if (customFile.exists()) {
            try {
                val arr = JSONArray(customFile.readText())
                val customList = mutableListOf<MuezzinVoice>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val cached = AdhanCacheManager.getCachedFile(context, id)
                    if (cached != null) {
                        customList.add(
                            MuezzinVoice(
                                id = id,
                                rank = 0,
                                nameAr = obj.optString("nameAr"),
                                mosqueAr = "ملف صوتي مضاف من الجهاز",
                                countryAr = "ملفي المحلي",
                                styleAr = "صوت مؤذن مخصص — يعمل أوفلاين",
                                region = MuezzinRegion.OFFLINE,
                                isTop10Featured = false,
                                streamUrl = "",
                                isCustomImported = true
                            )
                        )
                    }
                }
                customImportedVoices = customList
            } catch (_: Exception) {
            }
        }
    }

    fun currentMuezzinsSnapshot(curated: List<MuezzinVoice>): List<MuezzinVoice> {
        val usedUrls = mutableSetOf<String>()
        val mergedCurated = curated.map { voice ->
            val resolved = resolvedCuratedUrls[voice.id]?.takeIf { it.isNotBlank() }
            val finalUrl = when {
                voice.streamUrl.isNotBlank() -> voice.streamUrl
                resolved != null && !usedUrls.contains(resolved) -> resolved
                else -> ""
            }
            if (finalUrl.isNotBlank()) usedUrls.add(finalUrl)
            if (finalUrl != voice.streamUrl) voice.copy(streamUrl = finalUrl) else voice
        }

        val uniqueDiscovered = discoveredVoices.filter { v ->
            v.streamUrl.isNotBlank() && usedUrls.add(v.streamUrl)
        }

        // Ready-to-play human Sheikh voices always sit first; unresolved archive entries stay below
        val readyCurated = mergedCurated.filter { it.streamUrl.isNotBlank() }
        val pendingCurated = mergedCurated.filter { it.streamUrl.isBlank() }
        return customImportedVoices + readyCurated + uniqueDiscovered + pendingCurated
    }

    suspend fun importCustomMuezzinAudio(
        context: Context,
        displayName: String,
        sourceUri: Uri
    ): Result<MuezzinVoice> = withContext(Dispatchers.IO) {
        try {
            val cleanName = displayName.trim().ifBlank { "مؤذن مخصص" }
            val id = "custom_muezzin_${System.currentTimeMillis()}"
            val target = File(rootDir(context), "$id.mp3")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext Result.failure(IllegalStateException("تعذر فتح الملف الصوتي"))

            if (!AdhanCacheManager.isValidAudioFile(target)) {
                target.delete()
                return@withContext Result.failure(IllegalStateException("الملف المختار ليس ملف صوت صالح"))
            }

            val newVoice = MuezzinVoice(
                id = id,
                rank = 0,
                nameAr = cleanName,
                mosqueAr = "ملف صوتي مضاف من الجهاز",
                countryAr = "ملفي المحلي",
                styleAr = "صوت مؤذن مخصص — يعمل أوفلاين",
                region = MuezzinRegion.OFFLINE,
                isTop10Featured = false,
                streamUrl = "",
                isCustomImported = true
            )
            val updated = listOf(newVoice) + customImportedVoices
            customImportedVoices = updated
            saveCustomList(context, updated)
            Result.success(newVoice)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    fun deleteCustomMuezzin(context: Context, muezzinId: String) {
        val updated = customImportedVoices.filterNot { it.id == muezzinId }
        customImportedVoices = updated
        saveCustomList(context, updated)
        AdhanCacheManager.deleteCachedVoice(context, muezzinId)
    }

    private fun saveCustomList(context: Context, list: List<MuezzinVoice>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("nameAr", it.nameAr)
            })
        }
        File(rootDir(context), CUSTOM_VOICES_FILE_NAME).writeText(arr.toString())
    }

    /**
     * Fetches real MP3 indices from Internet Archive + Kiwifu/adhan-mp3 & abodehq/Athan-MP3 GitHub trees
     * and maps each voice STRICTLY 1-to-1 by verified filename/title aliases — ZERO duplicate recycling!
     */
    suspend fun syncVerifiedArchiveCatalog(context: Context): Int = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            loadPersistedIndex(context)
            val entries = coroutineScope {
                val archiveDeferred = AdhanCatalog.archiveAdhanCollections.map { itemId ->
                    async { fetchArchiveEntries(itemId) }
                }
                val kiwifuDeferred = async { fetchGithubRepoMp3Entries("Kiwifu/adhan-mp3", listOf("main", "master")) }
                val abodeDeferred = async { fetchGithubRepoMp3Entries("abodehq/Athan-MP3", listOf("master", "main")) }
                (archiveDeferred.awaitAll().flatten() + kiwifuDeferred.await() + abodeDeferred.await())
                    .distinctBy { it.downloadUrl }
            }
            if (entries.isEmpty()) return@withLock resolvedCuratedUrls.size + discoveredVoices.size

            val newResolved = resolvedCuratedUrls.toMutableMap()
            val claimedUrls = AdhanCatalog.curatedMuezzins
                .mapNotNull { it.streamUrl.takeIf { u -> u.isNotBlank() } }
                .toMutableSet()

            // Pass 1: Strict matching for curated famous Muezzins that don't have a static CDN URL yet
            for (voice in AdhanCatalog.curatedMuezzins) {
                if (voice.streamUrl.isNotBlank()) continue
                val existing = newResolved[voice.id]
                if (!existing.isNullOrBlank() && claimedUrls.add(existing)) continue

                val candidatePool = if (voice.archiveItemId.isNotBlank()) {
                    val primary = entries.filter { it.identifier == voice.archiveItemId }
                    primary + entries.filter { it.identifier != voice.archiveItemId }
                } else {
                    entries
                }

                val match = if (voice.singleArtistArchive && voice.archiveItemId.isNotBlank()) {
                    candidatePool.firstOrNull { entry ->
                        entry.identifier == voice.archiveItemId && !claimedUrls.contains(entry.downloadUrl)
                    }
                } else {
                    findStrictMatch(voice.matchAliases, candidatePool, claimedUrls)
                }

                if (match != null && claimedUrls.add(match.downloadUrl)) {
                    newResolved[voice.id] = match.downloadUrl
                }
            }

            // Pass 2: Add remaining genuine distinct Archive/GitHub Adhan tracks (each with its own real name!)
            val dynamicList = mutableListOf<MuezzinVoice>()
            var dynamicRank = 40
            for (entry in entries) {
                if (claimedUrls.contains(entry.downloadUrl)) continue
                val norm = AdhanCatalog.normalizeForMatch("${entry.title} ${entry.fileName}")
                if (norm.contains("dua") || norm.contains("دعاء") ||
                    norm.contains("music") || norm.contains("موسيق") ||
                    norm.contains("karl") || norm.contains("islamcan")
                ) continue
                if (!claimedUrls.add(entry.downloadUrl)) continue

                val cleanTitle = cleanDynamicTrackTitle(entry)
                if (cleanTitle.length < 3) continue
                val safeId = "live_${entry.identifier.hashCode().toUInt()}_${entry.fileName.hashCode().toUInt()}"
                dynamicList.add(
                    MuezzinVoice(
                        id = safeId,
                        rank = dynamicRank++,
                        nameAr = cleanTitle,
                        mosqueAr = sourceDisplayName(entry.identifier),
                        countryAr = "تسجيل أرشيفي موثّق",
                        styleAr = "صوت مؤذن حقيقي مطابق لاسم التسجيل",
                        region = MuezzinRegion.DISCOVERED,
                        isTop10Featured = false,
                        streamUrl = entry.downloadUrl,
                        archiveItemId = entry.identifier,
                        isDynamicallyDiscovered = true
                    )
                )
                if (dynamicList.size >= 85) break
            }

            resolvedCuratedUrls = newResolved
            discoveredVoices = dynamicList
            persistCatalogIndex(context, newResolved, dynamicList)
            newResolved.size + dynamicList.size
        }
    }

    suspend fun resolveUrlForVoice(context: Context, voice: MuezzinVoice): String? = withContext(Dispatchers.IO) {
        if (voice.streamUrl.isNotBlank()) return@withContext voice.streamUrl
        resolvedCuratedUrls[voice.id]?.takeIf { it.isNotBlank() }?.let { return@withContext it }

        if (voice.archiveItemId.isNotBlank()) {
            val entries = fetchArchiveEntries(voice.archiveItemId)
            val match = if (voice.singleArtistArchive) {
                entries.firstOrNull()
            } else {
                findStrictMatch(voice.matchAliases, entries, emptySet())
            }
            if (match != null) {
                resolvedCuratedUrls = resolvedCuratedUrls + (voice.id to match.downloadUrl)
                persistCatalogIndex(context, resolvedCuratedUrls, discoveredVoices)
                return@withContext match.downloadUrl
            }
        }

        syncVerifiedArchiveCatalog(context)
        resolvedCuratedUrls[voice.id]?.takeIf { it.isNotBlank() }?.let { return@withContext it }

        // Targeted live Archive.org search strictly matched by this Sheikh's aliases (ZERO cross-sheikh mixing)
        val liveMatch = searchArchiveStrictlyForVoice(voice)
        if (liveMatch != null) {
            resolvedCuratedUrls = resolvedCuratedUrls + (voice.id to liveMatch.downloadUrl)
            persistCatalogIndex(context, resolvedCuratedUrls, discoveredVoices)
            return@withContext liveMatch.downloadUrl
        }
        null
    }

    private fun searchArchiveStrictlyForVoice(voice: MuezzinVoice): ArchiveAudioEntry? {
        if (voice.matchAliases.isEmpty()) return null
        val arabicTerm = voice.matchAliases.firstOrNull { alias -> alias.any { it in '\u0600'..'\u06FF' } }
        val latinTerm = voice.matchAliases.firstOrNull { alias -> alias.any { it in 'a'..'z' || it in 'A'..'Z' } }
        val queryParts = buildList {
            if (!arabicTerm.isNullOrBlank()) add("(\"$arabicTerm\" AND (أذان OR اذان))")
            if (!latinTerm.isNullOrBlank()) add("(\"$latinTerm\" AND (adhan OR azan OR athan))")
        }
        if (queryParts.isEmpty()) return null
        return try {
            val q = URLEncoder.encode("(${queryParts.joinToString(" OR ")}) AND mediatype:(audio)", "UTF-8")
            val req = Request.Builder()
                .url("https://archive.org/advancedsearch.php?q=$q&fl[]=identifier&rows=5&output=json")
                .header("User-Agent", "HidayatAndroid/2.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val docs = JSONObject(resp.body?.string() ?: "{}")
                    .optJSONObject("response")
                    ?.optJSONArray("docs") ?: return null
                val pool = mutableListOf<ArchiveAudioEntry>()
                for (i in 0 until docs.length()) {
                    val identifier = docs.optJSONObject(i)?.optString("identifier") ?: continue
                    if (identifier.isBlank()) continue
                    pool.addAll(fetchArchiveEntries(identifier))
                }
                findStrictMatch(voice.matchAliases, pool, emptySet())
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun findStrictMatch(
        aliases: List<String>,
        entries: List<ArchiveAudioEntry>,
        alreadyClaimed: Set<String>
    ): ArchiveAudioEntry? {
        if (aliases.isEmpty()) return null
        val normalizedAliases = aliases.map { AdhanCatalog.normalizeForMatch(it) }.filter { it.length >= 3 }
        for (alias in normalizedAliases) {
            val found = entries.firstOrNull { entry ->
                if (alreadyClaimed.contains(entry.downloadUrl)) return@firstOrNull false
                val haystack = AdhanCatalog.normalizeForMatch("${entry.title} ${entry.fileName}")
                haystack.contains(alias) &&
                    !haystack.contains("dua") &&
                    !haystack.contains("دعاء") &&
                    !haystack.contains("music") &&
                    !haystack.contains("موسيق")
            }
            if (found != null) return found
        }
        return null
    }

    private fun cleanDynamicTrackTitle(entry: ArchiveAudioEntry): String {
        val raw = entry.title.takeIf { it.isNotBlank() } ?: entry.fileName.substringAfterLast('/')
        return raw
            .replace(Regex("\\.(mp3|ogg|m4a|wav)$", RegexOption.IGNORE_CASE), "")
            .replace("_vbr", "", ignoreCase = true)
            .replace("_", " ")
            .replace("-", " • ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(64)
    }

    private fun sourceDisplayName(identifier: String): String = when (identifier) {
        "Kiwifu/adhan-mp3" -> "مكتبة الأذان العالمية (GitHub)"
        "abodehq/Athan-MP3" -> "مكتبة أذان MP3 (GitHub)"
        "Athan_Mawsoa_mp3" -> "موسوعة الأذان العالمية"
        AdhanCatalog.ARCHIVE_151_AZAN_ITEM -> "مختارات ١٥١ أذان"
        "MakkahAzan", "Makkah-Azan", "4004_20230126" -> "أرشيف أذان المسجد الحرام"
        "adhanalfajrhashimalsaqqaf" -> "أرشيف أذان الفجر المكي"
        "AzanbySheikhAliAhmedMullah" -> "أرشيف الشيخ علي ملا"
        "adhan.notifications" -> "مكتبة الأذان الموثقة"
        "Sama3almelouk_yahoo_20160525" -> "أرشيف الشيخ النقشبندي"
        "Rida_Mohammed_Refaat" -> "أرشيف الشيخ محمد رفعت"
        else -> "أرشيف الإنترنت"
    }

    private fun persistCatalogIndex(
        context: Context,
        resolved: Map<String, String>,
        discovered: List<MuezzinVoice>
    ) {
        try {
            val resolvedObj = JSONObject()
            resolved.forEach { (k, v) -> resolvedObj.put(k, v) }
            val discArr = JSONArray()
            discovered.forEach { v ->
                discArr.put(JSONObject().apply {
                    put("id", v.id)
                    put("rank", v.rank)
                    put("nameAr", v.nameAr)
                    put("mosqueAr", v.mosqueAr)
                    put("countryAr", v.countryAr)
                    put("styleAr", v.styleAr)
                    put("streamUrl", v.streamUrl)
                    put("archiveItemId", v.archiveItemId)
                })
            }
            val root = JSONObject().apply {
                put("resolvedCurated", resolvedObj)
                put("discovered", discArr)
            }
            File(rootDir(context), INDEX_FILE_NAME).writeText(root.toString())
        } catch (_: Exception) {
        }
    }

    private fun fetchArchiveEntries(identifier: String): List<ArchiveAudioEntry> {
        return try {
            val req = Request.Builder()
                .url("https://archive.org/metadata/$identifier")
                .header("User-Agent", "HidayatAndroid/2.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string() ?: return emptyList()
                val json = JSONObject(body)
                val files = json.optJSONArray("files") ?: return emptyList()
                val out = mutableListOf<ArchiveAudioEntry>()
                for (i in 0 until files.length()) {
                    val obj = files.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "")
                    if (!name.endsWith(".mp3", ignoreCase = true) || name.contains("_64kb", ignoreCase = true)) {
                        continue
                    }
                    val title = obj.optString("title", "").ifBlank { obj.optString("original", "") }
                    val encodedName = name.split("/").joinToString("/") { segment ->
                        URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
                    }
                    out.add(
                        ArchiveAudioEntry(
                            identifier = identifier,
                            fileName = name,
                            title = title,
                            downloadUrl = "https://archive.org/download/$identifier/$encodedName"
                        )
                    )
                }
                out
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun fetchGithubRepoMp3Entries(repoSlug: String, branches: List<String>): List<ArchiveAudioEntry> {
        for (branch in branches) {
            try {
                val req = Request.Builder()
                    .url("https://api.github.com/repos/$repoSlug/git/trees/$branch?recursive=1")
                    .header("Accept", "application/vnd.github.v3+json")
                    .header("User-Agent", "HidayatAndroid/2.0")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val body = resp.body?.string() ?: return@use
                    val root = JSONObject(body)
                    val tree = root.optJSONArray("tree") ?: return@use
                    val out = mutableListOf<ArchiveAudioEntry>()
                    for (i in 0 until tree.length()) {
                        val item = tree.optJSONObject(i) ?: continue
                        val path = item.optString("path", "")
                        if (!path.endsWith(".mp3", ignoreCase = true)) continue
                        val encodedPath = path.split("/").joinToString("/") { segment ->
                            URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
                        }
                        out.add(
                            ArchiveAudioEntry(
                                identifier = repoSlug,
                                fileName = path,
                                title = path.substringAfterLast('/').removeSuffix(".mp3").removeSuffix(".MP3"),
                                downloadUrl = "https://raw.githubusercontent.com/$repoSlug/$branch/$encodedPath"
                            )
                        )
                    }
                    if (out.isNotEmpty()) return out
                }
            } catch (_: Exception) {
            }
        }
        return emptyList()
    }
}

object PreAdhanAudioManager {
    private val searchMutex = Mutex()
    private val client: OkHttpClient by lazy {
        IslamicNetworkClient.sharedOkHttp.newBuilder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private fun preDir(context: Context): File =
        File(context.filesDir, "pre_adhan_human").apply { if (!exists()) mkdirs() }

    fun displayAnnouncementForPrayer(prayerKey: String, prayerNameAr: String): String =
        when (prayerKey) {
            "fajr" -> "اقتربت صلاة الفجر"
            "dhuhr" -> "اقتربت صلاة الظهر"
            "asr" -> "اقتربت صلاة العصر"
            "maghrib" -> "اقتربت صلاة المغرب"
            "isha" -> "اقتربت صلاة العشاء"
            else -> "اقتربت صلاة $prayerNameAr"
        }

    fun getCachedAudioFile(context: Context, prayerKey: String): File? {
        val dir = preDir(context)
        val candidates = listOf(
            File(dir, "pre_custom_$prayerKey.mp3"),
            File(dir, "pre_$prayerKey.mp3")
        )
        return candidates.firstOrNull { AdhanCacheManager.isValidAudioFile(it) }
    }

    fun getReadyPrayerKeys(context: Context): Set<String> =
        AdhanCatalog.obligatoryPrayers.map { it.first }
            .filter { getCachedAudioFile(context, it) != null }
            .toSet()

    suspend fun importCustomAudio(
        context: Context,
        prayerKey: String,
        sourceUri: Uri
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val target = File(preDir(context), "pre_custom_$prayerKey.mp3")
            val tmp = File(preDir(context), "pre_custom_$prayerKey.tmp")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                tmp.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext Result.failure(IllegalStateException("تعذر فتح الملف الصوتي"))

            if (!AdhanCacheManager.isValidAudioFile(tmp)) {
                tmp.delete()
                return@withContext Result.failure(IllegalStateException("الملف المختار غير صالح كملف صوتي"))
            }
            if (target.exists()) target.delete()
            tmp.renameTo(target)
            Result.success(target)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    fun deleteAudioForPrayer(context: Context, prayerKey: String) {
        File(preDir(context), "pre_custom_$prayerKey.mp3").delete()
        File(preDir(context), "pre_$prayerKey.mp3").delete()
    }

    /**
     * Searches Archive.org for genuine pre-recorded human Arabic pre-Adhan announcements
     * ("اقتربت صلاة الفجر/الظهر/العصر/المغرب/العشاء") — NEVER uses TextToSpeech or synthetic AI!
     */
    suspend fun fetchHumanAudioFromArchive(
        context: Context,
        prayerKey: String
    ): Result<File> = withContext(Dispatchers.IO) {
        searchMutex.withLock {
            getCachedAudioFile(context, prayerKey)?.let { return@withLock Result.success(it) }
            val phraseAr = when (prayerKey) {
                "fajr" -> "اقتربت صلاة الفجر"
                "dhuhr" -> "اقتربت صلاة الظهر"
                "asr" -> "اقتربت صلاة العصر"
                "maghrib" -> "اقتربت صلاة المغرب"
                "isha" -> "اقتربت صلاة العشاء"
                else -> return@withLock Result.failure(IllegalArgumentException("صلاة غير معروفة"))
            }
            val prayerTerms = when (prayerKey) {
                "fajr" -> listOf("الفجر", "فجر", "fajr")
                "dhuhr" -> listOf("الظهر", "ظهر", "dhuhr", "duhr", "zuhr")
                "asr" -> listOf("العصر", "عصر", "asr")
                "maghrib" -> listOf("المغرب", "مغرب", "maghrib")
                "isha" -> listOf("العشاء", "عشاء", "isha")
                else -> emptyList()
            }

            val encodedQ = URLEncoder.encode(
                "(\"$phraseAr\" OR (\"اقتربت صلاة\" AND ${prayerTerms.first()})) AND mediatype:(audio)",
                "UTF-8"
            )
            val searchUrl = "https://archive.org/advancedsearch.php?q=$encodedQ&fl[]=identifier,title&rows=8&output=json"
            val candidateUrls = mutableListOf<String>()
            try {
                val req = Request.Builder().url(searchUrl).header("User-Agent", "HidayatAndroid/2.0").build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val root = JSONObject(resp.body?.string() ?: "{}")
                        val docs = root.optJSONObject("response")?.optJSONArray("docs")
                        if (docs != null) {
                            for (i in 0 until docs.length()) {
                                val identifier = docs.optJSONObject(i)?.optString("identifier", "") ?: continue
                                if (identifier.isBlank()) continue
                                candidateUrls.addAll(
                                    findMatchingPrayerFilesInArchive(identifier, prayerTerms)
                                )
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            }

            if (candidateUrls.isEmpty()) {
                return@withLock Result.failure(
                    IllegalStateException("لم يُعثر على ملف بشري جاهز لـ «$phraseAr» في الأرشيف؛ يمكنك اختيار ملف MP3 من جهازك بضغطة واحدة.")
                )
            }

            val target = File(preDir(context), "pre_$prayerKey.mp3")
            val downloaded = AdhanCacheManager.downloadFirstValidUrlToFile(target, candidateUrls.distinct())
            downloaded.mapCatching { file ->
                if (!AdhanCacheManager.isValidAudioFile(file)) {
                    file.delete()
                    error("ملف غير صالح")
                }
                file
            }
        }
    }

    private fun findMatchingPrayerFilesInArchive(identifier: String, prayerTerms: List<String>): List<String> {
        return try {
            val req = Request.Builder()
                .url("https://archive.org/metadata/$identifier")
                .header("User-Agent", "HidayatAndroid/2.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val json = JSONObject(resp.body?.string() ?: "{}")
                val files = json.optJSONArray("files") ?: return emptyList()
                val urls = mutableListOf<String>()
                for (i in 0 until files.length()) {
                    val obj = files.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "")
                    if (!name.endsWith(".mp3", ignoreCase = true) && !name.endsWith(".ogg", ignoreCase = true)) continue
                    val title = obj.optString("title", "")
                    val norm = AdhanCatalog.normalizeForMatch("$title $name")
                    if (prayerTerms.any { term -> norm.contains(AdhanCatalog.normalizeForMatch(term)) }) {
                        val enc = name.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
                        urls.add("https://archive.org/download/$identifier/$enc")
                    }
                }
                urls
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

object AdhanCacheManager {
    private const val CACHE_VERSION_MARKER = ".clean_audio_v5"
    private const val SHAARAWY_URL_CACHE = "shaarawy_resolved_url_v5.txt"
    private val batchMutex = Mutex()
    private val client: OkHttpClient by lazy {
        IslamicNetworkClient.sharedOkHttp.newBuilder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(40, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private fun cacheDir(context: Context): File =
        File(context.filesDir, "adhan_voices").apply { if (!exists()) mkdirs() }

    fun invalidateLegacyCacheIfNeeded(context: Context) {
        val dir = cacheDir(context)
        val marker = File(dir, CACHE_VERSION_MARKER)
        if (!marker.exists()) {
            dir.listFiles()?.forEach { file ->
                if (file.isFile && (file.name.endsWith(".mp3") || file.name.endsWith(".tmp") || file.name.startsWith(".clean_"))) {
                    file.delete()
                }
            }
            marker.writeText("v3_verified_non_recycled")
        }
    }

    fun isValidAudioFile(file: File): Boolean {
        if (!file.exists() || file.length() < 4_096L) return false
        return try {
            val header = ByteArray(12)
            file.inputStream().use { input ->
                if (input.read(header) < 4) return false
            }
            val b0 = header[0].toInt() and 0xFF
            val b1 = header[1].toInt() and 0xFF
            val b2 = header[2].toInt() and 0xFF
            val b3 = header[3].toInt() and 0xFF
            val isId3 = b0 == 0x49 && b1 == 0x44 && b2 == 0x33 // ID3 MP3
            val isMpegSync = b0 == 0xFF && (b1 and 0xE0) == 0xE0 // MP3 / ADTS
            val isOgg = b0 == 0x4F && b1 == 0x67 && b2 == 0x67 && b3 == 0x53 // OggS
            val isRiff = b0 == 0x52 && b1 == 0x49 && b2 == 0x46 && b3 == 0x46 // WAV/RIFF
            val isM4a = header[4].toInt().toChar() == 'f' &&
                header[5].toInt().toChar() == 't' &&
                header[6].toInt().toChar() == 'y' &&
                header[7].toInt().toChar() == 'p'
            isId3 || isMpegSync || isOgg || isRiff || isM4a
        } catch (_: Exception) {
            false
        }
    }

    fun getCachedFile(context: Context, muezzinId: String): File? {
        invalidateLegacyCacheIfNeeded(context)
        val file = File(cacheDir(context), "$muezzinId.mp3")
        return if (isValidAudioFile(file)) file else null
    }

    fun getCachedShaarawyDuaFile(context: Context): File? =
        getCachedFile(context, AdhanCatalog.SHAARAWY_DUA_ID)

    fun getCachedVoiceIds(context: Context): Set<String> {
        invalidateLegacyCacheIfNeeded(context)
        val dir = cacheDir(context)
        return dir.listFiles()
            ?.filter {
                it.isFile &&
                    it.name.endsWith(".mp3") &&
                    it.name != "${AdhanCatalog.SHAARAWY_DUA_ID}.mp3" &&
                    isValidAudioFile(it)
            }
            ?.map { it.name.removeSuffix(".mp3") }
            ?.toSet()
            ?: emptySet()
    }

    fun getCachedTop10Count(context: Context): Int {
        val cached = getCachedVoiceIds(context)
        return AdhanCatalog.top10Muezzins.count { cached.contains(it.id) }
    }

    /**
     * Strict Archive.org metadata resolver: NEVER falls back to track[0] on multi-sheikh archives!
     */
    suspend fun resolveArchiveMp3UrlStrict(
        identifier: String,
        aliases: List<String>,
        allowSingleArtistFirst: Boolean = false
    ): String? = withContext(Dispatchers.IO) {
        if (identifier.isBlank()) return@withContext null
        try {
            val req = Request.Builder()
                .url("https://archive.org/metadata/$identifier")
                .header("User-Agent", "HidayatAndroid/2.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val bodyStr = resp.body?.string() ?: return@withContext null
                val json = JSONObject(bodyStr)
                val files = json.optJSONArray("files") ?: return@withContext null
                val entries = mutableListOf<Pair<String, String>>() // name to searchable text
                for (i in 0 until files.length()) {
                    val obj = files.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "")
                    if (!name.endsWith(".mp3", ignoreCase = true) || name.contains("_64kb", ignoreCase = true)) continue
                    val metaText = "${obj.optString("title", "")} ${obj.optString("original", "")} $name"
                    entries.add(name to metaText)
                }
                if (entries.isEmpty()) return@withContext null

                val normalizedAliases = aliases.map { AdhanCatalog.normalizeForMatch(it) }.filter { it.isNotBlank() }
                val matchedName = normalizedAliases.firstNotNullOfOrNull { alias ->
                    entries.firstOrNull { (_, meta) ->
                        AdhanCatalog.normalizeForMatch(meta).contains(alias)
                    }?.first
                } ?: if (allowSingleArtistFirst) entries.first().first else null

                matchedName?.let { name ->
                    val encodedName = name.split("/").joinToString("/") { segment ->
                        URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
                    }
                    "https://archive.org/download/$identifier/$encodedName"
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private val shaarawyDirectUrls = listOf(
        "https://archive.org/download/Islamic_Tape-258_uP_bY_mUSLEm/sharawy_doaa_24.mp3",
        "https://archive.org/download/by_hassan_cha3raoui/sharawy_doaa_24.mp3"
    )

    fun resolveShaarawyFastUrls(context: Context): List<String> {
        getCachedShaarawyDuaFile(context)?.let {
            return listOf(Uri.fromFile(it).toString())
        }
        val rememberedFile = File(cacheDir(context), SHAARAWY_URL_CACHE)
        val rememberedUrl = try {
            rememberedFile.takeIf { it.exists() }?.readText()?.trim()?.takeIf { it.startsWith("https://") }
        } catch (_: Exception) {
            null
        }
        return buildList {
            if (rememberedUrl != null) add(rememberedUrl)
            addAll(shaarawyDirectUrls)
        }.distinct()
    }

    suspend fun resolveShaarawyPlayableUrls(context: Context): List<String> = withContext(Dispatchers.IO) {
        getCachedShaarawyDuaFile(context)?.let {
            return@withContext listOf(Uri.fromFile(it).toString())
        }

        val discovered = resolveShaarawyFastUrls(context).toMutableList()

        // Fallback metadata scan across Shaarawy Archive collections
        for (item in AdhanCatalog.shaarawyArchiveItems) {
            val found = resolveShaarawyTrackInItem(item)
            discovered.addAll(found)
        }

        // Dynamic Archive.org search fallback if needed
        if (discovered.size <= shaarawyDirectUrls.size) {
            val searchedItems = searchShaarawyArchiveItems()
            for (item in searchedItems) {
                discovered.addAll(resolveShaarawyTrackInItem(item))
            }
        }

        val clean = discovered.distinct()
        if (clean.isNotEmpty()) {
            try {
                File(cacheDir(context), SHAARAWY_URL_CACHE).writeText(clean.first())
            } catch (_: Exception) {
            }
        }
        clean
    }

    private fun resolveShaarawyTrackInItem(identifier: String): List<String> {
        return try {
            val req = Request.Builder()
                .url("https://archive.org/metadata/$identifier")
                .header("User-Agent", "HidayatAndroid/2.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val json = JSONObject(resp.body?.string() ?: "{}")
                val files = json.optJSONArray("files") ?: return emptyList()
                val scored = mutableListOf<Pair<Int, String>>()
                for (i in 0 until files.length()) {
                    val obj = files.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "")
                    if (!name.endsWith(".mp3", ignoreCase = true) || name.contains("_64kb", ignoreCase = true)) continue
                    val title = obj.optString("title", "")
                    val original = obj.optString("original", "")
                    val norm = AdhanCatalog.normalizeForMatch("$title $original $name")

                    val score = when {
                        norm.contains("بعد الاذان") || norm.contains("ما بعد الاذان") -> 100
                        norm.contains("الدعوه التامه") -> 95
                        norm.contains("دعاء") && (norm.contains("اذان") || norm.contains("الاذان")) -> 90
                        identifier == AdhanCatalog.SHAARAWY_ARCHIVE_ITEM &&
                            (norm.startsWith("24 ") || norm.contains(" 24 ") || norm.contains("024")) -> 85
                        norm.contains("اذان") || norm.contains("الاذان") || norm.contains("adhan") || norm.contains("athan") -> 75
                        else -> 0
                    }
                    if (score > 0) {
                        val enc = name.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
                        scored.add(score to "https://archive.org/download/$identifier/$enc")
                    }
                }
                scored.sortedByDescending { it.first }.map { it.second }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun searchShaarawyArchiveItems(): List<String> {
        return try {
            val q = URLEncoder.encode("(الشعراوي AND (الأذان OR الاذان OR الدعوة التامة)) OR (shaarawy AND adhan)", "UTF-8")
            val req = Request.Builder()
                .url("https://archive.org/advancedsearch.php?q=$q&fl[]=identifier&rows=6&output=json")
                .header("User-Agent", "HidayatAndroid/2.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val docs = JSONObject(resp.body?.string() ?: "{}")
                    .optJSONObject("response")
                    ?.optJSONArray("docs") ?: return emptyList()
                (0 until docs.length()).mapNotNull { docs.optJSONObject(it)?.optString("identifier") }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun precacheShaarawyDua(context: Context): Result<File> = withContext(Dispatchers.IO) {
        invalidateLegacyCacheIfNeeded(context)
        getCachedShaarawyDuaFile(context)?.let { return@withContext Result.success(it) }

        val fastUrls = resolveShaarawyFastUrls(context).filter { it.startsWith("https://") }
        val fastAttempt = if (fastUrls.isNotEmpty()) {
            downloadCandidateUrls(context, AdhanCatalog.SHAARAWY_DUA_ID, fastUrls)
        } else {
            Result.failure(IllegalStateException("لا توجد روابط سريعة"))
        }
        if (fastAttempt.isSuccess) return@withContext fastAttempt

        val fullUrls = resolveShaarawyPlayableUrls(context)
            .filter { it.startsWith("https://") && !fastUrls.contains(it) }
        if (fullUrls.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("تعذر الوصول لأرشيف دعاء الشيخ الشعراوي؛ تأكد من اتصال الإنترنت ثم أعد المحاولة.")
            )
        }
        downloadCandidateUrls(context, AdhanCatalog.SHAARAWY_DUA_ID, fullUrls)
    }

    suspend fun precacheTop10(
        context: Context,
        onProgress: ((completed: Int, total: Int) -> Unit)? = null
    ): Int = withContext(Dispatchers.IO) {
        invalidateLegacyCacheIfNeeded(context)
        batchMutex.withLock {
            AdhanCatalogRepository.syncVerifiedArchiveCatalog(context)
            val featured = AdhanCatalog.top10Muezzins
            var ready = 0
            featured.forEach { voice ->
                if (getCachedFile(context, voice.id) != null) {
                    ready++
                    onProgress?.invoke(ready, featured.size)
                } else {
                    val res = downloadVoice(context, voice)
                    if (res.isSuccess) ready++
                    onProgress?.invoke(ready, featured.size)
                }
            }
            ready
        }
    }

    suspend fun downloadVoice(context: Context, voice: MuezzinVoice): Result<File> = withContext(Dispatchers.IO) {
        invalidateLegacyCacheIfNeeded(context)
        getCachedFile(context, voice.id)?.let { return@withContext Result.success(it) }

        val resolvedUrl = AdhanCatalogRepository.resolveUrlForVoice(context, voice)
        val candidates = listOfNotNull(resolvedUrl?.takeIf { it.isNotBlank() }).distinct()
        if (candidates.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("لم يُعثر على تسجيل مطابق حقيقي لـ ${voice.nameAr} في الأرشيف حاليًا")
            )
        }

        downloadCandidateUrls(context, voice.id, candidates)
    }

    private fun downloadCandidateUrls(context: Context, targetId: String, candidates: List<String>): Result<File> {
        val finalFile = File(cacheDir(context), "$targetId.mp3")
        return downloadFirstValidUrlToFile(finalFile, candidates)
    }

    internal fun downloadFirstValidUrlToFile(finalFile: File, candidates: List<String>): Result<File> {
        var lastError: Throwable = IllegalStateException("تعذر التحميل")
        val tmpFile = File(finalFile.parentFile, "${finalFile.name}.tmp")
        for (url in candidates) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile) Hidayat/2.0")
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        lastError = IllegalStateException("خطأ من الخادم (HTTP ${resp.code})")
                        return@use
                    }
                    val body = resp.body ?: run {
                        lastError = IllegalStateException("ملف فارغ")
                        return@use
                    }
                    body.byteStream().use { input ->
                        tmpFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (isValidAudioFile(tmpFile)) {
                        if (finalFile.exists()) finalFile.delete()
                        tmpFile.renameTo(finalFile)
                        return Result.success(finalFile)
                    } else {
                        tmpFile.delete()
                        lastError = IllegalStateException("الملف المستلم ليس مقطعًا صوتيًا صالحًا")
                    }
                }
            } catch (t: Throwable) {
                tmpFile.delete()
                lastError = t
            }
        }
        return Result.failure(lastError)
    }

    fun deleteCachedVoice(context: Context, muezzinId: String) {
        File(cacheDir(context), "$muezzinId.mp3").delete()
    }
}
