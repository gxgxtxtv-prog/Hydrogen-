package com.example.ui.kids

import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextFormat
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.Coil
import coil.request.ImageRequest
import coil.size.Precision
import com.example.domain.KidsAgeGroup
import com.example.domain.KidsAgeLevelContent
import com.example.domain.KidsBookmarkRecord
import com.example.domain.KidsIllustrationAsset
import com.example.domain.KidsStoryBook
import com.example.domain.KidsStoryChapter
import com.example.domain.KidsStoryPage
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.CairoFont
import com.example.ui.theme.LocalIsAmoledMode
import com.example.viewmodel.KidsReaderUiState
import java.util.Locale

private sealed interface TocSheetRow {
    val stableKey: String

    data class SectionHeader(val title: String, val accent: Boolean = false) : TocSheetRow {
        override val stableKey: String = "hdr_$title"
    }

    data class BookmarkJump(val bookmark: KidsBookmarkRecord, val targetPageIdx: Int) : TocSheetRow {
        override val stableKey: String = "bm_${bookmark.chapterId}_${bookmark.pageNumber}"
    }

    data class StoryPageEntry(
        val chapterId: String,
        val page: KidsStoryPage,
        val targetPageIdx: Int,
        val isCurrent: Boolean,
        val isBookmarked: Boolean
    ) : TocSheetRow {
        override val stableKey: String = "pg_${chapterId}_${page.pageNumber}"
    }

    data class LearningSuiteEntry(val totalStoryPages: Int) : TocSheetRow {
        override val stableKey: String = "toc_suite"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KidsStoryReaderScreen(
    state: KidsReaderUiState,
    bookmarks: List<KidsBookmarkRecord>,
    onSwitchAgeGroup: (KidsAgeGroup) -> Unit,
    onGoToPage: (Int) -> Unit,
    onNextPage: () -> Unit,
    onPreviousPage: () -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onToggleWarmPaperMode: () -> Unit,
    onToggleBookmark: () -> Unit,
    onSelectQuizOption: (String, Int) -> Unit,
    onSubmitQuiz: () -> Unit,
    onMoveOrderingStep: (Int, Int) -> Unit,
    onResetOrderingPuzzle: () -> Unit,
    onCheckOrderingPuzzle: () -> Unit,
    onCompletePracticalActivity: () -> Unit,
    onOpenZoomIllustration: (KidsIllustrationAsset) -> Unit,
    onDismissZoomIllustration: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val book = state.activeBook ?: return
    val content = state.levelContent
    val flatPages = remember(content) { content?.flattenedPages().orEmpty() }
    val darkSystem = isSystemInDarkTheme() || MaterialTheme.colorScheme.background.red < 0.2f
    val isAmoled = LocalIsAmoledMode.current

    var showTocSheet by rememberSaveable(book.id) { mutableStateOf(false) }
    var showTypographySheet by rememberSaveable(book.id) { mutableStateOf(false) }

    val curlController = rememberKidsPageCurlController()

    BackHandler {
        when {
            state.zoomedIllustration != null -> onDismissZoomIllustration()
            showTocSheet -> showTocSheet = false
            showTypographySheet -> showTypographySheet = false
            else -> onNavigateBack()
        }
    }

    val deskBackdrop = when {
        isAmoled -> Color(0xFF070909)
        darkSystem -> Color(0xFF0E1416)
        else -> Color(0xFFEAE0CE)
    }
    val sheetBg = when {
        isAmoled -> Color(0xFF101719)
        darkSystem -> KidsStoryPalette.NightPaper
        state.warmPaperMode -> KidsStoryPalette.CreamPaper
        else -> Color(0xFFFDFDFB)
    }
    val sheetBorder = when {
        darkSystem -> KidsStoryPalette.NightPaperBorder
        else -> KidsStoryPalette.WarmCreamBorder
    }

    val currentPair = flatPages.getOrNull(state.currentPageIndex)
    val bookBookmarks = remember(bookmarks, book.id, state.resolvedAgeGroup) {
        bookmarks.filter { it.bookId == book.id && it.ageGroupName == state.resolvedAgeGroup.name }
    }
    val bookmarkedPageKeys = remember(bookBookmarks) {
        bookBookmarks.mapTo(HashSet()) { it.chapterId to it.pageNumber }
    }
    val isCurrentPageBookmarked = currentPair != null &&
        (currentPair.first.id to currentPair.second.pageNumber) in bookmarkedPageKeys

    // Prefetch adjacent raster page illustrations into Coil memory cache so page curls have zero decode stutter
    val appContext = LocalContext.current.applicationContext
    LaunchedEffect(state.currentPageIndex, flatPages) {
        val loader = Coil.imageLoader(appContext)
        listOf(state.currentPageIndex + 1, state.currentPageIndex - 1).forEach { adjIdx ->
            val resId = flatPages.getOrNull(adjIdx)?.second?.illustration?.drawableResId
            if (resId != null) {
                val req = ImageRequest.Builder(appContext)
                    .data(resId)
                    .size(880, 660)
                    .precision(Precision.INEXACT)
                    .allowRgb565(true)
                    .build()
                loader.enqueue(req)
            }
        }
    }

    // Lazy Android TextToSpeech controller initialized ONLY on first playback request
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    var isTtsInitializing by remember { mutableStateOf(false) }
    var isSpeakingPage by remember { mutableStateOf(false) }
    var ttsUnavailable by remember { mutableStateOf(false) }
    var pendingSpeakText by remember { mutableStateOf<String?>(null) }

    val stopTts = remember {
        {
            pendingSpeakText = null
            isSpeakingPage = false
            try {
                ttsInstance?.stop()
            } catch (_: Throwable) {
            }
        }
    }

    val toggleSpeakText: (String) -> Unit = remember {
        { speechText ->
            if (isSpeakingPage || isTtsInitializing) {
                stopTts()
            } else {
                ttsUnavailable = false
                if (ttsReady && ttsInstance != null) {
                    isSpeakingPage = true
                    try {
                        ttsInstance?.speak(speechText, TextToSpeech.QUEUE_FLUSH, null, "kids_story_page")
                    } catch (_: Throwable) {
                        isSpeakingPage = false
                        ttsUnavailable = true
                    }
                } else {
                    pendingSpeakText = speechText
                    isTtsInitializing = true
                    isSpeakingPage = true
                    try {
                        var created: TextToSpeech? = null
                        created = TextToSpeech(appContext) { status ->
                            mainHandler.post {
                                isTtsInitializing = false
                                val engine = created
                                if (status == TextToSpeech.SUCCESS && engine != null) {
                                    val egRes = engine.setLanguage(Locale.forLanguageTag("ar-EG"))
                                    val arSupported = if (egRes == TextToSpeech.LANG_MISSING_DATA || egRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                                        val fallbackRes = engine.setLanguage(Locale.forLanguageTag("ar"))
                                        fallbackRes != TextToSpeech.LANG_MISSING_DATA && fallbackRes != TextToSpeech.LANG_NOT_SUPPORTED
                                    } else {
                                        true
                                    }
                                    ttsReady = arSupported
                                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                                        override fun onStart(utteranceId: String?) {}
                                        override fun onDone(utteranceId: String?) {
                                            mainHandler.post { isSpeakingPage = false }
                                        }
                                        @Deprecated("Deprecated in Java")
                                        override fun onError(utteranceId: String?) {
                                            mainHandler.post { isSpeakingPage = false }
                                        }
                                    })
                                    val queued = pendingSpeakText
                                    pendingSpeakText = null
                                    if (arSupported && queued != null && isSpeakingPage) {
                                        engine.speak(queued, TextToSpeech.QUEUE_FLUSH, null, "kids_story_page")
                                    } else {
                                        isSpeakingPage = false
                                        if (!arSupported) ttsUnavailable = true
                                    }
                                } else {
                                    pendingSpeakText = null
                                    isSpeakingPage = false
                                    ttsUnavailable = true
                                }
                            }
                        }
                        ttsInstance = created
                    } catch (_: Throwable) {
                        isTtsInitializing = false
                        pendingSpeakText = null
                        isSpeakingPage = false
                        ttsUnavailable = true
                    }
                }
            }
        }
    }

    LaunchedEffect(book.id, state.currentPageIndex, state.resolvedAgeGroup, state.isLearningSuiteScreen) {
        stopTts()
    }

    DisposableEffect(Unit) {
        onDispose {
            mainHandler.removeCallbacksAndMessages(null)
            try {
                ttsInstance?.stop()
                ttsInstance?.shutdown()
            } catch (_: Throwable) {
            }
            ttsInstance = null
        }
    }

    val isGestureBlocked = showTocSheet || showTypographySheet || state.zoomedIllustration != null
    val categoryAccent = KidsStoryPalette.categoryAccent(book.category)

    Scaffold(
        containerColor = deskBackdrop,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(deskBackdrop)
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("kids_reader_back_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "العودة للمكتبة")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                book.titleAr,
                                fontFamily = AmiriFont,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (state.isLearningSuiteScreen) "الأنشطة والتعلم التفاعلي"
                                else "صفحة ${toArabicIndicDigits(state.currentPageIndex + 1)} من ${toArabicIndicDigits(state.totalStoryPages)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = categoryAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = onToggleBookmark,
                            enabled = !state.isLearningSuiteScreen,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("kids_reader_bookmark_btn")
                        ) {
                            Icon(
                                if (isCurrentPageBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "حفظ علامة الصفحة",
                                tint = if (isCurrentPageBookmarked) KidsStoryPalette.HoneyAmber else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showTocSheet = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("kids_reader_toc_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "فهرس الفصول")
                        }
                        IconButton(
                            onClick = { showTypographySheet = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("kids_reader_settings_btn")
                        ) {
                            Icon(Icons.Default.TextFormat, contentDescription = "حجم الخط ولون الورق")
                        }
                    }
                }

                // Dynamic Age Switcher Strip inside Reader styled calmly like linen tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "المستوى:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    KidsAgeGroup.entries.forEach { age ->
                        val active = state.selectedAgeGroup == age
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) categoryAccent else sheetBg.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, if (active) categoryAccent else sheetBorder),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSwitchAgeGroup(age) }
                                .testTag("kids_reader_age_${age.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "${age.badgeAr} (${age.labelAr})",
                                    fontFamily = CairoFont,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                val totalSteps = (state.totalStoryPages + 1).coerceAtLeast(1)
                val progress = ((state.currentPageIndex + 1).toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    color = categoryAccent,
                    trackColor = sheetBorder.copy(alpha = 0.60f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                )
            }
        },
        bottomBar = {
            if (content != null) {
                Surface(
                    color = deskBackdrop,
                    border = BorderStroke(1.dp, sheetBorder.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                curlController.triggerTurnPrev(
                                    canTurnPrev = state.currentPageIndex > 0,
                                    onCommitPrev = onPreviousPage
                                )
                            },
                            enabled = state.currentPageIndex > 0 && !curlController.isAnimatingTurn,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("kids_prev_page_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("السابق", fontFamily = CairoFont, fontWeight = FontWeight.Bold)
                        }

                        Text(
                            if (state.isLearningSuiteScreen) "اختم الأنشطة"
                            else "${toArabicIndicDigits(state.currentPageIndex + 1)} / ${toArabicIndicDigits(state.totalStoryPages)}",
                            fontFamily = AmiriFont,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Button(
                            onClick = {
                                curlController.triggerTurnNext(
                                    canTurnNext = state.currentPageIndex < state.totalStoryPages,
                                    onCommitNext = onNextPage
                                )
                            },
                            enabled = state.currentPageIndex < state.totalStoryPages && !curlController.isAnimatingTurn,
                            colors = ButtonDefaults.buttonColors(containerColor = categoryAccent),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("kids_next_page_btn")
                        ) {
                            Text(
                                if (state.currentPageIndex == state.totalStoryPages - 1) "الأنشطة" else "التالي",
                                fontFamily = CairoFont,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        if (content == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("هذا الكتاب في طور الإعداد الأولي وسيتوفر قريبًا.", style = MaterialTheme.typography.titleMedium)
            }
            return@Scaffold
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            val coverTrimColor = KidsStoryPalette.spineBindingColor(book.category)
            Box(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 16.dp, bottomEnd = 16.dp))
                    .background(coverTrimColor)
                    .padding(start = 4.dp, end = 6.dp, top = 4.dp, bottom = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 12.dp, bottomEnd = 12.dp))
                        .background(if (darkSystem) KidsStoryPalette.NightPaperEdge else KidsStoryPalette.CreamPaperEdge)
                        .padding(end = 3.dp, bottom = 3.dp)
                ) {
                    KidsPageCurlBookViewport(
                        currentPageIndex = state.currentPageIndex,
                        maxPageIndex = state.totalStoryPages,
                        controller = curlController,
                        isGestureBlocked = isGestureBlocked,
                        isDarkPaper = darkSystem,
                        warmPaper = state.warmPaperMode,
                        onCommitNextPage = onNextPage,
                        onCommitPrevPage = onPreviousPage,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 10.dp, bottomEnd = 10.dp))
                            .testTag("kids_page_curl_viewport")
                    ) { pageIdx ->
                        key(pageIdx, state.resolvedAgeGroup) {
                            BoundPrintedBookSheet(
                                book = book,
                                state = state,
                                content = content,
                                flatPages = flatPages,
                                pageIdx = pageIdx,
                                sheetBg = sheetBg,
                                sheetBorder = sheetBorder,
                                darkSystem = darkSystem,
                                isBookmarked = flatPages.getOrNull(pageIdx)?.let {
                                    (it.first.id to it.second.pageNumber) in bookmarkedPageKeys
                                } == true,
                                isSpeaking = isSpeakingPage && pageIdx == state.currentPageIndex,
                                ttsUnavailable = ttsUnavailable && pageIdx == state.currentPageIndex,
                                onToggleSpeak = toggleSpeakText,
                                onSelectQuizOption = onSelectQuizOption,
                                onSubmitQuiz = onSubmitQuiz,
                                onMoveOrderingStep = onMoveOrderingStep,
                                onResetOrderingPuzzle = onResetOrderingPuzzle,
                                onCheckOrderingPuzzle = onCheckOrderingPuzzle,
                                onCompletePracticalActivity = onCompletePracticalActivity,
                                onOpenZoomIllustration = onOpenZoomIllustration,
                                onNavigateBack = onNavigateBack
                            )
                        }
                    }
                }
            }
        }
    }

    // Scrollable Chapters & Bookmarks TOC Sheet (handles multi-chapter books cleanly without clipping)
    if (showTocSheet && content != null) {
        ModalBottomSheet(onDismissRequest = { showTocSheet = false }) {
            val tocRows = remember(content, bookBookmarks, state.currentPageIndex, flatPages) {
                buildTocRows(
                    content = content,
                    bookmarks = bookBookmarks,
                    bookmarkedKeys = bookmarkedPageKeys,
                    flatPages = flatPages,
                    currentPageIndex = state.currentPageIndex
                )
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "toc_title") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "فهرس الحكاية والعلامات",
                            fontFamily = CairoFont,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        val percent = if (state.totalStoryPages <= 0) 0 else (((state.currentPageIndex + 1).coerceAtMost(state.totalStoryPages) * 100) / state.totalStoryPages)
                        Text(
                            "تقدم القراءة: ${toArabicIndicDigits(percent)}٪ • ${toArabicIndicDigits(content.chapters.size)} فصول • ${toArabicIndicDigits(state.totalStoryPages)} صفحة",
                            style = MaterialTheme.typography.labelMedium,
                            color = categoryAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                items(
                    items = tocRows,
                    key = { it.stableKey },
                    contentType = { it::class.simpleName }
                ) { row ->
                    when (row) {
                        is TocSheetRow.SectionHeader -> {
                            Text(
                                row.title,
                                fontFamily = CairoFont,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (row.accent) KidsStoryPalette.HoneyAmber else categoryAccent,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }

                        is TocSheetRow.BookmarkJump -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = KidsStoryPalette.HoneyAmber.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, KidsStoryPalette.HoneyAmber.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onGoToPage(row.targetPageIdx)
                                        showTocSheet = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "علامة عند صفحة ${toArabicIndicDigits(row.bookmark.pageNumber)}",
                                        fontFamily = CairoFont,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(Icons.Default.Bookmark, contentDescription = null, tint = KidsStoryPalette.HoneyAmber)
                                }
                            }
                        }

                        is TocSheetRow.StoryPageEntry -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (row.isCurrent) KidsStoryPalette.categoryContainer(book.category) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onGoToPage(row.targetPageIdx)
                                        showTocSheet = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${toArabicIndicDigits(row.page.pageNumber)}. ${row.page.headingAr}",
                                        fontWeight = if (row.isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (row.isBookmarked) {
                                            Icon(Icons.Default.Bookmark, contentDescription = null, tint = KidsStoryPalette.HoneyAmber, modifier = Modifier.size(16.dp))
                                        }
                                        if (row.isCurrent) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = KidsStoryPalette.SageEmerald)
                                        }
                                    }
                                }
                            }
                        }

                        is TocSheetRow.LearningSuiteEntry -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = KidsStoryPalette.SageEmerald.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onGoToPage(row.totalStoryPages)
                                        showTocSheet = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = KidsStoryPalette.SageEmerald)
                                    Text("الأنشطة التفاعلية والأسئلة", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTypographySheet) {
        ModalBottomSheet(onDismissRequest = { showTypographySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("إعدادات الورق والخط للطفل", fontFamily = CairoFont, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("حجم الخط (${toArabicIndicDigits(state.fontSizeSp.toInt())} نقطة)", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedIconButton(
                            onClick = { onAdjustFontSize(-2f) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.TextDecrease, contentDescription = "تصغير الخط")
                        }
                        OutlinedIconButton(
                            onClick = { onAdjustFontSize(2f) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.TextIncrease, contentDescription = "تكبير الخط")
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ورق قطني دافئ مريح للعين", fontWeight = FontWeight.Bold)
                    Switch(checked = state.warmPaperMode, onCheckedChange = { onToggleWarmPaperMode() })
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    state.zoomedIllustration?.let { zoomed ->
        KidsArtworkZoomDialog(asset = zoomed, onDismiss = onDismissZoomIllustration)
    }
}

private fun buildTocRows(
    content: KidsAgeLevelContent,
    bookmarks: List<KidsBookmarkRecord>,
    bookmarkedKeys: Set<Pair<String, Int>>,
    flatPages: List<Pair<KidsStoryChapter, KidsStoryPage>>,
    currentPageIndex: Int
): List<TocSheetRow> = buildList {
    if (bookmarks.isNotEmpty()) {
        add(TocSheetRow.SectionHeader("العلامات المحفوظة (${toArabicIndicDigits(bookmarks.size)})", accent = true))
        bookmarks.forEach { bm ->
            val idx = flatPages.indexOfFirst { (ch, pg) -> ch.id == bm.chapterId && pg.pageNumber == bm.pageNumber }
            if (idx >= 0) {
                add(TocSheetRow.BookmarkJump(bm, idx))
            }
        }
    }

    var globalIdx = 0
    content.chapters.forEach { ch ->
        add(TocSheetRow.SectionHeader(ch.titleAr))
        ch.pages.forEach { pg ->
            val targetIdx = globalIdx++
            add(
                TocSheetRow.StoryPageEntry(
                    chapterId = ch.id,
                    page = pg,
                    targetPageIdx = targetIdx,
                    isCurrent = currentPageIndex == targetIdx,
                    isBookmarked = (ch.id to pg.pageNumber) in bookmarkedKeys
                )
            )
        }
    }
    add(TocSheetRow.LearningSuiteEntry(flatPages.size))
}
