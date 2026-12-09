package com.example.domain

/**
 * Bounded LRU cache for materialized [KidsAgeLevelContent] instances keyed by (bookId, ageGroup).
 * Keeps low-RAM devices fast by avoiding eager allocation of all 45 x 3 age books on shelf startup
 * and releases memory when leaving the Kids library.
 */
object KidsStoryContentCache {
    private const val MAX_ENTRIES = 18

    private val lock = Any()
    private val cache = object : LinkedHashMap<Pair<String, KidsAgeGroup>, KidsAgeLevelContent>(24, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Pair<String, KidsAgeGroup>, KidsAgeLevelContent>?): Boolean {
            return size > MAX_ENTRIES
        }
    }

    fun getOrPut(
        bookId: String,
        ageGroup: KidsAgeGroup,
        factory: () -> KidsAgeLevelContent
    ): KidsAgeLevelContent {
        val key = bookId to ageGroup
        synchronized(lock) {
            cache[key]?.let { return it }
        }
        val built = factory()
        synchronized(lock) {
            cache[key] = built
        }
        return built
    }

    fun cachedSize(): Int = synchronized(lock) { cache.size }

    fun evictAll() {
        synchronized(lock) { cache.clear() }
    }
}

/**
 * Lazy read-only [Map] implementation that answers metadata lookups ([keys], [containsKey], [size])
 * with zero allocations and materializes individual [KidsAgeLevelContent] levels on demand via
 * [KidsStoryContentCache].
 */
class LazyKidsAgeContentMap(
    private val bookId: String,
    override val keys: Set<KidsAgeGroup> = KidsAgeGroup.entries.toSet(),
    private val materialize: (KidsAgeGroup) -> KidsAgeLevelContent
) : AbstractMap<KidsAgeGroup, KidsAgeLevelContent>() {

    override val size: Int
        get() = keys.size

    override fun containsKey(key: KidsAgeGroup): Boolean = key in keys

    override fun get(key: KidsAgeGroup): KidsAgeLevelContent? {
        if (key !in keys) return null
        return KidsStoryContentCache.getOrPut(bookId, key) { materialize(key) }
    }

    override val entries: Set<Map.Entry<KidsAgeGroup, KidsAgeLevelContent>>
        get() = keys.mapTo(linkedSetOf()) { age ->
            val value = get(age)!!
            java.util.AbstractMap.SimpleImmutableEntry(age, value)
        }
}

/**
 * One unified story scene shared across ALL 3 age groups ([KidsAgeGroup.AGE_4_6], [AGE_7_9], [AGE_10_12]).
 * Using one unified list guarantees zero plot/event deletion for younger or older children while
 * tailoring warm Egyptian Arabic phrasing, multi-paragraph storytelling, `"يعني إيه الكلام ده؟"`
 * explanations, glossary terms, and optional curiosity prompts per age.
 */
data class KidsUnifiedScene(
    val heading4to6: String,
    val heading7to9: String = heading4to6,
    val heading10to12: String = heading7to9,
    val text4to6: String,
    val text7to9: String,
    val text10to12: String,
    val illustration: KidsIllustrationAsset,
    val referenceVerseOrHadithAr: String? = null,
    val verseExplanation4to6: String? = null,
    val verseExplanation7to9: String? = verseExplanation4to6,
    val verseExplanation10to12: String? = verseExplanation7to9,
    val glossary4to6: List<KidsGlossaryTerm> = emptyList(),
    val glossary7to9: List<KidsGlossaryTerm> = glossary4to6,
    val glossary10to12: List<KidsGlossaryTerm> = glossary7to9,
    val interactivePrompt4to6: KidsPageInteractivePrompt? = null,
    val interactivePrompt7to9: KidsPageInteractivePrompt? = interactivePrompt4to6,
    val interactivePrompt10to12: KidsPageInteractivePrompt? = interactivePrompt7to9,
    val layoutStyle: KidsPageLayoutStyle? = null
)

data class KidsUnifiedChapter(
    val idPrefix: String,
    val title4to6: String,
    val title7to9: String = title4to6,
    val title10to12: String = title7to9,
    val subtitle4to6: String? = null,
    val subtitle7to9: String? = subtitle4to6,
    val subtitle10to12: String? = subtitle7to9,
    val scenes: List<KidsUnifiedScene>
)

data class KidsUnifiedBookSpec(
    val chapters: List<KidsUnifiedChapter>,
    val lessons4to6: List<String>,
    val lessons7to9: List<String>,
    val lessons10to12: List<String>,
    val comprehension4to6: List<KidsComprehensionQuestion>,
    val comprehension7to9: List<KidsComprehensionQuestion>,
    val comprehension10to12: List<KidsComprehensionQuestion>,
    val quiz4to6: List<KidsQuizQuestion>,
    val quiz7to9: List<KidsQuizQuestion>,
    val quiz10to12: List<KidsQuizQuestion>,
    val ordering4to6: List<KidsOrderStep>,
    val ordering7to9: List<KidsOrderStep>,
    val ordering10to12: List<KidsOrderStep>,
    val activity4to6: KidsPracticalActivity,
    val activity7to9: KidsPracticalActivity,
    val activity10to12: KidsPracticalActivity
) {
    fun buildForAge(age: KidsAgeGroup): KidsAgeLevelContent {
        var pageNum = 1
        val totalBookPages = chapters.sumOf { it.scenes.size }

        val mappedChapters = chapters.mapIndexed { chIdx, ch ->
            val chTitle = when (age) {
                KidsAgeGroup.AGE_4_6 -> ch.title4to6
                KidsAgeGroup.AGE_7_9 -> ch.title7to9
                KidsAgeGroup.AGE_10_12 -> ch.title10to12
            }
            val chSubtitle = when (age) {
                KidsAgeGroup.AGE_4_6 -> ch.subtitle4to6
                KidsAgeGroup.AGE_7_9 -> ch.subtitle7to9
                KidsAgeGroup.AGE_10_12 -> ch.subtitle10to12
            }
            val mappedPages = ch.scenes.mapIndexed { sceneIdx, sc ->
                val num = pageNum++
                val isFirstPageOfChapter = sceneIdx == 0
                val isVeryLastPage = num == totalBookPages

                val heading = when (age) {
                    KidsAgeGroup.AGE_4_6 -> sc.heading4to6
                    KidsAgeGroup.AGE_7_9 -> sc.heading7to9
                    KidsAgeGroup.AGE_10_12 -> sc.heading10to12
                }
                val text = when (age) {
                    KidsAgeGroup.AGE_4_6 -> sc.text4to6
                    KidsAgeGroup.AGE_7_9 -> sc.text7to9
                    KidsAgeGroup.AGE_10_12 -> sc.text10to12
                }.trim()
                val explanation = when (age) {
                    KidsAgeGroup.AGE_4_6 -> sc.verseExplanation4to6
                    KidsAgeGroup.AGE_7_9 -> sc.verseExplanation7to9
                    KidsAgeGroup.AGE_10_12 -> sc.verseExplanation10to12
                }
                val glossary = when (age) {
                    KidsAgeGroup.AGE_4_6 -> sc.glossary4to6
                    KidsAgeGroup.AGE_7_9 -> sc.glossary7to9
                    KidsAgeGroup.AGE_10_12 -> sc.glossary10to12
                }
                val prompt = when (age) {
                    KidsAgeGroup.AGE_4_6 -> sc.interactivePrompt4to6
                    KidsAgeGroup.AGE_7_9 -> sc.interactivePrompt7to9
                    KidsAgeGroup.AGE_10_12 -> sc.interactivePrompt10to12
                }

                val resolvedLayout = sc.layoutStyle ?: resolveDefaultPageLayout(
                    pageNum = num,
                    isFirstPageOfChapter = isFirstPageOfChapter,
                    isLastPageOfBook = isVeryLastPage,
                    hasSacredVerse = !sc.referenceVerseOrHadithAr.isNullOrBlank(),
                    hasRasterPlate = sc.illustration.drawableResId != null
                )

                KidsStoryPage(
                    pageNumber = num,
                    headingAr = heading,
                    textAr = text,
                    paragraphsAr = text
                        .split("\n\n", "\n")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() },
                    referenceVerseOrHadithAr = sc.referenceVerseOrHadithAr,
                    illustration = sc.illustration,
                    layoutStyle = resolvedLayout,
                    verseExplanationAr = explanation,
                    glossary = glossary,
                    interactivePrompt = prompt,
                    isChapterOpening = isFirstPageOfChapter
                )
            }
            KidsStoryChapter(
                id = "${ch.idPrefix}_${age.name.lowercase()}_c${chIdx + 1}",
                titleAr = chTitle,
                subtitleAr = chSubtitle,
                pages = mappedPages
            )
        }

        return when (age) {
            KidsAgeGroup.AGE_4_6 -> KidsAgeLevelContent(
                chapters = mappedChapters,
                lessonsLearned = lessons4to6,
                comprehensionQuestions = comprehension4to6,
                quizQuestions = quiz4to6,
                orderingSteps = ordering4to6,
                practicalActivity = activity4to6
            )
            KidsAgeGroup.AGE_7_9 -> KidsAgeLevelContent(
                chapters = mappedChapters,
                lessonsLearned = lessons7to9,
                comprehensionQuestions = comprehension7to9,
                quizQuestions = quiz7to9,
                orderingSteps = ordering7to9,
                practicalActivity = activity7to9
            )
            KidsAgeGroup.AGE_10_12 -> KidsAgeLevelContent(
                chapters = mappedChapters,
                lessonsLearned = lessons10to12,
                comprehensionQuestions = comprehension10to12,
                quizQuestions = quiz10to12,
                orderingSteps = ordering10to12,
                practicalActivity = activity10to12
            )
        }
    }

    private fun resolveDefaultPageLayout(
        pageNum: Int,
        isFirstPageOfChapter: Boolean,
        isLastPageOfBook: Boolean,
        hasSacredVerse: Boolean,
        hasRasterPlate: Boolean
    ): KidsPageLayoutStyle = when {
        isFirstPageOfChapter -> KidsPageLayoutStyle.CHAPTER_OPENING
        isLastPageOfBook -> KidsPageLayoutStyle.CLOSING_REFLECTION
        hasRasterPlate -> KidsPageLayoutStyle.PLATE_FEATURE
        hasSacredVerse && pageNum % 3 == 0 -> KidsPageLayoutStyle.SACRED_REFLECTION
        pageNum % 3 == 2 -> KidsPageLayoutStyle.TEXT_FOCUS
        else -> KidsPageLayoutStyle.EDITORIAL_INSET
    }
}

fun buildLazyKidsBook(
    id: String,
    titleAr: String,
    subtitleAr: String,
    category: KidsStoryCategory,
    authorOrSource: String,
    coverIllustration: KidsIllustrationAsset,
    descriptionAr: String,
    status: StoryCompletionStatus,
    statusNoteAr: String? = null,
    verifiedSources: List<String>,
    keyMoralAr: String,
    orderIndex: Int = 0,
    prophetRankNumber: Int? = null,
    specFactory: () -> KidsUnifiedBookSpec
): KidsStoryBook {
    return KidsStoryBook(
        id = id,
        titleAr = titleAr,
        subtitleAr = subtitleAr,
        category = category,
        authorOrSource = authorOrSource,
        coverIllustration = coverIllustration,
        descriptionAr = descriptionAr,
        status = status,
        statusNoteAr = statusNoteAr,
        verifiedSources = verifiedSources,
        keyMoralAr = keyMoralAr,
        orderIndex = orderIndex,
        prophetRankNumber = prophetRankNumber,
        ageContents = LazyKidsAgeContentMap(bookId = id) { age ->
            specFactory().buildForAge(age)
        }
    )
}
