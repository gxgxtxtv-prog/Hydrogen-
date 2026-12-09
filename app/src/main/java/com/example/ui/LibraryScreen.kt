package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.FiqhMadhab
import com.example.domain.IslamicBook
import com.example.ui.components.luxurySpecularBorder
import com.example.ui.theme.AmiriFont
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import com.example.R
import com.example.data.KidsStoryCatalog
import com.example.ui.components.SanctuaryAsyncDrawableImage
import com.example.ui.components.SanctuaryFilterChip
import com.example.ui.components.SanctuaryOutlinedGroup
import com.example.ui.components.SanctuarySearchField
import com.example.ui.components.sanctuaryEnterTransition
import com.example.ui.components.sanctuaryExitTransition
import com.example.ui.kids.KidsLibraryScreen
import com.example.ui.kids.KidsStoryPalette
import com.example.ui.theme.CairoFont
import com.example.viewmodel.KidsStoryViewModel
import com.example.viewmodel.LibraryTabFilter
import com.example.viewmodel.LibraryViewModel

private val heritageMasterworkIds = listOf(
    "tafsir_ibn_kathir",
    "hadith_bukhari",
    "hadith_shamail_muhammadiyah",
    "hadith_riyad_assalihin",
    "tafsir_saadi",
    "fiqh_al_mughni",
    "fiqh_muwafaqat"
)

@Composable
fun LibraryScreen(
    onNavigateBack: () -> Unit,
    initialBookId: String? = null,
    initialOpenKidsSection: Boolean = false,
    initialKidsBookId: String? = null,
    onConsumedInitialTarget: () -> Unit = {},
    onImmersiveReaderChanged: (Boolean) -> Unit = {},
    libraryViewModel: LibraryViewModel = viewModel(),
    kidsStoryViewModel: KidsStoryViewModel = viewModel()
) {
    val isKidsSectionOpen by kidsStoryViewModel.isKidsSectionOpen.collectAsStateWithLifecycle()
    val readerState by libraryViewModel.readerState.collectAsStateWithLifecycle()
    val isReaderActive = isKidsSectionOpen || readerState.activeBook != null

    LaunchedEffect(initialBookId, initialOpenKidsSection, initialKidsBookId) {
        when {
            initialOpenKidsSection -> {
                kidsStoryViewModel.openKidsSection(targetBookId = initialKidsBookId)
                onConsumedInitialTarget()
            }
            !initialBookId.isNullOrBlank() -> {
                kidsStoryViewModel.closeKidsSection()
                com.example.data.IslamicLibraryCatalog.findBook(initialBookId)?.let {
                    libraryViewModel.openBook(it)
                }
                onConsumedInitialTarget()
            }
        }
    }

    LaunchedEffect(isReaderActive) {
        onImmersiveReaderChanged(isReaderActive)
    }

    if (isKidsSectionOpen) {
        KidsLibraryScreen(
            onNavigateBack = { kidsStoryViewModel.closeKidsSection() },
            kidsViewModel = kidsStoryViewModel
        )
        return
    }

    val catalogState by libraryViewModel.catalogState.collectAsStateWithLifecycle()
    val detailState by libraryViewModel.detailState.collectAsStateWithLifecycle()
    val favoriteIds by libraryViewModel.favoriteIds.collectAsStateWithLifecycle()

    var isGalleryGridMode by rememberSaveable { mutableStateOf(false) }
    var showPersonalVaultSheet by rememberSaveable { mutableStateOf(false) }
    var showAdvancedFilters by rememberSaveable { mutableStateOf(false) }

    // 1. Reader Destination
    if (readerState.activeBook != null) {
        val active = readerState.activeBook!!
        val selectedChId = readerState.selectedChapter?.id
        val isChBookmarked = selectedChId != null && catalogState.bookmarks.any {
            it.bookId == active.id && it.chapterId == selectedChId
        }
        LibraryReaderScreen(
            state = readerState,
            isFavorite = active.id in favoriteIds,
            isChapterBookmarked = isChBookmarked,
            onToggleFavorite = { libraryViewModel.toggleFavorite(active.id) },
            onToggleChapterBookmark = { libraryViewModel.toggleCurrentChapterBookmark() },
            onSelectChapter = { libraryViewModel.selectChapter(it) },
            onAdjustFontSize = { libraryViewModel.adjustFontSize(it) },
            onChangeLineHeight = { libraryViewModel.setLineHeightMultiplier(it) },
            onChangeFontFamily = { libraryViewModel.setFontFamily(it) },
            onChangePaperTheme = { libraryViewModel.setPaperTheme(it) },
            onSearchInChapter = { libraryViewModel.updateInReaderSearch(it) },
            onSaveQuote = { libraryViewModel.saveEntryAsQuote(it) },
            onSaveScrollPosition = { libraryViewModel.saveReadingPosition(it) },
            onOpenOrDownloadVolume = { libraryViewModel.openOrDownloadArchiveVolume(it) },
            onClosePdfViewer = { libraryViewModel.closePdfViewer() },
            onRetry = { libraryViewModel.retryActiveBook(forceRefresh = true) },
            onDeleteCache = { libraryViewModel.deleteBookCache(it) },
            onNavigateBack = { libraryViewModel.closeBook() }
        )
        return
    }

    // 2. Book Detail Presentation Destination
    if (detailState.book != null) {
        val detailBook = detailState.book!!
        LibraryBookDetailScreen(
            detailState = detailState,
            isFavorite = detailBook.id in favoriteIds,
            isDownloaded = detailBook.id in catalogState.downloadedIds,
            savedProgress = catalogState.progressMap[detailBook.id],
            readingLists = catalogState.readingLists,
            onToggleFavorite = { libraryViewModel.toggleFavorite(detailBook.id) },
            onReadFromBeginningOrResume = { book -> libraryViewModel.openBook(book) },
            onReadSpecificChapter = { book, chapter -> libraryViewModel.openBook(book, startChapterId = chapter.id) },
            onOpenArchiveVolume = { book, vol -> libraryViewModel.loadAlternateArchivePdfFromDetail(book, vol) },
            onSelectRelatedBook = { related -> libraryViewModel.openBookDetail(related) },
            onToggleBookInList = { listId, bookId -> libraryViewModel.toggleBookInReadingList(listId, bookId) },
            onCreateListWithBook = { title, bookId -> libraryViewModel.createReadingList(title, bookId) },
            onNavigateBack = { libraryViewModel.closeBookDetail() }
        )
        return
    }

    BackHandler { onNavigateBack() }

    val heritageMasterworks = remember(catalogState.books) {
        heritageMasterworkIds.mapNotNull { id -> catalogState.books.find { it.id == id } }
    }
    val isDefaultEditorialBrowse = catalogState.selectedTab == LibraryTabFilter.ALL &&
        catalogState.searchQuery.isBlank() &&
        catalogState.selectedAuthor == null &&
        catalogState.selectedStatus == null

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(top = 10.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Editorial Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .size(48.dp)
                                .luxurySpecularBorder(cornerRadius = 24.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onNavigateBack)
                                .testTag("library_back_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "العودة",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Column {
                            Text(
                                "المكتبة الإسلامية",
                                fontFamily = AmiriFont,
                                fontSize = 27.sp,
                                lineHeight = 42.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                "${catalogState.totalCount} كتابًا وموسوعة في العلوم الشرعية والسير",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .size(48.dp)
                                .luxurySpecularBorder(cornerRadius = 24.dp)
                                .clip(CircleShape)
                                .clickable { showPersonalVaultSheet = true }
                                .testTag("library_personal_vault_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Bookmarks,
                                    contentDescription = "قوائمي واقتباساتي",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .size(48.dp)
                                .luxurySpecularBorder(cornerRadius = 24.dp)
                                .clip(CircleShape)
                                .clickable { isGalleryGridMode = !isGalleryGridMode }
                                .testTag("library_layout_toggle_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (isGalleryGridMode) Icons.Default.ViewAgenda else Icons.Default.GridView,
                                    contentDescription = if (isGalleryGridMode) "عرض القائمة" else "عرض الرفوف",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Kids Illustrated Storybook Portal («عالم الحكايات الإسلامية»)
            item {
                KidsWorldLibraryPortalCard(
                    bookCount = KidsStoryCatalog.books.size,
                    completeCount = KidsStoryCatalog.completeCount(),
                    onOpenKidsWorld = { kidsStoryViewModel.openKidsSection() }
                )
            }

            // 3. Featured Hero Book: قصص الأنبياء — ابن كثير
            if (isDefaultEditorialBrowse) {
                item {
                    FeaturedHeroBookShowcaseCard(
                        book = catalogState.featuredBook,
                        isDownloaded = catalogState.featuredBook.id in catalogState.downloadedIds,
                        savedProgress = catalogState.progressMap[catalogState.featuredBook.id],
                        onOpenDetail = { libraryViewModel.openBookDetail(it) },
                        onQuickRead = { libraryViewModel.openBook(it) },
                        onOpenProphetChapter = { chapter ->
                            libraryViewModel.openBook(catalogState.featuredBook, startChapterId = chapter.id)
                        }
                    )
                }

                // 3. Resume Reading («أكمل قراءتك»)
                if (catalogState.continueReadingItems.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            EditorialSectionHeading(
                                title = "أكمل قراءتك",
                                subtitle = "استئناف من آخر موضع توقفت عنده"
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(catalogState.continueReadingItems, key = { "resume_${it.first.id}" }) { (book, prog) ->
                                    ResumeReadingMiniCard(
                                        book = book,
                                        progress = prog,
                                        onResume = { libraryViewModel.openBook(book) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Newly Added Priority Classics («أُضيف حديثًا»)
                if (catalogState.newlyAddedBooks.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            EditorialSectionHeading(
                                title = "أُضيف حديثًا",
                                subtitle = "موسوعات السيرة والتراجم والتزكية الموثقة",
                                actionLabel = "تصفح الكل",
                                onAction = { libraryViewModel.selectTab(LibraryTabFilter.SEERAH_HISTORY) }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(catalogState.newlyAddedBooks, key = { "new_${it.id}" }) { book ->
                                    Column(
                                        modifier = Modifier
                                            .width(136.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { libraryViewModel.openBookDetail(book) }
                                            .testTag("newly_added_${book.id}"),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        LibraryBookCover(
                                            book = book,
                                            width = 136.dp,
                                            height = 188.dp,
                                            isDownloaded = book.id in catalogState.downloadedIds
                                        )
                                        BookContentStatusBadge(
                                            status = book.contentStatus,
                                            isCachedOffline = book.id in catalogState.downloadedIds
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Heritage Masterworks («مختارات من التراث الإسلامي»)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        EditorialSectionHeading(
                            title = "مختارات من التراث الإسلامي",
                            subtitle = "أمهات التفسير والحديث والفقه المحقق"
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(heritageMasterworks, key = { "heritage_${it.id}" }) { book ->
                                LibraryBookCover(
                                    book = book,
                                    width = 138.dp,
                                    height = 192.dp,
                                    isDownloaded = book.id in catalogState.downloadedIds,
                                    modifier = Modifier
                                        .clickable { libraryViewModel.openBookDetail(book) }
                                        .testTag("curated_folio_${book.id}")
                                )
                            }
                        }
                    }
                }

                // 6. Personal Collections Bar (Reading Lists + Quotes + Favorites + Bookmarks)
                item {
                    SanctuaryOutlinedGroup(
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .padding(horizontal = 18.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showPersonalVaultSheet = true }
                            .testTag("personal_collections_strip")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "المفضلة وقوائم القراءة والاقتباسات",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "${catalogState.readingLists.size} قوائم • ${catalogState.savedQuotes.size} اقتباساً • ${catalogState.bookmarks.size} فاصلاً • ${catalogState.favoriteIds.size} مفضلة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(
                                Icons.Default.ChevronLeft,
                                contentDescription = "فتح خزانتي",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                // 7. Grounded Recommendations («اقتراحات القراءة»)
                if (catalogState.recommendedBooks.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            EditorialSectionHeading(
                                title = "اقتراحات القراءة",
                                subtitle = "مرتبطة باهتماماتك وسجل قراءتك"
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(catalogState.recommendedBooks, key = { "rec_${it.book.id}" }) { rec ->
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .width(236.dp)
                                            .luxurySpecularBorder(cornerRadius = 20.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable { libraryViewModel.openBookDetail(rec.book) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            LibraryBookCover(
                                                book = rec.book,
                                                width = 64.dp,
                                                height = 92.dp,
                                                compactTitleLines = 2
                                            )
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    rec.book.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    rec.reasonAr,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 8. Global Discovery Search & Filter Toggle
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorialSectionHeading(
                        title = "الفهرس الشامل والبحث الذكي",
                        actionLabel = if (showAdvancedFilters) "إخفاء الفلاتر" else "فلترة المؤلف والتوفر",
                        onAction = { showAdvancedFilters = !showAdvancedFilters }
                    )

                    SanctuarySearchField(
                        value = catalogState.searchQuery,
                        onValueChange = { libraryViewModel.updateSearchQuery(it) },
                        placeholder = "ابحث باسم الكتاب، المؤلف، أو الموضوع...",
                        modifier = Modifier.padding(horizontal = 18.dp),
                        testTag = "library_search_input"
                    )

                    // Category Filter Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LibraryTabFilter.entries.forEach { tab ->
                            val countLabel = when (tab) {
                                LibraryTabFilter.ALL -> "${catalogState.totalCount}"
                                LibraryTabFilter.SEERAH_HISTORY -> "${catalogState.seerahHistoryCount}"
                                LibraryTabFilter.TAFSIR -> "${catalogState.tafsirCount}"
                                LibraryTabFilter.HADITH -> "${catalogState.hadithCount}"
                                LibraryTabFilter.FIQH -> "${catalogState.fiqhCount}"
                                LibraryTabFilter.TAZKIYAH -> "${catalogState.tazkiyahCount}"
                                LibraryTabFilter.FAVORITES -> "${catalogState.favoriteIds.size}"
                                LibraryTabFilter.DOWNLOADED -> "${catalogState.downloadedIds.size}"
                            }
                            val selected = catalogState.selectedTab == tab
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .then(if (!selected) Modifier.luxurySpecularBorder(cornerRadius = 16.dp) else Modifier)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { libraryViewModel.selectTab(tab) }
                                    .testTag("library_tab_${tab.name.lowercase()}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        tab.arabicTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        countLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f) else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = catalogState.selectedTab == LibraryTabFilter.FIQH,
                        enter = sanctuaryEnterTransition(),
                        exit = sanctuaryExitTransition()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FiqhMadhab.entries.forEach { madhab ->
                                SanctuaryFilterChip(
                                    label = madhab.arabicTitle,
                                    selected = catalogState.selectedMadhab == madhab,
                                    onClick = { libraryViewModel.selectMadhab(madhab) },
                                    modifier = Modifier.testTag("madhab_chip_${madhab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showAdvancedFilters || catalogState.selectedAuthor != null || catalogState.selectedStatus != null,
                        enter = sanctuaryEnterTransition(),
                        exit = sanctuaryExitTransition()
                    ) {
                        AuthorAndStatusFilterBar(
                            topAuthors = catalogState.topAuthors,
                            selectedAuthor = catalogState.selectedAuthor,
                            selectedStatus = catalogState.selectedStatus,
                            onSelectAuthor = { libraryViewModel.selectAuthor(it) },
                            onSelectStatus = { libraryViewModel.selectStatusFilter(it) }
                        )
                    }
                }
            }

            // 9. Catalog Results Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "النتائج المعروضة (${catalogState.filteredBooks.size} كتابًا)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!isDefaultEditorialBrowse) {
                        TextButton(onClick = { libraryViewModel.clearAllFilters() }) {
                            Text("مسح الفلاتر")
                        }
                    }
                }
            }

            // 10. Catalog Items (Empty, Shelf Grid, or Detailed Editorial List)
            if (catalogState.filteredBooks.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "لا توجد كتب مطابقة لهذا البحث أو الفلاتر الحالية.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else if (isGalleryGridMode) {
                val pairs = catalogState.filteredBooks.chunked(2)
                items(pairs, key = { pair -> pair.joinToString("_") { it.id } }) { rowBooks ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowBooks.forEach { book ->
                            LibraryBookShelfGridCard(
                                book = book,
                                isFavorite = book.id in catalogState.favoriteIds,
                                isDownloaded = book.id in catalogState.downloadedIds,
                                onOpenDetail = { libraryViewModel.openBookDetail(book) },
                                onToggleFavorite = { libraryViewModel.toggleFavorite(book.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowBooks.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(
                    items = catalogState.filteredBooks,
                    key = { it.id }
                ) { book ->
                    LibraryBookEditorialListCard(
                        book = book,
                        isFavorite = book.id in catalogState.favoriteIds,
                        isDownloaded = book.id in catalogState.downloadedIds,
                        onOpenDetail = { libraryViewModel.openBookDetail(book) },
                        onToggleFavorite = { libraryViewModel.toggleFavorite(book.id) },
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }
            }
        }
    }

    if (showPersonalVaultSheet) {
        PersonalLibraryVaultSheet(
            readingLists = catalogState.readingLists,
            savedQuotes = catalogState.savedQuotes,
            bookmarks = catalogState.bookmarks,
            onOpenBookDetail = { libraryViewModel.openBookDetail(it) },
            onOpenBookAtChapter = { book, chapterId -> libraryViewModel.openBook(book, startChapterId = chapterId) },
            onCreateReadingList = { libraryViewModel.createReadingList(it) },
            onDeleteQuote = { libraryViewModel.deleteSavedQuote(it) },
            onDismiss = { showPersonalVaultSheet = false }
        )
    }
}

@Composable
private fun KidsWorldLibraryPortalCard(
    bookCount: Int,
    completeCount: Int,
    onOpenKidsWorld: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = KidsStoryPalette.SageContainerLight.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, KidsStoryPalette.HoneyAmber.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenKidsWorld)
            .testTag("open_kids_storybook_world_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SanctuaryAsyncDrawableImage(
                resId = R.drawable.kids_hero_sanctuary_1796443254072,
                contentDescription = "عالم الحكايات الإسلامية للأطفال",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(96.dp)
                    .height(82.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = KidsStoryPalette.HoneyAmber
                ) {
                    Text(
                        "قسم الأطفال المصوّر • $bookCount قصة",
                        fontFamily = CairoFont,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(
                    "عالم الحكايات الإسلامية",
                    fontFamily = CairoFont,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "قصص الأنبياء ٢٥ والقرآن ١٠ والصحابة والأخلاق بـ ٣ أعمار ورسوم وأنشطة ($completeCount مكتملة)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.Default.ChevronLeft,
                contentDescription = "دخول عالم الحكايات",
                tint = KidsStoryPalette.HoneyAmber
            )
        }
    }
}
