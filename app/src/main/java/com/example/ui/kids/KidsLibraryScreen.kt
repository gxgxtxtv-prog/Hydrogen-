package com.example.ui.kids

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.domain.KidsAgeGroup
import com.example.domain.KidsIllustrationCoverageAudit
import com.example.domain.KidsReadingProgressRecord
import com.example.domain.KidsStoryBook
import com.example.domain.KidsStoryCategory
import com.example.domain.StoryCompletionStatus
import com.example.ui.components.SanctuaryAsyncDrawableImage
import com.example.ui.components.luxurySpecularBorder
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.CairoFont
import com.example.ui.theme.LocalIsAmoledMode
import com.example.viewmodel.KidsStoryViewModel

private sealed interface ShelfListRow {
    val stableKey: String

    data class SectionPlaque(
        val category: KidsStoryCategory,
        val count: Int
    ) : ShelfListRow {
        override val stableKey: String = "plaque_${category.name}"
    }

    data class BookShelfRow(
        val rowId: String,
        val books: List<KidsStoryBook>
    ) : ShelfListRow {
        override val stableKey: String = "shelf_$rowId"
    }
}

@Composable
fun KidsLibraryScreen(
    onNavigateBack: () -> Unit,
    kidsViewModel: KidsStoryViewModel = viewModel()
) {
    val readerState by kidsViewModel.readerState.collectAsStateWithLifecycle()

    if (readerState.activeBook != null) {
        val bookmarks by kidsViewModel.bookmarksState.collectAsStateWithLifecycle()
        KidsStoryReaderScreen(
            state = readerState,
            bookmarks = bookmarks,
            onSwitchAgeGroup = { kidsViewModel.switchReaderAgeGroup(it) },
            onGoToPage = { kidsViewModel.goToPage(it) },
            onNextPage = { kidsViewModel.nextPage() },
            onPreviousPage = { kidsViewModel.previousPage() },
            onAdjustFontSize = { kidsViewModel.adjustFontSize(it) },
            onToggleWarmPaperMode = { kidsViewModel.toggleWarmPaperMode() },
            onToggleBookmark = { kidsViewModel.toggleCurrentPageBookmark() },
            onSelectQuizOption = { qId, idx -> kidsViewModel.selectQuizAnswer(qId, idx) },
            onSubmitQuiz = { kidsViewModel.submitQuiz() },
            onMoveOrderingStep = { i, d -> kidsViewModel.moveOrderingStep(i, d) },
            onResetOrderingPuzzle = { kidsViewModel.resetOrderingPuzzle() },
            onCheckOrderingPuzzle = { kidsViewModel.checkOrderingPuzzle() },
            onCompletePracticalActivity = { kidsViewModel.completePracticalActivity() },
            onOpenZoomIllustration = { kidsViewModel.openZoomIllustration(it) },
            onDismissZoomIllustration = { kidsViewModel.closeZoomIllustration() },
            onNavigateBack = { kidsViewModel.closeStoryReader() }
        )
        return
    }

    KidsLibraryShelfContent(
        onNavigateBack = onNavigateBack,
        kidsViewModel = kidsViewModel
    )
}

@Composable
private fun KidsLibraryShelfContent(
    onNavigateBack: () -> Unit,
    kidsViewModel: KidsStoryViewModel
) {
    val catalogState by kidsViewModel.catalogState.collectAsStateWithLifecycle()
    val detailBook by kidsViewModel.detailBook.collectAsStateWithLifecycle()

    var pendingOpenBookId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingOpenAgeName by rememberSaveable { mutableStateOf<String?>(null) }
    val pendingOpenBook = remember(pendingOpenBookId, pendingOpenAgeName, catalogState.allBooks) {
        val book = pendingOpenBookId?.let { id -> catalogState.allBooks.firstOrNull { it.id == id } }
        val age = pendingOpenAgeName?.let { name -> KidsAgeGroup.entries.firstOrNull { it.name == name } }
        if (book != null && age != null) book to age else null
    }

    BackHandler {
        when {
            pendingOpenBook != null -> {
                pendingOpenBookId = null
                pendingOpenAgeName = null
            }
            detailBook != null -> kidsViewModel.closeBookDetail()
            else -> onNavigateBack()
        }
    }

    val isDark = isSystemInDarkTheme() || MaterialTheme.colorScheme.background.red < 0.2f
    val isAmoled = LocalIsAmoledMode.current
    val hallBackdropColor = when {
        isAmoled -> KidsStoryPalette.TimberHallAmoled
        isDark -> KidsStoryPalette.TimberHallDark
        else -> KidsStoryPalette.TimberHallLight
    }
    val ambientUplightBrush = remember(isDark, isAmoled) {
        Brush.verticalGradient(
            colors = listOf(
                if (isDark) Color(0xFF3E2917).copy(alpha = if (isAmoled) 0.14f else 0.28f)
                else Color(0xFFFFE5B8).copy(alpha = 0.55f),
                Color.Transparent
            )
        )
    }

    val rasterCoversCount = remember(catalogState.allBooks) {
        KidsIllustrationCoverageAudit.countCoverRasterBooks(catalogState.allBooks)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(hallBackdropColor)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        // Subtle warm overhead reading lamp wash across upper library wall
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .background(ambientUplightBrush)
        )

        val columnsPerShelf = when {
            maxWidth >= 720.dp -> 4
            maxWidth >= 460.dp -> 3
            else -> 2
        }

        val isUnfilteredAll = catalogState.selectedCategory == null &&
            catalogState.selectedStatus == null &&
            !catalogState.favoritesOnly &&
            catalogState.searchQuery.isBlank()

        val shelfRows: List<ShelfListRow> = remember(
            catalogState.filteredBooks,
            columnsPerShelf,
            isUnfilteredAll
        ) {
            if (catalogState.filteredBooks.isEmpty()) {
                emptyList()
            } else if (isUnfilteredAll) {
                buildList {
                    KidsStoryCategory.entries.forEach { cat ->
                        val catBooks = catalogState.filteredBooks.filter { it.category == cat }
                        if (catBooks.isNotEmpty()) {
                            add(ShelfListRow.SectionPlaque(cat, catBooks.size))
                            catBooks.chunked(columnsPerShelf).forEachIndexed { rIdx, slice ->
                                add(
                                    ShelfListRow.BookShelfRow(
                                        rowId = "${cat.name}_${rIdx}_${slice.first().id}",
                                        books = slice
                                    )
                                )
                            }
                        }
                    }
                }
            } else {
                catalogState.filteredBooks.chunked(columnsPerShelf).mapIndexed { rIdx, slice ->
                    ShelfListRow.BookShelfRow(
                        rowId = "f_${rIdx}_${slice.first().id}",
                        books = slice
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize()
                .testTag("kids_library_lazy_column"),
            contentPadding = PaddingValues(top = 10.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Warm Timber Library Hall Header
            item(key = "library_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                                .testTag("kids_library_back_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "العودة للمكتبة")
                            }
                        }

                        Column {
                            Text(
                                "خزانة الحكايات المصورة",
                                fontFamily = AmiriFont,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${catalogState.allBooks.size} مجلدًا قصصيًا • $rasterCoversCount بلوحات أصلية مطبوعة",
                                style = MaterialTheme.typography.labelSmall,
                                color = KidsStoryPalette.SageEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 2. Reading Alcove Hero Pavilion
            item(key = "library_hero") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, KidsStoryPalette.InkGoldRule.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(178.dp)
                    ) {
                        SanctuaryAsyncDrawableImage(
                            resId = R.drawable.kids_hero_sanctuary_1796443254072,
                            contentDescription = "مكتبة الحكايات الإسلامية المصورة",
                            contentScale = ContentScale.Crop,
                            targetWidthPx = 900,
                            targetHeightPx = 420,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF1F140A).copy(alpha = 0.14f),
                                            Color(0xFF1A1109).copy(alpha = 0.78f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = KidsStoryPalette.HoneyAmber
                            ) {
                                Text(
                                    "كتب مطبوعة للأطفال • ٥ أرفف موثقة",
                                    fontFamily = CairoFont,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                "اختر كتابًا من الرف وقلّب صفحاته بيدك",
                                fontFamily = AmiriFont,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                "${catalogState.completeCount} كتابًا كاملًا لـ ٣ أعمار • ${catalogState.partialCount} ملخصات أنبياء",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.90f)
                            )
                        }
                    }
                }
            }

            // 3. Age Level Selector
            item(key = "age_selector") {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "اختر عمر القارئ الصغير:",
                        fontFamily = CairoFont,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KidsAgeGroup.entries.forEach { age ->
                            val selected = catalogState.selectedAgeGroup == age
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) KidsStoryPalette.SageEmerald else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) KidsStoryPalette.SageEmerald else MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { kidsViewModel.selectAgeGroup(age) }
                                    .testTag("kids_age_chip_${age.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        age.badgeAr,
                                        fontFamily = CairoFont,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        age.labelAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color.White.copy(alpha = 0.92f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Continue Reading Wooden Ledge
            if (catalogState.continueReadingItems.isNotEmpty()) {
                item(key = "continue_reading_ledge") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.AutoStories,
                                contentDescription = null,
                                tint = KidsStoryPalette.HoneyAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "أكمل حكايتك على الرف القريب",
                                fontFamily = CairoFont,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(catalogState.continueReadingItems, key = { "kr_${it.first.id}" }) { (book, prog) ->
                                KidsContinueReadingLedgeItem(
                                    book = book,
                                    progress = prog,
                                    onResume = {
                                        pendingOpenBookId = book.id
                                        pendingOpenAgeName = catalogState.selectedAgeGroup.name
                                    }
                                )
                            }
                        }
                        WarmTimberShelfPlank(
                            plankHeight = 16.dp,
                            isDark = isDark,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }

            // 5. Search & Shelf Alcove Filter Pills
            item(key = "search_and_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = catalogState.searchQuery,
                        onValueChange = { kidsViewModel.updateSearchQuery(it) },
                        singleLine = true,
                        placeholder = { Text("ابحث في الرفوف عن نبي، قصة قرآنية، صحابي...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (catalogState.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { kidsViewModel.updateSearchQuery("") },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "مسح")
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .testTag("kids_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KidsCategoryFilterPill(
                            label = "الكل (${catalogState.allBooks.size})",
                            selected = catalogState.selectedCategory == null,
                            accent = KidsStoryPalette.SageEmerald,
                            testTag = "kids_cat_all",
                            onClick = { kidsViewModel.selectCategory(null) }
                        )
                        KidsStoryCategory.entries.forEach { cat ->
                            val count = catalogState.categoryCounts[cat] ?: 0
                            KidsCategoryFilterPill(
                                label = "${cat.arabicTitle} ($count)",
                                selected = catalogState.selectedCategory == cat,
                                accent = KidsStoryPalette.categoryAccent(cat),
                                testTag = "kids_cat_${cat.name.lowercase()}",
                                onClick = { kidsViewModel.selectCategory(cat) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = catalogState.selectedStatus == StoryCompletionStatus.COMPLETE,
                            onClick = { kidsViewModel.selectStatusFilter(StoryCompletionStatus.COMPLETE) },
                            label = { Text("القصص المكتملة (${catalogState.completeCount})") },
                            modifier = Modifier.testTag("kids_filter_complete")
                        )
                        FilterChip(
                            selected = catalogState.selectedStatus == StoryCompletionStatus.PARTIAL,
                            onClick = { kidsViewModel.selectStatusFilter(StoryCompletionStatus.PARTIAL) },
                            label = { Text("ملخصات الأنبياء (${catalogState.partialCount})") },
                            modifier = Modifier.testTag("kids_filter_partial")
                        )
                        FilterChip(
                            selected = catalogState.favoritesOnly,
                            onClick = { kidsViewModel.toggleFavoritesOnly() },
                            label = { Text("المفضلة (${catalogState.favoriteIds.size})") },
                            modifier = Modifier.testTag("kids_filter_favorites")
                        )
                    }
                }
            }

            // 6. Active Shelf Summary Bar
            item(key = "shelf_count_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${catalogState.selectedCategory?.arabicTitle ?: "أرفف المكتبة"} (${catalogState.filteredBooks.size})",
                        fontFamily = CairoFont,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (!isUnfilteredAll) {
                        TextButton(onClick = { kidsViewModel.clearFilters() }) {
                            Text("عرض كل الأرفف")
                        }
                    }
                }
            }

            // 7. Physical Wooden Bookshelves holding Upright 3D Books
            if (shelfRows.isEmpty()) {
                item(key = "empty_shelf") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "لم نعثر على كتب مطابقة لهذا البحث على الرف.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        WarmTimberShelfPlank(isDark = isDark)
                    }
                }
            } else {
                items(
                    items = shelfRows,
                    key = { it.stableKey },
                    contentType = { row ->
                        when (row) {
                            is ShelfListRow.SectionPlaque -> "section_plaque"
                            is ShelfListRow.BookShelfRow -> "book_shelf_row"
                        }
                    }
                ) { row ->
                    when (row) {
                        is ShelfListRow.SectionPlaque -> {
                            ShelfCategoryBrassPlaque(
                                category = row.category,
                                count = row.count,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                            )
                        }

                        is ShelfListRow.BookShelfRow -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    row.books.forEach { book ->
                                        val onOpenThisBook = remember(book.id, kidsViewModel) {
                                            { kidsViewModel.openBookDetail(book) }
                                        }
                                        val onToggleThisFavorite = remember(book.id, kidsViewModel) {
                                            { kidsViewModel.toggleFavorite(book.id) }
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            PhysicalStoryBook3D(
                                                book = book,
                                                isFavorite = book.id in catalogState.favoriteIds,
                                                progress = catalogState.progressMap[book.id],
                                                onOpenBook = onOpenThisBook,
                                                onToggleFavorite = onToggleThisFavorite,
                                                compactShelfMode = columnsPerShelf >= 3,
                                                isDark = isDark
                                            )
                                        }
                                    }
                                    repeat(columnsPerShelf - row.books.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                                WarmTimberShelfPlank(plankHeight = 22.dp, isDark = isDark)
                            }
                        }
                    }
                }
            }
        }
    }

    // 8. Upright Cover Inspection Stage
    detailBook?.let { book ->
        KidsBookInspectionDialog(
            book = book,
            preferredAge = catalogState.selectedAgeGroup,
            savedProgress = catalogState.progressMap[book.id],
            onStartReading = { age ->
                kidsViewModel.closeBookDetail()
                pendingOpenBookId = book.id
                pendingOpenAgeName = age.name
            },
            onDismiss = { kidsViewModel.closeBookDetail() }
        )
    }

    // 9. Hinged 3D Book-Opening Transition Ritual before opening printed reader pages
    pendingOpenBook?.let { (book, age) ->
        BookCoverOpeningRitual(
            book = book,
            onAnimationFinished = {
                pendingOpenBookId = null
                pendingOpenAgeName = null
                kidsViewModel.openStoryReader(book, ageOverride = age)
            }
        )
    }
}

@Composable
private fun ShelfCategoryBrassPlaque(
    category: KidsStoryCategory,
    count: Int,
    modifier: Modifier = Modifier
) {
    val accent = KidsStoryPalette.categoryAccent(category)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, KidsStoryPalette.InkGoldRule.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    category.arabicTitle,
                    fontFamily = AmiriFont,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Text(
                    category.subtitleAr,
                    fontFamily = CairoFont,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = CircleShape,
                color = KidsStoryPalette.categoryContainer(category)
            ) {
                Text(
                    "$count كتب",
                    fontFamily = CairoFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun KidsCategoryFilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(
                label,
                fontFamily = CairoFont,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun KidsContinueReadingLedgeItem(
    book: KidsStoryBook,
    progress: KidsReadingProgressRecord,
    onResume: () -> Unit
) {
    val accent = KidsStoryPalette.categoryAccent(book.category)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, KidsStoryPalette.InkGoldRule.copy(alpha = 0.42f)),
        shadowElevation = 3.dp,
        modifier = Modifier
            .width(248.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onResume)
            .testTag("kids_resume_${book.id}")
    ) {
        Row(
            modifier = Modifier.padding(11.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KidsArtworkView(
                asset = book.coverIllustration,
                shape = RoundedCornerShape(12.dp),
                targetWidthPx = 160,
                targetHeightPx = 160,
                modifier = Modifier.size(64.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    book.titleAr,
                    fontFamily = AmiriFont,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                LinearProgressIndicator(
                    progress = { progress.progressFraction },
                    color = accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                )
                Text(
                    if (progress.activityCompleted) "مكتمل مع الوسام" else "صفحة ${progress.pageIndex + 1} من ${progress.totalPages}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
