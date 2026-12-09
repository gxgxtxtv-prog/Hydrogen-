package com.example.ui

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.AdhanCatalog
import com.example.domain.PrayerAlertMode
import com.example.domain.PrayerCalculator
import com.example.ui.components.SanctuarySectionTitle
import com.example.ui.components.SanctuarySurfaceCard
import com.example.ui.components.islamicGeometricWatermark
import com.example.ui.components.luxurySpecularBorder
import com.example.ui.theme.AmiriFont
import com.example.viewmodel.AdhanClockState
import com.example.viewmodel.AdhanPrayerCardItem
import com.example.viewmodel.AdhanUiState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.math.pow

@Composable
internal fun AdhanTodayTab(
    uiState: AdhanUiState,
    clockStateFlow: StateFlow<AdhanClockState>,
    onDetectGps: () -> Unit,
    onCycleAlertMode: (String) -> Unit,
    onOpenPrayerMuezzinPicker: (AdhanPrayerCardItem) -> Unit,
    onToggleDone: (String) -> Unit,
    onTogglePhrase: (Int) -> Unit,
    onToggleDua: () -> Unit,
    onResetResponder: () -> Unit,
    onToggleLiveTest: () -> Unit,
    onOpenStudio: () -> Unit
) {
    val context = LocalContext.current
    val activeVoice = remember(uiState.muezzinId, uiState.allMuezzins) { AdhanCatalog.findMuezzin(uiState.muezzinId) }
    val activeVoiceReady = activeVoice.isCustomImported || uiState.cachedVoiceIds.contains(activeVoice.id)
    val isApproaching by remember(clockStateFlow) {
        clockStateFlow.map { it.isApproachingPrayer }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isApproaching) {
            item(key = "approaching_banner") {
                AdhanApproachingBannerCard(
                    clockStateFlow = clockStateFlow,
                    nextPrayerName = uiState.nextPrayerName,
                    nextPrayerTime = uiState.nextPrayerTime,
                    onOpenStudio = onOpenStudio
                )
            }
        }

        // 1. Celestial Horizon Hero Card
        item {
            SanctuarySurfaceCard(cornerRadius = 28.dp, emphasis = 1.25f) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .islamicGeometricWatermark(MaterialTheme.colorScheme.secondary, lineAlpha = 0.06f)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                uiState.hijriDate,
                                fontFamily = AmiriFont,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                uiState.gregorianDate,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onOpenStudio)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    if (uiState.notificationsEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    AdhanCatalog.findMuezzin(uiState.muezzinId).nameAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    AdhanHeroArcAndClock(
                        clockStateFlow = clockStateFlow,
                        nextPrayerName = uiState.nextPrayerName,
                        nextPrayerTime = uiState.nextPrayerTime
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenStudio)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Upcoming,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (uiState.preAdhanEnabled && uiState.preAdhanMinutes > 0)
                                        "التنبيه المسبق القادم (قبل ${uiState.preAdhanMinutes} د): ${uiState.nextPreAdhanTime}"
                                    else "التنبيه المسبق لاقتراب الصلاة: معطّل",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                "تعديل",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    AdhanIqamaBanner(clockStateFlow = clockStateFlow)
                }
            }
        }

        // 1B. Quick Active Muezzin & Auto-Adhan Cockpit Card
        item {
            SanctuarySurfaceCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Icon(
                                    Icons.Default.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "المؤذن النشط: ${activeVoice.nameAr}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${activeVoice.mosqueAr} • ${if (activeVoiceReady) "جاهز أوفلاين" else "بث مباشر"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = onToggleLiveTest,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                if (uiState.playbackState.isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (uiState.playbackState.isPlaying) "إيقاف" else "سماع", fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdhanStatusBadgePill(
                            label = if (uiState.isDetectingLocation) "جاري تحديد الموقع..." else "ضبط الموقع بـ GPS",
                            active = true,
                            onClick = onDetectGps
                        )
                        AdhanStatusBadgePill(
                            label = if (uiState.notificationsEnabled) "الأذان التلقائي مفعّل" else "الأذان التلقائي متوقف",
                            active = uiState.notificationsEnabled,
                            onClick = onOpenStudio
                        )
                        AdhanStatusBadgePill(
                            label = if (uiState.canDrawOverlays) "ظهور فوق التطبيقات ✓" else "تفعيل الظهور الفوري",
                            active = uiState.canDrawOverlays,
                            onClick = onOpenStudio
                        )
                        AdhanStatusBadgePill(
                            label = if (uiState.preAdhanEnabled) "تنبيه مسبق قبل ${uiState.preAdhanMinutes} د" else "التنبيه المسبق معطّل",
                            active = uiState.preAdhanEnabled,
                            onClick = onOpenStudio
                        )
                    }
                }
            }
        }

        // 2. 6 Daily Prayer Cards
        item {
            SanctuarySectionTitle(
                title = "مواقيت اليوم والمؤذنين",
                trailing = {
                    Text(
                        "مؤذن مخصص لكل صلاة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            )
        }

        items(uiState.prayers, key = { it.key }) { item ->
            AdhanPrayerRowCard(
                item = item,
                isApproachingNow = isApproaching && item.isNext,
                onCycleAlertMode = { onCycleAlertMode(item.key) },
                onPickMuezzin = { onOpenPrayerMuezzinPicker(item) },
                onToggleDone = { onToggleDone(item.key) }
            )
        }

        // 3. Sacred Night & Day Windows
        uiState.sacredWindows?.let { windows ->
            item {
                SanctuarySurfaceCard(cornerRadius = 22.dp) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.NightsStay, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("الأوقات المباركة اليوم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SacredWindowTile(
                                title = "الإمساك",
                                time = PrayerCalculator.formatMinutes12(windows.imsakMinutes),
                                modifier = Modifier.weight(1f)
                            )
                            SacredWindowTile(
                                title = "وقت الضحى",
                                time = PrayerCalculator.formatMinutes12(windows.duhaStartMinutes),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SacredWindowTile(
                                title = "منتصف الليل الشرعي",
                                time = PrayerCalculator.formatMinutes12(windows.islamicMidnightMinutes),
                                modifier = Modifier.weight(1f)
                            )
                            SacredWindowTile(
                                title = "الثلث الأخير (التهجد)",
                                time = PrayerCalculator.formatMinutes12(windows.lastThirdStartMinutes),
                                highlight = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (windows.isFriday) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .luxurySpecularBorder(cornerRadius = 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        "جمعة مباركة • لا تنسَ قراءة سورة الكهف، وساعة الاستجابة تبدأ قُبيل المغرب (${PrayerCalculator.formatMinutes12(windows.fridayHourStartMinutes)}).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Interactive Sunnah Adhan Responder
        item {
            SanctuarySurfaceCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ترديد الأذان والدعاء المأثور", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        if (uiState.respondedPhraseIds.isNotEmpty() || uiState.isDuaCompletedToday) {
                            TextButton(onClick = onResetResponder) {
                                Text("إعادة", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Text(
                        "سُنّة المتابعة مع المؤذن جملةً بجملة ثم الصلاة على النبي ﷺ والدعاء بعده:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    AdhanCatalog.sunnahPhrases.forEach { phrase ->
                        val checked = uiState.respondedPhraseIds.contains(phrase.id)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onTogglePhrase(phrase.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "المؤذن: ${phrase.arabicPhrase}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "تقول: ${phrase.listenerResponse}",
                                        fontFamily = AmiriFont,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        phrase.note,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (uiState.isDuaCompletedToday) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .luxurySpecularBorder(cornerRadius = 18.dp, emphasis = 1.25f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onToggleDua)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "دعاء ما بعد الأذان",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "${AdhanCatalog.AFTER_ADHAN_SALAWAT}\n\n${AdhanCatalog.AFTER_ADHAN_DUA}\n\nعبر تطبيق هداية"
                                                )
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "مشاركة دعاء الأذان"))
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = "مشاركة الدعاء", modifier = Modifier.size(18.dp))
                                    }
                                    Icon(
                                        if (uiState.isDuaCompletedToday) Icons.Default.Verified else Icons.Default.CheckCircleOutline,
                                        contentDescription = "أتممت الدعاء",
                                        tint = if (uiState.isDuaCompletedToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                AdhanCatalog.AFTER_ADHAN_SALAWAT,
                                fontFamily = AmiriFont,
                                fontSize = 18.sp,
                                lineHeight = 30.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                AdhanCatalog.AFTER_ADHAN_DUA,
                                fontFamily = AmiriFont,
                                fontSize = 20.sp,
                                lineHeight = 34.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                AdhanCatalog.AFTER_ADHAN_VIRTUE,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdhanStatusBadgePill(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AdhanPrayerRowCard(
    item: AdhanPrayerCardItem,
    isApproachingNow: Boolean = false,
    onCycleAlertMode: () -> Unit,
    onPickMuezzin: () -> Unit,
    onToggleDone: () -> Unit
) {
    val modeIcon = when (item.alertMode) {
        PrayerAlertMode.FULL_ADHAN -> Icons.Default.NotificationsActive
        PrayerAlertMode.SHORT_TAKBIR -> Icons.AutoMirrored.Filled.VolumeUp
        PrayerAlertMode.SILENT -> Icons.Default.NotificationsNone
        PrayerAlertMode.OFF -> Icons.Default.NotificationsOff
    }
    val modeColor = when (item.alertMode) {
        PrayerAlertMode.FULL_ADHAN -> MaterialTheme.colorScheme.primary
        PrayerAlertMode.SHORT_TAKBIR -> MaterialTheme.colorScheme.secondary
        PrayerAlertMode.SILENT -> MaterialTheme.colorScheme.onSurfaceVariant
        PrayerAlertMode.OFF -> MaterialTheme.colorScheme.outline
    }

    val rowCorner = if (item.isNext) 16.dp else 12.dp
    Surface(
        shape = RoundedCornerShape(rowCorner),
        color = if (item.isNext) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f)
        else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        border = if (item.isNext) {
            BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        } else {
            BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("adhan_prayer_card_${item.key}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    if (item.isNext) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(38.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    if (item.isTrackable) {
                        IconButton(onClick = onToggleDone, modifier = Modifier.size(48.dp)) {
                            Icon(
                                if (item.isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = if (item.isDone) "تمت الصلاة" else "تسجيل الصلاة",
                                tint = if (item.isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        }
                    } else {
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                item.nameAr,
                                fontFamily = AmiriFont,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (item.isNext) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                            )
                            if (item.isNext) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isApproachingNow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                                ) {
                                    Text(
                                        if (isApproachingNow) "اقتربت" else "القادمة",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isApproachingNow) Color.White else MaterialTheme.colorScheme.onSecondary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (item.offsetMinutes != 0) {
                                val sign = if (item.offsetMinutes > 0) "+" else ""
                                Text(
                                    "($sign${item.offsetMinutes}د)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        val details = buildList {
                            item.preReminderTimeFormatted?.let { add("تنبيه مسبق $it") }
                            item.iqamaTimeFormatted?.let { add("إقامة $it") }
                        }.joinToString(" • ")
                        if (details.isNotEmpty()) {
                            Text(
                                details,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        item.timeFormatted,
                        style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = modeColor.copy(alpha = 0.14f),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onCycleAlertMode)
                            .testTag("cycle_mode_${item.key}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp)
                        ) {
                            Icon(modeIcon, contentDescription = item.alertMode.labelAr, tint = modeColor, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                item.alertMode.labelAr,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = modeColor
                            )
                        }
                    }
                }
            }

            if (item.isTrackable) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (item.isCustomMuezzinAssigned) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onPickMuezzin)
                        .testTag("prayer_muezzin_btn_${item.key}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                Icons.Default.RecordVoiceOver,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "المؤذن: ${item.assignedMuezzinName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (item.isCustomMuezzinAssigned) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondary
                                ) {
                                    Text(
                                        "مخصص",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            "تغيير",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SacredWindowTile(
    title: String,
    time: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                time,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (highlight) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun AdhanApproachingBannerCard(
    clockStateFlow: StateFlow<AdhanClockState>,
    nextPrayerName: String,
    nextPrayerTime: String,
    onOpenStudio: () -> Unit
) {
    val clockState by clockStateFlow.collectAsStateWithLifecycle()
    SanctuarySurfaceCard(
        cornerRadius = 22.dp,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        emphasis = 1.5f,
        modifier = Modifier.testTag("approaching_prayer_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(
                        Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        "اقتربت صلاة $nextPrayerName",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        "الأذان عند $nextPrayerTime • المتبقي ${clockState.countdownText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
            TextButton(onClick = onOpenStudio) {
                Text("الضبط", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AdhanHeroArcAndClock(
    clockStateFlow: StateFlow<AdhanClockState>,
    nextPrayerName: String,
    nextPrayerTime: String
) {
    val clockState by clockStateFlow.collectAsStateWithLifecycle()
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val track = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val tProgress = clockState.windowProgressFraction.coerceIn(0.02f, 0.98f)

    val fullPath = remember { Path() }
    val progPath = remember { Path() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
            val start = Offset(0f, size.height)
            val ctrl = Offset(size.width / 2f, -size.height * 0.65f)
            val end = Offset(size.width, size.height)

            fullPath.reset()
            fullPath.moveTo(start.x, start.y)
            fullPath.quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
            drawPath(fullPath, color = track, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))

            progPath.reset()
            progPath.moveTo(start.x, start.y)
            val steps = 36
            val maxStep = (steps * tProgress).toInt().coerceAtLeast(1)
            for (i in 1..maxStep) {
                val t = i.toFloat() / steps.toFloat()
                val x = (1 - t).pow(2) * start.x + 2 * (1 - t) * t * ctrl.x + t.pow(2) * end.x
                val y = (1 - t).pow(2) * start.y + 2 * (1 - t) * t * ctrl.y + t.pow(2) * end.y
                progPath.lineTo(x, y)
            }
            drawPath(progPath, color = gold, style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round))

            val orbX = (1 - tProgress).pow(2) * start.x + 2 * (1 - tProgress) * tProgress * ctrl.x + tProgress.pow(2) * end.x
            val orbY = (1 - tProgress).pow(2) * start.y + 2 * (1 - tProgress) * tProgress * ctrl.y + tProgress.pow(2) * end.y
            drawCircle(color = gold.copy(alpha = 0.25f), radius = 14.dp.toPx(), center = Offset(orbX, orbY))
            drawCircle(color = gold, radius = 7.dp.toPx(), center = Offset(orbX, orbY))
            drawCircle(color = primary, radius = 3.dp.toPx(), center = Offset(orbX, orbY))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "الصلاة القادمة: $nextPrayerName ($nextPrayerTime)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                clockState.countdownText,
                fontFamily = AmiriFont,
                fontSize = 32.sp,
                lineHeight = 46.sp,
                style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun AdhanIqamaBanner(clockStateFlow: StateFlow<AdhanClockState>) {
    val clockState by clockStateFlow.collectAsStateWithLifecycle()
    val iqamaText = clockState.iqamaCountdownText
    val iqamaPrayer = clockState.activeIqamaPrayerName
    if (iqamaText != null && iqamaPrayer != null) {
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            modifier = Modifier.luxurySpecularBorder(cornerRadius = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(
                    Icons.Default.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "متبقي على إقامة $iqamaPrayer: $iqamaText",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
