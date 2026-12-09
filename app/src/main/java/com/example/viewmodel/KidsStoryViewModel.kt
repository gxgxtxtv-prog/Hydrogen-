package com.example.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.HidayatApplication
import com.example.data.KidsStoryCatalog
import com.example.domain.ArabicSearchNormalizer
import com.example.domain.KidsAgeGroup
import com.example.domain.KidsAgeLevelContent
import com.example.domain.KidsBookmarkRecord
import com.example.domain.KidsIllustrationAsset
import com.example.domain.KidsOrderStep
import com.example.domain.KidsReadingProgressRecord
import com.example.domain.KidsStoryBook
import com.example.domain.KidsStoryCategory
import com.example.domain.KidsStoryContentCache
import com.example.domain.KidsStoryOrderingEvaluator
import com.example.domain.StoryCompletionStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class KidsCatalogUiState(
    val selectedCategory: KidsStoryCategory? = null,
    val selectedAgeGroup: KidsAgeGroup = KidsAgeGroup.AGE_7_9,
    val selectedStatus: StoryCompletionStatus? = null,
    val favoritesOnly: Boolean = false,
    val searchQuery: String = "",
    val allBooks: List<KidsStoryBook> = KidsStoryCatalog.books,
    val filteredBooks: List<KidsStoryBook> = KidsStoryCatalog.books,
    val continueReadingItems: List<Pair<KidsStoryBook, KidsReadingProgressRecord>> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val progressMap: Map<String, KidsReadingProgressRecord> = emptyMap(),
    val bookmarks: List<KidsBookmarkRecord> = emptyList(),
    val categoryCounts: Map<KidsStoryCategory, Int> = KidsStoryCatalog.categoryCounts,
    val completeCount: Int = KidsStoryCatalog.completeCount(),
    val partialCount: Int = KidsStoryCatalog.partialCount()
)

@Immutable
data class KidsOrderingFeedback(
    val isSolvedCorrectly: Boolean,
    val matchedCount: Int,
    val totalCount: Int
)

@Immutable
data class KidsReaderUiState(
    val activeBook: KidsStoryBook? = null,
    val selectedAgeGroup: KidsAgeGroup = KidsAgeGroup.AGE_7_9,
    val resolvedAgeGroup: KidsAgeGroup = KidsAgeGroup.AGE_7_9,
    val isFallbackContent: Boolean = false,
    val levelContent: KidsAgeLevelContent? = null,
    val currentPageIndex: Int = 0, // 0..totalPages-1 = story pages, totalPages = end-of-story interactive suite
    val fontSizeSp: Float = 21f,
    val warmPaperMode: Boolean = true,
    val selectedQuizAnswers: Map<String, Int> = emptyMap(),
    val isQuizSubmitted: Boolean = false,
    val orderingSteps: List<KidsOrderStep> = emptyList(),
    val orderingFeedback: KidsOrderingFeedback? = null,
    val isPracticalActivityCompleted: Boolean = false,
    val zoomedIllustration: KidsIllustrationAsset? = null
) {
    val totalStoryPages: Int
        get() = levelContent?.totalPages ?: 0

    val isLearningSuiteScreen: Boolean
        get() = levelContent != null && currentPageIndex >= totalStoryPages
}

class KidsStoryViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = (application as HidayatApplication).preferences

    private val _selectedCategory = MutableStateFlow<KidsStoryCategory?>(null)
    private val _selectedStatus = MutableStateFlow<StoryCompletionStatus?>(null)
    private val _favoritesOnly = MutableStateFlow(false)
    private val _searchQuery = MutableStateFlow("")

    private val _isKidsSectionOpen = MutableStateFlow(false)
    val isKidsSectionOpen: StateFlow<Boolean> = _isKidsSectionOpen.asStateFlow()

    private val _detailBook = MutableStateFlow<KidsStoryBook?>(null)
    val detailBook: StateFlow<KidsStoryBook?> = _detailBook.asStateFlow()

    private val _readerState = MutableStateFlow(KidsReaderUiState())
    val readerState: StateFlow<KidsReaderUiState> = _readerState.asStateFlow()

    private var latestProgressMap: Map<String, KidsReadingProgressRecord> = emptyMap()
    private var latestAgeGroup: KidsAgeGroup = KidsAgeGroup.AGE_7_9
    private var pendingProgressJob: Job? = null

    val bookmarksState: StateFlow<List<KidsBookmarkRecord>> = prefs.kidsBookmarks
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            prefs.kidsAgeGroup.distinctUntilChanged().collect { age ->
                latestAgeGroup = age
            }
        }
        viewModelScope.launch {
            combine(
                prefs.kidsFontSize.distinctUntilChanged(),
                prefs.kidsPaperWarm.distinctUntilChanged()
            ) { size, warm -> size to warm }
                .distinctUntilChanged()
                .collect { (size, warm) ->
                    _readerState.update { state ->
                        if (state.fontSizeSp == size && state.warmPaperMode == warm) state
                        else state.copy(fontSizeSp = size, warmPaperMode = warm)
                    }
                }
        }
        viewModelScope.launch {
            prefs.kidsProgressMap.distinctUntilChanged().collect { map ->
                latestProgressMap = map
            }
        }
    }

    private val filterFlow = combine(
        _selectedCategory,
        prefs.kidsAgeGroup,
        _selectedStatus,
        _favoritesOnly,
        _searchQuery
    ) { category, ageGroup, status, favOnly, query ->
        FilterParams(category, ageGroup, status, favOnly, query)
    }

    private val userDataFlow = combine(
        prefs.kidsFavorites,
        prefs.kidsProgressMap,
        prefs.kidsBookmarks
    ) { favs, progress, bookmarks ->
        Triple(favs, progress, bookmarks)
    }

    val catalogState: StateFlow<KidsCatalogUiState> = combine(
        filterFlow,
        userDataFlow
    ) { filters, (favs, progressMap, bookmarks) ->
        val normQuery = ArabicSearchNormalizer.normalize(filters.query)
        val filtered = KidsStoryCatalog.books.filter { book ->
            val catOk = filters.category == null || book.category == filters.category
            val statusOk = filters.status == null || book.status == filters.status
            val favOk = !filters.favoritesOnly || book.id in favs
            val queryOk = if (normQuery.isBlank()) true else {
                ArabicSearchNormalizer.normalize(book.titleAr).contains(normQuery) ||
                    ArabicSearchNormalizer.normalize(book.subtitleAr).contains(normQuery) ||
                    ArabicSearchNormalizer.normalize(book.descriptionAr).contains(normQuery) ||
                    ArabicSearchNormalizer.normalize(book.keyMoralAr).contains(normQuery) ||
                    ArabicSearchNormalizer.normalize(book.authorOrSource).contains(normQuery)
            }
            catOk && statusOk && favOk && queryOk
        }

        val continueItems = progressMap.values
            .sortedByDescending { it.updatedAtMillis }
            .mapNotNull { rec -> KidsStoryCatalog.findBook(rec.bookId)?.let { it to rec } }
            .take(6)

        KidsCatalogUiState(
            selectedCategory = filters.category,
            selectedAgeGroup = filters.ageGroup,
            selectedStatus = filters.status,
            favoritesOnly = filters.favoritesOnly,
            searchQuery = filters.query,
            allBooks = KidsStoryCatalog.books,
            filteredBooks = filtered,
            continueReadingItems = continueItems,
            favoriteIds = favs,
            progressMap = progressMap,
            bookmarks = bookmarks
        )
    }.distinctUntilChanged()
        .flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KidsCatalogUiState())

    fun selectCategory(category: KidsStoryCategory?) {
        _selectedCategory.value = category
    }

    fun selectAgeGroup(ageGroup: KidsAgeGroup) {
        viewModelScope.launch { prefs.setKidsAgeGroup(ageGroup) }
        if (_readerState.value.activeBook != null) {
            switchReaderAgeGroup(ageGroup)
        }
    }

    fun selectStatusFilter(status: StoryCompletionStatus?) {
        _selectedStatus.value = if (_selectedStatus.value == status) null else status
    }

    fun toggleFavoritesOnly() {
        _favoritesOnly.value = !_favoritesOnly.value
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearFilters() {
        _selectedCategory.value = null
        _selectedStatus.value = null
        _favoritesOnly.value = false
        _searchQuery.value = ""
    }

    fun toggleFavorite(bookId: String) {
        viewModelScope.launch { prefs.toggleKidsFavorite(bookId) }
    }

    fun openKidsSection(targetBookId: String? = null) {
        _isKidsSectionOpen.value = true
        if (!targetBookId.isNullOrBlank()) {
            KidsStoryCatalog.findBook(targetBookId)?.let { openStoryReader(it) }
        }
    }

    fun closeKidsSection() {
        closeStoryReader()
        closeBookDetail()
        KidsStoryContentCache.evictAll()
        _isKidsSectionOpen.value = false
    }

    fun openBookDetail(book: KidsStoryBook) {
        _detailBook.value = book
    }

    fun closeBookDetail() {
        _detailBook.value = null
    }

    fun openStoryReader(
        book: KidsStoryBook,
        ageOverride: KidsAgeGroup? = null,
        startPageIndex: Int? = null
    ) {
        val targetAge = ageOverride ?: latestAgeGroup
        val (resolvedAge, content) = book.resolveContent(targetAge)
        val savedProgress = latestProgressMap[book.id]
        val total = (content?.totalPages ?: 0).coerceAtLeast(1)
        val initialPage = startPageIndex?.coerceIn(0, total)
            ?: if (savedProgress != null && savedProgress.ageGroupName == resolvedAge.name) {
                savedProgress.pageIndex.coerceIn(0, total)
            } else {
                0
            }

        _detailBook.value = null
        _readerState.update { state ->
            state.copy(
                activeBook = book,
                selectedAgeGroup = targetAge,
                resolvedAgeGroup = resolvedAge,
                isFallbackContent = resolvedAge != targetAge,
                levelContent = content,
                currentPageIndex = initialPage,
                selectedQuizAnswers = emptyMap(),
                isQuizSubmitted = false,
                orderingSteps = KidsStoryOrderingEvaluator.initialMixedSteps(content?.orderingSteps.orEmpty()),
                orderingFeedback = null,
                isPracticalActivityCompleted = savedProgress?.activityCompleted == true,
                zoomedIllustration = null
            )
        }
        persistReaderProgress(immediate = true)
    }

    fun switchReaderAgeGroup(newAge: KidsAgeGroup) {
        val book = _readerState.value.activeBook ?: return
        val (resolvedAge, content) = book.resolveContent(newAge)
        _readerState.update { state ->
            state.copy(
                selectedAgeGroup = newAge,
                resolvedAgeGroup = resolvedAge,
                isFallbackContent = resolvedAge != newAge,
                levelContent = content,
                currentPageIndex = 0,
                selectedQuizAnswers = emptyMap(),
                isQuizSubmitted = false,
                orderingSteps = KidsStoryOrderingEvaluator.initialMixedSteps(content?.orderingSteps.orEmpty()),
                orderingFeedback = null
            )
        }
        persistReaderProgress(immediate = true)
    }

    fun goToPage(pageIndex: Int) {
        val content = _readerState.value.levelContent ?: return
        val clamped = pageIndex.coerceIn(0, content.totalPages)
        if (clamped == _readerState.value.currentPageIndex) return
        _readerState.update { it.copy(currentPageIndex = clamped) }
        persistReaderProgress(immediate = false)
    }

    fun nextPage() {
        goToPage(_readerState.value.currentPageIndex + 1)
    }

    fun previousPage() {
        goToPage(_readerState.value.currentPageIndex - 1)
    }

    fun adjustFontSize(delta: Float) {
        val updated = (_readerState.value.fontSizeSp + delta).coerceIn(16f, 30f)
        _readerState.update { it.copy(fontSizeSp = updated) }
        viewModelScope.launch { prefs.setKidsFontSize(updated) }
    }

    fun toggleWarmPaperMode() {
        val updated = !_readerState.value.warmPaperMode
        _readerState.update { it.copy(warmPaperMode = updated) }
        viewModelScope.launch { prefs.setKidsPaperWarm(updated) }
    }

    fun toggleCurrentPageBookmark() {
        val state = _readerState.value
        val book = state.activeBook ?: return
        val content = state.levelContent ?: return
        val flat = content.flattenedPages()
        val pair = flat.getOrNull(state.currentPageIndex) ?: flat.firstOrNull() ?: return
        val bookmark = KidsBookmarkRecord(
            bookId = book.id,
            bookTitleAr = book.titleAr,
            chapterId = pair.first.id,
            pageNumber = pair.second.pageNumber,
            ageGroupName = state.resolvedAgeGroup.name,
            savedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch { prefs.toggleKidsBookmark(bookmark) }
    }

    fun selectQuizAnswer(questionId: String, optionIndex: Int) {
        _readerState.update { state ->
            state.copy(
                selectedQuizAnswers = state.selectedQuizAnswers + (questionId to optionIndex),
                isQuizSubmitted = false
            )
        }
    }

    fun submitQuiz() {
        val content = _readerState.value.levelContent ?: return
        val answers = _readerState.value.selectedQuizAnswers
        val score = content.quizQuestions.count { q -> answers[q.id] == q.correctIndex }
        _readerState.update { it.copy(isQuizSubmitted = true) }
        persistReaderProgress(quizScore = score, quizTotal = content.quizQuestions.size, immediate = true)
    }

    fun moveOrderingStep(index: Int, delta: Int) {
        val current = _readerState.value.orderingSteps
        val next = KidsStoryOrderingEvaluator.swapSteps(current, index, index + delta)
        _readerState.update { it.copy(orderingSteps = next, orderingFeedback = null) }
    }

    fun resetOrderingPuzzle() {
        val raw = _readerState.value.levelContent?.orderingSteps.orEmpty()
        _readerState.update {
            it.copy(
                orderingSteps = KidsStoryOrderingEvaluator.initialMixedSteps(raw),
                orderingFeedback = null
            )
        }
    }

    fun checkOrderingPuzzle() {
        val steps = _readerState.value.orderingSteps
        val solved = KidsStoryOrderingEvaluator.isCorrectOrder(steps)
        val matched = KidsStoryOrderingEvaluator.countMatchedPositions(steps)
        _readerState.update {
            it.copy(
                orderingFeedback = KidsOrderingFeedback(
                    isSolvedCorrectly = solved,
                    matchedCount = matched,
                    totalCount = steps.size
                )
            )
        }
    }

    fun completePracticalActivity() {
        _readerState.update { it.copy(isPracticalActivityCompleted = true) }
        persistReaderProgress(activityCompleted = true, immediate = true)
    }

    fun openZoomIllustration(asset: KidsIllustrationAsset) {
        _readerState.update { it.copy(zoomedIllustration = asset) }
    }

    fun closeZoomIllustration() {
        _readerState.update { it.copy(zoomedIllustration = null) }
    }

    fun closeStoryReader() {
        persistReaderProgress(immediate = true)
        _readerState.update {
            it.copy(
                activeBook = null,
                levelContent = null,
                zoomedIllustration = null
            )
        }
    }

    override fun onCleared() {
        pendingProgressJob?.cancel()
        KidsStoryContentCache.evictAll()
        super.onCleared()
    }

    private fun persistReaderProgress(
        activityCompleted: Boolean = _readerState.value.isPracticalActivityCompleted,
        quizScore: Int = 0,
        quizTotal: Int = 0,
        immediate: Boolean = false
    ) {
        val state = _readerState.value
        val book = state.activeBook ?: return
        val content = state.levelContent ?: return
        val flat = content.flattenedPages()
        val activeIdx = state.currentPageIndex.coerceIn(0, (flat.size - 1).coerceAtLeast(0))
        val chId = flat.getOrNull(activeIdx)?.first?.id
        val chIndex = content.chapters.indexOfFirst { it.id == chId }.coerceAtLeast(0)

        val record = KidsReadingProgressRecord(
            bookId = book.id,
            ageGroupName = state.resolvedAgeGroup.name,
            chapterIndex = chIndex,
            pageIndex = state.currentPageIndex.coerceIn(0, flat.size),
            totalPages = flat.size.coerceAtLeast(1),
            activityCompleted = activityCompleted,
            quizScore = quizScore,
            quizTotal = quizTotal,
            updatedAtMillis = System.currentTimeMillis()
        )
        pendingProgressJob?.cancel()
        pendingProgressJob = viewModelScope.launch {
            if (!immediate) delay(400L)
            prefs.saveKidsProgress(record)
        }
    }

    private data class FilterParams(
        val category: KidsStoryCategory?,
        val ageGroup: KidsAgeGroup,
        val status: StoryCompletionStatus?,
        val favoritesOnly: Boolean,
        val query: String
    )
}
