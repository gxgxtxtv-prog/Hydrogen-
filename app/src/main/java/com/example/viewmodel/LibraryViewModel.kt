package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.HidayatApplication
import com.example.data.IslamicLibraryCatalog
import com.example.domain.ArabicSearchNormalizer
import com.example.domain.ArchiveVolume
import com.example.domain.BookChapter
import com.example.domain.BookContentStatus
import com.example.domain.BookTextEntry
import com.example.domain.ChapterBookmarkRecord
import com.example.domain.FiqhMadhab
import com.example.domain.IslamicBook
import com.example.domain.IslamicLibraryRepository
import com.example.domain.LibraryCategory
import com.example.domain.LibraryRecommendationEngine
import com.example.domain.LibrarySourceType
import com.example.domain.ReaderFontFamily
import com.example.domain.ReaderPaperTheme
import com.example.domain.ReadingListCollection
import com.example.domain.ReadingProgressRecord
import com.example.domain.SavedLibraryQuote
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class LibraryTabFilter(val arabicTitle: String) {
    ALL("الكل"),
    SEERAH_HISTORY("السيرة والتاريخ"),
    TAFSIR("التفسير"),
    HADITH("الحديث"),
    FIQH("الفقه"),
    TAZKIYAH("التزكية"),
    FAVORITES("المفضلة"),
    DOWNLOADED("المحفوظة")
}

data class LibraryCatalogUiState(
    val selectedTab: LibraryTabFilter = LibraryTabFilter.ALL,
    val selectedMadhab: FiqhMadhab? = null,
    val selectedAuthor: String? = null,
    val selectedStatus: BookContentStatus? = null,
    val searchQuery: String = "",
    val books: List<IslamicBook> = IslamicLibraryCatalog.books,
    val filteredBooks: List<IslamicBook> = IslamicLibraryCatalog.books,
    val featuredBook: IslamicBook = IslamicLibraryCatalog.findBook("book_qisas_anbiya_ibn_kathir")
        ?: IslamicLibraryCatalog.books.first(),
    val continueReadingItems: List<Pair<IslamicBook, ReadingProgressRecord?>> = emptyList(),
    val newlyAddedBooks: List<IslamicBook> = IslamicLibraryCatalog.books.filter { it.isNewlyAdded },
    val recommendedBooks: List<LibraryRecommendationEngine.BookRecommendation> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val downloadedIds: Set<String> = emptySet(),
    val lastReadBook: IslamicBook? = null,
    val progressMap: Map<String, ReadingProgressRecord> = emptyMap(),
    val readingHistoryIds: List<String> = emptyList(),
    val bookmarks: List<ChapterBookmarkRecord> = emptyList(),
    val savedQuotes: List<SavedLibraryQuote> = emptyList(),
    val readingLists: List<ReadingListCollection> = emptyList(),
    val topAuthors: List<String> = emptyList(),
    val totalCount: Int = IslamicLibraryCatalog.books.size,
    val fiqhCount: Int = IslamicLibraryCatalog.books.count { it.category == LibraryCategory.FIQH },
    val hadithCount: Int = IslamicLibraryCatalog.books.count { it.category == LibraryCategory.HADITH },
    val tafsirCount: Int = IslamicLibraryCatalog.books.count { it.category == LibraryCategory.TAFSIR },
    val seerahHistoryCount: Int = IslamicLibraryCatalog.books.count { it.category == LibraryCategory.SEERAH_HISTORY },
    val tazkiyahCount: Int = IslamicLibraryCatalog.books.count { it.category == LibraryCategory.TAZKIYAH_AQEEDAH }
)

data class BookDetailUiState(
    val book: IslamicBook? = null,
    val chapters: List<BookChapter> = emptyList(),
    val isLoadingChapters: Boolean = false,
    val relatedBooks: List<LibraryRecommendationEngine.BookRecommendation> = emptyList(),
    val alternateArchiveVolumes: List<ArchiveVolume> = emptyList(),
    val isLoadingArchiveVolumes: Boolean = false
)

data class BookReaderUiState(
    val activeBook: IslamicBook? = null,
    val chapters: List<BookChapter> = emptyList(),
    val selectedChapter: BookChapter? = null,
    val entries: List<BookTextEntry> = emptyList(),
    val inReaderSearchQuery: String = "",
    val archiveVolumes: List<ArchiveVolume> = emptyList(),
    val activePdfFile: File? = null,
    val activePdfTitle: String = "",
    val downloadingVolumeName: String? = null,
    val downloadProgress: Float = 0f,
    val isLoadingChapters: Boolean = false,
    val isLoadingContent: Boolean = false,
    val isChapterCachedOffline: Boolean = false,
    val errorMessage: String? = null,
    val paperTheme: ReaderPaperTheme = ReaderPaperTheme.SYSTEM,
    val fontSizeSp: Float = 20f,
    val lineHeightMultiplier: Float = 1.75f,
    val fontFamily: ReaderFontFamily = ReaderFontFamily.AMIRI,
    val savedEntryIndex: Int = 0
)

class LibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = (application as HidayatApplication).preferences
    private val repository = IslamicLibraryRepository(application)

    private val _selectedTab = MutableStateFlow(LibraryTabFilter.ALL)
    private val _selectedMadhab = MutableStateFlow<FiqhMadhab?>(null)
    private val _selectedAuthor = MutableStateFlow<String?>(null)
    private val _selectedStatus = MutableStateFlow<BookContentStatus?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _downloadedIds = MutableStateFlow<Set<String>>(emptySet())

    private val _detailState = MutableStateFlow(BookDetailUiState())
    val detailState: StateFlow<BookDetailUiState> = _detailState.asStateFlow()

    private val _readerState = MutableStateFlow(BookReaderUiState())
    val readerState: StateFlow<BookReaderUiState> = _readerState.asStateFlow()

    private var latestProgressMap: Map<String, ReadingProgressRecord> = emptyMap()

    val favoriteIds: StateFlow<Set<String>> = prefs.libraryFavorites.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet()
    )

    init {
        refreshDownloadedBooks()
        viewModelScope.launch {
            prefs.libraryFontSize.collect { size -> _readerState.update { it.copy(fontSizeSp = size) } }
        }
        viewModelScope.launch {
            prefs.libraryLineHeightMultiplier.collect { lh -> _readerState.update { it.copy(lineHeightMultiplier = lh) } }
        }
        viewModelScope.launch {
            prefs.libraryFontFamily.collect { fam -> _readerState.update { it.copy(fontFamily = fam) } }
        }
        viewModelScope.launch {
            prefs.libraryPaperTheme.collect { theme -> _readerState.update { it.copy(paperTheme = theme) } }
        }
        viewModelScope.launch {
            prefs.libraryProgressMap.collect { map -> latestProgressMap = map }
        }
    }

    private val filterInputsFlow = combine(
        _selectedTab,
        _selectedMadhab,
        _selectedAuthor,
        _selectedStatus,
        _searchQuery
    ) { tab, madhab, author, status, query ->
        FilterParams(tab, madhab, author, status, query)
    }

    private val userLibraryDataFlow = combine(
        prefs.libraryFavorites,
        _downloadedIds,
        prefs.libraryLastBookId,
        prefs.libraryHistoryIds,
        prefs.libraryProgressMap
    ) { favs, downloaded, lastId, history, progress ->
        UserLibrarySnapshot(favs, downloaded, lastId, history, progress)
    }

    private val personalCollectionFlow = combine(
        prefs.libraryBookmarks,
        prefs.libraryQuotes,
        prefs.libraryReadingLists
    ) { bookmarks, quotes, lists ->
        Triple(bookmarks, quotes, lists)
    }

    val catalogState: StateFlow<LibraryCatalogUiState> = combine(
        filterInputsFlow,
        userLibraryDataFlow,
        personalCollectionFlow
    ) { filters, userSnap, collections ->
        val normalizedQuery = ArabicSearchNormalizer.normalize(filters.query)
        val normalizedAuthorFilter = filters.author?.let { ArabicSearchNormalizer.normalize(it) }

        val filtered = IslamicLibraryCatalog.books.filter { book ->
            val matchesTab = when (filters.tab) {
                LibraryTabFilter.ALL -> true
                LibraryTabFilter.SEERAH_HISTORY -> book.category == LibraryCategory.SEERAH_HISTORY
                LibraryTabFilter.FIQH -> book.category == LibraryCategory.FIQH
                LibraryTabFilter.HADITH -> book.category == LibraryCategory.HADITH
                LibraryTabFilter.TAFSIR -> book.category == LibraryCategory.TAFSIR
                LibraryTabFilter.TAZKIYAH -> book.category == LibraryCategory.TAZKIYAH_AQEEDAH
                LibraryTabFilter.FAVORITES -> book.id in userSnap.favoriteIds
                LibraryTabFilter.DOWNLOADED -> book.id in userSnap.downloadedIds
            }
            val matchesMadhab = if (filters.tab == LibraryTabFilter.FIQH && filters.madhab != null) {
                book.madhab == filters.madhab
            } else true

            val matchesAuthor = if (normalizedAuthorFilter.isNullOrBlank()) true else {
                ArabicSearchNormalizer.normalize(book.author).contains(normalizedAuthorFilter)
            }

            val matchesStatus = filters.status == null || book.contentStatus == filters.status

            val matchesSearch = if (normalizedQuery.isBlank()) true else {
                ArabicSearchNormalizer.normalize(book.title).contains(normalizedQuery) ||
                    ArabicSearchNormalizer.normalize(book.author).contains(normalizedQuery) ||
                    ArabicSearchNormalizer.normalize(book.subCategory).contains(normalizedQuery) ||
                    ArabicSearchNormalizer.normalize(book.description).contains(normalizedQuery) ||
                    book.keyTopics.any { ArabicSearchNormalizer.normalize(it).contains(normalizedQuery) }
            }

            matchesTab && matchesMadhab && matchesAuthor && matchesStatus && matchesSearch
        }

        val continueItems = userSnap.historyIds
            .mapNotNull { id -> IslamicLibraryCatalog.findBook(id)?.let { b -> b to userSnap.progressMap[id] } }
            .distinctBy { it.first.id }
            .take(8)

        val recommended = LibraryRecommendationEngine.recommendForUser(
            catalog = IslamicLibraryCatalog.books,
            historyIds = userSnap.historyIds,
            favoriteIds = userSnap.favoriteIds,
            limit = 6
        )

        val topAuthors = listOf(
            "ابن كثير",
            "ابن قيم الجوزية",
            "البخاري",
            "النووي",
            "الذهبي",
            "ابن حجر",
            "السعدي",
            "ابن تيمية",
            "ابن قدامة",
            "الشافعي"
        )

        val featuredBook = IslamicLibraryCatalog.findBook("book_qisas_anbiya_ibn_kathir")
            ?: IslamicLibraryCatalog.books.first()

        LibraryCatalogUiState(
            selectedTab = filters.tab,
            selectedMadhab = filters.madhab,
            selectedAuthor = filters.author,
            selectedStatus = filters.status,
            searchQuery = filters.query,
            books = IslamicLibraryCatalog.books,
            filteredBooks = filtered,
            featuredBook = featuredBook,
            continueReadingItems = continueItems,
            newlyAddedBooks = IslamicLibraryCatalog.books.filter { it.isNewlyAdded },
            recommendedBooks = recommended,
            favoriteIds = userSnap.favoriteIds,
            downloadedIds = userSnap.downloadedIds,
            lastReadBook = IslamicLibraryCatalog.findBook(userSnap.lastBookId),
            progressMap = userSnap.progressMap,
            readingHistoryIds = userSnap.historyIds,
            bookmarks = collections.first,
            savedQuotes = collections.second,
            readingLists = collections.third,
            topAuthors = topAuthors
        )
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryCatalogUiState())

    fun selectTab(tab: LibraryTabFilter) {
        _selectedTab.value = tab
        if (tab != LibraryTabFilter.FIQH) {
            _selectedMadhab.value = null
        }
    }

    fun selectMadhab(madhab: FiqhMadhab?) {
        _selectedMadhab.value = if (_selectedMadhab.value == madhab) null else madhab
    }

    fun selectAuthor(authorKeyword: String?) {
        _selectedAuthor.value = if (_selectedAuthor.value == authorKeyword) null else authorKeyword
    }

    fun selectStatusFilter(status: BookContentStatus?) {
        _selectedStatus.value = if (_selectedStatus.value == status) null else status
    }

    fun clearAllFilters() {
        _selectedTab.value = LibraryTabFilter.ALL
        _selectedMadhab.value = null
        _selectedAuthor.value = null
        _selectedStatus.value = null
        _searchQuery.value = ""
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleFavorite(bookId: String) {
        viewModelScope.launch { prefs.toggleLibraryFavorite(bookId) }
    }

    fun adjustFontSize(delta: Float) {
        val updated = (_readerState.value.fontSizeSp + delta).coerceIn(15f, 30f)
        _readerState.update { it.copy(fontSizeSp = updated) }
        viewModelScope.launch { prefs.setLibraryFontSize(updated) }
    }

    fun setLineHeightMultiplier(multiplier: Float) {
        val clamped = multiplier.coerceIn(1.45f, 2.25f)
        _readerState.update { it.copy(lineHeightMultiplier = clamped) }
        viewModelScope.launch { prefs.setLibraryLineHeight(clamped) }
    }

    fun setFontFamily(family: ReaderFontFamily) {
        _readerState.update { it.copy(fontFamily = family) }
        viewModelScope.launch { prefs.setLibraryFontFamily(family) }
    }

    fun setPaperTheme(theme: ReaderPaperTheme) {
        _readerState.update { it.copy(paperTheme = theme) }
        viewModelScope.launch { prefs.setLibraryPaperTheme(theme) }
    }

    fun updateInReaderSearch(query: String) {
        _readerState.update { it.copy(inReaderSearchQuery = query) }
    }

    fun refreshDownloadedBooks() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _downloadedIds.value = repository.getDownloadedBookIds(IslamicLibraryCatalog.books)
        }
    }

    fun openBookDetail(book: IslamicBook) {
        val related = LibraryRecommendationEngine.recommendRelatedBooks(book, IslamicLibraryCatalog.books, limit = 5)
        _detailState.value = BookDetailUiState(
            book = book,
            chapters = emptyList(),
            isLoadingChapters = book.isLiveTextReader,
            relatedBooks = related,
            isLoadingArchiveVolumes = !book.isLiveTextReader || book.alternateArchiveKey != null
        )

        viewModelScope.launch {
            if (book.isLiveTextReader) {
                repository.getBookChapters(book).onSuccess { chapters ->
                    _detailState.update { current ->
                        if (current.book?.id == book.id) {
                            current.copy(chapters = chapters, isLoadingChapters = false)
                        } else current
                    }
                }.onFailure {
                    _detailState.update { current ->
                        if (current.book?.id == book.id) current.copy(isLoadingChapters = false) else current
                    }
                }
            }
            if (!book.isLiveTextReader || book.alternateArchiveKey != null) {
                repository.fetchArchiveVolumes(book, forceRefresh = false).onSuccess { vols ->
                    _detailState.update { current ->
                        if (current.book?.id == book.id) {
                            current.copy(alternateArchiveVolumes = vols, isLoadingArchiveVolumes = false)
                        } else current
                    }
                }.onFailure {
                    _detailState.update { current ->
                        if (current.book?.id == book.id) current.copy(isLoadingArchiveVolumes = false) else current
                    }
                }
            }
        }
    }

    fun closeBookDetail() {
        _detailState.value = BookDetailUiState()
    }

    fun openBook(book: IslamicBook, startChapterId: String? = null) {
        viewModelScope.launch {
            prefs.setLibraryLastBookId(book.id)
        }
        val savedProgress = latestProgressMap[book.id]
        val resumeChapterId = startChapterId ?: savedProgress?.chapterId
        val resumeScrollIndex = if (startChapterId == null) (savedProgress?.entryIndex ?: 0) else 0

        _readerState.update {
            BookReaderUiState(
                activeBook = book,
                isLoadingChapters = true,
                paperTheme = it.paperTheme,
                fontSizeSp = it.fontSizeSp,
                lineHeightMultiplier = it.lineHeightMultiplier,
                fontFamily = it.fontFamily,
                savedEntryIndex = resumeScrollIndex
            )
        }

        viewModelScope.launch {
            when (book.sourceType) {
                LibrarySourceType.ARCHIVE_PDF -> loadArchiveVolumes(book)
                else -> loadTextBookChapters(book, resumeChapterId)
            }
        }
    }

    private suspend fun loadTextBookChapters(book: IslamicBook, targetChapterId: String? = null) {
        val chaptersResult = repository.getBookChapters(book)
        chaptersResult.onSuccess { chapters ->
            val target = targetChapterId?.let { id -> chapters.firstOrNull { it.id == id } }
                ?: chapters.firstOrNull()
            _readerState.update {
                it.copy(
                    chapters = chapters,
                    selectedChapter = target,
                    isLoadingChapters = false,
                    isLoadingContent = target != null,
                    errorMessage = null
                )
            }
            if (target != null) {
                loadChapter(book, target, forceRefresh = false)
            }
        }.onFailure { err ->
            _readerState.update {
                it.copy(
                    isLoadingChapters = false,
                    isLoadingContent = false,
                    errorMessage = err.message ?: "تعذّر تحميل فهرس الكتاب"
                )
            }
        }
    }

    fun selectChapter(chapter: BookChapter, forceRefresh: Boolean = false) {
        val book = _readerState.value.activeBook ?: return
        _readerState.update {
            it.copy(
                selectedChapter = chapter,
                isLoadingContent = true,
                errorMessage = null,
                inReaderSearchQuery = "",
                savedEntryIndex = 0
            )
        }
        viewModelScope.launch {
            loadChapter(book, chapter, forceRefresh)
        }
    }

    fun selectAdjacentChapter(delta: Int) {
        val state = _readerState.value
        val current = state.selectedChapter ?: return
        val idx = state.chapters.indexOfFirst { it.id == current.id }
        if (idx == -1) return
        val target = state.chapters.getOrNull(idx + delta) ?: return
        selectChapter(target)
    }

    private suspend fun loadChapter(book: IslamicBook, chapter: BookChapter, forceRefresh: Boolean) {
        val result = repository.loadChapterEntries(book, chapter, forceRefresh)
        result.onSuccess { entries ->
            val cachedOffline = if (book.sourceType == LibrarySourceType.WIKISOURCE_BOOK) {
                repository.isWikisourceChapterCached(book.id, chapter.id)
            } else {
                entries.isNotEmpty()
            }
            _readerState.update {
                it.copy(
                    entries = entries,
                    isLoadingContent = false,
                    isChapterCachedOffline = cachedOffline,
                    errorMessage = null
                )
            }
            persistChapterProgress(book, chapter, entryIndex = _readerState.value.savedEntryIndex)
            refreshDownloadedBooks()
        }.onFailure { err ->
            _readerState.update {
                it.copy(
                    isLoadingContent = false,
                    errorMessage = err.message ?: "تعذّر جلب محتوى هذا القسم، تحقق من الاتصال بالإنترنت."
                )
            }
        }
    }

    fun saveReadingPosition(entryIndex: Int) {
        val book = _readerState.value.activeBook ?: return
        val chapter = _readerState.value.selectedChapter ?: return
        persistChapterProgress(book, chapter, entryIndex)
    }

    private fun persistChapterProgress(book: IslamicBook, chapter: BookChapter, entryIndex: Int) {
        val chapters = _readerState.value.chapters
        val chapterIdx = chapters.indexOfFirst { it.id == chapter.id }.coerceAtLeast(0)
        val total = chapters.size.coerceAtLeast(1)
        val record = ReadingProgressRecord(
            bookId = book.id,
            chapterId = chapter.id,
            chapterTitle = chapter.titleAr,
            entryIndex = entryIndex.coerceAtLeast(0),
            chapterIndex = chapterIdx,
            totalChapters = total,
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            prefs.saveLibraryProgress(record)
        }
    }

    fun toggleCurrentChapterBookmark() {
        val state = _readerState.value
        val book = state.activeBook ?: return
        val chapter = state.selectedChapter ?: return
        val firstNum = state.entries.firstOrNull()?.number.orEmpty()
        viewModelScope.launch {
            prefs.toggleChapterBookmark(
                ChapterBookmarkRecord(
                    bookId = book.id,
                    chapterId = chapter.id,
                    chapterTitle = chapter.titleAr,
                    entryNumber = firstNum,
                    savedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun saveEntryAsQuote(entry: BookTextEntry) {
        val state = _readerState.value
        val book = state.activeBook ?: return
        val chapter = state.selectedChapter ?: return
        val quote = SavedLibraryQuote(
            id = "q_${book.id}_${chapter.id}_${entry.number}_${entry.body.hashCode()}",
            bookId = book.id,
            bookTitle = book.title,
            author = book.author,
            chapterTitle = chapter.titleAr,
            text = entry.body.take(450),
            savedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            prefs.saveLibraryQuote(quote)
        }
    }

    fun deleteSavedQuote(quoteId: String) {
        viewModelScope.launch { prefs.deleteLibraryQuote(quoteId) }
    }

    fun createReadingList(title: String, initialBookId: String? = null) {
        viewModelScope.launch { prefs.createReadingList(title, initialBookId) }
    }

    fun toggleBookInReadingList(listId: String, bookId: String) {
        viewModelScope.launch { prefs.toggleBookInReadingList(listId, bookId) }
    }

    fun loadAlternateArchivePdfFromDetail(book: IslamicBook, volume: ArchiveVolume) {
        openBook(book)
        _readerState.update {
            it.copy(
                archiveVolumes = _detailState.value.alternateArchiveVolumes
            )
        }
        openOrDownloadArchiveVolume(volume)
    }

    private suspend fun loadArchiveVolumes(book: IslamicBook, forceRefresh: Boolean = false) {
        val result = repository.fetchArchiveVolumes(book, forceRefresh)
        result.onSuccess { volumes ->
            _readerState.update {
                it.copy(
                    archiveVolumes = volumes,
                    isLoadingChapters = false,
                    errorMessage = if (volumes.isEmpty()) "لم يتم العثور على مجلدات PDF لهذا الإصدار" else null
                )
            }
        }.onFailure { err ->
            _readerState.update {
                it.copy(
                    isLoadingChapters = false,
                    errorMessage = err.message ?: "تعذّر تحميل قائمة المجلدات المصورة"
                )
            }
        }
    }

    fun openOrDownloadArchiveVolume(volume: ArchiveVolume) {
        val book = _readerState.value.activeBook ?: return
        val localPath = volume.localPath
        if (volume.isDownloaded && localPath != null) {
            val file = File(localPath)
            if (file.exists() && file.length() > 1024L) {
                _readerState.update {
                    it.copy(
                        activePdfFile = file,
                        activePdfTitle = "${book.title} — ${volume.displayTitle}",
                        errorMessage = null
                    )
                }
                return
            }
        }

        _readerState.update {
            it.copy(
                downloadingVolumeName = volume.fileName,
                downloadProgress = 0.02f,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            val result = repository.downloadArchiveVolume(book, volume) { progress ->
                _readerState.update { state -> state.copy(downloadProgress = progress) }
            }
            result.onSuccess { file ->
                val updatedVolumes = _readerState.value.archiveVolumes.map {
                    if (it.fileName == volume.fileName) {
                        it.copy(isDownloaded = true, localPath = file.absolutePath)
                    } else it
                }
                _readerState.update {
                    it.copy(
                        archiveVolumes = updatedVolumes,
                        downloadingVolumeName = null,
                        downloadProgress = 0f,
                        activePdfFile = file,
                        activePdfTitle = "${book.title} — ${volume.displayTitle}",
                        errorMessage = null
                    )
                }
                refreshDownloadedBooks()
            }.onFailure { err ->
                _readerState.update {
                    it.copy(
                        downloadingVolumeName = null,
                        downloadProgress = 0f,
                        errorMessage = err.message ?: "تعذّر تحميل المجلد"
                    )
                }
            }
        }
    }

    fun closePdfViewer() {
        _readerState.update { it.copy(activePdfFile = null, activePdfTitle = "") }
    }

    fun retryActiveBook(forceRefresh: Boolean = true) {
        val book = _readerState.value.activeBook ?: return
        val chapter = _readerState.value.selectedChapter
        if (book.sourceType == LibrarySourceType.ARCHIVE_PDF) {
            _readerState.update { it.copy(isLoadingChapters = true, errorMessage = null) }
            viewModelScope.launch { loadArchiveVolumes(book, forceRefresh = forceRefresh) }
        } else if (chapter != null) {
            selectChapter(chapter, forceRefresh = forceRefresh)
        } else {
            openBook(book)
        }
    }

    fun deleteBookCache(book: IslamicBook) {
        viewModelScope.launch {
            repository.deleteDownloadedBookFiles(book)
            refreshDownloadedBooks()
            if (_readerState.value.activeBook?.id == book.id && book.sourceType == LibrarySourceType.ARCHIVE_PDF) {
                loadArchiveVolumes(book, forceRefresh = false)
            }
        }
    }

    fun closeBook() {
        _readerState.update {
            it.copy(
                activeBook = null,
                chapters = emptyList(),
                selectedChapter = null,
                entries = emptyList(),
                archiveVolumes = emptyList(),
                activePdfFile = null,
                activePdfTitle = "",
                downloadingVolumeName = null,
                downloadProgress = 0f,
                errorMessage = null
            )
        }
    }

    private data class FilterParams(
        val tab: LibraryTabFilter,
        val madhab: FiqhMadhab?,
        val author: String?,
        val status: BookContentStatus?,
        val query: String
    )

    private data class UserLibrarySnapshot(
        val favoriteIds: Set<String>,
        val downloadedIds: Set<String>,
        val lastBookId: String,
        val historyIds: List<String>,
        val progressMap: Map<String, ReadingProgressRecord>
    )
}
