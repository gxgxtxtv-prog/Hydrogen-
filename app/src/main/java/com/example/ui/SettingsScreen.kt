package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.AdhanCatalog
import com.example.domain.LocationHelper
import com.example.domain.PrayerCalculator
import com.example.ui.components.SanctuaryFilterChip
import com.example.ui.components.SanctuaryHairlineDivider
import com.example.ui.components.SanctuaryOutlinedGroup
import com.example.ui.components.SanctuaryScreenHeader
import com.example.ui.components.SanctuarySearchField
import com.example.ui.components.SanctuarySectionTitle
import com.example.ui.components.sanctuaryCanvasBackdrop
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.AmoledPureBlack
import com.example.ui.theme.AmoledGoldRadiant
import com.example.ui.theme.BgDarkWarm
import com.example.ui.theme.BgLightParchment
import com.example.ui.theme.LightDeepEmerald
import com.example.ui.theme.PremiumGreen
import com.example.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onOpenAdhanStudio: () -> Unit = {},
    onOpenReminderCenter: () -> Unit = {},
    settingsViewModel: SettingsViewModel = viewModel()
) {
    BackHandler(onBack = onNavigateBack)

    val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
    val selectedCity by settingsViewModel.selectedCity.collectAsStateWithLifecycle()
    val calcMethod by settingsViewModel.calcMethod.collectAsStateWithLifecycle()
    val notificationsEnabled by settingsViewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val preAdhanEnabled by settingsViewModel.preAdhanEnabled.collectAsStateWithLifecycle()
    val preAdhanMinutes by settingsViewModel.preAdhanMinutes.collectAsStateWithLifecycle()
    val selectedReciter by settingsViewModel.selectedReciter.collectAsStateWithLifecycle()
    val mushafSepiaDark by settingsViewModel.mushafSepiaDark.collectAsStateWithLifecycle()

    val isDetectingGps by settingsViewModel.isDetectingGps.collectAsStateWithLifecycle()
    val gpsFeedback by settingsViewModel.gpsFeedback.collectAsStateWithLifecycle()
    val backupFeedback by settingsViewModel.backupFeedback.collectAsStateWithLifecycle()
    val diagnostics by settingsViewModel.diagnostics.collectAsStateWithLifecycle()
    val isDownloadingFullQuran by settingsViewModel.isDownloadingFullQuran.collectAsStateWithLifecycle()

    var showCitySheet by rememberSaveable { mutableStateOf(false) }
    var citySearch by rememberSaveable { mutableStateOf("") }
    var notifFeedback by rememberSaveable { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) settingsViewModel.exportBackupToUri(uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) settingsViewModel.importBackupFromUri(uri)
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            settingsViewModel.detectLocationWithGps()
        }
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            settingsViewModel.setNotificationsEnabled(true)
            notifFeedback = "تم تفعيل تنبيهات الصلوات بنجاح"
        } else {
            settingsViewModel.setNotificationsEnabled(false)
            notifFeedback = "يرجى السماح بالإشعارات لتفعيل تنبيهات الأذان"
        }
    }

    val reciterOptions = listOf(
        "ar.husary" to "محمود خليل الحصري (المعلم — مرتل)",
        "ar.husarymujawwad" to "محمود خليل الحصري (المجود)",
        "ar.minshawi" to "محمد صديق المنشاوي (المرتل)",
        "ar.minshawimujawwad" to "محمد صديق المنشاوي (المجود)",
        "ar.alafasy" to "مشاري راشد العفاسي",
        "ar.abdulbasitmurattal" to "عبد الباسط عبد الصمد",
        "ar.mahermuaiqly" to "ماهر المعيقلي"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(sanctuaryCanvasBackdrop())
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 660.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .testTag("settings_list"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp)
        ) {
            item {
                SanctuaryScreenHeader(
                    title = "الإعدادات",
                    subtitle = "المظهر، المواقيت، والمصحف المصوّر",
                    onBackClick = onNavigateBack,
                    backTestTag = "settings_back_btn"
                )
            }

            // Theme Swatches Section
            item {
                SanctuarySectionTitle(title = "المظهر وراحة العين")
                Spacer(modifier = Modifier.height(8.dp))
                SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "أوضاع مخصصة لراحة العين: نهار مرمر دافئ للشاشات العادية، وليل زمردي مخملي أو AMOLED حالك",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val row1Themes = listOf(
                            Triple(0, "تلقائي", BgLightParchment to BgDarkWarm),
                            Triple(1, "نهاري مرمر", BgLightParchment to LightDeepEmerald)
                        )
                        val row2Themes = listOf(
                            Triple(2, "ليلي مخملي", BgDarkWarm to PremiumGreen),
                            Triple(3, "AMOLED حالك", AmoledPureBlack to AmoledGoldRadiant)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            row1Themes.forEach { (mode, label, colors) ->
                                ThemeSwatchButton(
                                    label = label,
                                    swatchBg = colors.first,
                                    swatchAccent = colors.second,
                                    selected = themeMode == mode,
                                    onClick = { settingsViewModel.setThemeMode(mode) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_mode_$mode")
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            row2Themes.forEach { (mode, label, colors) ->
                                ThemeSwatchButton(
                                    label = label,
                                    swatchBg = colors.first,
                                    swatchAccent = colors.second,
                                    selected = themeMode == mode,
                                    onClick = { settingsViewModel.setThemeMode(mode) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_mode_$mode")
                                )
                            }
                        }
                    }
                }
            }

            // Notifications & Pre-Adhan Section
            item {
                SanctuarySectionTitle(title = "الأذان والتنبيه المسبق")
                Spacer(modifier = Modifier.height(8.dp))
                SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تفعيل الأذان التلقائي المستمر", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "إشعار وصوت المؤذن تلقائيًا لكل صلاة وتحديث الجدول يوميًا",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = notificationsEnabled,
                                onCheckedChange = { wantEnable ->
                                    if (!wantEnable) {
                                        settingsViewModel.setNotificationsEnabled(false)
                                        notifFeedback = null
                                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            settingsViewModel.setNotificationsEnabled(true)
                                            notifFeedback = "تم تفعيل وجدولة تنبيهات الصلوات الخمس"
                                        } else {
                                            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    } else {
                                        settingsViewModel.setNotificationsEnabled(true)
                                        notifFeedback = "تم تفعيل وجدولة تنبيهات الصلوات الخمس"
                                    }
                                },
                                modifier = Modifier.testTag("notifications_switch")
                            )
                        }

                        SanctuaryHairlineDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تنبيه اقتراب الصلاة المسبق", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    if (preAdhanEnabled) "يظهر قبل دخول وقت الصلاة بـ $preAdhanMinutes دقيقة" else "معطّل حاليًا",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preAdhanEnabled,
                                onCheckedChange = { settingsViewModel.setPreAdhanEnabled(it) },
                                modifier = Modifier.testTag("settings_pre_adhan_switch")
                            )
                        }

                        if (preAdhanEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AdhanCatalog.preAdhanMinuteOptions.forEach { mins ->
                                    SanctuaryFilterChip(
                                        label = "قبل $mins د",
                                        selected = preAdhanMinutes == mins,
                                        onClick = { settingsViewModel.setPreAdhanMinutes(mins) }
                                    )
                                }
                            }
                        }

                        if (notifFeedback != null) {
                            Text(notifFeedback!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        settingsViewModel.sendTestPreAdhanNotification()
                                        notifFeedback = "جاري تجربة نداء اقتراب الصلاة القادمة..."
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("test_notification_btn")
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تجربة المسبق", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = onOpenAdhanStudio,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_open_adhan_studio_btn")
                            ) {
                                Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("استوديو الأذان والمؤذنين", maxLines = 1)
                            }
                        }

                        SanctuaryHairlineDivider()

                        FilledTonalButton(
                            onClick = onOpenReminderCenter,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_open_reminder_center_btn")
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("مركز التذكيرات الصوتية ورفيق الصلاة", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Location & Prayer Calculation
            item {
                SanctuarySectionTitle(title = "المدينة ومواقيت الصلاة")
                Spacer(modifier = Modifier.height(8.dp))
                SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("المدينة الحالية", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(selectedCity, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        if (LocationHelper.hasLocationPermission(context)) {
                                            settingsViewModel.detectLocationWithGps()
                                        } else {
                                            locationLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        }
                                    },
                                    enabled = !isDetectingGps,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_gps_btn")
                                ) {
                                    if (isDetectingGps) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Default.MyLocation, contentDescription = "تحديد الموقع تلقائيًا عبر GPS", modifier = Modifier.size(16.dp))
                                    }
                                }
                                Button(
                                    onClick = { showCitySheet = true },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("choose_city_btn")
                                ) {
                                    Text("تغيير")
                                }
                            }
                        }

                        if (gpsFeedback != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(gpsFeedback!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        SanctuaryHairlineDivider()
                        Spacer(modifier = Modifier.height(12.dp))

                        Text("طريقة الحساب", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        PrayerCalculator.calculationMethods.forEach { (id, title) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { settingsViewModel.setCalcMethod(id) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = calcMethod == id,
                                    onClick = { settingsViewModel.setCalcMethod(id) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(title, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            // Illustrated Mushaf Settings
            item {
                SanctuarySectionTitle(title = "المصحف المصوّر")
                Spacer(modifier = Modifier.height(8.dp))
                SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("الورق الليلي للمصحف المصوّر", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "تعتيم لطيف لصفحات المصحف المصوّر عند القراءة ليلاً",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = mushafSepiaDark,
                                onCheckedChange = { settingsViewModel.setMushafSepiaDark(it) },
                                modifier = Modifier.testTag("mushaf_night_switch")
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        SanctuaryHairlineDivider()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("القارئ الافتراضي لتلاوة الصفحات", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        reciterOptions.forEach { (id, name) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { settingsViewModel.setReciter(id) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedReciter == id,
                                    onClick = { settingsViewModel.setReciter(id) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(name, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            // General Home Screen Widgets
            item {
                SanctuarySectionTitle(title = "الويدجات العامة للشاشة الرئيسية")
                Spacer(modifier = Modifier.height(8.dp))
                SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                    HomeWidgetsShowcaseSection(modifier = Modifier.padding(16.dp))
                }
            }

            // Portable Backup, Restore & Ecosystem Health Diagnostics
            item {
                SanctuarySectionTitle(title = "النسخ الاحتياطي وصحة المنظومة")
                Spacer(modifier = Modifier.height(8.dp))
                SanctuaryOutlinedGroup(cornerRadius = 16.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "احفظ نسخة من إعدادات الأذان والمؤذنين وعلامات المصحف وخطة الختمة ومفضلة المكتبة واستعدها على أي جهاز.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { exportBackupLauncher.launch("hidayat_backup.json") },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("export_backup_btn")
                            ) {
                                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تصدير نسخة", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("import_backup_btn")
                            ) {
                                Icon(Icons.Default.DownloadForOffline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("استعادة نسخة", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (backupFeedback != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    backupFeedback!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        SanctuaryHairlineDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "الذخيرة المحلية وحالة الخوادم",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = { settingsViewModel.refreshDiagnostics() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("تحديث")
                            }
                        }

                        Text(
                            "المصحف المحفوظ: ${diagnostics.cachedMushafPages}/604 صفحة • آيات نصية: ${diagnostics.totalQuranAyahsCached} • مؤذنون: ${diagnostics.cachedMuezzinsCount} • كتب محفوظة: ${diagnostics.downloadedLibraryBooksCount} • دعاء الشعراوي: ${if (diagnostics.isShaarawyDuaCached) "جاهز أوفلاين ✓" else "بث/تحميل"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        diagnostics.apiSnapshots.take(4).forEach { snap ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    snap.displayNameAr,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    snap.state.arabicLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = { settingsViewModel.downloadFullQuranOfflinePack() },
                            enabled = !isDownloadingFullQuran && diagnostics.cachedMushafPages < 604,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("download_full_quran_btn")
                        ) {
                            if (isDownloadingFullQuran) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("جاري حفظ المصحف والتفسير أوفلاين...")
                            } else if (diagnostics.cachedMushafPages >= 604) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("المصحف والتفسير الميسر مكتمل أوفلاين (٦٠٤/٦٠٤)")
                            } else {
                                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تنزيل حزمة المصحف والتفسير أوفلاين (٦٠٤ صفحة)")
                            }
                        }

                        OutlinedButton(
                            onClick = { settingsViewModel.resetNetworkCircuits() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("reset_network_circuits_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إعادة تنشيط دوائر الاتصال بالخوادم")
                        }
                    }
                }
            }
        }
    }

    if (showCitySheet) {
        ModalBottomSheet(onDismissRequest = { showCitySheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Text(
                    "اختر المدينة",
                    fontFamily = AmiriFont,
                    fontSize = 24.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                SanctuarySearchField(
                    value = citySearch,
                    onValueChange = { citySearch = it },
                    placeholder = "ابحث عن مدينة أو دولة..."
                )
                Spacer(modifier = Modifier.height(12.dp))
                val filteredCities = remember(citySearch) {
                    if (citySearch.isBlank()) PrayerCalculator.curatedCities
                    else PrayerCalculator.curatedCities.filter {
                        it.nameAr.contains(citySearch) ||
                            it.countryAr.contains(citySearch) ||
                            it.nameEn.contains(citySearch, ignoreCase = true)
                    }
                }
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filteredCities) { city ->
                        ListItem(
                            headlineContent = { Text(city.nameAr, fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text(city.countryAr) },
                            trailingContent = {
                                if (city.nameAr == selectedCity) {
                                    Icon(Icons.Default.Check, contentDescription = "محدد", tint = MaterialTheme.colorScheme.primary)
                                }
                            },
                            modifier = Modifier.clickable {
                                settingsViewModel.selectCity(city)
                                showCitySheet = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeSwatchButton(
    label: String,
    swatchBg: Color,
    swatchAccent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(swatchBg)
                    .border(2.dp, swatchAccent, CircleShape)
            )
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
