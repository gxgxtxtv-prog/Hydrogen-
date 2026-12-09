package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.CompanionDhikrCatalog
import com.example.domain.CompanionPrayer
import com.example.domain.DhikrAudioChoice
import com.example.domain.PrayerCheckInStatus
import com.example.ui.components.CompanionAudioLibraryCard
import com.example.ui.components.CompanionFeedbackStrip
import com.example.ui.components.CompanionFieldDiagnosticsCard
import com.example.ui.components.SanctuaryFilterChip
import com.example.ui.components.SanctuaryHairlineDivider
import com.example.ui.components.SanctuaryOutlinedGroup
import com.example.ui.components.SanctuaryScreenHeader
import com.example.ui.components.SanctuarySectionTitle
import com.example.ui.components.sanctuaryCanvasBackdrop
import com.example.viewmodel.CompanionViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun AudioReminderCenterScreen(
    onNavigateBack: () -> Unit,
    companionViewModel: CompanionViewModel = viewModel()
) {
    BackHandler(onBack = onNavigateBack)

    val uiState by companionViewModel.uiState.collectAsStateWithLifecycle()
    val settings = uiState.settings
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        companionViewModel.refreshPermissionsAndAssets()
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        companionViewModel.refreshPermissionsAndAssets()
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            companionViewModel.importCustomDhikrAudio(uri)
        }
    }

    var pendingSlotImportId by remember { mutableStateOf<String?>(null) }
    val slotAudioPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val slotId = pendingSlotImportId
        pendingSlotImportId = null
        if (uri != null && !slotId.isNullOrBlank()) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            companionViewModel.importAudioForSlot(slotId, uri)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(sanctuaryCanvasBackdrop())
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp)
        ) {
            item {
                SanctuaryScreenHeader(
                    title = "مركز التذكيرات الصوتية",
                    subtitle = "رفيق الذكر اليومي، متابعة الصلوات، وساعات الهدوء المستقلة عن الأذان",
                    onBackClick = onNavigateBack,
                    backTestTag = "reminder_center_back_btn"
                )
            }

            item {
                CompanionFeedbackStrip(
                    message = uiState.feedbackMessage,
                    onDismiss = { companionViewModel.clearFeedback() }
                )
            }

            // Master Switch + Permission Readiness
            item {
                SanctuaryOutlinedGroup(
                    cornerRadius = 18.dp,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "تفعيل رفيق الذكر ومتابعة الصلاة",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "مستقل تمامًا عن منبّه الأذان الأساسي، وتعطيله لا يوقف الأذان التلقائي",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.companionMasterEnabled,
                                onCheckedChange = { companionViewModel.setMasterEnabled(it) },
                                modifier = Modifier.testTag("companion_master_switch")
                            )
                        }

                        if (!uiState.hasNotificationPermission) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "يلزم السماح بالإشعارات لتصلك التذكيرات في الخلفية",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        TextButton(
                                            onClick = { notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("تفعيل", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        if (!uiState.canScheduleExactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "التذكيرات تعمل بالوضع الموفّر للطاقة؛ اسمح بالمنبّه الدقيق لدقة أعلى",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                        data = Uri.parse("package:${context.packageName}")
                                                    }
                                                )
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("ضبط", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section H: Temporary Pause Controls (Quick Access)
            item {
                SanctuarySectionTitle(title = "الإيقاف المؤقت السريع")
                Spacer(modifier = Modifier.height(6.dp))
                SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isPausedNow = settings.isPaused(System.currentTimeMillis())
                        if (isPausedNow) {
                            val untilText = SimpleDateFormat("hh:mm a", Locale.US)
                                .format(Date(settings.pauseUntilMillis))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "التذكيرات متوقفة مؤقتًا حتى $untilText",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = { companionViewModel.pauseTemporarilyForHours(0) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("companion_resume_pause_btn")
                                    ) {
                                        Text("استئناف")
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(1 to "ساعة", 3 to "٣ ساعات", 8 to "٨ ساعات", 24 to "٢٤ ساعة").forEach { (hrs, label) ->
                                    OutlinedButton(
                                        onClick = { companionViewModel.pauseTemporarilyForHours(hrs) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("pause_${hrs}h_btn")
                                    ) {
                                        Icon(Icons.Default.PauseCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("إيقاف $label")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section A: Recurring Dhikr Reminders
            item {
                SanctuarySectionTitle(title = "أ) الأذكار الدورية (الصلاة على النبي ﷺ والاستغفار)")
                Spacer(modifier = Modifier.height(6.dp))
                SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تفعيل التذكير الدوري بالذكر", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "تذكير لطيف قابل للتخصيص بالمدة والأيام دون إلزام ديني بعدد محدد",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.dhikrEnabled,
                                onCheckedChange = { companionViewModel.setDhikrEnabled(it) },
                                modifier = Modifier.testTag("dhikr_enabled_switch")
                            )
                        }

                        if (settings.dhikrEnabled) {
                            Text("صيغة الذكر المختارة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CompanionDhikrCatalog.phrases.forEach { phrase ->
                                    val selected = settings.selectedDhikrPhraseId == phrase.id
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { companionViewModel.setSelectedDhikrPhrase(phrase.id) }
                                            .testTag("dhikr_phrase_${phrase.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                phrase.textAr,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (selected) {
                                                Icon(
                                                    Icons.Default.CheckCircle,
                                                    contentDescription = "محدد",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Text("التكرار كل", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(15, 30, 60, 120, 180).forEach { mins ->
                                    val selected = settings.dhikrIntervalMinutes == mins
                                    FilterChip(
                                        selected = selected,
                                        onClick = { companionViewModel.setDhikrInterval(mins) },
                                        label = {
                                            Text(
                                                if (mins < 60) "$mins د" else "${mins / 60} س"
                                            )
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("dhikr_interval_$mins")
                                    )
                                }
                            }

                            Text("أيام التفعيل", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            val weekDays = listOf(
                                Calendar.SATURDAY to "س",
                                Calendar.SUNDAY to "ح",
                                Calendar.MONDAY to "ن",
                                Calendar.TUESDAY to "ث",
                                Calendar.WEDNESDAY to "ر",
                                Calendar.THURSDAY to "خ",
                                Calendar.FRIDAY to "ج"
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                weekDays.forEach { (dayInt, label) ->
                                    val active = dayInt in settings.dhikrActiveDays
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (active) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceVariant
                                            )
                                            .clickable { companionViewModel.toggleDhikrWeekday(dayInt) }
                                    ) {
                                        Text(
                                            label,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            HourStepperRow(
                                label = "ساعات النشاط",
                                valueText = "${formatMinuteOfDay(settings.dhikrActiveStartMinute)} ← ${formatMinuteOfDay(settings.dhikrActiveEndMinute)}",
                                onMinus = {
                                    companionViewModel.setDhikrActiveHours(
                                        (settings.dhikrActiveStartMinute + 60) % 1440,
                                        settings.dhikrActiveEndMinute
                                    )
                                },
                                onPlus = {
                                    companionViewModel.setDhikrActiveHours(
                                        settings.dhikrActiveStartMinute,
                                        (settings.dhikrActiveEndMinute + 60) % 1440
                                    )
                                },
                                minusLabel = "البداية +١س",
                                plusLabel = "النهاية +١س"
                            )
                        }
                    }
                }
            }

            // Section B: Pre-Prayer Audio Reminders (15 minutes default)
            item {
                SanctuarySectionTitle(title = "ب) تنبيه ما قبل الصلاة (الافتراضي ١٥ دقيقة)")
                Spacer(modifier = Modifier.height(6.dp))
                SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تفعيل نداء ما قبل الصلاة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "ينبهك قبل دخول الوقت بـ ${settings.prePrayerLeadMinutes} دقيقة حسب حساب المواقيت الفعلي",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.prePrayerAudioEnabled,
                                onCheckedChange = { companionViewModel.setPrePrayerAudioEnabled(it) },
                                modifier = Modifier.testTag("pre_prayer_audio_switch")
                            )
                        }

                        if (settings.prePrayerAudioEnabled) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(10, 15, 20, 30).forEach { mins ->
                                    FilterChip(
                                        selected = settings.prePrayerLeadMinutes == mins,
                                        onClick = { companionViewModel.setPrePrayerLeadMinutes(mins) },
                                        label = { Text("قبل $mins د") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            PerPrayerChipRow(
                                map = settings.prePrayerPerPrayer,
                                onToggle = { key, enabled -> companionViewModel.togglePrePrayerFor(key, enabled) }
                            )
                        }
                    }
                }
            }

            // Section C: Post-Prayer Check-Ins (30 minutes default)
            item {
                SanctuarySectionTitle(title = "ج) متابعة ما بعد الصلاة (الافتراضي ٣٠ دقيقة)")
                Spacer(modifier = Modifier.height(6.dp))
                SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("سؤال المتابعة اللطيف بعد الصلاة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "يسألك بعد ${settings.postPrayerDelayMinutes} دقيقة: هل صليت؟ مع خيار التأجيل أو التخطي",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.postPrayerCheckInEnabled,
                                onCheckedChange = { companionViewModel.setPostPrayerCheckInEnabled(it) },
                                modifier = Modifier.testTag("post_prayer_checkin_switch")
                            )
                        }

                        if (settings.postPrayerCheckInEnabled) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(15, 20, 30, 45).forEach { mins ->
                                    FilterChip(
                                        selected = settings.postPrayerDelayMinutes == mins,
                                        onClick = { companionViewModel.setPostPrayerDelayMinutes(mins) },
                                        label = { Text("بعد $mins د") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "السماح بتأجيل واحد فقط («سأصلي بعد قليل»)",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = settings.maxDeferralsPerPrayer > 0,
                                    onCheckedChange = { companionViewModel.setAllowSingleDeferral(it) }
                                )
                            }

                            PerPrayerChipRow(
                                map = settings.postPrayerPerPrayer,
                                onToggle = { key, enabled -> companionViewModel.togglePostPrayerFor(key, enabled) }
                            )
                        }
                    }
                }
            }

            // Section D: Next-Prayer Preparation (30 minutes default)
            item {
                SanctuarySectionTitle(title = "د) التهيؤ للصلاة القادمة (الافتراضي ٣٠ دقيقة)")
                Spacer(modifier = Modifier.height(6.dp))
                SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تذكير الاستعداد قبل الصلاة التالية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "يظهر قبل الوقت بـ ${settings.nextPrayerPrepLeadMinutes} دقيقة ويعبر منتصف الليل تلقائيًا لصلاة الفجر",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.nextPrayerPrepEnabled,
                                onCheckedChange = { companionViewModel.setNextPrayerPrepEnabled(it) },
                                modifier = Modifier.testTag("next_prayer_prep_switch")
                            )
                        }
                        if (settings.nextPrayerPrepEnabled) {
                            PerPrayerChipRow(
                                map = settings.nextPrayerPrepPerPrayer,
                                onToggle = { key, enabled -> companionViewModel.toggleNextPrayerPrepFor(key, enabled) }
                            )
                        }
                    }
                }
            }

            // Section E: Daily Adhkar Schedules
            item {
                SanctuarySectionTitle(title = "هـ) مواعيد الأذكار اليومية")
                Spacer(modifier = Modifier.height(6.dp))
                SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val slots = settings.adhkarSlots()
                        slots.forEachIndexed { idx, slot ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(slot.titleAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        String.format(Locale.US, "%02d:%02d", slot.hour, slot.minute),
                                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = { companionViewModel.stepAdhkarSlotTime(slot.id, -30) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "تقديم ٣٠ دقيقة")
                                    }
                                    IconButton(
                                        onClick = { companionViewModel.stepAdhkarSlotTime(slot.id, 30) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "تأخير ٣٠ دقيقة")
                                    }
                                    Switch(
                                        checked = slot.enabled,
                                        onCheckedChange = { companionViewModel.setAdhkarSlotEnabled(slot.id, it) }
                                    )
                                }
                            }
                            if (idx < slots.lastIndex) {
                                SanctuaryHairlineDivider()
                            }
                        }
                    }
                }
            }

            // Section F: Audio Selection, Preview & Custom Import
            item {
                SanctuarySectionTitle(title = "و) اختيار الصوت والمعاينة")
                Spacer(modifier = Modifier.height(6.dp))
                SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Text(
                                buildString {
                                    append("حالة الملفات الصوتية: نغمة تنبيه النظام ")
                                    append(if (uiState.assetReport.systemNotificationToneAvailable) "متوفرة ✓" else "غير متوفرة")
                                    append(" • أصوات ما قبل الأذان المحفوظة: ")
                                    append(uiState.assetReport.cachedPrePrayerCount)
                                    append("/٥ • ملف ذكر مخصص من جهازك: ")
                                    append(if (uiState.assetReport.hasCustomDhikrAudio) "جاهز ✓" else "غير مضاف")
                                    append("\nملاحظة: التطبيق لا يتضمن تسجيلات صوتية مدمجة مسبقًا للأذكار داخل الحزمة؛ يمكنك استخدام نغمة النظام أو استيراد ملفك الصوتي المحلي.")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        DhikrAudioChoice.entries.forEach { choice ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { companionViewModel.setDhikrAudioChoice(choice) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = settings.dhikrAudioChoice == choice,
                                    onClick = { companionViewModel.setDhikrAudioChoice(choice) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(choice.labelAr, style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        Text("مستوى صوت التذكير (${(settings.reminderVolume * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = settings.reminderVolume,
                            onValueChange = { companionViewModel.setReminderVolume(it) },
                            valueRange = 0.2f..1.0f
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("احترام وضع الصامت / الاهتزاز في الهاتف", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Switch(
                                checked = settings.respectSilentMode,
                                onCheckedChange = { companionViewModel.setRespectSilentMode(it) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { companionViewModel.previewReminderAudio() },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("preview_reminder_audio_btn")
                            ) {
                                Icon(
                                    if (uiState.audioState.isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (uiState.audioState.isPlaying) "إيقاف المعاينة" else "معاينة الصوت")
                            }
                            OutlinedButton(
                                onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("import_dhikr_audio_btn")
                            ) {
                                Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("اختيار ملف")
                            }
                        }

                        if (uiState.assetReport.hasCustomDhikrAudio) {
                            TextButton(
                                onClick = { companionViewModel.deleteCustomDhikrAudio() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("حذف الملف الصوتي المخصص", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // 10-slot Real Audio Library
            item {
                CompanionAudioLibraryCard(
                    slots = uiState.audioSlots,
                    audioState = uiState.audioState,
                    onPreviewSlot = { companionViewModel.previewAudioForSlot(it) },
                    onPickFileForSlot = { slotId ->
                        pendingSlotImportId = slotId
                        slotAudioPickerLauncher.launch(arrayOf("audio/*"))
                    },
                    onDeleteSlotFile = { companionViewModel.deleteAudioForSlot(it) }
                )
            }

            // Section G: Quiet Hours
            item {
                SanctuarySectionTitle(title = "ز) ساعات الهدوء وعدم الإزعاج")
                Spacer(modifier = Modifier.height(6.dp))
                SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تفعيل ساعات الهدوء", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "تُمنع الأذكار الدورية ونغمات التذكير خلال فترة الهدوء المختارة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.quietHoursEnabled,
                                onCheckedChange = { companionViewModel.setQuietHoursEnabled(it) },
                                modifier = Modifier.testTag("quiet_hours_switch")
                            )
                        }

                        if (settings.quietHoursEnabled) {
                            HourStepperRow(
                                label = "فترة الهدوء",
                                valueText = "${formatMinuteOfDay(settings.quietStartMinute)} ← ${formatMinuteOfDay(settings.quietEndMinute)}",
                                onMinus = { companionViewModel.stepQuietStartHour(1) },
                                onPlus = { companionViewModel.stepQuietEndHour(1) },
                                minusLabel = "البداية +١س",
                                plusLabel = "النهاية +١س"
                            )
                        }
                    }
                }
            }

            // Section I & Upcoming Schedule Transparency
            item {
                SanctuarySectionTitle(title = "ح) سجل اليوم والتذكيرات القادمة")
                Spacer(modifier = Modifier.height(6.dp))
                SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val todaySummary = uiState.todaySummary
                        CompanionPrayer.entries.forEach { prayer ->
                            val status = todaySummary.perPrayerStatus[prayer.key] ?: PrayerCheckInStatus.UNCONFIRMED
                            val rec = uiState.runtimeState.historyByRecordKey["${todaySummary.dateKey}_${prayer.key}"]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    prayer.nameAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        status.labelAr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (status == PrayerCheckInStatus.USER_CONFIRMED) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (status == PrayerCheckInStatus.DEFERRED && rec?.snoozedUntilMillis != null) {
                                        TextButton(
                                            onClick = { companionViewModel.cancelDeferredFollowUp(todaySummary.dateKey, prayer.key) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("إلغاء التأجيل", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        SanctuaryHairlineDivider()
                        Text(
                            "أقرب التنبيهات المجدولة (${uiState.upcomingAlarmsPreview.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (uiState.upcomingAlarmsPreview.isEmpty()) {
                            Text(
                                "لا توجد تنبيهات قادمة مجدولة حاليًا ضمن الإعدادات الفعالة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.US) }
                            uiState.upcomingAlarmsPreview.take(5).forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        item.titleAr,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        timeFmt.format(Date(item.triggerAtMillis)),
                                        style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr),
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Field Diagnostics & Real Device Test Matrix
            item {
                SanctuarySectionTitle(title = "ط) التشخيص الميداني واختبار الجهاز")
                Spacer(modifier = Modifier.height(6.dp))
                CompanionFieldDiagnosticsCard(
                    diagnostics = uiState.diagnostics,
                    upcomingAlarms = uiState.upcomingAlarmsPreview,
                    realDeviceMatrix = uiState.realDeviceMatrix,
                    diagnosticReportText = companionViewModel.formatNonSensitiveDiagnosticReport(),
                    onRefreshAndReschedule = { companionViewModel.forceRescheduleAndRefreshDiagnostics() }
                )
            }
        }
    }
}

@Composable
private fun PerPrayerChipRow(
    map: Map<String, Boolean>,
    onToggle: (String, Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompanionPrayer.entries.forEach { prayer ->
            val enabled = map[prayer.key] ?: true
            SanctuaryFilterChip(
                label = prayer.nameAr,
                selected = enabled,
                onClick = { onToggle(prayer.key, !enabled) }
            )
        }
    }
}

@Composable
private fun HourStepperRow(
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    minusLabel: String,
    plusLabel: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Text(
                valueText,
                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onMinus,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Text(minusLabel)
            }
            OutlinedButton(
                onClick = onPlus,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Text(plusLabel)
            }
        }
    }
}

private fun formatMinuteOfDay(minuteOfDay: Int): String {
    val m = ((minuteOfDay % 1440) + 1440) % 1440
    return String.format(Locale.US, "%02d:%02d", m / 60, m % 60)
}
