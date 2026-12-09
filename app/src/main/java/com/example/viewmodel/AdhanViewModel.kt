package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.HidayatApplication
import com.example.data.PrayerProgress
import com.example.data.remote.IslamicNetworkClient
import com.example.domain.AdhanCacheManager
import com.example.domain.AdhanCatalog
import com.example.domain.AdhanCatalogRepository
import com.example.domain.DailyPrayerSchedule
import com.example.domain.LocationHelper
import com.example.domain.MonthlyPrayerDay
import com.example.domain.MuezzinRegion
import com.example.domain.MuezzinVoice
import com.example.domain.PreAdhanAudioManager
import com.example.domain.PrayerAlertMode
import com.example.domain.PrayerCalculator
import com.example.domain.PrayerOffsets
import com.example.domain.SacredTimeWindows
import com.example.notifications.PrayerAlarmScheduler
import com.example.notifications.PrayerNotificationHelper
import com.example.service.AdhanAudioService
import com.example.service.AdhanPlaybackBus
import com.example.service.AdhanPlaybackState
import com.example.widget.HidayatWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class AdhanPrayerCardItem(
    val key: String,
    val nameAr: String,
    val timeFormatted: String,
    val iqamaTimeFormatted: String?,
    val preReminderTimeFormatted: String?,
    val minutesOfDay: Int,
    val offsetMinutes: Int,
    val alertMode: PrayerAlertMode,
    val assignedMuezzinId: String,
    val assignedMuezzinName: String,
    val isCustomMuezzinAssigned: Boolean,
    val isNext: Boolean,
    val isPassed: Boolean,
    val isTrackable: Boolean,
    val isDone: Boolean
)

data class AdhanClockState(
    val countdownText: String = "00:00:00",
    val windowProgressFraction: Float = 0f,
    val isApproachingPrayer: Boolean = false,
    val activeIqamaPrayerName: String? = null,
    val iqamaCountdownText: String? = null
)

data class AdhanUiState(
    val cityName: String = "مكة المكرمة",
    val hijriDate: String = "",
    val gregorianDate: String = "",
    val calcMethod: Int = 0,
    val asrMadhab: Int = 0,
    val nextPrayerKey: String = "fajr",
    val nextPrayerName: String = "الفجر",
    val nextPrayerTime: String = "",
    val nextPreAdhanTime: String = "",
    val countdownText: String = "00:00:00",
    val windowProgressFraction: Float = 0f,
    val isApproachingPrayer: Boolean = false,
    val activeIqamaPrayerName: String? = null,
    val iqamaCountdownText: String? = null,
    val prayers: List<AdhanPrayerCardItem> = emptyList(),
    val sacredWindows: SacredTimeWindows? = null,
    val monthlyDays: List<MonthlyPrayerDay> = emptyList(),
    val notificationsEnabled: Boolean = true,
    val preAdhanEnabled: Boolean = true,
    val adhanOverlayEnabled: Boolean = true,
    val hasNotificationPermission: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val canUseFullScreenIntent: Boolean = true,
    val canDrawOverlays: Boolean = false,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val isDeviceMediaMuted: Boolean = false,
    val isDeviceAlarmMuted: Boolean = false,
    val isDetectingLocation: Boolean = false,
    val locationFeedback: String? = null,
    val muezzinId: String = "alafasy",
    val perPrayerMuezzins: Map<String, String> = emptyMap(),
    val allMuezzins: List<MuezzinVoice> = AdhanCatalog.curatedMuezzins,
    val isSyncingArchiveCatalog: Boolean = false,
    val preAdhanMinutes: Int = 10,
    val iqamaMinutes: Int = 15,
    val adhanVolume: Float = 0.90f,
    val respectSilentMode: Boolean = true,
    val adhanDuaEnabled: Boolean = false,
    val isShaarawyDuaCached: Boolean = false,
    val isDownloadingShaarawyDua: Boolean = false,
    val shaarawyStatusMessage: String? = null,
    val preAdhanReadyPrayers: Set<String> = emptySet(),
    val selectedTestPreAdhanPrayer: String = "fajr",
    val fetchingPreAdhanPrayerKey: String? = null,
    val preAdhanActionStatus: String? = null,
    val offsets: PrayerOffsets = PrayerOffsets(),
    val cachedVoiceIds: Set<String> = emptySet(),
    val cachedTop10Count: Int = 0,
    val isPreloadingTop10: Boolean = false,
    val isDownloadingAll: Boolean = false,
    val batchDownloadStatus: String? = null,
    val downloadingVoiceId: String? = null,
    val downloadFeedback: String? = null,
    val muezzinSearchQuery: String = "",
    val selectedRegion: MuezzinRegion = MuezzinRegion.ALL,
    val playbackState: AdhanPlaybackState = AdhanPlaybackState(),
    val respondedPhraseIds: Set<Int> = emptySet(),
    val isDuaCompletedToday: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class AdhanViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as HidayatApplication
    private val dao = app.database.hidayatDao()
    private val prefs = app.preferences

    private val _uiState = MutableStateFlow(AdhanUiState())
    val uiState: StateFlow<AdhanUiState> = _uiState.asStateFlow()

    private val _clockState = MutableStateFlow(AdhanClockState())
    val clockState: StateFlow<AdhanClockState> = _clockState.asStateFlow()

    private val currentDateKeyFlow = MutableStateFlow(todayKey())
    private var currentSchedule: DailyPrayerSchedule? = null
    private var currentProgress: PrayerProgress = PrayerProgress(date = todayKey())
    private var lastConfig: FullAdhanConfig? = null
    private var cachedDayKey: String = ""
    private var cachedDatesPair: Pair<String, String> = "" to ""
    private var cachedSacredKey: String = ""
    private var cachedSacredWindows: SacredTimeWindows? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            AdhanCatalogRepository.loadPersistedIndex(app)
            refreshPermissionsAndCacheSync()
        }
        observeSettingsAndProgress()
        observePlaybackBus()
        startTicker()
    }

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun refreshPermissionsAndCache() {
        viewModelScope.launch(Dispatchers.IO) {
            refreshPermissionsAndCacheSync()
        }
    }

    private fun refreshPermissionsAndCacheSync() {
        val am = app.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val mediaVol = am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 1
        val alarmVol = am?.getStreamVolume(AudioManager.STREAM_ALARM) ?: 1
        val hasNotifPerm = PrayerNotificationHelper.hasNotificationPermission(app)
        val canExact = PrayerAlarmScheduler.canScheduleExact(app)
        val canFsi = PrayerNotificationHelper.canUseFullScreenIntent(app)
        val canOverlay = PrayerNotificationHelper.canDrawOverlays(app)
        val ignoringBattery = PrayerNotificationHelper.isIgnoringBatteryOptimizations(app)
        val allMuezzins = AdhanCatalog.muezzins
        val cachedVoices = AdhanCacheManager.getCachedVoiceIds(app)
        val cachedTop10 = AdhanCacheManager.getCachedTop10Count(app)
        val shaarawyCached = AdhanCacheManager.getCachedShaarawyDuaFile(app) != null
        val preAdhanReady = PreAdhanAudioManager.getReadyPrayerKeys(app)

        _uiState.update {
            it.copy(
                hasNotificationPermission = hasNotifPerm,
                canScheduleExactAlarms = canExact,
                canUseFullScreenIntent = canFsi,
                canDrawOverlays = canOverlay,
                isIgnoringBatteryOptimizations = ignoringBattery,
                allMuezzins = allMuezzins,
                cachedVoiceIds = cachedVoices,
                cachedTop10Count = cachedTop10,
                isShaarawyDuaCached = shaarawyCached,
                preAdhanReadyPrayers = preAdhanReady,
                isDeviceMediaMuted = mediaVol == 0,
                isDeviceAlarmMuted = alarmVol == 0
            )
        }
    }

    fun syncVerifiedCatalog() {
        if (_uiState.value.isSyncingArchiveCatalog) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingArchiveCatalog = true, downloadFeedback = "جاري جلب قائمة المؤذنين الحقيقية من الأرشيف...") }
            val totalResolved = AdhanCatalogRepository.syncVerifiedArchiveCatalog(app)
            refreshPermissionsAndCache()
            _uiState.update {
                it.copy(
                    isSyncingArchiveCatalog = false,
                    downloadFeedback = if (totalResolved > 0) {
                        "تم تحديث الأرشيف الحقيقي بنجاح ($totalResolved تسجيل مؤذن فريد ومطابق)"
                    } else {
                        "تعذر تحديث الأرشيف الآن؛ تحقق من اتصال الإنترنت"
                    }
                )
            }
            recomputeLiveClock()
        }
    }

    fun detectLocationWithGps() {
        if (_uiState.value.isDetectingLocation) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDetectingLocation = true, locationFeedback = "جاري التقاط موقعك بدقة عبر GPS...") }
            val resolved = LocationHelper.fetchAccurateCurrentLocation(app)
            _uiState.update { it.copy(isDetectingLocation = false) }
            if (resolved != null) {
                prefs.setCityLocation(
                    resolved.cityNameAr,
                    resolved.latitude,
                    resolved.longitude,
                    resolved.tzOffsetHours,
                    resolved.recommendedMethod
                )
                PrayerAlarmScheduler.rescheduleFromPreferences(app)
                HidayatWidgetUpdater.updateAllWidgets(app)
                _uiState.update {
                    it.copy(
                        locationFeedback = String.format(
                            Locale.US,
                            "تم ضبط الموقع بدقة: %s (±%.0f م)",
                            resolved.cityNameAr,
                            resolved.accuracyMeters
                        )
                    )
                }
            } else {
                val msg = if (!LocationHelper.isLocationServiceEnabled(app)) {
                    "خدمة الموقع GPS مغلقة في الجهاز — يرجى تشغيلها ثم المحاولة"
                } else {
                    "تعذر التقاط إشارة GPS الآن؛ جرب الخروج لمكان مكشوف أو اختر المدينة يدويًا"
                }
                _uiState.update { it.copy(locationFeedback = msg) }
            }
        }
    }

    fun preloadTop10Voices(userInitiated: Boolean = true) {
        if (_uiState.value.isPreloadingTop10 || _uiState.value.isDownloadingAll) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isPreloadingTop10 = true,
                    batchDownloadStatus = if (userInitiated) "جاري تنزيل الأصوات الأصلية الموثّقة..." else null
                )
            }
            val count = AdhanCacheManager.precacheTop10(app) { done, total ->
                _uiState.update {
                    it.copy(
                        allMuezzins = AdhanCatalog.muezzins,
                        cachedVoiceIds = AdhanCacheManager.getCachedVoiceIds(app),
                        cachedTop10Count = done,
                        batchDownloadStatus = if (userInitiated) "تم تجهيز $done من $total أصوات مؤذنين أصلية" else null
                    )
                }
            }
            val total = AdhanCatalog.top10Muezzins.size.coerceAtLeast(1)
            _uiState.update {
                it.copy(
                    isPreloadingTop10 = false,
                    allMuezzins = AdhanCatalog.muezzins,
                    cachedVoiceIds = AdhanCacheManager.getCachedVoiceIds(app),
                    cachedTop10Count = AdhanCacheManager.getCachedTop10Count(app),
                    batchDownloadStatus = if (userInitiated) {
                        if (count >= total) "تم تنزيل $count من $total أصوات أصلية للعمل أوفلاين ✓"
                        else "تم تنزيل $count من $total أصوات (تحقق من الاتصال لاستكمال الباقي)"
                    } else null
                )
            }
        }
    }

    fun downloadAllVerifiedVoices() {
        if (_uiState.value.isDownloadingAll || _uiState.value.isPreloadingTop10) return
        viewModelScope.launch {
            val downloadable = AdhanCatalog.muezzins.filter { !it.isCustomImported && it.streamUrl.isNotBlank() }
            if (downloadable.isEmpty()) {
                _uiState.update { it.copy(batchDownloadStatus = "اضغط تحديث الأرشيف الحقيقي أولًا لاكتشاف الروابط") }
                return@launch
            }
            _uiState.update {
                it.copy(
                    isDownloadingAll = true,
                    batchDownloadStatus = "جاري تنزيل المكتبة الموثّقة (٠ / ${downloadable.size})..."
                )
            }
            var ready = 0
            downloadable.forEach { voice ->
                if (AdhanCacheManager.getCachedFile(app, voice.id) != null) {
                    ready++
                } else {
                    val res = AdhanCacheManager.downloadVoice(app, voice)
                    if (res.isSuccess) ready++
                }
                _uiState.update {
                    it.copy(
                        cachedVoiceIds = AdhanCacheManager.getCachedVoiceIds(app),
                        cachedTop10Count = AdhanCacheManager.getCachedTop10Count(app),
                        batchDownloadStatus = "تم تنزيل $ready من ${downloadable.size} مؤذنًا حقيقيًا..."
                    )
                }
            }
            _uiState.update {
                it.copy(
                    isDownloadingAll = false,
                    batchDownloadStatus = "جاهز أوفلاين: $ready من ${downloadable.size} تسجيل أذان حقيقي ✓"
                )
            }
        }
    }

    private fun observePlaybackBus() {
        viewModelScope.launch {
            AdhanPlaybackBus.state.collect { playback ->
                _uiState.update { it.copy(playbackState = playback) }
            }
        }
    }

    private fun observeSettingsAndProgress() {
        viewModelScope.launch {
            val locationFlow = combine(
                prefs.selectedCity,
                prefs.cityLat,
                prefs.cityLon,
                prefs.cityTz,
                prefs.calcMethod
            ) { city, lat, lon, tz, method ->
                BaseLoc(city, lat, lon, tz, method)
            }

            val tuningFlow = combine(
                prefs.asrMadhab,
                prefs.prayerOffsets,
                prefs.preAdhanEnabled,
                prefs.preAdhanMinutes,
                prefs.iqamaMinutes
            ) { madhab, offsets, preEnabled, preMin, iqamaMin ->
                AdhanTuning(madhab, offsets, preEnabled, preMin, iqamaMin)
            }

            val audioFlow = combine(
                prefs.notificationsEnabled,
                prefs.muezzinId,
                prefs.adhanVolume,
                prefs.respectSilentMode,
                prefs.adhanDuaEnabled,
                prefs.adhanOverlayEnabled
            ) { arr: Array<Any> ->
                AdhanAudioPrefs(
                    notificationsEnabled = arr[0] as Boolean,
                    muezzinId = arr[1] as String,
                    volume = arr[2] as Float,
                    respectSilent = arr[3] as Boolean,
                    duaEnabled = arr[4] as Boolean,
                    overlayEnabled = arr[5] as Boolean
                )
            }

            combine(
                combine(locationFlow, tuningFlow, audioFlow) { loc, tuning, audio ->
                    Triple(loc, tuning, audio)
                },
                prefs.prayerAlertModes,
                prefs.perPrayerMuezzins,
                currentDateKeyFlow
            ) { (loc, tuning, audio), modes, perPrayerVoices, _ ->
                FullAdhanConfig(loc, tuning, audio, modes, perPrayerVoices)
            }.collectLatest { cfg ->
                lastConfig = cfg
                val (schedule, monthly) = withContext(Dispatchers.Default) {
                    val cal = Calendar.getInstance()
                    val year = cal.get(Calendar.YEAR)
                    val month = cal.get(Calendar.MONTH) + 1
                    val day = cal.get(Calendar.DAY_OF_MONTH)

                    val daily = PrayerCalculator.calculate(
                        year = year,
                        month = month,
                        day = day,
                        lat = cfg.loc.lat,
                        lon = cfg.loc.lon,
                        tzOffsetHours = cfg.loc.tz,
                        method = cfg.loc.method,
                        asrMadhab = cfg.tuning.madhab,
                        offsets = cfg.tuning.offsets
                    )
                    val monthList = PrayerCalculator.calculateMonthlySchedule(
                        year = year,
                        month = month,
                        lat = cfg.loc.lat,
                        lon = cfg.loc.lon,
                        tzOffsetHours = cfg.loc.tz,
                        method = cfg.loc.method,
                        asrMadhab = cfg.tuning.madhab,
                        offsets = cfg.tuning.offsets
                    )
                    daily to monthList
                }
                currentSchedule = schedule

                _uiState.update {
                    it.copy(
                        cityName = cfg.loc.city,
                        calcMethod = cfg.loc.method,
                        asrMadhab = cfg.tuning.madhab,
                        offsets = cfg.tuning.offsets,
                        preAdhanEnabled = cfg.tuning.preAdhanEnabled,
                        preAdhanMinutes = cfg.tuning.preAdhanMinutes,
                        iqamaMinutes = cfg.tuning.iqamaMinutes,
                        notificationsEnabled = cfg.audio.notificationsEnabled,
                        adhanOverlayEnabled = cfg.audio.overlayEnabled,
                        muezzinId = cfg.audio.muezzinId,
                        perPrayerMuezzins = cfg.perPrayerMuezzins,
                        adhanVolume = cfg.audio.volume,
                        respectSilentMode = cfg.audio.respectSilent,
                        adhanDuaEnabled = cfg.audio.duaEnabled,
                        monthlyDays = monthly
                    )
                }

                recomputeLiveClock()
                launch {
                    trySyncAladhanWithOffsets(cfg)
                }
                PrayerAlarmScheduler.rescheduleFromPreferences(app)
            }
        }

        viewModelScope.launch {
            currentDateKeyFlow.flatMapLatest { today ->
                dao.getPrayerProgressForDate(today).map { today to it }
            }.collect { (today, progress) ->
                currentProgress = progress ?: PrayerProgress(date = today)
                recomputeLiveClock()
            }
        }
    }

    private suspend fun trySyncAladhanWithOffsets(cfg: FullAdhanConfig) {
        val base = app.repository.syncAladhanIfStale(
            lat = cfg.loc.lat,
            lon = cfg.loc.lon,
            method = cfg.loc.method,
            school = cfg.tuning.madhab,
            city = cfg.loc.city
        ) ?: return
        currentSchedule = base.withOffsets(cfg.tuning.offsets)
        recomputeLiveClock()
    }

    private fun startTicker() {
        viewModelScope.launch {
            combine(_uiState.subscriptionCount, _clockState.subscriptionCount) { a, b ->
                (a + b) > 0
            }
                .distinctUntilChanged()
                .collectLatest { active ->
                    if (!active) return@collectLatest
                    while (true) {
                        recomputeLiveClock()
                        delay(1000L)
                    }
                }
        }
    }

    private fun recomputeLiveClock() {
        val schedule = currentSchedule ?: return
        val cfg = lastConfig
        val cal = Calendar.getInstance()
        val nowSeconds = cal.get(Calendar.HOUR_OF_DAY) * 3600 +
            cal.get(Calendar.MINUTE) * 60 +
            cal.get(Calendar.SECOND)
        val isFriday = cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY

        val entries = listOf(
            Triple("fajr", "الفجر", schedule.fajrMinutes),
            Triple("sunrise", "الشروق", schedule.sunriseMinutes),
            Triple("dhuhr", "الظهر", schedule.dhuhrMinutes),
            Triple("asr", "العصر", schedule.asrMinutes),
            Triple("maghrib", "المغرب", schedule.maghribMinutes),
            Triple("isha", "العشاء", schedule.ishaMinutes)
        )

        val nextIdx = entries.indexOfFirst { it.third * 60 > nowSeconds }
        val nextEntry = if (nextIdx >= 0) entries[nextIdx] else entries.first()
        val prevEntry = if (nextIdx > 0) entries[nextIdx - 1] else entries.last()

        val secondsRemaining = if (nextIdx >= 0) {
            (nextEntry.third * 60) - nowSeconds
        } else {
            (24 * 3600 - nowSeconds) + (nextEntry.third * 60)
        }

        val totalWindowSeconds = if (nextIdx > 0) {
            ((nextEntry.third - prevEntry.third) * 60).coerceAtLeast(1)
        } else {
            (((24 * 60 - entries.last().third) + entries.first().third) * 60).coerceAtLeast(1)
        }
        val elapsedInWindow = (totalWindowSeconds - secondsRemaining).coerceAtLeast(0)
        val windowFraction = (elapsedInWindow.toFloat() / totalWindowSeconds.toFloat()).coerceIn(0f, 1f)

        val preEnabled = cfg?.tuning?.preAdhanEnabled ?: true
        val preMinutes = cfg?.tuning?.preAdhanMinutes ?: 10
        val nextObligatory = if (nextEntry.first == "sunrise") entries[2] else nextEntry
        val nextPreTime = if (preEnabled && preMinutes > 0) {
            schedule.formatTime(nextObligatory.third - preMinutes)
        } else {
            "معطل"
        }
        val approaching = preEnabled && preMinutes > 0 && nextEntry.first != "sunrise" && secondsRemaining <= preMinutes * 60

        val iqamaMin = cfg?.tuning?.iqamaMinutes ?: 15
        var activeIqamaPrayer: String? = null
        var iqamaCountdown: String? = null
        entries.filter { it.first != "sunrise" }.forEach { (_, pName, pMins) ->
            val startSec = pMins * 60
            val iqamaEndSec = startSec + iqamaMin * 60
            if (nowSeconds in startSec until iqamaEndSec) {
                val rem = iqamaEndSec - nowSeconds
                activeIqamaPrayer = pName
                iqamaCountdown = String.format(Locale.US, "%02d:%02d", rem / 60, rem % 60)
            }
        }

        val h = secondsRemaining / 3600
        val m = (secondsRemaining % 3600) / 60
        val s = secondsRemaining % 60
        val countdownStr = String.format(Locale.US, "%02d:%02d:%02d", h, m, s)

        val modes = cfg?.perPrayerModes ?: emptyMap()
        val perMuezzins = cfg?.perPrayerMuezzins ?: emptyMap()
        val globalMuezzin = cfg?.audio?.muezzinId ?: "alafasy"
        val offsets = cfg?.tuning?.offsets ?: PrayerOffsets()
        val prog = currentProgress

        val cards = entries.map { (key, name, mins) ->
            val offset = when (key) {
                "fajr" -> offsets.fajr
                "sunrise" -> offsets.sunrise
                "dhuhr" -> offsets.dhuhr
                "asr" -> offsets.asr
                "maghrib" -> offsets.maghrib
                "isha" -> offsets.isha
                else -> 0
            }
            val defaultMode = if (key == "sunrise") PrayerAlertMode.SILENT.code else PrayerAlertMode.FULL_ADHAN.code
            val mode = PrayerAlertMode.fromCode(modes[key] ?: defaultMode)
            val customMuezzinId = perMuezzins[key]?.takeIf { it.isNotBlank() }
            val effectiveMuezzinId = customMuezzinId ?: globalMuezzin
            val effectiveMuezzinName = AdhanCatalog.findMuezzin(effectiveMuezzinId).nameAr
            val isDone = when (key) {
                "fajr" -> prog.fajrDone
                "dhuhr" -> prog.dhuhrDone
                "asr" -> prog.asrDone
                "maghrib" -> prog.maghribDone
                "isha" -> prog.ishaDone
                else -> false
            }
            AdhanPrayerCardItem(
                key = key,
                nameAr = name,
                timeFormatted = schedule.formatTime(mins),
                iqamaTimeFormatted = if (key != "sunrise") schedule.formatTime(mins + iqamaMin) else null,
                preReminderTimeFormatted = if (key != "sunrise" && preEnabled && preMinutes > 0) schedule.formatTime(mins - preMinutes) else null,
                minutesOfDay = mins,
                offsetMinutes = offset,
                alertMode = mode,
                assignedMuezzinId = effectiveMuezzinId,
                assignedMuezzinName = effectiveMuezzinName,
                isCustomMuezzinAssigned = customMuezzinId != null,
                isNext = key == nextEntry.first,
                isPassed = mins * 60 <= nowSeconds,
                isTrackable = key != "sunrise",
                isDone = isDone
            )
        }

        val dayKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
        if (dayKey != cachedDayKey) {
            cachedDayKey = dayKey
            cachedDatesPair = PrayerCalculator.getFormattedDates()
            val realDateKey = todayKey()
            if (currentDateKeyFlow.value != realDateKey) {
                currentDateKeyFlow.value = realDateKey
            }
        }
        val (hijri, greg) = cachedDatesPair

        val sacredKey = "$schedule|$isFriday"
        if (sacredKey != cachedSacredKey || cachedSacredWindows == null) {
            cachedSacredKey = sacredKey
            cachedSacredWindows = PrayerCalculator.calculateSacredWindows(schedule, isFriday)
        }
        val sacred = cachedSacredWindows!!

        _clockState.value = AdhanClockState(
            countdownText = countdownStr,
            windowProgressFraction = windowFraction,
            isApproachingPrayer = approaching,
            activeIqamaPrayerName = activeIqamaPrayer,
            iqamaCountdownText = iqamaCountdown
        )

        val nextTimeFormatted = schedule.formatTime(nextEntry.third)
        _uiState.update { state ->
            if (state.hijriDate == hijri &&
                state.gregorianDate == greg &&
                state.nextPrayerKey == nextEntry.first &&
                state.nextPrayerName == nextEntry.second &&
                state.nextPrayerTime == nextTimeFormatted &&
                state.nextPreAdhanTime == nextPreTime &&
                state.prayers == cards &&
                state.sacredWindows == sacred
            ) {
                state
            } else {
                state.copy(
                    hijriDate = hijri,
                    gregorianDate = greg,
                    nextPrayerKey = nextEntry.first,
                    nextPrayerName = nextEntry.second,
                    nextPrayerTime = nextTimeFormatted,
                    nextPreAdhanTime = nextPreTime,
                    prayers = cards,
                    sacredWindows = sacred
                )
            }
        }
    }

    // Actions
    fun updateMuezzinSearch(query: String) {
        _uiState.update { it.copy(muezzinSearchQuery = query) }
    }

    fun selectMuezzinRegion(region: MuezzinRegion) {
        _uiState.update { it.copy(selectedRegion = region) }
    }

    fun previewMuezzin(voice: MuezzinVoice) {
        val current = _uiState.value.playbackState
        if (current.isPlaying && current.activeVoiceId == voice.id) {
            stopAdhanAudio()
            return
        }
        refreshPermissionsAndCache()
        AdhanAudioService.startAdhan(
            context = app,
            prayerName = "معاينة صوت المؤذن",
            prayerTime = voice.mosqueAr,
            muezzinId = voice.id,
            alertMode = PrayerAlertMode.FULL_ADHAN.code,
            volume = _uiState.value.adhanVolume,
            respectSilentMode = false,
            isPreview = true,
            playDuaAfterAdhan = _uiState.value.adhanDuaEnabled,
            showOverlay = false
        )
    }

    fun testLiveAdhan() {
        val state = _uiState.value
        val activePrayer = state.prayers.firstOrNull { it.key == state.nextPrayerKey && it.isTrackable }
            ?: state.prayers.firstOrNull { it.isTrackable }
        val targetMuezzin = activePrayer?.assignedMuezzinId ?: state.muezzinId
        refreshPermissionsAndCache()
        AdhanAudioService.startAdhan(
            context = app,
            prayerName = activePrayer?.nameAr ?: state.nextPrayerName,
            prayerTime = activePrayer?.timeFormatted ?: state.nextPrayerTime,
            muezzinId = targetMuezzin,
            alertMode = PrayerAlertMode.FULL_ADHAN.code,
            volume = state.adhanVolume,
            respectSilentMode = false,
            isPreview = true,
            playDuaAfterAdhan = state.adhanDuaEnabled,
            showOverlay = false,
            prayerKey = activePrayer?.key ?: state.nextPrayerKey
        )
    }

    fun testInstantOverlayPopup() {
        val state = _uiState.value
        val activePrayer = state.prayers.firstOrNull { it.key == state.nextPrayerKey && it.isTrackable }
            ?: state.prayers.firstOrNull { it.isTrackable }
        val targetMuezzin = activePrayer?.assignedMuezzinId ?: state.muezzinId
        refreshPermissionsAndCache()
        AdhanAudioService.startAdhan(
            context = app,
            prayerName = activePrayer?.nameAr ?: state.nextPrayerName,
            prayerTime = activePrayer?.timeFormatted ?: state.nextPrayerTime,
            muezzinId = targetMuezzin,
            alertMode = PrayerAlertMode.FULL_ADHAN.code,
            volume = state.adhanVolume,
            respectSilentMode = false,
            isPreview = true,
            playDuaAfterAdhan = state.adhanDuaEnabled,
            showOverlay = true,
            prayerKey = activePrayer?.key ?: state.nextPrayerKey
        )
    }

    fun playShaarawyDuaNow() {
        val state = _uiState.value
        if (state.playbackState.isPlaying && state.playbackState.isPlayingDua) {
            stopAdhanAudio()
            return
        }
        AdhanAudioService.startShaarawyDua(
            context = app,
            prayerName = state.nextPrayerName,
            volume = state.adhanVolume
        )
    }

    fun downloadShaarawyDua() {
        if (_uiState.value.isDownloadingShaarawyDua) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingShaarawyDua = true,
                    shaarawyStatusMessage = "جاري جلب دعاء الشيخ الشعراوي من الأرشيف..."
                )
            }
            val res = AdhanCacheManager.precacheShaarawyDua(app)
            refreshPermissionsAndCache()
            _uiState.update {
                it.copy(
                    isDownloadingShaarawyDua = false,
                    shaarawyStatusMessage = if (res.isSuccess) {
                        "تم تنزيل وحفظ دعاء الشيخ الشعراوي أوفلاين بنجاح ✓"
                    } else {
                        res.exceptionOrNull()?.message ?: "تعذر تنزيل الدعاء حاليًا"
                    }
                )
            }
        }
    }

    fun dismissAfterAdhanDuaCard() {
        AdhanPlaybackBus.dismissAfterAdhanDuaCard()
    }

    fun selectTestPreAdhanPrayer(prayerKey: String) {
        _uiState.update { it.copy(selectedTestPreAdhanPrayer = prayerKey) }
    }

    fun testPreAdhanReminder(prayerKey: String = _uiState.value.selectedTestPreAdhanPrayer) {
        val state = _uiState.value
        val validKey = if (prayerKey == "sunrise") "dhuhr" else prayerKey
        val prayerItem = state.prayers.firstOrNull { it.key == validKey }
        val pName = prayerItem?.nameAr ?: AdhanCatalog.obligatoryPrayers.firstOrNull { it.first == validKey }?.second ?: "الظهر"
        val pTime = prayerItem?.timeFormatted ?: state.nextPrayerTime
        val mins = state.preAdhanMinutes.coerceAtLeast(1)

        AdhanAudioService.startPreAdhanReminder(
            context = app,
            prayerKey = validKey,
            prayerName = pName,
            prayerTime = pTime,
            preMinutes = mins,
            volume = state.adhanVolume,
            respectSilentMode = false,
            isPreview = true,
            showOverlay = true
        )
    }

    fun fetchPreAdhanAudioFromArchive(prayerKey: String) {
        if (_uiState.value.fetchingPreAdhanPrayerKey != null) return
        viewModelScope.launch {
            val phrase = PreAdhanAudioManager.displayAnnouncementForPrayer(prayerKey, prayerKey)
            _uiState.update {
                it.copy(
                    fetchingPreAdhanPrayerKey = prayerKey,
                    preAdhanActionStatus = "جاري البحث في الأرشيف عن صوت بشري لـ «$phrase»..."
                )
            }
            val res = PreAdhanAudioManager.fetchHumanAudioFromArchive(app, prayerKey)
            refreshPermissionsAndCache()
            _uiState.update {
                it.copy(
                    fetchingPreAdhanPrayerKey = null,
                    preAdhanActionStatus = if (res.isSuccess) {
                        "تم حفظ صوت «$phrase» أوفلاين بنجاح ✓"
                    } else {
                        res.exceptionOrNull()?.message ?: "لم يُعثر على ملف مطابق في الأرشيف"
                    }
                )
            }
        }
    }

    fun importPreAdhanAudio(prayerKey: String, uri: Uri) {
        viewModelScope.launch {
            val res = PreAdhanAudioManager.importCustomAudio(app, prayerKey, uri)
            refreshPermissionsAndCache()
            val phrase = PreAdhanAudioManager.displayAnnouncementForPrayer(prayerKey, prayerKey)
            _uiState.update {
                it.copy(
                    preAdhanActionStatus = if (res.isSuccess) {
                        "تم ربط الملف الصوتي البشري بـ «$phrase» بنجاح ✓"
                    } else {
                        res.exceptionOrNull()?.message ?: "تعذر استيراد الملف"
                    }
                )
            }
        }
    }

    fun deletePreAdhanAudio(prayerKey: String) {
        PreAdhanAudioManager.deleteAudioForPrayer(app, prayerKey)
        refreshPermissionsAndCache()
        _uiState.update { it.copy(preAdhanActionStatus = "تمت إزالة الملف المخصص لهذه الصلاة") }
    }

    fun importCustomMuezzinAudio(name: String, uri: Uri) {
        viewModelScope.launch {
            val res = AdhanCatalogRepository.importCustomMuezzinAudio(app, name, uri)
            refreshPermissionsAndCache()
            res.onSuccess { voice ->
                prefs.setMuezzinId(voice.id)
                _uiState.update { it.copy(downloadFeedback = "تمت إضافة واختيار: ${voice.nameAr} ✓") }
            }.onFailure { err ->
                _uiState.update { it.copy(downloadFeedback = err.message ?: "تعذر استيراد الصوت") }
            }
        }
    }

    fun stopAdhanAudio() {
        AdhanAudioService.stopAdhan(app)
    }

    fun selectMuezzin(id: String) {
        viewModelScope.launch {
            prefs.setMuezzinId(id)
        }
    }

    fun setPrayerMuezzin(prayerKey: String, muezzinId: String) {
        viewModelScope.launch {
            prefs.setPrayerMuezzin(prayerKey, muezzinId)
            val label = if (muezzinId.isBlank()) "المؤذن الافتراضي العام" else AdhanCatalog.findMuezzin(muezzinId).nameAr
            val prayerAr = AdhanCatalog.prayerOrder.firstOrNull { it.first == prayerKey }?.second ?: prayerKey
            _uiState.update { it.copy(downloadFeedback = "تم تعيين «$label» لأذان صلاة $prayerAr ✓") }
        }
    }

    fun setAdhanOverlayEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setAdhanOverlayEnabled(enabled) }
    }

    fun downloadMuezzin(voice: MuezzinVoice) {
        if (_uiState.value.downloadingVoiceId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(downloadingVoiceId = voice.id, downloadFeedback = null) }
            val result = AdhanCacheManager.downloadVoice(app, voice)
            refreshPermissionsAndCache()
            _uiState.update {
                it.copy(
                    downloadingVoiceId = null,
                    downloadFeedback = if (result.isSuccess) {
                        "تم حفظ ${voice.nameAr} للعمل بدون إنترنت ✓"
                    } else {
                        result.exceptionOrNull()?.message ?: "تعذر تحميل الصوت الآن"
                    }
                )
            }
        }
    }

    fun deleteCachedMuezzin(voice: MuezzinVoice) {
        if (voice.isCustomImported) {
            AdhanCatalogRepository.deleteCustomMuezzin(app, voice.id)
        } else {
            AdhanCacheManager.deleteCachedVoice(app, voice.id)
        }
        refreshPermissionsAndCache()
        _uiState.update {
            it.copy(downloadFeedback = "تم حذف النسخة المحفوظة لـ ${voice.nameAr}")
        }
    }

    fun cyclePrayerAlertMode(prayerKey: String) {
        val current = _uiState.value.prayers.firstOrNull { it.key == prayerKey }?.alertMode
            ?: PrayerAlertMode.FULL_ADHAN
        val nextCode = (current.code + 1) % PrayerAlertMode.entries.size
        setPrayerAlertMode(prayerKey, nextCode)
    }

    fun adjustOffset(prayerKey: String, delta: Int) {
        viewModelScope.launch {
            prefs.adjustPrayerOffset(prayerKey, delta)
        }
    }

    fun resetOffsets() {
        viewModelScope.launch {
            prefs.resetPrayerOffsets()
        }
    }

    fun setPrayerAlertMode(prayerKey: String, modeCode: Int) {
        viewModelScope.launch {
            prefs.setPrayerAlertMode(prayerKey, modeCode)
        }
    }

    fun setPreAdhanEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setPreAdhanEnabled(enabled)
            if (enabled && _uiState.value.preAdhanMinutes <= 0) {
                prefs.setPreAdhanMinutes(10)
            }
        }
    }

    fun setPreAdhanMinutes(minutes: Int) {
        viewModelScope.launch { prefs.setPreAdhanMinutes(minutes) }
    }

    fun setIqamaMinutes(minutes: Int) {
        viewModelScope.launch { prefs.setIqamaMinutes(minutes) }
    }

    fun setAsrMadhab(madhab: Int) {
        viewModelScope.launch { prefs.setAsrMadhab(madhab) }
    }

    fun setCalcMethod(method: Int) {
        viewModelScope.launch { prefs.setCalcMethod(method) }
    }

    fun setAdhanVolume(volume: Float) {
        viewModelScope.launch { prefs.setAdhanVolume(volume) }
    }

    fun setRespectSilentMode(respect: Boolean) {
        viewModelScope.launch { prefs.setRespectSilentMode(respect) }
    }

    fun setAdhanDuaEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setAdhanDuaEnabled(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setNotificationsEnabled(enabled)
            if (enabled) {
                PrayerNotificationHelper.ensureChannels(app)
                PrayerAlarmScheduler.rescheduleFromPreferences(app)
            } else {
                PrayerAlarmScheduler.cancelAll(app)
            }
            refreshPermissionsAndCache()
        }
    }

    fun togglePrayerDone(prayerKey: String) {
        val today = todayKey()
        if (currentDateKeyFlow.value != today) {
            currentDateKeyFlow.value = today
        }
        val p = if (currentProgress.date == today) currentProgress else PrayerProgress(date = today)
        val newDoneState: Boolean
        val updated = when (prayerKey) {
            "fajr" -> { newDoneState = !p.fajrDone; p.copy(date = today, fajrDone = newDoneState) }
            "dhuhr" -> { newDoneState = !p.dhuhrDone; p.copy(date = today, dhuhrDone = newDoneState) }
            "asr" -> { newDoneState = !p.asrDone; p.copy(date = today, asrDone = newDoneState) }
            "maghrib" -> { newDoneState = !p.maghribDone; p.copy(date = today, maghribDone = newDoneState) }
            "isha" -> { newDoneState = !p.ishaDone; p.copy(date = today, ishaDone = newDoneState) }
            else -> return
        }
        viewModelScope.launch {
            dao.insertPrayerProgress(updated)
            val companionPrayer = com.example.domain.CompanionPrayer.fromKey(prayerKey)
            if (companionPrayer != null) {
                val nowMillis = System.currentTimeMillis()
                prefs.updateCompanionRuntimeState { state ->
                    if (newDoneState) {
                        com.example.domain.PrayerCompanionEngine.confirmPrayer(
                            state = state,
                            dateKey = today,
                            prayer = companionPrayer,
                            prayerTimeMillis = nowMillis,
                            nowMillis = nowMillis
                        )
                    } else {
                        val recKey = "${today}_${companionPrayer.key}"
                        val existing = state.historyByRecordKey[recKey]
                        if (existing != null) {
                            state.copy(
                                historyByRecordKey = state.historyByRecordKey + (recKey to existing.copy(
                                    status = com.example.domain.PrayerCheckInStatus.UNCONFIRMED,
                                    snoozedUntilMillis = null,
                                    updatedAtMillis = nowMillis
                                ))
                            )
                        } else state
                    }
                }
                com.example.notifications.CompanionSchedulerCoordinator.rescheduleFromPreferences(app, nowMillis)
            }
        }
    }

    fun togglePhraseResponded(phraseId: Int) {
        _uiState.update { state ->
            val next = if (state.respondedPhraseIds.contains(phraseId)) {
                state.respondedPhraseIds - phraseId
            } else {
                state.respondedPhraseIds + phraseId
            }
            state.copy(respondedPhraseIds = next)
        }
    }

    fun toggleDuaCompleted() {
        _uiState.update { it.copy(isDuaCompletedToday = !it.isDuaCompletedToday) }
    }

    fun resetResponderChecklist() {
        _uiState.update { it.copy(respondedPhraseIds = emptySet(), isDuaCompletedToday = false) }
    }

    private data class BaseLoc(
        val city: String,
        val lat: Double,
        val lon: Double,
        val tz: Double,
        val method: Int
    )

    private data class AdhanTuning(
        val madhab: Int,
        val offsets: PrayerOffsets,
        val preAdhanEnabled: Boolean,
        val preAdhanMinutes: Int,
        val iqamaMinutes: Int
    )

    private data class AdhanAudioPrefs(
        val notificationsEnabled: Boolean,
        val muezzinId: String,
        val volume: Float,
        val respectSilent: Boolean,
        val duaEnabled: Boolean,
        val overlayEnabled: Boolean
    )

    private data class FullAdhanConfig(
        val loc: BaseLoc,
        val tuning: AdhanTuning,
        val audio: AdhanAudioPrefs,
        val perPrayerModes: Map<String, Int>,
        val perPrayerMuezzins: Map<String, String>
    )
}
