package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.RadioStation
import com.example.ui.components.SanctuaryHairlineDivider
import com.example.ui.components.SanctuaryOrbButton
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
import com.example.ui.theme.AmiriFont
import com.example.viewmodel.RadioViewModel
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadioScreen(
    onNavigateBack: (() -> Unit)? = null,
    radioViewModel: RadioViewModel = viewModel()
) {
    if (onNavigateBack != null) {
        BackHandler(onBack = onNavigateBack)
    }

    val isPlaying by radioViewModel.isPlaying.collectAsStateWithLifecycle()
    val isLoading by radioViewModel.isLoading.collectAsStateWithLifecycle()
    val errorMessage by radioViewModel.errorMessage.collectAsStateWithLifecycle()
    val stations by radioViewModel.filteredStations.collectAsStateWithLifecycle()
    val allStations by radioViewModel.stations.collectAsStateWithLifecycle()
    val currentStation by radioViewModel.currentStation.collectAsStateWithLifecycle()
    val sleepTimerSeconds by radioViewModel.sleepTimerSeconds.collectAsStateWithLifecycle()
    val searchQuery by radioViewModel.searchQuery.collectAsStateWithLifecycle()
    val isSyncing by radioViewModel.isSyncingStations.collectAsStateWithLifecycle()
    val syncNotice by radioViewModel.syncNotice.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        radioViewModel.openRadioScreen()
    }

    var showTimerSheet by rememberSaveable { mutableStateOf(false) }
    var showFavoritesOnly by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current

    val displayedStations = remember(stations, showFavoritesOnly) {
        if (showFavoritesOnly) stations.filter { it.isFavorite } else stations
    }

    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val surface = MaterialTheme.colorScheme.surface

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(sanctuaryCanvasBackdrop())
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWideLandscape = maxWidth >= 600.dp
        val isShortLandscape = maxHeight < 520.dp

        if (isWideLandscape) {
            Column(
                modifier = Modifier
                    .widthIn(max = 1080.dp)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = if (isShortLandscape) 8.dp else 14.dp)
            ) {
                SanctuaryScreenHeader(
                    title = "إذاعات القرآن المباشرة",
                    subtitle = "${allStations.size} إذاعة متاحة عبر البث الحي",
                    onBackClick = onNavigateBack,
                    backTestTag = "radio_back_btn"
                ) {
                    SanctuaryOrbButton(
                        icon = Icons.Default.Sync,
                        contentDescription = "تحديث الإذاعات",
                        onClick = { radioViewModel.syncStationsFromApi(userInitiated = true) },
                        isLoading = isSyncing,
                        testTag = "radio_sync_btn"
                    )
                    SanctuaryOrbButton(
                        icon = if (currentStation.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "تفضيل المحطة",
                        tint = if (currentStation.isFavorite) gold else MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = { radioViewModel.toggleFavorite(currentStation) },
                        testTag = "radio_fav_btn"
                    )
                }

                Spacer(modifier = Modifier.height(if (isShortLandscape) 8.dp else 14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.45f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        RadioAcousticStageCard(
                            currentStation = currentStation,
                            allStations = allStations,
                            isPlaying = isPlaying,
                            isLoading = isLoading,
                            errorMessage = errorMessage,
                            sleepTimerSeconds = sleepTimerSeconds,
                            primary = primary,
                            gold = gold,
                            surface = surface,
                            compactHeight = isShortLandscape,
                            onRetry = { radioViewModel.retryCurrentStation() },
                            onSelectAlt = { radioViewModel.selectStation(it) },
                            onTogglePlayPause = { radioViewModel.togglePlayPause() },
                            onOpenTimer = { showTimerSheet = true },
                            onShare = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "أستمع الآن إلى ${currentStation.name} عبر تطبيق هداية")
                                }
                                context.startActivity(Intent.createChooser(intent, "مشاركة الإذاعة"))
                            }
                        )
                        if (syncNotice != null) {
                            Text(
                                syncNotice!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = gold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(0.55f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SanctuarySectionTitle(title = "دليل الإذاعات المباركة")

                                SanctuarySegmentedBar(
                                    items = listOf(
                                        SanctuarySegmentItem(false, "جميع الإذاعات (${stations.size})", Icons.Default.Radio),
                                        SanctuarySegmentItem(true, "المفضلة", Icons.Default.Favorite)
                                    ),
                                    selected = showFavoritesOnly,
                                    onSelect = { showFavoritesOnly = it }
                                )

                                SanctuarySearchField(
                                    value = searchQuery,
                                    onValueChange = { radioViewModel.updateSearchQuery(it) },
                                    placeholder = "ابحث عن إذاعة القاهرة أو قارئ...",
                                    testTag = "radio_search_input"
                                )
                            }
                        }

                        itemsIndexed(displayedStations, key = { _, station -> station.id }) { index, station ->
                            val isSelected = station.id == currentStation.id
                            Column(modifier = Modifier.fillMaxWidth()) {
                                StationItemCard(
                                    station = station,
                                    isSelected = isSelected,
                                    isPlaying = isPlaying && isSelected,
                                    onClick = { radioViewModel.selectStation(station) },
                                    onToggleFavorite = { radioViewModel.toggleFavorite(station) }
                                )
                                if (index < displayedStations.lastIndex) {
                                    SanctuaryHairlineDivider(insetStart = 68.dp)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 660.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    SanctuaryScreenHeader(
                        title = "إذاعات القرآن المباشرة",
                        subtitle = "${allStations.size} إذاعة متاحة عبر البث الحي",
                        onBackClick = onNavigateBack,
                        backTestTag = "radio_back_btn"
                    ) {
                        SanctuaryOrbButton(
                            icon = Icons.Default.Sync,
                            contentDescription = "تحديث الإذاعات",
                            onClick = { radioViewModel.syncStationsFromApi(userInitiated = true) },
                            isLoading = isSyncing,
                            testTag = "radio_sync_btn"
                        )
                        SanctuaryOrbButton(
                            icon = if (currentStation.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "تفضيل المحطة",
                            tint = if (currentStation.isFavorite) gold else MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { radioViewModel.toggleFavorite(currentStation) },
                            testTag = "radio_fav_btn"
                        )
                    }
                }

                item {
                    RadioAcousticStageCard(
                        currentStation = currentStation,
                        allStations = allStations,
                        isPlaying = isPlaying,
                        isLoading = isLoading,
                        errorMessage = errorMessage,
                        sleepTimerSeconds = sleepTimerSeconds,
                        primary = primary,
                        gold = gold,
                        surface = surface,
                        compactHeight = false,
                        onRetry = { radioViewModel.retryCurrentStation() },
                        onSelectAlt = { radioViewModel.selectStation(it) },
                        onTogglePlayPause = { radioViewModel.togglePlayPause() },
                        onOpenTimer = { showTimerSheet = true },
                        onShare = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "أستمع الآن إلى ${currentStation.name} عبر تطبيق هداية")
                            }
                            context.startActivity(Intent.createChooser(intent, "مشاركة الإذاعة"))
                        }
                    )
                }

                if (syncNotice != null) {
                    item {
                        Text(
                            syncNotice!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = gold,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SanctuarySectionTitle(title = "دليل الإذاعات المباركة")

                        SanctuarySegmentedBar(
                            items = listOf(
                                SanctuarySegmentItem(false, "جميع الإذاعات (${stations.size})", Icons.Default.Radio),
                                SanctuarySegmentItem(true, "المفضلة", Icons.Default.Favorite)
                            ),
                            selected = showFavoritesOnly,
                            onSelect = { showFavoritesOnly = it }
                        )

                        SanctuarySearchField(
                            value = searchQuery,
                            onValueChange = { radioViewModel.updateSearchQuery(it) },
                            placeholder = "ابحث عن إذاعة القاهرة أو قارئ...",
                            testTag = "radio_search_input"
                        )
                    }
                }

                itemsIndexed(displayedStations, key = { _, station -> station.id }) { index, station ->
                    val isSelected = station.id == currentStation.id
                    Column(modifier = Modifier.fillMaxWidth()) {
                        StationItemCard(
                            station = station,
                            isSelected = isSelected,
                            isPlaying = isPlaying && isSelected,
                            onClick = { radioViewModel.selectStation(station) },
                            onToggleFavorite = { radioViewModel.toggleFavorite(station) }
                        )
                        if (index < displayedStations.lastIndex) {
                            SanctuaryHairlineDivider(insetStart = 68.dp)
                        }
                    }
                }
            }
        }
    }

    if (showTimerSheet) {
        ModalBottomSheet(onDismissRequest = { showTimerSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Text(
                    "مؤقت إيقاف البث تلقائيًا",
                    fontFamily = AmiriFont,
                    fontSize = 22.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(14.dp))
                listOf(15, 30, 45, 60).forEach { mins ->
                    ListItem(
                        headlineContent = { Text("بعد $mins دقيقة") },
                        leadingContent = { Icon(Icons.Default.Bedtime, contentDescription = null, tint = primary) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable {
                                radioViewModel.setSleepTimer(mins)
                                showTimerSheet = false
                            }
                    )
                }
                if (sleepTimerSeconds != null) {
                    ListItem(
                        headlineContent = { Text("إلغاء المؤقت", color = MaterialTheme.colorScheme.error) },
                        leadingContent = { Icon(Icons.Default.Cancel, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable {
                                radioViewModel.setSleepTimer(null)
                                showTimerSheet = false
                            }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun RadioAcousticStageCard(
    currentStation: RadioStation,
    allStations: List<RadioStation>,
    isPlaying: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    sleepTimerSeconds: Int?,
    primary: Color,
    gold: Color,
    surface: Color,
    compactHeight: Boolean,
    onRetry: () -> Unit,
    onSelectAlt: (RadioStation) -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenTimer: () -> Unit,
    onShare: () -> Unit
) {
    SanctuarySurfaceCard(
        cornerRadius = 28.dp,
        emphasis = if (isPlaying) 1.35f else 1f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .islamicGeometricWatermark(
                    accentColor = if (isPlaying) primary else gold,
                    lineAlpha = 0.06f
                )
                .padding(horizontal = 20.dp, vertical = if (compactHeight) 14.dp else 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            RadioStageOrbVisual(
                isPlaying = isPlaying,
                primary = primary,
                gold = gold,
                surface = surface,
                primaryContainer = MaterialTheme.colorScheme.primaryContainer,
                onPrimary = MaterialTheme.colorScheme.onPrimary,
                outerDiameter = if (compactHeight) 136.dp else 204.dp,
                innerDiameter = if (compactHeight) 114.dp else 168.dp
            )

            Spacer(modifier = Modifier.height(if (compactHeight) 10.dp else 14.dp))

            Text(
                currentStation.name,
                fontFamily = AmiriFont,
                fontSize = if (compactHeight) 21.sp else 25.sp,
                lineHeight = if (compactHeight) 32.sp else 38.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = primary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = when {
                        isLoading -> "جاري الاتصال بالبث المباشر..."
                        errorMessage != null -> errorMessage
                        sleepTimerSeconds != null -> {
                            val m = sleepTimerSeconds / 60
                            val s = sleepTimerSeconds % 60
                            String.format(Locale.US, "مؤقت النوم: %02d:%02d", m, s)
                        }
                        else -> currentStation.subtitle
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = when {
                        errorMessage != null -> MaterialTheme.colorScheme.error
                        sleepTimerSeconds != null -> gold
                        isLoading -> primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onRetry) {
                        Text("إعادة المحاولة")
                    }
                    val alt = allStations.firstOrNull { it.id != currentStation.id }
                    if (alt != null) {
                        OutlinedButton(onClick = { onSelectAlt(alt) }) {
                            Text("محطة بديلة")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (compactHeight) 12.dp else 18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SanctuaryOrbButton(
                    icon = Icons.Default.Timer,
                    contentDescription = "مؤقت النوم",
                    tint = if (sleepTimerSeconds != null) gold else MaterialTheme.colorScheme.onSurfaceVariant,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    onClick = onOpenTimer,
                    testTag = "radio_timer_btn"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (compactHeight) 58.dp else 68.dp)
                        .clip(CircleShape)
                        .luxurySpecularBorder(cornerRadius = 34.dp, emphasis = 1.4f)
                        .background(gold)
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("play_pause_btn")
                ) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "إيقاف" else "تشغيل",
                        modifier = Modifier.size(if (compactHeight) 30.dp else 34.dp),
                        tint = MaterialTheme.colorScheme.onSecondary
                    )
                }

                SanctuaryOrbButton(
                    icon = Icons.Default.Share,
                    contentDescription = "مشاركة",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    onClick = onShare,
                    testTag = "radio_share_btn"
                )
            }
        }
    }
}

@Composable
private fun RadioStageOrbVisual(
    isPlaying: Boolean,
    primary: Color,
    gold: Color,
    surface: Color,
    primaryContainer: Color,
    onPrimary: Color,
    outerDiameter: androidx.compose.ui.unit.Dp = 204.dp,
    innerDiameter: androidx.compose.ui.unit.Dp = 168.dp
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val pulseState: State<Float>? = if (isPlaying && !reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "radioPulse")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "pulseAnim"
        )
    } else {
        null
    }

    Box(
        modifier = Modifier.size(outerDiameter),
        contentAlignment = Alignment.Center
    ) {
        if (pulseState != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = pulseState.value
                val r = size.minDimension / 2f - 4.dp.toPx() + (16.dp.toPx() * p)
                drawCircle(
                    color = primary.copy(alpha = (0.18f * (1f - p)).coerceIn(0f, 1f)),
                    radius = r
                )
            }
        }

        Box(
            modifier = Modifier
                .size(innerDiameter)
                .clip(CircleShape)
                .luxurySpecularBorder(cornerRadius = innerDiameter / 2f, emphasis = if (isPlaying) 1.5f else 1f)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            surface,
                            primaryContainer.copy(alpha = 0.68f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                drawCircle(
                    color = gold.copy(alpha = 0.25f),
                    radius = radius - 14.dp.toPx(),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawCircle(
                    color = primary.copy(alpha = 0.14f),
                    radius = radius - 26.dp.toPx(),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            if (isPlaying) {
                val barBrush = remember(gold, primary) {
                    Brush.verticalGradient(colors = listOf(gold, primary))
                }
                Canvas(modifier = Modifier.size(width = 55.dp, height = 48.dp)) {
                    val factors = floatArrayOf(0.45f, 0.92f, 0.62f, 1.0f, 0.55f, 0.78f)
                    val barW = 5.dp.toPx()
                    val gap = 5.dp.toPx()
                    val radiusPx = 3.dp.toPx()
                    val p = pulseState?.value
                    for (idx in factors.indices) {
                        val barRatio = if (p != null) {
                            val phase = (p + idx * 0.16f) % 1f
                            0.28f + 0.72f * abs(sin(phase * PI)).toFloat() * factors[idx]
                        } else {
                            0.38f + 0.48f * factors[idx]
                        }
                        val h = size.height * barRatio
                        val left = idx * (barW + gap)
                        drawRoundRect(
                            brush = barBrush,
                            topLeft = Offset(left, size.height - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(radiusPx, radiusPx)
                        )
                    }
                }
            } else {
                Icon(
                    Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = primary
                )
            }
        }

        if (isPlaying) {
            Surface(
                color = primary,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-10).dp, y = 10.dp)
                    .luxurySpecularBorder(cornerRadius = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(gold, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "مباشر",
                        color = onPrimary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun StationItemCard(
    station: RadioStation,
    isSelected: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f) else Color.Transparent,
        border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("radio_station_${station.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                ) {
                    Icon(
                        if (isPlaying) Icons.Default.GraphicEq else Icons.Default.Radio,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            station.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (station.id == 1) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    "مصر",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        station.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    if (station.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "مفضلة",
                    tint = if (station.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
