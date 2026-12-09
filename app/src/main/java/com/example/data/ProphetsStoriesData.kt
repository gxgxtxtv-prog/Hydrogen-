package com.example.data

import com.example.domain.BookChapter
import com.example.domain.BookTextEntry

data class ProphetStoryChapterSpec(
    val chapter: BookChapter,
    val searchKeywords: List<String>,
    val wikisourcePageHints: List<String>,
    val verifiedOverview: String,
    val anchorQuranVerse: String,
    val anchorVerseReference: String
)

/**
 * Verified canonical chapter sequence and verbatim Qur'anic anchors for
 * الحافظ عماد الدين ابن كثير (ت ٧٧٤ هـ) — «قصص الأنبياء».
 *
 * Notice of data provenance (Zero-Fiction policy):
 * - Local entries supply the verified chapter structure, concise synopsis of what Ibn Kathir
 *   covers, and verbatim Qur'anic verses referenced in the chapter.
 * - Full classical prose is fetched directly from Arabic Wikisource (`ar.wikisource.org`) via
 *   MediaWiki Parse API and cached permanently offline, with Archive.org PDF edition `20190901_20190901_0952`
 *   available as a complete scanned fallback.
 */
object ProphetsStoriesData {

    const val WIKISOURCE_ROOT_PAGE = "قصص_الأنبياء_لابن_كثير"
    const val WIKISOURCE_PART_1 = "قصص_الأنبياء_لابن_كثير/الجزء_الأول"
    const val WIKISOURCE_PART_2 = "قصص_الأنبياء_لابن_كثير/الجزء_الثاني"
    const val ARCHIVE_PDF_ID = "20190901_20190901_0952"

    val chapters: List<ProphetStoryChapterSpec> = listOf(
        ProphetStoryChapterSpec(
            chapter = BookChapter(
                id = "qisas_01_adam",
                number = 1,
                titleAr = "قصة آدم عليه السلام",
                subtitle = "خلق آدم، سكنى الجنة، وقصة ابنيه قابيل وهابيل"
            ),
            searchKeywords = listOf("آدم", "ادم", "أبو البشر", "هابيل", "قابيل", "المقدمة"),
            wikisourcePageHints = listOf(
                "قصص_الأنبياء_لابن_كثير/ذكر_خلق_آدم_عليه_السلام",
                "قصص_الأنبياء_لابن_كثير/قصة_آدم_عليه_السلام",
                WIKISOURCE_PART_1
            ),
            verifiedOverview = "يفتتح الحافظ ابن كثير كتابه بذكر خلق آدم عليه السلام من طين، ونفخ الروح فيه، وأمر الملائكة بالسجود، ثم إهباطه إلى الأرض وبداية الخلافة البشرية، وقصة ابنيه.",
            anchorQuranVerse = "﴿وَإِذْ قَالَ رَبُّكَ لِلْمَلَائِكَةِ إِنِّي جَاعِلٌ فِي الْأَرْضِ خَلِيفَةً﴾",
            anchorVerseReference = "سورة البقرة — الآية ٣٠"
        ),
        ProphetStoryChapterSpec(
            chapter = BookChapter(
                id = "qisas_02_idris",
                number = 2,
                titleAr = "قصة إدريس عليه السلام",
                subtitle = "أول من خطّ بالقلم ومكانته العلية"
            ),
            searchKeywords = listOf("إدريس", "ادريس"),
            wikisourcePageHints = listOf(
                "قصص_الأنبياء_لابن_كثير/قصة_إدريس_عليه_السلام",
                "قصص_الأنبياء_لابن_كثير/ذكر_وفاة_آدم_ووصيته_إلى_ابنه_شيث",
                WIKISOURCE_PART_1
            ),
            verifiedOverview = "يتناول ابن كثير سيرة نبي الله شيث ثم إدريس عليه السلام، ويورد الآيات والأحاديث الواردة في صدقه ورفعه مكاناً علياً.",
            anchorQuranVerse = "﴿وَاذْكُرْ فِي الْكِتَابِ إِدْرِيسَ إِنَّهُ كَانَ صِدِّيقًا نَّبِيًّا ۝ وَرَفَعْنَاهُ مَكَانًا عَلِيًّا﴾",
            anchorVerseReference = "سورة مريم — الآيتان ٥٦–٥٧"
        ),
        ProphetStoryChapterSpec(
            chapter = BookChapter(
                id = "qisas_03_nuh",
                number = 3,
                titleAr = "قصة نوح عليه السلام",
                subtitle = "أول الرسل، دعوة تسعمائة وخمسين عاماً، والسفينة والطوفان"
            ),
            searchKeywords = listOf("نوح", "السفينة", "الطوفان"),
            wikisourcePageHints = listOf(
                "قصص_الأنبياء_لابن_كثير/قصة_نوح_عليه_السلام",
                WIKISOURCE_PART_1
            ),
            verifiedOverview = "يفصّل المؤلف في نشأة الشرك بعبادة ودٍّ وسواع، وبعثة نوح عليه السلام أول الرسل، وصبره الطويل، وصناعة الفلك والطوفان.",
            anchorQuranVerse = "﴿وَلَقَدْ أَرْسَلْنَا نُوحًا إِلَىٰ قَوْمِهِ فَلَبِثَ فِيهِمْ أَلْفَ سَنَةٍ إِلَّا خَمْسِينَ عَامًا فَأَخَذَهُمُ الطُّوفَانُ وَهُمْ ظَالِمُونَ﴾",
            anchorVerseReference = "سورة العنكبوت — الآية ١٤"
        ),
        ProphetStoryChapterSpec(
            chapter = BookChapter(
                id = "qisas_04_hud",
                number = 4,
                titleAr = "قصة هود عليه السلام",
                subtitle = "دعوة عاد الأولى بالأحقاف وعاقبة الاستكبار"
            ),
            searchKeywords = listOf("هود", "عاد", "الأحقاف"),
            wikisourcePageHints = listOf(
                "قصص_الأنبياء_لابن_كثير/قصة_هود_عليه_السلام",
                WIKISOURCE_PART_1
            ),
            verifiedOverview = "يروي قصة قوم عاد أصحاب البنيان والقوة بالأحقاف، ورسالة هود عليه السلام في توحيد الله، وهلاك المستكبرين بالريح العقيم.",
            anchorQuranVerse = "﴿وَإِلَىٰ عَادٍ أَخَاهُمْ هُودًا قَالَ يَا قَوْمِ اعْبُدُوا اللَّهَ مَا لَكُم مِّنْ إِلَٰهٍ غَيْرُهُ﴾",
            anchorVerseReference = "سورة هود — الآية ٥٠"
        ),
        ProphetStoryChapterSpec(
            chapter = BookChapter(
                id = "qisas_05_salih",
                number = 5,
                titleAr = "قصة صالح عليه السلام",
                subtitle = "قوم ثمود بالحِجر وآية الناقة"
            ),
            searchKeywords = listOf("صالح", "ثمود", "الناقة", "الحجر"),
            wikisourcePageHints = listOf(
                "قصص_الأنبياء_لابن_كثير/قصة_صالح_نبي_ثمود",
                "قصص_الأنبياء_لابن_كثير/قصة_صالح_عليه_السلام",
                WIKISOURCE_PART_1
            ),
            verifiedOverview = "يسرد سيرة صالح عليه السلام في ثمود أصحاب الحِجر، وإخراج الناقة آيةً مبصرة، وعقر الأشقى لها وحلول الصيحة.",
            anchorQuranVerse = "﴿وَإِلَىٰ ثَمُودَ أَخَاهُمْ صَالِحًا قَالَ يَا قَوْمِ اعْبُدُوا اللَّهَ مَا لَكُم مِّنْ إِلَٰهٍ غَيْرُهُ هَٰذِهِ نَاقَةُ اللَّهِ لَكُمْ آيَةً﴾",
            anchorVerseReference = "سورة الأعراف — الآية ٧٣"
        ),
        ProphetStoryChapterSpec(
            chapter = BookChapter(
                id = "qisas_06_ibrahim",
                number = 6,
                titleAr = "قصة إبراهيم الخليل عليه السلام",
                subtitle = "من العراق والشام إلى بناء البيت الحرام ومناظرة النمرود"
            ),
            searchKeywords = listOf("إبراهيم", "ابراهيم", "الخليل", "النمرود", "الكعبة"),
            wikisourcePageHints = listOf(
                "قصص_الأنبياء_لابن_كثير/قصة_إبراهيم_خليل_الرحمن_عليه_السلام",
                "قصص_الأنبياء_لابن_كثير/قصة_إبراهيم_عليه_السلام",
                WIKISOURCE_PART_1
            ),
            verifiedOverview = "فصل واسع في إمام الحنفاء وخليل الرحمن إبراهيم عليه السلام، ومناظرته لأبيه وقومه والنمرود، والنجاة من النار، والهجرة وبناء الكعبة.",
            anchorQuranVerse = "﴿قُلْنَا يَا نَارُ كُونِي بَرْدًا وَسَلَامًا عَلَىٰ إِبْرَاهِيمَ﴾",
            anchorVerseReference = "سورة الأنبياء — الآية ٦٩"
        ),
        ProphetStoryChapterSpec(
            chapter = BookChapter(
                id = "qisas_07_lut",
                number = 7,
                titleAr = "قصة لوط عليه السلام",
                subtitle = "دعوة أهل سدوم ونجاة لوط وأهله"
            ),
            searchKeywords = listOf("لوط", "سدوم"),
            wikisourcePageHints = listOf(
                "قصص_الأنبياء_لابن_كثير/قصة_لوط_عليه_السلام",
                WIKISOURCE_PART_1
            ),
            verifiedOverview = "يعرض ابن كثير دعوة لوط عليه السلام لقومه في سدوم إلى العفة والطهارة، ومجيء الملائكة ونجاة المؤمنين.",
            anchorQuranVerse = "﴿وَلُوطًا إِذْ قَالَ لِقَوْمِهِ أَتَأْتُونَ الْفَاحِشَةَ مَا سَبَقَكُم بِهَا مِنْ أَحَدٍ مِّنَ الْعَالَمِينَ﴾",
            anchorVerseReference = "سورة الأعراف — الآية ٨٠"
        ),
        ProphetStoryChapterSpec(
            chapter = BookChapter(
                id = "qisas_08_shuayb",
                number = 8,
                titleAr = "قصة شعيب عليه السلام",
                subtitle = "أهل مدين وإقامة القسط في المكيال والميزان"
            ),
            searchKeywords = listOf("شعيب", "مدين", "الأيكة"),
            wikisourcePageHints = listOf(
                "قصص_الأنبياء_لابن_كثير/قصة_شعيب_عليه_السلام",
                WIKISOURCE_PART_1
            ),
            verifiedOverview = "يتحدث عن خطيب الأنبياء شعيب عليه السلام ودعوته أهل مدين إلى التوحيد والأمانة وتوفية المكيال والميزان بالعدل.",
            anchorQuranVerse = "﴿وَإِلَىٰ مَدْيَنَ أَخَاهُمْ شُعَيْبًا قَالَ يَا قَوْمِ اعْبُدُوا اللَّهَ مَا لَكُم مِّنْ إِلَٰهٍ غَيْرُهُ وَلَا تَنقُصُوا الْمِكْيَالَ وَالْمِيزَانَ﴾",
            anchorVerseReference = "سورة هود — الآية ٨٤"
        ),
        ProphetStoryChapterSpec(
            chapter = BookChapter(
                id = "qisas_09_ismail_ishaq",
                number = 9,
                titleAr = "قصة إسماعيل وإسحاق عليهما السلام",
                subtitle = "زمزم، الذبيح، ورفع قواعد البيت الحرام"
            ),
            searchKeywords = listOf("إسماعيل", "اسماعيل", "إسحاق", "اسحاق", "زمزم", "الذبيح"),
            wikisourcePageHints = listOf(
                "قصص_الأنبياء_لابن_كثير/ذكر_ذرية_إبراهيم_عليه_السلام",
                "قصص_الأنبياء_لابن_كثير/قصة_إسماعيل_عليه_السلام",
                WIKISOURCE_PART_1
            ),
            verifiedOverview = "يذكر سكنى هاجر وإسماعيل عليهما السلام بمكة ونبع زمزم، ورؤيا الذبح العظيم، وبشارة إسحاق عليه السلام.",
            anchorQuranVerse = "﴿وَإِذْ يَرْفَعُ إِبْرَاهِيمُ الْقَوَاعِدَ مِنَ الْبَيْتِ وَإِسْمَاعِيلُ رَبَّنَا تَقَبَّلْ مِنَّا إِنَّكَ أَنتَ السَّمِيعُ الْعَلِيمُ﴾",
            anchorVerseReference = "سورة البقرة — الآية ١٢٧"
        ),
        ProphetStoryChapterSpec(
            chapter = BookChapter(
                id = "qisas_10_yaqub_yusuf",
                number = 10,
                titleAr = "قصة يعقوب ويوسف عليهما السلام",
                subtitle = "أحسن القصص: من الرؤيا والجب إلى تمكين مصر واللقاء"
            ),
            searchKeywords = listOf("يعقوب", "يوسف", "إسرائيل", "القميص", "مصر"),
            wikisourcePageHints = listOf(
                "قصص_الأنبياء_لابن_كثير/قصة_يوسف_عليه_السلام",
                "قصص_الأنبياء_لابن_كثير/قصة_يعقوب_عليه_السلام",
                WIKISOURCE_PART_1
            ),
            verifiedOverview = "يفرد ابن كثير بياناً بديعاً لقصة الصدّيق يوسف ابن يعقوب عليهما السلام مستضيئاً بسورة يوسف وتفسير آياتها ومواطن العفة والصبر.",
            anchorQuranVerse = "﴿نَحْنُ نَقُصُّ عَلَيْكَ أَحْسَنَ الْقَصَصِ بِمَا أَوْحَيْنَا إِلَيْكَ هَٰذَا الْقُرْآنَ﴾",
            anchorVerseReference = "سورة يوسف — الآية ٣"
        ),
        ProphetStoryChapterSpec(
            chapter = BookChapter(
                id = "qisas_11_ayyub",
                number = 11,
                titleAr = "قصة أيوب عليه السلام",
                subtitle = "مضرب المثل في الصبر على البلاء وحسن الرجاء"
            ),
            searchKeywords = listOf("أيوب", "ايوب"),
            wikisourcePageHints = listOf(
                "قصص_الأنبياء_لابن_كثير/قصة_أيوب_عليه_السلام",
                WIKISOURCE_PART_2
            ),
            verifiedOverview = "يعرض بلاء أيوب عليه السلام في أهله وماله وجسده، وثباته على الذكر والشكر حتى كشف الله ضره.",
            anchorQuranVerse = "﴿وَأَيُّوبَ إِذْ نَادَىٰ رَبَّهُ أَنِّي مَسَّنِيَ الضُّرُّ وَأَنتَ أَرْحَمُ الرَّاحِمِينَ﴾",
            anchorVerseReference = "سورة الأنبياء — الآية ٨٣"
        ),
        ProphetStoryChapterSpec(
            chapter = BookChapter(
                id = "qisas_12_yunus_dhulkifl",
                number = 12,
                titleAr = "قصة ذي الكفل ويونس عليهما السلام",
                subtitle = "إيمان أهل نينوى والتسبيح في الظلمات"
            ),
            searchKeywords = listOf("يونس", "ذو الكفل", "ذي الكفل", "الحوت", "نينوى"),
            wikisourcePageHints = listOf(
                "قصص_الأنبياء_لابن_كثير/قصة_يونس_عليه_السلام",
                "قصص_الأنبياء_لابن_كثير/قصة_ذي_الكفل",
                WIKISOURCE_PART_2
            ),
            verifiedOverview = "يذكر سيرة ذي الكفل عليه السلام، ثم قصة يونس بن متّى، ونداءه في بطن الحوت، واستجابة قومه وتوبتهم.",
            anchorQuranVerse = "﴿فَنَادَىٰ فِي الظُّلُمَاتِ أَن لَّا إِلَٰهَ إِلَّا أَنتَ سُبْحَانَكَ إِنِّي كُنتُ مِنَ الظَّالِمِينَ﴾",
            anchorVerseReference = "سورة الأنبياء — الآية ٨٧"
        ),
        ProphetStoryChapterSpec(
            chapter = BookChapter(
                id = "qisas_13_musa_harun",
                number = 13,
                titleAr = "قصة موسى وهارون عليهما السلام",
                subtitle = "الوحي بالطور، منازلة فرعون، وبنو إسرائيل والتيه"
            ),
            searchKeywords = listOf("موسى", "موسي", "هارون", "فرعون", "الخضر"),
            wikisourcePageHints = listOf(
                "قصص_الأنبياء_لابن_كثير/قصة_موسى_عليه_السلام",
                "قصص_الأنبياء_لابن_كثير/قصة_موسى_الكليم_عليه_السلام",
                WIKISOURCE_PART_2
            ),
            verifiedOverview = "أطول فصول الكتاب، يتتبع فيه كليم الله موسى وأخاه هارون عليهما السلام منذ الولادة والرضاعة ومدين إلى الوحي وفلق البحر وقصة الخضر.",
            anchorQuranVerse = "﴿فَلَمَّا أَتَاهَا نُودِيَ يَا مُوسَىٰ ۝ إِنِّي أَنَا رَبُّكَ فَاخْلَعْ نَعْلَيْكَ إِنَّكَ بِالْوَادِ الْمُقَدَّسِ طُوًى﴾",
            anchorVerseReference = "سورة طه — الآيتان ١١–١٢"
        ),
        ProphetStoryChapterSpec(
            chapter = BookChapter(
                id = "qisas_14_ilyas_alyasa",
                number = 14,
                titleAr = "قصة إلياس واليسع عليهما السلام",
                subtitle = "الدعوة إلى ترك عبادة بعل في أنبياء بني إسرائيل"
            ),
            searchKeywords = listOf("إلياس", "الياس", "اليسع"),
            wikisourcePageHints = listOf(
                "قصص_الأنبياء_لابن_كثير/قصة_إلياس_عليه_السلام",
                WIKISOURCE_PART_2
            ),
            verifiedOverview = "يعرض دعوة إلياس عليه السلام قومه إلى إخلاص العبادة لخالقهم وترك الأوثان، وتتابع النبوة في اليسع عليه السلام.",
            anchorQuranVerse = "﴿وَإِنَّ إِلْيَاسَ لَمِنَ الْمُرْسَلِينَ ۝ إِذْ قَالَ لِقَوْمِهِ أَلَا تَتَّقُونَ﴾",
            anchorVerseReference = "سورة الصافات — الآيتان ١٢٣–١٢٤"
        ),
        ProphetStoryChapterSpec(
            chapter = BookChapter(
                id = "qisas_15_dawud",
                number = 15,
                titleAr = "قصة داود عليه السلام",
                subtitle = "الملك والحكمة والزبور وتسبيح الجبال والطير"
            ),
            searchKeywords = listOf("داود", "داوود", "الزبور", "جالوت"),
            wikisourcePageHints = listOf(
                "قصص_الأنبياء_لابن_كثير/قصة_داود_عليه_السلام",
                WIKISOURCE_PART_2
            ),
            verifiedOverview = "يروي قصة قتل داود لجالوت وتوليه الملك والنبوة، وتسخير الطير والجبال، مع تنقيتها مما ألصقته الإسرائيليات.",
            anchorQuranVerse = "﴿يَا دَاوُودُ إِنَّا جَعَلْنَاكَ خَلِيفَةً فِي الْأَرْضِ فَاحْكُم بَيْنَ النَّاسِ بِالْحَقِّ﴾",
            anchorVerseReference = "سورة ص — الآية ٢٦"
        ),
        ProphetStoryChapterSpec(
            chapter = BookChapter(
                id = "qisas_16_sulayman",
                number = 16,
                titleAr = "قصة سليمان عليه السلام",
                subtitle = "الملك المسخّر، منطق الطير، والنملة وملكة سبأ"
            ),
            searchKeywords = listOf("سليمان", "سبأ", "بلقيس", "الهدهد"),
            wikisourcePageHints = listOf(
                "قصص_الأنبياء_لابن_كثير/قصة_سليمان_بن_داود_عليهما_السلام",
                "قصص_الأنبياء_لابن_كثير/قصة_سليمان_عليه_السلام",
                WIKISOURCE_PART_2
            ),
            verifiedOverview = "يسرد وراثة سليمان للنبوة والعلم، وفهمه منطق الطير والنمل، وتسخير الريح والجن، وقصته مع الهدهد وملكة سبأ.",
            anchorQuranVerse = "﴿قَالَ رَبِّ أَوْزِعْنِي أَنْ أَشْكُرَ نِعْمَتَكَ الَّتِي أَنْعَمْتَ عَلَيَّ وَعَلَىٰ وَالِدَيَّ وَأَنْ أَعْمَلَ صَالِحًا تَرْضَاهُ﴾",
            anchorVerseReference = "سورة النمل — الآية ١٩"
        ),
        ProphetStoryChapterSpec(
            chapter = BookChapter(
                id = "qisas_17_zakariya_yahya",
                number = 17,
                titleAr = "قصة زكريا ويحيى عليهما السلام",
                subtitle = "دعاء المحراب وبشارة السيدة يحيى حصوراً وحكماً"
            ),
            searchKeywords = listOf("زكريا", "يحيى", "يحيي"),
            wikisourcePageHints = listOf(
                "قصص_الأنبياء_لابن_كثير/قصة_زكريا_ويحيى_عليهما_السلام",
                WIKISOURCE_PART_2
            ),
            verifiedOverview = "يتحدث عن كفالة زكريا لمريم عليها السلام، ودعائه الرقيق في الكبر، وبشارة الله له بيحيى سيداً وحصوراً ونبياً من الصالحين.",
            anchorQuranVerse = "﴿هُنَالِكَ دَعَا زَكَرِيَّا رَبَّهُ قَالَ رَبِّ هَبْ لِي مِن لَّدُنكَ ذُرِّيَّةً طَيِّبَةً إِنَّكَ سَمِيعُ الدُّعَاءِ﴾",
            anchorVerseReference = "سورة آل عمران — الآية ٣٨"
        ),
        ProphetStoryChapterSpec(
            chapter = BookChapter(
                id = "qisas_18_isa",
                number = 18,
                titleAr = "قصة عيسى ابن مريم عليه السلام",
                subtitle = "معجزة الميلاد، الإنجيل، والحواريون، ورفعه إلى السماء"
            ),
            searchKeywords = listOf("عيسى", "عيسي", "مريم", "المسيح", "الحواريون"),
            wikisourcePageHints = listOf(
                "قصص_الأنبياء_لابن_كثير/قصة_عيسى_عليه_السلام",
                "قصص_الأنبياء_لابن_كثير/ذكر_عيسى_ابن_مريم",
                WIKISOURCE_PART_2
            ),
            verifiedOverview = "يختم الحافظ ابن كثير قصص الأنبياء بسيرة مريم البتول وابنها كلمة الله وروحه عيسى عليه السلام، ومعجزاته، ورفعه وتبرئته من الافتراء.",
            anchorQuranVerse = "﴿قَالَ إِنِّي عَبْدُ اللَّهِ آتَانِيَ الْكِتَابَ وَجَعَلَنِي نَبِيًّا ۝ وَجَعَلَنِي مُبَارَكًا أَيْنَ مَا كُنتُ﴾",
            anchorVerseReference = "سورة مريم — الآيتان ٣٠–٣١"
        )
    )

    fun specForChapterId(chapterId: String): ProphetStoryChapterSpec? =
        chapters.firstOrNull { it.chapter.id == chapterId }

    fun offlineVerifiedEntries(spec: ProphetStoryChapterSpec): List<BookTextEntry> {
        return listOf(
            BookTextEntry(
                number = "١",
                heading = "الشاهد القرآني الموثق — ${spec.anchorVerseReference}",
                body = spec.anchorQuranVerse
            ),
            BookTextEntry(
                number = "٢",
                heading = "موجز هذا الباب في «قصص الأنبياء» لابن كثير",
                body = "${spec.verifiedOverview}\n\n" +
                    "ملاحظة التوثيق: هذه البطاقة تمهيدية متاحة دون اتصال. لجلب المتن الكامل للباب من «ويكي مصدر» وحفظه على جهازك اضغط «تحديث من المصدر»، أو افتح النسخة المصورة الكاملة (PDF) من صفحة تفاصيل الكتاب."
            )
        )
    }
}
