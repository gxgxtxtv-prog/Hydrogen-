package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.QuranSeedData
import com.example.data.QuranSurah
import com.example.domain.MushafEdition
import com.example.ui.components.SanctuaryFilterChip
import com.example.ui.components.SanctuaryHairlineDivider
import com.example.ui.components.SanctuaryOrbButton
import com.example.ui.components.SanctuaryOutlinedGroup
import com.example.ui.components.SanctuaryScreenHeader
import com.example.ui.components.SanctuarySearchField
import com.example.ui.components.SanctuarySegmentItem
import com.example.ui.components.SanctuarySegmentedBar
import com.example.ui.components.SanctuarySurfaceCard
import com.example.ui.components.islamicGeometricWatermark
import com.example.ui.components.luxurySpecularBorder
import com.example.ui.components.sanctuaryCanvasBackdrop
import com.example.ui.theme.AmiriFont
import com.example.viewmodel.QuranIndexTab
import com.example.viewmodel.QuranViewModel
import com.example.viewmodel.ReciterOption
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranScreen(
    initialSurahId: Int? = null,
    initialMushafPage: Int? = null,
    openLastMushafDirectly: Boolean = false,
    openInMuallimDirectly: Boolean = false,
    onConsumedInitialSurah: () -> Unit = {},
    onMushafOpenStateChanged: (Boolean) -> Unit = {},
    quranViewModel: QuranViewModel = viewModel()
) {
    LaunchedEffect(initialSurahId, initialMushafPage, openLastMushafDirectly, openInMuallimDirectly) {
        when {
            initialSurahId != null -> {
                quranViewModel.openSurahInMushaf(initialSurahId)
                onConsumedInitialSurah()
            }
            initialMushafPage != null -> {
                quranViewModel.openMushafBook(
                    pageNumber = initialMushafPage,
                    enableMuallim = openInMuallimDirectly
                )
                onConsumedInitialSurah()
            }
            openInMuallimDirectly -> {
                quranViewModel.openMushafBook(enableMuallim = true)
                onConsumedInitialSurah()
            }
            openLastMushafDirectly -> {
                quranViewModel.openMushafBook()
                onConsumedInitialSurah()
            }
        }
    }

    val allSurahs by quranViewModel.allSurahs.collectAsStateWithLifecycle()
    val searchQuery by quranViewModel.searchQuery.collectAsStateWithLifecycle()
    val juzFilter by quranViewModel.juzFilter.collectAsStateWithLifecycle()
    val indexTab by quranViewModel.indexTab.collectAsStateWithLifecycle()
    val bookmarkedPages by quranViewModel.bookmarkedPages.collectAsStateWithLifecycle()
    val selectedReciter by quranViewModel.selectedReciter.collectAsStateWithLifecycle()
    val isMushafOpen by quranViewModel.isMushafOpen.collectAsStateWithLifecycle()
    val lastMushafPage by quranViewModel.lastMushafPage.collectAsStateWithLifecycle()
    val mushafEdition by quranViewModel.mushafEdition.collectAsStateWithLifecycle()

    LaunchedEffect(isMushafOpen) {
        onMushafOpenStateChanged(isMushafOpen)
    }

    if (isMushafOpen) {
        MushafBookView(
            quranViewModel = quranViewModel,
            onClose = { quranViewModel.closeMushafBook() }
        )
    } else {
        IllustratedMushafHub(
            surahs = allSurahs,
            searchQuery = searchQuery,
            juzFilter = juzFilter,
            indexTab = indexTab,
            bookmarkedPages = bookmarkedPages.toList(),
            lastMushafPage = lastMushafPage,
            mushafEdition = mushafEdition,
            reciters = quranViewModel.reciters,
            selectedReciter = selectedReciter,
            onSelectReciter = { quranViewModel.setReciter(it) },
            onSelectEdition = { quranViewModel.setMushafEdition(it) },
            onSearchChange = { quranViewModel.updateSearchQuery(it) },
            onJuzFilterChange = { quranViewModel.setJuzFilter(it) },
            onSelectTab = { quranViewModel.setIndexTab(it) },
            onOpenMushaf = { quranViewModel.openMushafBook(lastMushafPage, enableMuallim = false) },
            onOpenMuallim = { quranViewModel.openMushafBook(lastMushafPage, enableMuallim = true) },
            onOpenMushafPage = { quranViewModel.openMushafBook(it) },
            onOpenSurahInMushaf = { quranViewModel.openSurahInMushaf(it) },
            onRemoveBookmarkPage = { quranViewModel.toggleMushafBookmarkPage(it) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IllustratedMushafHub(
    surahs: List<QuranSurah>,
    searchQuery: String,
    juzFilter: Int,
    indexTab: QuranIndexTab,
    bookmarkedPages: List<Int>,
    lastMushafPage: Int,
    mushafEdition: MushafEdition,
    reciters: List<ReciterOption>,
    selectedReciter: String,
    onSelectReciter: (String) -> Unit,
    onSelectEdition: (MushafEdition) -> Unit,
    onSearchChange: (String) -> Unit,
    onJuzFilterChange: (Int) -> Unit,
    onSelectTab: (QuranIndexTab) -> Unit,
    onOpenMushaf: () -> Unit,
    onOpenMuallim: () -> Unit,
    onOpenMushafPage: (Int) -> Unit,
    onOpenSurahInMushaf: (Int) -> Unit,
    onRemoveBookmarkPage: (Int) -> Unit
) {
    var showReciterSheet by rememberSaveable { mutableStateOf(false) }
    var showTajweedGuideSheet by rememberSaveable { mutableStateOf(false) }
    val surahsListState = rememberLazyListState()
    val juzGridState = rememberLazyGridState()
    val bookmarksListState = rememberLazyListState()
    val activeReciterName = reciters.find { it.id == selectedReciter }?.nameAr ?: "العفاسي"
    val lastSurahName = remember(lastMushafPage) {
        QuranSeedData.surahNameForPage(lastMushafPage)
    }

    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary

    val editionSwitcher: @Composable (Modifier) -> Unit = { mod ->
        SanctuaryOutlinedGroup(
            cornerRadius = 14.dp,
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = mod
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MushafEdition.entries.forEach { edition ->
                    val selected = mushafEdition == edition
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                        else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectEdition(edition) }
                            .testTag("hub_edition_${edition.name}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                if (edition == MushafEdition.TAJWEED_COLOR) Icons.Default.Palette else Icons.Default.Hd,
                                contentDescription = null,
                                tint = if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    edition.shortTitleAr,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (edition == MushafEdition.TAJWEED_COLOR) "تجويد ملون" else "طبعة المدينة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val primaryLaunchActions: @Composable (Modifier) -> Unit = { mod ->
        Row(
            modifier = mod.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onOpenMushaf,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = primary),
                modifier = Modifier
                    .weight(1.15f)
                    .heightIn(min = 48.dp)
                    .testTag("quran_tab_mushaf")
            ) {
                Icon(Icons.Default.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("فتح المصحف الآن", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            OutlinedButton(
                onClick = onOpenMuallim,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("quran_tab_muallim")
            ) {
                Icon(Icons.Default.School, contentDescription = null, tint = gold, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("المصحف المعلم", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    val indexSegmentedBar: @Composable (Modifier) -> Unit = { mod ->
        SanctuarySegmentedBar(
            items = listOf(
                SanctuarySegmentItem(
                    QuranIndexTab.SURAHS,
                    "السور (١١٤)",
                    Icons.AutoMirrored.Filled.MenuBook,
                    "quran_tab_surahs"
                ),
                SanctuarySegmentItem(
                    QuranIndexTab.JUZ,
                    "الأجزاء (٣٠)",
                    Icons.Default.GridView,
                    "quran_tab_juz"
                ),
                SanctuarySegmentItem(
                    QuranIndexTab.BOOKMARKS,
                    "الحفظ (${bookmarkedPages.size})",
                    Icons.Default.Bookmark,
                    "quran_tab_bookmarks"
                )
            ),
            selected = indexTab,
            onSelect = onSelectTab,
            modifier = mod
        )
    }

    val indexBrowserPane: @Composable (Modifier, Boolean) -> Unit = { paneModifier, compactHorizontal ->
        val edgePad = if (compactHorizontal) 16.dp else 20.dp
        Column(modifier = paneModifier) {
            when (indexTab) {
                QuranIndexTab.SURAHS -> {
                    SanctuarySearchField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = "ابحث باسم السورة أو رقمها لفتحها في المصحف...",
                        modifier = Modifier.padding(horizontal = edgePad),
                        testTag = "quran_search_input"
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = edgePad),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0 to "كل السور", 30 to "جزء عمّ").forEach { (filterVal, label) ->
                            SanctuaryFilterChip(
                                label = label,
                                selected = juzFilter == filterVal,
                                onClick = { onJuzFilterChange(filterVal) },
                                useSecondaryAccent = true
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(
                        state = surahsListState,
                        contentPadding = PaddingValues(start = edgePad, end = edgePad, top = 4.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (searchQuery.isBlank() && juzFilter == 0) {
                            item(key = "resume_folio") {
                                SanctuarySurfaceCard(
                                    cornerRadius = 18.dp,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                    emphasis = 1.15f,
                                    modifier = Modifier
                                        .padding(bottom = 12.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable(onClick = onOpenMushaf)
                                        .testTag("open_mushaf_book_card")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .islamicGeometricWatermark(gold, lineAlpha = 0.06f)
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "متابعة الختمة المصوّرة",
                                                    fontFamily = AmiriFont,
                                                    fontSize = 21.sp,
                                                    lineHeight = 32.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                                Text(
                                                    "سورة $lastSurahName • ص $lastMushafPage / ٦٠٤",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable(onClick = onOpenMuallim)
                                                    .testTag("open_muallim_mushaf_card")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.PlayCircleFilled,
                                                        contentDescription = "بدء المصحف المعلم",
                                                        tint = primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        "المعلم",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = primary
                                                    )
                                                }
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { (lastMushafPage / 604f).coerceIn(0.01f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp)),
                                            color = gold,
                                            trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                        )
                                    }
                                }
                            }
                        }

                        itemsIndexed(surahs, key = { _, s -> s.id }) { idx, surah ->
                            SurahRowCard(
                                surah = surah,
                                onOpenMushafPage = { onOpenSurahInMushaf(surah.id) }
                            )
                            if (idx < surahs.lastIndex) {
                                SanctuaryHairlineDivider(insetStart = 60.dp)
                            }
                        }
                    }
                }

                QuranIndexTab.JUZ -> {
                    LazyVerticalGrid(
                        state = juzGridState,
                        columns = GridCells.Adaptive(minSize = 104.dp),
                        contentPadding = PaddingValues(start = edgePad, end = edgePad, top = 8.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(30, key = { idx -> idx + 1 }) { idx ->
                            val juzNum = idx + 1
                            val startPage = QuranSeedData.juzStartPages[idx]
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenMushafPage(startPage) }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "الجزء $juzNum",
                                        fontFamily = AmiriFont,
                                        fontSize = 18.sp,
                                        lineHeight = 28.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = primary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        "صفحة $startPage",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                QuranIndexTab.BOOKMARKS -> {
                    if (bookmarkedPages.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.BookmarkBorder,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "لا توجد صفحات محفوظة بعد",
                                    fontFamily = AmiriFont,
                                    fontSize = 22.sp,
                                    lineHeight = 34.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "أثناء تصفح المصحف المصوّر، اضغط على أيقونة الحفظ أعلى الصفحة للرجوع إليها سريعًا",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = bookmarksListState,
                            contentPadding = PaddingValues(start = edgePad, end = edgePad, top = 8.dp, bottom = 36.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(bookmarkedPages, key = { _, page -> page }) { idx, page ->
                                val surahName = QuranSeedData.surahNameForPage(page)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenMushafPage(page) }
                                        .padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            "صفحة $page من ٦٠٤",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = primary
                                        )
                                        Text(
                                            "سورة $surahName",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRemoveBookmarkPage(page) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Bookmark,
                                            contentDescription = "إزالة الحفظ",
                                            tint = gold
                                        )
                                    }
                                }
                                if (idx < bookmarkedPages.lastIndex) {
                                    SanctuaryHairlineDivider()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(sanctuaryCanvasBackdrop())
            .padding(top = 12.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        val isTwoPaneLandscape = maxWidth >= 600.dp

        if (isTwoPaneLandscape) {
            Row(
                modifier = Modifier
                    .widthIn(max = 1040.dp)
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SanctuaryScreenHeader(
                        title = "المصحف الشريف المصوّر",
                        subtitle = "${mushafEdition.titleAr} • القارئ: ${activeReciterName.substringAfterLast(" ")}",
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        SanctuaryOrbButton(
                            icon = Icons.Default.Palette,
                            contentDescription = "دليل أحكام التجويد",
                            tint = gold,
                            onClick = { showTajweedGuideSheet = true },
                            testTag = "hub_tajweed_guide_chip"
                        )
                        SanctuaryOrbButton(
                            icon = Icons.Default.RecordVoiceOver,
                            contentDescription = "اختيار القارئ",
                            tint = primary,
                            onClick = { showReciterSheet = true }
                        )
                    }
                    editionSwitcher(Modifier.padding(horizontal = 8.dp))
                    primaryLaunchActions(Modifier.padding(horizontal = 8.dp))
                    indexSegmentedBar(Modifier.padding(horizontal = 8.dp))
                }

                VerticalDivider(
                    modifier = Modifier.fillMaxHeight().padding(vertical = 8.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                )

                indexBrowserPane(
                    Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                    true
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
            ) {
                SanctuaryScreenHeader(
                    title = "المصحف الشريف المصوّر",
                    subtitle = "${mushafEdition.titleAr} • القارئ: ${activeReciterName.substringAfterLast(" ")}",
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    SanctuaryOrbButton(
                        icon = Icons.Default.Palette,
                        contentDescription = "دليل أحكام التجويد",
                        tint = gold,
                        onClick = { showTajweedGuideSheet = true },
                        testTag = "hub_tajweed_guide_chip"
                    )
                    SanctuaryOrbButton(
                        icon = Icons.Default.RecordVoiceOver,
                        contentDescription = "اختيار القارئ",
                        tint = primary,
                        onClick = { showReciterSheet = true }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                editionSwitcher(Modifier.padding(horizontal = 20.dp))
                Spacer(modifier = Modifier.height(10.dp))
                primaryLaunchActions(Modifier.padding(horizontal = 20.dp))
                Spacer(modifier = Modifier.height(10.dp))
                indexSegmentedBar(Modifier.padding(horizontal = 20.dp))
                Spacer(modifier = Modifier.height(12.dp))
                indexBrowserPane(Modifier.weight(1f).fillMaxWidth(), false)
            }
        }
    }

    if (showReciterSheet) {
        ModalBottomSheet(onDismissRequest = { showReciterSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    "اختر القارئ لتلاوة المصحف",
                    fontFamily = AmiriFont,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                reciters.forEach { reciter ->
                    ListItem(
                        headlineContent = { Text(reciter.nameAr, fontWeight = FontWeight.SemiBold) },
                        trailingContent = {
                            if (reciter.id == selectedReciter) {
                                Icon(Icons.Default.Check, contentDescription = "مختار", tint = primary)
                            }
                        },
                        modifier = Modifier.clickable {
                            onSelectReciter(reciter.id)
                            showReciterSheet = false
                        }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showTajweedGuideSheet) {
        TajweedComprehensiveGuideSheet(
            onDismiss = { showTajweedGuideSheet = false }
        )
    }
}

@Composable
private fun SurahRowCard(
    surah: QuranSurah,
    onOpenMushafPage: () -> Unit
) {
    val startPage = remember(surah.id) { QuranSeedData.startPageForSurah(surah.id) }
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val fillTint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenMushafPage)
            .padding(horizontal = 4.dp, vertical = 12.dp)
            .testTag("surah_card_${surah.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            // Octagonal Islamic Star Medallion
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(44.dp)
            ) {
                Spacer(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val r = size.minDimension * 0.45f
                            val star = Path()
                            for (i in 0 until 8) {
                                val angle = i * PI / 4.0
                                val rad = if (i % 2 == 0) r else r * 0.80f
                                val x = cx + (rad * cos(angle)).toFloat()
                                val y = cy + (rad * sin(angle)).toFloat()
                                if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
                            }
                            star.close()
                            val stroke = Stroke(width = 1.2.dp.toPx())
                            val strokeColor = gold.copy(alpha = 0.55f)
                            onDrawBehind {
                                drawPath(path = star, color = fillTint)
                                drawPath(path = star, color = strokeColor, style = stroke)
                            }
                        }
                )
                Text(
                    "${surah.id}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = primary
                )
            }

            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    "سورة ${surah.name}",
                    fontFamily = AmiriFont,
                    fontSize = 21.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "${surah.type} · ${surah.totalAyahs} آية · ص $startPage",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Icon(
            Icons.Default.AutoStories,
            contentDescription = "فتح في المصحف المصور",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

