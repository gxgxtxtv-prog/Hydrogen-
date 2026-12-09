package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.HidayatApplication
import com.example.data.IslamicExtraData
import com.example.data.IslamicLibraryCatalog
import com.example.data.PrayerProgress
import com.example.data.PrayerTimesCache
import com.example.data.QuranAyah
import com.example.data.QuranSeedData
import com.example.data.remote.IslamicNetworkClient
import com.example.domain.ArabicSearchNormalizer
import com.example.domain.DailyPrayerSchedule
import com.example.domain.KhatmaPlannerEngine
import com.example.domain.KhatmaProgressSummary
import com.example.domain.PrayerCalculator
import com.example.domain.PrayerOffsets
import com.example.domain.RemoteQuranSearchMatch
import com.example.domain.UnifiedSearchEngine
import com.example.domain.UnifiedSearchHit
import com.example.domain.UnifiedSearchScope
import com.example.notifications.PrayerAlarmScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class PrayerRowItem(
    val key: String,
    val nameAr: String,
    val timeFormatted: String,
    val minutesOfDay: Int,
    val isNext: Boolean,
    val isTrackable: Boolean,
    val isDone: Boolean
)

data class DaySalahSummary(
    val dateKey: String,
    val shortDayName: String,
    val completedCount: Int,
    val isToday: Boolean
)

data class SmartInsight(
    val badge: String,
    val quote: String,
    val source: String,
    val actionLabel: String,
    val targetTab: String // "azkar" or "quran"
)

data class DashboardClockState(
    val countdownText: String = "00:00:00",
    val windowProgressFraction: Float = 0f,
    val isApproachingPrayer: Boolean = false,
    val activeIqamaPrayerName: String? = null,
    val iqamaCountdownText: String? = null
)

data class DashboardUiState(
    val cityName: String = "مكة المكرمة",
    val hijriDate: String = "",
    val gregorianDate: String = "",
    val greeting: String = "السلام عليك، وقتك مع الطمأنينة",
    val nextPrayerName: String = "العصر",
    val nextPrayerTime: String = "",
    val countdownText: String = "00:00:00",
    val windowProgressFraction: Float = 0f,
    val isApproachingPrayer: Boolean = false,
    val preAdhanMinutes: Int = 10,
    val preAdhanEnabled: Boolean = true,
    val activeIqamaPrayerName: String? = null,
    val iqamaCountdownText: String? = null,
    val prayers: List<PrayerRowItem> = emptyList(),
    val completedPrayersCount: Int = 0,
    val weeklySalahDays: List<DaySalahSummary> = emptyList(),
    val notificationsEnabled: Boolean = true,
    val azkarProgress: Float = 0f,
    val lastMushafPage: Int = 1,
    val lastMushafSurahName: String = "الفاتحة",
    val tasbihToday: Int = 0,
    val khatma: KhatmaProgressSummary = KhatmaPlannerEngine.summarize(
        isActive = true,
        targetDays = 30,
        currentPage = 1,
        pagesReadToday = 0,
        streakDays = 0
    ),
    val unifiedSearchQuery: String = "",
    val unifiedSearchScope: UnifiedSearchScope = UnifiedSearchScope.ALL,
    val unifiedSearchResults: List<UnifiedSearchHit> = emptyList(),
    val isSearchingOnline: Boolean = false,
    val smartInsight: SmartInsight = SmartInsight(
        badge = "إشراقة اليوم",
        quote = "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
        source = "سورة الرعد • آية ٢٨",
        actionLabel = "أذكار الصباح",
        targetTab = "azkar"
    )
)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as HidayatApplication
    private val dao = app.database.hidayatDao()
    private val prefs = app.preferences
    private val repository = app.repository

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _clockState = MutableStateFlow(DashboardClockState())
    val clockState: StateFlow<DashboardClockState> = _clockState.asStateFlow()

    private val currentDateKeyFlow = MutableStateFlow(todayKey())
    private var currentSchedule: DailyPrayerSchedule? = null
    private var currentPrayerProgress: PrayerProgress = PrayerProgress(date = todayKey())
    private var currentAdhanConfig = AdhanDashConfig()
    private var searchJob: Job? = null
    private var cachedDayKey: String = ""
    private var cachedDatesPair: Pair<String, String> = "" to ""
    private var cachedHourKey: Int = -1
    private var cachedGreeting: String = ""
    private var cachedInsight: SmartInsight? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        observeData()
        startTicker()
    }

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun last7DaysKeys(): List<Pair<String, String>> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayLabels = mapOf(
            Calendar.SATURDAY to "س",
            Calendar.SUNDAY to "ح",
            Calendar.MONDAY to "ن",
            Calendar.TUESDAY to "ث",
            Calendar.WEDNESDAY to "ر",
            Calendar.THURSDAY to "خ",
            Calendar.FRIDAY to "ج"
        )
        return (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = fmt.format(cal.time)
            val label = dayLabels[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
            key to label
        }
    }

    private fun observeData() {
        viewModelScope.launch {
            val baseFlow = combine(
                prefs.selectedCity,
                prefs.cityLat,
                prefs.cityLon,
                prefs.cityTz,
                prefs.calcMethod
            ) { city, lat, lon, tz, method ->
                LocationConfig(city, lat, lon, tz, method)
            }
            val adhanFlow = combine(
                prefs.asrMadhab,
                prefs.prayerOffsets,
                prefs.iqamaMinutes,
                prefs.notificationsEnabled,
                prefs.preAdhanEnabled
            ) { madhab, offsets, iqamaMin, notifEnabled, preEnabled ->
                AdhanDashConfig(madhab, offsets, iqamaMin, notifEnabled, preEnabled, 10)
            }
            combine(baseFlow, adhanFlow, prefs.preAdhanMinutes, currentDateKeyFlow) { cfg, adhanCfg, preMins, _ ->
                cfg to adhanCfg.copy(preAdhanMinutes = preMins)
            }.collectLatest { (cfg, adhanCfg) ->
                currentAdhanConfig = adhanCfg
                val cal = Calendar.getInstance()
                val schedule = PrayerCalculator.calculate(
                    year = cal.get(Calendar.YEAR),
                    month = cal.get(Calendar.MONTH) + 1,
                    day = cal.get(Calendar.DAY_OF_MONTH),
                    lat = cfg.lat,
                    lon = cfg.lon,
                    tzOffsetHours = cfg.tz,
                    method = cfg.method,
                    asrMadhab = adhanCfg.madhab,
                    offsets = adhanCfg.offsets
                )
                currentSchedule = schedule
                _uiState.update {
                    it.copy(
                        notificationsEnabled = adhanCfg.notifEnabled,
                        preAdhanEnabled = adhanCfg.preAdhanEnabled,
                        preAdhanMinutes = adhanCfg.preAdhanMinutes
                    )
                }
                updateScheduleAndCountdown(cfg.city)
                launch {
                    trySyncAladhan(cfg, adhanCfg)
                }
                if (adhanCfg.notifEnabled) {
                    PrayerAlarmScheduler.rescheduleFromPreferences(app)
                }
            }
        }

        viewModelScope.launch {
            currentDateKeyFlow.flatMapLatest { today ->
                dao.getPrayerProgressForDate(today).map { today to it }
            }.collect { (today, progress) ->
                currentPrayerProgress = progress ?: PrayerProgress(date = today)
                updateScheduleAndCountdown(_uiState.value.cityName)
            }
        }

        viewModelScope.launch {
            currentDateKeyFlow.flatMapLatest { today ->
                val weekDays = last7DaysKeys()
                dao.getRecentPrayerProgress(weekDays.map { it.first }).map { rows ->
                    Triple(today, weekDays, rows)
                }
            }.collect { (today, weekDays, rows) ->
                val map = rows.associateBy { it.date }
                val summaries = weekDays.map { (dateKey, label) ->
                    val p = map[dateKey]
                    val done = if (p == null) 0 else listOf(
                        p.fajrDone, p.dhuhrDone, p.asrDone, p.maghribDone, p.ishaDone
                    ).count { it }
                    DaySalahSummary(
                        dateKey = dateKey,
                        shortDayName = label,
                        completedCount = done,
                        isToday = dateKey == today
                    )
                }
                _uiState.update { it.copy(weeklySalahDays = summaries) }
            }
        }

        viewModelScope.launch {
            currentDateKeyFlow.flatMapLatest { today ->
                combine(
                    dao.getProgressForDate(today),
                    dao.getMorningEveningAzkarFlow()
                ) { progressList, morningEveningIds ->
                    val total = morningEveningIds.sumOf { it.maxCount }
                    val map = progressList.associateBy { it.dhikrId }
                    val done = morningEveningIds.sumOf { (map[it.id]?.currentCount ?: 0).coerceAtMost(it.maxCount) }
                    if (total > 0) done.toFloat() / total.toFloat() else 0f
                }
            }.collect { ratio ->
                _uiState.update { it.copy(azkarProgress = ratio) }
            }
        }

        viewModelScope.launch {
            val khatmaSnapshotFlow = combine(
                prefs.khatmaActive,
                prefs.khatmaTargetDays,
                prefs.khatmaPagesToday,
                prefs.khatmaTodayDate,
                prefs.khatmaStreakDays
            ) { active, targetDays, pagesToday, pagesDate, streak ->
                Pair(Triple(active, targetDays, streak), pagesToday to pagesDate)
            }
            combine(
                prefs.lastMushafPage,
                prefs.tasbihToday,
                prefs.tasbihDate,
                khatmaSnapshotFlow,
                currentDateKeyFlow
            ) { mushafPage, tasbihCount, tasbihDate, khatmaPair, today ->
                val (triple, pagesPair) = khatmaPair
                val (active, targetDays, streak) = triple
                val (pagesToday, pagesDate) = pagesPair
                val summary = KhatmaPlannerEngine.summarize(
                    isActive = active,
                    targetDays = targetDays,
                    currentPage = mushafPage,
                    pagesReadToday = if (pagesDate == today) pagesToday else 0,
                    streakDays = streak
                )
                Triple(
                    Triple(mushafPage, surahNameForMushafPage(mushafPage), if (tasbihDate == today) tasbihCount else 0),
                    summary,
                    Unit
                )
            }.collect { (trio, summary, _) ->
                val (mushafPage, surahName, todayCount) = trio
                _uiState.update {
                    it.copy(
                        lastMushafPage = mushafPage,
                        lastMushafSurahName = surahName,
                        tasbihToday = todayCount,
                        khatma = summary
                    )
                }
            }
        }
    }

    private fun surahNameForMushafPage(page: Int): String =
        QuranSeedData.surahNameForPage(page)

    private suspend fun trySyncAladhan(cfg: LocationConfig, adhanCfg: AdhanDashConfig) {
        val base = repository.syncAladhanIfStale(
            lat = cfg.lat,
            lon = cfg.lon,
            method = cfg.method,
            school = adhanCfg.madhab,
            city = cfg.city
        ) ?: return
        currentSchedule = base.withOffsets(adhanCfg.offsets)
        updateScheduleAndCountdown(cfg.city)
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
                        updateScheduleAndCountdown(_uiState.value.cityName)
                        delay(1000L)
                    }
                }
        }
    }

    private fun updateScheduleAndCountdown(cityName: String) {
        val schedule = currentSchedule ?: return
        val cal = Calendar.getInstance()
        val nowSeconds = cal.get(Calendar.HOUR_OF_DAY) * 3600 +
            cal.get(Calendar.MINUTE) * 60 +
            cal.get(Calendar.SECOND)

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
        val windowProgress = ((totalWindowSeconds - secondsRemaining).coerceAtLeast(0).toFloat() / totalWindowSeconds.toFloat())
            .coerceIn(0f, 1f)

        val approaching = currentAdhanConfig.preAdhanEnabled &&
            currentAdhanConfig.preAdhanMinutes > 0 &&
            nextEntry.first != "sunrise" &&
            secondsRemaining <= currentAdhanConfig.preAdhanMinutes * 60

        val iqamaMin = currentAdhanConfig.iqamaMinutes
        var activeIqamaName: String? = null
        var iqamaText: String? = null
        entries.filter { it.first != "sunrise" }.forEach { (_, name, mins) ->
            val startSec = mins * 60
            val endSec = startSec + iqamaMin * 60
            if (nowSeconds in startSec until endSec) {
                val rem = endSec - nowSeconds
                activeIqamaName = name
                iqamaText = String.format(Locale.US, "%02d:%02d", rem / 60, rem % 60)
            }
        }

        val h = secondsRemaining / 3600
        val m = (secondsRemaining % 3600) / 60
        val s = secondsRemaining % 60
        val countdownStr = String.format(Locale.US, "%02d:%02d:%02d", h, m, s)

        val prog = currentPrayerProgress
        val prayerRows = entries.map { (key, name, min) ->
            val done = when (key) {
                "fajr" -> prog.fajrDone
                "dhuhr" -> prog.dhuhrDone
                "asr" -> prog.asrDone
                "maghrib" -> prog.maghribDone
                "isha" -> prog.ishaDone
                else -> false
            }
            PrayerRowItem(
                key = key,
                nameAr = name,
                timeFormatted = schedule.formatTime(min),
                minutesOfDay = min,
                isNext = key == nextEntry.first,
                isTrackable = key != "sunrise",
                isDone = done
            )
        }

        val completedCount = listOf(
            prog.fajrDone, prog.dhuhrDone, prog.asrDone, prog.maghribDone, prog.ishaDone
        ).count { it }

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

        val hour = cal.get(Calendar.HOUR_OF_DAY)
        if (hour != cachedHourKey || cachedInsight == null) {
            cachedHourKey = hour
            cachedGreeting = when {
                hour in 4..11 -> "صباح الخير والسكينة، طاب يومك بذكر الله"
                hour in 12..16 -> "طابت أوقاتك، حافظ على صلواتك في وقتها"
                hour in 17..20 -> "مساء الطمأنينة، وقت أذكار المساء والسكينة"
                else -> "ليلة مباركة، لا تنسَ أذكار النوم والوتر"
            }
            cachedInsight = when {
                hour in 4..11 -> SmartInsight(
                    badge = "إشراقة الصباح",
                    quote = "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ",
                    source = "أذكار الصباح المباركة",
                    actionLabel = "افتح أذكار الصباح",
                    targetTab = "azkar"
                )
                hour in 12..16 -> SmartInsight(
                    badge = "تلاوة وخشوع",
                    quote = "إِنَّ هَٰذَا الْقُرْآنَ يَهْدِي لِلَّتِي هِيَ أَقْوَمُ وَيُبَشِّرُ الْمُؤْمِنِينَ",
                    source = "سورة الإسراء • آية ٩",
                    actionLabel = "اقرأ وردك في المصحف",
                    targetTab = "quran"
                )
                hour in 17..20 -> SmartInsight(
                    badge = "نسائم المساء",
                    quote = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ",
                    source = "أذكار المساء المباركة",
                    actionLabel = "افتح أذكار المساء",
                    targetTab = "azkar"
                )
                else -> SmartInsight(
                    badge = "سكينة الليل",
                    quote = "وَمِنَ اللَّيْلِ فَتَهَجَّدْ بِهِ نَافِلَةً لَّكَ عَسَىٰ أَن يَبْعَثَكَ رَبُّكَ مَقَامًا مَّحْمُودًا",
                    source = "سورة الإسراء • آية ٧٩",
                    actionLabel = "أذكار النوم والوتر",
                    targetTab = "azkar"
                )
            }
        }
        val greeting = cachedGreeting
        val insight = cachedInsight!!

        _clockState.value = DashboardClockState(
            countdownText = countdownStr,
            windowProgressFraction = windowProgress,
            isApproachingPrayer = approaching,
            activeIqamaPrayerName = activeIqamaName,
            iqamaCountdownText = iqamaText
        )

        val nextPrayerFormatted = schedule.formatTime(nextEntry.third)
        _uiState.update { current ->
            if (current.cityName == cityName &&
                current.hijriDate == hijri &&
                current.gregorianDate == greg &&
                current.greeting == greeting &&
                current.nextPrayerName == nextEntry.second &&
                current.nextPrayerTime == nextPrayerFormatted &&
                current.prayers == prayerRows &&
                current.completedPrayersCount == completedCount &&
                current.smartInsight == insight
            ) {
                current
            } else {
                current.copy(
                    cityName = cityName,
                    hijriDate = hijri,
                    gregorianDate = greg,
                    greeting = greeting,
                    nextPrayerName = nextEntry.second,
                    nextPrayerTime = nextPrayerFormatted,
                    prayers = prayerRows,
                    completedPrayersCount = completedCount,
                    smartInsight = insight
                )
            }
        }
    }

    fun togglePrayerDone(prayerKey: String) {
        val today = todayKey()
        if (currentDateKeyFlow.value != today) {
            currentDateKeyFlow.value = today
        }
        val p = if (currentPrayerProgress.date == today) currentPrayerProgress else PrayerProgress(date = today)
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

    fun setKhatmaPlan(active: Boolean, targetDays: Int) {
        viewModelScope.launch {
            prefs.setKhatmaPlan(active, targetDays)
        }
    }

    fun updateUnifiedSearch(
        query: String = _uiState.value.unifiedSearchQuery,
        scope: UnifiedSearchScope = _uiState.value.unifiedSearchScope
    ) {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                unifiedSearchQuery = query,
                unifiedSearchScope = scope,
                isSearchingOnline = false
            )
        }
        searchJob = viewModelScope.launch {
            if (query.isNotBlank()) {
                delay(160L)
            }
            val (localHits, cachedAyahCount) = withContext(Dispatchers.IO) {
                val ayahs: List<QuranAyah> = runCatching { dao.getAllAyahsSync() }.getOrDefault(emptyList())
                val surahs = runCatching { dao.getAllSurahsSync() }.getOrDefault(QuranSeedData.allSurahsMetadata)
                    .ifEmpty { QuranSeedData.allSurahsMetadata }
                val azkarCats = runCatching { dao.getCategories() }.getOrDefault(emptyList())
                val azkarList = runCatching { dao.getAllAzkar() }.getOrDefault(emptyList())
                val hits = UnifiedSearchEngine.search(
                    rawQuery = query,
                    scope = scope,
                    surahs = surahs,
                    cachedAyahs = ayahs,
                    books = IslamicLibraryCatalog.books,
                    azkarCategories = azkarCats,
                    azkar = azkarList,
                    namesOfAllah = IslamicExtraData.namesOfAllah
                )
                hits to ayahs.size
            }
            if (_uiState.value.unifiedSearchQuery != query || _uiState.value.unifiedSearchScope != scope) {
                return@launch
            }
            _uiState.update { it.copy(unifiedSearchResults = localHits) }

            val cleanKeyword = ArabicSearchNormalizer.normalize(query)
            val shouldFetchOnline = cleanKeyword.length >= 3 &&
                (scope == UnifiedSearchScope.ALL || scope == UnifiedSearchScope.QURAN) &&
                cachedAyahCount < 6236 &&
                query.trim().toIntOrNull() == null
            if (!shouldFetchOnline) return@launch

            delay(220L)
            _uiState.update { it.copy(isSearchingOnline = true) }
            val remoteMatches = withContext(Dispatchers.IO) {
                runCatching {
                    val resp = IslamicNetworkClient.quranApi.searchQuranText(cleanKeyword)
                    if (resp.code == 200) {
                        resp.data?.matches.orEmpty().take(20).mapNotNull { m ->
                            val surah = m.surah ?: return@mapNotNull null
                            val fallbackName = QuranSeedData.allSurahsMetadata
                                .find { it.id == surah.number }?.name ?: surah.name
                            val cleanSurah = surah.name
                                .removePrefix("سُورَةُ ")
                                .removePrefix("سورة ")
                                .trim()
                                .ifBlank { fallbackName }
                            RemoteQuranSearchMatch(
                                globalAyahId = m.number,
                                surahId = surah.number,
                                surahName = cleanSurah,
                                ayahNumber = m.numberInSurah,
                                text = m.text
                            )
                        }
                    } else emptyList()
                }.getOrDefault(emptyList())
            }
            if (_uiState.value.unifiedSearchQuery == query && _uiState.value.unifiedSearchScope == scope) {
                val merged = UnifiedSearchEngine.mergeRemoteQuranMatches(localHits, remoteMatches)
                _uiState.update {
                    it.copy(
                        unifiedSearchResults = merged,
                        isSearchingOnline = false
                    )
                }
            }
        }
    }

    private data class LocationConfig(
        val city: String,
        val lat: Double,
        val lon: Double,
        val tz: Double,
        val method: Int
    )

    private data class AdhanDashConfig(
        val madhab: Int = 0,
        val offsets: PrayerOffsets = PrayerOffsets(),
        val iqamaMinutes: Int = 15,
        val notifEnabled: Boolean = true,
        val preAdhanEnabled: Boolean = true,
        val preAdhanMinutes: Int = 10
    )
}
