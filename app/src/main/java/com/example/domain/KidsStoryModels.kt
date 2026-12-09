package com.example.domain

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable

enum class KidsStoryCategory(
    val arabicTitle: String,
    val subtitleAr: String
) {
    PROPHETS(
        arabicTitle = "قصص الأنبياء",
        subtitleAr = "الأنبياء الخمسة والعشرون المذكورون في القرآن الكريم"
    ),
    QURAN_STORIES(
        arabicTitle = "قصص القرآن الكريم",
        subtitleAr = "عشر قصص قرآنية خالدة بالدروس والعبر"
    ),
    SAHABA(
        arabicTitle = "قصص الصحابة",
        subtitleAr = "مواقف صادقة من سيرة الصحابة الكرام رضي الله عنهم"
    ),
    MANNERS_ETHICS(
        arabicTitle = "الأخلاق والآداب",
        subtitleAr = "قيم الصدق والأمانة وبر الوالدين والرحمة"
    ),
    TALES_LESSONS(
        arabicTitle = "قصص وعبر للأطفال",
        subtitleAr = "حكايات نبوية وقرآنية تربي القلب على الشكر واليقين"
    )
}

enum class KidsAgeGroup(
    val labelAr: String,
    val badgeAr: String,
    val shortHintAr: String
) {
    AGE_4_6(
        labelAr = "٤–٦ سنوات",
        badgeAr = "براعم",
        shortHintAr = "حكاية دافئة بسيطة وسهلة"
    ),
    AGE_7_9(
        labelAr = "٧–٩ سنوات",
        badgeAr = "ناشئة",
        shortHintAr = "القصة كاملة بأسلوب شيّق"
    ),
    AGE_10_12(
        labelAr = "١٠–١٢ سنة",
        badgeAr = "فتيان",
        shortHintAr = "تفاصيل أعمق وتأمل في الآيات"
    )
}

enum class StoryCompletionStatus(
    val labelAr: String,
    val badgeDescriptionAr: String
) {
    COMPLETE(
        labelAr = "مكتملة",
        badgeDescriptionAr = "حكاية كاملة متعددة الفصول لـ ٣ أعمار بشرح مبسط وأنشطة"
    ),
    PARTIAL(
        labelAr = "موجز قرآني موثق",
        badgeDescriptionAr = "القدر الثابت في القرآن والتفسير دون زيادة أو اختلاق بصياغة لـ ٣ أعمار"
    ),
    STRUCTURE_ONLY(
        labelAr = "قيد الإعداد",
        badgeDescriptionAr = "بطاقة موثقة في الكتالوج"
    )
}

/**
 * Watercolor illustration visual motifs. When [KidsIllustrationAsset.drawableResId] is present,
 * the reader displays the bespoke generated watercolor picture-book artwork. Otherwise, a dedicated
 * layered Compose gouache/watercolor artwork scene matching [KidsSceneMotif] + [KidsSceneBeat]
 * renders cleanly with zero per-frame allocations.
 */
enum class KidsSceneMotif {
    STARLIGHT_SANCTUARY,
    OCEAN_ARK,
    OLIVE_CAVE_DAWN,
    HOOPOE_GARDEN,
    MECCA_VALLEY_ELEPHANTS,
    WHALE_DEEP_SEA,
    DESERT_STARS_WELL,
    PALM_OASIS_SPRING,
    MOSQUE_CRESCENT_NIGHT,
    CLOUD_RAIN_GARDEN,
    KIND_SCALES_MARKET,
    MOUNTAIN_LIGHT_DAWN,
    PARADISE_RIVERS_GARDEN,
    AD_DESERT_WINDS,
    THAMUD_ROCK_VALLEY,
    PARTED_SEA_SUNRISE,
    SINAI_LIGHT_MOUNTAIN,
    IRON_GATES_MOUNTAIN,
    TWO_SEAS_CONFLUENCE,
    YUSUF_WELL_STARS_WHEAT,
    MAKKAH_NIGHT_HIJRAH,
    TWO_GARDENS_VINEYARD
}

/**
 * Event-level visual beat ensuring every single page inside a book renders a distinct,
 * scene-appropriate illustration (props, weather, time of day, and focal point) instead of repeating artwork.
 */
enum class KidsSceneBeat {
    DEFAULT,
    CREATION_DAWN,
    KNOWLEDGE_LIGHT,
    MERCY_REPENTANCE,
    CARPENTRY_SHIPYARD,
    ANIMAL_PAIRS,
    FLOOD_WAVES,
    RAINBOW_LANDING,
    STARLIGHT_WONDER,
    FIRE_COOLNESS,
    KAABA_FOUNDATIONS,
    ZAMZAM_SPRING,
    STAR_DREAM,
    DESERT_WELL,
    PALACE_WISDOM,
    GRAIN_HARVEST,
    NILE_BASKET,
    SINAI_FLAME,
    PARTED_SEA_CROSSING,
    MANNA_OASIS,
    HOOPOE_FLIGHT,
    CRYSTAL_COURT,
    ANT_VALLEY,
    WHALE_DEPTHS,
    PUMPKIN_SHORE,
    CAVE_SLEEPERS,
    MORNING_MARKET,
    ELEPHANT_MIRACLE,
    BIRDS_ABABIL,
    HIJRAH_SPIDER_CAVE,
    MADINAH_LANTERNS,
    BREAD_SHARING,
    WATER_BOWL_MERCY,
    PARENTS_HOME,
    ROCK_CAVE_THREE,
    RAIN_CLOUD_FARM,
    WISDOM_SCROLLS,
    IRON_BARRIER,
    TWO_SEAS_BOAT,
    // Extended story-beat environments for deeper multi-chapter storytelling
    VALLEY_WARNING_DAWN,
    VILLAGE_COURTYARD_DIALOGUE,
    TIMBER_PLANKS_WORKSHOP,
    DARK_CLOUDS_RISING,
    DOVE_OLIVE_HORIZON,
    SUNRISE_THANKSGIVING,
    SHEPHERD_HILLS,
    WELL_CARAVAN_LANTERN,
    STONE_VALLEY_CAMEL,
    STORM_WIND_DESERT,
    OLIVE_GROVE_HEALING,
    FOUNTAIN_PALMS,
    MIHRAB_BLOSSOMS,
    HARBOR_SAIL,
    QUIET_NIGHT_PRAYER,
    ARMOR_FORGE_MOUNTAIN
}

enum class KidsPageLayoutStyle {
    PLATE_FEATURE,
    EDITORIAL_INSET,
    CHAPTER_OPENING,
    TEXT_FOCUS,
    SACRED_REFLECTION,
    CLOSING_REFLECTION
}

enum class KidsArtworkBacking(val labelAr: String) {
    BESPOKE_GENERATED_RASTER("لوحة فنية مرسومة خصيصًا"),
    CURATED_RASTER("لوحة قصصية معتمدة"),
    PROCEDURAL_STORY_SCENE("مشهد قصصي مرسوم باليد الرقمية")
}

@Immutable
data class KidsGlossaryTerm(
    val wordAr: String,
    val meaningAr: String
)

@Immutable
data class KidsPageInteractivePrompt(
    val questionAr: String,
    val options: List<String>,
    val correctIndex: Int,
    val feedbackAr: String
)

@Immutable
data class KidsIllustrationAsset(
    @param:DrawableRes val drawableResId: Int? = null,
    val sceneMotif: KidsSceneMotif,
    val captionAr: String,
    val isAiWatercolorArtwork: Boolean = drawableResId != null,
    val backing: KidsArtworkBacking = if (drawableResId != null) {
        KidsArtworkBacking.BESPOKE_GENERATED_RASTER
    } else {
        KidsArtworkBacking.PROCEDURAL_STORY_SCENE
    },
    val sceneArtNoteAr: String = "",
    val sceneBeat: KidsSceneBeat = KidsSceneBeat.DEFAULT
)

@Immutable
data class KidsStoryPage(
    val pageNumber: Int,
    val headingAr: String,
    val textAr: String,
    val paragraphsAr: List<String> = textAr
        .split("\n\n", "\n")
        .map { it.trim() }
        .filter { it.isNotEmpty() },
    val referenceVerseOrHadithAr: String? = null,
    val illustration: KidsIllustrationAsset,
    val layoutStyle: KidsPageLayoutStyle = if (pageNumber % 2 == 1) {
        KidsPageLayoutStyle.PLATE_FEATURE
    } else {
        KidsPageLayoutStyle.EDITORIAL_INSET
    },
    val verseExplanationAr: String? = null,
    val glossary: List<KidsGlossaryTerm> = emptyList(),
    val interactivePrompt: KidsPageInteractivePrompt? = null,
    val isChapterOpening: Boolean = false
)

@Immutable
data class KidsStoryChapter(
    val id: String,
    val titleAr: String,
    val subtitleAr: String? = null,
    val pages: List<KidsStoryPage>
)

@Immutable
data class KidsComprehensionQuestion(
    val questionAr: String,
    val suggestedAnswerAr: String
)

@Immutable
data class KidsQuizQuestion(
    val id: String,
    val questionAr: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationAr: String
)

@Immutable
data class KidsOrderStep(
    val stepId: String,
    val correctPosition: Int,
    val eventAr: String
)

@Immutable
data class KidsPracticalActivity(
    val titleAr: String,
    val instructionAr: String,
    val rewardBadgeAr: String
)

@Immutable
data class KidsAgeLevelContent(
    val chapters: List<KidsStoryChapter>,
    val lessonsLearned: List<String>,
    val comprehensionQuestions: List<KidsComprehensionQuestion>,
    val quizQuestions: List<KidsQuizQuestion>,
    val orderingActivityTitleAr: String = "رتّب أحداث القصة من البداية للنهاية",
    val orderingSteps: List<KidsOrderStep>,
    val practicalActivity: KidsPracticalActivity
) {
    val totalPages: Int = chapters.sumOf { it.pages.size }

    fun flattenedPages(): List<Pair<KidsStoryChapter, KidsStoryPage>> =
        chapters.flatMap { ch -> ch.pages.map { page -> ch to page } }
}

@Immutable
data class KidsStoryBook(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val category: KidsStoryCategory,
    val authorOrSource: String,
    val recommendedAgeGroups: List<KidsAgeGroup> = KidsAgeGroup.entries,
    val coverIllustration: KidsIllustrationAsset,
    val descriptionAr: String,
    val status: StoryCompletionStatus,
    val statusNoteAr: String? = null,
    val verifiedSources: List<String>,
    val keyMoralAr: String,
    val orderIndex: Int = 0,
    val prophetRankNumber: Int? = null,
    val ageContents: Map<KidsAgeGroup, KidsAgeLevelContent>
) {
    fun resolveContent(preferredAge: KidsAgeGroup): Pair<KidsAgeGroup, KidsAgeLevelContent?> {
        ageContents[preferredAge]?.let { return preferredAge to it }
        val fallback = KidsAgeGroup.entries.firstOrNull { ageContents.containsKey(it) }
        return (fallback ?: preferredAge) to (fallback?.let { ageContents[it] })
    }

    fun hasDistinctAllAges(): Boolean {
        if (ageContents.size < 3) return false
        val texts = KidsAgeGroup.entries.map { age ->
            ageContents[age]?.chapters?.joinToString("\n") { ch ->
                ch.pages.joinToString("\n") { it.textAr }
            }.orEmpty()
        }
        return texts.distinct().size == 3 && texts.all { it.isNotBlank() }
    }

    fun hasIdenticalEventCountAcrossAges(): Boolean {
        if (ageContents.size < 3) return false
        val counts = KidsAgeGroup.entries.map { age -> ageContents[age]?.totalPages ?: -1 }
        return counts.distinct().size == 1 && counts.first() > 0
    }
}

@Immutable
data class KidsReadingProgressRecord(
    val bookId: String,
    val ageGroupName: String,
    val chapterIndex: Int,
    val pageIndex: Int,
    val totalPages: Int,
    val activityCompleted: Boolean = false,
    val quizScore: Int = 0,
    val quizTotal: Int = 0,
    val updatedAtMillis: Long = 0L
) {
    val progressFraction: Float
        get() = if (totalPages <= 0) 0f else ((pageIndex + 1).toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)
}

@Immutable
data class KidsBookmarkRecord(
    val bookId: String,
    val bookTitleAr: String,
    val chapterId: String,
    val pageNumber: Int,
    val ageGroupName: String,
    val savedAtMillis: Long = 0L
)

@Immutable
data class KidsIllustrationCoverageSummary(
    val totalBooks: Int,
    val booksWithRasterCover: Int,
    val booksAwaitingCustomRaster: List<String>,
    val totalPagesAcrossAllAges: Int,
    val pagesWithRasterPlate: Int,
    val pagesWithProceduralScene: Int,
    val uniqueRasterDrawablesCount: Int,
    val drawableToBookIds: Map<Int, List<String>>
)

object KidsIllustrationCoverageAudit {
    fun countCoverRasterBooks(books: List<KidsStoryBook>): Int =
        books.count { it.coverIllustration.drawableResId != null }

    fun analyze(books: List<KidsStoryBook>): KidsIllustrationCoverageSummary {
        val drawableUsage = linkedMapOf<Int, MutableSet<String>>()
        var booksWithRaster = 0
        val awaitingBooks = mutableListOf<String>()
        var totalPages = 0
        var rasterPages = 0
        var proceduralPages = 0

        books.forEach { book ->
            var bookHasRaster = false
            book.coverIllustration.drawableResId?.let { resId ->
                bookHasRaster = true
                drawableUsage.getOrPut(resId) { linkedSetOf() }.add(book.id)
            }
            book.ageContents.values.forEach { ageContent ->
                ageContent.flattenedPages().forEach { (_, page) ->
                    totalPages += 1
                    val resId = page.illustration.drawableResId
                    if (resId != null) {
                        rasterPages += 1
                        bookHasRaster = true
                        drawableUsage.getOrPut(resId) { linkedSetOf() }.add(book.id)
                    } else {
                        proceduralPages += 1
                    }
                }
            }
            if (bookHasRaster) {
                booksWithRaster += 1
            } else {
                awaitingBooks += book.id
            }
        }

        return KidsIllustrationCoverageSummary(
            totalBooks = books.size,
            booksWithRasterCover = booksWithRaster,
            booksAwaitingCustomRaster = awaitingBooks,
            totalPagesAcrossAllAges = totalPages,
            pagesWithRasterPlate = rasterPages,
            pagesWithProceduralScene = proceduralPages,
            uniqueRasterDrawablesCount = drawableUsage.size,
            drawableToBookIds = drawableUsage.mapValues { it.value.toList() }
        )
    }
}
