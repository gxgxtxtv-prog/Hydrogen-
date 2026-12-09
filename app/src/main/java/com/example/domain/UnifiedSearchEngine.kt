package com.example.domain

import com.example.data.AzkarCategory
import com.example.data.DhikrEntity
import com.example.data.NameOfAllah
import com.example.data.QuranAyah
import com.example.data.QuranSeedData
import com.example.data.QuranSurah

enum class UnifiedSearchScope(val arabicLabel: String) {
    ALL("الكل"),
    QURAN("القرآن الكريم"),
    LIBRARY("المكتبة"),
    AZKAR("الأذكار"),
    NAMES("الأسماء الحسنى")
}

sealed interface UnifiedSearchTarget {
    data class OpenSurahPage(val surahId: Int, val startPage: Int) : UnifiedSearchTarget
    data class OpenBook(val bookId: String) : UnifiedSearchTarget
    data class OpenAzkarCategory(val categoryId: Int, val dhikrId: Int) : UnifiedSearchTarget
    data class OpenNameOfAllah(val number: Int) : UnifiedSearchTarget
    data class OpenUtility(val routeKey: String) : UnifiedSearchTarget // "qibla", "adhan", "radio", "khatma", "zakat", "hijri"
}

data class UnifiedSearchHit(
    val id: String,
    val scope: UnifiedSearchScope,
    val badge: String,
    val title: String,
    val subtitle: String,
    val snippet: String,
    val relevanceScore: Int,
    val target: UnifiedSearchTarget
)

data class RemoteQuranSearchMatch(
    val globalAyahId: Int,
    val surahId: Int,
    val surahName: String,
    val ayahNumber: Int,
    val text: String
)

object UnifiedSearchEngine {

    private data class QuranLandmark(
        val id: String,
        val title: String,
        val keywords: List<String>,
        val surahId: Int,
        val ayahNumber: Int,
        val page: Int,
        val snippet: String
    )

    private data class UtilityIntent(
        val id: String,
        val title: String,
        val subtitle: String,
        val badge: String,
        val routeKey: String,
        val keywords: List<String>
    )

    private val quranLandmarks = listOf(
        QuranLandmark(
            id = "landmark_kursi",
            title = "آية الكرسي — سورة البقرة (٢٥٥)",
            keywords = listOf("ايه الكرسي", "آية الكرسي", "الكرسي", "الله لا اله الا هو الحي القيوم"),
            surahId = 2,
            ayahNumber = 255,
            page = 42,
            snippet = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ"
        ),
        QuranLandmark(
            id = "landmark_baqarah_end",
            title = "خواتيم سورة البقرة (٢٨٥ - ٢٨٦)",
            keywords = listOf("خواتيم البقره", "اواخر البقره", "امن الرسول", "آمن الرسول", "لا يكلف الله نفسا الا وسعها"),
            surahId = 2,
            ayahNumber = 285,
            page = 49,
            snippet = "آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهِ وَالْمُؤْمِنُونَ"
        ),
        QuranLandmark(
            id = "landmark_nur",
            title = "آية النور — سورة النور (٣٥)",
            keywords = listOf("ايه النور", "الله نور السماوات والارض", "مشكاة", "زيتونة"),
            surahId = 24,
            ayahNumber = 35,
            page = 354,
            snippet = "اللَّهُ نُورُ السَّمَاوَاتِ وَالْأَرْضِ ۚ مَثَلُ نُورِهِ كَمِشْكَاةٍ فِيهَا مِصْبَاحٌ"
        ),
        QuranLandmark(
            id = "landmark_dua",
            title = "آية الدعاء والقرب — سورة البقرة (١٨٦)",
            keywords = listOf("واذا سالك عبادي", "فاني قريب", "اجيب دعوة الداع"),
            surahId = 2,
            ayahNumber = 186,
            page = 28,
            snippet = "وَإِذَا سَأَلَكَ عِبَادِي عَنِّي فَإِنِّي قَرِيبٌ ۖ أُجِيبُ دَعْوَةَ الدَّاعِ إِذَا دَعَانِ"
        ),
        QuranLandmark(
            id = "landmark_hashr_end",
            title = "أواخر سورة الحشر (٢٢ - ٢٤)",
            keywords = listOf("اواخر الحشر", "خواتيم الحشر", "لو انزلنا هذا القران", "هو الله الذي لا اله الا هو عالم الغيب"),
            surahId = 59,
            ayahNumber = 22,
            page = 548,
            snippet = "هُوَ اللَّهُ الَّذِي لَا إِلَٰهَ إِلَّا هُوَ ۖ عَالِمُ الْغَيْبِ وَالشَّهَادَةِ"
        ),
        QuranLandmark(
            id = "landmark_muawwidhat",
            title = "المعوذات وسورة الإخلاص",
            keywords = listOf("المعوذات", "المعوذتين", "قل هو الله احد", "قل اعوذ برب الفلق", "قل اعوذ برب الناس"),
            surahId = 112,
            ayahNumber = 1,
            page = 604,
            snippet = "الإخلاص والفلق والناس — صفحة ٦٠٤"
        )
    )

    private val utilityIntents = listOf(
        UtilityIntent(
            id = "util_qibla",
            title = "بوصلة القبلة والمسافة إلى الكعبة",
            subtitle = "تحديد اتجاه القبلة بالبوصلة الحية والـ GPS",
            badge = "أداة فورية",
            routeKey = "qibla",
            keywords = listOf("قبله", "اتجاه القبله", "الكعبه", "بوصله")
        ),
        UtilityIntent(
            id = "util_adhan",
            title = "مواقيت الصلاة وأصوات المؤذنين",
            subtitle = "الجدول اليومي والشهري، التنبيه المسبق، ودعاء الشعراوي",
            badge = "أداة فورية",
            routeKey = "adhan",
            keywords = listOf("اذان", "مواقيت", "صلاه", "شعراوي", "اقامه", "متي الصلاه")
        ),
        UtilityIntent(
            id = "util_khatma",
            title = "مخطط الختمة والورد اليومي",
            subtitle = "ضبط خطة ١٥ أو ٣٠ أو ٦٠ أو ٩٠ يومًا ومتابعة السلسلة",
            badge = "خطة عبادة",
            routeKey = "khatma",
            keywords = listOf("ختمه", "ورد", "جدول القران", "سلسله التلاوه")
        ),
        UtilityIntent(
            id = "util_radio",
            title = "إذاعة القرآن الكريم والبث المباشر",
            subtitle = "إذاعة القاهرة ومحطات التلاوة المباشرة",
            badge = "بث مباشر",
            routeKey = "radio",
            keywords = listOf("اذاعه", "راديو", "بث مباشر")
        ),
        UtilityIntent(
            id = "util_zakat",
            title = "حاسبة الزكاة الشرعية",
            subtitle = "حساب نصاب المال والذهب والمدخرات",
            badge = "أداة فورية",
            routeKey = "zakat",
            keywords = listOf("زكاه", "نصاب", "حاسبه الزكاه")
        ),
        UtilityIntent(
            id = "util_hijri",
            title = "التقويم الهجري والأيام البيض",
            subtitle = "تاريخ اليوم الهجري والمناسبات الإسلامية",
            badge = "أداة فورية",
            routeKey = "hijri",
            keywords = listOf("هجري", "تقويم", "الايام البيض", "رمضان")
        )
    )

    fun search(
        rawQuery: String,
        scope: UnifiedSearchScope = UnifiedSearchScope.ALL,
        surahs: List<QuranSurah> = QuranSeedData.allSurahsMetadata,
        cachedAyahs: List<QuranAyah> = emptyList(),
        books: List<IslamicBook> = emptyList(),
        azkarCategories: List<AzkarCategory> = emptyList(),
        azkar: List<DhikrEntity> = emptyList(),
        namesOfAllah: List<NameOfAllah> = emptyList(),
        maxResults: Int = 50
    ): List<UnifiedSearchHit> {
        val normQuery = ArabicSearchNormalizer.normalize(rawQuery)
        if (normQuery.length < 2 && rawQuery.trim().toIntOrNull() == null) {
            return emptyList()
        }

        val hits = ArrayList<UnifiedSearchHit>(64)
        val catNames = azkarCategories.associate { it.id to it.name }
        val surahNames = surahs.associate { it.id to it.name }

        if (scope == UnifiedSearchScope.ALL && normQuery.length >= 2) {
            for (u in utilityIntents) {
                val matched = u.keywords.any { ArabicSearchNormalizer.normalize(it).contains(normQuery) || normQuery.contains(ArabicSearchNormalizer.normalize(it)) }
                if (matched) {
                    hits.add(
                        UnifiedSearchHit(
                            id = u.id,
                            scope = UnifiedSearchScope.ALL,
                            badge = u.badge,
                            title = u.title,
                            subtitle = "انتقال سريع داخل هداية",
                            snippet = u.subtitle,
                            relevanceScore = 118,
                            target = UnifiedSearchTarget.OpenUtility(u.routeKey)
                        )
                    )
                }
            }
        }

        if (scope == UnifiedSearchScope.ALL || scope == UnifiedSearchScope.QURAN) {
            if (normQuery.length >= 2) {
                for (lm in quranLandmarks) {
                    val matched = lm.keywords.any {
                        val nk = ArabicSearchNormalizer.normalize(it)
                        nk.contains(normQuery) || normQuery.contains(nk)
                    }
                    if (matched) {
                        hits.add(
                            UnifiedSearchHit(
                                id = lm.id,
                                scope = UnifiedSearchScope.QURAN,
                                badge = "موضع مشهور • ص ${lm.page}",
                                title = lm.title,
                                subtitle = "الآية ${lm.ayahNumber} — افتح في المصحف المصوّر",
                                snippet = lm.snippet,
                                relevanceScore = 117,
                                target = UnifiedSearchTarget.OpenSurahPage(lm.surahId, lm.page)
                            )
                        )
                    }
                }
            }

            val numericQuery = rawQuery.trim().toIntOrNull()
            for (surah in surahs) {
                val normAr = ArabicSearchNormalizer.normalize(surah.name)
                val normEn = surah.englishName.lowercase().trim()
                val score = when {
                    numericQuery == surah.id -> 120
                    normAr == normQuery || normEn == normQuery -> 115
                    normAr.startsWith(normQuery) -> 95
                    normAr.contains(normQuery) || normEn.contains(normQuery) -> 80
                    else -> 0
                }
                if (score > 0) {
                    val startPage = QuranSeedData.startPageForSurah(surah.id)
                    hits.add(
                        UnifiedSearchHit(
                            id = "surah_${surah.id}",
                            scope = UnifiedSearchScope.QURAN,
                            badge = "سورة ${surah.id}",
                            title = "سورة ${surah.name}",
                            subtitle = "${surah.type} • ${surah.totalAyahs} آية • ص $startPage",
                            snippet = "الجزء ${surah.juzStart} — افتح في المصحف المصوّر",
                            relevanceScore = score,
                            target = UnifiedSearchTarget.OpenSurahPage(surah.id, startPage)
                        )
                    )
                }
            }

            if (normQuery.length >= 2) {
                var ayahMatches = 0
                for (ayah in cachedAyahs) {
                    val normText = ArabicSearchNormalizer.normalize(ayah.text)
                    val normTafsir = ArabicSearchNormalizer.normalize(ayah.tafsir)
                    val score = when {
                        normText.contains(normQuery) -> 88
                        normTafsir.contains(normQuery) -> 68
                        else -> 0
                    }
                    if (score > 0) {
                        val surahName = surahNames[ayah.surahId] ?: "سورة ${ayah.surahId}"
                        val startPage = QuranSeedData.startPageForSurah(ayah.surahId)
                        hits.add(
                            UnifiedSearchHit(
                                id = "ayah_${ayah.id}",
                                scope = UnifiedSearchScope.QURAN,
                                badge = "$surahName : ${ayah.ayahNumber}",
                                title = ayah.text.take(120),
                                subtitle = "سورة $surahName — الآية ${ayah.ayahNumber}",
                                snippet = ayah.tafsir.take(96),
                                relevanceScore = score,
                                target = UnifiedSearchTarget.OpenSurahPage(ayah.surahId, startPage)
                            )
                        )
                        ayahMatches++
                        if (ayahMatches >= 25) break
                    }
                }
            }
        }

        if (scope == UnifiedSearchScope.ALL || scope == UnifiedSearchScope.LIBRARY) {
            for (book in books) {
                val normTitle = ArabicSearchNormalizer.normalize(book.title)
                val normAuthor = ArabicSearchNormalizer.normalize(book.author)
                val normSub = ArabicSearchNormalizer.normalize(book.subCategory)
                val topicHit = book.keyTopics.any { ArabicSearchNormalizer.normalize(it).contains(normQuery) }
                val score = when {
                    normTitle == normQuery -> 110
                    normTitle.startsWith(normQuery) -> 96
                    normTitle.contains(normQuery) -> 85
                    normAuthor.contains(normQuery) -> 78
                    topicHit || normSub.contains(normQuery) -> 70
                    else -> 0
                }
                if (score > 0) {
                    hits.add(
                        UnifiedSearchHit(
                            id = "book_${book.id}",
                            scope = UnifiedSearchScope.LIBRARY,
                            badge = book.category.badgeTitle,
                            title = book.title,
                            subtitle = "${book.author} (${book.authorDeathHijri})",
                            snippet = book.description.ifBlank { book.subCategory },
                            relevanceScore = score,
                            target = UnifiedSearchTarget.OpenBook(book.id)
                        )
                    )
                }
            }
        }

        if (scope == UnifiedSearchScope.ALL || scope == UnifiedSearchScope.AZKAR) {
            for (item in azkar) {
                val normTitle = ArabicSearchNormalizer.normalize(item.title)
                val normText = ArabicSearchNormalizer.normalize(item.text)
                val normVirtue = ArabicSearchNormalizer.normalize(item.virtue)
                val score = when {
                    normTitle == normQuery -> 108
                    normTitle.contains(normQuery) -> 86
                    normText.contains(normQuery) -> 76
                    normVirtue.contains(normQuery) -> 64
                    else -> 0
                }
                if (score > 0) {
                    val catName = catNames[item.categoryId] ?: "الأذكار"
                    hits.add(
                        UnifiedSearchHit(
                            id = "dhikr_${item.id}",
                            scope = UnifiedSearchScope.AZKAR,
                            badge = catName,
                            title = item.title,
                            subtitle = "التكرار: ${item.maxCount} • $catName",
                            snippet = item.text.take(110),
                            relevanceScore = score,
                            target = UnifiedSearchTarget.OpenAzkarCategory(item.categoryId, item.id)
                        )
                    )
                }
            }
        }

        if (scope == UnifiedSearchScope.ALL || scope == UnifiedSearchScope.NAMES) {
            for (name in namesOfAllah) {
                val normName = ArabicSearchNormalizer.normalize(name.name)
                val normMeaning = ArabicSearchNormalizer.normalize(name.meaning)
                val score = when {
                    normName == normQuery -> 112
                    normName.contains(normQuery) -> 90
                    normMeaning.contains(normQuery) -> 72
                    else -> 0
                }
                if (score > 0) {
                    hits.add(
                        UnifiedSearchHit(
                            id = "allah_name_${name.number}",
                            scope = UnifiedSearchScope.NAMES,
                            badge = "الاسم ${name.number}",
                            title = name.name,
                            subtitle = "أسماء الله الحسنى",
                            snippet = name.meaning,
                            relevanceScore = score,
                            target = UnifiedSearchTarget.OpenNameOfAllah(name.number)
                        )
                    )
                }
            }
        }

        return hits
            .sortedWith(compareByDescending<UnifiedSearchHit> { it.relevanceScore }.thenBy { it.title.length })
            .take(maxResults)
    }

    fun mergeRemoteQuranMatches(
        existingHits: List<UnifiedSearchHit>,
        remoteMatches: List<RemoteQuranSearchMatch>,
        maxResults: Int = 55
    ): List<UnifiedSearchHit> {
        if (remoteMatches.isEmpty()) return existingHits
        val existingIds = existingHits.mapTo(HashSet()) { it.id }
        val merged = existingHits.toMutableList()
        for (match in remoteMatches) {
            val hitId = "ayah_${match.globalAyahId}"
            if (existingIds.contains(hitId)) continue
            existingIds.add(hitId)
            val startPage = QuranSeedData.startPageForSurah(match.surahId)
            merged.add(
                UnifiedSearchHit(
                    id = hitId,
                    scope = UnifiedSearchScope.QURAN,
                    badge = "${match.surahName} : ${match.ayahNumber}",
                    title = match.text.take(130),
                    subtitle = "بحث قرآني سحابي • سورة ${match.surahName}",
                    snippet = "الآية ${match.ayahNumber} — افتح سورة ${match.surahName} في المصحف",
                    relevanceScore = 84,
                    target = UnifiedSearchTarget.OpenSurahPage(match.surahId, startPage)
                )
            )
        }
        return merged
            .sortedWith(compareByDescending<UnifiedSearchHit> { it.relevanceScore }.thenBy { it.title.length })
            .take(maxResults)
    }
}
