package com.example.domain

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

enum class MushafEdition(
    val code: Int,
    val titleAr: String,
    val shortTitleAr: String,
    val subtitleAr: String
) {
    MADANI_HD(
        code = 0,
        titleAr = "المصحف المديني المصوّر",
        shortTitleAr = "المديني HD",
        subtitleAr = "طبعة مجمع الملك فهد • دقة فائقة ١٩٢٠ بكسل"
    ),
    TAJWEED_COLOR(
        code = 1,
        titleAr = "مصحف التجويد الملوّن",
        shortTitleAr = "التجويد الملوّن",
        subtitleAr = "تلوين شامل لأحكام التجويد والمدود والغنة والقلقلة"
    );

    companion object {
        fun fromCode(code: Int): MushafEdition =
            entries.firstOrNull { it.code == code } ?: MADANI_HD
    }
}

enum class MushafDisplayMode(
    val code: Int,
    val titleAr: String
) {
    AUTO(0, "تلقائي ذكي"),
    FIT_PAGE(1, "صفحة كاملة"),
    FIT_WIDTH_SCROLL(2, "ملء العرض"),
    DUAL_SPREAD(3, "صفحتان");

    companion object {
        fun fromCode(code: Int): MushafDisplayMode =
            entries.firstOrNull { it.code == code } ?: AUTO
    }
}

object MushafUrlResolver {
    fun urlsForPage(pageNumber: Int, edition: MushafEdition): List<String> {
        val safePage = pageNumber.coerceIn(1, 604)
        val padded = safePage.toString().padStart(3, '0')
        return when (edition) {
            MushafEdition.MADANI_HD -> listOf(
                "https://android.quran.com/data/width_1920/page$padded.png",
                "https://android.quran.com/data/width_1260/page$padded.png",
                "https://android.quran.com/data/width_1024/page$padded.png",
                "https://quran.ksu.edu.sa/safahat/png_big/$safePage.png",
                "https://www.mp3quran.net/api/quran_pages_arabic/$padded.png"
            )
            MushafEdition.TAJWEED_COLOR -> listOf(
                "https://quran.ksu.edu.sa/tajweed_png/$safePage.png",
                "https://quran.ksu.edu.sa/safahat/tajweed/$safePage.png",
                "https://raw.githubusercontent.com/QuranHub/quran-pages-images/main/tajweed/page$padded.png",
                "https://raw.githubusercontent.com/QuranHub/quran-pages-images/main/tajweed/$padded.png",
                "https://app.quranflash.com/book/Tajweed/epub/EPUB/imgs/$padded.png",
                "https://easyquran.com/wp-content/uploads/tajweed/$safePage.jpg"
            )
        }
    }
}

enum class TajweedCategory(val titleAr: String) {
    COLORS("أولاً: خريطة الألوان"),
    NOON("النون الساكنة والتنوين"),
    MEEM_QALQALA("الميم والقلقلة والراء"),
    MUDUD_WAQF("المدود وعلامات الوقف")
}

data class TajweedGuideRule(
    val id: String,
    val category: TajweedCategory,
    val titleAr: String,
    val colorNameAr: String,
    val swatchHex: Long,
    val summaryAr: String,
    val lettersOrRule: String,
    val exampleAr: String
)

object TajweedGuideCatalog {
    val rules: List<TajweedGuideRule> = listOf(
        // 1. Color Legend (خريطة ألوان مصحف التجويد)
        TajweedGuideRule(
            id = "color_madd_lazim",
            category = TajweedCategory.COLORS,
            titleAr = "المد اللازم والمثقّل (٦ حركات)",
            colorNameAr = "أحمر قاني",
            swatchHex = 0xFFB71C1C,
            summaryAr = "يُمدّ لزومًا بمقدار ٦ حركات مثل المد اللازم الكلمي والحرفي.",
            lettersOrRule = "حروف المد متبوعة بسكون أصلي أو حرف مشدد",
            exampleAr = "﴿وَلَا الضَّالِّينَ﴾ • ﴿الْحَاقَّةُ﴾ • ﴿الم﴾"
        ),
        TajweedGuideRule(
            id = "color_madd_wajib",
            category = TajweedCategory.COLORS,
            titleAr = "المد الواجب المتصل والجائز المنفصل",
            colorNameAr = "أحمر قرمزي / برتقالي",
            swatchHex = 0xFFD84315,
            summaryAr = "المد الواجب المتصل يمد ٤–٥ حركات؛ والجائز المنفصل يمد ٢ أو ٤ أو ٥ حركات.",
            lettersOrRule = "ألف أو واو أو ياء مدّية بعدها همزة",
            exampleAr = "﴿إِذَا جَاءَ نَصْرُ اللَّهِ﴾ • ﴿بِمَا أُنزِلَ﴾"
        ),
        TajweedGuideRule(
            id = "color_madd_arid",
            category = TajweedCategory.COLORS,
            titleAr = "المد العارض للسكون والطبيعي والمد الصغرى",
            colorNameAr = "برتقالي ذهبي / وردي",
            swatchHex = 0xFFEF6C00,
            summaryAr = "العارض للسكون يمد ٢ أو ٤ أو ٦ حركات عند الوقف؛ والطبيعي والصلة الصغرى حركتان.",
            lettersOrRule = "الوقف على حرف يسبقه حرف مد أو صلة هاء الضمير",
            exampleAr = "﴿الْعَالَمِينَ﴾ • ﴿إِنَّهُ هُوَ﴾"
        ),
        TajweedGuideRule(
            id = "color_ghunnah",
            category = TajweedCategory.COLORS,
            titleAr = "الغنة ومواضع الإدغام والإخفاء والإقلاب",
            colorNameAr = "أخضر زمردي",
            swatchHex = 0xFF1B8A5A,
            summaryAr = "صوت رنّان يخرج من الخيشوم بمقدار حركتين في النون والميم المشددتين والإدغام بغنة والإخفاء والإقلاب.",
            lettersOrRule = "نّ، مّ، إدغام (ينمو)، إخفاء (١٥ حرفًا)، إقلاب (ب)",
            exampleAr = "﴿إِنَّ اللَّهَ﴾ • ﴿مَن يَعْمَلْ﴾ • ﴿مِن بَعْدِ﴾"
        ),
        TajweedGuideRule(
            id = "color_qalqalah",
            category = TajweedCategory.COLORS,
            titleAr = "القلقلة (الصغرى والكبرى)",
            colorNameAr = "أزرق سماوي",
            swatchHex = 0xFF0277BD,
            summaryAr = "اضطراب واهتزاز مخرج الحرف الساكن حتى يُسمع له نبرة قوية (صغرى وسط الكلمة، كبرى عند الوقف).",
            lettersOrRule = "حروف (قُطب جد): ق، ط، ب، ج، د",
            exampleAr = "﴿قُلْ هُوَ اللَّهُ أَحَدٌ﴾ • ﴿وَلَمْ يَلِدْ﴾ • ﴿أَبْوَابًا﴾"
        ),
        TajweedGuideRule(
            id = "color_tafkheem",
            category = TajweedCategory.COLORS,
            titleAr = "حروف التفخيم والاستعلاء",
            colorNameAr = "كحلي داكن",
            swatchHex = 0xFF1A237E,
            summaryAr = "تسمين الحرف وامتلاء الفم بصوته عند النطق به، وتفخم اللام في لفظ الجلالة بعد فتح أو ضم.",
            lettersOrRule = "حروف (خُصَّ ضَغْطٍ قِظْ): خ، ص، ض، غ، ط، ق، ظ",
            exampleAr = "﴿الصِّرَاطَ الْمُسْتَقِيمَ﴾ • ﴿قَالَ اللَّهُ﴾"
        ),
        TajweedGuideRule(
            id = "color_silent",
            category = TajweedCategory.COLORS,
            titleAr = "ما لا يُنطق (الرمادي)",
            colorNameAr = "رمادي باهت",
            swatchHex = 0xFF78909C,
            summaryAr = "حروف مكتوبة لا تُلفظ وصلاً كهمزة الوصل في درج الكلام واللام الشمسية والواو الزائدة والمد المدغم.",
            lettersOrRule = "همزة الوصل، اللام الشمسية، الإدغام الكامل بغير غنة",
            exampleAr = "﴿وَلَا الشَّمْسُ﴾ • ﴿مِن رَّبِّهِمْ﴾"
        ),

        // 2. Noon Sakinah & Tanween
        TajweedGuideRule(
            id = "noon_izhar",
            category = TajweedCategory.NOON,
            titleAr = "الإظهار الحلقي",
            colorNameAr = "نطق واضح",
            swatchHex = 0xFF2E7D32,
            summaryAr = "إخراج النون الساكنة أو التنوين من مخرجها بوضوح من غير غنة زائدة إذا أتى بعدها حرف حلقي.",
            lettersOrRule = "ء، هـ، ع، ح، غ، خ",
            exampleAr = "﴿مَنْ آمَنَ﴾ • ﴿عَلِيمٌ حَكِيمٌ﴾"
        ),
        TajweedGuideRule(
            id = "noon_idgham_ghunnah",
            category = TajweedCategory.NOON,
            titleAr = "الإدغام بغنة والإدغام بغير غنة",
            colorNameAr = "أخضر / رمادي",
            swatchHex = 0xFF1B8A5A,
            summaryAr = "إدخال النون الساكنة أو التنوين في الحرف التالي ليصيرا حرفًا واحدًا مشددًا؛ بغنة في (ينمو) وبغير غنة في (ل، ر).",
            lettersOrRule = "بغنة: ي، ن، م، و  |  بغير غنة: ل، ر",
            exampleAr = "﴿مَن يَقُولُ﴾ • ﴿غَفُورٌ رَّحِيمٌ﴾"
        ),
        TajweedGuideRule(
            id = "noon_iqlab",
            category = TajweedCategory.NOON,
            titleAr = "الإقلاب",
            colorNameAr = "أخضر (ميم صغيرة)",
            swatchHex = 0xFF00897B,
            summaryAr = "قلب النون الساكنة أو التنوين ميمًا مُخفاةً بغنة بمقدار حركتين عند لقائها بحرف الباء.",
            lettersOrRule = "حرف الباء فقط (ب)",
            exampleAr = "﴿سَمِيعٌ بَصِيرٌ﴾ • ﴿أَنبِئْهُم﴾"
        ),
        TajweedGuideRule(
            id = "noon_ikhfa",
            category = TajweedCategory.NOON,
            titleAr = "الإخفاء الحقيقي",
            colorNameAr = "أخضر",
            swatchHex = 0xFF26A69A,
            summaryAr = "النطق بالنون الساكنة بصفة بين الإظهار والإدغام مع بقاء الغنة حركتين، وتفخم الغنة قبل حروف الاستعلاء.",
            lettersOrRule = "١٥ حرفًا (باقي الحروف غير الإظهار والإدغام والإقلاب)",
            exampleAr = "﴿كُنتُمْ﴾ • ﴿مِن شَرِّ﴾ • ﴿مَنصُورًا﴾"
        ),

        // 3. Meem Sakinah, Qalqalah, Ra
        TajweedGuideRule(
            id = "meem_ikhfa",
            category = TajweedCategory.MEEM_QALQALA,
            titleAr = "الإخفاء الشفوي وإدغام المثلين",
            colorNameAr = "أخضر",
            swatchHex = 0xFF1B8A5A,
            summaryAr = "تُخفى الميم الساكنة بغنة عند الباء (إخفاء شفوي)، وتُدغم بغنة حركتين في الميم المتحركة (إدغام مثلين صغير).",
            lettersOrRule = "الميم الساكنة + ب (إخفاء) | الميم الساكنة + م (إدغام)",
            exampleAr = "﴿تَرْمِيهِم بِحِجَارَةٍ﴾ • ﴿لَهُم مَّغْفِرَةٌ﴾"
        ),
        TajweedGuideRule(
            id = "qalqalah_detail",
            category = TajweedCategory.MEEM_QALQALA,
            titleAr = "مراتب القلقلة (كبرى وصغرى)",
            colorNameAr = "أزرق سماوي",
            swatchHex = 0xFF0277BD,
            summaryAr = "صغرى إذا سكنت في وسط الكلمة أو الوصل، وكبرى عند الوقف على الساكن، وأكبر عند الوقف على المشدد.",
            lettersOrRule = "حروف قُطب جَدّ: ق، ط، ب، ج، د",
            exampleAr = "﴿يَدْخُلُونَ﴾ • ﴿الْفَلَقِ﴾ • ﴿وَتَبَّ﴾"
        ),
        TajweedGuideRule(
            id = "ra_rules",
            category = TajweedCategory.MEEM_QALQALA,
            titleAr = "أحكام الراء (التفخيم والترقيق)",
            colorNameAr = "كحلي / مرقق",
            swatchHex = 0xFF283593,
            summaryAr = "تُفخّم الراء المفتوحة والمضمومة والساكنة بعد فتح أو ضم، وتُرقّق المكسورة والساكنة بعد كسر أصلي لم يأتِ بعدها مستعلٍ.",
            lettersOrRule = "تتبع حركة الراء أو ما قبلها",
            exampleAr = "﴿رَبَّنَا﴾ (مفخمة) • ﴿فِرْعَوْنَ﴾ (مرققة)"
        ),

        // 4. Mudud & Waqf Signs
        TajweedGuideRule(
            id = "mudud_summary",
            category = TajweedCategory.MUDUD_WAQF,
            titleAr = "جدول مقادير المدود",
            colorNameAr = "درجات الأحمر",
            swatchHex = 0xFFC62828,
            summaryAr = "الطبيعي والبدل والعوض والصلة الصغرى: ٢ حركة • المتصل والمنفصل: ٤ أو ٥ حركات • اللازم: ٦ حركات.",
            lettersOrRule = "ا (مفتوح ما قبلها) • و (مضموم ما قبلها) • ي (مكسور ما قبلها)",
            exampleAr = "﴿نُوحِيهَا﴾ • ﴿الْمَلَائِكَةُ﴾ • ﴿الطَّامَّةُ﴾"
        ),
        TajweedGuideRule(
            id = "waqf_signs",
            category = TajweedCategory.MUDUD_WAQF,
            titleAr = "علامات الوقف في المصحف",
            colorNameAr = "ذهبي",
            swatchHex = 0xFFA97415,
            summaryAr = "(مـ) وقف لازم • (لا) وقف ممنوع • (ج) وقف جائز مستوٍ • (قلى) الوقف أولى • (صلى) الوصل أولى • (∴ ∴) تعانق الوقف في أحد الموضعين.",
            lettersOrRule = "مـ • لا • ج • قلى • صلى • ∴",
            exampleAr = "﴿ذَٰلِكَ الْكِتَابُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ﴾"
        )
    )
}

object TajweedAnnotatedParser {
    private val tagRegex = Regex("\\[([a-zA-Z]):?\\d*\\[([^\\]]*)]]")

    fun parseToAnnotatedString(rawText: String, isNightPaper: Boolean): AnnotatedString {
        return buildAnnotatedString {
            var cursor = 0
            val matches = tagRegex.findAll(rawText)
            for (match in matches) {
                if (match.range.first > cursor) {
                    append(rawText.substring(cursor, match.range.first))
                }
                val code = match.groupValues[1]
                val content = match.groupValues[2]
                val color = colorForCode(code, isNightPaper)
                withStyle(SpanStyle(color = color, fontWeight = FontWeight.SemiBold)) {
                    append(content)
                }
                cursor = match.range.last + 1
            }
            if (cursor < rawText.length) {
                append(rawText.substring(cursor))
            }
        }
    }

    fun stripTajweedMarkup(rawText: String): String =
        tagRegex.replace(rawText) { it.groupValues[2] }

    private fun colorForCode(code: String, isNight: Boolean): Color {
        return when (code) {
            "h", "l" -> if (isNight) Color(0xFF90A4AE) else Color(0xFF78909C) // Silent / Hamzat Wasl / Lam Shamsiyah
            "n", "p", "c", "g", "i", "f" -> if (isNight) Color(0xFF4ADE80) else Color(0xFF15803D) // Ghunnah / Idgham / Ikhfa / Iqlab
            "q" -> if (isNight) Color(0xFF60A5FA) else Color(0xFF0369A1) // Qalqalah
            "m" -> if (isNight) Color(0xFFF87171) else Color(0xFFB91C1C) // Madd Lazim
            "o", "a" -> if (isNight) Color(0xFFFB923C) else Color(0xFFD97706) // Madd Wajib/Jaiz/Arid
            else -> if (isNight) Color(0xFFF4EDE0) else Color(0xFF1A1610)
        }
    }
}
