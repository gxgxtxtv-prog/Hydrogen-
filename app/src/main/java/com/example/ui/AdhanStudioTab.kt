package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AdhanCatalog
import com.example.domain.MuezzinRegion
import com.example.domain.MuezzinVoice
import com.example.domain.PreAdhanAudioManager
import com.example.domain.PrayerCalculator
import com.example.ui.components.SanctuaryFilterChip
import com.example.ui.components.SanctuaryHairlineDivider
import com.example.ui.components.SanctuaryOutlinedGroup
import com.example.ui.components.SanctuarySearchField
import com.example.ui.components.SanctuarySectionTitle
import com.example.viewmodel.AdhanUiState
import kotlin.math.roundToInt

@Composable
internal fun AdhanStudioTab(
    uiState: AdhanUiState,
    onToggleMaster: (Boolean) -> Unit,
    onToggleOverlayPopup: (Boolean) -> Unit,
    onTestInstantOverlay: () -> Unit,
    onDetectGps: () -> Unit,
    onRequestNotificationPerm: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenFullScreenIntentSettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenBatteryOptimizationSettings: () -> Unit,
    onSelectMuezzin: (String) -> Unit,
    onPreviewMuezzin: (MuezzinVoice) -> Unit,
    onDownloadMuezzin: (MuezzinVoice) -> Unit,
    onDeleteCachedMuezzin: (MuezzinVoice) -> Unit,
    onImportCustomMuezzin: () -> Unit,
    onSyncVerifiedCatalog: () -> Unit,
    onPreloadTop10: () -> Unit,
    onDownloadAllVerified: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectRegion: (MuezzinRegion) -> Unit,
    onTestLiveAdhan: () -> Unit,
    onPlayShaarawyDua: () -> Unit,
    onDownloadShaarawyDua: () -> Unit,
    onSelectPreAdhanPrayer: (String) -> Unit,
    onTestPreAdhanReminder: (String) -> Unit,
    onFetchPreAdhanFromArchive: (String) -> Unit,
    onImportPreAdhanAudio: (String) -> Unit,
    onDeletePreAdhanAudio: (String) -> Unit,
    onStopAudio: () -> Unit,
    onSetPreAdhanEnabled: (Boolean) -> Unit,
    onSetPreAdhan: (Int) -> Unit,
    onSetIqama: (Int) -> Unit,
    onSetAsrMadhab: (Int) -> Unit,
    onSetCalcMethod: (Int) -> Unit,
    onSetVolume: (Float) -> Unit,
    onSetRespectSilent: (Boolean) -> Unit,
    onSetAdhanDuaEnabled: (Boolean) -> Unit,
    onAdjustOffset: (String, Int) -> Unit,
    onResetOffsets: () -> Unit
) {
    val filteredMuezzins = remember(
        uiState.allMuezzins,
        uiState.muezzinSearchQuery,
        uiState.selectedRegion,
        uiState.cachedVoiceIds
    ) {
        val q = uiState.muezzinSearchQuery.trim()
        uiState.allMuezzins.filter { voice ->
            val matchesRegion = when (uiState.selectedRegion) {
                MuezzinRegion.ALL -> true
                MuezzinRegion.VERIFIED_DIRECT -> voice.isTop10Featured || voice.streamUrl.isNotBlank() || voice.isCustomImported
                MuezzinRegion.OFFLINE -> voice.isCustomImported || uiState.cachedVoiceIds.contains(voice.id)
                else -> voice.region == uiState.selectedRegion
            }
            val matchesQuery = q.isEmpty() ||
                voice.nameAr.contains(q, ignoreCase = true) ||
                voice.mosqueAr.contains(q, ignoreCase = true) ||
                voice.countryAr.contains(q, ignoreCase = true) ||
                voice.styleAr.contains(q, ignoreCase = true)
            matchesRegion && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Master Continuous Automatic Adhan & Shaarawy Dua Card
        item {
            SanctuaryOutlinedGroup(
                cornerRadius = 18.dp,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تشغيل الأذان الفوري المستمر", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "مجدول عبر منبّه النظام ذي الأولوية القصوى لضمان الرفع الفوري في الثانية المضبوطة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.notificationsEnabled,
                            onCheckedChange = onToggleMaster,
                            modifier = Modifier.testTag("adhan_master_switch")
                        )
                    }

                    if (uiState.isDeviceMediaMuted || uiState.isDeviceAlarmMuted) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "مستوى صوت الوسائط أو المنبّه في هاتفك منخفض/مكتوم حاليًا؛ ارفع الصوت من أزرار الهاتف لسماع الأذان بوضوح.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (uiState.playbackState.isPlaying) onStopAudio() else onTestLiveAdhan()
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (uiState.playbackState.isPlaying) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier
                                .weight(1.25f)
                                .heightIn(min = 48.dp)
                                .testTag("adhan_test_live_btn")
                        ) {
                            Icon(
                                if (uiState.playbackState.isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = if (uiState.playbackState.isPlaying) Color.White else MaterialTheme.colorScheme.onSecondary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (uiState.playbackState.isPlaying) "إيقاف" else "تجربة الأذان",
                                color = if (uiState.playbackState.isPlaying) Color.White else MaterialTheme.colorScheme.onSecondary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = onPlayShaarawyDua,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("studio_shaarawy_dua_btn")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("سماع الشعراوي", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                        }
                    }

                    SanctuaryHairlineDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("دعاء ما بعد الأذان — الشيخ الشعراوي (اختياري)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                if (uiState.isShaarawyDuaCached) "محفوظ أوفلاين ✓ • يُتلى بصوت الشيخ بعد الأذان عند تفعيل هذا الخيار"
                                else "غير مفعّل تلقائيًا — فعّله إذا أردت تشغيل دعاء الشيخ فور انتهاء الأذان",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.adhanDuaEnabled,
                            onCheckedChange = onSetAdhanDuaEnabled,
                            modifier = Modifier.testTag("shaarawy_dua_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDownloadShaarawyDua,
                            enabled = !uiState.isDownloadingShaarawyDua,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("download_shaarawy_btn")
                        ) {
                            if (uiState.isDownloadingShaarawyDua) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    if (uiState.isShaarawyDuaCached) Icons.Default.OfflinePin else Icons.Default.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (uiState.isShaarawyDuaCached) "دعاء الشعراوي محفوظ ✓" else "تنزيل الدعاء أوفلاين",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (uiState.shaarawyStatusMessage != null) {
                        Text(
                            uiState.shaarawyStatusMessage!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        // 1B. Priority, Overlay Over All Apps & Exact GPS Card
        item {
            SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("أولوية الظهور والموقع الدقيق", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "لضمان رفع الأذان فورًا وظهوره على شاشة القفل وفوق التطبيقات",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.adhanOverlayEnabled,
                            onCheckedChange = onToggleOverlayPopup,
                            modifier = Modifier.testTag("adhan_overlay_switch")
                        )
                    }

                    PermissionHealthRow(
                        title = "إذن الإشعارات الفورية",
                        granted = uiState.hasNotificationPermission,
                        actionLabel = "تفعيل",
                        onFix = onRequestNotificationPerm
                    )
                    PermissionHealthRow(
                        title = "منبّه التوقيت الدقيق بالثانية",
                        granted = uiState.canScheduleExactAlarms,
                        actionLabel = "ضبط",
                        onFix = onOpenExactAlarmSettings
                    )
                    PermissionHealthRow(
                        title = "فتح الشاشة الكاملة عند القفل",
                        granted = uiState.canUseFullScreenIntent,
                        actionLabel = "السماح",
                        onFix = onOpenFullScreenIntentSettings
                    )
                    PermissionHealthRow(
                        title = "الظهور فوق التطبيقات الأخرى",
                        granted = uiState.canDrawOverlays,
                        actionLabel = "منح الإذن",
                        onFix = onOpenOverlaySettings
                    )
                    PermissionHealthRow(
                        title = "استثناء من قيود توفير البطارية",
                        granted = uiState.isIgnoringBatteryOptimizations,
                        actionLabel = "استثناء",
                        onFix = onOpenBatteryOptimizationSettings
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onTestInstantOverlay,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .heightIn(min = 48.dp)
                                .testTag("test_instant_overlay_btn")
                        ) {
                            Icon(Icons.Default.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("معاينة الظهور الفوري", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onDetectGps,
                            enabled = !uiState.isDetectingLocation,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("studio_gps_btn")
                        ) {
                            if (uiState.isDetectingLocation) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تحديد GPS", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // 2. Per-Prayer Pre-Adhan Reminder Card
        item {
            SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("نداء اقتراب الصلاة المسبق", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "تنبيه بصوت بشري أصلي أو نغمة نظام هادئة قبل دخول الوقت",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.preAdhanEnabled,
                            onCheckedChange = onSetPreAdhanEnabled,
                            modifier = Modifier.testTag("pre_adhan_switch")
                        )
                    }

                    if (uiState.preAdhanEnabled) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "موعد ظهور التنبيه القادم:",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Text(
                                    uiState.nextPreAdhanTime,
                                    style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("مدة التذكير قبل الأذان", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilledTonalIconButton(
                                    onClick = { onSetPreAdhan((uiState.preAdhanMinutes - 1).coerceAtLeast(1)) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "نقص دقيقة", modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    "${uiState.preAdhanMinutes} د",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.widthIn(min = 48.dp),
                                    textAlign = TextAlign.Center
                                )
                                FilledTonalIconButton(
                                    onClick = { onSetPreAdhan((uiState.preAdhanMinutes + 1).coerceAtMost(60)) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "زيادة دقيقة", modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AdhanCatalog.preAdhanMinuteOptions.forEach { mins ->
                                SanctuaryFilterChip(
                                    label = "قبل $mins د",
                                    selected = uiState.preAdhanMinutes == mins,
                                    onClick = { onSetPreAdhan(mins) }
                                )
                            }
                        }

                        SanctuaryHairlineDivider()

                        val selectedKey = uiState.selectedTestPreAdhanPrayer
                        val selectedPrayerName = AdhanCatalog.obligatoryPrayers.firstOrNull { it.first == selectedKey }?.second ?: "الفجر"
                        val phrase = PreAdhanAudioManager.displayAnnouncementForPrayer(selectedKey, selectedPrayerName)
                        val isHumanAudioReady = uiState.preAdhanReadyPrayers.contains(selectedKey)

                        Text(
                            "اختر صلاة لاختبار أو ربط نداء بشري خاص بها:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AdhanCatalog.obligatoryPrayers.forEach { (key, pName) ->
                                val ready = uiState.preAdhanReadyPrayers.contains(key)
                                SanctuaryFilterChip(
                                    label = if (ready) "$pName ✓" else pName,
                                    selected = selectedKey == key,
                                    onClick = { onSelectPreAdhanPrayer(key) },
                                    modifier = Modifier.testTag("pre_adhan_prayer_chip_$key")
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "نص النداء المختار: «$phrase»",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    if (isHumanAudioReady) "ملف صوتي بشري محفوظ لهذه الصلاة وجاهز للتشغيل ✓"
                                    else "لا يوجد ملف بشري مخصص بعد — يمكنك جلبه من الأرشيف أو استيراد ملف MP3 بشري ليُنطق «$phrase»",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onFetchPreAdhanFromArchive(selectedKey) },
                                enabled = uiState.fetchingPreAdhanPrayerKey == null,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("fetch_pre_adhan_archive_btn")
                            ) {
                                if (uiState.fetchingPreAdhanPrayerKey == selectedKey) {
                                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("بحث في الأرشيف", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            FilledTonalButton(
                                onClick = { onImportPreAdhanAudio(selectedKey) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("import_pre_adhan_file_btn")
                            ) {
                                Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ملف بشري (MP3)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (isHumanAudioReady) {
                                IconButton(
                                    onClick = { onDeletePreAdhanAudio(selectedKey) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الملف الصوتي")
                                }
                            }
                        }

                        if (uiState.preAdhanActionStatus != null) {
                            Text(
                                uiState.preAdhanActionStatus!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        Button(
                            onClick = { onTestPreAdhanReminder(selectedKey) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("test_pre_adhan_btn")
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تجربة نداء: «$phrase»", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 3. Verified & Live Archive Muezzins Library
        item {
            SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            SanctuarySectionTitle(title = "مكتبة المؤذنين والأرشيف الحي")
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "كل مؤذن مربوط بتسجيله الأصلي ١٠٠٪ — لا يتم تكرار أي صوت أو تبديله أبدًا",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            val totalTop = AdhanCatalog.top10Muezzins.size.coerceAtLeast(1)
                            Text(
                                "${uiState.cachedTop10Count} / $totalTop أوفلاين",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    val totalTopF = AdhanCatalog.top10Muezzins.size.coerceAtLeast(1).toFloat()
                    LinearProgressIndicator(
                        progress = { (uiState.cachedTop10Count / totalTopF).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onSyncVerifiedCatalog,
                            enabled = !uiState.isSyncingArchiveCatalog,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .heightIn(min = 48.dp)
                                .testTag("sync_archive_catalog_btn")
                        ) {
                            if (uiState.isSyncingArchiveCatalog) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (uiState.isSyncingArchiveCatalog) "جاري الجلب..." else "تحديث الأرشيف الحقيقي",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onPreloadTop10,
                            enabled = !uiState.isPreloadingTop10 && !uiState.isDownloadingAll,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("preload_top10_btn")
                        ) {
                            Icon(Icons.Default.DownloadForOffline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (uiState.isPreloadingTop10) "جاري التنزيل..." else "تجهيز الـ ١٠",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDownloadAllVerified,
                            enabled = !uiState.isPreloadingTop10 && !uiState.isDownloadingAll,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("download_all_verified_btn")
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (uiState.isDownloadingAll) "جاري التحميل..." else "تنزيل كل الموثّقين",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = onImportCustomMuezzin,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("import_custom_muezzin_btn")
                        ) {
                            Icon(Icons.Default.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إضافة صوت (MP3)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    if (uiState.batchDownloadStatus != null) {
                        Text(
                            uiState.batchDownloadStatus,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (uiState.downloadFeedback != null) {
                        Text(
                            uiState.downloadFeedback,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    SanctuarySearchField(
                        value = uiState.muezzinSearchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = "ابحث باسم المؤذن أو المسجد أو البلد...",
                        testTag = "muezzin_search_input"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MuezzinRegion.entries.forEach { region ->
                            SanctuaryFilterChip(
                                label = region.labelAr,
                                selected = uiState.selectedRegion == region,
                                onClick = { onSelectRegion(region) },
                                modifier = Modifier.testTag("muezzin_region_${region.name}")
                            )
                        }
                    }
                }
            }
        }

        if (filteredMuezzins.isEmpty()) {
            item {
                SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                    Text(
                        "لم يتم العثور على مؤذن مطابق للبحث الحالي.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            itemsIndexed(filteredMuezzins, key = { _, voice -> voice.id }) { index, voice ->
                val isSelected = uiState.muezzinId == voice.id
                val isCached = voice.isCustomImported || uiState.cachedVoiceIds.contains(voice.id)
                val isDownloading = uiState.downloadingVoiceId == voice.id
                val isThisPlaying = uiState.playbackState.isPlaying && uiState.playbackState.activeVoiceId == voice.id

                Column(modifier = Modifier.fillMaxWidth()) {
                    MuezzinVoiceCard(
                        voice = voice,
                        isSelected = isSelected,
                        isCached = isCached,
                        isDownloading = isDownloading,
                        isThisPlaying = isThisPlaying,
                        onSelect = { onSelectMuezzin(voice.id) },
                        onPreview = { onPreviewMuezzin(voice) },
                        onDownload = { onDownloadMuezzin(voice) },
                        onDeleteCache = { onDeleteCachedMuezzin(voice) }
                    )
                    if (index < filteredMuezzins.lastIndex) {
                        SanctuaryHairlineDivider(insetStart = 52.dp)
                    }
                }
            }
        }

        // 4. Iqama, Volume & Silent Mode
        item {
            SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SanctuarySectionTitle(title = "الإقامة ومستوى الصوت")

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الفاصل الزمني للإقامة", style = MaterialTheme.typography.labelLarge)
                        Text("${uiState.iqamaMinutes} دقيقة", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = uiState.iqamaMinutes.toFloat(),
                        onValueChange = { onSetIqama(it.roundToInt()) },
                        valueRange = 5f..35f
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("مستوى صوت الأذان", style = MaterialTheme.typography.labelLarge)
                        Text("${(uiState.adhanVolume * 100).roundToInt()}%", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = uiState.adhanVolume,
                        onValueChange = onSetVolume,
                        valueRange = 0.25f..1f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("احترام الوضع الصامت للهاتف", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "عند التفعيل يُكتفى بالإشعار الصامت إذا كان الجهاز صامتًا",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.respectSilentMode,
                            onCheckedChange = onSetRespectSilent
                        )
                    }
                }
            }
        }

        // 5. Fiqh Method, Asr Madhab & Minute Offsets
        item {
            SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SanctuarySectionTitle(title = "الحساب الفقهي وتعديل الدقائق")

                    Text("مذهب صلاة العصر", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrayerCalculator.asrMadhabs.forEach { (id, _) ->
                            val isSel = uiState.asrMadhab == id
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSetAsrMadhab(id) }
                                    .testTag("asr_madhab_$id")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                    Text(
                                        if (id == 0) "الجمهور" else "الحنفي",
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Text("هيئة الحساب", style = MaterialTheme.typography.labelLarge)
                    PrayerCalculator.calculationMethods.forEach { (id, title) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onSetCalcMethod(id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = uiState.calcMethod == id, onClick = { onSetCalcMethod(id) })
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(title, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    SanctuaryHairlineDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("تعديل الدقائق اليدوي (±)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        TextButton(
                            onClick = onResetOffsets,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("تصفير الكل") }
                    }

                    uiState.prayers.forEach { prayer ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(prayer.nameAr, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalIconButton(
                                    onClick = { onAdjustOffset(prayer.key, -1) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "نقص دقيقة", modifier = Modifier.size(18.dp))
                                }
                                val sign = if (prayer.offsetMinutes > 0) "+" else ""
                                Text(
                                    "$sign${prayer.offsetMinutes} د",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.widthIn(min = 42.dp),
                                    textAlign = TextAlign.Center
                                )
                                FilledTonalIconButton(
                                    onClick = { onAdjustOffset(prayer.key, 1) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "زيادة دقيقة", modifier = Modifier.size(18.dp))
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
private fun MuezzinVoiceCard(
    voice: MuezzinVoice,
    isSelected: Boolean,
    isCached: Boolean,
    isDownloading: Boolean,
    isThisPlaying: Boolean,
    onSelect: () -> Unit,
    onPreview: () -> Unit,
    onDownload: () -> Unit,
    onDeleteCache: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f) else Color.Transparent,
        border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onSelect)
            .testTag("muezzin_card_${voice.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                RadioButton(selected = isSelected, onClick = onSelect)
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "#${voice.rank}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            voice.nameAr,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        "${voice.mosqueAr} • ${voice.countryAr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        voice.styleAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (voice.isTop10Featured) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    "موثّق مباشر",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (voice.isCustomImported) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    "مؤذن مخصص ✓",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (voice.isDynamicallyDiscovered) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    "أرشيف حي",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (isCached) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    "أوفلاين ✓",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else if (!voice.isCustomImported && voice.streamUrl.isBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    "يُجلب من الأرشيف عند التشغيل",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onPreview,
                    modifier = Modifier.size(48.dp).testTag("preview_muezzin_${voice.id}")
                ) {
                    Icon(
                        if (isThisPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = if (isThisPlaying) "إيقاف المعاينة" else "معاينة الصوت",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                if (isDownloading) {
                    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                } else if (isCached) {
                    IconButton(
                        onClick = onDeleteCache,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف النسخة المحلية", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    IconButton(
                        onClick = onDownload,
                        modifier = Modifier.size(48.dp).testTag("download_muezzin_${voice.id}")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "حفظ أوفلاين", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionHealthRow(
    title: String,
    granted: Boolean,
    actionLabel: String,
    onFix: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (granted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    if (granted) Icons.Default.VerifiedUser else Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (granted) {
                Text(
                    "مفعّل ✓",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            } else {
                TextButton(
                    onClick = onFix,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(actionLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
