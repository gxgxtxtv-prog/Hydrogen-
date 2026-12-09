package com.example.ui.kids

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.KidsAgeLevelContent
import com.example.domain.KidsIllustrationAsset
import com.example.domain.KidsPageLayoutStyle
import com.example.domain.KidsStoryBook
import com.example.domain.KidsStoryChapter
import com.example.domain.KidsStoryPage
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.CairoFont
import com.example.viewmodel.KidsReaderUiState

/**
 * Single authentic printed cotton/night-slate book leaf with spine gutter shadow,
 * subtle arabesque border rules, centered editorial reading column, multi-paragraph typesetting,
 * and 6 deliberate narrative page compositions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BoundPrintedBookSheet(
    book: KidsStoryBook,
    state: KidsReaderUiState,
    content: KidsAgeLevelContent,
    flatPages: List<Pair<KidsStoryChapter, KidsStoryPage>>,
    pageIdx: Int,
    sheetBg: Color,
    sheetBorder: Color,
    darkSystem: Boolean,
    isBookmarked: Boolean,
    isSpeaking: Boolean,
    ttsUnavailable: Boolean,
    onToggleSpeak: (String) -> Unit,
    onSelectQuizOption: (String, Int) -> Unit,
    onSubmitQuiz: () -> Unit,
    onMoveOrderingStep: (Int, Int) -> Unit,
    onResetOrderingPuzzle: () -> Unit,
    onCheckOrderingPuzzle: () -> Unit,
    onCompletePracticalActivity: () -> Unit,
    onOpenZoomIllustration: (KidsIllustrationAsset) -> Unit,
    onNavigateBack: () -> Unit
) {
    val accent = remember(book.category) {
        when (book.category) {
            com.example.domain.KidsStoryCategory.PROPHETS -> KidsStoryPalette.HoneyAmber
            com.example.domain.KidsStoryCategory.QURAN_STORIES -> KidsStoryPalette.SkyLapis
            com.example.domain.KidsStoryCategory.SAHABA -> KidsStoryPalette.SageEmerald
            com.example.domain.KidsStoryCategory.MANNERS_ETHICS -> KidsStoryPalette.CoralBerry
            com.example.domain.KidsStoryCategory.TALES_LESSONS -> KidsStoryPalette.IndigoTwilight
        }
    }
    val tintBg = remember(book.category, darkSystem) {
        when (book.category) {
            com.example.domain.KidsStoryCategory.PROPHETS -> if (darkSystem) KidsStoryPalette.HoneyContainerDark else KidsStoryPalette.HoneyContainerLight
            com.example.domain.KidsStoryCategory.QURAN_STORIES -> if (darkSystem) KidsStoryPalette.SkyContainerDark else KidsStoryPalette.SkyContainerLight
            com.example.domain.KidsStoryCategory.SAHABA -> if (darkSystem) KidsStoryPalette.SageContainerDark else KidsStoryPalette.SageContainerLight
            com.example.domain.KidsStoryCategory.MANNERS_ETHICS -> if (darkSystem) KidsStoryPalette.CoralContainerDark else KidsStoryPalette.CoralContainerLight
            com.example.domain.KidsStoryCategory.TALES_LESSONS -> if (darkSystem) KidsStoryPalette.IndigoContainerDark else KidsStoryPalette.IndigoContainerLight
        }
    }
    val inkPrimary = if (darkSystem) Color(0xFFF1EAE0) else Color(0xFF231910)
    val inkMuted = if (darkSystem) Color(0xFFA7B5B8) else Color(0xFF6B5A45)
    val ornamentRule = KidsStoryPalette.InkGoldRule.copy(alpha = if (darkSystem) 0.45f else 0.56f)

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(sheetBg)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val gutterW = (w * 0.06f).coerceIn(14f, 40f)
                val gutterBrush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = if (darkSystem) 0.22f else 0.07f),
                        Color.Black.copy(alpha = if (darkSystem) 0.40f else 0.14f)
                    ),
                    startX = w - gutterW,
                    endX = w
                )
                val inset = 18f
                val cornerDiamond = Path()
                onDrawBehind {
                    drawRect(brush = gutterBrush, topLeft = Offset(w - gutterW, 0f), size = Size(gutterW, h))
                    drawRect(
                        color = ornamentRule.copy(alpha = 0.24f),
                        topLeft = Offset(inset, inset),
                        size = Size((w - inset * 2f).coerceAtLeast(1f), (h - inset * 2f).coerceAtLeast(1f)),
                        style = Stroke(width = 1.3f)
                    )
                    val d = 5f
                    listOf(
                        Offset(inset, inset),
                        Offset(w - inset, inset),
                        Offset(inset, h - inset),
                        Offset(w - inset, h - inset)
                    ).forEach { pt ->
                        cornerDiamond.reset()
                        cornerDiamond.moveTo(pt.x, pt.y - d)
                        cornerDiamond.lineTo(pt.x + d, pt.y)
                        cornerDiamond.lineTo(pt.x, pt.y + d)
                        cornerDiamond.lineTo(pt.x - d, pt.y)
                        cornerDiamond.close()
                        drawPath(cornerDiamond, color = ornamentRule.copy(alpha = 0.52f))
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 22.dp, end = 24.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.isFallbackContent) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = KidsStoryPalette.HoneyAmber.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        "موجز موثق • يُعرض بصياغة (${state.resolvedAgeGroup.labelAr}).",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = inkPrimary
                    )
                }
            }

            if (pageIdx >= flatPages.size) {
                FolioOrnamentDivider(
                    label = "ختام الحكاية • التدبر والأنشطة",
                    accent = accent,
                    ruleColor = ornamentRule
                )
                KidsLearningSuiteSection(
                    bookTitleAr = book.titleAr,
                    content = content,
                    selectedQuizAnswers = state.selectedQuizAnswers,
                    isQuizSubmitted = state.isQuizSubmitted,
                    orderingSteps = state.orderingSteps,
                    orderingFeedback = state.orderingFeedback,
                    isPracticalActivityCompleted = state.isPracticalActivityCompleted,
                    onSelectQuizOption = onSelectQuizOption,
                    onSubmitQuiz = onSubmitQuiz,
                    onMoveOrderingStep = onMoveOrderingStep,
                    onResetOrderingPuzzle = onResetOrderingPuzzle,
                    onCheckOrderingPuzzle = onCheckOrderingPuzzle,
                    onCompletePracticalActivity = onCompletePracticalActivity,
                    onBackToCatalog = onNavigateBack
                )
                return@Column
            }

            val (chapter, page) = flatPages[pageIdx]
            var selectedGlossaryIdx by remember(book.id, state.resolvedAgeGroup, pageIdx) {
                mutableStateOf<Int?>(null)
            }
            var selectedPromptIdx by remember(book.id, state.resolvedAgeGroup, pageIdx) {
                mutableStateOf<Int?>(null)
            }

            // Running Book Header + Audio Narrate Pill + Bookmark Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = chapter.titleAr,
                    fontFamily = CairoFont,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val speakPayload = remember(page) {
                        buildString {
                            append(page.headingAr)
                            append(". ")
                            append(page.textAr)
                            page.verseExplanationAr?.takeIf { it.isNotBlank() }?.let {
                                append(". ")
                                append(it)
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSpeaking) accent else tintBg.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, ornamentRule.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleSpeak(speakPayload) }
                            .testTag("kids_tts_toggle_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (isSpeaking) "إيقاف القراءة الصوتية" else "استمع للصفحة",
                                tint = if (isSpeaking) Color.White else accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isSpeaking) "إيقاف" else "استمع",
                                fontFamily = CairoFont,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSpeaking) Color.White else accent
                            )
                        }
                    }
                    if (isBookmarked) {
                        Icon(
                            Icons.Default.Bookmark,
                            contentDescription = "صفحة محفوظة",
                            tint = KidsStoryPalette.HoneyAmber,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (ttsUnavailable) {
                Text(
                    text = "القراءة الصوتية بالعربية غير متوفرة في إعدادات النطق على هذا الجهاز حاليًا.",
                    fontFamily = CairoFont,
                    style = MaterialTheme.typography.labelSmall,
                    color = inkMuted,
                    modifier = Modifier.testTag("kids_tts_unavailable_hint")
                )
            }

            HorizontalDivider(color = ornamentRule.copy(alpha = 0.35f), thickness = 0.8.dp)

            val paragraphs = page.paragraphsAr
            val splitMid = ((paragraphs.size + 1) / 2).coerceAtLeast(1)

            when (page.layoutStyle) {
                KidsPageLayoutStyle.CHAPTER_OPENING -> {
                    ChapterOpeningHeader(
                        chapterTitle = chapter.titleAr,
                        chapterSubtitle = chapter.subtitleAr,
                        accent = accent,
                        tintBg = tintBg,
                        ornamentRule = ornamentRule,
                        inkMuted = inkMuted
                    )
                    PrintedPlateMatFrame(
                        asset = page.illustration,
                        pageIdx = pageIdx,
                        inkMuted = inkMuted,
                        ornamentRule = ornamentRule,
                        aspectRatio = 4f / 3f,
                        horizontalInset = false,
                        onClickZoom = { onOpenZoomIllustration(page.illustration) }
                    )
                    StoryHeading(text = page.headingAr, accent = accent)
                    EditorialParagraphs(paragraphs = paragraphs, fontSizeSp = state.fontSizeSp, inkColor = inkPrimary)
                    SacredAndExplanationBlock(
                        verseOrHadithAr = page.referenceVerseOrHadithAr,
                        verseExplanationAr = page.verseExplanationAr,
                        pageIdx = pageIdx,
                        fontSizeSp = state.fontSizeSp,
                        tintBg = tintBg,
                        inkColor = inkPrimary,
                        ruleColor = ornamentRule,
                        darkSystem = darkSystem
                    )
                }

                KidsPageLayoutStyle.PLATE_FEATURE -> {
                    PrintedPlateMatFrame(
                        asset = page.illustration,
                        pageIdx = pageIdx,
                        inkMuted = inkMuted,
                        ornamentRule = ornamentRule,
                        aspectRatio = 4f / 3f,
                        horizontalInset = false,
                        onClickZoom = { onOpenZoomIllustration(page.illustration) }
                    )
                    StoryHeading(text = page.headingAr, accent = accent)
                    EditorialParagraphs(paragraphs = paragraphs, fontSizeSp = state.fontSizeSp, inkColor = inkPrimary)
                    SacredAndExplanationBlock(
                        verseOrHadithAr = page.referenceVerseOrHadithAr,
                        verseExplanationAr = page.verseExplanationAr,
                        pageIdx = pageIdx,
                        fontSizeSp = state.fontSizeSp,
                        tintBg = tintBg,
                        inkColor = inkPrimary,
                        ruleColor = ornamentRule,
                        darkSystem = darkSystem
                    )
                }

                KidsPageLayoutStyle.EDITORIAL_INSET -> {
                    FolioOrnamentDivider(
                        label = page.headingAr,
                        accent = accent,
                        ruleColor = ornamentRule
                    )
                    EditorialParagraphs(
                        paragraphs = paragraphs.take(splitMid),
                        fontSizeSp = state.fontSizeSp,
                        inkColor = inkPrimary
                    )
                    PrintedPlateMatFrame(
                        asset = page.illustration,
                        pageIdx = pageIdx,
                        inkMuted = inkMuted,
                        ornamentRule = ornamentRule,
                        aspectRatio = 16f / 10f,
                        horizontalInset = true,
                        onClickZoom = { onOpenZoomIllustration(page.illustration) }
                    )
                    if (paragraphs.size > splitMid) {
                        EditorialParagraphs(
                            paragraphs = paragraphs.drop(splitMid),
                            fontSizeSp = state.fontSizeSp,
                            inkColor = inkPrimary
                        )
                    }
                    SacredAndExplanationBlock(
                        verseOrHadithAr = page.referenceVerseOrHadithAr,
                        verseExplanationAr = page.verseExplanationAr,
                        pageIdx = pageIdx,
                        fontSizeSp = state.fontSizeSp,
                        tintBg = tintBg,
                        inkColor = inkPrimary,
                        ruleColor = ornamentRule,
                        darkSystem = darkSystem
                    )
                }

                KidsPageLayoutStyle.TEXT_FOCUS -> {
                    StoryHeading(text = page.headingAr, accent = accent)
                    EditorialParagraphs(
                        paragraphs = paragraphs,
                        fontSizeSp = state.fontSizeSp,
                        inkColor = inkPrimary,
                        lineHeightMultiplier = 1.88f
                    )
                    SacredAndExplanationBlock(
                        verseOrHadithAr = page.referenceVerseOrHadithAr,
                        verseExplanationAr = page.verseExplanationAr,
                        pageIdx = pageIdx,
                        fontSizeSp = state.fontSizeSp,
                        tintBg = tintBg,
                        inkColor = inkPrimary,
                        ruleColor = ornamentRule,
                        darkSystem = darkSystem
                    )
                    CompactInlineSceneStrip(
                        asset = page.illustration,
                        pageIdx = pageIdx,
                        inkMuted = inkMuted,
                        ornamentRule = ornamentRule,
                        onClickZoom = { onOpenZoomIllustration(page.illustration) }
                    )
                }

                KidsPageLayoutStyle.SACRED_REFLECTION -> {
                    StoryHeading(text = page.headingAr, accent = accent)
                    EditorialParagraphs(
                        paragraphs = paragraphs.take(splitMid),
                        fontSizeSp = state.fontSizeSp,
                        inkColor = inkPrimary
                    )
                    SacredAndExplanationBlock(
                        verseOrHadithAr = page.referenceVerseOrHadithAr,
                        verseExplanationAr = page.verseExplanationAr,
                        pageIdx = pageIdx,
                        fontSizeSp = state.fontSizeSp,
                        tintBg = tintBg,
                        inkColor = inkPrimary,
                        ruleColor = ornamentRule,
                        darkSystem = darkSystem
                    )
                    if (paragraphs.size > splitMid) {
                        EditorialParagraphs(
                            paragraphs = paragraphs.drop(splitMid),
                            fontSizeSp = state.fontSizeSp,
                            inkColor = inkPrimary
                        )
                    }
                    CompactInlineSceneStrip(
                        asset = page.illustration,
                        pageIdx = pageIdx,
                        inkMuted = inkMuted,
                        ornamentRule = ornamentRule,
                        onClickZoom = { onOpenZoomIllustration(page.illustration) }
                    )
                }

                KidsPageLayoutStyle.CLOSING_REFLECTION -> {
                    PrintedPlateMatFrame(
                        asset = page.illustration,
                        pageIdx = pageIdx,
                        inkMuted = inkMuted,
                        ornamentRule = ornamentRule,
                        aspectRatio = 16f / 10f,
                        horizontalInset = false,
                        onClickZoom = { onOpenZoomIllustration(page.illustration) }
                    )
                    FolioOrnamentDivider(
                        label = page.headingAr,
                        accent = accent,
                        ruleColor = ornamentRule
                    )
                    EditorialParagraphs(paragraphs = paragraphs, fontSizeSp = state.fontSizeSp, inkColor = inkPrimary)
                    SacredAndExplanationBlock(
                        verseOrHadithAr = page.referenceVerseOrHadithAr,
                        verseExplanationAr = page.verseExplanationAr,
                        pageIdx = pageIdx,
                        fontSizeSp = state.fontSizeSp,
                        tintBg = tintBg,
                        inkColor = inkPrimary,
                        ruleColor = ornamentRule,
                        darkSystem = darkSystem
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tintBg.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, ornamentRule.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "انتهت فصول الحكاية بحمد الله — اقلب الصفحة الأخيرة لفتح الأنشطة والأسئلة!",
                                fontFamily = CairoFont,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = inkPrimary
                            )
                        }
                    }
                }
            }

            // Quiet Book-Margin Glossary Tags
            if (page.glossary.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "معاني كلمات جميلة (اضغط لمعرفة المعنى):",
                        fontFamily = CairoFont,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = inkMuted
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        page.glossary.forEachIndexed { idx, term ->
                            val isOpen = selectedGlossaryIdx == idx
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isOpen) accent else sheetBg,
                                border = BorderStroke(1.dp, if (isOpen) accent else ornamentRule.copy(alpha = 0.68f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedGlossaryIdx = if (isOpen) null else idx
                                    }
                                    .testTag("kids_glossary_chip_${pageIdx}_$idx")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = term.wordAr,
                                        fontFamily = CairoFont,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isOpen) Color.White else inkPrimary
                                    )
                                }
                            }
                        }
                    }
                    selectedGlossaryIdx?.let { activeIdx ->
                        page.glossary.getOrNull(activeIdx)?.let { activeTerm ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = tintBg.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("kids_glossary_meaning_$pageIdx")
                            ) {
                                Text(
                                    text = "${activeTerm.wordAr}: ${activeTerm.meaningAr}",
                                    fontFamily = CairoFont,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = inkPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Quiet Curiosity Reflection Prompt ("تفتكر إيه؟") placed thoughtfully on pivotal pages
            page.interactivePrompt?.let { prompt ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tintBg.copy(alpha = if (darkSystem) 0.42f else 0.45f),
                    border = BorderStroke(1.dp, ornamentRule.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "تفتكر إيه؟ • ${prompt.questionAr}",
                            fontFamily = CairoFont,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        prompt.options.forEachIndexed { optIdx, optText ->
                            val isChosen = selectedPromptIdx == optIdx
                            val isCorrectChoice = optIdx == prompt.correctIndex
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    isChosen && isCorrectChoice -> KidsStoryPalette.SageEmerald.copy(alpha = 0.16f)
                                    isChosen && !isCorrectChoice -> KidsStoryPalette.HoneyAmber.copy(alpha = 0.16f)
                                    else -> sheetBg.copy(alpha = 0.85f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isChosen && isCorrectChoice -> KidsStoryPalette.SageEmerald
                                        isChosen && !isCorrectChoice -> KidsStoryPalette.HoneyAmber
                                        else -> sheetBorder
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedPromptIdx = optIdx }
                                    .testTag("kids_prompt_opt_${pageIdx}_$optIdx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = optText,
                                        fontFamily = CairoFont,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                        color = inkPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isChosen && isCorrectChoice) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = KidsStoryPalette.SageEmerald,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                        selectedPromptIdx?.let { chosen ->
                            val feedbackText = if (chosen == prompt.correctIndex) {
                                prompt.feedbackAr
                            } else {
                                "فكّر مرة تانية أو اختار الإجابة الأدق — ${prompt.feedbackAr}"
                            }
                            Text(
                                text = feedbackText,
                                fontFamily = CairoFont,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (chosen == prompt.correctIndex) KidsStoryPalette.SageEmerald else KidsStoryPalette.HoneyAmber,
                                modifier = Modifier.testTag("kids_prompt_feedback_$pageIdx")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(color = sheetBorder.copy(alpha = 0.65f), thickness = 0.8.dp)

            // Printed Book Folio Footer: Verified Source + Arabic Folio Numeral
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Verified,
                        contentDescription = null,
                        tint = KidsStoryPalette.SageEmerald,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        book.authorOrSource,
                        style = MaterialTheme.typography.labelSmall,
                        color = inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = "— ${toArabicIndicDigits(pageIdx + 1)} —",
                    fontFamily = AmiriFont,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun ChapterOpeningHeader(
    chapterTitle: String,
    chapterSubtitle: String?,
    accent: Color,
    tintBg: Color,
    ornamentRule: Color,
    inkMuted: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 2.dp)
    ) {
        if (!chapterSubtitle.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = tintBg,
                border = BorderStroke(1.dp, ornamentRule.copy(alpha = 0.65f))
            ) {
                Text(
                    text = chapterSubtitle,
                    fontFamily = CairoFont,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
        Text(
            text = chapterTitle,
            fontFamily = AmiriFont,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
            textAlign = TextAlign.Center
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(0.55f)
        ) {
            HorizontalDivider(color = ornamentRule, modifier = Modifier.weight(1f), thickness = 1.dp)
            Text("✦", color = ornamentRule, fontSize = 11.sp)
            HorizontalDivider(color = ornamentRule, modifier = Modifier.weight(1f), thickness = 1.dp)
        }
    }
}

@Composable
private fun StoryHeading(
    text: String,
    accent: Color
) {
    Text(
        text = text,
        fontFamily = CairoFont,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = accent
    )
}

@Composable
private fun EditorialParagraphs(
    paragraphs: List<String>,
    fontSizeSp: Float,
    inkColor: Color,
    lineHeightMultiplier: Float = 1.82f
) {
    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
        paragraphs.forEach { para ->
            Text(
                text = para,
                fontFamily = AmiriFont,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * lineHeightMultiplier).sp,
                color = inkColor
            )
        }
    }
}

@Composable
private fun SacredAndExplanationBlock(
    verseOrHadithAr: String?,
    verseExplanationAr: String?,
    pageIdx: Int,
    fontSizeSp: Float,
    tintBg: Color,
    inkColor: Color,
    ruleColor: Color,
    darkSystem: Boolean
) {
    if (verseOrHadithAr.isNullOrBlank() && verseExplanationAr.isNullOrBlank()) return

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!verseOrHadithAr.isNullOrBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tintBg.copy(alpha = 0.52f), shape = RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HorizontalDivider(color = ruleColor, thickness = 0.9.dp)
                Text(
                    text = verseOrHadithAr,
                    fontFamily = AmiriQuranFont,
                    fontSize = (fontSizeSp * 0.94f).sp,
                    lineHeight = (fontSizeSp * 1.66f).sp,
                    color = inkColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(color = ruleColor, thickness = 0.9.dp)
            }
        }

        if (!verseExplanationAr.isNullOrBlank()) {
            val formattedExplanation = if (verseExplanationAr.startsWith("يعني إيه")) {
                verseExplanationAr
            } else {
                "يعني إيه الكلام ده؟ $verseExplanationAr"
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = KidsStoryPalette.HoneyAmber.copy(alpha = if (darkSystem) 0.12f else 0.09f),
                border = BorderStroke(1.dp, ruleColor.copy(alpha = 0.52f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("kids_verse_explanation_$pageIdx")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = "معنى الآية أو الحديث",
                        tint = KidsStoryPalette.HoneyAmber,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp)
                    )
                    Text(
                        text = formattedExplanation,
                        fontFamily = CairoFont,
                        fontSize = (fontSizeSp * 0.85f).sp,
                        lineHeight = (fontSizeSp * 1.48f).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = inkColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PrintedPlateMatFrame(
    asset: KidsIllustrationAsset,
    pageIdx: Int,
    inkMuted: Color,
    ornamentRule: Color,
    aspectRatio: Float,
    horizontalInset: Boolean,
    onClickZoom: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (horizontalInset) Modifier.padding(horizontal = 10.dp) else Modifier)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, ornamentRule),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.padding(4.dp)) {
                KidsArtworkView(
                    asset = asset,
                    shape = RoundedCornerShape(10.dp),
                    showZoomHint = true,
                    targetWidthPx = 880,
                    targetHeightPx = 660,
                    onClickZoom = onClickZoom,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspectRatio)
                        .testTag("kids_page_artwork_$pageIdx")
                )
            }
        }

        if (asset.captionAr.isNotBlank()) {
            Text(
                text = asset.captionAr,
                fontFamily = AmiriFont,
                style = MaterialTheme.typography.bodySmall,
                color = inkMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CompactInlineSceneStrip(
    asset: KidsIllustrationAsset,
    pageIdx: Int,
    inkMuted: Color,
    ornamentRule: Color,
    onClickZoom: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        border = BorderStroke(0.9.dp, ornamentRule.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClickZoom)
            .testTag("kids_page_artwork_$pageIdx")
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KidsArtworkView(
                asset = asset,
                shape = RoundedCornerShape(8.dp),
                targetWidthPx = 280,
                targetHeightPx = 200,
                modifier = Modifier
                    .size(width = 96.dp, height = 66.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = asset.captionAr,
                    fontFamily = AmiriFont,
                    style = MaterialTheme.typography.bodySmall,
                    color = inkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "اضغط لتكبير المشهد",
                    fontFamily = CairoFont,
                    style = MaterialTheme.typography.labelSmall,
                    color = KidsStoryPalette.InkGoldRule,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
internal fun FolioOrnamentDivider(
    label: String,
    accent: Color,
    ruleColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(color = ruleColor, modifier = Modifier.weight(1f), thickness = 1.dp)
        Text(
            text = "✦ $label ✦",
            fontFamily = CairoFont,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
            textAlign = TextAlign.Center
        )
        HorizontalDivider(color = ruleColor, modifier = Modifier.weight(1f), thickness = 1.dp)
    }
}

internal fun toArabicIndicDigits(value: Int): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return value.toString().map { ch ->
        if (ch in '0'..'9') arabicDigits[ch - '0'] else ch
    }.joinToString("")
}
