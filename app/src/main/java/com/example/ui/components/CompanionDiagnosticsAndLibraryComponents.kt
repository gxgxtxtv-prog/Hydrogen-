package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CompanionAlarmDeliveryPolicy
import com.example.domain.CompanionAudioCategory
import com.example.domain.CompanionAudioSlotStatus
import com.example.domain.CompanionAudioSourceKind
import com.example.domain.ScheduledCompanionAlarm
import com.example.notifications.CompanionAudioUiState
import com.example.viewmodel.CompanionDiagnosticsSnapshot
import com.example.viewmodel.RealDeviceScenarioSpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CompanionAudioLibraryCard(
    slots: List<CompanionAudioSlotStatus>,
    audioState: CompanionAudioUiState,
    onPreviewSlot: (String) -> Unit,
    onPickFileForSlot: (String) -> Unit,
    onDeleteSlotFile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val readyCount = slots.count { it.isDedicatedAudioReady }

    SanctuarySurfaceCard(
        cornerRadius = 22.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("companion_audio_library_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { expanded = !expanded }
                    .padding(vertical = 4.dp)
                    .testTag("audio_library_toggle_btn"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "مكتبة التسجيلات الصوتية المصنّفة ($readyCount/${slots.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "تدعم 10 تصنيفات صوتية حقيقية (الصلاة على النبي ﷺ، الاستغفار، التسبيح، الصباح والمساء، والاستعداد للصلوات الخمس)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "طي مكتبة الصوت" else "توسيع مكتبة الصوت"
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            ) {
                Text(
                    if (readyCount == 0) {
                        "لا توجد تسجيلات مدمجة مرخّصة داخل الحزمة حاليًا حفاظًا على الحقوق وتقليل حجم التنزيل. يمكنك استيراد مقاطع مضغوطة (OGG/Opus أو M4A ~30 ك.ب) لأي تصنيف أو الاعتماد على نغمة النظام."
                    } else {
                        "جاهز حاليًا $readyCount من أصل ${slots.size} تصنيفًا صوتيًا مخصصًا، وبقية التصنيفات تستخدم نغمة النظام تلقائيًا دون ملفات فارغة."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = sanctuaryEnterTransition(),
                exit = sanctuaryExitTransition()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CompanionAudioCategory.entries.forEach { category ->
                        val catSlots = slots.filter { it.spec.category == category }
                        if (catSlots.isNotEmpty()) {
                            Text(
                                category.titleAr,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            catSlots.forEach { slot ->
                                val isSlotPlaying = audioState.isPlaying && audioState.playingSlotId == slot.spec.id
                                AudioSlotRow(
                                    slot = slot,
                                    isPlaying = isSlotPlaying,
                                    onPreview = { onPreviewSlot(slot.spec.id) },
                                    onImport = { onPickFileForSlot(slot.spec.id) },
                                    onDelete = { onDeleteSlotFile(slot.spec.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioSlotRow(
    slot: CompanionAudioSlotStatus,
    isPlaying: Boolean,
    onPreview: () -> Unit,
    onImport: () -> Unit,
    onDelete: () -> Unit
) {
    val badgeColor = if (slot.isDedicatedAudioReady) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    }
    val badgeTextColor = if (slot.isDedicatedAudioReady) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                0.7.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.18f),
                RoundedCornerShape(14.dp)
            )
            .testTag("audio_slot_${slot.spec.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        slot.spec.titleAr,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        slot.spec.subtitleAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(shape = RoundedCornerShape(10.dp), color = badgeColor) {
                    Text(
                        buildString {
                            append(slot.sourceKind.labelAr)
                            if (slot.fileSizeKb > 0L) append(" (${slot.fileSizeKb} ك.ب)")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeTextColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (!slot.isDedicatedAudioReady) {
                Text(
                    "الأصل المطلوب إضافته لاحقًا: ${slot.spec.expectedAssetFileName} • ${slot.spec.suggestedFormatsNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onPreview,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("preview_slot_${slot.spec.id}")
                ) {
                    Icon(
                        if (isPlaying) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isPlaying) "إيقاف" else "معاينة")
                }

                OutlinedButton(
                    onClick = onImport,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("import_slot_${slot.spec.id}")
                ) {
                    Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تعيين صوت")
                }

                if (slot.sourceKind == CompanionAudioSourceKind.USER_IMPORTED) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_slot_${slot.spec.id}")
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "حذف الصوت المخصص",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompanionFieldDiagnosticsCard(
    diagnostics: CompanionDiagnosticsSnapshot,
    upcomingAlarms: List<ScheduledCompanionAlarm>,
    realDeviceMatrix: List<RealDeviceScenarioSpec>,
    diagnosticReportText: String,
    onRefreshAndReschedule: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showDiagnostics by remember { mutableStateOf(false) }
    var showMatrix by remember { mutableStateOf(false) }
    var copiedNotice by remember { mutableStateOf(false) }
    val timeFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US) }

    SanctuarySurfaceCard(
        cornerRadius = 22.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("companion_field_diagnostics_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showDiagnostics = !showDiagnostics }
                    .padding(vertical = 4.dp)
                    .testTag("diagnostics_toggle_btn"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "التشخيص الميداني ومراقبة الاعتمادية",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "فحص الصلاحيات، القنوات، البطارية، المنبهات القادمة، وآخر تنفيذ دون أي بيانات حساسة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    if (showDiagnostics) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (showDiagnostics) "إخفاء التشخيص" else "عرض التشخيص"
                )
            }

            AnimatedVisibility(
                visible = showDiagnostics,
                enter = sanctuaryEnterTransition(),
                exit = sanctuaryExitTransition()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        diagnostics.deviceSummary,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )

                    DiagnosticMetricRow(
                        label = "صلاحية الإشعارات (App / Runtime)",
                        value = if (diagnostics.notificationsAllowedAppWide && diagnostics.postNotificationsGranted) "مسموحة ✓" else "مرفوضة أو معطلة ✗",
                        isHealthy = diagnostics.notificationsAllowedAppWide && diagnostics.postNotificationsGranted
                    )
                    DiagnosticMetricRow(
                        label = "المنبّه الدقيق (SCHEDULE_EXACT_ALARM)",
                        value = if (diagnostics.exactAlarmsAllowed) "متاح ✓" else "غير متاح (وضع مرن Inexact)",
                        isHealthy = diagnostics.exactAlarmsAllowed
                    )
                    DiagnosticMetricRow(
                        label = "تحسين البطارية (Battery Optimization)",
                        value = if (diagnostics.ignoringBatteryOptimizations) "مستثنى ✓" else "مقيد بالنظام (قد تتأخر الخلفية)",
                        isHealthy = diagnostics.ignoringBatteryOptimizations
                    )
                    DiagnosticMetricRow(
                        label = "توفير الطاقة / السكون (Battery Saver / Doze)",
                        value = "BatterySaver=${if (diagnostics.powerSaveModeOn) "مفعل" else "لا"} • Doze=${if (diagnostics.deviceIdleDozeOn) "نشط" else "لا"}",
                        isHealthy = !diagnostics.powerSaveModeOn && !diagnostics.deviceIdleDozeOn
                    )
                    DiagnosticMetricRow(
                        label = "وضع الصوت والمكالمات",
                        value = "الرنين: ${diagnostics.ringerModeLabelAr} • مكالمة: ${if (diagnostics.callAudioActive) "نشطة" else "لا"}",
                        isHealthy = !diagnostics.callAudioActive
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !diagnostics.ignoringBatteryOptimizations) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("إضافة استثناء البطارية لثبات التنبيهات في الخلفية")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Text("حالة قنوات الإشعارات", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    diagnostics.channelStates.forEach { ch ->
                        DiagnosticMetricRow(
                            label = ch.titleAr,
                            value = ch.importanceLabelAr,
                            isHealthy = ch.enabled
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Text("آخر حدث منفّذ والجدولة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    DiagnosticInfoBox(
                        title = "حالة الجدولة الأخيرة",
                        body = buildString {
                            append(diagnostics.lastSchedulingMode.ifBlank { "لم تُسجل إعادة جدولة بعد" })
                            if (diagnostics.lastSchedulingUpdatedAtMillis > 0L) {
                                append("\nالتحديث: ${timeFmt.format(Date(diagnostics.lastSchedulingUpdatedAtMillis))}")
                            }
                            if (diagnostics.lastSchedulingError.isNotBlank()) {
                                append("\nآخر خطأ جدولة: ${diagnostics.lastSchedulingError}")
                            }
                        }
                    )
                    DiagnosticInfoBox(
                        title = "آخر حدث تم تنفيذه",
                        body = if (diagnostics.lastExecutedAtMillis > 0L) {
                            "${diagnostics.lastExecutedEventTitle} (${diagnostics.lastExecutedEventType})\nالنتيجة: ${diagnostics.lastExecutedOutcome}\nالوقت: ${timeFmt.format(Date(diagnostics.lastExecutedAtMillis))}"
                        } else {
                            "لم يُنفذ أي منبه في هذه الجلسة بعد."
                        }
                    )
                    DiagnosticInfoBox(
                        title = "حالة الصوت وآخر خطأ صوتي",
                        body = if (diagnostics.lastAudioError.isNotBlank()) {
                            diagnostics.lastAudioError
                        } else {
                            "لا توجد أخطاء صوتية مسجلة ✓"
                        }
                    )

                    Text(
                        "تفاصيل المنبهات المجدولة القادمة (${upcomingAlarms.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (upcomingAlarms.isEmpty()) {
                        Text(
                            "لا توجد منبهات قادمة حاليًا.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        upcomingAlarms.take(8).forEach { alarm ->
                            val deliveryBadge = if (
                                alarm.deliveryPolicy == CompanionAlarmDeliveryPolicy.EXACT_PRAYER_WINDOW &&
                                diagnostics.exactAlarmsAllowed
                            ) "Exact" else "Inexact"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${alarm.titleAr} (${alarm.type.name})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${timeFmt.format(Date(alarm.triggerAtMillis))} • #$deliveryBadge • RC:${alarm.requestCode}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRefreshAndReschedule,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("diagnostics_reschedule_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("فحص وإعادة جدولة")
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(diagnosticReportText))
                                copiedNotice = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("diagnostics_copy_report_btn")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (copiedNotice) "تم النسخ ✓" else "نسخ التقرير")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showMatrix = !showMatrix }
                            .padding(vertical = 4.dp)
                            .testTag("real_device_matrix_toggle_btn"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "مصفوفة اختبار الجهاز الحقيقي (12 سيناريو)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            if (showMatrix) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "تبديل عرض مصفوفة الاختبار"
                        )
                    }

                    AnimatedVisibility(
                        visible = showMatrix,
                        enter = sanctuaryEnterTransition(),
                        exit = sanctuaryExitTransition()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            realDeviceMatrix.forEach { row ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            "${row.number}. ${row.titleAr}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            row.expectedBehaviorAr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            row.verificationChannelAr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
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
private fun DiagnosticMetricRow(
    label: String,
    value: String,
    isHealthy: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            value,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (isHealthy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun DiagnosticInfoBox(
    title: String,
    body: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
