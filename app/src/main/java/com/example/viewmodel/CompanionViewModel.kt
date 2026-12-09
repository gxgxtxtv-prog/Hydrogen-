package com.example.viewmodel

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.HidayatApplication
import com.example.domain.CompanionAudioLibrary
import com.example.domain.CompanionAudioSlotStatus
import com.example.domain.CompanionEventCoordinator
import com.example.domain.CompanionPrayer
import com.example.domain.CompanionRuntimeState
import com.example.domain.CompanionScheduleHelper
import com.example.domain.CompanionSettings
import com.example.domain.CompanionSurfaceEvent
import com.example.domain.DailyPrayerSummary
import com.example.domain.DhikrAudioChoice
import com.example.domain.LocationPrayerParams
import com.example.domain.PrayerCompanionEngine
import com.example.domain.PrayerOffsets
import com.example.domain.ScheduledCompanionAlarm
import com.example.domain.WeeklyPrayerSummary
import com.example.notifications.AndroidCompanionAlarmScheduler
import com.example.notifications.CompanionAudioAssetReport
import com.example.notifications.CompanionAudioManager
import com.example.notifications.CompanionAudioUiState
import com.example.notifications.CompanionNotificationHelper
import com.example.notifications.CompanionSchedulerCoordinator
import com.example.notifications.PrayerNotificationHelper
import com.example.widget.HidayatWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CompanionChannelDiagnostic(
    val channelId: String,
    val titleAr: String,
    val enabled: Boolean,
    val importanceLabelAr: String
)

data class RealDeviceScenarioSpec(
    val number: Int,
    val titleAr: String,
    val expectedBehaviorAr: String,
    val verificationChannelAr: String
)

data class CompanionDiagnosticsSnapshot(
    val deviceSummary: String = "",
    val notificationsAllowedAppWide: Boolean = true,
    val postNotificationsGranted: Boolean = true,
    val exactAlarmsAllowed: Boolean = true,
    val ignoringBatteryOptimizations: Boolean = false,
    val powerSaveModeOn: Boolean = false,
    val deviceIdleDozeOn: Boolean = false,
    val ringerModeLabelAr: String = "عادي",
    val callAudioActive: Boolean = false,
    val channelStates: List<CompanionChannelDiagnostic> = emptyList(),
    val lastExecutedEventType: String = "",
    val lastExecutedEventTitle: String = "",
    val lastExecutedAtMillis: Long = 0L,
    val lastExecutedOutcome: String = "",
    val lastSchedulingMode: String = "",
    val lastSchedulingUpdatedAtMillis: Long = 0L,
    val lastSchedulingError: String = "",
    val lastAudioError: String = "",
    val lastAudioEventAtMillis: Long = 0L
)

data class CompanionUiState(
    val settings: CompanionSettings = CompanionSettings(),
    val runtimeState: CompanionRuntimeState = CompanionRuntimeState(),
    val activeBanner: CompanionSurfaceEvent? = null,
    val todaySummary: DailyPrayerSummary = DailyPrayerSummary(
        dateKey = "",
        confirmedCount = 0,
        skippedCount = 0,
        deferredCount = 0,
        unconfirmedCount = 5
    ),
    val weeklySummary: WeeklyPrayerSummary = WeeklyPrayerSummary(
        days = emptyList(),
        totalConfirmedInWeek = 0
    ),
    val upcomingAlarmsPreview: List<ScheduledCompanionAlarm> = emptyList(),
    val feedbackMessage: String? = null,
    val audioState: CompanionAudioUiState = CompanionAudioUiState(),
    val assetReport: CompanionAudioAssetReport = CompanionAudioAssetReport(
        hasBundledSpokenDhikrAssets = false,
        hasCustomDhikrAudio = false,
        cachedPrePrayerCount = 0,
        systemNotificationToneAvailable = true
    ),
    val audioSlots: List<CompanionAudioSlotStatus> = emptyList(),
    val diagnostics: CompanionDiagnosticsSnapshot = CompanionDiagnosticsSnapshot(),
    val realDeviceMatrix: List<RealDeviceScenarioSpec> = defaultRealDeviceMatrix(),
    val hasNotificationPermission: Boolean = true,
    val canScheduleExactAlarms: Boolean = true
)

private fun defaultRealDeviceMatrix(): List<RealDeviceScenarioSpec> = listOf(
    RealDeviceScenarioSpec(
        number = 1,
        titleAr = "التطبيق مفتوح",
        expectedBehaviorAr = "ظهور بطاقة واحدة فقط للمتابعة أو التهيؤ حسب الأولوية دون تداخل أو طرد تفاعل المستخدم",
        verificationChannelAr = "قابل للتحقق في المعاينة والاختبار الآلي + التأكد البصري على جهاز فعلي"
    ),
    RealDeviceScenarioSpec(
        number = 2,
        titleAr = "التطبيق في الخلفية",
        expectedBehaviorAr = "وصول الإشعارات عبر BroadcastReceiver في الموعد المحدد مع صوت التذكير حسب الإعداد",
        verificationChannelAr = "يحتاج جهاز Android فعلي (Doze / Standby OEM)"
    ),
    RealDeviceScenarioSpec(
        number = 3,
        titleAr = "الشاشة مغلقة",
        expectedBehaviorAr = "استيقاظ المعالج مؤقتًا بـ PARTIAL_WAKE_LOCK لإصدار الإشعار والصوت ثم تحرير القفل فورًا",
        verificationChannelAr = "يحتاج جهاز Android فعلي"
    ),
    RealDeviceScenarioSpec(
        number = 4,
        titleAr = "Battery Saver مفعّل",
        expectedBehaviorAr = "تنبيهات الصلاة الدقيقة تعمل بـ setExactAndAllowWhileIdle (عند توفر الإذن) أو تتحول بسلام لـ setAndAllowWhileIdle",
        verificationChannelAr = "يحتاج جهاز Android فعلي"
    ),
    RealDeviceScenarioSpec(
        number = 5,
        titleAr = "وضع السكون العميق (Doze)",
        expectedBehaviorAr = "مؤقتات الصلاة تستخدم AllowWhileIdle؛ الأذكار الدورية مرنة وقد تتأخر ضمن نافذة صيانة Doze",
        verificationChannelAr = "يحتاج جهاز Android فعلي (أو adb dumpsys deviceidle)"
    ),
    RealDeviceScenarioSpec(
        number = 6,
        titleAr = "رفض صلاحية الإشعارات",
        expectedBehaviorAr = "عدم حدوث تعطل، وظهور تنبيه الحالة في المركز والتشخيص، واستمرار البانر الداخلي عند الفتح",
        verificationChannelAr = "مُختبر في Robolectric + للتحقق في إعدادات النظام"
    ),
    RealDeviceScenarioSpec(
        number = 7,
        titleAr = "عدم توفر صلاحية Exact Alarms",
        expectedBehaviorAr = "التحول التلقائي إلى setAndAllowWhileIdle دون SecurityException وإعادة الجدولة فور منح الصلاحية",
        verificationChannelAr = "مُختبر آليًا في Robolectric + لإعادة المنح على جهاز فعلي"
    ),
    RealDeviceScenarioSpec(
        number = 8,
        titleAr = "إعادة تشغيل الهاتف (Reboot)",
        expectedBehaviorAr = "استقبال BOOT_COMPLETED وإعادة جدولة جميع تنبيهات الرفيق تلقائيًا",
        verificationChannelAr = "Receiver مُختبر في Robolectric + يتطلب Reboot فعليًا"
    ),
    RealDeviceScenarioSpec(
        number = 9,
        titleAr = "تغيير المنطقة الزمنية",
        expectedBehaviorAr = "استقبال TIMEZONE_CHANGED وتحديث أوقات التنبيهات عبر منتصف الليل والمنطقة الجديدة",
        verificationChannelAr = "مُختبر في Unit/Robolectric + للتحقق مع تغيير توقيت النظام"
    ),
    RealDeviceScenarioSpec(
        number = 10,
        titleAr = "تعديل مواقيت الصلاة / الموقع / المذهب",
        expectedBehaviorAr = "إلغاء التنبيهات القديمة وإعادة الجدولة فورًا دون تكرار في RequestCodes",
        verificationChannelAr = "مُختبر آليًا عبر Preferences وCoordinators"
    ),
    RealDeviceScenarioSpec(
        number = 11,
        titleAr = "وجود مكالمة أو تشغيل صوت آخر / الأذان",
        expectedBehaviorAr = "عدم مقاطعة المكالمات أو الأذان، وطلب Transient May Duck مع تحرير AudioFocus بعد الانتهاء",
        verificationChannelAr = "حارس المكالمات والأذان مُختبر آليًا + اختبار سماعة على جهاز فعلي"
    ),
    RealDeviceScenarioSpec(
        number = 12,
        titleAr = "الضغط على تأكيد الصلاة من الإشعار",
        expectedBehaviorAr = "تسجيل USER_CONFIRMED، مزامنة Room، إغلاق الإشعار، ومنع المتابعة لنفس الصلاة حتى مع النقر المتكرر",
        verificationChannelAr = "المحرك وActionReceiver مختبران آليًا + ضغطة شريط الإشعارات على جهاز فعلي"
    )
)

class CompanionViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as HidayatApplication
    private val prefs = app.preferences

    private val _uiState = MutableStateFlow(CompanionUiState())
    val uiState: StateFlow<CompanionUiState> = _uiState.asStateFlow()

    private val recomputeMutex = Mutex()
    private var latestSettings: CompanionSettings = CompanionSettings()
    private var latestRuntime: CompanionRuntimeState = CompanionRuntimeState()
    private var latestParams: LocationPrayerParams = LocationPrayerParams()
    private var isUserInteractingWithBanner: Boolean = false
    private var cachedAudioSlots: List<CompanionAudioSlotStatus> = emptyList()
    private var cachedAssetReport: CompanionAudioAssetReport = CompanionAudioAssetReport(
        hasBundledSpokenDhikrAssets = false,
        hasCustomDhikrAudio = false,
        cachedPrePrayerCount = 0,
        systemNotificationToneAvailable = true
    )
    private var cachedDiagnostics: CompanionDiagnosticsSnapshot = CompanionDiagnosticsSnapshot()

    init {
        observeFlows()
        startTicker()
    }

    private fun observeFlows() {
        viewModelScope.launch {
            val baseLocFlow = combine(
                prefs.cityLat,
                prefs.cityLon,
                prefs.cityTz,
                prefs.calcMethod,
                prefs.asrMadhab
            ) { lat, lon, tz, method, madhab ->
                LocationPrayerParams(
                    lat = lat,
                    lon = lon,
                    tzOffsetHours = tz,
                    calcMethod = method,
                    asrMadhab = madhab,
                    offsets = PrayerOffsets()
                )
            }
            val fullParamsFlow = combine(baseLocFlow, prefs.prayerOffsets) { base, offsets ->
                base.copy(offsets = offsets)
            }

            combine(
                prefs.companionSettings,
                prefs.companionRuntimeState,
                fullParamsFlow,
                CompanionAudioManager.uiState
            ) { settings, runtime, params, audioState ->
                Quad(settings, runtime, params, audioState)
            }.collect { (settings, runtime, params, audioState) ->
                val runtimeTelemetryChanged = runtime.lastExecutedEventAtMillis != latestRuntime.lastExecutedEventAtMillis ||
                    runtime.lastSchedulingUpdatedAtMillis != latestRuntime.lastSchedulingUpdatedAtMillis ||
                    runtime.lastAudioEventAtMillis != latestRuntime.lastAudioEventAtMillis
                latestSettings = settings
                latestRuntime = runtime
                latestParams = params
                if (runtimeTelemetryChanged) {
                    cachedDiagnostics = withContext(Dispatchers.IO) {
                        buildDiagnosticsSnapshot(runtime, audioState)
                    }
                }
                recomputeState(audioState)
            }
        }
    }

    private fun startTicker() {
        viewModelScope.launch {
            _uiState.subscriptionCount
                .map { it > 0 }
                .distinctUntilChanged()
                .collectLatest { hasSubscribers ->
                    if (!hasSubscribers) return@collectLatest
                    while (true) {
                        recomputeState(CompanionAudioManager.uiState.value)
                        delay(computeNextRefreshDelayMillis())
                    }
                }
        }
    }

    private fun computeNextRefreshDelayMillis(): Long {
        val nowMillis = System.currentTimeMillis()
        val upcoming = _uiState.value.upcomingAlarmsPreview
        val nextTrigger = upcoming.firstOrNull { it.triggerAtMillis > nowMillis }?.triggerAtMillis
        return if (nextTrigger != null) {
            val delta = (nextTrigger - nowMillis).coerceAtLeast(15_000L)
            delta.coerceAtMost(5 * 60_000L)
        } else {
            5 * 60_000L
        }
    }

    fun refreshPermissionsAndAssets() {
        viewModelScope.launch {
            refreshPermissionsAndAssetsSuspend()
        }
    }

    private suspend fun refreshPermissionsAndAssetsSuspend() {
        val (exact, notif, report, slots, diag) = withContext(Dispatchers.IO) {
            CompanionNotificationHelper.ensureChannels(app)
            val exactPerm = AndroidCompanionAlarmScheduler(app).canScheduleExactAlarms()
            val notifPerm = PrayerNotificationHelper.hasNotificationPermission(app)
            val assetRep = CompanionAudioManager.getAudioAssetReport(app)
            val slotList = CompanionAudioManager.getSlotStatuses(app)
            val snapshot = buildDiagnosticsSnapshot(latestRuntime, CompanionAudioManager.uiState.value)
            Quintuple(exactPerm, notifPerm, assetRep, slotList, snapshot)
        }
        cachedAssetReport = report
        cachedAudioSlots = slots
        cachedDiagnostics = diag
        _uiState.update {
            it.copy(
                hasNotificationPermission = notif,
                canScheduleExactAlarms = exact,
                assetReport = report,
                audioSlots = slots,
                diagnostics = diag
            )
        }
    }

    fun forceRescheduleAndRefreshDiagnostics() {
        viewModelScope.launch {
            val nowMillis = System.currentTimeMillis()
            CompanionSchedulerCoordinator.rescheduleFromPreferences(app, nowMillis, force = true)
            refreshPermissionsAndAssetsSuspend()
            _uiState.update {
                it.copy(feedbackMessage = "تم تحديث جدول التنبيهات وفحص حالة النظام ✓")
            }
        }
    }

    private fun buildDiagnosticsSnapshot(
        runtime: CompanionRuntimeState,
        audioState: CompanionAudioUiState
    ): CompanionDiagnosticsSnapshot {
        val exact = AndroidCompanionAlarmScheduler(app).canScheduleExactAlarms()
        val postGranted = PrayerNotificationHelper.hasNotificationPermission(app)
        val appWideEnabled = NotificationManagerCompat.from(app).areNotificationsEnabled()
        val ignoringBattery = PrayerNotificationHelper.isIgnoringBatteryOptimizations(app)
        val pm = app.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val powerSave = pm?.isPowerSaveMode ?: false
        val dozeActive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pm?.isDeviceIdleMode ?: false
        } else {
            false
        }
        val am = app.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val ringerLabel = when (am?.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "صامت"
            AudioManager.RINGER_MODE_VIBRATE -> "اهتزاز"
            else -> "عادي"
        }
        val callActive = CompanionAudioManager.isCallOrVoiceActive(am)

        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val channels = listOf(
            CompanionNotificationHelper.CHANNEL_CHECKIN to "متابعة الصلاة",
            CompanionNotificationHelper.CHANNEL_PREP to "الاستعداد للصلاة",
            CompanionNotificationHelper.CHANNEL_DHIKR_AUDIO to "الأذكار الصوتية"
        ).map { (id, title) ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm != null) {
                val ch = nm.getNotificationChannel(id)
                val imp = ch?.importance ?: NotificationManager.IMPORTANCE_NONE
                val impLabel = when (imp) {
                    NotificationManager.IMPORTANCE_NONE -> "مغلقة من المستخدم"
                    NotificationManager.IMPORTANCE_MIN -> "منخفضة جدًا"
                    NotificationManager.IMPORTANCE_LOW -> "صامتة (Low)"
                    NotificationManager.IMPORTANCE_DEFAULT -> "عادية (Default)"
                    NotificationManager.IMPORTANCE_HIGH,
                    NotificationManager.IMPORTANCE_MAX -> "عالية (High)"
                    else -> "افتراضية"
                }
                CompanionChannelDiagnostic(
                    channelId = id,
                    titleAr = title,
                    enabled = imp != NotificationManager.IMPORTANCE_NONE,
                    importanceLabelAr = impLabel
                )
            } else {
                CompanionChannelDiagnostic(
                    channelId = id,
                    titleAr = title,
                    enabled = appWideEnabled,
                    importanceLabelAr = "مدارة على مستوى النظام"
                )
            }
        }

        val effectiveAudioErr = audioState.lastErrorMessage?.takeIf { it.isNotBlank() }
            ?: runtime.lastAudioError
        val deviceSummary = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) • ${Build.MANUFACTURER}"

        return CompanionDiagnosticsSnapshot(
            deviceSummary = deviceSummary,
            notificationsAllowedAppWide = appWideEnabled,
            postNotificationsGranted = postGranted,
            exactAlarmsAllowed = exact,
            ignoringBatteryOptimizations = ignoringBattery,
            powerSaveModeOn = powerSave,
            deviceIdleDozeOn = dozeActive,
            ringerModeLabelAr = ringerLabel,
            callAudioActive = callActive,
            channelStates = channels,
            lastExecutedEventType = runtime.lastExecutedEventType,
            lastExecutedEventTitle = runtime.lastExecutedEventTitle,
            lastExecutedAtMillis = runtime.lastExecutedEventAtMillis,
            lastExecutedOutcome = runtime.lastExecutedOutcome,
            lastSchedulingMode = runtime.lastSchedulingMode,
            lastSchedulingUpdatedAtMillis = runtime.lastSchedulingUpdatedAtMillis,
            lastSchedulingError = runtime.lastSchedulingError,
            lastAudioError = effectiveAudioErr,
            lastAudioEventAtMillis = runtime.lastAudioEventAtMillis
        )
    }

    fun formatNonSensitiveDiagnosticReport(): String {
        val st = _uiState.value
        val d = st.diagnostics
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        return buildString {
            appendLine("=== تشخيص رفيق الذكر والتنبيهات (خالي من البيانات الحساسة) ===")
            appendLine("البيئة: ${d.deviceSummary}")
            appendLine("الإشعارات العامة: ${if (d.notificationsAllowedAppWide && d.postNotificationsGranted) "مفعّلة" else "مقيدة/مرفوضة"}")
            appendLine("المنبّه الدقيق (Exact): ${if (d.exactAlarmsAllowed) "متاح" else "غير متاح (Inexact)"}")
            appendLine("استثناء البطارية: ${if (d.ignoringBatteryOptimizations) "نعم" else "لا"} • BatterySaver=${d.powerSaveModeOn} • Doze=${d.deviceIdleDozeOn}")
            appendLine("وضع الرنين: ${d.ringerModeLabelAr} • مكالمة نشطة=${d.callAudioActive}")
            appendLine("قنوات الإشعار: ${d.channelStates.joinToString(" | ") { "${it.titleAr}:${it.importanceLabelAr}" }}")
            appendLine("حالة الجدولة: ${d.lastSchedulingMode.ifBlank { "غير مسجل بعد" }}")
            if (d.lastSchedulingError.isNotBlank()) appendLine("آخر خطأ جدولة: ${d.lastSchedulingError}")
            appendLine("آخر حدث منفذ: ${d.lastExecutedEventTitle.ifBlank { "لا يوجد" }} (${d.lastExecutedOutcome.ifBlank { "-" }})")
            if (d.lastAudioError.isNotBlank()) appendLine("آخر ملاحظة/خطأ صوت: ${d.lastAudioError}")
            appendLine("المكتبة الصوتية الجاهزة: ${st.assetReport.readyDedicatedSlotCount}/${st.assetReport.totalLibrarySlotCount}")
            appendLine("التنبيهات القادمة (${st.upcomingAlarmsPreview.size}):")
            st.upcomingAlarmsPreview.take(8).forEach { alarm ->
                appendLine("- ${fmt.format(Date(alarm.triggerAtMillis))} | ${alarm.type.name} | ${alarm.deliveryPolicy.name}")
            }
        }
    }

    private suspend fun recomputeState(audioState: CompanionAudioUiState) = recomputeMutex.withLock {
        val settings = latestSettings
        val runtime = latestRuntime
        val params = latestParams
        val displayedBanner = _uiState.value.activeBanner
        val interacting = isUserInteractingWithBanner

        val computed = withContext(Dispatchers.Default) {
            val nowMillis = System.currentTimeMillis()
            val todayKey = CompanionScheduleHelper.formatDateKey(nowMillis)
            val banner = CompanionEventCoordinator.resolveActiveBanner(
                nowMillis = nowMillis,
                settings = settings,
                params = params,
                runtimeState = runtime,
                currentlyDisplayed = displayedBanner,
                isUserInteracting = interacting
            )
            val todaySummary = PrayerCompanionEngine.summarizeDay(todayKey, runtime)
            val weeklySummary = PrayerCompanionEngine.summarizeWeek(nowMillis, runtime)
            val upcoming = CompanionEventCoordinator.collectAllScheduledAlarms(
                nowMillis = nowMillis,
                settings = settings,
                params = params,
                runtimeState = runtime
            ).take(10)
            Quad(banner, todaySummary, weeklySummary, upcoming)
        }

        _uiState.update {
            it.copy(
                settings = settings,
                runtimeState = runtime,
                activeBanner = computed.first,
                todaySummary = computed.second,
                weeklySummary = computed.third,
                upcomingAlarmsPreview = computed.fourth,
                audioState = audioState,
                audioSlots = if (cachedAudioSlots.isEmpty()) it.audioSlots else cachedAudioSlots,
                assetReport = if (cachedAudioSlots.isEmpty()) it.assetReport else cachedAssetReport,
                diagnostics = cachedDiagnostics
            )
        }
    }

    fun setUserInteractingWithBanner(interacting: Boolean) {
        isUserInteractingWithBanner = interacting
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    fun confirmBannerPrayer(event: CompanionSurfaceEvent) {
        val prayer = CompanionPrayer.fromKey(event.prayerKey) ?: return
        isUserInteractingWithBanner = false
        viewModelScope.launch {
            val nowMillis = System.currentTimeMillis()
            prefs.updateCompanionRuntimeState { state ->
                val confirmed = PrayerCompanionEngine.confirmPrayer(
                    state = state,
                    dateKey = event.dateKey,
                    prayer = prayer,
                    prayerTimeMillis = event.prayerTimeMillis ?: nowMillis,
                    nowMillis = nowMillis,
                    dismissBannerKey = event.idempotencyKey
                )
                CompanionEventCoordinator.recordExecutionTelemetry(
                    state = confirmed,
                    eventType = "IN_APP_CONFIRM",
                    titleAr = "تأكيد صلاة ${prayer.nameAr}",
                    nowMillis = nowMillis,
                    outcomeAr = "تم تأكيد الصلاة داخل التطبيق ✓"
                )
            }
            CompanionNotificationHelper.syncRoomPrayerProgress(app, event.dateKey, prayer.key, true)
            CompanionSchedulerCoordinator.rescheduleFromPreferences(app, nowMillis)
            HidayatWidgetUpdater.updateAllWidgets(app)
            _uiState.update {
                it.copy(feedbackMessage = "تقبل الله منك صلاة ${prayer.nameAr} وبارك في وقتك ✓")
            }
        }
    }

    fun snoozeBannerPrayer(event: CompanionSurfaceEvent, minutes: Int) {
        val prayer = CompanionPrayer.fromKey(event.prayerKey) ?: return
        isUserInteractingWithBanner = false
        viewModelScope.launch {
            val nowMillis = System.currentTimeMillis()
            val settings = latestSettings
            prefs.updateCompanionRuntimeState { state ->
                val deferred = PrayerCompanionEngine.deferPrayer(
                    state = state,
                    dateKey = event.dateKey,
                    prayer = prayer,
                    prayerTimeMillis = event.prayerTimeMillis ?: nowMillis,
                    snoozeMinutes = minutes,
                    nowMillis = nowMillis,
                    settings = settings,
                    dismissBannerKey = event.idempotencyKey
                )
                CompanionEventCoordinator.recordExecutionTelemetry(
                    state = deferred,
                    eventType = "IN_APP_SNOOZE",
                    titleAr = "تأجيل متابعة ${prayer.nameAr}",
                    nowMillis = nowMillis,
                    outcomeAr = "تم التأجيل $minutes دقيقة"
                )
            }
            CompanionSchedulerCoordinator.rescheduleFromPreferences(app, nowMillis)
            _uiState.update {
                it.copy(feedbackMessage = "سيتم تذكيرك بصلاة ${prayer.nameAr} بعد $minutes دقيقة بإذن الله")
            }
        }
    }

    fun skipBannerPrayer(event: CompanionSurfaceEvent) {
        val prayer = CompanionPrayer.fromKey(event.prayerKey) ?: return
        isUserInteractingWithBanner = false
        viewModelScope.launch {
            val nowMillis = System.currentTimeMillis()
            prefs.updateCompanionRuntimeState { state ->
                PrayerCompanionEngine.skipPrayer(
                    state = state,
                    dateKey = event.dateKey,
                    prayer = prayer,
                    prayerTimeMillis = event.prayerTimeMillis ?: nowMillis,
                    nowMillis = nowMillis,
                    dismissBannerKey = event.idempotencyKey
                )
            }
            CompanionSchedulerCoordinator.rescheduleFromPreferences(app, nowMillis)
        }
    }

    fun dismissBanner(event: CompanionSurfaceEvent) {
        isUserInteractingWithBanner = false
        viewModelScope.launch {
            prefs.updateCompanionRuntimeState { state ->
                CompanionEventCoordinator.dismissBanner(state, event.idempotencyKey)
            }
        }
    }

    fun cancelDeferredFollowUp(dateKey: String, prayerKey: String) {
        val prayer = CompanionPrayer.fromKey(prayerKey) ?: return
        viewModelScope.launch {
            val nowMillis = System.currentTimeMillis()
            prefs.updateCompanionRuntimeState { state ->
                PrayerCompanionEngine.cancelDeferredFollowUp(state, dateKey, prayer, nowMillis)
            }
            CompanionSchedulerCoordinator.rescheduleFromPreferences(app, nowMillis)
            _uiState.update {
                it.copy(feedbackMessage = "تم إلغاء المتابعة المؤجلة لصلاة ${prayer.nameAr}")
            }
        }
    }

    fun updateSettings(transform: (CompanionSettings) -> CompanionSettings) {
        viewModelScope.launch {
            prefs.updateCompanionSettings(transform)
            CompanionSchedulerCoordinator.rescheduleFromPreferences(app)
            refreshPermissionsAndAssets()
        }
    }

    fun setMasterEnabled(enabled: Boolean) = updateSettings {
        it.copy(companionMasterEnabled = enabled)
    }

    fun setDhikrEnabled(enabled: Boolean) = updateSettings {
        it.copy(dhikrEnabled = enabled)
    }

    fun setDhikrInterval(minutes: Int) = updateSettings {
        it.copy(dhikrIntervalMinutes = minutes.coerceIn(15, 360))
    }

    fun setSelectedDhikrPhrase(phraseId: String) = updateSettings {
        it.copy(selectedDhikrPhraseId = phraseId)
    }

    fun setDhikrAudioChoice(choice: DhikrAudioChoice) = updateSettings {
        it.copy(dhikrAudioChoice = choice)
    }

    fun setDhikrActiveHours(startMinute: Int, endMinute: Int) = updateSettings {
        it.copy(
            dhikrActiveStartMinute = startMinute.coerceIn(0, 1439),
            dhikrActiveEndMinute = endMinute.coerceIn(0, 1439)
        )
    }

    fun toggleDhikrWeekday(dayOfWeek: Int) = updateSettings { s ->
        val next = s.dhikrActiveDays.toMutableSet()
        if (next.contains(dayOfWeek)) {
            if (next.size > 1) next.remove(dayOfWeek)
        } else {
            next.add(dayOfWeek)
        }
        s.copy(dhikrActiveDays = next)
    }

    fun setPrePrayerAudioEnabled(enabled: Boolean) = updateSettings {
        it.copy(prePrayerAudioEnabled = enabled)
    }

    fun setPrePrayerLeadMinutes(minutes: Int) = updateSettings {
        it.copy(prePrayerLeadMinutes = minutes.coerceIn(5, 45))
    }

    fun togglePrePrayerFor(prayerKey: String, enabled: Boolean) = updateSettings {
        it.copy(prePrayerPerPrayer = it.prePrayerPerPrayer + (prayerKey to enabled))
    }

    fun setPostPrayerCheckInEnabled(enabled: Boolean) = updateSettings {
        it.copy(postPrayerCheckInEnabled = enabled)
    }

    fun setPostPrayerDelayMinutes(minutes: Int) = updateSettings {
        it.copy(postPrayerDelayMinutes = minutes.coerceIn(10, 90))
    }

    fun setDefaultSnoozeMinutes(minutes: Int) = updateSettings {
        it.copy(defaultSnoozeMinutes = minutes.coerceIn(10, 15))
    }

    fun setAllowSingleDeferral(allow: Boolean) = updateSettings {
        it.copy(maxDeferralsPerPrayer = if (allow) 1 else 0)
    }

    fun togglePostPrayerFor(prayerKey: String, enabled: Boolean) = updateSettings {
        it.copy(postPrayerPerPrayer = it.postPrayerPerPrayer + (prayerKey to enabled))
    }

    fun setNextPrayerPrepEnabled(enabled: Boolean) = updateSettings {
        it.copy(nextPrayerPrepEnabled = enabled)
    }

    fun setNextPrayerPrepLeadMinutes(minutes: Int) = updateSettings {
        it.copy(nextPrayerPrepLeadMinutes = minutes.coerceIn(10, 60))
    }

    fun toggleNextPrayerPrepFor(prayerKey: String, enabled: Boolean) = updateSettings {
        it.copy(nextPrayerPrepPerPrayer = it.nextPrayerPrepPerPrayer + (prayerKey to enabled))
    }

    fun setAdhkarSlotEnabled(slotId: String, enabled: Boolean) = updateSettings { s ->
        when (slotId) {
            "morning_adhkar" -> s.copy(morningAdhkarEnabled = enabled)
            "evening_adhkar" -> s.copy(eveningAdhkarEnabled = enabled)
            "sleep_adhkar" -> s.copy(sleepAdhkarEnabled = enabled)
            else -> s
        }
    }

    fun stepAdhkarSlotTime(slotId: String, deltaMinutes: Int) = updateSettings { s ->
        fun wrap(cur: Int): Int = ((cur + deltaMinutes) % 1440 + 1440) % 1440
        when (slotId) {
            "morning_adhkar" -> s.copy(morningAdhkarMinuteOfDay = wrap(s.morningAdhkarMinuteOfDay))
            "evening_adhkar" -> s.copy(eveningAdhkarMinuteOfDay = wrap(s.eveningAdhkarMinuteOfDay))
            "sleep_adhkar" -> s.copy(sleepAdhkarMinuteOfDay = wrap(s.sleepAdhkarMinuteOfDay))
            else -> s
        }
    }

    fun setReminderVolume(volume: Float) = updateSettings {
        it.copy(reminderVolume = volume.coerceIn(0.1f, 1.0f))
    }

    fun setRespectSilentMode(respect: Boolean) = updateSettings {
        it.copy(respectSilentMode = respect)
    }

    fun setQuietHoursEnabled(enabled: Boolean) = updateSettings {
        it.copy(quietHoursEnabled = enabled)
    }

    fun stepQuietStartHour(deltaHours: Int) = updateSettings { s ->
        val curH = (s.quietStartMinute / 60)
        val nextH = ((curH + deltaHours) % 24 + 24) % 24
        s.copy(quietStartMinute = nextH * 60)
    }

    fun stepQuietEndHour(deltaHours: Int) = updateSettings { s ->
        val curH = (s.quietEndMinute / 60)
        val nextH = ((curH + deltaHours) % 24 + 24) % 24
        s.copy(quietEndMinute = nextH * 60)
    }

    fun pauseTemporarilyForHours(hours: Int) {
        val until = if (hours <= 0) 0L else System.currentTimeMillis() + hours * 3_600_000L
        updateSettings { it.copy(pauseUntilMillis = until) }
        _uiState.update {
            it.copy(
                feedbackMessage = if (hours <= 0) "تم استئناف التذكيرات فورًا ✓"
                else "تم إيقاف التذكيرات مؤقتًا لمدة $hours ساعة"
            )
        }
    }

    fun previewReminderAudio() {
        val settings = latestSettings
        if (CompanionAudioManager.uiState.value.isPlaying &&
            CompanionAudioManager.uiState.value.playingSlotId.isBlank()
        ) {
            CompanionAudioManager.stopAudio()
            return
        }
        val ok = CompanionAudioManager.playReminderAudio(
            context = app,
            settings = settings,
            label = "معاينة صوت التذكير",
            isPreview = true
        )
        if (!ok) {
            refreshPermissionsAndAssets()
        }
    }

    fun previewAudioForSlot(slotId: String) {
        val audioState = CompanionAudioManager.uiState.value
        if (audioState.isPlaying && audioState.playingSlotId == slotId) {
            CompanionAudioManager.stopAudio()
            return
        }
        val spec = CompanionAudioLibrary.findSlotById(slotId) ?: return
        val outcome = CompanionAudioManager.playReminderAudioWithOutcome(
            context = app,
            settings = latestSettings,
            prayerKey = spec.prayerKey.orEmpty(),
            label = spec.titleAr,
            isPreview = true,
            explicitSlotId = spec.id
        )
        _uiState.update { it.copy(feedbackMessage = outcome.statusMessage) }
        refreshPermissionsAndAssets()
    }

    fun importAudioForSlot(slotId: String, uri: Uri) {
        val spec = CompanionAudioLibrary.findSlotById(slotId) ?: return
        viewModelScope.launch {
            val res = CompanionAudioManager.importSlotAudio(app, slotId, uri)
            if (res.isSuccess) {
                prefs.updateCompanionSettings {
                    it.copy(
                        hasCustomDhikrAudio = true,
                        dhikrAudioChoice = DhikrAudioChoice.CACHED_OR_CUSTOM
                    )
                }
                refreshPermissionsAndAssets()
                _uiState.update {
                    it.copy(feedbackMessage = "تم حفظ التسجيل الصوتي لـ «${spec.titleAr}» بنجاح ✓")
                }
            } else {
                _uiState.update {
                    it.copy(feedbackMessage = res.exceptionOrNull()?.message ?: "تعذر استيراد الملف")
                }
            }
        }
    }

    fun deleteAudioForSlot(slotId: String) {
        val spec = CompanionAudioLibrary.findSlotById(slotId) ?: return
        CompanionAudioManager.deleteSlotAudio(app, slotId)
        refreshPermissionsAndAssets()
        _uiState.update {
            it.copy(feedbackMessage = "تمت إزالة التسجيل المخصص لـ «${spec.titleAr}»")
        }
    }

    fun stopAudio() {
        CompanionAudioManager.stopAudio()
    }

    fun importCustomDhikrAudio(uri: Uri) {
        viewModelScope.launch {
            val res = CompanionAudioManager.importCustomDhikrAudio(app, uri)
            if (res.isSuccess) {
                prefs.updateCompanionSettings {
                    it.copy(
                        hasCustomDhikrAudio = true,
                        dhikrAudioChoice = DhikrAudioChoice.CACHED_OR_CUSTOM
                    )
                }
                refreshPermissionsAndAssets()
                _uiState.update {
                    it.copy(feedbackMessage = "تم حفظ الملف الصوتي المخصص للتذكيرات ✓")
                }
            } else {
                _uiState.update {
                    it.copy(feedbackMessage = res.exceptionOrNull()?.message ?: "تعذر استيراد الملف")
                }
            }
        }
    }

    fun deleteCustomDhikrAudio() {
        CompanionAudioManager.deleteCustomDhikrAudio(app)
        updateSettings {
            it.copy(
                hasCustomDhikrAudio = false,
                dhikrAudioChoice = DhikrAudioChoice.SYSTEM_CHIME
            )
        }
        _uiState.update { it.copy(feedbackMessage = "تمت إزالة الملف الصوتي المخصص") }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
    private data class Quintuple<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)
}
