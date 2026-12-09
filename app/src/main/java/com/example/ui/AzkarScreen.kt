package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.SanctuaryFilterChip
import com.example.ui.components.SanctuaryHairlineDivider
import com.example.ui.components.SanctuaryOrbButton
import com.example.ui.components.SanctuaryOutlinedGroup
import com.example.ui.components.SanctuaryScreenHeader
import com.example.ui.components.SanctuarySearchField
import com.example.ui.components.SanctuarySectionTitle
import com.example.ui.components.SanctuarySegmentItem
import com.example.ui.components.SanctuarySegmentedBar
import com.example.ui.components.SanctuarySurfaceCard
import com.example.ui.components.islamicGeometricWatermark
import com.example.ui.components.luxurySpecularBorder
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.components.sanctuaryCanvasBackdrop
import com.example.ui.components.sanctuaryMotionMillis
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.ScheherazadeNewFont
import com.example.viewmodel.AzkarCategorySummary
import com.example.viewmodel.AzkarViewModel
import com.example.viewmodel.DhikrProgressItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AzkarScreen(
    initialCategoryId: Int? = null,
    onConsumedInitialCategory: () -> Unit = {},
    viewModel: AzkarViewModel = viewModel()
) {
    val activeCategoryId by viewModel.activeCategoryId.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0: Azkar Hub, 1: Electronic Tasbih

    LaunchedEffect(initialCategoryId) {
        if (initialCategoryId != null) {
            selectedTab = 0
            viewModel.openCategory(initialCategoryId)
            onConsumedInitialCategory()
        }
    }

    if (activeCategoryId != null) {
        BackHandler {
            viewModel.closeCategory()
        }
        AzkarCategoryPagerScreen(viewModel = viewModel)
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(sanctuaryCanvasBackdrop())
            .padding(top = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 980.dp)
                .fillMaxSize()
        ) {
            SanctuaryScreenHeader(
                title = "حصن المسلم والمسبحة",
                subtitle = "أذكار الصباح والمساء ومسبحة رقمية هادئة",
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))

            SanctuarySegmentedBar(
                items = listOf(
                    SanctuarySegmentItem(0, "أقسام الأذكار", Icons.Default.AutoStories, "tab_azkar"),
                    SanctuarySegmentItem(1, "المسبحة الإلكترونية", Icons.Default.TouchApp, "tab_tasbih")
                ),
                selected = selectedTab,
                onSelect = { selectedTab = it },
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (selectedTab == 0) {
                AzkarCategoriesHub(viewModel = viewModel)
            } else {
                TasbihTab(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AzkarCategoriesHub(viewModel: AzkarViewModel) {
    val summaries by viewModel.categorySummaries.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val recommended = summaries.find { it.category.id == viewModel.recommendedCategoryId }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideLandscape = maxWidth >= 600.dp
        if (isWideLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SanctuarySearchField(
                        value = searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        placeholder = "ابحث في جميع الأذكار والأدعية...",
                        testTag = "azkar_search_input"
                    )
                    if (recommended != null) {
                        SanctuarySurfaceCard(
                            cornerRadius = 24.dp,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            emphasis = 1.35f,
                            modifier = Modifier
                                .clip(RoundedCornerShape(24.dp))
                                .clickable { viewModel.openCategory(recommended.category.id) }
                                .testTag("azkar_recommended_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .islamicGeometricWatermark(
                                        accentColor = MaterialTheme.colorScheme.secondary,
                                        lineAlpha = 0.09f
                                    )
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            "موصى به لوقتك الحالي",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        "${(recommended.progress * 100).toInt()}%",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    recommended.category.name,
                                    fontFamily = AmiriFont,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    "${recommended.dhikrCount} ذكرًا • اضغط للبدء صفحة بصفحة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = { recommended.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = MaterialTheme.colorScheme.secondary,
                                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                Box(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight()
                ) {
                    if (searchQuery.trim().length >= 2) {
                        if (searchResults.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    "لم يتم العثور على أذكار مطابقة",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 28.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(searchResults, key = { it.id }) { item ->
                                    val catName = summaries.find { it.category.id == item.categoryId }?.category?.name.orEmpty()
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .luxurySpecularBorder(cornerRadius = 20.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable { viewModel.openCategory(item.categoryId) }
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Text(
                                                "$catName • ${item.title}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.secondary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                item.text,
                                                fontFamily = AmiriFont,
                                                fontSize = 19.sp,
                                                lineHeight = 31.sp,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item {
                                SanctuarySectionTitle(title = "اختر قسمًا للبدء")
                            }
                            if (summaries.isNotEmpty()) {
                                item {
                                    SanctuaryOutlinedGroup(cornerRadius = 18.dp) {
                                        summaries.forEachIndexed { idx, summary ->
                                            AzkarCategoryHubCard(
                                                summary = summary,
                                                icon = iconForCategory(summary.category.id),
                                                onClick = { viewModel.openCategory(summary.category.id) }
                                            )
                                            if (idx < summaries.lastIndex) {
                                                SanctuaryHairlineDivider(insetStart = 72.dp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                SanctuarySearchField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    placeholder = "ابحث في جميع الأذكار والأدعية...",
                    modifier = Modifier.padding(horizontal = 20.dp),
                    testTag = "azkar_search_input"
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (searchQuery.trim().length >= 2) {
                    if (searchResults.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "لم يتم العثور على أذكار مطابقة",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 36.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(searchResults, key = { it.id }) { item ->
                                val catName = summaries.find { it.category.id == item.categoryId }?.category?.name.orEmpty()
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .luxurySpecularBorder(cornerRadius = 20.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { viewModel.openCategory(item.categoryId) }
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            "$catName • ${item.title}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            item.text,
                                            fontFamily = AmiriFont,
                                            fontSize = 19.sp,
                                            lineHeight = 31.sp,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (recommended != null) {
                            item {
                                SanctuarySurfaceCard(
                                    cornerRadius = 26.dp,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                    emphasis = 1.35f,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(26.dp))
                                        .clickable { viewModel.openCategory(recommended.category.id) }
                                        .testTag("azkar_recommended_card")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .islamicGeometricWatermark(
                                                accentColor = MaterialTheme.colorScheme.secondary,
                                                lineAlpha = 0.09f
                                            )
                                            .padding(20.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
                                            ) {
                                                Text(
                                                    "موصى به لوقتك الحالي",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                            Text(
                                                "${(recommended.progress * 100).toInt()}%",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            recommended.category.name,
                                            fontFamily = AmiriFont,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            "${recommended.dhikrCount} ذكرًا • اضغط للبدء صفحة بصفحة",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        LinearProgressIndicator(
                                            progress = { recommended.progress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(4.dp)),
                                            color = MaterialTheme.colorScheme.secondary,
                                            trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            SanctuarySectionTitle(
                                title = "اختر قسمًا للبدء",
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        if (summaries.isNotEmpty()) {
                            item {
                                SanctuaryOutlinedGroup(cornerRadius = 18.dp) {
                                    summaries.forEachIndexed { idx, summary ->
                                        AzkarCategoryHubCard(
                                            summary = summary,
                                            icon = iconForCategory(summary.category.id),
                                            onClick = { viewModel.openCategory(summary.category.id) }
                                        )
                                        if (idx < summaries.lastIndex) {
                                            SanctuaryHairlineDivider(insetStart = 72.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AzkarCategoryHubCard(
    summary: AzkarCategorySummary,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val isDone = summary.progress >= 1f && summary.dhikrCount > 0
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("azkar_category_${summary.category.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(50.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = if (isDone) gold else primary,
                    startAngle = -90f,
                    sweepAngle = 360f * summary.progress.coerceIn(0f, 1f),
                    useCenter = false,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (isDone) gold.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    )
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Default.CheckCircle else icon,
                    contentDescription = null,
                    tint = if (isDone) gold else primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                summary.category.name,
                fontFamily = AmiriFont,
                fontSize = 20.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (summary.category.subtitle.isNotBlank()) {
                Text(
                    summary.category.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                "أتممت ${toArabicDigits(summary.completedDhikrCount)} من ${toArabicDigits(summary.dhikrCount)} ذكرًا",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isDone) gold else primary
            )
        }

        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            Icons.Default.ChevronLeft,
            contentDescription = "فتح القسم",
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AzkarCategoryPagerScreen(viewModel: AzkarViewModel) {
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val azkarList by viewModel.azkarList.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val autoAdvance by viewModel.autoAdvance.collectAsStateWithLifecycle()
    val speakingDhikrId by viewModel.speakingDhikrId.collectAsStateWithLifecycle()

    val currentCategory = categories.find { it.id == selectedCategoryId }
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { azkarList.size.coerceAtLeast(1) }
    )
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(selectedCategoryId) {
        if (pagerState.currentPage != 0) {
            pagerState.scrollToPage(0)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxSize()
        ) {
            SanctuaryScreenHeader(
                title = currentCategory?.name ?: "الأذكار",
                subtitle = if (azkarList.isNotEmpty()) {
                    "الذكر ${toArabicDigits(pagerState.currentPage + 1)} من ${toArabicDigits(azkarList.size)}  •  ${toArabicDigits((progress * 100).toInt())}٪"
                } else "جاري التحميل...",
                onBackClick = { viewModel.closeCategory() },
                backTestTag = "azkar_back_btn",
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (autoAdvance) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .luxurySpecularBorder(cornerRadius = 14.dp, emphasis = if (autoAdvance) 1.3f else 0.8f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { viewModel.toggleAutoAdvance() }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(
                            "تلقائي",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (autoAdvance) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                SanctuaryOrbButton(
                    icon = Icons.Default.Refresh,
                    contentDescription = "إعادة ضبط",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = {
                        viewModel.resetCurrentCategory()
                        coroutineScope.launch { pagerState.animateScrollToPage(0) }
                    },
                    testTag = "azkar_reset_btn"
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.primaryContainer
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (azkarList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    pageSpacing = 14.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("azkar_pager")
                ) { pageIndex ->
                    val dhikr = azkarList[pageIndex]
                    SingleDhikrBookCard(
                        dhikr = dhikr,
                        pageNumber = pageIndex + 1,
                        totalPages = azkarList.size,
                        isSpeaking = speakingDhikrId == dhikr.id,
                        onTapCount = {
                            val finished = viewModel.incrementDhikr(dhikr.id)
                            if (finished && autoAdvance && pageIndex + 1 < azkarList.size) {
                                coroutineScope.launch {
                                    delay(260)
                                    pagerState.animateScrollToPage(pageIndex + 1)
                                }
                            }
                        },
                        onSpeak = { viewModel.toggleSpeakDhikr(dhikr) }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Page Navigation Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            if (pagerState.currentPage > 0) {
                                coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            }
                        },
                        enabled = pagerState.currentPage > 0,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("السابق")
                    }

                    if (progress >= 1f) {
                        val nextCategory = categories.firstOrNull { it.id == selectedCategoryId + 1 }
                        Button(
                            onClick = {
                                if (nextCategory != null) {
                                    viewModel.openCategory(nextCategory.id)
                                } else {
                                    viewModel.closeCategory()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                if (nextCategory != null) "القسم التالي" else "أتممت بحمد الله",
                                color = MaterialTheme.colorScheme.onSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Text(
                            "${toArabicDigits(pagerState.currentPage + 1)} من ${toArabicDigits(azkarList.size)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Button(
                        onClick = {
                            if (pagerState.currentPage + 1 < azkarList.size) {
                                coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                        },
                        enabled = pagerState.currentPage + 1 < azkarList.size,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("التالي")
                    }
                }
            }
        }
    }
}

@Composable
private fun SingleDhikrBookCard(
    dhikr: DhikrProgressItem,
    pageNumber: Int,
    totalPages: Int,
    isSpeaking: Boolean,
    onTapCount: () -> Unit,
    onSpeak: () -> Unit
) {
    val isCompleted = dhikr.currentCount >= dhikr.maxCount
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val ratio = (dhikr.currentCount.toFloat() / dhikr.maxCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val goldColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.primaryContainer

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isCompleted) 1.4.dp else 1.dp,
            color = if (isCompleted) goldColor.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = !isCompleted) {
                val willFinish = dhikr.currentCount + 1 >= dhikr.maxCount
                haptic.performHapticFeedback(
                    if (willFinish) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                )
                onTapCount()
            }
            .testTag("dhikr_page_card_${dhikr.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .islamicGeometricWatermark(
                    accentColor = if (isCompleted) goldColor else primaryColor,
                    lineAlpha = 0.04f
                )
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isCompleted) goldColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        dhikr.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isCompleted) goldColor else primaryColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Text(
                    "الذكر ${toArabicDigits(pageNumber)} من ${toArabicDigits(totalPages)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 14.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    dhikr.text,
                    fontFamily = ScheherazadeNewFont,
                    fontSize = 26.sp,
                    lineHeight = 48.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (dhikr.virtue.isNotBlank()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    // Editorial vertical-rule annotation instead of boxed pill inside card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(22.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(goldColor.copy(alpha = 0.72f))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "الفضل: ${dhikr.virtue}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SanctuaryOrbButton(
                    icon = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isSpeaking) "إيقاف القراءة" else "استماع للذكر",
                    tint = if (isSpeaking) goldColor else primaryColor,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    onClick = onSpeak
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !isCompleted) {
                            val willFinish = dhikr.currentCount + 1 >= dhikr.maxCount
                            haptic.performHapticFeedback(
                                if (willFinish) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                            )
                            onTapCount()
                        }
                        .testTag("dhikr_increment_${dhikr.id}")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = if (isCompleted) goldColor else primaryColor,
                            startAngle = -90f,
                            sweepAngle = 360f * ratio,
                            useCenter = false,
                            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    val counterMotionMs = sanctuaryMotionMillis(140)
                    AnimatedContent(
                        targetState = dhikr.currentCount,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(counterMotionMs)) togetherWith fadeOut(animationSpec = tween(counterMotionMs))
                        },
                        label = "singleDhikrCounter"
                    ) { count ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (isCompleted) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "مكتمل",
                                    tint = goldColor,
                                    modifier = Modifier.size(28.dp)
                                )
                            } else {
                                Text(
                                    toArabicDigits(count),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor
                                )
                            }
                            Text(
                                "من ${toArabicDigits(dhikr.maxCount)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                SanctuaryOrbButton(
                    icon = Icons.Default.Share,
                    contentDescription = "مشاركة",
                    tint = primaryColor,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${dhikr.title}\n${dhikr.text}\nعبر تطبيق هداية")
                        }
                        context.startActivity(Intent.createChooser(intent, "مشاركة الذكر"))
                    }
                )
            }
        }
    }
}

private fun iconForCategory(categoryId: Int): ImageVector = when (categoryId) {
    1 -> Icons.Default.WbSunny
    2 -> Icons.Default.NightsStay
    3 -> Icons.Default.Mosque
    4 -> Icons.Default.Bedtime
    5 -> Icons.Default.Alarm
    6 -> Icons.Default.Spa
    else -> Icons.Default.Favorite
}

@Composable
private fun TasbihTab(viewModel: AzkarViewModel) {
    val currentCount by viewModel.tasbihCurrentCount.collectAsStateWithLifecycle()
    val target by viewModel.tasbihTarget.collectAsStateWithLifecycle()
    val presetIndex by viewModel.tasbihPresetIndex.collectAsStateWithLifecycle()
    val todayCount by viewModel.tasbihToday.collectAsStateWithLifecycle()
    val totalCount by viewModel.tasbihTotal.collectAsStateWithLifecycle()
    val presets = viewModel.tasbihPresets
    val activePreset = presets.getOrElse(presetIndex) { presets.first() }
    val haptic = LocalHapticFeedback.current

    val reducedMotion = rememberReducedMotionEnabled()
    var pressedScale by remember { mutableFloatStateOf(1f) }
    val animatedScale by animateFloatAsState(
        targetValue = if (reducedMotion) 1f else pressedScale,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.72f, stiffness = 460f),
        finishedListener = { pressedScale = 1f },
        label = "tasbihBounce"
    )

    val sweepProgress = if (target > 0) (currentCount.toFloat() / target.toFloat()).coerceIn(0f, 1f) else 1f
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val surfaceColor = MaterialTheme.colorScheme.surface

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideLandscape = maxWidth >= 600.dp
        val isShortLandscape = maxHeight < 520.dp
        val ringDiameter = if (isWideLandscape) {
            minOf(252.dp, (maxHeight - 86.dp).coerceAtLeast(164.dp))
        } else {
            258.dp
        }

        if (isWideLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(if (isShortLandscape) 10.dp else 14.dp, Alignment.CenterVertically)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEachIndexed { idx, item ->
                            val isSelected = idx == presetIndex
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) primaryColor else surfaceColor,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .then(if (!isSelected) Modifier.luxurySpecularBorder(cornerRadius = 16.dp) else Modifier)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { viewModel.selectTasbihPreset(idx) }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                                    Text(
                                        item.phrase,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("الهدف:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        listOf(33 to "٣٣", 99 to "٩٩", 100 to "١٠٠", 0 to "مفتوح").forEach { (valTarget, label) ->
                            SanctuaryFilterChip(
                                label = label,
                                selected = target == valTarget,
                                onClick = { viewModel.setTasbihTarget(valTarget) },
                                useSecondaryAccent = true
                            )
                        }
                    }

                    Column {
                        Text(
                            activePreset.phrase,
                            fontFamily = AmiriFont,
                            fontSize = if (isShortLandscape) 26.sp else 31.sp,
                            lineHeight = if (isShortLandscape) 38.sp else 46.sp,
                            fontWeight = FontWeight.Bold,
                            color = secondaryColor
                        )
                        Text(
                            activePreset.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("تسبيحات اليوم", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    "$todayCount",
                                    fontFamily = AmiriFont,
                                    fontSize = 24.sp,
                                    lineHeight = 36.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor,
                                    style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Ltr)
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier
                                    .height(34.dp)
                                    .width(1.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("الإجمالي الكلي", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    "$totalCount",
                                    fontFamily = AmiriFont,
                                    fontSize = 24.sp,
                                    lineHeight = 36.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Ltr)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(0.48f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(ringDiameter)
                            .scale(animatedScale)
                            .clip(CircleShape)
                            .clickable {
                                pressedScale = 0.94f
                                val hitTarget = viewModel.incrementTasbih()
                                haptic.performHapticFeedback(
                                    if (hitTarget) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                                )
                            }
                            .testTag("tasbih_tap_btn")
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val beadRingRadius = size.minDimension / 2f - 14.dp.toPx()

                            drawCircle(
                                color = trackColor,
                                radius = beadRingRadius,
                                center = center,
                                style = Stroke(width = 1.4.dp.toPx())
                            )

                            val totalBeads = 33
                            val litBeads = if (target > 0) ((sweepProgress * totalBeads).toInt().coerceIn(0, totalBeads))
                            else (currentCount % (totalBeads + 1))

                            for (i in 0 until totalBeads) {
                                val angle = -PI / 2.0 + (2.0 * PI * i / totalBeads)
                                val bx = center.x + (beadRingRadius * cos(angle)).toFloat()
                                val by = center.y + (beadRingRadius * sin(angle)).toFloat()
                                val isLit = i < litBeads
                                val beadR = if (i % 11 == 0) 6.dp.toPx() else 4.2.dp.toPx()
                                drawCircle(
                                    color = when {
                                        isLit && target > 0 && currentCount >= target -> secondaryColor
                                        isLit -> primaryColor
                                        else -> trackColor
                                    },
                                    radius = beadR,
                                    center = Offset(bx, by)
                                )
                            }

                            val domeR = beadRingRadius - 22.dp.toPx()
                            drawCircle(color = surfaceColor, radius = domeR, center = center)
                            drawCircle(
                                brush = Brush.linearGradient(colors = listOf(secondaryColor.copy(alpha = 0.55f), primaryColor.copy(alpha = 0.45f))),
                                radius = domeR,
                                center = center,
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "$currentCount",
                                fontFamily = AmiriFont,
                                fontSize = if (isShortLandscape) 40.sp else 52.sp,
                                lineHeight = if (isShortLandscape) 50.sp else 66.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.displayLarge.copy(textDirection = TextDirection.Ltr)
                            )
                            if (target > 0) {
                                Text(
                                    "من $target",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = secondaryColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Text(
                                    "اضغط للتسبيح",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = { viewModel.resetTasbihSession() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tasbih_reset_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تصفير الدورة")
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEachIndexed { idx, item ->
                        val isSelected = idx == presetIndex
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) primaryColor else surfaceColor,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .then(if (!isSelected) Modifier.luxurySpecularBorder(cornerRadius = 16.dp) else Modifier)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { viewModel.selectTasbihPreset(idx) }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                                Text(
                                    item.phrase,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الهدف:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf(33 to "٣٣", 99 to "٩٩", 100 to "١٠٠", 0 to "مفتوح").forEach { (valTarget, label) ->
                        SanctuaryFilterChip(
                            label = label,
                            selected = target == valTarget,
                            onClick = { viewModel.setTasbihTarget(valTarget) },
                            useSecondaryAccent = true
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    activePreset.phrase,
                    fontFamily = AmiriFont,
                    fontSize = 31.sp,
                    lineHeight = 46.sp,
                    fontWeight = FontWeight.Bold,
                    color = secondaryColor,
                    textAlign = TextAlign.Center
                )
                Text(
                    activePreset.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(18.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(258.dp)
                        .scale(animatedScale)
                        .clip(CircleShape)
                        .clickable {
                            pressedScale = 0.94f
                            val hitTarget = viewModel.incrementTasbih()
                            haptic.performHapticFeedback(
                                if (hitTarget) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                            )
                        }
                        .testTag("tasbih_tap_btn")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val beadRingRadius = size.minDimension / 2f - 14.dp.toPx()

                        drawCircle(
                            color = trackColor,
                            radius = beadRingRadius,
                            center = center,
                            style = Stroke(width = 1.4.dp.toPx())
                        )

                        val totalBeads = 33
                        val litBeads = if (target > 0) ((sweepProgress * totalBeads).toInt().coerceIn(0, totalBeads))
                        else (currentCount % (totalBeads + 1))

                        for (i in 0 until totalBeads) {
                            val angle = -PI / 2.0 + (2.0 * PI * i / totalBeads)
                            val bx = center.x + (beadRingRadius * cos(angle)).toFloat()
                            val by = center.y + (beadRingRadius * sin(angle)).toFloat()
                            val isLit = i < litBeads
                            val beadR = if (i % 11 == 0) 6.dp.toPx() else 4.2.dp.toPx()
                            drawCircle(
                                color = when {
                                    isLit && target > 0 && currentCount >= target -> secondaryColor
                                    isLit -> primaryColor
                                    else -> trackColor
                                },
                                radius = beadR,
                                center = Offset(bx, by)
                            )
                        }

                        val domeR = beadRingRadius - 22.dp.toPx()
                        drawCircle(
                            color = surfaceColor,
                            radius = domeR,
                            center = center
                        )
                        drawCircle(
                            brush = Brush.linearGradient(colors = listOf(secondaryColor.copy(alpha = 0.55f), primaryColor.copy(alpha = 0.45f))),
                            radius = domeR,
                            center = center,
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "$currentCount",
                            fontFamily = AmiriFont,
                            fontSize = 52.sp,
                            lineHeight = 66.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.displayLarge.copy(textDirection = TextDirection.Ltr)
                        )
                        if (target > 0) {
                            Text(
                                "من $target",
                                style = MaterialTheme.typography.titleMedium,
                                color = secondaryColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Text(
                                "اضغط للتسبيح",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = { viewModel.resetTasbihSession() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("tasbih_reset_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تصفير الدورة")
                }

                Spacer(modifier = Modifier.height(16.dp))

                SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("تسبيحات اليوم", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "$todayCount",
                                fontFamily = AmiriFont,
                                fontSize = 24.sp,
                                lineHeight = 36.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor,
                                style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Ltr)
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier
                                .height(34.dp)
                                .width(1.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("الإجمالي الكلي", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "$totalCount",
                                fontFamily = AmiriFont,
                                fontSize = 24.sp,
                                lineHeight = 36.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Ltr)
                            )
                        }
                    }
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
