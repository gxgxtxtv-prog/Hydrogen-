package com.example.viewmodel

import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.HidayatApplication
import com.example.domain.CityInfo
import com.example.domain.LocationHelper
import com.example.domain.PrayerCalculator
import com.example.notifications.PrayerAlarmScheduler
import com.example.notifications.PrayerNotificationHelper
import com.example.service.AdhanAudioService
import com.example.widget.HidayatWidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import android.net.Uri
import com.example.data.IslamicLibraryCatalog
import com.example.domain.AdhanCacheManager
import com.example.domain.HidayatBackupCodec
import com.example.domain.IslamicLibraryRepository
import com.example.domain.NetworkResilienceRegistry
import com.example.domain.ServiceHealthSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class EcosystemDiagnosticsUiState(
    val cachedMushafPages: Int = 0,
    val totalQuranAyahsCached: Int = 0,
    val cachedMuezzinsCount: Int = 0,
    val downloadedLibraryBooksCount: Int = 0,
    val isShaarawyDuaCached: Boolean = false,
    val apiSnapshots: List<ServiceHealthSnapshot> = emptyList()
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as HidayatApplication
    private val prefs = app.preferences

    val themeMode: StateFlow<Int> = prefs.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val selectedCity: StateFlow<String> = prefs.selectedCity
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "مكة المكرمة")

    val calcMethod: StateFlow<Int> = prefs.calcMethod
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val notificationsEnabled: StateFlow<Boolean> = prefs.notificationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val preAdhanEnabled: StateFlow<Boolean> = prefs.preAdhanEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val preAdhanMinutes: StateFlow<Int> = prefs.preAdhanMinutes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 10)

    val selectedReciter: StateFlow<String> = prefs.quranReciter
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "ar.alafasy")

    val mushafSepiaDark: StateFlow<Boolean> = prefs.mushafSepiaDark
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _isDetectingGps = MutableStateFlow(false)
    val isDetectingGps: StateFlow<Boolean> = _isDetectingGps.asStateFlow()

    private val _gpsFeedback = MutableStateFlow<String?>(null)
    val gpsFeedback: StateFlow<String?> = _gpsFeedback.asStateFlow()

    private val _backupFeedback = MutableStateFlow<String?>(null)
    val backupFeedback: StateFlow<String?> = _backupFeedback.asStateFlow()

    private val _diagnostics = MutableStateFlow(EcosystemDiagnosticsUiState())
    val diagnostics: StateFlow<EcosystemDiagnosticsUiState> = _diagnostics.asStateFlow()

    private val _isDownloadingFullQuran = MutableStateFlow(false)
    val isDownloadingFullQuran: StateFlow<Boolean> = _isDownloadingFullQuran.asStateFlow()

    init {
        refreshDiagnostics()
    }

    fun setThemeMode(mode: Int) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun selectCity(city: CityInfo) {
        viewModelScope.launch {
            prefs.setCityLocation(city.nameAr, city.lat, city.lon, city.tzOffsetHours, city.recommendedMethod)
            PrayerAlarmScheduler.rescheduleFromPreferences(app)
            HidayatWidgetUpdater.updateAllWidgets(app)
            _gpsFeedback.value = "تم اختيار: ${city.nameAr}"
        }
    }

    fun detectLocationWithGps() {
        if (_isDetectingGps.value) return
        viewModelScope.launch {
            _isDetectingGps.value = true
            _gpsFeedback.value = "جاري التقاط إحداثيات GPS الدقيقة وتحديد المدينة..."
            val resolved = LocationHelper.fetchAccurateCurrentLocation(app)
            _isDetectingGps.value = false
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
                _gpsFeedback.value = String.format(
                    Locale.US,
                    "تم التحديد بدقة: %s (دقة ±%.0f م)",
                    resolved.cityNameAr,
                    resolved.accuracyMeters
                )
            } else {
                _gpsFeedback.value = if (!LocationHelper.isLocationServiceEnabled(app)) {
                    "يرجى تفعيل خدمة الموقع (GPS) في إعدادات الهاتف ثم المحاولة مرة أخرى"
                } else {
                    "تعذر التقاط إشارة GPS الآن؛ تأكد من تفعيل الموقع أو اختر المدينة يدويًا"
                }
            }
        }
    }

    fun updateFromGps(lat: Double, lon: Double) {
        viewModelScope.launch {
            val mockLoc = Location("gps").apply {
                latitude = lat
                longitude = lon
            }
            val resolved = LocationHelper.resolveCoordinatesToCity(app, mockLoc)
            val tz = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3_600_000.0
            prefs.setCityLocation(resolved.cityNameAr, lat, lon, tz, resolved.recommendedMethod)
            PrayerAlarmScheduler.rescheduleFromPreferences(app)
            HidayatWidgetUpdater.updateAllWidgets(app)
        }
    }

    fun setCalcMethod(method: Int) {
        viewModelScope.launch {
            prefs.setCalcMethod(method)
            PrayerAlarmScheduler.rescheduleFromPreferences(app)
            HidayatWidgetUpdater.updateAllWidgets(app)
        }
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
        }
    }

    fun setPreAdhanEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setPreAdhanEnabled(enabled)
            if (enabled && preAdhanMinutes.value <= 0) {
                prefs.setPreAdhanMinutes(10)
            }
            PrayerAlarmScheduler.rescheduleFromPreferences(app)
        }
    }

    fun setPreAdhanMinutes(minutes: Int) {
        viewModelScope.launch {
            prefs.setPreAdhanMinutes(minutes)
            PrayerAlarmScheduler.rescheduleFromPreferences(app)
        }
    }

    fun sendTestNotification() {
        PrayerNotificationHelper.showTestNotification(app)
    }

    fun sendTestPreAdhanNotification() {
        viewModelScope.launch {
            val cal = Calendar.getInstance()
            val schedule = PrayerCalculator.calculate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH),
                lat = prefs.cityLat.first(),
                lon = prefs.cityLon.first(),
                tzOffsetHours = prefs.cityTz.first(),
                method = prefs.calcMethod.first(),
                asrMadhab = prefs.asrMadhab.first(),
                offsets = prefs.prayerOffsets.first()
            )
            val nowMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val obligatory = listOf(
                Triple("fajr", "الفجر", schedule.fajrMinutes),
                Triple("dhuhr", "الظهر", schedule.dhuhrMinutes),
                Triple("asr", "العصر", schedule.asrMinutes),
                Triple("maghrib", "المغرب", schedule.maghribMinutes),
                Triple("isha", "العشاء", schedule.ishaMinutes)
            )
            val next = obligatory.firstOrNull { it.third > nowMins } ?: obligatory.first()
            val mins = preAdhanMinutes.value.coerceAtLeast(1)
            val vol = prefs.adhanVolume.first()

            AdhanAudioService.startPreAdhanReminder(
                context = app,
                prayerKey = next.first,
                prayerName = next.second,
                prayerTime = schedule.formatTime(next.third),
                preMinutes = mins,
                volume = vol,
                respectSilentMode = false,
                isPreview = true,
                showOverlay = false
            )
        }
    }

    fun setReciter(reciterId: String) {
        viewModelScope.launch { prefs.setQuranReciter(reciterId) }
    }

    fun setMushafSepiaDark(dark: Boolean) {
        viewModelScope.launch { prefs.setMushafSepiaDark(dark) }
    }

    fun refreshDiagnostics() {
        viewModelScope.launch {
            val state = withContext(Dispatchers.IO) {
                val dao = app.database.hidayatDao()
                val mushafPages = runCatching { dao.getCachedMushafPageCountSync() }.getOrDefault(0)
                val quranAyahs = runCatching { dao.getTotalQuranAyahsCountSync() }.getOrDefault(0)
                val cachedVoices = runCatching { AdhanCacheManager.getCachedVoiceIds(app).size }.getOrDefault(0)
                val libRepo = IslamicLibraryRepository(app)
                val cachedBooks = runCatching {
                    libRepo.getDownloadedBookIds(IslamicLibraryCatalog.books).size
                }.getOrDefault(0)
                val shaarawyCached = runCatching {
                    AdhanCacheManager.getCachedShaarawyDuaFile(app) != null
                }.getOrDefault(false)

                EcosystemDiagnosticsUiState(
                    cachedMushafPages = mushafPages,
                    totalQuranAyahsCached = quranAyahs,
                    cachedMuezzinsCount = cachedVoices,
                    downloadedLibraryBooksCount = cachedBooks,
                    isShaarawyDuaCached = shaarawyCached,
                    apiSnapshots = NetworkResilienceRegistry.snapshots()
                )
            }
            _diagnostics.value = state
        }
    }

    fun resetNetworkCircuits() {
        NetworkResilienceRegistry.resetAll()
        refreshDiagnostics()
        _backupFeedback.value = "تم إعادة ضبط حالة الاتصال بجميع الخوادم الإسلامية ✓"
    }

    fun downloadFullQuranOfflinePack() {
        if (_isDownloadingFullQuran.value) return
        viewModelScope.launch {
            _isDownloadingFullQuran.value = true
            _backupFeedback.value = "جاري تنزيل نصوص المصحف الكامل (٦٠٤ صفحة) والتفسير الميسر للعمل دون إنترنت..."
            val result = app.repository.downloadFullQuran(force = false)
            _isDownloadingFullQuran.value = false
            _backupFeedback.value = if (result.isSuccess) {
                refreshDiagnostics()
                "اكتمل حفظ المصحف الكامل (${result.getOrDefault(604)} صفحة) والتفسير الميسر أوفلاين ✓"
            } else {
                result.exceptionOrNull()?.message ?: "تعذر تنزيل حزمة المصحف الكامل؛ تحقق من اتصال الإنترنت"
            }
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = prefs.exportBackupPayload()
                    val json = HidayatBackupCodec.encode(payload)
                    app.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("تعذر فتح مسار الحفظ")
                }
            }
            _backupFeedback.value = if (res.isSuccess) {
                "تم تصدير النسخة الاحتياطية بنجاح ✓"
            } else {
                res.exceptionOrNull()?.message ?: "تعذر تصدير النسخة الاحتياطية"
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = app.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.readBytes().toString(Charsets.UTF_8)
                    } ?: error("تعذر قراءة الملف المختار")
                    val decoded = HidayatBackupCodec.decode(raw).getOrThrow()
                    prefs.restoreBackupPayload(decoded)
                    decoded
                }
            }
            if (res.isSuccess) {
                PrayerAlarmScheduler.rescheduleFromPreferences(app)
                HidayatWidgetUpdater.updateAllWidgets(app)
                val city = res.getOrNull()?.selectedCity.orEmpty()
                _backupFeedback.value = "تمت استعادة الإعدادات وسجل الختمة والمفضلة ($city) ✓"
            } else {
                _backupFeedback.value = res.exceptionOrNull()?.message ?: "ملف النسخ الاحتياطي غير صالح"
            }
        }
    }
}
