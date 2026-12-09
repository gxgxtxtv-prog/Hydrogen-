package com.example.viewmodel

import android.app.Application
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.HidayatApplication
import com.example.data.AzkarCategory
import com.example.data.AzkarProgress
import com.example.data.AzkarSeedData
import com.example.data.DhikrEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DhikrProgressItem(
    val id: Int,
    val categoryId: Int,
    val title: String,
    val text: String,
    val maxCount: Int,
    val virtue: String = "",
    val currentCount: Int = 0
)

data class AzkarCategorySummary(
    val category: AzkarCategory,
    val dhikrCount: Int,
    val completedDhikrCount: Int,
    val progress: Float
)

data class TasbihPreset(
    val phrase: String,
    val subtitle: String
)

@OptIn(ExperimentalCoroutinesApi::class)
class AzkarViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as HidayatApplication
    private val dao = app.database.hidayatDao()
    private val prefs = app.preferences
    private val repository = app.repository

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    private val _currentDateKey = MutableStateFlow(todayKey())

    fun refreshDateIfNeeded() {
        val nowKey = todayKey()
        if (_currentDateKey.value != nowKey) {
            _currentDateKey.value = nowKey
        }
    }

    // Smart suggested category based on time of day: Morning (<15h), Evening (>=15h)
    val recommendedCategoryId: Int = if (Calendar.getInstance().get(Calendar.HOUR_OF_DAY) >= 15) 2 else 1

    private val _selectedCategoryId = MutableStateFlow(recommendedCategoryId)
    val selectedCategoryId: StateFlow<Int> = _selectedCategoryId.asStateFlow()

    // Null = Categories Hub page; Non-null = Inside dedicated page-by-page Azkar reader
    private val _activeCategoryId = MutableStateFlow<Int?>(null)
    val activeCategoryId: StateFlow<Int?> = _activeCategoryId.asStateFlow()

    private val _autoAdvance = MutableStateFlow(true)
    val autoAdvance: StateFlow<Boolean> = _autoAdvance.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _speakingDhikrId = MutableStateFlow<Int?>(null)
    val speakingDhikrId: StateFlow<Int?> = _speakingDhikrId.asStateFlow()

    val categories: StateFlow<List<AzkarCategory>> = dao.getCategoriesFlow()
        .map { it.ifEmpty { AzkarSeedData.categories } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AzkarSeedData.categories)

    private val todayProgressFlow: Flow<List<AzkarProgress>> = _currentDateKey.flatMapLatest { date ->
        dao.getProgressForDate(date)
    }

    val categorySummaries: StateFlow<List<AzkarCategorySummary>> = combine(
        categories,
        dao.getAllAzkarFlow(),
        todayProgressFlow
    ) { cats, allAzkar, progressList ->
        val progressMap = progressList.associateBy { it.dhikrId }
        val grouped = allAzkar.groupBy { it.categoryId }
        cats.map { cat ->
            val items = grouped[cat.id].orEmpty()
            val totalRepeats = items.sumOf { it.maxCount }
            val doneRepeats = items.sumOf { (progressMap[it.id]?.currentCount ?: 0).coerceAtMost(it.maxCount) }
            val completedItems = items.count { (progressMap[it.id]?.currentCount ?: 0) >= it.maxCount }
            val ratio = if (totalRepeats > 0) doneRepeats.toFloat() / totalRepeats.toFloat() else 0f
            AzkarCategorySummary(
                category = cat,
                dhikrCount = items.size,
                completedDhikrCount = completedItems,
                progress = ratio.coerceIn(0f, 1f)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val categoryAzkarFlow: Flow<List<DhikrEntity>> = _selectedCategoryId.flatMapLatest { catId ->
        dao.getAzkarByCategoryFlow(catId)
    }

    val azkarList: StateFlow<List<DhikrProgressItem>> = combine(
        categoryAzkarFlow,
        dao.getAllAzkarFlow(),
        todayProgressFlow,
        _searchQuery
    ) { catAzkar, allAzkar, progressList, query ->
        val source = if (query.isBlank()) catAzkar else allAzkar
        val progressMap = progressList.associateBy { it.dhikrId }
        val mapped = source.map { dbItem ->
            DhikrProgressItem(
                id = dbItem.id,
                categoryId = dbItem.categoryId,
                title = dbItem.title,
                text = dbItem.text,
                maxCount = dbItem.maxCount,
                virtue = dbItem.virtue,
                currentCount = (progressMap[dbItem.id]?.currentCount ?: 0).coerceAtMost(dbItem.maxCount)
            )
        }
        if (query.isBlank()) mapped
        else mapped.filter {
            it.title.contains(query.trim(), ignoreCase = true) ||
                it.text.contains(query.trim(), ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchResults: StateFlow<List<DhikrProgressItem>> = combine(
        dao.getAllAzkarFlow(),
        todayProgressFlow,
        _searchQuery
    ) { allAzkar, progressList, query ->
        val trimmed = query.trim()
        if (trimmed.length < 2) emptyList()
        else {
            val progressMap = progressList.associateBy { it.dhikrId }
            allAzkar.filter {
                it.title.contains(trimmed, ignoreCase = true) ||
                    it.text.contains(trimmed, ignoreCase = true)
            }.map { dbItem ->
                DhikrProgressItem(
                    id = dbItem.id,
                    categoryId = dbItem.categoryId,
                    title = dbItem.title,
                    text = dbItem.text,
                    maxCount = dbItem.maxCount,
                    virtue = dbItem.virtue,
                    currentCount = (progressMap[dbItem.id]?.currentCount ?: 0).coerceAtMost(dbItem.maxCount)
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val progress: StateFlow<Float> = combine(
        categoryAzkarFlow,
        todayProgressFlow
    ) { azkar, progressList ->
        val progressMap = progressList.associateBy { it.dhikrId }
        val total = azkar.sumOf { it.maxCount }
        val completed = azkar.sumOf { (progressMap[it.id]?.currentCount ?: 0).coerceAtMost(it.maxCount) }
        if (total > 0) completed.toFloat() / total.toFloat() else 0f
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0f)

    // Electronic Tasbih State
    val tasbihPresets = listOf(
        TasbihPreset("سُبْحَانَ اللَّهِ", "تنزيه الله عن كل نقص"),
        TasbihPreset("الْحَمْدُ لِلَّهِ", "الشكر والثناء على نعم الله"),
        TasbihPreset("اللَّهُ أَكْبَرُ", "تعظيم الله فوق كل شيء"),
        TasbihPreset("لَا إِلَهَ إِلَّا اللَّهُ", "كلمة التوحيد الخالص"),
        TasbihPreset("أَسْتَغْفِرُ اللَّهَ", "طلب المغفرة والرحمة"),
        TasbihPreset("اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ", "الصلاة والسلام على النبي ﷺ")
    )

    private val _tasbihCurrentCount = MutableStateFlow(0)
    val tasbihCurrentCount: StateFlow<Int> = _tasbihCurrentCount.asStateFlow()

    val tasbihTarget: StateFlow<Int> = prefs.tasbihTarget
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 33)

    val tasbihPresetIndex: StateFlow<Int> = prefs.tasbihPresetIndex
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val tasbihToday: StateFlow<Int> = combine(prefs.tasbihToday, prefs.tasbihDate, _currentDateKey) { count, date, curDate ->
        if (date == curDate) count else 0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val tasbihTotal: StateFlow<Int> = prefs.tasbihTotal
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var isTtsInitializing = false
    private var pendingSpeakItem: DhikrProgressItem? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    private fun ensureTtsAndSpeak(item: DhikrProgressItem) {
        if (ttsReady && tts != null) {
            _speakingDhikrId.value = item.id
            tts?.speak(item.text, TextToSpeech.QUEUE_FLUSH, null, "dhikr_${item.id}")
            return
        }
        pendingSpeakItem = item
        _speakingDhikrId.value = item.id
        if (isTtsInitializing) return
        isTtsInitializing = true
        tts = TextToSpeech(app) { status ->
            isTtsInitializing = false
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale.forLanguageTag("ar"))
                ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        _speakingDhikrId.value = null
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _speakingDhikrId.value = null
                    }
                })
                val queued = pendingSpeakItem
                pendingSpeakItem = null
                if (ttsReady && queued != null && _speakingDhikrId.value == queued.id) {
                    tts?.speak(queued.text, TextToSpeech.QUEUE_FLUSH, null, "dhikr_${queued.id}")
                } else {
                    _speakingDhikrId.value = null
                }
            } else {
                pendingSpeakItem = null
                _speakingDhikrId.value = null
            }
        }
    }

    fun openCategory(categoryId: Int) {
        refreshDateIfNeeded()
        _selectedCategoryId.value = categoryId
        _activeCategoryId.value = categoryId
        _searchQuery.value = ""
    }

    fun closeCategory() {
        tts?.stop()
        _speakingDhikrId.value = null
        _activeCategoryId.value = null
    }

    fun selectCategory(categoryId: Int) {
        refreshDateIfNeeded()
        _selectedCategoryId.value = categoryId
        _searchQuery.value = ""
    }

    fun toggleAutoAdvance() {
        _autoAdvance.value = !_autoAdvance.value
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun incrementDhikr(dhikrId: Int): Boolean {
        refreshDateIfNeeded()
        val item = azkarList.value.find { it.id == dhikrId } ?: return false
        if (item.currentCount >= item.maxCount) return false
        val nextCount = item.currentCount + 1
        val date = todayKey()
        viewModelScope.launch {
            dao.insertProgress(
                AzkarProgress(
                    dhikrId = dhikrId,
                    currentCount = nextCount,
                    date = date
                )
            )
        }
        return nextCount >= item.maxCount
    }

    fun resetCurrentCategory() {
        val date = todayKey()
        _currentDateKey.value = date
        viewModelScope.launch {
            dao.resetCategoryProgress(_selectedCategoryId.value, date)
        }
    }

    fun toggleSpeakDhikr(item: DhikrProgressItem) {
        if (_speakingDhikrId.value == item.id) {
            pendingSpeakItem = null
            tts?.stop()
            _speakingDhikrId.value = null
            return
        }
        ensureTtsAndSpeak(item)
    }

    fun incrementTasbih(): Boolean {
        val target = tasbihTarget.value
        val next = _tasbihCurrentCount.value + 1
        val reachedTarget = target > 0 && next >= target
        _tasbihCurrentCount.value = if (target > 0 && next > target) 1 else next

        val date = todayKey()
        _currentDateKey.value = date
        viewModelScope.launch {
            val savedDate = prefs.tasbihDate.first()
            val baseToday = if (savedDate == date) prefs.tasbihToday.first() else 0
            val newToday = baseToday + 1
            val newTotal = prefs.tasbihTotal.first() + 1
            prefs.updateTasbihStats(newToday, newTotal, date)
        }
        return reachedTarget
    }

    fun resetTasbihSession() {
        _tasbihCurrentCount.value = 0
    }

    fun setTasbihTarget(target: Int) {
        viewModelScope.launch {
            prefs.setTasbihTarget(target)
            _tasbihCurrentCount.value = 0
        }
    }

    fun selectTasbihPreset(index: Int) {
        viewModelScope.launch {
            prefs.setTasbihPresetIndex(index)
            _tasbihCurrentCount.value = 0
        }
    }

    override fun onCleared() {
        super.onCleared()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
