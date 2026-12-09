package com.example.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AdhanCatalog
import com.example.domain.MuezzinVoice
import com.example.ui.components.SanctuarySearchField
import com.example.ui.components.SanctuarySectionTitle
import com.example.ui.components.luxurySpecularBorder
import com.example.ui.theme.AmiriFont
import com.example.viewmodel.AdhanPrayerCardItem
import com.example.viewmodel.AdhanUiState

@Composable
internal fun AdhanMonthlyTab(uiState: AdhanUiState) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SanctuarySectionTitle(title = "تقويم المواقيت الشهري")
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "${uiState.cityName} • ${uiState.monthlyDays.size} يومًا",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = {
                    val todayIdx = uiState.monthlyDays.indexOfFirst { it.isToday }.coerceAtLeast(0)
                    val weekSlice = uiState.monthlyDays.drop(todayIdx).take(7)
                    val summary = buildString {
                        append("مواقيت الصلاة للأيام القادمة — ${uiState.cityName}\n\n")
                        weekSlice.forEach { d ->
                            append("${d.weekdayAr} (${d.hijriShort}): ")
                            append("فجر ${d.schedule.formatTime24(d.schedule.fajrMinutes)} | ")
                            append("ظهر ${d.schedule.formatTime24(d.schedule.dhuhrMinutes)} | ")
                            append("عصر ${d.schedule.formatTime24(d.schedule.asrMinutes)} | ")
                            append("مغرب ${d.schedule.formatTime24(d.schedule.maghribMinutes)} | ")
                            append("عشاء ${d.schedule.formatTime24(d.schedule.ishaMinutes)}\n")
                        }
                    }
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, summary)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "مشاركة جدول المواقيت"))
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("مشاركة الأسبوع")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            modifier = Modifier.luxurySpecularBorder(cornerRadius = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "اليوم",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1.5f)
                )
                listOf("فجر", "ظهر", "عصر", "مغرب", "عشاء").forEach { col ->
                    Text(
                        col,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            items(uiState.monthlyDays, key = { it.dayOfMonth }) { day ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        day.isToday -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                        day.isFriday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        else -> MaterialTheme.colorScheme.surface
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .luxurySpecularBorder(
                            cornerRadius = 12.dp,
                            emphasis = if (day.isToday) 1.5f else 0.55f
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.5f)) {
                            Text(
                                "${day.weekdayAr} ${day.dayOfMonth}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (day.isToday) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                day.hijriShort,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        listOf(
                            day.schedule.fajrMinutes,
                            day.schedule.dhuhrMinutes,
                            day.schedule.asrMinutes,
                            day.schedule.maghribMinutes,
                            day.schedule.ishaMinutes
                        ).forEach { mins ->
                            Text(
                                day.schedule.formatTime24(mins),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PerPrayerMuezzinPickerSheet(
    prayer: AdhanPrayerCardItem,
    uiState: AdhanUiState,
    onAssignMuezzin: (String) -> Unit,
    onPreview: (MuezzinVoice) -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(search, uiState.allMuezzins) {
        val q = search.trim()
        if (q.isBlank()) uiState.allMuezzins
        else uiState.allMuezzins.filter {
            it.nameAr.contains(q, ignoreCase = true) ||
                it.mosqueAr.contains(q, ignoreCase = true) ||
                it.countryAr.contains(q, ignoreCase = true)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "تعيين مؤذن لصلاة ${prayer.nameAr}",
                fontFamily = AmiriFont,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "اختر أي شيخ أو ملف صوتي ليؤذن في صلاة ${prayer.nameAr} تحديدًا دون التأثير على باقي الصلوات.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (!prayer.isCustomMuezzinAssigned) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .luxurySpecularBorder(cornerRadius = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onAssignMuezzin("") }
                    .testTag("reset_prayer_muezzin_${prayer.key}")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("استخدام المؤذن الافتراضي العام", fontWeight = FontWeight.Bold)
                        Text(
                            AdhanCatalog.findMuezzin(uiState.muezzinId).nameAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!prayer.isCustomMuezzinAssigned) {
                        Icon(Icons.Default.Check, contentDescription = "محدد", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            SanctuarySearchField(
                value = search,
                onValueChange = { search = it },
                placeholder = "ابحث باسم الشيخ (مثلاً: الحصري، المنشاوي، العفاسي)..."
            )

            LazyColumn(
                modifier = Modifier.heightIn(max = 380.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { voice ->
                    val isAssignedHere = prayer.isCustomMuezzinAssigned && prayer.assignedMuezzinId == voice.id
                    val isPlaying = uiState.playbackState.isPlaying && uiState.playbackState.activeVoiceId == voice.id
                    val isCached = voice.isCustomImported || uiState.cachedVoiceIds.contains(voice.id)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isAssignedHere) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .luxurySpecularBorder(cornerRadius = 16.dp, emphasis = if (isAssignedHere) 1.5f else 0.8f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onAssignMuezzin(voice.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    voice.nameAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${voice.mosqueAr} • ${if (isCached) "أوفلاين ✓" else if (voice.streamUrl.isNotBlank()) "أصلي جاهز" else "من الأرشيف"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onPreview(voice) }, modifier = Modifier.size(48.dp)) {
                                    Icon(
                                        if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = "معاينة",
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                if (isAssignedHere) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "مختار", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
