package com.example.domain

enum class LibraryCategory(val arabicTitle: String, val badgeTitle: String) {
    FIQH("الفقه وأصوله", "فقه"),
    HADITH("الحديث الشريف", "حديث"),
    TAFSIR("التفسير وعلوم القرآن", "تفسير"),
    SEERAH_HISTORY("السيرة والتاريخ والتراجم", "سيرة وتاريخ"),
    TAZKIYAH_AQEEDAH("التزكية والعقيدة", "تزكية")
}

enum class FiqhMadhab(val arabicTitle: String) {
    GENERAL("الفقه المقارن والعام"),
    HANAFI("المذهب الحنفي"),
    MALIKI("المذهب المالكي"),
    SHAFII("المذهب الشافعي"),
    HANBALI("المذهب الحنبلي"),
    ZAHIRI("المذهب الظاهري"),
    USUL("أصول الفقه والقواعد")
}

enum class LibrarySourceType(val arabicLabel: String) {
    TAFSIR_API("قراءة نصية فورية (١١٤ سورة)"),
    HADITH_SECTION_API("قراءة حديثية مفهرسة"),
    HADITH_JSON_API("كتاب حديثي نصي كامل"),
    WIKISOURCE_BOOK("نص تراثي — ويكي مصدر + نسخة مصورة"),
    ARCHIVE_PDF("مرجع مصور PDF (أرشيف الإنترنت)")
}

enum class BookContentStatus(
    val arabicLabel: String,
    val shortBadge: String,
    val descriptionAr: String
) {
    FULL_TEXT_AVAILABLE(
        arabicLabel = "نص كامل متاح للقراءة",
        shortBadge = "نص كامل",
        descriptionAr = "النص الكامل مفهرس بالأبواب أو السور وجاهز للقراءة والبحث والحفظ محلياً."
    ),
    PARTIAL_CONTENT(
        arabicLabel = "فهرس وموجز موثق + جلب النص من المصدر",
        shortBadge = "فهرس + نص مفتوح",
        descriptionAr = "يتضمن فهرس الأبواب والآيات القرآنية الموثقة دون اتصال، ويُجلب النص الكامل من ويكي مصدر عند فتح الباب مع إتاحة نسخة PDF احتياطية."
    ),
    EXTERNAL_REFERENCE(
        arabicLabel = "نسخة مصورة PDF من أرشيف الإنترنت",
        shortBadge = "مرجع PDF",
        descriptionAr = "البيانات الببليوغرافية محفوظة محلياً، ويُفتح الكتاب بتحميل مجلداته المصورة من Internet Archive للقراءة دون اتصال."
    ),
    NOT_AVAILABLE(
        arabicLabel = "قيد الفهرسة والتحقق",
        shortBadge = "قريباً",
        descriptionAr = "المادة النصية الكاملة لهذا الإصدار غير متوفرة حالياً داخل التطبيق."
    )
}

enum class ReaderPaperTheme(val arabicLabel: String) {
    SYSTEM("تلقائي"),
    WARM_PARCHMENT("ورق كريمي"),
    PURE_WHITE("أبيض ناصع"),
    DARK_NIGHT("وضع ليلي")
}

enum class ReaderFontFamily(val arabicLabel: String) {
    AMIRI("الأميري الكلاسيكي"),
    SCHEHERAZADE("شهرزاد للنسخ"),
    READEX_PRO("ريدكس الحديث")
}

data class IslamicBook(
    val id: String,
    val title: String,
    val author: String,
    val authorDeathHijri: String,
    val category: LibraryCategory,
    val subCategory: String,
    val madhab: FiqhMadhab? = null,
    val sourceType: LibrarySourceType,
    val sourceKey: String,
    val volumesCount: Int,
    val description: String,
    val keyTopics: List<String>,
    val spineStyleIndex: Int = 0,
    val contentStatus: BookContentStatus = defaultContentStatus(sourceType),
    val sourceLabel: String = defaultSourceLabel(sourceType),
    val licenseLabel: String = defaultLicenseLabel(sourceType),
    val alternateArchiveKey: String? = null,
    val isNewlyAdded: Boolean = false
) {
    val isLiveTextReader: Boolean
        get() = sourceType != LibrarySourceType.ARCHIVE_PDF

    companion object {
        fun defaultContentStatus(sourceType: LibrarySourceType): BookContentStatus = when (sourceType) {
            LibrarySourceType.TAFSIR_API,
            LibrarySourceType.HADITH_SECTION_API,
            LibrarySourceType.HADITH_JSON_API -> BookContentStatus.FULL_TEXT_AVAILABLE
            LibrarySourceType.WIKISOURCE_BOOK -> BookContentStatus.PARTIAL_CONTENT
            LibrarySourceType.ARCHIVE_PDF -> BookContentStatus.EXTERNAL_REFERENCE
        }

        fun defaultSourceLabel(sourceType: LibrarySourceType): String = when (sourceType) {
            LibrarySourceType.TAFSIR_API -> "مستودع التفسير المفتوح (Spa5k Tafsir API)"
            LibrarySourceType.HADITH_SECTION_API -> "موسوعة الحديث المفهرسة (FawazAhmed0 Hadith API)"
            LibrarySourceType.HADITH_JSON_API -> "مدونة كتب السنة النصية (AhmedBaset Hadith JSON)"
            LibrarySourceType.WIKISOURCE_BOOK -> "ويكي مصدر العربي (ar.wikisource.org) + أرشيف الإنترنت"
            LibrarySourceType.ARCHIVE_PDF -> "أرشيف الإنترنت (Internet Archive — PDF)"
        }

        fun defaultLicenseLabel(sourceType: LibrarySourceType): String = when (sourceType) {
            LibrarySourceType.TAFSIR_API,
            LibrarySourceType.HADITH_SECTION_API,
            LibrarySourceType.HADITH_JSON_API -> "رخصة مفتوحة / تراث علمي منشور (MIT / CC)"
            LibrarySourceType.WIKISOURCE_BOOK -> "ملكية عامة تراثية — تنسيق ويكي مصدر (CC BY-SA 4.0)"
            LibrarySourceType.ARCHIVE_PDF -> "ملف مصور رقمي متاح للمطالعة الشخصية عبر Archive.org"
        }
    }
}

data class BookChapter(
    val id: String,
    val number: Int,
    val titleAr: String,
    val subtitle: String = ""
)

data class BookTextEntry(
    val number: String,
    val heading: String = "",
    val body: String
)

data class ArchiveVolume(
    val fileName: String,
    val displayTitle: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val isDownloaded: Boolean = false,
    val localPath: String? = null
)

data class SavedLibraryQuote(
    val id: String,
    val bookId: String,
    val bookTitle: String,
    val author: String,
    val chapterTitle: String,
    val text: String,
    val savedAtMillis: Long
)

data class ReadingProgressRecord(
    val bookId: String,
    val chapterId: String,
    val chapterTitle: String,
    val entryIndex: Int,
    val chapterIndex: Int,
    val totalChapters: Int,
    val updatedAtMillis: Long
) {
    val progressFraction: Float
        get() = if (totalChapters <= 0) 0.1f
        else ((chapterIndex + 1).toFloat() / totalChapters.toFloat()).coerceIn(0.05f, 1f)
}

data class ChapterBookmarkRecord(
    val bookId: String,
    val chapterId: String,
    val chapterTitle: String,
    val entryNumber: String = "",
    val savedAtMillis: Long
)

data class ReadingListCollection(
    val id: String,
    val title: String,
    val bookIds: List<String>
)

object ArabicSearchNormalizer {
    private val diacriticsRegex = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")

    fun normalize(input: String): String {
        return input
            .replace(diacriticsRegex, "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace("ـ", "")
            .trim()
            .lowercase()
    }
}
