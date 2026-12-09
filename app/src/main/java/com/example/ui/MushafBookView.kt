package com.example.ui

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.Coil
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.MushafAyahEntity
import com.example.data.QuranSeedData
import com.example.data.remote.AlQuranPageAyah
import com.example.domain.DevicePerformanceProfile
import com.example.domain.MushafDisplayMode
import com.example.domain.MushafEdition
import com.example.domain.MushafUrlResolver
import com.example.domain.TajweedAnnotatedParser
import com.example.domain.TajweedCategory
import com.example.domain.TajweedGuideCatalog
import com.example.domain.TajweedGuideRule
import com.example.ui.theme.AmiriFont
import com.example.viewmodel.QuranViewModel
import kotlinx.coroutines.launch
import kotlin.math.abs

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.MushafPageHighlightMap
import com.example.ui.components.rememberReducedMotionEnabled

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafBookView(
    quranViewModel: QuranViewModel,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val currentPage by quranViewModel.currentMushafPage.collectAsStateWithLifecycle()
    val isNightPaper by quranViewModel.mushafSepiaDark.collectAsStateWithLifecycle()
    val mushafEdition by quranViewModel.mushafEdition.collectAsStateWithLifecycle()
    val displayMode by quranViewModel.mushafDisplayMode.collectAsStateWithLifecycle()
    val bookmarkedPages by quranViewModel.bookmarkedPages.collectAsStateWithLifecycle()
    val muallimState by quranViewModel.muallimState.collectAsStateWithLifecycle()
    val highlightMapsByKey by quranViewModel.highlightMapsByKey.collectAsStateWithLifecycle()
    val autoAdvancePageSignal by quranViewModel.autoAdvancePageSignal.collectAsStateWithLifecycle()
    val selectedReciter by quranViewModel.selectedReciter.collectAsStateWithLifecycle()
    val activeAyahTafsir by quranViewModel.activeAyahTafsir.collectAsStateWithLifecycle()
    val isLoadingTafsir by quranViewModel.isLoadingTafsir.collectAsStateWithLifecycle()

    val pagerState = rememberPagerState(
        initialPage = (currentPage - 1).coerceIn(0, 603),
        pageCount = { 604 }
    )
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val perfTier = remember(context) { DevicePerformanceProfile.current(context) }
    val reducedMotion = rememberReducedMotionEnabled()

    var showJumpSheet by rememberSaveable { mutableStateOf(false) }
    var showTajweedGuideSheet by rememberSaveable { mutableStateOf(false) }
    var showReaderOptionsSheet by rememberSaveable { mutableStateOf(false) }
    var showReciterPickerSheet by rememberSaveable { mutableStateOf(false) }
    var tafsirTargetGlobalAyahId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showChrome by rememberSaveable { mutableStateOf(true) }
    var isCurrentPageZoomed by remember { mutableStateOf(false) }

    LaunchedEffect(autoAdvancePageSignal) {
        val target = autoAdvancePageSignal
        if (target != null && target in 1..604) {
            if (pagerState.currentPage != target - 1) {
                pagerState.animateScrollToPage(target - 1)
            }
            quranViewModel.consumeAutoAdvanceSignal()
        }
    }

    LaunchedEffect(pagerState.settledPage, mushafEdition) {
        val pageNum = pagerState.settledPage + 1
        isCurrentPageZoomed = false
        quranViewModel.onMushafPageSelected(pageNum)

        // Prefetch bounded adjacent pages matched to hardware tier for smooth flipping without OOM
        val loader = Coil.imageLoader(context)
        val adjacentTargets = if (perfTier.mushafPrefetchAdjacentCount <= 1) {
            listOf(pageNum + 1)
        } else {
            listOf(pageNum + 1, pageNum - 1)
        }
        adjacentTargets.filter { it in 1..604 }.forEach { adjPage ->
            val prefetchUrl = MushafUrlResolver.urlsForPage(adjPage, mushafEdition).firstOrNull()
            if (prefetchUrl != null) {
                loader.enqueue(
                    ImageRequest.Builder(context)
                        .data(prefetchUrl)
                        .size(perfTier.maxMushafDecodeWidthPx, perfTier.maxMushafDecodeHeightPx)
                        .precision(Precision.INEXACT)
                        .allowRgb565(true)
                        .allowHardware(false)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .build()
                )
            }
        }
    }

    val visiblePageNumber = pagerState.settledPage + 1
    val visibleAyahs by quranViewModel.observeMushafPage(visiblePageNumber)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val tafsirTargetAyah = remember(tafsirTargetGlobalAyahId, visibleAyahs, muallimState.activeAyah) {
        val targetId = tafsirTargetGlobalAyahId ?: return@remember null
        visibleAyahs.firstOrNull { it.globalAyahId == targetId }
            ?: muallimState.activeAyah?.takeIf { it.globalAyahId == targetId }
    }
    LaunchedEffect(tafsirTargetAyah) {
        if (tafsirTargetAyah != null &&
            activeAyahTafsir?.first != tafsirTargetAyah.globalAyahId &&
            !isLoadingTafsir
        ) {
            quranViewModel.loadTafsirForAyah(tafsirTargetAyah)
        }
    }
    val isPageBookmarked = bookmarkedPages.contains(visiblePageNumber)

    val paperBg = if (isNightPaper) Color(0xFF06110D) else Color(0xFFF4F7F5)
    val surfaceChrome = if (isNightPaper) Color(0xF20B1C16) else Color(0xF7FFFFFF)
    val inkColor = if (isNightPaper) Color(0xFFF3F6F4) else Color(0xFF0E211B)
    val frameGold = if (isNightPaper) Color(0xFFEAC873) else Color(0xFFB88318)
    val frameAccent = if (isNightPaper) Color(0xFF1FC28B) else Color(0xFF045D43)
    val bannerBg = if (isNightPaper) Color(0xFF122C23) else Color(0xFFE2F1EA)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(paperBg)
    ) {
        val containerWidth = maxWidth
        val isLandscape = containerWidth > maxHeight
        val isShortLandscape = isLandscape && maxHeight < 540.dp
        val isWideTablet = containerWidth >= 600.dp
        val useSideMuallimPanel = muallimState.isMuallimMode && isLandscape && containerWidth >= 600.dp

        val effectiveMode = remember(displayMode, isShortLandscape, maxWidth) {
            when (displayMode) {
                MushafDisplayMode.AUTO -> when {
                    isShortLandscape -> MushafDisplayMode.FIT_WIDTH_SCROLL
                    maxWidth >= 840.dp -> MushafDisplayMode.DUAL_SPREAD
                    else -> MushafDisplayMode.FIT_PAGE
                }
                MushafDisplayMode.DUAL_SPREAD ->
                    if (isWideTablet) MushafDisplayMode.DUAL_SPREAD else MushafDisplayMode.FIT_WIDTH_SCROLL
                else -> displayMode
            }
        }

        val stepDelta = if (effectiveMode == MushafDisplayMode.DUAL_SPREAD) 2 else 1

        // Main Illustrated Mushaf Reader Surface + Landscape Muallim Side Panel
        Row(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isCurrentPageZoomed,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("mushaf_book_pager")
            ) { pageIdx ->
                val pageNumber = pageIdx + 1
                val pageAyahs by quranViewModel.observeMushafPage(pageNumber).collectAsStateWithLifecycle(initialValue = emptyList())

                if (effectiveMode == MushafDisplayMode.DUAL_SPREAD && pageNumber > 1) {
                    val rightPage = if (pageNumber % 2 == 0) pageNumber else pageNumber - 1
                    val leftPage = (rightPage + 1).coerceAtMost(604)
                    val rightAyahs by quranViewModel.observeMushafPage(rightPage).collectAsStateWithLifecycle(initialValue = emptyList())
                    val leftAyahs by quranViewModel.observeMushafPage(leftPage).collectAsStateWithLifecycle(initialValue = emptyList())

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = if (showChrome) (if (isShortLandscape) 56.dp else 88.dp) else 6.dp,
                                bottom = if (showChrome && !useSideMuallimPanel) 56.dp else 8.dp,
                                start = 8.dp,
                                end = 8.dp
                            ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            MushafIllustratedPage(
                                pageNumber = rightPage,
                                ayahs = rightAyahs,
                                edition = mushafEdition,
                                fitWidthScroll = false,
                                compactChrome = isShortLandscape || !showChrome,
                                isNightPaper = isNightPaper,
                                paperBg = paperBg,
                                inkColor = inkColor,
                                frameGold = frameGold,
                                frameAccent = frameAccent,
                                bannerBg = bannerBg,
                                isMuallimMode = muallimState.isMuallimMode,
                                isMuallimPlaying = muallimState.isPlaying && !muallimState.isPaused,
                                activeHighlightAyah = muallimState.activeAyah?.takeIf { it.pageNumber == rightPage },
                                activeWordIndex = muallimState.activeWordIndex,
                                activeWordCharProgress = muallimState.activeWordCharProgress,
                                highlightMap = highlightMapsByKey[quranViewModel.mapKey(mushafEdition, rightPage)],
                                onBitmapLoadedForFrame = { bmp ->
                                    quranViewModel.analyzeLoadedPageBitmap(rightPage, mushafEdition, bmp)
                                },
                                onMuallimTapAtNormalized = { nx, ny ->
                                    quranViewModel.handlePageTapInMuallim(rightPage, mushafEdition, nx, ny)
                                },
                                onLoadTajweedFallback = { quranViewModel.loadTajweedFallbackPage(rightPage) },
                                onToggleChrome = { showChrome = !showChrome },
                                onZoomStateChanged = { zoomed ->
                                    if (pageIdx == pagerState.currentPage) isCurrentPageZoomed = zoomed
                                }
                            )
                        }
                        if (leftPage != rightPage) {
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                MushafIllustratedPage(
                                    pageNumber = leftPage,
                                    ayahs = leftAyahs,
                                    edition = mushafEdition,
                                    fitWidthScroll = false,
                                    compactChrome = isShortLandscape || !showChrome,
                                    isNightPaper = isNightPaper,
                                    paperBg = paperBg,
                                    inkColor = inkColor,
                                    frameGold = frameGold,
                                    frameAccent = frameAccent,
                                    bannerBg = bannerBg,
                                    isMuallimMode = muallimState.isMuallimMode,
                                    isMuallimPlaying = muallimState.isPlaying && !muallimState.isPaused,
                                    activeHighlightAyah = muallimState.activeAyah?.takeIf { it.pageNumber == leftPage },
                                    activeWordIndex = muallimState.activeWordIndex,
                                    activeWordCharProgress = muallimState.activeWordCharProgress,
                                    highlightMap = highlightMapsByKey[quranViewModel.mapKey(mushafEdition, leftPage)],
                                    onBitmapLoadedForFrame = { bmp ->
                                        quranViewModel.analyzeLoadedPageBitmap(leftPage, mushafEdition, bmp)
                                    },
                                    onMuallimTapAtNormalized = { nx, ny ->
                                        quranViewModel.handlePageTapInMuallim(leftPage, mushafEdition, nx, ny)
                                    },
                                    onLoadTajweedFallback = { quranViewModel.loadTajweedFallbackPage(leftPage) },
                                    onToggleChrome = { showChrome = !showChrome },
                                    onZoomStateChanged = { zoomed ->
                                        if (pageIdx == pagerState.currentPage) isCurrentPageZoomed = zoomed
                                    }
                                )
                            }
                        }
                    }
                } else {
                    val topPad = if (showChrome) (if (isShortLandscape) 56.dp else 94.dp) else 4.dp
                    val bottomPad = when {
                        !showChrome -> 4.dp
                        useSideMuallimPanel -> 8.dp
                        muallimState.isMuallimMode -> if (isShortLandscape) 136.dp else 230.dp
                        isShortLandscape -> 48.dp
                        else -> 64.dp
                    }
                    val horizontalPad = if (isShortLandscape && effectiveMode == MushafDisplayMode.FIT_WIDTH_SCROLL) 4.dp else 8.dp

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topPad, bottom = bottomPad, start = horizontalPad, end = horizontalPad),
                        contentAlignment = Alignment.Center
                    ) {
                        MushafIllustratedPage(
                            pageNumber = pageNumber,
                            ayahs = pageAyahs,
                            edition = mushafEdition,
                            fitWidthScroll = effectiveMode == MushafDisplayMode.FIT_WIDTH_SCROLL,
                            compactChrome = isShortLandscape || !showChrome,
                            isNightPaper = isNightPaper,
                            paperBg = paperBg,
                            inkColor = inkColor,
                            frameGold = frameGold,
                            frameAccent = frameAccent,
                            bannerBg = bannerBg,
                            isMuallimMode = muallimState.isMuallimMode,
                            isMuallimPlaying = muallimState.isPlaying && !muallimState.isPaused,
                            activeHighlightAyah = muallimState.activeAyah?.takeIf { it.pageNumber == pageNumber },
                            activeWordIndex = muallimState.activeWordIndex,
                            activeWordCharProgress = muallimState.activeWordCharProgress,
                            highlightMap = highlightMapsByKey[quranViewModel.mapKey(mushafEdition, pageNumber)],
                            onBitmapLoadedForFrame = { bmp ->
                                quranViewModel.analyzeLoadedPageBitmap(pageNumber, mushafEdition, bmp)
                            },
                            onMuallimTapAtNormalized = { nx, ny ->
                                quranViewModel.handlePageTapInMuallim(pageNumber, mushafEdition, nx, ny)
                            },
                            onLoadTajweedFallback = { quranViewModel.loadTajweedFallbackPage(pageNumber) },
                            onToggleChrome = { showChrome = !showChrome },
                            onZoomStateChanged = { zoomed ->
                                if (pageIdx == pagerState.currentPage) isCurrentPageZoomed = zoomed
                            },
                            modifier = if (effectiveMode == MushafDisplayMode.FIT_WIDTH_SCROLL) {
                                Modifier.fillMaxSize()
                            } else {
                                Modifier.widthIn(max = 760.dp).fillMaxSize()
                            }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showChrome && useSideMuallimPanel,
                enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(180)),
                exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(150))
            ) {
                val activePageMap = highlightMapsByKey[quranViewModel.mapKey(mushafEdition, visiblePageNumber)]
                val activeWordsForDeck = muallimState.activeAyah?.let { ayah ->
                    activePageMap?.wordBoxesForAyah(ayah.surahId, ayah.ayahNumber).orEmpty()
                }.orEmpty()
                Box(
                    modifier = Modifier
                        .width(320.dp)
                        .fillMaxHeight()
                        .padding(
                            top = if (isShortLandscape) 58.dp else 94.dp,
                            bottom = 8.dp,
                            end = 8.dp
                        )
                ) {
                    MuallimControlDeck(
                        pageNumber = visiblePageNumber,
                        pageAyahs = visibleAyahs,
                        activeWordBoxes = activeWordsForDeck,
                        muallimState = muallimState,
                        reciters = quranViewModel.reciters,
                        selectedReciterId = selectedReciter,
                        isNightPaper = isNightPaper,
                        surfaceChrome = surfaceChrome,
                        inkColor = inkColor,
                        frameGold = frameGold,
                        frameAccent = frameAccent,
                        bannerBg = bannerBg,
                        isSidePanel = true,
                        onPlayOrPause = { quranViewModel.playOrPauseMuallim(visiblePageNumber) },
                        onStop = { quranViewModel.stopAudio() },
                        onPrevAyah = { quranViewModel.playPreviousAyah() },
                        onNextAyah = { quranViewModel.playNextAyah() },
                        onSelectAyah = { quranViewModel.playFromAyahOnPage(visiblePageNumber, it) },
                        onToggleHifzBound = { quranViewModel.setHifzRangeBound(it) },
                        onClearHifzRange = { quranViewModel.clearHifzRange() },
                        onCycleRepeat = { quranViewModel.cycleAyahRepeat() },
                        onCycleSpeed = { quranViewModel.cyclePlaybackSpeed() },
                        onCycleStudentPause = { quranViewModel.cycleStudentPause() },
                        onToggleLoopPage = { quranViewModel.toggleLoopPage() },
                        onToggleAutoFlip = { quranViewModel.toggleAutoFlip() },
                        onOpenReciterSheet = { showReciterPickerSheet = true },
                        onOpenTafsir = { ayah ->
                            tafsirTargetGlobalAyahId = ayah.globalAyahId
                            quranViewModel.loadTafsirForAyah(ayah)
                        },
                        onPrevPage = {
                            val target = (pagerState.currentPage - stepDelta).coerceAtLeast(0)
                            coroutineScope.launch { pagerState.animateScrollToPage(target) }
                        },
                        onNextPage = {
                            val target = (pagerState.currentPage + stepDelta).coerceAtMost(603)
                            coroutineScope.launch { pagerState.animateScrollToPage(target) }
                        }
                    )
                }
            }
        }

        // Collapsible Two-Tier Sleek Floating Top Toolbar (zero title clipping!)
        AnimatedVisibility(
            visible = showChrome,
            enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(180)) + slideInVertically(tween(180)) { -it },
            exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = surfaceChrome,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 1100.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = if (isShortLandscape) 2.dp else 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.size(48.dp).testTag("mushaf_back_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "العودة", tint = frameAccent)
                            }
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    "سورة ${QuranSeedData.surahNameForPage(pagerState.currentPage + 1)} • ص ${toArabicDigits(pagerState.currentPage + 1)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = inkColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    mushafEdition.titleAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = frameAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (isShortLandscape && containerWidth >= 600.dp) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (muallimState.isMuallimMode) frameAccent else bannerBg,
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .border(
                                            0.9.dp,
                                            if (muallimState.isMuallimMode) frameAccent else frameAccent.copy(alpha = 0.28f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { quranViewModel.toggleMuallimMode() }
                                        .testTag("mushaf_muallim_toggle")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.School,
                                            contentDescription = "تفعيل المصحف المعلم",
                                            tint = if (muallimState.isMuallimMode) Color.White else frameAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            if (muallimState.isMuallimMode) "المعلم مفعّل" else "المعلم",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (muallimState.isMuallimMode) Color.White else inkColor
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (mushafEdition == MushafEdition.TAJWEED_COLOR)
                                        frameGold.copy(alpha = 0.16f) else bannerBg,
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .border(
                                            0.9.dp,
                                            if (mushafEdition == MushafEdition.TAJWEED_COLOR) frameGold else frameAccent.copy(alpha = 0.28f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            val next = if (mushafEdition == MushafEdition.MADANI_HD)
                                                MushafEdition.TAJWEED_COLOR else MushafEdition.MADANI_HD
                                            quranViewModel.setMushafEdition(next)
                                        }
                                        .testTag("mushaf_edition_toggle")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Palette,
                                            contentDescription = "تبديل طبعة المصحف",
                                            tint = frameGold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            if (mushafEdition == MushafEdition.TAJWEED_COLOR) "التجويد" else "المديني",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = inkColor
                                        )
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (mushafEdition == MushafEdition.TAJWEED_COLOR || isLandscape) {
                                IconButton(
                                    onClick = { showTajweedGuideSheet = true },
                                    modifier = Modifier.size(48.dp).testTag("mushaf_tajweed_guide_btn")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = "دليل أحكام التجويد",
                                        tint = frameGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = { showReaderOptionsSheet = true },
                                modifier = Modifier.size(48.dp).testTag("mushaf_display_mode_btn")
                            ) {
                                Icon(
                                    if (effectiveMode == MushafDisplayMode.FIT_WIDTH_SCROLL) Icons.Default.FitScreen
                                    else Icons.Default.Tune,
                                    contentDescription = "خيارات العرض والتلاوة",
                                    tint = frameGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            IconButton(
                                onClick = { quranViewModel.toggleMushafBookmarkPage(visiblePageNumber) },
                                modifier = Modifier.size(48.dp).testTag("mushaf_bookmark_btn")
                            ) {
                                Icon(
                                    if (isPageBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "حفظ الصفحة",
                                    tint = frameGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            IconButton(
                                onClick = { quranViewModel.toggleMushafPaperTheme() },
                                modifier = Modifier.size(48.dp).testTag("mushaf_paper_toggle")
                            ) {
                                Icon(
                                    if (isNightPaper) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = "الوضع الليلي للمصحف",
                                    tint = frameAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    if (!isShortLandscape) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Interactive Muallim Teacher Mushaf Toggle Pill
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (muallimState.isMuallimMode) frameAccent else bannerBg,
                                modifier = Modifier
                                    .border(
                                        0.9.dp,
                                        if (muallimState.isMuallimMode) frameAccent else frameAccent.copy(alpha = 0.28f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { quranViewModel.toggleMuallimMode() }
                                    .testTag("mushaf_muallim_toggle")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        Icons.Default.School,
                                        contentDescription = "تفعيل المصحف المعلم",
                                        tint = if (muallimState.isMuallimMode) Color.White else frameAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        if (muallimState.isMuallimMode) "المصحف المعلم مفعّل" else "تفعيل المعلم",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (muallimState.isMuallimMode) Color.White else inkColor
                                    )
                                }
                            }

                            // Edition quick toggle pill
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (mushafEdition == MushafEdition.TAJWEED_COLOR)
                                    frameGold.copy(alpha = 0.16f) else bannerBg,
                                modifier = Modifier
                                    .border(
                                        0.9.dp,
                                        if (mushafEdition == MushafEdition.TAJWEED_COLOR) frameGold else frameAccent.copy(alpha = 0.28f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        val next = if (mushafEdition == MushafEdition.MADANI_HD)
                                            MushafEdition.TAJWEED_COLOR else MushafEdition.MADANI_HD
                                        quranViewModel.setMushafEdition(next)
                                    }
                                    .testTag("mushaf_edition_toggle")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Palette,
                                        contentDescription = "تبديل طبعة المصحف",
                                        tint = frameGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        if (mushafEdition == MushafEdition.TAJWEED_COLOR) "مصحف التجويد" else "المصحف المديني",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = inkColor
                                    )
                                }
                            }

                            // Quick Surah/Page Index Pill
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = bannerBg,
                                modifier = Modifier
                                    .border(0.8.dp, frameAccent.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                    .clickable { showJumpSheet = true }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(Icons.Default.Menu, contentDescription = null, tint = frameAccent, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("الفهرس", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = inkColor)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Collapsible Bottom Area: Interactive Muallim Studio Deck (Portrait/Compact) OR Standard Book Page Nav
        AnimatedVisibility(
            visible = showChrome && !useSideMuallimPanel,
            enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(180)) + slideInVertically(tween(180)) { it },
            exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(160)) + slideOutVertically(tween(160)) { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            if (muallimState.isMuallimMode) {
                val activePageMap = highlightMapsByKey[quranViewModel.mapKey(mushafEdition, visiblePageNumber)]
                val activeWordsForDeck = muallimState.activeAyah?.let { ayah ->
                    activePageMap?.wordBoxesForAyah(ayah.surahId, ayah.ayahNumber).orEmpty()
                }.orEmpty()
                MuallimControlDeck(
                    pageNumber = visiblePageNumber,
                    pageAyahs = visibleAyahs,
                    activeWordBoxes = activeWordsForDeck,
                    muallimState = muallimState,
                    reciters = quranViewModel.reciters,
                    selectedReciterId = selectedReciter,
                    isNightPaper = isNightPaper,
                    surfaceChrome = surfaceChrome,
                    inkColor = inkColor,
                    frameGold = frameGold,
                    frameAccent = frameAccent,
                    bannerBg = bannerBg,
                    onPlayOrPause = { quranViewModel.playOrPauseMuallim(visiblePageNumber) },
                    onStop = { quranViewModel.stopAudio() },
                    onPrevAyah = { quranViewModel.playPreviousAyah() },
                    onNextAyah = { quranViewModel.playNextAyah() },
                    onSelectAyah = { quranViewModel.playFromAyahOnPage(visiblePageNumber, it) },
                    onToggleHifzBound = { quranViewModel.setHifzRangeBound(it) },
                    onClearHifzRange = { quranViewModel.clearHifzRange() },
                    onCycleRepeat = { quranViewModel.cycleAyahRepeat() },
                    onCycleSpeed = { quranViewModel.cyclePlaybackSpeed() },
                    onCycleStudentPause = { quranViewModel.cycleStudentPause() },
                    onToggleLoopPage = { quranViewModel.toggleLoopPage() },
                    onToggleAutoFlip = { quranViewModel.toggleAutoFlip() },
                    onOpenReciterSheet = { showReciterPickerSheet = true },
                    onOpenTafsir = { ayah ->
                        tafsirTargetGlobalAyahId = ayah.globalAyahId
                        quranViewModel.loadTafsirForAyah(ayah)
                    },
                    onPrevPage = {
                        val target = (pagerState.currentPage - stepDelta).coerceAtLeast(0)
                        coroutineScope.launch { pagerState.animateScrollToPage(target) }
                    },
                    onNextPage = {
                        val target = (pagerState.currentPage + stepDelta).coerceAtMost(603)
                        coroutineScope.launch { pagerState.animateScrollToPage(target) }
                    }
                )
            } else {
                Surface(
                    color = surfaceChrome,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 900.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = if (isShortLandscape) 4.dp else 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                val target = (pagerState.currentPage - stepDelta).coerceAtLeast(0)
                                coroutineScope.launch { pagerState.animateScrollToPage(target) }
                            },
                            enabled = pagerState.currentPage > 0,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text("السابقة", color = inkColor)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            FilledTonalButton(
                                onClick = { showJumpSheet = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = bannerBg,
                                    contentColor = inkColor
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("mushaf_index_jump_btn")
                            ) {
                                Icon(Icons.Default.Menu, contentDescription = null, modifier = Modifier.size(16.dp), tint = frameGold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "فهرس • ${toArabicDigits(pagerState.currentPage + 1)} / ٦٠٤",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (!isShortLandscape || effectiveMode != MushafDisplayMode.FIT_WIDTH_SCROLL) {
                                FilledTonalIconButton(
                                    onClick = { showChrome = false },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Fullscreen, contentDescription = "ملء الشاشة", tint = frameGold)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val target = (pagerState.currentPage + stepDelta).coerceAtMost(603)
                                coroutineScope.launch { pagerState.animateScrollToPage(target) }
                            },
                            enabled = pagerState.currentPage < 603,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = frameAccent),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text("التالية", color = Color.White)
                        }
                    }
                }
            }
        }

        // Minimal corner indicator pill when Immersive Full-Screen mode is active
        AnimatedVisibility(
            visible = !showChrome,
            enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(160)),
            exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(140)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = surfaceChrome,
                modifier = Modifier
                    .border(0.8.dp, frameGold.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .clickable { showChrome = true }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.FullscreenExit, contentDescription = "إظهار الأدوات", tint = frameGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "ص ${toArabicDigits(visiblePageNumber)} • ${mushafEdition.shortTitleAr}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = inkColor
                    )
                }
            }
        }
    }

    if (showJumpSheet) {
        MushafJumpBottomSheet(
            currentPage = pagerState.currentPage + 1,
            onDismiss = { showJumpSheet = false },
            onSelectPage = { targetPage ->
                showJumpSheet = false
                coroutineScope.launch {
                    pagerState.scrollToPage((targetPage - 1).coerceIn(0, 603))
                }
            }
        )
    }

    if (showTajweedGuideSheet) {
        TajweedComprehensiveGuideSheet(
            onDismiss = { showTajweedGuideSheet = false }
        )
    }

    if (showReaderOptionsSheet) {
        MushafDisplayAndEditionSheet(
            selectedEdition = mushafEdition,
            selectedMode = displayMode,
            isNightPaper = isNightPaper,
            onSelectEdition = { quranViewModel.setMushafEdition(it) },
            onSelectMode = { quranViewModel.setMushafDisplayMode(it) },
            onToggleNightPaper = { quranViewModel.toggleMushafPaperTheme() },
            onOpenTajweedGuide = {
                showReaderOptionsSheet = false
                showTajweedGuideSheet = true
            },
            onDismiss = { showReaderOptionsSheet = false }
        )
    }

    if (showReciterPickerSheet) {
        MuallimReciterPickerSheet(
            reciters = quranViewModel.reciters,
            selectedReciterId = selectedReciter,
            onSelectReciter = { quranViewModel.setReciter(it) },
            onDismiss = { showReciterPickerSheet = false }
        )
    }

    tafsirTargetAyah?.let { targetAyah ->
        MuallimAyahTafsirSheet(
            ayah = targetAyah,
            tafsirText = activeAyahTafsir?.takeIf { it.first == targetAyah.globalAyahId }?.second,
            isLoading = isLoadingTafsir,
            onDismiss = {
                tafsirTargetGlobalAyahId = null
                quranViewModel.clearTafsirSheet()
            }
        )
    }
}

@Composable
private fun MushafIllustratedPage(
    pageNumber: Int,
    ayahs: List<MushafAyahEntity>,
    edition: MushafEdition,
    fitWidthScroll: Boolean,
    compactChrome: Boolean,
    isNightPaper: Boolean,
    paperBg: Color,
    inkColor: Color,
    frameGold: Color,
    frameAccent: Color,
    bannerBg: Color,
    isMuallimMode: Boolean = false,
    isMuallimPlaying: Boolean = false,
    activeHighlightAyah: MushafAyahEntity? = null,
    activeWordIndex: Int = 0,
    activeWordCharProgress: Float = 0f,
    highlightMap: MushafPageHighlightMap? = null,
    onBitmapLoadedForFrame: (Bitmap) -> Unit = {},
    onMuallimTapAtNormalized: (Float, Float) -> Boolean = { _, _ -> false },
    onLoadTajweedFallback: suspend () -> List<AlQuranPageAyah>,
    onToggleChrome: () -> Unit,
    onZoomStateChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val perfTier = remember(context) { DevicePerformanceProfile.current(context) }
    val imageUrls = remember(pageNumber, edition) {
        MushafUrlResolver.urlsForPage(pageNumber, edition)
    }
    var urlIndex by remember(pageNumber, edition) { mutableIntStateOf(0) }
    var allImagesFailed by remember(pageNumber, edition) { mutableStateOf(false) }

    var scale by remember(pageNumber, edition, fitWidthScroll) { mutableFloatStateOf(1f) }
    var offset by remember(pageNumber, edition, fitWidthScroll) { mutableStateOf(Offset.Zero) }
    var imageContainerSize by remember { mutableStateOf(IntSize.Zero) }
    var imageIntrinsicRatio by remember(pageNumber, edition) { mutableFloatStateOf(1920f / 2950f) }

    LaunchedEffect(scale) {
        onZoomStateChanged(scale > 1.02f)
    }

    // For Madani black-on-transparent/white ink: invert cleanly in Night mode.
    // For Color-Coded Tajweed: preserve ALL rule colors (red/green/blue/navy) with gentle brightness dimming instead of RGB inversion!
    val madaniNightFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 244f,
                    0f, -1f, 0f, 0f, 237f,
                    0f, 0f, -1f, 0f, 224f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
    val tajweedNightDimFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.84f, 0f, 0f, 0f, 14f,
                    0f, 0.86f, 0f, 0f, 20f,
                    0f, 0f, 0.82f, 0f, 16f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
    val activeColorFilter = when {
        !isNightPaper -> null
        edition == MushafEdition.TAJWEED_COLOR -> tajweedNightDimFilter
        else -> madaniNightFilter
    }

    val juzNumber = ayahs.firstOrNull()?.juzNumber
        ?: (QuranSeedData.juzStartPages.indexOfLast { it <= pageNumber }.takeIf { it >= 0 }?.plus(1) ?: 1)
    val surahHeaderLabel = remember(ayahs, pageNumber) {
        val names = ayahs.map { it.surahName }.distinct().filter { it.isNotBlank() }
        if (names.isNotEmpty()) {
            "سورة ${names.joinToString(" • ")}"
        } else {
            "سورة ${QuranSeedData.surahNameForPage(pageNumber)}"
        }
    }

    // Helper: compute exact rendered image rectangle inside imageContainerSize
    fun computeDrawnRect(boxW: Float, boxH: Float): Pair<Offset, Size> {
        if (boxW <= 0f || boxH <= 0f) return Offset.Zero to Size(boxW, boxH)
        return if (fitWidthScroll) {
            val drawW = boxW
            val drawH = drawW / imageIntrinsicRatio.coerceAtLeast(0.4f)
            Offset(0f, 0f) to Size(drawW, drawH)
        } else {
            val boxRatio = boxW / boxH
            if (imageIntrinsicRatio > boxRatio) {
                val drawW = boxW
                val drawH = drawW / imageIntrinsicRatio.coerceAtLeast(0.4f)
                Offset(0f, (boxH - drawH) / 2f) to Size(drawW, drawH)
            } else {
                val drawH = boxH
                val drawW = drawH * imageIntrinsicRatio
                Offset((boxW - drawW) / 2f, 0f) to Size(drawW, drawH)
            }
        }
    }

    val gestureModifier = Modifier
        .pointerInput(pageNumber, edition, isMuallimMode, highlightMap, fitWidthScroll, scale, offset) {
            detectTapGestures(
                onTap = { tapPos ->
                    if (isMuallimMode && highlightMap != null && imageContainerSize.width > 0 && imageContainerSize.height > 0) {
                        // Invert current zoom/pan transform back to unscaled container coords
                        val cx = imageContainerSize.width / 2f
                        val cy = imageContainerSize.height / 2f
                        val unscaledX = ((tapPos.x - offset.x - cx) / scale) + cx
                        val unscaledY = ((tapPos.y - offset.y - cy) / scale) + cy
                        val (imgTopLeft, imgSize) = computeDrawnRect(
                            imageContainerSize.width.toFloat(),
                            imageContainerSize.height.toFloat()
                        )
                        val normX = (unscaledX - imgTopLeft.x) / imgSize.width.coerceAtLeast(1f)
                        val normY = (unscaledY - imgTopLeft.y) / imgSize.height.coerceAtLeast(1f)
                        if (normX in 0.05f..0.95f && normY in 0.06f..0.94f) {
                            if (onMuallimTapAtNormalized(normX, normY)) return@detectTapGestures
                        }
                    }
                    onToggleChrome()
                },
                onDoubleTap = {
                    if (scale > 1.05f) {
                        scale = 1f
                        offset = Offset.Zero
                    } else {
                        scale = 2.25f
                    }
                }
            )
        }
        .pointerInput(pageNumber, edition, scale) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                do {
                    val event = awaitPointerEvent()
                    val pointerCount = event.changes.count { it.pressed }
                    val isMultiTouch = pointerCount >= 2
                    if (isMultiTouch || scale > 1.02f) {
                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()
                        val newScale = (scale * zoomChange).coerceIn(1f, 3.5f)
                        scale = newScale
                        if (newScale <= 1.02f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            val maxPanX = (size.width * (newScale - 1f)) / 2f
                            val maxPanY = (size.height * (newScale - 1f)) / 2f
                            offset = Offset(
                                x = (offset.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                                y = (offset.y + panChange.y).coerceIn(-maxPanY, maxPanY)
                            )
                        }
                        if (isMultiTouch || abs(zoomChange - 1f) > 0.01f || scale > 1.02f) {
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    }
                } while (event.changes.any { it.pressed })
            }
        }

    // For Color-Coded Tajweed on cream/tinted light paper canvas when night mode is active, keep light reading legibility or warm dimmed card
    val pageCanvasBg = if (edition == MushafEdition.TAJWEED_COLOR && isNightPaper) {
        Color(0xFFD5DFD7)
    } else {
        paperBg
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(if (compactChrome) 12.dp else 18.dp))
            .background(pageCanvasBg)
            .clipToBounds()
    ) {
        if (!compactChrome) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val outerInset = 4.dp.toPx()
                val innerInset = 10.dp.toPx()
                drawRoundRect(
                    color = frameGold.copy(alpha = 0.75f),
                    topLeft = Offset(outerInset, outerInset),
                    size = Size(size.width - outerInset * 2, size.height - outerInset * 2),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawRoundRect(
                    color = frameAccent.copy(alpha = 0.5f),
                    topLeft = Offset(innerInset, innerInset),
                    size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (compactChrome) 4.dp else 14.dp,
                    vertical = if (compactChrome) 4.dp else 12.dp
                ),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (!compactChrome) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        surahHeaderLabel,
                        fontFamily = AmiriFont,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (edition == MushafEdition.TAJWEED_COLOR && isNightPaper) Color(0xFF0B6642) else frameAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = bannerBg
                    ) {
                        Text(
                            if (edition == MushafEdition.TAJWEED_COLOR) "التجويد • ج${toArabicDigits(juzNumber)}"
                            else "الجزء ${toArabicDigits(juzNumber)}",
                            fontFamily = AmiriFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = frameGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                HorizontalDivider(
                    color = frameGold.copy(alpha = 0.35f),
                    modifier = Modifier.padding(vertical = 3.dp)
                )
            }

            // Ultra-HD Mushaf Image Container (supports FitPage Zoom, Landscape Full-Width Scroll, & Live Muallim Line Highlighting!)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
                    .onSizeChanged { imageContainerSize = it }
                    .then(gestureModifier),
                contentAlignment = if (fitWidthScroll) Alignment.TopCenter else Alignment.Center
            ) {
                if (!allImagesFailed) {
                    val scrollState = rememberScrollState()
                    val imageWrapperModifier = if (fitWidthScroll) {
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState, enabled = scale <= 1.02f)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                    } else {
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                    }

                    Box(modifier = imageWrapperModifier) {
                        key(pageNumber, edition, urlIndex) {
                            SubcomposeAsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(imageUrls[urlIndex])
                                    .size(perfTier.maxMushafDecodeWidthPx, perfTier.maxMushafDecodeHeightPx)
                                    .precision(Precision.INEXACT)
                                    .allowRgb565(true)
                                    .allowHardware(false)
                                    .diskCachePolicy(CachePolicy.ENABLED)
                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                    .crossfade(false)
                                    .build(),
                                onSuccess = { state ->
                                    val w = state.result.drawable.intrinsicWidth
                                    val h = state.result.drawable.intrinsicHeight
                                    if (w > 0 && h > 0) {
                                        imageIntrinsicRatio = w.toFloat() / h.toFloat()
                                    }
                                    val bmp = (state.result.drawable as? BitmapDrawable)?.bitmap
                                    if (bmp != null) {
                                        onBitmapLoadedForFrame(bmp)
                                    }
                                },
                                contentDescription = "${edition.titleAr} صفحة $pageNumber",
                                contentScale = if (fitWidthScroll) ContentScale.FillWidth else ContentScale.Fit,
                                colorFilter = activeColorFilter,
                                modifier = if (fitWidthScroll) {
                                    Modifier.fillMaxWidth()
                                } else {
                                    Modifier.fillMaxSize()
                                },
                                loading = {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 240.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            CircularProgressIndicator(color = frameGold)
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                "جاري تحميل صفحة ${toArabicDigits(pageNumber)} بدقة عالية...",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (edition == MushafEdition.TAJWEED_COLOR && isNightPaper) Color(0xFF1A1610)
                                                else inkColor.copy(alpha = 0.75f)
                                            )
                                        }
                                    }
                                },
                                error = {
                                    LaunchedEffect(pageNumber, edition, urlIndex) {
                                        if (urlIndex + 1 < imageUrls.size) {
                                            urlIndex += 1
                                        } else {
                                            allImagesFailed = true
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 240.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = frameGold,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            )
                        }

                        // Live Muallim Word-by-Word & Letter-by-Letter Moving Highlight Overlay
                        if (isMuallimMode && activeHighlightAyah != null && highlightMap != null) {
                            val wordBoxes = remember(activeHighlightAyah, highlightMap) {
                                highlightMap.wordBoxesForAyah(
                                    activeHighlightAyah.surahId,
                                    activeHighlightAyah.ayahNumber
                                )
                            }
                            if (wordBoxes.isNotEmpty()) {
                                val reducedMotionWord = rememberReducedMotionEnabled()
                                val activeGlowAlphaState: State<Float>? = if (isMuallimPlaying && !reducedMotionWord) {
                                    val pulseTrans = rememberInfiniteTransition(label = "muallimWordGlow")
                                    pulseTrans.animateFloat(
                                        initialValue = 0.22f,
                                        targetValue = 0.34f,
                                        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
                                        label = "muallimWordGlowAlpha"
                                    )
                                } else {
                                    null
                                }
                                val safeWordIdx = activeWordIndex.coerceIn(0, wordBoxes.lastIndex)
                                val charProgress = activeWordCharProgress.coerceIn(0f, 1f)

                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val (imgTopLeft, imgSize) = computeDrawnRect(size.width, size.height)
                                    val glowAlpha = activeGlowAlphaState?.value ?: if (isMuallimPlaying) 0.28f else 0.22f

                                    wordBoxes.forEachIndexed { idx, wBox ->
                                        val left = imgTopLeft.x + (wBox.leftFraction * imgSize.width)
                                        val right = imgTopLeft.x + (wBox.rightFraction * imgSize.width)
                                        val top = imgTopLeft.y + (wBox.topFraction * imgSize.height)
                                        val bottom = imgTopLeft.y + (wBox.bottomFraction * imgSize.height)
                                        val w = (right - left).coerceAtLeast(4f)
                                        val h = (bottom - top).coerceAtLeast(6f)
                                        val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                                        when {
                                            idx < safeWordIdx -> {
                                                // Spoken word: crisp clean emerald underline + faint whisper tint keeping Tajweed letters readable
                                                drawRoundRect(
                                                    color = frameAccent.copy(alpha = 0.10f),
                                                    topLeft = Offset(left, top),
                                                    size = Size(w, h),
                                                    cornerRadius = radius
                                                )
                                                drawLine(
                                                    color = frameAccent.copy(alpha = 0.65f),
                                                    start = Offset(right, bottom),
                                                    end = Offset(left, bottom),
                                                    strokeWidth = 1.6.dp.toPx(),
                                                    cap = StrokeCap.Round
                                                )
                                            }
                                            idx == safeWordIdx -> {
                                                // Active word: subtle capsule + smooth RTL letter-by-letter progressive sweep!
                                                drawRoundRect(
                                                    color = frameGold.copy(alpha = 0.14f),
                                                    topLeft = Offset(left, top),
                                                    size = Size(w, h),
                                                    cornerRadius = radius
                                                )
                                                val sweptW = (w * charProgress).coerceIn(2f, w)
                                                val sweepLeft = right - sweptW
                                                drawRoundRect(
                                                    color = frameGold.copy(alpha = glowAlpha),
                                                    topLeft = Offset(sweepLeft, top),
                                                    size = Size(sweptW, h),
                                                    cornerRadius = radius
                                                )
                                                // Glowing RTL calligraphic underline up to the active letter
                                                drawLine(
                                                    color = frameAccent,
                                                    start = Offset(right, bottom),
                                                    end = Offset(sweepLeft, bottom),
                                                    strokeWidth = 2.6.dp.toPx(),
                                                    cap = StrokeCap.Round
                                                )
                                                // Moving letter cursor beam + top/bottom pin
                                                drawLine(
                                                    color = frameGold,
                                                    start = Offset(sweepLeft, top + 2.dp.toPx()),
                                                    end = Offset(sweepLeft, bottom),
                                                    strokeWidth = 1.6.dp.toPx(),
                                                    cap = StrokeCap.Round
                                                )
                                                drawCircle(
                                                    color = frameAccent,
                                                    radius = 2.8.dp.toPx(),
                                                    center = Offset(sweepLeft, bottom)
                                                )
                                            }
                                            else -> {
                                                // Upcoming word in active Ayah: thin guiding dotted-feel underline
                                                drawLine(
                                                    color = frameGold.copy(alpha = 0.30f),
                                                    start = Offset(right, bottom),
                                                    end = Offset(left, bottom),
                                                    strokeWidth = 1.dp.toPx(),
                                                    cap = StrokeCap.Round
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (edition == MushafEdition.TAJWEED_COLOR) {
                    TajweedPageColorFallback(
                        pageNumber = pageNumber,
                        isNightPaper = isNightPaper,
                        inkColor = inkColor,
                        frameGold = frameGold,
                        frameAccent = frameAccent,
                        onLoadTajweedFallback = onLoadTajweedFallback,
                        onRetryImages = {
                            urlIndex = 0
                            allImagesFailed = false
                        }
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.CloudOff, contentDescription = null, tint = frameGold, modifier = Modifier.size(44.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "تعذر تحميل صورة الصفحة ${toArabicDigits(pageNumber)} بدقة عالية. يرجى التحقق من اتصال الإنترنت ثم إعادة المحاولة.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = inkColor,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                urlIndex = 0
                                allImagesFailed = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = frameAccent)
                        ) {
                            Text("إعادة تحميل الصفحة", color = Color.White)
                        }
                    }
                }

                // Reset Zoom indicator badge when zoomed in
                if (scale > 1.05f) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = bannerBg.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .border(0.8.dp, frameGold, RoundedCornerShape(14.dp))
                            .clickable {
                                scale = 1f
                                offset = Offset.Zero
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.ZoomOutMap, contentDescription = "إعادة ضبط التكبير", tint = frameGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "${String.format("%.1f", scale)}×",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = inkColor
                            )
                        }
                    }
                }
            }

            if (!compactChrome) {
                HorizontalDivider(
                    color = frameGold.copy(alpha = 0.35f),
                    modifier = Modifier.padding(vertical = 3.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = bannerBg,
                        modifier = Modifier.border(0.8.dp, frameGold.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                    ) {
                        Text(
                            "ـ ${toArabicDigits(pageNumber)} ـ",
                            fontFamily = AmiriFont,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = inkColor,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TajweedPageColorFallback(
    pageNumber: Int,
    isNightPaper: Boolean,
    inkColor: Color,
    frameGold: Color,
    frameAccent: Color,
    onLoadTajweedFallback: suspend () -> List<AlQuranPageAyah>,
    onRetryImages: () -> Unit
) {
    var isLoading by remember(pageNumber) { mutableStateOf(true) }
    var ayahs by remember(pageNumber) { mutableStateOf<List<AlQuranPageAyah>>(emptyList()) }

    LaunchedEffect(pageNumber) {
        isLoading = true
        ayahs = onLoadTajweedFallback()
        isLoading = false
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = frameGold)
                Spacer(modifier = Modifier.height(8.dp))
                Text("جاري تحميل مصحف التجويد الملوّن...", style = MaterialTheme.typography.labelMedium, color = inkColor)
            }
        }
    } else if (ayahs.isNotEmpty()) {
        val textColor = if (isNightPaper) Color(0xFF1A1610) else inkColor
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "عرض التجويد الملوّن المباشر",
                    style = MaterialTheme.typography.labelSmall,
                    color = frameAccent,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onRetryImages) {
                    Text("إعادة محاولة الصورة", style = MaterialTheme.typography.labelSmall, color = frameGold)
                }
            }
            val annotatedPage = remember(ayahs, isNightPaper) {
                buildAnnotatedString {
                    var lastSurah = -1
                    ayahs.forEach { ayah ->
                        if (ayah.surah.number != lastSurah) {
                            if (lastSurah != -1) append("\n\n")
                            withStyle(SpanStyle(color = frameAccent, fontWeight = FontWeight.Bold)) {
                                append("﴿ ${ayah.surah.name} ﴾\n")
                            }
                            lastSurah = ayah.surah.number
                        }
                        append(TajweedAnnotatedParser.parseToAnnotatedString(ayah.text, isNightPaper = false))
                        withStyle(SpanStyle(color = frameGold, fontWeight = FontWeight.Bold)) {
                            append(" ﴿${toArabicDigits(ayah.numberInSurah)}﴾ ")
                        }
                    }
                }
            }
            Text(
                text = annotatedPage,
                fontFamily = AmiriFont,
                fontSize = 23.sp,
                lineHeight = 42.sp,
                color = textColor,
                textAlign = TextAlign.Justify,
                modifier = Modifier.fillMaxWidth()
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.CloudOff, contentDescription = null, tint = frameGold, modifier = Modifier.size(44.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                "تعذر تحميل صفحة مصحف التجويد ${toArabicDigits(pageNumber)}. تحقق من الاتصال وحاول مجددًا.",
                style = MaterialTheme.typography.bodyMedium,
                color = if (isNightPaper) Color(0xFF1A1610) else inkColor,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onRetryImages,
                colors = ButtonDefaults.buttonColors(containerColor = frameAccent)
            ) {
                Text("إعادة المحاولة", color = Color.White)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafDisplayAndEditionSheet(
    selectedEdition: MushafEdition,
    selectedMode: MushafDisplayMode,
    isNightPaper: Boolean,
    onSelectEdition: (MushafEdition) -> Unit,
    onSelectMode: (MushafDisplayMode) -> Unit,
    onToggleNightPaper: () -> Unit,
    onOpenTajweedGuide: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "طبعة المصحف وخيارات العرض",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text("اختر طبعة المصحف المصوّر", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            MushafEdition.entries.forEach { edition ->
                val selected = edition == selectedEdition
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            if (selected) 1.4.dp else 0.8.dp,
                            if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable { onSelectEdition(edition) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(edition.titleAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(edition.subtitleAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (selected) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "مختارة", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            Text("وضعية العرض (مُحسّنة للوضع العرضي والأفقي)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MushafDisplayMode.entries.forEach { mode ->
                    FilterChip(
                        selected = mode == selectedMode,
                        onClick = { onSelectMode(mode) },
                        label = { Text(mode.titleAr) },
                        modifier = Modifier.testTag("display_mode_${mode.name}")
                    )
                }
            }
            Text(
                "نصيحة: عند تدوير الهاتف بالعرض، يُفعّل الوضع «ملء العرض» تلقائيًا لتكبير الخط بالعرض الكامل مع التمرير الرأسي، كما يمكنك التكبير بإصبعين أو النقر المزدوج وإخفاء الأشرطة بنقرة واحدة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleNightPaper,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(if (isNightPaper) Icons.Default.LightMode else Icons.Default.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isNightPaper) "ورق نهاري" else "ورق ليلي")
                }
                Button(
                    onClick = onOpenTajweedGuide,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.2f)
                ) {
                    Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("دليل ألوان التجويد")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TajweedComprehensiveGuideSheet(
    onDismiss: () -> Unit
) {
    var selectedCategory by rememberSaveable { mutableStateOf(TajweedCategory.COLORS) }
    val filteredRules = remember(selectedCategory) {
        TajweedGuideCatalog.rules.filter { it.category == selectedCategory }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "دليل أحكام وألوان التجويد الشامل",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "مفتاح ألوان مصحف التجويد وأحكام التلاوة الصحيحة بالأمثلة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TajweedCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.titleAr) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filteredRules, key = { it.id }) { rule ->
                    TajweedGuideRuleCard(rule)
                }
            }
        }
    }
}

@Composable
private fun TajweedGuideRuleCard(rule: TajweedGuideRule) {
    val swatchColor = Color(rule.swatchHex)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, swatchColor.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        rule.titleAr,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = swatchColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        rule.colorNameAr,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = swatchColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                rule.summaryAr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                "الضابط والحروف: ${rule.lettersOrRule}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    rule.exampleAr,
                    fontFamily = AmiriFont,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = swatchColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MushafJumpBottomSheet(
    currentPage: Int,
    onDismiss: () -> Unit,
    onSelectPage: (Int) -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) } // 0: Surahs, 1: Juz, 2: Page Number
    var surahFilter by rememberSaveable { mutableStateOf("") }
    var pageInput by rememberSaveable { mutableStateOf(currentPage.toString()) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text("الانتقال السريع في المصحف المصوّر", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("السور") })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("الأجزاء") })
                FilterChip(selected = tab == 2, onClick = { tab = 2 }, label = { Text("رقم الصفحة") })
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (tab) {
                0 -> {
                    OutlinedTextField(
                        value = surahFilter,
                        onValueChange = { surahFilter = it },
                        placeholder = { Text("ابحث عن اسم السورة...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val filtered = remember(surahFilter) {
                        if (surahFilter.isBlank()) QuranSeedData.allSurahsMetadata
                        else QuranSeedData.allSurahsMetadata.filter {
                            it.name.contains(surahFilter.trim()) || it.id.toString() == surahFilter.trim()
                        }
                    }
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(filtered, key = { it.id }) { surah ->
                            val startPage = QuranSeedData.startPageForSurah(surah.id)
                            ListItem(
                                headlineContent = { Text("سورة ${surah.name}", fontFamily = AmiriFont, fontSize = 19.sp, fontWeight = FontWeight.Bold) },
                                supportingContent = { Text("${surah.type} • ${surah.totalAyahs} آية") },
                                trailingContent = {
                                    Text("ص ${toArabicDigits(startPage)}", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                                },
                                modifier = Modifier.clickable { onSelectPage(startPage) }
                            )
                        }
                    }
                }

                1 -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.heightIn(max = 360.dp).padding(bottom = 16.dp)
                    ) {
                        items(30) { idx ->
                            val juzNum = idx + 1
                            val startPage = QuranSeedData.juzStartPages[idx]
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.clickable { onSelectPage(startPage) }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("الجزء ${toArabicDigits(juzNum)}", fontWeight = FontWeight.Bold)
                                    Text("ص ${toArabicDigits(startPage)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                }

                else -> {
                    OutlinedTextField(
                        value = pageInput,
                        onValueChange = { value -> pageInput = value.filter { it.isDigit() }.take(3) },
                        label = { Text("أدخل رقم الصفحة (١ - ٦٠٤)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val parsed = pageInput.toIntOrNull()?.coerceIn(1, 604) ?: currentPage
                            onSelectPage(parsed)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("انتقال إلى الصفحة")
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

private fun toArabicDigits(number: Int): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
        if (ch in '0'..'9') arabicDigits[ch - '0'] else ch
    }.joinToString("")
}
