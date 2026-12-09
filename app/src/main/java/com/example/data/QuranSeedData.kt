package com.example.data

object QuranSeedData {

    val allSurahsMetadata: List<QuranSurah> = listOf(
        QuranSurah(1, "الفاتحة", "Al-Fatihah", "مكية", 7, 1),
        QuranSurah(2, "البقرة", "Al-Baqarah", "مدنية", 286, 1),
        QuranSurah(3, "آل عمران", "Ali 'Imran", "مدنية", 200, 3),
        QuranSurah(4, "النساء", "An-Nisa", "مدنية", 176, 4),
        QuranSurah(5, "المائدة", "Al-Ma'idah", "مدنية", 120, 6),
        QuranSurah(6, "الأنعام", "Al-An'am", "مكية", 165, 7),
        QuranSurah(7, "الأعراف", "Al-A'raf", "مكية", 206, 8),
        QuranSurah(8, "الأنفال", "Al-Anfal", "مدنية", 75, 9),
        QuranSurah(9, "التوبة", "At-Tawbah", "مدنية", 129, 10),
        QuranSurah(10, "يونس", "Yunus", "مكية", 109, 11),
        QuranSurah(11, "هود", "Hud", "مكية", 123, 11),
        QuranSurah(12, "يوسف", "Yusuf", "مكية", 111, 12),
        QuranSurah(13, "الرعد", "Ar-Ra'd", "مدنية", 43, 13),
        QuranSurah(14, "إبراهيم", "Ibrahim", "مكية", 52, 13),
        QuranSurah(15, "الحجر", "Al-Hijr", "مكية", 99, 14),
        QuranSurah(16, "النحل", "An-Nahl", "مكية", 128, 14),
        QuranSurah(17, "الإسراء", "Al-Isra", "مكية", 111, 15),
        QuranSurah(18, "الكهف", "Al-Kahf", "مكية", 110, 15),
        QuranSurah(19, "مريم", "Maryam", "مكية", 98, 16),
        QuranSurah(20, "طه", "Taha", "مكية", 135, 16),
        QuranSurah(21, "الأنبياء", "Al-Anbiya", "مكية", 112, 17),
        QuranSurah(22, "الحج", "Al-Hajj", "مدنية", 78, 17),
        QuranSurah(23, "المؤمنون", "Al-Mu'minun", "مكية", 118, 18),
        QuranSurah(24, "النور", "An-Nur", "مدنية", 64, 18),
        QuranSurah(25, "الفرقان", "Al-Furqan", "مكية", 77, 18),
        QuranSurah(26, "الشعراء", "Ash-Shu'ara", "مكية", 227, 19),
        QuranSurah(27, "النمل", "An-Naml", "مكية", 93, 19),
        QuranSurah(28, "القصص", "Al-Qasas", "مكية", 88, 20),
        QuranSurah(29, "العنكبوت", "Al-'Ankabut", "مكية", 69, 20),
        QuranSurah(30, "الروم", "Ar-Rum", "مكية", 60, 21),
        QuranSurah(31, "لقمان", "Luqman", "مكية", 34, 21),
        QuranSurah(32, "السجدة", "As-Sajdah", "مكية", 30, 21),
        QuranSurah(33, "الأحزاب", "Al-Ahzab", "مدنية", 73, 21),
        QuranSurah(34, "سبأ", "Saba", "مكية", 54, 22),
        QuranSurah(35, "فاطر", "Fatir", "مكية", 45, 22),
        QuranSurah(36, "يس", "Ya-Sin", "مكية", 83, 22),
        QuranSurah(37, "الصافات", "As-Saffat", "مكية", 182, 23),
        QuranSurah(38, "ص", "Sad", "مكية", 88, 23),
        QuranSurah(39, "الزمر", "Az-Zumar", "مكية", 75, 23),
        QuranSurah(40, "غافر", "Ghafir", "مكية", 85, 24),
        QuranSurah(41, "فصلت", "Fussilat", "مكية", 54, 24),
        QuranSurah(42, "الشورى", "Ash-Shuraa", "مكية", 53, 25),
        QuranSurah(43, "الزخرف", "Az-Zukhruf", "مكية", 89, 25),
        QuranSurah(44, "الدخان", "Ad-Dukhan", "مكية", 59, 25),
        QuranSurah(45, "الجاثية", "Al-Jathiyah", "مكية", 37, 25),
        QuranSurah(46, "الأحقاف", "Al-Ahqaf", "مكية", 35, 26),
        QuranSurah(47, "محمد", "Muhammad", "مدنية", 38, 26),
        QuranSurah(48, "الفتح", "Al-Fath", "مدنية", 29, 26),
        QuranSurah(49, "الحجرات", "Al-Hujurat", "مدنية", 18, 26),
        QuranSurah(50, "ق", "Qaf", "مكية", 45, 26),
        QuranSurah(51, "الذاريات", "Adh-Dhariyat", "مكية", 60, 26),
        QuranSurah(52, "الطور", "At-Tur", "مكية", 49, 27),
        QuranSurah(53, "النجم", "An-Najm", "مكية", 62, 27),
        QuranSurah(54, "القمر", "Al-Qamar", "مكية", 55, 27),
        QuranSurah(55, "الرحمن", "Ar-Rahman", "مدنية", 78, 27),
        QuranSurah(56, "الواقعة", "Al-Waqi'ah", "مكية", 96, 27),
        QuranSurah(57, "الحديد", "Al-Hadid", "مدنية", 29, 27),
        QuranSurah(58, "المجادلة", "Al-Mujadila", "مدنية", 22, 28),
        QuranSurah(59, "الحشر", "Al-Hashr", "مدنية", 24, 28),
        QuranSurah(60, "الممتحنة", "Al-Mumtahanah", "مدنية", 13, 28),
        QuranSurah(61, "الصف", "As-Saf", "مدنية", 14, 28),
        QuranSurah(62, "الجمعة", "Al-Jumu'ah", "مدنية", 11, 28),
        QuranSurah(63, "المنافقون", "Al-Munafiqun", "مدنية", 11, 28),
        QuranSurah(64, "التغابن", "At-Taghabun", "مدنية", 18, 28),
        QuranSurah(65, "الطلاق", "At-Talaq", "مدنية", 12, 28),
        QuranSurah(66, "التحريم", "At-Tahrim", "مدنية", 12, 28),
        QuranSurah(67, "الملك", "Al-Mulk", "مكية", 30, 29),
        QuranSurah(68, "القلم", "Al-Qalam", "مكية", 52, 29),
        QuranSurah(69, "الحاقة", "Al-Haqqah", "مكية", 52, 29),
        QuranSurah(70, "المعارج", "Al-Ma'arij", "مكية", 44, 29),
        QuranSurah(71, "نوح", "Nuh", "مكية", 28, 29),
        QuranSurah(72, "الجن", "Al-Jinn", "مكية", 28, 29),
        QuranSurah(73, "المزمل", "Al-Muzzammil", "مكية", 20, 29),
        QuranSurah(74, "المدثر", "Al-Muddaththir", "مكية", 56, 29),
        QuranSurah(75, "القيامة", "Al-Qiyamah", "مكية", 40, 29),
        QuranSurah(76, "الإنسان", "Al-Insan", "مدنية", 31, 29),
        QuranSurah(77, "المرسلات", "Al-Mursalat", "مكية", 50, 29),
        QuranSurah(78, "النبأ", "An-Naba", "مكية", 40, 30),
        QuranSurah(79, "النازعات", "An-Nazi'at", "مكية", 46, 30),
        QuranSurah(80, "عبس", "'Abasa", "مكية", 42, 30),
        QuranSurah(81, "التكوير", "At-Takwir", "مكية", 29, 30),
        QuranSurah(82, "الانفطار", "Al-Infitar", "مكية", 19, 30),
        QuranSurah(83, "المطففين", "Al-Mutaffifin", "مكية", 36, 30),
        QuranSurah(84, "الانشقاق", "Al-Inshiqaq", "مكية", 25, 30),
        QuranSurah(85, "البروج", "Al-Buruj", "مكية", 22, 30),
        QuranSurah(86, "الطارق", "At-Tariq", "مكية", 17, 30),
        QuranSurah(87, "الأعلى", "Al-A'la", "مكية", 19, 30),
        QuranSurah(88, "الغاشية", "Al-Ghashiyah", "مكية", 26, 30),
        QuranSurah(89, "الفجر", "Al-Fajr", "مكية", 30, 30),
        QuranSurah(90, "البلد", "Al-Balad", "مكية", 20, 30),
        QuranSurah(91, "الشمس", "Ash-Shams", "مكية", 15, 30),
        QuranSurah(92, "الليل", "Al-Layl", "مكية", 21, 30),
        QuranSurah(93, "الضحى", "Ad-Duhaa", "مكية", 11, 30),
        QuranSurah(94, "الشرح", "Ash-Sharh", "مكية", 8, 30),
        QuranSurah(95, "التين", "At-Tin", "مكية", 8, 30),
        QuranSurah(96, "العلق", "Al-'Alaq", "مكية", 19, 30),
        QuranSurah(97, "القدر", "Al-Qadr", "مكية", 5, 30),
        QuranSurah(98, "البينة", "Al-Bayyinah", "مدنية", 8, 30),
        QuranSurah(99, "الزلزلة", "Az-Zalzalah", "مدنية", 8, 30),
        QuranSurah(100, "العاديات", "Al-'Adiyat", "مكية", 11, 30),
        QuranSurah(101, "القارعة", "Al-Qari'ah", "مكية", 11, 30),
        QuranSurah(102, "التكاثر", "At-Takathur", "مكية", 8, 30),
        QuranSurah(103, "العصر", "Al-'Asr", "مكية", 3, 30),
        QuranSurah(104, "الهمزة", "Al-Humazah", "مكية", 9, 30),
        QuranSurah(105, "الفيل", "Al-Fil", "مكية", 5, 30),
        QuranSurah(106, "قريش", "Quraysh", "مكية", 4, 30),
        QuranSurah(107, "الماعون", "Al-Ma'un", "مكية", 7, 30),
        QuranSurah(108, "الكوثر", "Al-Kawthar", "مكية", 3, 30),
        QuranSurah(109, "الكافرون", "Al-Kafirun", "مكية", 6, 30),
        QuranSurah(110, "النصر", "An-Nasr", "مدنية", 3, 30),
        QuranSurah(111, "المسد", "Al-Masad", "مكية", 5, 30),
        QuranSurah(112, "الإخلاص", "Al-Ikhlas", "مكية", 4, 30),
        QuranSurah(113, "الفلق", "Al-Falaq", "مكية", 5, 30),
        QuranSurah(114, "الناس", "An-Nas", "مكية", 6, 30)
    )

    // Pre-seeded offline essential Surahs so the reader works richly offline immediately
    val initialOfflineAyahs: List<QuranAyah> = listOf(
        // 1. Al-Fatiha (global IDs 1..7)
        QuranAyah(1, 1, 1, "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", "In the name of Allah, the Entirely Merciful, the Especially Merciful.", "أبتدئ قراءة القرآن باسم الله مستعينًا به، الله هو الإله المعبود بحق، الرحمن ذو الرحمة العامة، الرحيم بالمؤمنين."),
        QuranAyah(2, 1, 2, "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ", "All praise is due to Allah, Lord of the worlds -", "الثناء الكامل لله بصفاته التي كلها أوصاف كمال، وبنعمه الظاهرة والباطنة، وهو سبحانه المربي جميع الخلق."),
        QuranAyah(3, 1, 3, "الرَّحْمَٰنِ الرَّحِيمِ", "The Entirely Merciful, the Especially Merciful,", "الرحمن الذي وسعت رحمته جميع الخلق، والرحيم بالمؤمنين."),
        QuranAyah(4, 1, 4, "مَالِكِ يَوْمِ الدِّينِ", "Sovereign of the Day of Recompense.", "هو سبحانه وحده مالك يوم القيامة، وهو يوم الجزاء على الأعمال."),
        QuranAyah(5, 1, 5, "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ", "It is You we worship and You we ask for help.", "نخصك وحدك بالعبادة ونستعين بك وحدك في جميع أمورنا."),
        QuranAyah(6, 1, 6, "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ", "Guide us to the straight path -", "دلّنا وأرشدنا ووفقنا إلى الطريق المستقيم، وثبتنا عليه حتى نلقاك، وهو الإسلام."),
        QuranAyah(7, 1, 7, "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ", "The path of those upon whom You have bestowed favor, not of those who have evoked Your anger or of those who are astray.", "طريق الذين أنعمت عليهم من النبيين والصديقين والشهداء والصالحين، غير طريق المغضوب عليهم ولا الضالين."),

        // 93. Ad-Duha (global IDs 6080..6090)
        QuranAyah(6080, 93, 1, "وَالضُّحَىٰ", "By the morning brightness", "أقسم الله تعالى بالضحى، وهو أول النهار."),
        QuranAyah(6081, 93, 2, "وَاللَّيْلِ إِذَا سَجَىٰ", "And [by] the night when it covers with darkness,", "وبالليل إذا سكن وغطّى بظلامه."),
        QuranAyah(6082, 93, 3, "مَا وَدَّعَكَ رَبُّكَ وَمَا قَلَىٰ", "Your Lord has not taken leave of you, [O Muhammad], nor has He detested [you].", "ما تركك ربك يا محمد وما أبغضك كما يزعم المشركون."),
        QuranAyah(6083, 93, 4, "وَلَلْآخِرَةُ خَيْرٌ لَّكَ مِنَ الْأُولَىٰ", "And the Hereafter is better for you than the first [life].", "وللدار الآخرة خير لك من الدنيا وما فيها."),
        QuranAyah(6084, 93, 5, "وَلَسَوْفَ يُعْطِيكَ رَبُّكَ فَتَرْضَىٰ", "And your Lord is going to give you, and you will be satisfied.", "ولسوف يعطيك ربك من النصر والشفاعة والعطاء الجزيل حتى ترضى."),
        QuranAyah(6085, 93, 6, "أَلَمْ يَجِدْكَ يَتِيمًا فَآوَىٰ", "Did He not find you an orphan and give [you] refuge?", "ألم يجدك ربك يتيمًا فآواك ورعاك؟"),
        QuranAyah(6086, 93, 7, "وَوَجَدَكَ ضَالًّا فَهَدَىٰ", "And He found you lost and guided [you],", "ووجدك غير عالم بالكتاب والإيمان فهداك إليهما."),
        QuranAyah(6087, 93, 8, "وَوَجَدَكَ عَائِلًا فَأَغْنَىٰ", "And He found you poor and made [you] self-sufficient.", "ووجدك فقيرًا فأغناك بما يسر لك من الرزق والقناعة."),
        QuranAyah(6088, 93, 9, "فَأَمَّا الْيَتِيمَ فَلَا تَقْهَرْ", "So as for the orphan, do not oppress [him].", "فلا تذل اليتيم ولا تحتقره، بل أحسن إليه."),
        QuranAyah(6089, 93, 10, "وَأَمَّا السَّائِلَ فَلَا تَنْهَرْ", "And as for the petitioner, do not repel [him].", "ولا تزجر السائل المحتاج، بل أعطه أو رده برفق."),
        QuranAyah(6090, 93, 11, "وَأَمَّا بِنِعْمَةِ رَبِّكَ فَحَدِّثْ", "But as for the favor of your Lord, report [it].", "وأظهر نعمة ربك عليك بالشكر والثناء والتحدث بها."),

        // 94. Ash-Sharh (global IDs 6091..6098)
        QuranAyah(6091, 94, 1, "أَلَمْ نَشْرَحْ لَكَ صَدْرَكَ", "Did We not expand for you, [O Muhammad], your breast?", "ألم نوسع لك صدرك للإيمان والنبوة والهدى؟"),
        QuranAyah(6092, 94, 2, "وَوَضَعْنَا عَنكَ وِزْرَكَ", "And We removed from you your burden", "وحططنا عنك ذنبك وما أثقلك."),
        QuranAyah(6093, 94, 3, "الَّذِي أَنقَضَ ظَهْرَكَ", "Which had weighed upon your back", "الذي أثقل ظهرك حمله."),
        QuranAyah(6094, 94, 4, "وَرَفَعْنَا لَكَ ذِكْرَكَ", "And raised high for you your repute.", "وجعلناك في أعلى منزلة، فلا يُذكر الله إلا ذُكرت معه."),
        QuranAyah(6095, 94, 5, "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا", "For indeed, with hardship [will be] ease.", "فإن مع الضيق والشدة فرجًا وسعة."),
        QuranAyah(6096, 94, 6, "إِنَّ مَعَ الْعُسْرِ يُسْرًا", "Indeed, with hardship [will be] ease.", "تأكيدًا أن مع العسر يسرًا فلا تيأس."),
        QuranAyah(6097, 94, 7, "فَإِذَا فَرَغْتَ فَانصَبْ", "So when you have finished [your duties], then stand up [for worship].", "فإذا فرغت من أمور الدنيا وأشغالها فاجتهد في العبادة."),
        QuranAyah(6098, 94, 8, "وَإِلَىٰ رَبِّكَ فَارْغَب", "And to your Lord direct [your] longing.", "وإلى ربك وحده فارغب في دعائك ورجائك."),

        // 97. Al-Qadr (global IDs 6126..6130)
        QuranAyah(6126, 97, 1, "إِنَّا أَنزَلْنَاهُ فِي لَيْلَةِ الْقَدْرِ", "Indeed, We sent the Qur'an down during the Night of Decree.", "إنا أنزلنا القرآن في ليلة القدر ذات الشرف العظيم."),
        QuranAyah(6127, 97, 2, "وَمَا أَدْرَاكَ مَا لَيْلَةُ الْقَدْرِ", "And what can make you know what is the Night of Decree?", "تعظيم لشأن هذه الليلة المباركة."),
        QuranAyah(6128, 97, 3, "لَيْلَةُ الْقَدْرِ خَيْرٌ مِّنْ أَلْفِ شَهْرٍ", "The Night of Decree is better than a thousand months.", "العمل الصالح فيها خير من العمل في ألف شهر ليس فيها ليلة القدر."),
        QuranAyah(6129, 97, 4, "تَنَزَّلُ الْمَلَائِكَةُ وَالرُّوحُ فِيهَا بِإِذْنِ رَبِّهِم مِّن كُلِّ أَمْرٍ", "The angels and the Spirit descend therein by permission of their Lord for every matter.", "يكثر نزول الملائكة وجبريل عليه السلام فيها بإذن ربهم."),
        QuranAyah(6130, 97, 5, "سَلَامٌ هِيَ حَتَّىٰ مَطْلَعِ الْفَجْرِ", "Peace it is until the emergence of dawn.", "هي ليلة أمان وخير وبركة حتى طلوع الفجر."),

        // 103. Al-Asr (global IDs 6177..6179)
        QuranAyah(6177, 103, 1, "وَالْعَصْرِ", "By time,", "أقسم الله تعالى بالدهر والزمن."),
        QuranAyah(6178, 103, 2, "إِنَّ الْإِنسَانَ لَفِي خُسْرٍ", "Indeed, mankind is in loss,", "إن جنس الإنسان لفي هلاك ونقصان."),
        QuranAyah(6179, 103, 3, "إِلَّا الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ وَتَوَاصَوْا بِالْحَقِّ وَتَوَاصَوْا بِالصَّبْرِ", "Except for those who have believed and done righteous deeds and advised each other to truth and advised each other to patience.", "إلا الذين آمنوا بالله وعملوا الصالحات وتواصوا بالحق وبالصبر على طاعة الله."),

        // 105. Al-Fil (global IDs 6189..6193)
        QuranAyah(6189, 105, 1, "أَلَمْ تَرَ كَيْفَ فَعَلَ رَبُّكَ بِأَصْحَابِ الْفِيلِ", "Have you not considered, [O Muhammad], how your Lord dealt with the companions of the elephant?", "ألم تعلم كيف فعل ربك بأصحاب الفيل الذين قصدوا هدم الكعبة؟"),
        QuranAyah(6190, 105, 2, "أَلَمْ يَجْعَلْ كَيْدَهُمْ فِي تَضْلِيلٍ", "Did He not make their plan into misguidance?", "ألم يجعل تدبيرهم في هلاك وتضييع؟"),
        QuranAyah(6191, 105, 3, "وَأَرْسَلَ عَلَيْهِمْ طَيْرًا أَبَابِيلَ", "And He sent against them birds in flocks,", "وأرسل عليهم طيرًا جماعات متتابعة."),
        QuranAyah(6192, 105, 4, "تَرْمِيهِم بِحِجَارَةٍ مِّن سِجِّيلٍ", "Striking them with stones of hard clay,", "ترميهم بحجارة من طين متحجر."),
        QuranAyah(6193, 105, 5, "فَجَعَلَهُمْ كَعَصْفٍ مَّأْكُولٍ", "And He made them like eaten straw.", "فجعلهم كزرع يابس أكلته الدواب وداسته."),

        // 106. Quraysh (global IDs 6194..6197)
        QuranAyah(6194, 106, 1, "لِإِيلَافِ قُرَيْشٍ", "For the accustomed security of the Quraysh -", "اعجبوا لإلف قريش وأمنهم واستقرارهم."),
        QuranAyah(6195, 106, 2, "إِيلَافِهِمْ رِحْلَةَ الشِّتَاءِ وَالصَّيْفِ", "Their accustomed security [in] the caravan of winter and summer -", "ألفهم رحلتي التجارة إلى اليمن شتاءً وإلى الشام صيفًا."),
        QuranAyah(6196, 106, 3, "فَلْيَعْبُدُوا رَبَّ هَٰذَا الْبَيْتِ", "Let them worship the Lord of this House,", "فليشكروا الله ويعبدوا رب هذا البيت الحرام وحده."),
        QuranAyah(6197, 106, 4, "الَّذِي أَطْعَمَهُم مِّن جُوعٍ وَآمَنَهُم مِّنْ خَوْفٍ", "Who has fed them, [saving them] from hunger and made them safe, [saving them] from fear.", "الذي رزقهم من جوع وآمنهم من الخوف."),

        // 107. Al-Ma'un (global IDs 6198..6204)
        QuranAyah(6198, 107, 1, "أَرَأَيْتَ الَّذِي يُكَذِّبُ بِالدِّينِ", "Have you seen the one who denies the Recompense?", "هل رأيت حال من يكذب بالبعث والحساب؟"),
        QuranAyah(6199, 107, 2, "فَذَٰلِكَ الَّذِي يَدُعُّ الْيَتِيمَ", "For that is the one who drives away the orphan", "فهو الذي يدفع اليتيم بقسوة ولا يرحمه."),
        QuranAyah(6200, 107, 3, "وَلَا يَحُضُّ عَلَىٰ طَعَامِ الْمِسْكِينِ", "And does not encourage the feeding of the poor.", "ولا يحث غيره على إطعام الفقير المحتاج."),
        QuranAyah(6201, 107, 4, "فَوَيْلٌ لِّلْمُصَلِّينَ", "So woe to those who pray", "فعذاب وهلاك للمصلين المرائين."),
        QuranAyah(6202, 107, 5, "الَّذِينَ هُمْ عَن صَلَاتِهِمْ سَاهُونَ", "[But] who are heedless of their prayer -", "الذين هم عن صلاتهم غافلون يؤخرونها عن وقتها."),
        QuranAyah(6203, 107, 6, "الَّذِينَ هُمْ يُرَاءُونَ", "Those who make show [of their deeds]", "الذين يظهرون أعمالهم طلبًا لثناء الناس."),
        QuranAyah(6204, 107, 7, "وَيَمْنَعُونَ الْمَاعُونَ", "And withhold [simple] assistance.", "ويمنعون إعارة ما يحتاج إليه الجار من الأشياء البسيطة."),

        // 108. Al-Kawthar (global IDs 6205..6207)
        QuranAyah(6205, 108, 1, "إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ", "Indeed, We have granted you, [O Muhammad], al-Kawthar.", "إنا أعطيناك الخير الكثير، ومنه نهر الكوثر في الجنة."),
        QuranAyah(6206, 108, 2, "فَصَلِّ لِرَبِّكَ وَانْحَرْ", "So pray to your Lord and sacrifice [to Him alone].", "فأخلص لربك صلاتك واذبح نسكك له وحده."),
        QuranAyah(6207, 108, 3, "إِنَّ شَانِئَكَ هُوَ الْأَبْتَرُ", "Indeed, your enemy is the one cut off.", "إن مبغضك هو المنقطع ذكره من كل خير."),

        // 109. Al-Kafirun (global IDs 6208..6213)
        QuranAyah(6208, 109, 1, "قُلْ يَا أَيُّهَا الْكَافِرُونَ", "Say, 'O disbelievers,", "قل يا محمد للجاحدين لدين الله:"),
        QuranAyah(6209, 109, 2, "لَا أَعْبُدُ مَا تَعْبُدُونَ", "I do not worship what you worship.", "لا أعبد ما تعبدون من الأصنام والآلهة الباطلة."),
        QuranAyah(6210, 109, 3, "وَلَا أَنتُمْ عَابِدُونَ مَا أَعْبُدُ", "Nor are you worshippers of what I worship.", "ولا أنتم عابدون ما أعبده من الإله الواحد الحق."),
        QuranAyah(6211, 109, 4, "وَلَا أَنَا عَابِدٌ مَّا عَبَدتُّمْ", "Nor will I be a worshipper of what you worship.", "ولن أعبد ما عبدتم أبدًا."),
        QuranAyah(6212, 109, 5, "وَلَا أَنتُمْ عَابِدُونَ مَا أَعْبُدُ", "Nor will you be worshippers of what I worship.", "براءة كاملة من شركهم وتوحيد خالص لله."),
        QuranAyah(6213, 109, 6, "لَكُمْ دِينُكُمْ وَلِيَ دِينِ", "For you is your religion, and for me is my religion.'", "لكم دينكم الذي أصررتم عليه ولي ديني الحق."),

        // 110. An-Nasr (global IDs 6214..6216)
        QuranAyah(6214, 110, 1, "إِذَا جَاءَ نَصْرُ اللَّهِ وَالْفَتْحُ", "When the victory of Allah has come and the conquest,", "إذا جاءك نصر الله على أعدائك وفتح مكة."),
        QuranAyah(6215, 110, 2, "وَرَأَيْتَ النَّاسَ يَدْخُلُونَ فِي دِينِ اللَّهِ أَفْوَاجًا", "And you see the people entering into the religion of Allah in multitudes,", "ورأيت الناس يدخلون في الإسلام جماعات متتابعة."),
        QuranAyah(6216, 110, 3, "فَسَبِّحْ بِحَمْدِ رَبِّكَ وَاسْتَغْفِرْهُ ۚ إِنَّهُ كَانَ تَوَّابًا", "Then exalt [Him] with praise of your Lord and ask forgiveness of Him. Indeed, He is ever Accepting of repentance.", "فنزّه ربك واحمده شاكرًا واستغفره إنه يتوب على المنيبين."),

        // 111. Al-Masad (global IDs 6217..6221)
        QuranAyah(6217, 111, 1, "تَبَّتْ يَدَا أَبِي لَهَبٍ وَتَبَّ", "May the hands of Abu Lahab be ruined, and ruined is he.", "خسرت يدا أبي لهب وهلك لسعيه في إيذاء النبي ﷺ."),
        QuranAyah(6218, 111, 2, "مَا أَغْنَىٰ عَنْهُ مَالُهُ وَمَا كَسَبَ", "His wealth will not avail him or that which he gained.", "لم ينفعه ماله ولا ولده من عذاب الله."),
        QuranAyah(6219, 111, 3, "سَيَصْلَىٰ نَارًا ذَاتَ لَهَبٍ", "He will [enter to] burn in a Fire of [blazing] flame", "سيدخل نارًا متأججة ذات لهب شديد."),
        QuranAyah(6220, 111, 4, "وَامْرَأَتُهُ حَمَّالَةَ الْحَطَبِ", "And his wife [as well] - the carrier of firewood.", "وامرأته التي كانت تحمل الشوك لتؤذي به رسول الله."),
        QuranAyah(6221, 111, 5, "فِي جِيدِهَا حَبْلٌ مِّن مَّسَدٍ", "Around her neck is a rope of [twisted] fiber.", "في عنقها حبل محكم الفتل من ليف النار."),

        // 112. Al-Ikhlas (global IDs 6222..6225)
        QuranAyah(6222, 112, 1, "قُلْ هُوَ اللَّهُ أَحَدٌ", "Say, 'He is Allah, [who is] One,", "قل يا محمد: هو الله الواحد الأحد المتفرد بالكمال."),
        QuranAyah(6223, 112, 2, "اللَّهُ الصَّمَدُ", "Allah, the Eternal Refuge.", "الله المقصود في جميع الحوائج، الكامل في صفاته."),
        QuranAyah(6224, 112, 3, "لَمْ يَلِدْ وَلَمْ يُولَدْ", "He neither begets nor is born,", "ليس له ولد ولا والد، لاستغنائه عن كل شيء."),
        QuranAyah(6225, 112, 4, "وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ", "Nor is there to Him any equivalent.'", "وليس له مثيل ولا نظير ولا شبيه في خلقه."),

        // 113. Al-Falaq (global IDs 6226..6230)
        QuranAyah(6226, 113, 1, "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ", "Say, 'I seek refuge in the Lord of daybreak", "قل: ألتجئ وأعتصم برب الفجر والصبح."),
        QuranAyah(6227, 113, 2, "مِن شَرِّ مَا خَلَقَ", "From the evil of that which He created", "من شر جميع المخلوقات وأذاها."),
        QuranAyah(6228, 113, 3, "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ", "And from the evil of darkness when it settles", "ومن شر الليل إذا أظلم واشتد سواده."),
        QuranAyah(6229, 113, 4, "وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ", "And from the evil of the blowers in knots", "ومن شر الساحرات اللاتي ينفثن في العقد."),
        QuranAyah(6230, 113, 5, "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ", "And from the evil of an envier when he envies.'", "ومن شر كل حاسد يتمنى زوال النعمة عن غيره."),

        // 114. An-Nas (global IDs 6231..6236)
        QuranAyah(6231, 114, 1, "قُلْ أَعُوذُ بِرَبِّ النَّاسِ", "Say, 'I seek refuge in the Lord of mankind,", "قل: ألتجئ برب الناس المدبر لشؤونهم."),
        QuranAyah(6232, 114, 2, "مَلِكِ النَّاسِ", "The Sovereign of mankind.", "ملك الناس المتصرف فيهم."),
        QuranAyah(6233, 114, 3, "إِلَٰهِ النَّاسِ", "The God of mankind,", "إله الناس ومعبودهم بحق."),
        QuranAyah(6234, 114, 4, "مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ", "From the evil of the retreating whisperer -", "من شر الشيطان الذي يوسوس ثم يختفي عند ذكر الله."),
        QuranAyah(6235, 114, 5, "الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ", "Who whispers [evil] into the breasts of mankind -", "الذي يلقي الوساوس والشر في قلوب الناس."),
        QuranAyah(6236, 114, 6, "مِنَ الْجِنَّةِ وَالنَّاسِ", "From among the jinn and mankind.'", "من شياطين الجن وشياطين الإنس.")
    )

    // Standard Madani Mushaf (604 pages) start page for each Surah (1..114)
    val surahStartPages: Map<Int, Int> = mapOf(
        1 to 1, 2 to 2, 3 to 50, 4 to 77, 5 to 106, 6 to 128, 7 to 151, 8 to 177,
        9 to 187, 10 to 208, 11 to 221, 12 to 235, 13 to 249, 14 to 255, 15 to 262, 16 to 267,
        17 to 282, 18 to 293, 19 to 305, 20 to 312, 21 to 322, 22 to 332, 23 to 342, 24 to 350,
        25 to 359, 26 to 367, 27 to 377, 28 to 385, 29 to 396, 30 to 404, 31 to 411, 32 to 415,
        33 to 418, 34 to 428, 35 to 434, 36 to 440, 37 to 446, 38 to 453, 39 to 458, 40 to 467,
        41 to 477, 42 to 483, 43 to 489, 44 to 496, 45 to 499, 46 to 502, 47 to 507, 48 to 511,
        49 to 515, 50 to 518, 51 to 520, 52 to 523, 53 to 526, 54 to 528, 55 to 531, 56 to 534,
        57 to 537, 58 to 542, 59 to 545, 60 to 549, 61 to 551, 62 to 553, 63 to 554, 64 to 556,
        65 to 558, 66 to 560, 67 to 562, 68 to 564, 69 to 566, 70 to 568, 71 to 570, 72 to 572,
        73 to 574, 74 to 575, 75 to 577, 76 to 578, 77 to 580, 78 to 582, 79 to 583, 80 to 585,
        81 to 586, 82 to 587, 83 to 587, 84 to 589, 85 to 590, 86 to 591, 87 to 591, 88 to 592,
        89 to 593, 90 to 594, 91 to 595, 92 to 595, 93 to 596, 94 to 596, 95 to 597, 96 to 597,
        97 to 598, 98 to 598, 99 to 599, 100 to 599, 101 to 600, 102 to 600, 103 to 601, 104 to 601,
        105 to 601, 106 to 602, 107 to 602, 108 to 602, 109 to 603, 110 to 603, 111 to 603, 112 to 604,
        113 to 604, 114 to 604
    )

    // Standard Madani Mushaf start pages for Juz 1..30
    val juzStartPages: List<Int> = listOf(
        1, 22, 42, 62, 82, 102, 121, 142, 162, 182,
        201, 222, 242, 262, 282, 302, 322, 342, 362, 382,
        402, 422, 442, 462, 482, 502, 522, 542, 562, 582
    )

    fun startPageForSurah(surahId: Int): Int = surahStartPages[surahId] ?: 1

    fun surahNameForPage(page: Int): String {
        val surahId = surahStartPages.entries
            .filter { it.value <= page }
            .maxByOrNull { it.key }?.key ?: 1
        return allSurahsMetadata.getOrNull(surahId - 1)?.name ?: "الفاتحة"
    }

    fun buildOfflineMushafAyahs(): List<MushafAyahEntity> {
        val surahMap = allSurahsMetadata.associateBy { it.id }
        return initialOfflineAyahs.map { ayah ->
            val surah = surahMap[ayah.surahId]
            val page = surahStartPages[ayah.surahId] ?: 1
            MushafAyahEntity(
                globalAyahId = ayah.id,
                pageNumber = page,
                surahId = ayah.surahId,
                surahName = surah?.name ?: "",
                ayahNumber = ayah.ayahNumber,
                text = ayah.text,
                juzNumber = surah?.juzStart ?: 1
            )
        }
    }
}

