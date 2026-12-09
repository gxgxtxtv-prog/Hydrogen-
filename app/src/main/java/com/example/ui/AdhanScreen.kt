package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.AdhanCatalog
import com.example.ui.components.SanctuaryOrbButton
import com.example.ui.components.SanctuaryScreenHeader
import com.example.ui.components.SanctuarySegmentItem
import com.example.ui.components.SanctuarySegmentedBar
import com.example.ui.components.SanctuarySurfaceCard
import com.example.ui.components.islamicGeometricWatermark
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.components.sanctuaryEnterTransition
import com.example.ui.components.sanctuaryExitTransition
import com.example.ui.theme.AmiriFont
import com.example.viewmodel.AdhanPrayerCardItem
import com.example.viewmodel.AdhanUiState
import com.example.viewmodel.AdhanViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdhanScreen(
    onNavigateBack: (() -> Unit)? = null,
    onOpenCityPicker: () -> Unit,
    onOpenQibla: (() -> Unit)? = null,
    adhanViewModel: AdhanViewModel = viewModel()
) {
    if (onNavigateBack != null) {
        BackHandler(onBack = onNavigateBack)
    }

    val uiState by adhanViewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0: Today, 1: Studio, 2: Monthly
    var pickerPrayerKey by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCustomMuezzinUriStr by rememberSaveable { mutableStateOf<String?>(null) }
    var customMuezzinNameInput by rememberSaveable { mutableStateOf("") }
    val pickerPrayerItem = pickerPrayerKey?.let { key -> uiState.prayers.firstOrNull { it.key == key } }
    val pendingCustomMuezzinUri = pendingCustomMuezzinUriStr?.let { runCatching { Uri.parse(it) }.getOrNull() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        adhanViewModel.refreshPermissionsAndCache()
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            adhanViewModel.setNotificationsEnabled(true)
        }
        adhanViewModel.refreshPermissionsAndCache()
    }

    val locationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            adhanViewModel.detectLocationWithGps()
        }
    }

    val preAdhanAudioPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            adhanViewModel.importPreAdhanAudio(uiState.selectedTestPreAdhanPrayer, uri)
        }
    }

    val customMuezzinPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            pendingCustomMuezzinUriStr = uri.toString()
            customMuezzinNameInput = ""
        }
    }

    fun triggerGpsDetection() {
        if (com.example.domain.LocationHelper.hasLocationPermission(context)) {
            adhanViewModel.detectLocationWithGps()
        } else {
            locationPermLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.16f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            // Luxury Sanctuary Header with Circular Action Orbs
            SanctuaryScreenHeader(
                title = "الأذان والمواقيت",
                subtitle = "${uiState.cityName} • ${if (uiState.asrMadhab == 1) "العصر: الحنفي" else "العصر: الجمهور"}",
                onBackClick = onNavigateBack,
                backTestTag = "adhan_back_btn",
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                if (onOpenQibla != null) {
                    SanctuaryOrbButton(
                        icon = Icons.Default.Explore,
                        contentDescription = "اتجاه القبلة",
                        onClick = onOpenQibla,
                        testTag = "adhan_open_qibla_btn"
                    )
                }
                SanctuaryOrbButton(
                    icon = Icons.Default.MyLocation,
                    contentDescription = "تحديد الموقع عبر GPS",
                    isLoading = uiState.isDetectingLocation,
                    onClick = { if (!uiState.isDetectingLocation) triggerGpsDetection() },
                    testTag = "adhan_gps_btn"
                )
                SanctuaryOrbButton(
                    icon = Icons.Default.LocationOn,
                    contentDescription = "تغيير المدينة",
                    tint = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenCityPicker,
                    testTag = "adhan_city_picker_btn"
                )
                SanctuaryOrbButton(
                    icon = if (uiState.playbackState.isPlaying) Icons.Default.StopCircle else Icons.Default.Campaign,
                    contentDescription = if (uiState.playbackState.isPlaying) "إيقاف الأذان" else "تجربة الأذان",
                    tint = if (uiState.playbackState.isPlaying) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    onClick = {
                        if (uiState.playbackState.isPlaying) adhanViewModel.stopAdhanAudio()
                        else adhanViewModel.testLiveAdhan()
                    },
                    testTag = "adhan_topbar_test_btn"
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (uiState.locationFeedback != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        uiState.locationFeedback!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = uiState.playbackState.isPlaying || uiState.playbackState.errorMessage != null,
                enter = sanctuaryEnterTransition(),
                exit = sanctuaryExitTransition()
            ) {
                LiveAdhanPlayingBanner(
                    uiState = uiState,
                    onStop = { adhanViewModel.stopAdhanAudio() }
                )
            }

            // Milled Capsule 3-Tab Switcher
            SanctuarySegmentedBar(
                items = listOf(
                    SanctuarySegmentItem(0, "أوقات اليوم", Icons.Default.Schedule, "adhan_tab_today"),
                    SanctuarySegmentItem(1, "استوديو الأذان", Icons.Default.GraphicEq, "adhan_tab_studio"),
                    SanctuarySegmentItem(2, "الشهري", Icons.Default.CalendarMonth, "adhan_tab_monthly")
                ),
                selected = selectedTab,
                onSelect = { selectedTab = it },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            when (selectedTab) {
                0 -> AdhanTodayTab(
                    uiState = uiState,
                    clockStateFlow = adhanViewModel.clockState,
                    onDetectGps = { triggerGpsDetection() },
                    onCycleAlertMode = { adhanViewModel.cyclePrayerAlertMode(it) },
                    onOpenPrayerMuezzinPicker = { item -> pickerPrayerKey = item.key },
                    onToggleDone = { adhanViewModel.togglePrayerDone(it) },
                    onTogglePhrase = { adhanViewModel.togglePhraseResponded(it) },
                    onToggleDua = { adhanViewModel.toggleDuaCompleted() },
                    onResetResponder = { adhanViewModel.resetResponderChecklist() },
                    onToggleLiveTest = {
                        if (uiState.playbackState.isPlaying) adhanViewModel.stopAdhanAudio()
                        else adhanViewModel.testLiveAdhan()
                    },
                    onOpenStudio = { selectedTab = 1 }
                )

                1 -> AdhanStudioTab(
                    uiState = uiState,
                    onToggleMaster = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.hasNotificationPermission) {
                            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            adhanViewModel.setNotificationsEnabled(enable)
                        }
                    },
                    onToggleOverlayPopup = { adhanViewModel.setAdhanOverlayEnabled(it) },
                    onTestInstantOverlay = { adhanViewModel.testInstantOverlayPopup() },
                    onDetectGps = { triggerGpsDetection() },
                    onRequestNotificationPerm = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onOpenExactAlarmSettings = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                )
                            }
                        }
                    },
                    onOpenFullScreenIntentSettings = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                )
                            }.onFailure { runCatching { context.startActivity(fallback) } }
                        }
                    },
                    onOpenOverlaySettings = {
                        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                            )
                        }.onFailure { runCatching { context.startActivity(fallback) } }
                    },
                    onOpenBatteryOptimizationSettings = {
                        val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                    Uri.parse("package:${context.packageName}")
                                )
                            )
                        }.onFailure { runCatching { context.startActivity(fallback) } }
                    },
                    onSelectMuezzin = { adhanViewModel.selectMuezzin(it) },
                    onPreviewMuezzin = { adhanViewModel.previewMuezzin(it) },
                    onDownloadMuezzin = { adhanViewModel.downloadMuezzin(it) },
                    onDeleteCachedMuezzin = { adhanViewModel.deleteCachedMuezzin(it) },
                    onImportCustomMuezzin = { customMuezzinPickerLauncher.launch(arrayOf("audio/*")) },
                    onSyncVerifiedCatalog = { adhanViewModel.syncVerifiedCatalog() },
                    onPreloadTop10 = { adhanViewModel.preloadTop10Voices(true) },
                    onDownloadAllVerified = { adhanViewModel.downloadAllVerifiedVoices() },
                    onSearchQueryChange = { adhanViewModel.updateMuezzinSearch(it) },
                    onSelectRegion = { adhanViewModel.selectMuezzinRegion(it) },
                    onTestLiveAdhan = { adhanViewModel.testLiveAdhan() },
                    onPlayShaarawyDua = { adhanViewModel.playShaarawyDuaNow() },
                    onDownloadShaarawyDua = { adhanViewModel.downloadShaarawyDua() },
                    onSelectPreAdhanPrayer = { adhanViewModel.selectTestPreAdhanPrayer(it) },
                    onTestPreAdhanReminder = { adhanViewModel.testPreAdhanReminder(it) },
                    onFetchPreAdhanFromArchive = { adhanViewModel.fetchPreAdhanAudioFromArchive(it) },
                    onImportPreAdhanAudio = { prayerKey ->
                        adhanViewModel.selectTestPreAdhanPrayer(prayerKey)
                        preAdhanAudioPickerLauncher.launch(arrayOf("audio/*"))
                    },
                    onDeletePreAdhanAudio = { adhanViewModel.deletePreAdhanAudio(it) },
                    onStopAudio = { adhanViewModel.stopAdhanAudio() },
                    onSetPreAdhanEnabled = { adhanViewModel.setPreAdhanEnabled(it) },
                    onSetPreAdhan = { adhanViewModel.setPreAdhanMinutes(it) },
                    onSetIqama = { adhanViewModel.setIqamaMinutes(it) },
                    onSetAsrMadhab = { adhanViewModel.setAsrMadhab(it) },
                    onSetCalcMethod = { adhanViewModel.setCalcMethod(it) },
                    onSetVolume = { adhanViewModel.setAdhanVolume(it) },
                    onSetRespectSilent = { adhanViewModel.setRespectSilentMode(it) },
                    onSetAdhanDuaEnabled = { adhanViewModel.setAdhanDuaEnabled(it) },
                    onAdjustOffset = { key, delta -> adhanViewModel.adjustOffset(key, delta) },
                    onResetOffsets = { adhanViewModel.resetOffsets() }
                )

                else -> AdhanMonthlyTab(uiState = uiState)
            }
        }
    }

    pickerPrayerItem?.let { targetPrayer ->
        PerPrayerMuezzinPickerSheet(
            prayer = targetPrayer,
            uiState = uiState,
            onAssignMuezzin = { muezzinId ->
                adhanViewModel.setPrayerMuezzin(targetPrayer.key, muezzinId)
                pickerPrayerKey = null
            },
            onPreview = { voice -> adhanViewModel.previewMuezzin(voice) },
            onDismiss = { pickerPrayerKey = null }
        )
    }

    pendingCustomMuezzinUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingCustomMuezzinUriStr = null },
            title = { Text("تسمية صوت المؤذن المخصص", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "أدخل اسم المؤذن أو المسجد ليظهر بهذا الاسم في القائمة ويمكنك تعيينه لأي صلاة.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = customMuezzinNameInput,
                        onValueChange = { customMuezzinNameInput = it },
                        placeholder = { Text("مثال: الشيخ الحصري - أذان المغرب") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        adhanViewModel.importCustomMuezzinAudio(
                            name = customMuezzinNameInput.ifBlank { "مؤذن مخصص" },
                            uri = uri
                        )
                        pendingCustomMuezzinUriStr = null
                    }
                ) {
                    Text("حفظ وتعيين")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCustomMuezzinUriStr = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun LiveAdhanPlayingBanner(
    uiState: AdhanUiState,
    onStop: () -> Unit
) {
    val playback = uiState.playbackState

    SanctuarySurfaceCard(
        cornerRadius = 22.dp,
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
        emphasis = 1.45f,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                AdhanWaveBars(
                    isPlaying = playback.isPlaying,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        "${playback.prayerName} • ${playback.sourceLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        when {
                            playback.errorMessage != null -> playback.errorMessage
                            playback.isBuffering -> "جاري تجهيز صوت ${playback.muezzinName}..."
                            else -> playback.muezzinName
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = if (playback.errorMessage != null) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (playback.isPlaying) {
                Button(
                    onClick = onStop,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("adhan_stop_audio_btn")
                ) {
                    Text("إيقاف", color = Color.White, fontWeight = FontWeight.Bold)
                }
            } else if (playback.errorMessage != null) {
                IconButton(
                    onClick = onStop,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("adhan_dismiss_error_btn")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق التنبيه")
                }
            }
        }
    }
}

@Composable
private fun AdhanWaveBars(
    isPlaying: Boolean,
    color: Color
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val barStates: Triple<State<Float>, State<Float>, State<Float>>? = if (isPlaying && !reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "adhanWave")
        val b1 = infiniteTransition.animateFloat(
            initialValue = 0.35f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "b1"
        )
        val b2 = infiniteTransition.animateFloat(
            initialValue = 0.9f, targetValue = 0.3f,
            animationSpec = infiniteRepeatable(tween(510), RepeatMode.Reverse), label = "b2"
        )
        val b3 = infiniteTransition.animateFloat(
            initialValue = 0.45f, targetValue = 0.95f,
            animationSpec = infiniteRepeatable(tween(370), RepeatMode.Reverse), label = "b3"
        )
        Triple(b1, b2, b3)
    } else {
        null
    }

    Canvas(modifier = Modifier.size(width = 18.dp, height = 22.dp)) {
        val barW = 4.dp.toPx()
        val gap = 3.dp.toPx()
        val rad = 2.dp.toPx()
        val f1 = barStates?.first?.value ?: if (isPlaying) 0.55f else 0.35f
        val f2 = barStates?.second?.value ?: if (isPlaying) 0.85f else 0.50f
        val f3 = barStates?.third?.value ?: if (isPlaying) 0.65f else 0.35f
        val fracs = floatArrayOf(f1, f2, f3)
        for (i in fracs.indices) {
            val h = (size.height * fracs[i]).coerceAtLeast(3.dp.toPx())
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (barW + gap), size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(rad, rad)
            )
        }
    }
}
