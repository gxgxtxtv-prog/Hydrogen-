package com.example.ui

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.IslamicLibraryCatalog
import com.example.domain.LibraryCategory
import com.example.domain.UnifiedSearchTarget
import com.example.ui.components.CelestialPrayerArc
import com.example.ui.components.CompanionFeedbackStrip
import com.example.ui.components.DailyWeeklyPrayerSummaryCard
import com.example.ui.components.PrayerCompanionBanner
import com.example.ui.components.SanctuaryAsyncDrawableImage
import com.example.ui.components.islamicGeometricWatermark
import com.example.ui.components.luxurySpecularBorder
import com.example.ui.components.sanctuaryMotionMillis
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.LocalSanctuaryHeroColors
import com.example.ui.theme.SanctuaryHeroColors
import com.example.ui.theme.SanctuaryRadius
import com.example.ui.theme.SanctuarySpacing
import com.example.viewmodel.CompanionViewModel
import com.example.viewmodel.DashboardClockState
import com.example.viewmodel.DashboardViewModel
import com.example.viewmodel.DaySalahSummary
import com.example.viewmodel.PrayerRowItem
import com.example.viewmodel.RadioViewModel
import kotlinx.coroutines.flow.StateFlow

@Composable
fun DashboardScreen(
    onNavigateToQuran: (Int?) -> Unit,
    onOpenLastMushaf: () -> Unit = { onNavigateToQuran(null) },
    onOpenMushafPage: (Int) -> Unit = { onOpenLastMushaf() },
    onOpenMuallim: () -> Unit = { onOpenLastMushaf() },
    onNavigateToAzkar: () -> Unit,
    onNavigateToAzkarCategory: (Int) -> Unit = { onNavigateToAzkar() },
    onNavigateToQibla: () -> Unit,
    onNavigateToRadio: () -> Unit,
    onOpenTools: (ToolsSection) -> Unit,
    onOpenAdhan: () -> Unit = {},
    onOpenLibrary: () -> Unit = {},
    onOpenBookById: (String) -> Unit = { onOpenLibrary() },
    onOpenSettings: () -> Unit,
    onOpenReminderCenter: () -> Unit = {},
    openSearchSignal: Int = 0,
    openKhatmaSignal: Int = 0,
    dashboardViewModel: DashboardViewModel = viewModel(),
    radioViewModel: RadioViewModel = viewModel(),
    companionViewModel: CompanionViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by dashboardViewModel.uiState.collectAsStateWithLifecycle()
    val companionState by companionViewModel.uiState.collectAsStateWithLifecycle()
    val isRadioPlaying by radioViewModel.isPlaying.collectAsStateWithLifecycle()
    val currentStation by radioViewModel.currentStation.collectAsStateWithLifecycle()
    var showWidgetsSheet by rememberSaveable { mutableStateOf(false) }
    var showSearchSheet by rememberSaveable { mutableStateOf(false) }
    var showKhatmaSheet by rememberSaveable { mutableStateOf(false) }
    var lastHandledSearchSignal by rememberSaveable { mutableIntStateOf(0) }
    var lastHandledKhatmaSignal by rememberSaveable { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    LaunchedEffect(openSearchSignal) {
        if (openSearchSignal > 0 && openSearchSignal != lastHandledSearchSignal) {
            lastHandledSearchSignal = openSearchSignal
            showSearchSheet = true
        }
    }
    LaunchedEffect(openKhatmaSignal) {
        if (openKhatmaSignal > 0 && openKhatmaSignal != lastHandledKhatmaSignal) {
            lastHandledKhatmaSignal = openKhatmaSignal
            showKhatmaSheet = true
        }
    }

    val totalLibraryCount = remember { IslamicLibraryCatalog.books.size }
    val tafsirCount = remember { IslamicLibraryCatalog.books.count { it.category == LibraryCategory.TAFSIR } }
    val hadithCount = remember { IslamicLibraryCatalog.books.count { it.category == LibraryCategory.HADITH } }
    val fiqhCount = remember { IslamicLibraryCatalog.books.count { it.category == LibraryCategory.FIQH } }

    val heroColors = LocalSanctuaryHeroColors.current

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = SanctuarySpacing.lg, end = SanctuarySpacing.lg, bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SanctuarySpacing.md)
    ) {
        // 1. Minimalist Editorial Top Sanctuary Header
        item(key = "header") {
            Row(
                modifier = Modifier
                    .widthIn(max = 660.dp)
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "هـدايـة",
                                fontFamily = AmiriFont,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary)
                            )
                        }
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onOpenSettings)
                                .testTag("dashboard_city_chip")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = "المدينة",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        uiState.cityName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .size(48.dp)
                            .luxurySpecularBorder(cornerRadius = 24.dp)
                            .clip(CircleShape)
                            .clickable { showSearchSheet = true }
                            .testTag("dashboard_search_orb")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "البحث الشامل",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (isRadioPlaying) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .size(48.dp)
                            .luxurySpecularBorder(cornerRadius = 24.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onNavigateToRadio)
                            .testTag("dashboard_radio_orb")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isRadioPlaying) Icons.Default.GraphicEq else Icons.Default.Radio,
                                contentDescription = "إذاعة القرآن المباشرة",
                                tint = if (isRadioPlaying) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .size(48.dp)
                            .luxurySpecularBorder(cornerRadius = 24.dp)
                            .clip(CircleShape)
                            .clickable { showWidgetsSheet = true }
                            .testTag("dashboard_widgets_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Widgets,
                                contentDescription = "الويدجات",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .size(48.dp)
                            .luxurySpecularBorder(cornerRadius = 24.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenSettings)
                            .testTag("settings_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Tune,
                                contentDescription = "الإعدادات",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!companionState.feedbackMessage.isNullOrBlank()) {
            item(key = "companion_feedback") {
                Box(modifier = Modifier.widthIn(max = 660.dp).fillMaxWidth()) {
                    CompanionFeedbackStrip(
                        message = companionState.feedbackMessage,
                        onDismiss = { companionViewModel.clearFeedback() }
                    )
                }
            }
        }

        val activeBanner = companionState.activeBanner
        if (activeBanner != null) {
            item(key = "companion_banner") {
                Box(modifier = Modifier.widthIn(max = 660.dp).fillMaxWidth()) {
                    PrayerCompanionBanner(
                        event = activeBanner,
                        onConfirm = { companionViewModel.confirmBannerPrayer(activeBanner) },
                        onSnooze = { mins -> companionViewModel.snoozeBannerPrayer(activeBanner, mins) },
                        onSkip = { companionViewModel.skipBannerPrayer(activeBanner) },
                        onOpenSchedule = onOpenAdhan,
                        onDismiss = { companionViewModel.dismissBanner(activeBanner) }
                    )
                }
            }
        }

        // 2. Signature Celestial Timepiece & Prayer Sanctuary Card
        item(key = "hero_timepiece") {
            Box(
                modifier = Modifier
                    .widthIn(max = 660.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(SanctuaryRadius.hero))
                    .luxurySpecularBorder(cornerRadius = SanctuaryRadius.hero, emphasis = 1.25f)
            ) {
                SanctuaryAsyncDrawableImage(
                    resId = R.drawable.img_sanctuary_vault_1796352532746,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    heroColors.backdropTop,
                                    heroColors.backdropMid,
                                    heroColors.backdropBottom
                                )
                            )
                        )
                        .islamicGeometricWatermark(
                            accentColor = heroColors.goldAccent,
                            lineAlpha = 0.09f
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SanctuarySpacing.lg)
                ) {
                    // Date & quiet Adhan status pill (single primary CTA sits in footer)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                uiState.hijriDate,
                                style = MaterialTheme.typography.titleMedium,
                                color = heroColors.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${uiState.gregorianDate}  •  ${uiState.greeting}",
                                style = MaterialTheme.typography.bodySmall,
                                color = heroColors.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(SanctuarySpacing.xs))
                        Surface(
                            shape = RoundedCornerShape(SanctuaryRadius.md),
                            color = heroColors.glassSurface,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .border(0.7.dp, heroColors.glassBorder, RoundedCornerShape(SanctuaryRadius.md))
                                .clip(RoundedCornerShape(SanctuaryRadius.md))
                                .clickable(onClick = onOpenAdhan)
                                .testTag("dashboard_adhan_bell_btn")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = SanctuarySpacing.sm, vertical = SanctuarySpacing.xs)
                            ) {
                                Icon(
                                    if (uiState.notificationsEnabled) Icons.Default.NotificationsActive
                                    else Icons.Default.NotificationsNone,
                                    contentDescription = "حالة تنبيهات الأذان",
                                    tint = if (uiState.notificationsEnabled) heroColors.goldAccent
                                    else heroColors.inkMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (uiState.notificationsEnabled) "الأذان مفعّل" else "الأذان صامت",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = heroColors.inkPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    DashboardHeroClockSection(
                        clockStateFlow = dashboardViewModel.clockState,
                        nextPrayerName = uiState.nextPrayerName,
                        nextPrayerTime = uiState.nextPrayerTime,
                        preAdhanMinutes = uiState.preAdhanMinutes,
                        heroColors = heroColors,
                        onOpenAdhan = onOpenAdhan
                    )

                    Spacer(modifier = Modifier.height(SanctuarySpacing.md))

                    // Unified 6-Slot Prayer Check Matrix inside Glass Dock
                    val row1 = uiState.prayers.take(3)
                    val row2 = uiState.prayers.drop(3).take(3)
                    Column(verticalArrangement = Arrangement.spacedBy(SanctuarySpacing.xs)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(SanctuarySpacing.xs)
                        ) {
                            row1.forEach { prayer ->
                                SanctuaryPrayerCell(
                                    prayer = prayer,
                                    heroColors = heroColors,
                                    onToggle = { if (prayer.isTrackable) dashboardViewModel.togglePrayerDone(prayer.key) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(SanctuarySpacing.xs)
                        ) {
                            row2.forEach { prayer ->
                                SanctuaryPrayerCell(
                                    prayer = prayer,
                                    heroColors = heroColors,
                                    onToggle = { if (prayer.isTrackable) dashboardViewModel.togglePrayerDone(prayer.key) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = heroColors.glassBorder)
                    Spacer(modifier = Modifier.height(SanctuarySpacing.sm))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "انتظام الأسبوع (${uiState.completedPrayersCount}/5 اليوم)",
                                style = MaterialTheme.typography.labelSmall,
                                color = heroColors.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                uiState.weeklySalahDays.forEach { day ->
                                    WeeklyDayDot(day = day, heroColors = heroColors)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(SanctuarySpacing.xs))
                        Surface(
                            shape = RoundedCornerShape(SanctuaryRadius.sm),
                            color = heroColors.goldAccent,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(SanctuaryRadius.sm))
                                .clickable(onClick = onOpenAdhan)
                                .testTag("open_adhan_studio_btn")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    Icons.Default.Campaign,
                                    contentDescription = null,
                                    tint = heroColors.onGoldAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "استوديو الأذان",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = heroColors.onGoldAccent,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2b. Daily & Weekly Prayer Companion Summary Card + Reminder Center Entry
        item(key = "companion_summary") {
            Box(modifier = Modifier.widthIn(max = 660.dp).fillMaxWidth()) {
                DailyWeeklyPrayerSummaryCard(
                    todaySummary = companionState.todaySummary,
                    weeklySummary = companionState.weeklySummary,
                    onOpenReminderCenter = onOpenReminderCenter
                )
            }
        }

        // 3. Flagship Editorial Library Sanctuary Hero Card
        item(key = "library_hero") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .widthIn(max = 660.dp)
                    .fillMaxWidth()
                    .luxurySpecularBorder(cornerRadius = 18.dp, emphasis = 1.15f)
                    .clickable(onClick = onOpenLibrary)
                    .testTag("dashboard_library_card")
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    SanctuaryAsyncDrawableImage(
                        resId = R.drawable.img_library_sanctuary_1796352533306,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        heroColors.libraryTop,
                                        heroColors.libraryMid,
                                        heroColors.libraryEnd
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(SanctuarySpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(SanctuarySpacing.sm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = heroColors.goldAccent.copy(alpha = 0.22f),
                                modifier = Modifier.border(
                                    0.7.dp,
                                    heroColors.goldAccent.copy(alpha = 0.55f),
                                    RoundedCornerShape(12.dp)
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = heroColors.goldAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        "$totalLibraryCount كتابًا موثقًا",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = heroColors.inkPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(SanctuaryRadius.sm),
                                color = heroColors.emeraldGlow,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(SanctuaryRadius.sm))
                                    .clickable(onClick = onOpenLibrary)
                                    .testTag("open_library_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        "دخول المكتبة",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = heroColors.onEmeraldGlow,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = heroColors.onEmeraldGlow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Column {
                            Text(
                                "الخزانة الإسلامية الكبرى",
                                fontFamily = AmiriFont,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = heroColors.inkPrimary
                            )
                            Text(
                                "أمهات التفسير والحديث والفقه المقارن والمذاهب الأربعة للقراءة والتحميل الفوري",
                                style = MaterialTheme.typography.bodySmall,
                                color = heroColors.inkSecondary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(SanctuarySpacing.xs)
                        ) {
                            LibraryHeroPillarPill("التفسير", tafsirCount, heroColors, Modifier.weight(1f))
                            LibraryHeroPillarPill("الحديث", hadithCount, heroColors, Modifier.weight(1f))
                            LibraryHeroPillarPill("الفقه", fiqhCount, heroColors, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 4. Asymmetric Editorial Bento Pair (Mushaf & Muallim + Azkar & Tools)
        item(key = "bento_pair") {
            Row(
                modifier = Modifier.widthIn(max = 660.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Featured Mushaf & Muallim Folio Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .weight(1.12f)
                        .luxurySpecularBorder(cornerRadius = 18.dp)
                        .clickable(onClick = onOpenLastMushaf)
                        .testTag("continue_reading_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .islamicGeometricWatermark(
                                accentColor = MaterialTheme.colorScheme.primary,
                                lineAlpha = 0.05f
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                "ص ${uiState.lastMushafPage}/٦٠٤",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            "المصحف الشريف",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "سورة ${uiState.lastMushafSurahName}",
                            fontFamily = AmiriFont,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (uiState.lastMushafPage / 604f).coerceIn(0.01f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showKhatmaSheet = true }
                                .testTag("dashboard_khatma_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "ختمة ${uiState.khatma.targetDays}ي • ج ${uiState.khatma.currentJuz}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    "${uiState.khatma.pagesReadToday}/${uiState.khatma.dailyPagesTarget} ص",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        FilledTonalButton(
                            onClick = onOpenMuallim,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("quick_action_المصحف المعلم")
                        ) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("المصحف المعلم", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Right Column (Flat Outlined Azkar Summary + Clean Utility Tiles)
                Column(
                    modifier = Modifier.weight(0.95f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onNavigateToAzkar)
                            .testTag("daily_azkar_summary_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "الأذكار والتسبيح",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    "${(uiState.azkarProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "${uiState.tasbihToday} تسبيحة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            AzkarMiniRing(
                                progress = uiState.azkarProgress,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                ringColor = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CompactBentoShortcut(
                            title = "القبلة",
                            icon = Icons.Default.Explore,
                            accentColor = MaterialTheme.colorScheme.tertiary,
                            onClick = onNavigateToQibla,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_القبلة")
                        )
                        CompactBentoShortcut(
                            title = "أسماء الله",
                            icon = Icons.Default.AutoAwesome,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            onClick = { onOpenTools(ToolsSection.NAMES_OF_ALLAH) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_أسماء الله والزكاة")
                        )
                    }
                }
            }
        }

        // 5. Flat Divided Live Quran Radio Broadcast Row
        item(key = "radio_console") {
            Column(
                modifier = Modifier
                    .widthIn(max = 660.dp)
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToRadio)
                    .testTag("quick_action_الراديو")
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isRadioPlaying) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (isRadioPlaying) Icons.Default.GraphicEq else Icons.Default.Radio,
                                    contentDescription = "إذاعة القرآن",
                                    tint = if (isRadioPlaying) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                if (isRadioPlaying) "بث مباشر قيد التشغيل" else "إذاعات القرآن الكريم المباشرة",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isRadioPlaying) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isRadioPlaying) FontWeight.Bold else FontWeight.Medium
                            )
                            Text(
                                currentStation.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    FilledTonalIconButton(
                        onClick = { radioViewModel.togglePlayPause() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dashboard_radio_toggle_btn")
                    ) {
                        Icon(
                            if (isRadioPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isRadioPlaying) "إيقاف الإذاعة" else "تشغيل الإذاعة"
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        // 6. Open Editorial Manuscript Reflection Quote (Unboxed Margin-Rule Block)
        item(key = "smart_insight") {
            Row(
                modifier = Modifier
                    .widthIn(max = 660.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.24f))
                    .height(IntrinsicSize.Min)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.secondary)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    Text(
                        uiState.smartInsight.badge,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "«${uiState.smartInsight.quote}»",
                        fontFamily = AmiriFont,
                        fontSize = 21.sp,
                        lineHeight = 36.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            uiState.smartInsight.source,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val shareText = "«${uiState.smartInsight.quote}»\n— ${uiState.smartInsight.source}\nعبر تطبيق هداية"
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "مشاركة إشراقة اليوم"))
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("share_insight_btn")
                        ) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = "مشاركة",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        TextButton(
                            onClick = {
                                if (uiState.smartInsight.targetTab == "quran") onOpenLastMushaf()
                                else onNavigateToAzkar()
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("smart_insight_cta")
                        ) {
                            Text(
                                uiState.smartInsight.actionLabel,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showWidgetsSheet) {
        HomeWidgetsBottomSheet(onDismiss = { showWidgetsSheet = false })
    }

    if (showSearchSheet) {
        UnifiedSearchSheet(
            query = uiState.unifiedSearchQuery,
            scope = uiState.unifiedSearchScope,
            results = uiState.unifiedSearchResults,
            isSearchingOnline = uiState.isSearchingOnline,
            onQueryChange = { dashboardViewModel.updateUnifiedSearch(query = it) },
            onScopeChange = { dashboardViewModel.updateUnifiedSearch(scope = it) },
            onSelectTarget = { target ->
                showSearchSheet = false
                when (target) {
                    is UnifiedSearchTarget.OpenSurahPage -> onOpenMushafPage(target.startPage)
                    is UnifiedSearchTarget.OpenBook -> onOpenBookById(target.bookId)
                    is UnifiedSearchTarget.OpenAzkarCategory -> onNavigateToAzkarCategory(target.categoryId)
                    is UnifiedSearchTarget.OpenNameOfAllah -> onOpenTools(ToolsSection.NAMES_OF_ALLAH)
                    is UnifiedSearchTarget.OpenUtility -> when (target.routeKey) {
                        "qibla" -> onNavigateToQibla()
                        "adhan" -> onOpenAdhan()
                        "radio" -> onNavigateToRadio()
                        "khatma" -> showKhatmaSheet = true
                        "zakat" -> onOpenTools(ToolsSection.ZAKAT_CALCULATOR)
                        "hijri" -> onOpenTools(ToolsSection.HIJRI_CALENDAR)
                    }
                }
            },
            onDismiss = { showSearchSheet = false }
        )
    }

    if (showKhatmaSheet) {
        KhatmaPlannerSheet(
            khatma = uiState.khatma,
            weeklySalahDays = uiState.weeklySalahDays,
            onSelectTargetDays = { days -> dashboardViewModel.setKhatmaPlan(active = true, targetDays = days) },
            onOpenMushafNow = onOpenLastMushaf,
            onDismiss = { showKhatmaSheet = false }
        )
    }
}

@Composable
private fun DashboardHeroClockSection(
    clockStateFlow: StateFlow<DashboardClockState>,
    nextPrayerName: String,
    nextPrayerTime: String,
    preAdhanMinutes: Int,
    heroColors: SanctuaryHeroColors,
    onOpenAdhan: () -> Unit
) {
    val clockState by clockStateFlow.collectAsStateWithLifecycle()

    val elapsedPercent = (clockState.windowProgressFraction * 100f).toInt().coerceIn(0, 100)

    // Signature Astrolabe Horizon Timepiece
    CelestialPrayerArc(
        progress = clockState.windowProgressFraction,
        trackColor = heroColors.inkPrimary,
        activeBrushColor = heroColors.goldAccent,
        orbColor = heroColors.emeraldGlow
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "انقضى $elapsedPercent% من الوقت",
            style = MaterialTheme.typography.labelSmall,
            color = heroColors.inkMuted
        )
        Text(
            "الأذان: $nextPrayerTime",
            style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr),
            color = heroColors.inkMuted
        )
    }

    Spacer(modifier = Modifier.height(6.dp))

    // Next Prayer Countdown Focal Point
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column {
            Text(
                "الصلاة القادمة",
                style = MaterialTheme.typography.labelSmall,
                color = heroColors.goldAccent,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                nextPrayerName,
                fontFamily = AmiriFont,
                fontSize = 32.sp,
                lineHeight = 44.sp,
                fontWeight = FontWeight.Bold,
                color = heroColors.inkPrimary
            )
            Text(
                "موعد الأذان: $nextPrayerTime",
                style = MaterialTheme.typography.bodySmall,
                color = heroColors.inkMuted
            )
        }

        Surface(
            shape = RoundedCornerShape(SanctuaryRadius.sm),
            color = heroColors.glassSurface,
            modifier = Modifier.border(
                0.8.dp,
                heroColors.goldAccent.copy(alpha = 0.45f),
                RoundedCornerShape(SanctuaryRadius.sm)
            )
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = SanctuarySpacing.md, vertical = 10.dp)
            ) {
                Text(
                    "متبقي",
                    style = MaterialTheme.typography.labelSmall,
                    color = heroColors.inkMuted
                )
                Text(
                    clockState.countdownText,
                    style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Ltr),
                    color = heroColors.emeraldGlow,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (clockState.isApproachingPrayer) {
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(SanctuaryRadius.sm),
            color = heroColors.goldAccent.copy(alpha = 0.22f),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .border(0.8.dp, heroColors.goldAccent.copy(alpha = 0.55f), RoundedCornerShape(SanctuaryRadius.sm))
                .clip(RoundedCornerShape(SanctuaryRadius.sm))
                .clickable(onClick = onOpenAdhan)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = SanctuarySpacing.sm, vertical = 10.dp)
            ) {
                Icon(
                    Icons.Default.Campaign,
                    contentDescription = null,
                    tint = heroColors.goldAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(SanctuarySpacing.xs))
                Text(
                    "اقتربت صلاة $nextPrayerName (قبل $preAdhanMinutes د)",
                    style = MaterialTheme.typography.labelMedium,
                    color = heroColors.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (clockState.iqamaCountdownText != null && clockState.activeIqamaPrayerName != null) {
        Spacer(modifier = Modifier.height(SanctuarySpacing.xs))
        Surface(
            shape = RoundedCornerShape(SanctuaryRadius.sm),
            color = heroColors.emeraldGlow.copy(alpha = 0.16f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = SanctuarySpacing.sm, vertical = 7.dp)
            ) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = heroColors.emeraldGlow, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    "متبقي على إقامة ${clockState.activeIqamaPrayerName}: ${clockState.iqamaCountdownText}",
                    style = MaterialTheme.typography.labelMedium,
                    color = heroColors.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SanctuaryPrayerCell(
    prayer: PrayerRowItem,
    heroColors: SanctuaryHeroColors,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val motionMs = sanctuaryMotionMillis(180)
    val bgColor by animateColorAsState(
        targetValue = when {
            prayer.isNext -> heroColors.emeraldGlow.copy(alpha = 0.22f)
            prayer.isDone -> heroColors.goldAccent.copy(alpha = 0.18f)
            else -> heroColors.glassSurface.copy(alpha = 0.08f)
        },
        animationSpec = tween(motionMs),
        label = "prayerCellBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            prayer.isNext -> heroColors.emeraldGlow.copy(alpha = 0.72f)
            prayer.isDone -> heroColors.goldAccent.copy(alpha = 0.48f)
            else -> heroColors.glassBorder
        },
        animationSpec = tween(motionMs),
        label = "prayerCellBorder"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(SanctuaryRadius.sm))
            .background(bgColor)
            .border(0.8.dp, borderColor, RoundedCornerShape(SanctuaryRadius.sm))
            .clickable(enabled = prayer.isTrackable, onClick = onToggle)
            .padding(vertical = 9.dp, horizontal = 6.dp)
            .testTag("prayer_check_${prayer.key}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                prayer.nameAr,
                style = MaterialTheme.typography.labelSmall,
                color = if (prayer.isNext) heroColors.emeraldGlow else heroColors.inkSecondary,
                fontWeight = if (prayer.isNext) FontWeight.Bold else FontWeight.Medium
            )
            if (prayer.isTrackable) {
                Spacer(modifier = Modifier.width(3.dp))
                Icon(
                    if (prayer.isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = if (prayer.isDone) "تمت الصلاة" else "لم تسجل بعد",
                    tint = if (prayer.isDone) heroColors.goldAccent else heroColors.inkSecondary.copy(alpha = 0.72f),
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            prayer.timeFormatted,
            style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Ltr),
            fontWeight = FontWeight.Bold,
            color = heroColors.inkPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun WeeklyDayDot(
    day: DaySalahSummary,
    heroColors: SanctuaryHeroColors
) {
    val bg = when {
        day.completedCount >= 5 -> heroColors.emeraldGlow
        day.completedCount > 0 -> heroColors.goldAccent
        else -> heroColors.glassSurface
    }
    val fg = if (day.completedCount > 0) heroColors.onEmeraldGlow else heroColors.inkMuted

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(bg)
            .then(
                if (day.isToday) Modifier.border(1.2.dp, heroColors.goldAccent, CircleShape)
                else Modifier
            )
    ) {
        Text(
            day.shortDayName,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}

@Composable
private fun LibraryHeroPillarPill(
    title: String,
    count: Int,
    heroColors: SanctuaryHeroColors,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = heroColors.glassSurface,
        modifier = modifier.border(0.6.dp, heroColors.glassBorder, RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = SanctuarySpacing.xs, vertical = 7.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title,
                style = MaterialTheme.typography.labelSmall,
                color = heroColors.inkPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.width(SanctuarySpacing.xxs))
            Text(
                "$count",
                style = MaterialTheme.typography.labelSmall,
                color = heroColors.goldAccent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AzkarMiniRing(
    progress: Float,
    trackColor: Color,
    ringColor: Color
) {
    Canvas(modifier = Modifier.size(44.dp)) {
        val stroke = 4.dp.toPx()
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = stroke)
        )
        drawArc(
            color = ringColor,
            startAngle = -90f,
            sweepAngle = 360f * progress.coerceIn(0.03f, 1f),
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun CompactBentoShortcut(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 84.dp)
                .padding(vertical = 12.dp, horizontal = 8.dp)
        ) {
            Icon(
                icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
