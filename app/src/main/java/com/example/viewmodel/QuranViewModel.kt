package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.LruCache
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.HidayatApplication
import com.example.data.MushafAyahEntity
import com.example.data.QuranSeedData
import com.example.data.QuranSurah
import com.example.data.remote.AlQuranPageAyah
import com.example.data.remote.IslamicNetworkClient
import com.example.data.remote.QuranComVerseDto
import com.example.domain.DevicePerformanceProfile
import com.example.domain.MuallimPageLayoutMapper
import com.example.domain.MushafDisplayMode
import com.example.domain.MushafEdition
import com.example.domain.MushafFrameDetector
import com.example.domain.MushafPageHighlightMap
import com.example.domain.MushafTextFrame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReciterOption(
    val id: String,
    val nameAr: String
)

enum class QuranIndexTab {
    SURAHS, JUZ, BOOKMARKS
}

data class MuallimPlaybackState(
    val isMuallimMode: Boolean = false,
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val isBuffering: Boolean = false,
    val isWaitingStudentRepeat: Boolean = false,
    val studentPauseCountdownSec: Int = 0,
    val activeAyah: MushafAyahEntity? = null,
    val activeWordIndex: Int = 0,
    val activeWordCharProgress: Float = 0f,
    val ayahPlaybackFraction: Float = 0f,
    val repeatPerAyah: Int = 1, // 1, 2, 3, 5, 0 (infinite)
    val remainingRepeats: Int = 1,
    val playbackSpeed: Float = 1.0f,
    val pauseBetweenAyahsSec: Int = 0, // 0, 2, 4, 6
    val loopPage: Boolean = false,
    val autoFlipPages: Boolean = true,
    val rangeStartGlobalId: Int? = null,
    val rangeEndGlobalId: Int? = null,
    val errorMessage: String? = null
)

class QuranViewModel @JvmOverloads constructor(
    application: Application,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : AndroidViewModel(application) {
    companion object {
        private const val KEY_SEARCH_QUERY = "quran_search_query"
        private const val KEY_JUZ_FILTER = "quran_juz_filter"
        private const val KEY_INDEX_TAB = "quran_index_tab"
        private const val KEY_IS_MUSHAF_OPEN = "quran_is_mushaf_open"
        private const val KEY_CURRENT_MUSHAF_PAGE = "quran_current_mushaf_page"
        private const val KEY_MUALLIM_MODE = "quran_muallim_mode"
        private const val KEY_MUALLIM_REPEAT = "quran_muallim_repeat"
        private const val KEY_MUALLIM_SPEED = "quran_muallim_speed"
        private const val KEY_MUALLIM_PAUSE = "quran_muallim_pause"
        private const val KEY_MUALLIM_LOOP_PAGE = "quran_muallim_loop_page"
        private const val KEY_MUALLIM_AUTO_FLIP = "quran_muallim_auto_flip"
    }

    private val app = application as HidayatApplication
    private val dao = app.database.hidayatDao()
    private val prefs = app.preferences
    private val repository = app.repository

    val reciters = listOf(
        ReciterOption("ar.husary", "محمود خليل الحصري — المعلم"),
        ReciterOption("ar.husarymujawwad", "الحصري — مجوّد"),
        ReciterOption("ar.minshawi", "محمد صديق المنشاوي"),
        ReciterOption("ar.minshawimujawwad", "المنشاوي — مجوّد"),
        ReciterOption("ar.alafasy", "مشاري راشد العفاسي"),
        ReciterOption("ar.abdulbasitmurattal", "عبد الباسط عبد الصمد"),
        ReciterOption("ar.mahermuaiqly", "ماهر المعيقلي")
    )

    private val _searchQuery = MutableStateFlow(savedStateHandle.get<String>(KEY_SEARCH_QUERY).orEmpty())
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _juzFilter = MutableStateFlow(savedStateHandle.get<Int>(KEY_JUZ_FILTER) ?: 0)
    val juzFilter: StateFlow<Int> = _juzFilter.asStateFlow()

    private val _indexTab = MutableStateFlow(
        savedStateHandle.get<String>(KEY_INDEX_TAB)
            ?.let { name -> QuranIndexTab.entries.firstOrNull { it.name == name } }
            ?: QuranIndexTab.SURAHS
    )
    val indexTab: StateFlow<QuranIndexTab> = _indexTab.asStateFlow()

    private val _playingAyahId = MutableStateFlow<Int?>(null)
    val playingAyahId: StateFlow<Int?> = _playingAyahId.asStateFlow()

    private val _audioBuffering = MutableStateFlow(false)
    val audioBuffering: StateFlow<Boolean> = _audioBuffering.asStateFlow()

    private val _muallimState = MutableStateFlow(
        MuallimPlaybackState(
            isMuallimMode = savedStateHandle.get<Boolean>(KEY_MUALLIM_MODE) ?: false,
            repeatPerAyah = savedStateHandle.get<Int>(KEY_MUALLIM_REPEAT) ?: 1,
            remainingRepeats = (savedStateHandle.get<Int>(KEY_MUALLIM_REPEAT) ?: 1).let { if (it == 0) 999 else it },
            playbackSpeed = savedStateHandle.get<Float>(KEY_MUALLIM_SPEED) ?: 1.0f,
            pauseBetweenAyahsSec = savedStateHandle.get<Int>(KEY_MUALLIM_PAUSE) ?: 0,
            loopPage = savedStateHandle.get<Boolean>(KEY_MUALLIM_LOOP_PAGE) ?: false,
            autoFlipPages = savedStateHandle.get<Boolean>(KEY_MUALLIM_AUTO_FLIP) ?: true
        )
    )
    val muallimState: StateFlow<MuallimPlaybackState> = _muallimState.asStateFlow()

    // Keyed by "${edition.code}:$pageNumber" so Madani HD & Color Tajweed never share mismatched boxes!
    private val _highlightMapsByKey = MutableStateFlow<Map<String, MushafPageHighlightMap>>(emptyMap())
    val highlightMapsByKey: StateFlow<Map<String, MushafPageHighlightMap>> = _highlightMapsByKey.asStateFlow()

    private val _autoAdvancePageSignal = MutableStateFlow<Int?>(null)
    val autoAdvancePageSignal: StateFlow<Int?> = _autoAdvancePageSignal.asStateFlow()

    private val _activeAyahTafsir = MutableStateFlow<Pair<Int, String>?>(null)
    val activeAyahTafsir: StateFlow<Pair<Int, String>?> = _activeAyahTafsir.asStateFlow()

    private val _isLoadingTafsir = MutableStateFlow(false)
    val isLoadingTafsir: StateFlow<Boolean> = _isLoadingTafsir.asStateFlow()

    // Illustrated Book-Style Mushaf Reader (Pages 1..604)
    private val _isMushafOpen = MutableStateFlow(savedStateHandle.get<Boolean>(KEY_IS_MUSHAF_OPEN) ?: false)
    val isMushafOpen: StateFlow<Boolean> = _isMushafOpen.asStateFlow()

    private var hasExplicitPageSelection = savedStateHandle.contains(KEY_CURRENT_MUSHAF_PAGE)
    private val _currentMushafPage = MutableStateFlow(
        (savedStateHandle.get<Int>(KEY_CURRENT_MUSHAF_PAGE) ?: 1).coerceIn(1, 604)
    )
    val currentMushafPage: StateFlow<Int> = _currentMushafPage.asStateFlow()

    val bookmarkedPages: StateFlow<Set<Int>> = prefs.mushafBookmarkPages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val lastMushafPage: StateFlow<Int> = prefs.lastMushafPage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1)

    val mushafSepiaDark: StateFlow<Boolean> = prefs.mushafSepiaDark
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val mushafEdition: StateFlow<MushafEdition> = prefs.mushafEdition
        .map { MushafEdition.fromCode(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MushafEdition.MADANI_HD)

    val mushafDisplayMode: StateFlow<MushafDisplayMode> = prefs.mushafDisplayMode
        .map { MushafDisplayMode.fromCode(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MushafDisplayMode.AUTO)

    private val maxPageCacheEntries = DevicePerformanceProfile.current(application).maxMushafPageCacheEntries
    private val tajweedFallbackCache = LruCache<Int, List<AlQuranPageAyah>>(maxPageCacheEntries)
    private val quranComPageVersesCache = LruCache<Int, List<QuranComVerseDto>>(maxPageCacheEntries)
    private val detectedFramesByKey = LruCache<String, MushafTextFrame>(maxPageCacheEntries * 2)
    private val wordSegmentsCache = LruCache<String, List<List<Double>>>(64)

    val selectedReciter: StateFlow<String> = prefs.quranReciter
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "ar.alafasy")

    val allSurahs: StateFlow<List<QuranSurah>> = combine(
        dao.getAllSurahs(),
        _searchQuery,
        _juzFilter
    ) { surahs, query, juz ->
        val base = if (surahs.isEmpty()) QuranSeedData.allSurahsMetadata else surahs
        val juzFiltered = if (juz == 30) base.filter { it.juzStart == 30 } else base
        if (query.isBlank()) juzFiltered
        else juzFiltered.filter {
            it.name.contains(query.trim(), ignoreCase = true) ||
                it.englishName.contains(query.trim(), ignoreCase = true) ||
                it.id.toString() == query.trim()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QuranSeedData.allSurahsMetadata)

    private var ayahPlayer: ExoPlayer? = null
    private var activePagePlaylist: List<MushafAyahEntity> = emptyList()
    private var pauseTimerJob: Job? = null
    private var wordProgressJob: Job? = null
    private var pageSelectionJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            if (!hasExplicitPageSelection) {
                val prefPage = prefs.lastMushafPage.first().coerceIn(1, 604)
                if (!hasExplicitPageSelection) {
                    _currentMushafPage.value = prefPage
                    savedStateHandle[KEY_CURRENT_MUSHAF_PAGE] = prefPage
                }
            }
        }
        viewModelScope.launch {
            combine(_isMushafOpen, mushafEdition) { isOpen, edition -> isOpen to edition }
                .distinctUntilChanged()
                .collect { (isOpen, ed) ->
                    if (isOpen) {
                        ensureHighlightMapForPage(_currentMushafPage.value, ed)
                    }
                }
        }
    }

    fun mapKey(edition: MushafEdition, pageNumber: Int): String = "${edition.code}:$pageNumber"

    fun observeMushafPage(pageNumber: Int): Flow<List<MushafAyahEntity>> =
        dao.getMushafPageFlow(pageNumber)

    fun openMushafBook(pageNumber: Int = lastMushafPage.value, enableMuallim: Boolean = false) {
        val target = pageNumber.coerceIn(1, 604)
        hasExplicitPageSelection = true
        _currentMushafPage.value = target
        _isMushafOpen.value = true
        savedStateHandle[KEY_CURRENT_MUSHAF_PAGE] = target
        savedStateHandle[KEY_IS_MUSHAF_OPEN] = true
        if (enableMuallim) {
            _muallimState.update { it.copy(isMuallimMode = true) }
            savedStateHandle[KEY_MUALLIM_MODE] = true
        }
        onMushafPageSelected(target)
    }

    fun openSurahInMushaf(surahId: Int) {
        val startPage = QuranSeedData.startPageForSurah(surahId)
        openMushafBook(startPage)
    }

    fun closeMushafBook() {
        stopAudio()
        _isMushafOpen.value = false
        savedStateHandle[KEY_IS_MUSHAF_OPEN] = false
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { com.example.widget.HidayatWidgetUpdater.updateAllWidgets(app) }
        }
    }

    fun toggleMushafPaperTheme() {
        viewModelScope.launch {
            prefs.setMushafSepiaDark(!mushafSepiaDark.value)
        }
    }

    fun setMushafEdition(edition: MushafEdition) {
        viewModelScope.launch {
            prefs.setMushafEdition(edition.code)
            ensureHighlightMapForPage(_currentMushafPage.value, edition)
        }
    }

    fun setMushafDisplayMode(mode: MushafDisplayMode) {
        viewModelScope.launch {
            prefs.setMushafDisplayMode(mode.code)
        }
    }

    suspend fun loadTajweedFallbackPage(pageNumber: Int): List<AlQuranPageAyah> {
        tajweedFallbackCache.get(pageNumber)?.let { return it }
        return try {
            val resp = IslamicNetworkClient.quranApi.getTajweedMushafPage(pageNumber)
            val list = resp.data?.ayahs ?: emptyList()
            if (list.isNotEmpty()) tajweedFallbackCache.put(pageNumber, list)
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun toggleMushafBookmarkPage(pageNumber: Int) {
        viewModelScope.launch {
            prefs.toggleMushafBookmarkPage(pageNumber)
        }
    }

    fun onMushafPageSelected(pageNumber: Int) {
        val target = pageNumber.coerceIn(1, 604)
        hasExplicitPageSelection = true
        _currentMushafPage.value = target
        savedStateHandle[KEY_CURRENT_MUSHAF_PAGE] = target
        val edition = mushafEdition.value
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val cal = java.util.Calendar.getInstance()
        val today = fmt.format(cal.time)
        cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        val yesterday = fmt.format(cal.time)
        pageSelectionJob?.cancel()
        pageSelectionJob = viewModelScope.launch {
            prefs.recordMushafPageRead(target, today, yesterday)
            repository.loadMushafPageIfNeeded(target)
            ensureHighlightMapForPage(target, edition)
            if (target + 1 <= 604) {
                launch {
                    repository.loadMushafPageIfNeeded(target + 1)
                    ensureHighlightMapForPage(target + 1, edition)
                }
            }
        }
    }

    /**
     * Analyzes the actual loaded Mushaf bitmap on a worker dispatcher to lock highlights inside
     * the exact ornate/printed border of that scan (Madani HD vs Color Tajweed).
     */
    fun analyzeLoadedPageBitmap(pageNumber: Int, edition: MushafEdition, bitmap: Bitmap) {
        val key = mapKey(edition, pageNumber)
        if (detectedFramesByKey.get(key) != null) return
        viewModelScope.launch {
            val detected = withContext(Dispatchers.Default) {
                MushafFrameDetector.detectFromBitmap(bitmap, pageNumber, edition)
            }
            detectedFramesByKey.put(key, detected)
            rebuildMapWithKnownData(pageNumber, edition)
        }
    }

    fun ensureHighlightMapForPage(
        pageNumber: Int,
        edition: MushafEdition = mushafEdition.value
    ) {
        val target = pageNumber.coerceIn(1, 604)
        viewModelScope.launch {
            rebuildMapWithKnownData(target, edition)
            if (quranComPageVersesCache.get(target) == null) {
                try {
                    val response = IslamicNetworkClient.quranComApi.getVersesByPageWithWords(target)
                    if (response.verses.isNotEmpty()) {
                        quranComPageVersesCache.put(target, response.verses)
                        rebuildMapWithKnownData(target, edition)
                    }
                } catch (_: Exception) {
                }
            }
        }
    }

    private suspend fun rebuildMapWithKnownData(pageNumber: Int, edition: MushafEdition) {
        val pageAyahs = dao.getMushafPageFlow(pageNumber).first()
        val key = mapKey(edition, pageNumber)
        val frame = detectedFramesByKey.get(key)
        val quranComVerses = quranComPageVersesCache.get(pageNumber)
        val builtMap = when {
            quranComVerses != null -> MuallimPageLayoutMapper.mapFromQuranComVerses(
                pageNumber = pageNumber,
                verses = quranComVerses,
                pageAyahs = pageAyahs,
                edition = edition,
                customFrame = frame
            )
            pageAyahs.isNotEmpty() -> MuallimPageLayoutMapper.buildOfflineFallbackMap(
                pageNumber = pageNumber,
                pageAyahs = pageAyahs,
                edition = edition,
                customFrame = frame
            )
            else -> null
        }
        if (builtMap != null && builtMap.boxesByKey.isNotEmpty()) {
            _highlightMapsByKey.update { current ->
                val next = LinkedHashMap(current)
                next[key] = builtMap
                while (next.size > maxPageCacheEntries) {
                    val eldestKey = next.keys.firstOrNull() ?: break
                    next.remove(eldestKey)
                }
                next
            }
        }
    }

    // === Interactive Muallim (Teacher Mushaf) Mode ===
    fun toggleMuallimMode(explicit: Boolean? = null) {
        val next = explicit ?: !_muallimState.value.isMuallimMode
        _muallimState.update { it.copy(isMuallimMode = next, errorMessage = null) }
        savedStateHandle[KEY_MUALLIM_MODE] = next
        if (next) {
            ensureHighlightMapForPage(_currentMushafPage.value, mushafEdition.value)
        } else {
            stopAudio()
        }
    }

    fun consumeAutoAdvanceSignal() {
        _autoAdvancePageSignal.value = null
    }

    fun playOrPauseMuallim(pageNumber: Int) {
        val state = _muallimState.value
        val player = ayahPlayer
        if (state.isPlaying && player != null) {
            if (state.isPaused) {
                player.play()
                _muallimState.update { it.copy(isPaused = false) }
            } else {
                player.pause()
                _muallimState.update { it.copy(isPaused = true) }
            }
            return
        }
        viewModelScope.launch {
            if (!_muallimState.value.isMuallimMode) {
                _muallimState.update { it.copy(isMuallimMode = true) }
            }
            val ayahs = ensurePageAyahsLoaded(pageNumber)
            if (ayahs.isNotEmpty()) {
                val rangeStart = _muallimState.value.rangeStartGlobalId
                val startAyah = if (rangeStart != null) {
                    ayahs.firstOrNull { it.globalAyahId == rangeStart } ?: ayahs.first()
                } else {
                    ayahs.first()
                }
                startRecitingAyah(ayahs, startAyah)
            }
        }
    }

    fun playFromAyahOnPage(pageNumber: Int, ayah: MushafAyahEntity) {
        viewModelScope.launch {
            val ayahs = ensurePageAyahsLoaded(pageNumber)
            val list = if (ayahs.isNotEmpty()) ayahs else listOf(ayah)
            _muallimState.update { it.copy(isMuallimMode = true) }
            startRecitingAyah(list, ayah)
        }
    }

    fun handlePageTapInMuallim(pageNumber: Int, edition: MushafEdition, normX: Float, normY: Float): Boolean {
        val key = mapKey(edition, pageNumber)
        val map = _highlightMapsByKey.value[key] ?: return false
        val hit = map.hitTest(normX, normY) ?: return false
        viewModelScope.launch {
            val ayahs = ensurePageAyahsLoaded(pageNumber)
            val targetAyah = ayahs.firstOrNull { it.surahId == hit.first && it.ayahNumber == hit.second }
                ?: return@launch
            startRecitingAyah(ayahs, targetAyah)
        }
        return true
    }

    fun playNextAyah() {
        val active = _muallimState.value.activeAyah ?: return
        val list = activePagePlaylist
        val idx = list.indexOfFirst { it.globalAyahId == active.globalAyahId }
        if (idx in 0 until (list.size - 1)) {
            startRecitingAyah(list, list[idx + 1])
        } else if (active.pageNumber < 604) {
            advanceToPageAndPlay(active.pageNumber + 1)
        }
    }

    fun playPreviousAyah() {
        val active = _muallimState.value.activeAyah ?: return
        val list = activePagePlaylist
        val idx = list.indexOfFirst { it.globalAyahId == active.globalAyahId }
        if (idx > 0) {
            startRecitingAyah(list, list[idx - 1])
        } else if (active.pageNumber > 1) {
            viewModelScope.launch {
                val prevAyahs = ensurePageAyahsLoaded(active.pageNumber - 1)
                if (prevAyahs.isNotEmpty()) {
                    _autoAdvancePageSignal.value = active.pageNumber - 1
                    startRecitingAyah(prevAyahs, prevAyahs.last())
                }
            }
        }
    }

    fun cycleAyahRepeat() {
        val order = listOf(1, 2, 3, 5, 0)
        val curr = _muallimState.value.repeatPerAyah
        val next = order[(order.indexOf(curr) + 1) % order.size]
        savedStateHandle[KEY_MUALLIM_REPEAT] = next
        _muallimState.update { it.copy(repeatPerAyah = next, remainingRepeats = if (next == 0) 999 else next) }
    }

    fun cyclePlaybackSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
        val curr = _muallimState.value.playbackSpeed
        val idx = speeds.indexOfFirst { kotlin.math.abs(it - curr) < 0.05f }
        val next = speeds[(idx + 1) % speeds.size]
        savedStateHandle[KEY_MUALLIM_SPEED] = next
        _muallimState.update { it.copy(playbackSpeed = next) }
        ayahPlayer?.playbackParameters = PlaybackParameters(next)
    }

    fun cycleStudentPause() {
        val pauses = listOf(0, 2, 4, 6)
        val curr = _muallimState.value.pauseBetweenAyahsSec
        val next = pauses[(pauses.indexOf(curr) + 1) % pauses.size]
        savedStateHandle[KEY_MUALLIM_PAUSE] = next
        _muallimState.update { it.copy(pauseBetweenAyahsSec = next) }
    }

    fun toggleLoopPage() {
        val next = !_muallimState.value.loopPage
        savedStateHandle[KEY_MUALLIM_LOOP_PAGE] = next
        _muallimState.update { it.copy(loopPage = next) }
    }

    fun toggleAutoFlip() {
        val next = !_muallimState.value.autoFlipPages
        savedStateHandle[KEY_MUALLIM_AUTO_FLIP] = next
        _muallimState.update { it.copy(autoFlipPages = next) }
    }

    fun setHifzRangeBound(ayah: MushafAyahEntity) {
        val state = _muallimState.value
        val s = state.rangeStartGlobalId
        val e = state.rangeEndGlobalId
        when {
            s == null || e != null -> {
                _muallimState.update {
                    it.copy(rangeStartGlobalId = ayah.globalAyahId, rangeEndGlobalId = null)
                }
            }
            ayah.globalAyahId >= s -> {
                _muallimState.update {
                    it.copy(rangeEndGlobalId = ayah.globalAyahId)
                }
            }
            else -> {
                _muallimState.update {
                    it.copy(rangeStartGlobalId = ayah.globalAyahId, rangeEndGlobalId = s)
                }
            }
        }
    }

    fun clearHifzRange() {
        _muallimState.update { it.copy(rangeStartGlobalId = null, rangeEndGlobalId = null) }
    }

    fun loadTafsirForAyah(ayah: MushafAyahEntity) {
        viewModelScope.launch {
            _isLoadingTafsir.value = true
            _activeAyahTafsir.value = null
            val local = runCatching {
                dao.getAyahsForSurah(ayah.surahId).first()
                    .firstOrNull { it.ayahNumber == ayah.ayahNumber }
                    ?.tafsir.orEmpty()
            }.getOrDefault("")
            if (local.isNotBlank()) {
                _activeAyahTafsir.value = ayah.globalAyahId to local
                _isLoadingTafsir.value = false
                return@launch
            }
            val remote = runCatching {
                IslamicNetworkClient.quranApi.getAyahTafsir(ayah.globalAyahId).data?.text.orEmpty()
            }.getOrDefault("")
            _activeAyahTafsir.value = ayah.globalAyahId to (
                remote.ifBlank { "تعذر جلب التفسير حاليًا؛ يرجى التحقق من اتصال الإنترنت." }
            )
            _isLoadingTafsir.value = false
        }
    }

    fun clearTafsirSheet() {
        _activeAyahTafsir.value = null
    }

    private suspend fun ensurePageAyahsLoaded(pageNumber: Int): List<MushafAyahEntity> {
        var ayahs = dao.getMushafPageFlow(pageNumber).first()
        if (ayahs.isEmpty()) {
            repository.loadMushafPageIfNeeded(pageNumber, forceRefresh = true)
            ayahs = dao.getMushafPageFlow(pageNumber).first()
        }
        ensureHighlightMapForPage(pageNumber, mushafEdition.value)
        return ayahs
    }

    private fun startRecitingAyah(playlist: List<MushafAyahEntity>, ayah: MushafAyahEntity) {
        pauseTimerJob?.cancel()
        activePagePlaylist = playlist
        val repeatSetting = _muallimState.value.repeatPerAyah
        val initialRemaining = if (repeatSetting == 0) 999 else repeatSetting.coerceAtLeast(1)
        _muallimState.update {
            it.copy(
                isPlaying = true,
                isPaused = false,
                isWaitingStudentRepeat = false,
                studentPauseCountdownSec = 0,
                activeAyah = ayah,
                activeWordIndex = 0,
                activeWordCharProgress = 0f,
                ayahPlaybackFraction = 0f,
                remainingRepeats = initialRemaining,
                errorMessage = null
            )
        }
        prefetchQuranComWordSegments(selectedReciter.value, ayah)
        playGlobalAyahId(ayah.globalAyahId)
        startWordProgressTracker(ayah)
    }

    private fun prefetchQuranComWordSegments(reciterId: String, ayah: MushafAyahEntity) {
        val quranComRecitationId = when (reciterId) {
            "ar.husary" -> 6
            "ar.husarymujawwad" -> 12
            "ar.minshawi" -> 9
            "ar.minshawimujawwad" -> 8
            "ar.alafasy" -> 7
            "ar.abdulbasitmurattal" -> 2
            "ar.mahermuaiqly" -> 10
            else -> return
        }
        val verseKey = "${ayah.surahId}:${ayah.ayahNumber}"
        val cacheKey = "$reciterId:$verseKey"
        if (wordSegmentsCache.get(cacheKey) != null) return
        viewModelScope.launch {
            try {
                val resp = IslamicNetworkClient.quranComApi.getAyahAudioSegments(quranComRecitationId, verseKey)
                val segs = resp.audioFiles.firstOrNull()?.segments.orEmpty()
                if (segs.isNotEmpty()) {
                    wordSegmentsCache.put(cacheKey, segs)
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun startWordProgressTracker(ayah: MushafAyahEntity) {
        wordProgressJob?.cancel()
        wordProgressJob = viewModelScope.launch {
            while (_isMushafOpen.value &&
                _muallimState.value.isPlaying &&
                _muallimState.value.activeAyah?.globalAyahId == ayah.globalAyahId
            ) {
                val st = _muallimState.value
                if (!st.isPaused && !st.isWaitingStudentRepeat && !st.isBuffering) {
                    val player = ayahPlayer
                    val posMs = player?.currentPosition ?: 0L
                    val durMs = player?.duration?.takeIf { it > 0L } ?: 0L
                    if (durMs > 0L) {
                        val edition = mushafEdition.value
                        val map = _highlightMapsByKey.value[mapKey(edition, ayah.pageNumber)]
                        val wordBoxes = map?.wordBoxesForAyah(ayah.surahId, ayah.ayahNumber).orEmpty()
                        val segs = wordSegmentsCache.get("${selectedReciter.value}:${ayah.surahId}:${ayah.ayahNumber}").orEmpty()
                        val cursor = MuallimPageLayoutMapper.resolveWordCursor(posMs, durMs, wordBoxes, segs)
                        val wordChanged = cursor.activeWordIndex != st.activeWordIndex
                        val charChanged = kotlin.math.abs(cursor.activeWordCharProgress - st.activeWordCharProgress) >= 0.03f
                        val fracChanged = kotlin.math.abs(cursor.totalAyahFraction - st.ayahPlaybackFraction) >= 0.015f
                        if (wordChanged || charChanged || fracChanged) {
                            _muallimState.update {
                                if (it.activeAyah?.globalAyahId == ayah.globalAyahId) {
                                    it.copy(
                                        activeWordIndex = cursor.activeWordIndex,
                                        activeWordCharProgress = cursor.activeWordCharProgress,
                                        ayahPlaybackFraction = cursor.totalAyahFraction
                                    )
                                } else it
                            }
                        }
                    }
                }
                delay(40L)
            }
        }
    }

    private fun advanceToPageAndPlay(nextPage: Int) {
        val target = nextPage.coerceIn(1, 604)
        viewModelScope.launch {
            _autoAdvancePageSignal.value = target
            val nextAyahs = ensurePageAyahsLoaded(target)
            if (nextAyahs.isNotEmpty()) {
                startRecitingAyah(nextAyahs, nextAyahs.first())
            } else {
                stopAudio()
            }
        }
    }

    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
        savedStateHandle[KEY_SEARCH_QUERY] = q
    }

    fun setJuzFilter(juz: Int) {
        _juzFilter.value = juz
        savedStateHandle[KEY_JUZ_FILTER] = juz
    }

    fun setIndexTab(tab: QuranIndexTab) {
        _indexTab.value = tab
        savedStateHandle[KEY_INDEX_TAB] = tab.name
    }

    fun setReciter(reciterId: String) {
        val wasPlayingAyah = _muallimState.value.activeAyah
        val wasPlaying = _muallimState.value.isPlaying
        viewModelScope.launch {
            prefs.setQuranReciter(reciterId)
            if (wasPlaying && wasPlayingAyah != null) {
                startRecitingAyah(activePagePlaylist, wasPlayingAyah)
            }
        }
    }

    private fun playGlobalAyahId(globalAyahId: Int) {
        val player = getOrCreatePlayer()
        val reciter = selectedReciter.value
        val bitrate = when (reciter) {
            "ar.alafasy", "ar.husary", "ar.minshawi", "ar.husarymujawwad" -> 128
            else -> 64
        }
        val url = "https://cdn.islamic.network/quran/audio/$bitrate/$reciter/$globalAyahId.mp3"
        _playingAyahId.value = globalAyahId
        _audioBuffering.value = true
        _muallimState.update { it.copy(isBuffering = true, isPlaying = true, isPaused = false, errorMessage = null) }
        player.playbackParameters = PlaybackParameters(_muallimState.value.playbackSpeed)
        player.setMediaItem(MediaItem.fromUri(url))
        player.prepare()
        player.play()
    }

    fun stopAudio() {
        pauseTimerJob?.cancel()
        pauseTimerJob = null
        wordProgressJob?.cancel()
        wordProgressJob = null
        ayahPlayer?.stop()
        _playingAyahId.value = null
        _audioBuffering.value = false
        _muallimState.update {
            it.copy(
                isPlaying = false,
                isPaused = false,
                isBuffering = false,
                isWaitingStudentRepeat = false,
                studentPauseCountdownSec = 0,
                activeWordIndex = 0,
                activeWordCharProgress = 0f,
                ayahPlaybackFraction = 0f,
                activeAyah = null,
                errorMessage = null
            )
        }
    }

    private fun getOrCreatePlayer(): ExoPlayer {
        ayahPlayer?.let { return it }
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()

        return ExoPlayer.Builder(app)
            .setAudioAttributes(audioAttributes, true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
            .apply {
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        val buffering = playbackState == Player.STATE_BUFFERING
                        _audioBuffering.value = buffering
                        _muallimState.update { it.copy(isBuffering = buffering) }
                        if (playbackState == Player.STATE_ENDED) {
                            onAyahPlaybackCompleted()
                        }
                    }

                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        wordProgressJob?.cancel()
                        _audioBuffering.value = false
                        _muallimState.update {
                            it.copy(
                                isPlaying = false,
                                isBuffering = false,
                                errorMessage = "تعذر تحميل التلاوة الصوتية؛ تأكد من الإنترنت أو جرّب قارئًا آخر"
                            )
                        }
                        _playingAyahId.value = null
                    }
                })
                ayahPlayer = this
            }
    }

    private fun onAyahPlaybackCompleted() {
        val state = _muallimState.value
        val active = state.activeAyah ?: run {
            stopAudio()
            return
        }
        _muallimState.update {
            it.copy(activeWordCharProgress = 1f, ayahPlaybackFraction = 1f)
        }

        val pauseSec = state.pauseBetweenAyahsSec
        pauseTimerJob?.cancel()
        pauseTimerJob = viewModelScope.launch {
            if (pauseSec > 0) {
                for (rem in pauseSec downTo 1) {
                    _muallimState.update {
                        it.copy(isWaitingStudentRepeat = true, studentPauseCountdownSec = rem)
                    }
                    delay(1000L)
                }
                _muallimState.update {
                    it.copy(isWaitingStudentRepeat = false, studentPauseCountdownSec = 0)
                }
            }

            if (state.repeatPerAyah == 0) {
                playGlobalAyahId(active.globalAyahId)
                startWordProgressTracker(active)
                return@launch
            }
            if (state.remainingRepeats > 1) {
                _muallimState.update { it.copy(remainingRepeats = state.remainingRepeats - 1) }
                playGlobalAyahId(active.globalAyahId)
                startWordProgressTracker(active)
                return@launch
            }

            val list = activePagePlaylist
            val idx = list.indexOfFirst { it.globalAyahId == active.globalAyahId }

            val rangeStart = state.rangeStartGlobalId
            val rangeEnd = state.rangeEndGlobalId
            if (rangeStart != null && rangeEnd != null) {
                val rangeList = list.filter { it.globalAyahId in rangeStart..rangeEnd }
                val rIdx = rangeList.indexOfFirst { it.globalAyahId == active.globalAyahId }
                if (rangeList.isNotEmpty()) {
                    val nextRangeAyah = if (rIdx in 0 until (rangeList.size - 1)) rangeList[rIdx + 1] else rangeList.first()
                    startRecitingAyah(list, nextRangeAyah)
                    return@launch
                }
            }

            if (idx != -1 && idx + 1 < list.size) {
                startRecitingAyah(list, list[idx + 1])
            } else if (state.loopPage && list.isNotEmpty()) {
                startRecitingAyah(list, list.first())
            } else if (state.autoFlipPages && active.pageNumber < 604) {
                advanceToPageAndPlay(active.pageNumber + 1)
            } else {
                stopAudio()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        pauseTimerJob?.cancel()
        wordProgressJob?.cancel()
        ayahPlayer?.release()
        ayahPlayer = null
    }
}
