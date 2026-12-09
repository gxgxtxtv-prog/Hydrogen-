package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ArabicSearchNormalizer
import com.example.domain.ArchiveVolume
import com.example.ui.components.sanctuaryEnterTransition
import com.example.ui.components.sanctuaryExitTransition
import com.example.domain.BookChapter
import com.example.domain.BookTextEntry
import com.example.domain.DevicePerformanceProfile
import com.example.domain.IslamicBook
import com.example.domain.LibrarySourceType
import com.example.domain.QuranVerseTextFormatter
import com.example.domain.ReaderFontFamily
import com.example.domain.ReaderPaperTheme
import com.example.ui.components.islamicGeometricWatermark
import com.example.ui.components.luxurySpecularBorder
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.ReadexProFont
import com.example.ui.theme.ScheherazadeNewFont
import com.example.viewmodel.BookReaderUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryReaderScreen(
    state: BookReaderUiState,
    isFavorite: Boolean,
    isChapterBookmarked: Boolean = false,
    onToggleFavorite: () -> Unit,
    onToggleChapterBookmark: () -> Unit = {},
    onSelectChapter: (BookChapter) -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onChangeLineHeight: (Float) -> Unit = {},
    onChangeFontFamily: (ReaderFontFamily) -> Unit = {},
    onChangePaperTheme: (ReaderPaperTheme) -> Unit,
    onSearchInChapter: (String) -> Unit,
    onSaveQuote: (BookTextEntry) -> Unit = {},
    onSaveScrollPosition: (Int) -> Unit = {},
    onOpenOrDownloadVolume: (ArchiveVolume) -> Unit,
    onClosePdfViewer: () -> Unit,
    onRetry: () -> Unit,
    onDeleteCache: (IslamicBook) -> Unit,
    onNavigateBack: () -> Unit
) {
    val book = state.activeBook ?: return

    if (state.activePdfFile != null) {
        BackHandler { onClosePdfViewer() }
        InAppPdfViewerScreen(
            pdfFile = state.activePdfFile,
            title = state.activePdfTitle.ifBlank { book.title },
            onNavigateBack = onClosePdfViewer
        )
        return
    }

    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    var showChaptersSheet by rememberSaveable(book.id) { mutableStateOf(false) }
    var showSynopsis by rememberSaveable(book.id) { mutableStateOf(book.sourceType == LibrarySourceType.ARCHIVE_PDF) }
    var showTypographyPanel by rememberSaveable(book.id) { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable(book.id) { mutableStateOf(false) }

    val systemDark = isSystemInDarkTheme()
    val paperBgColor = when (state.paperTheme) {
        ReaderPaperTheme.SYSTEM -> MaterialTheme.colorScheme.background
        ReaderPaperTheme.WARM_PARCHMENT -> Color(0xFFF6F1E5)
        ReaderPaperTheme.PURE_WHITE -> Color(0xFFFAF9F6)
        ReaderPaperTheme.DARK_NIGHT -> Color(0xFF0A1113)
    }
    val paperCardColor = when (state.paperTheme) {
        ReaderPaperTheme.SYSTEM -> MaterialTheme.colorScheme.surface
        ReaderPaperTheme.WARM_PARCHMENT -> Color(0xFFFCF8EE)
        ReaderPaperTheme.PURE_WHITE -> Color(0xFFFFFFFF)
        ReaderPaperTheme.DARK_NIGHT -> Color(0xFF111C1E)
    }
    val paperInkColor = when (state.paperTheme) {
        ReaderPaperTheme.SYSTEM -> MaterialTheme.colorScheme.onSurface
        ReaderPaperTheme.WARM_PARCHMENT -> Color(0xFF1F1910)
        ReaderPaperTheme.PURE_WHITE -> Color(0xFF121816)
        ReaderPaperTheme.DARK_NIGHT -> Color(0xFFF0ECE1)
    }
    val isReaderDark = when (state.paperTheme) {
        ReaderPaperTheme.DARK_NIGHT -> true
        ReaderPaperTheme.WARM_PARCHMENT, ReaderPaperTheme.PURE_WHITE -> false
        ReaderPaperTheme.SYSTEM -> systemDark
    }
    val readerFontFamily = when (state.fontFamily) {
        ReaderFontFamily.AMIRI -> AmiriFont
        ReaderFontFamily.SCHEHERAZADE -> ScheherazadeNewFont
        ReaderFontFamily.READEX_PRO -> ReadexProFont
    }
    val verseHighlightColor = if (isReaderDark) Color(0xFF6FE3BE) else Color(0xFF0C6B4E)
    val verseBgHighlight = if (isReaderDark) Color(0xFF0F2D24) else Color(0xFFECF7F2)

    Scaffold(
        containerColor = if (book.isLiveTextReader) paperBgColor else MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            book.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            book.author,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("reader_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "العودة للمكتبة")
                    }
                },
                actions = {
                    if (book.isLiveTextReader && state.selectedChapter != null) {
                        IconButton(
                            onClick = onToggleChapterBookmark,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reader_chapter_bookmark_btn")
                        ) {
                            Icon(
                                if (isChapterBookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = if (isChapterBookmarked) "إزالة علامة الفصل" else "وضع علامة على الفصل",
                                tint = if (isChapterBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { showTypographyPanel = !showTypographyPanel },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reader_typography_btn")
                        ) {
                            Icon(
                                Icons.Default.TextFormat,
                                contentDescription = "إعدادات الخط والورق",
                                tint = if (showTypographyPanel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    IconButton(
                        onClick = { showSynopsis = !showSynopsis },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("reader_info_toggle_btn")
                    ) {
                        Icon(
                            if (showSynopsis) Icons.Default.ExpandLess else Icons.Default.Info,
                            contentDescription = "بطاقة الكتاب"
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("reader_favorite_btn")
                    ) {
                        Icon(
                            if (isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                            tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
            ) {
                AnimatedVisibility(
                    visible = showSynopsis,
                    enter = sanctuaryEnterTransition(),
                    exit = sanctuaryExitTransition()
                ) {
                    BookOverviewBanner(
                        book = book,
                        hasDownloads = state.archiveVolumes.any { it.isDownloaded } || state.entries.isNotEmpty(),
                        onRequestDeleteCache = { showDeleteConfirm = true }
                    )
                }

                if (book.isLiveTextReader) {
                    // Chapter & typography toolbar
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val currentIdx = state.chapters.indexOfFirst { it.id == state.selectedChapter?.id }
                                IconButton(
                                    onClick = {
                                        if (currentIdx > 0) onSelectChapter(state.chapters[currentIdx - 1])
                                    },
                                    enabled = currentIdx > 0,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("reader_prev_chapter_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "القسم السابق")
                                }

                                OutlinedButton(
                                    onClick = { showChaptersSheet = true },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("reader_chapter_picker_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        state.selectedChapter?.titleAr ?: "اختر السورة / الباب",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                                }

                                IconButton(
                                    onClick = {
                                        if (currentIdx in 0 until state.chapters.lastIndex) {
                                            onSelectChapter(state.chapters[currentIdx + 1])
                                        }
                                    },
                                    enabled = currentIdx in 0 until state.chapters.lastIndex,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("reader_next_chapter_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "القسم التالي")
                                }
                            }

                            val currentChapterIdx = state.chapters.indexOfFirst { it.id == state.selectedChapter?.id }
                            if (state.chapters.isNotEmpty() && currentChapterIdx >= 0) {
                                LinearProgressIndicator(
                                    progress = {
                                        ((currentChapterIdx + 1).toFloat() / state.chapters.size.toFloat()).coerceIn(0.03f, 1f)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }

                            if (book.sourceType == LibrarySourceType.WIKISOURCE_BOOK) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        if (state.isChapterCachedOffline) "نص الفصل محفوظ للقراءة دون اتصال"
                                        else "موجز وشواهد موثقة — اضغط جلب لتنزيل نص ويكي مصدر",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (state.isChapterCachedOffline) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = onRetry,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("تحديث النص", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = showTypographyPanel,
                                enter = sanctuaryEnterTransition(),
                                exit = sanctuaryExitTransition()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilledTonalIconButton(
                                            onClick = { onAdjustFontSize(-1.5f) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("reader_font_dec_btn")
                                        ) {
                                            Text("أ-", fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            "${state.fontSizeSp.roundToInt()}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        FilledTonalIconButton(
                                            onClick = { onAdjustFontSize(1.5f) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("reader_font_inc_btn")
                                        ) {
                                            Text("أ+", fontWeight = FontWeight.Bold)
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))

                                        ReaderPaperTheme.entries.forEach { themeOption ->
                                            FilterChip(
                                                selected = state.paperTheme == themeOption,
                                                onClick = { onChangePaperTheme(themeOption) },
                                                label = { Text(themeOption.arabicLabel, maxLines = 1) },
                                                modifier = Modifier.testTag("reader_theme_${themeOption.name.lowercase()}")
                                            )
                                        }
                                    }

                                    // Arabic Font Selector
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "الخط:",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        ReaderFontFamily.entries.forEach { family ->
                                            FilterChip(
                                                selected = state.fontFamily == family,
                                                onClick = { onChangeFontFamily(family) },
                                                label = { Text(family.arabicLabel, maxLines = 1) },
                                                modifier = Modifier.testTag("reader_font_${family.name.lowercase()}")
                                            )
                                        }
                                    }

                                    // Line Height Spacing Slider
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            "تباعد الأسطر",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Slider(
                                            value = state.lineHeightMultiplier,
                                            onValueChange = onChangeLineHeight,
                                            valueRange = 1.45f..2.20f,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("reader_line_height_slider")
                                        )
                                        Text(
                                            String.format(Locale.US, "%.1f×", state.lineHeightMultiplier),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            if (state.entries.size > 3) {
                                OutlinedTextField(
                                    value = state.inReaderSearchQuery,
                                    onValueChange = onSearchInChapter,
                                    singleLine = true,
                                    placeholder = { Text("ابحث داخل هذا الباب أو السورة...") },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (state.inReaderSearchQuery.isNotEmpty()) {
                                            IconButton(onClick = { onSearchInChapter("") }) {
                                                Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reader_in_chapter_search")
                                )
                            }
                        }
                    }

                    when {
                        state.isLoadingChapters || state.isLoadingContent -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        "جاري جلب النص المحقق وحفظه للقراءة دون اتصال...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = paperInkColor.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                        state.errorMessage != null -> {
                            ReaderErrorBox(
                                message = state.errorMessage,
                                onRetry = onRetry
                            )
                        }
                        else -> {
                            val normFilter = ArabicSearchNormalizer.normalize(state.inReaderSearchQuery)
                            val visibleEntries = remember(state.entries, normFilter) {
                                if (normFilter.isBlank()) state.entries
                                else state.entries.filter {
                                    ArabicSearchNormalizer.normalize(it.body).contains(normFilter) ||
                                        ArabicSearchNormalizer.normalize(it.heading).contains(normFilter)
                                }
                            }

                            if (visibleEntries.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        "لا توجد فقرات مطابقة في هذا القسم.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = paperInkColor.copy(alpha = 0.7f)
                                    )
                                }
                            } else {
                                val chapterIdKey = state.selectedChapter?.id.orEmpty()
                                val listState = rememberLazyListState()

                                LaunchedEffect(chapterIdKey, state.savedEntryIndex, visibleEntries.size) {
                                    if (state.savedEntryIndex > 0 &&
                                        state.savedEntryIndex < visibleEntries.size &&
                                        normFilter.isBlank()
                                    ) {
                                        listState.scrollToItem(state.savedEntryIndex)
                                    }
                                }

                                LaunchedEffect(listState, chapterIdKey) {
                                    snapshotFlow { listState.firstVisibleItemIndex }
                                        .distinctUntilChanged()
                                        .collect { idx ->
                                            if (idx >= 0) onSaveScrollPosition(idx)
                                        }
                                }

                                val currentIdx = state.chapters.indexOfFirst { it.id == state.selectedChapter?.id }

                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(paperBgColor),
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    itemsIndexed(
                                        items = visibleEntries,
                                        key = { index, item -> "${chapterIdKey}_${item.number}_$index" }
                                    ) { _, entry ->
                                        val formattedBody = remember(
                                            entry.body,
                                            state.fontSizeSp,
                                            isReaderDark
                                        ) {
                                            QuranVerseTextFormatter.formatBodyText(
                                                text = entry.body,
                                                verseColor = verseHighlightColor,
                                                verseFontSize = (state.fontSizeSp + 1.5f).sp,
                                                verseBackgroundColor = verseBgHighlight
                                            )
                                        }
                                        BookEntryTextCard(
                                            entry = entry,
                                            formattedBody = formattedBody,
                                            fontFamily = readerFontFamily,
                                            fontSizeSp = state.fontSizeSp,
                                            lineHeightMultiplier = state.lineHeightMultiplier,
                                            cardColor = paperCardColor,
                                            inkColor = paperInkColor,
                                            isDarkPaper = isReaderDark,
                                            onCopy = {
                                                copyArabicPassage(context, book.title, entry)
                                            },
                                            onShare = {
                                                shareArabicPassage(context, book.title, entry)
                                            },
                                            onSaveQuote = {
                                                onSaveQuote(entry)
                                                Toast.makeText(context, "تم حفظ الاقتباس في مفضلة اقتباساتك", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }

                                    // Previous / Next Chapter Navigation Footer
                                    if (state.chapters.size > 1) {
                                        item {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 6.dp, bottom = 20.dp),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = {
                                                        if (currentIdx > 0) onSelectChapter(state.chapters[currentIdx - 1])
                                                    },
                                                    enabled = currentIdx > 0,
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("الباب السابق", maxLines = 1)
                                                }
                                                Button(
                                                    onClick = {
                                                        if (currentIdx in 0 until state.chapters.lastIndex) {
                                                            onSelectChapter(state.chapters[currentIdx + 1])
                                                        }
                                                    },
                                                    enabled = currentIdx in 0 until state.chapters.lastIndex,
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                ) {
                                                    Text("الباب التالي", maxLines = 1)
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // ARCHIVE_PDF Multi-volume / Classic PDF library workflow
                    when {
                        state.isLoadingChapters -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        "جاري التحقق من مجلدات الكتاب المصورة...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        state.errorMessage != null && state.archiveVolumes.isEmpty() -> {
                            ReaderErrorBox(
                                message = state.errorMessage,
                                onRetry = onRetry
                            )
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (state.errorMessage != null) {
                                    item {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.errorContainer
                                        ) {
                                            Text(
                                                state.errorMessage,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                }

                                item {
                                    Text(
                                        "مجلدات الكتاب المتاحة (${state.archiveVolumes.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                itemsIndexed(
                                    items = state.archiveVolumes,
                                    key = { _, v -> v.fileName }
                                ) { idx, volume ->
                                    val isDownloading = state.downloadingVolumeName == volume.fileName
                                    ArchiveVolumeCard(
                                        volume = volume,
                                        isDownloading = isDownloading,
                                        progress = if (isDownloading) state.downloadProgress else 0f,
                                        index = idx,
                                        onClick = { onOpenOrDownloadVolume(volume) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showChaptersSheet) {
        ChapterPickerModalSheet(
            bookTitle = book.title,
            chapters = state.chapters,
            selectedChapter = state.selectedChapter,
            onSelect = { ch ->
                showChaptersSheet = false
                onSelectChapter(ch)
            },
            onDismiss = { showChaptersSheet = false }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف الملفات المحفوظة", fontWeight = FontWeight.Bold) },
            text = { Text("سيتم حذف ملفات هذا الكتاب المحفوظة على الجهاز لتوفير المساحة، ويمكنك إعادة تحميلها لاحقًا.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteCache(book)
                    }
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun BookOverviewBanner(
    book: IslamicBook,
    hasDownloads: Boolean,
    onRequestDeleteCache: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f))
                .luxurySpecularBorder(cornerRadius = 20.dp)
                .islamicGeometricWatermark(accentColor = MaterialTheme.colorScheme.secondary, lineAlpha = 0.08f)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    AssistChip(
                        onClick = {},
                        label = { Text(book.category.badgeTitle, fontWeight = FontWeight.Bold) }
                    )
                    if (book.madhab != null) {
                        AssistChip(
                            onClick = {},
                            label = { Text(book.madhab.arabicTitle) }
                        )
                    }
                }
                Text(
                    "${book.volumesCount} مجلد • ${book.authorDeathHijri}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                book.description,
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 23.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                book.keyTopics.forEach { topic ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            topic,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (hasDownloads) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onRequestDeleteCache) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("مسح الكاش المحلي", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun BookEntryTextCard(
    entry: BookTextEntry,
    formattedBody: androidx.compose.ui.text.AnnotatedString,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    fontSizeSp: Float,
    lineHeightMultiplier: Float,
    cardColor: Color,
    inkColor: Color,
    isDarkPaper: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSaveQuote: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardColor,
        tonalElevation = if (isDarkPaper) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                0.8.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = if (isDarkPaper) 0.35f else 0.25f),
                RoundedCornerShape(18.dp)
            )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        entry.heading.ifBlank { "#${entry.number}" },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row {
                    IconButton(
                        onClick = onSaveQuote,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Default.FormatQuote,
                            contentDescription = "حفظ اقتباس",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = "نسخ النص",
                            tint = inkColor.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = "مشاركة النص",
                            tint = inkColor.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = formattedBody,
                fontFamily = fontFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * lineHeightMultiplier).sp,
                color = inkColor
            )
        }
    }
}

@Composable
private fun ArchiveVolumeCard(
    volume: ArchiveVolume,
    isDownloading: Boolean,
    progress: Float,
    index: Int,
    onClick: () -> Unit
) {
    val sizeText = remember(volume.sizeBytes) {
        if (volume.sizeBytes <= 0L) "PDF مصور"
        else String.format(Locale.US, "%.1f MB", volume.sizeBytes / (1024f * 1024f))
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .luxurySpecularBorder(cornerRadius = 18.dp)
            .clickable(enabled = !isDownloading, onClick = onClick)
            .testTag("volume_card_$index")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (volume.isDownloaded) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.secondaryContainer
                            )
                    ) {
                        Icon(
                            if (volume.isDownloaded) Icons.AutoMirrored.Filled.MenuBook else Icons.Default.CloudDownload,
                            contentDescription = null,
                            tint = if (volume.isDownloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            volume.displayTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (volume.isDownloaded) "$sizeText • محفوظ للقراءة بدون إنترنت"
                            else "$sizeText • ملف PDF",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (volume.isDownloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onClick,
                    enabled = !isDownloading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("volume_action_btn_$index")
                ) {
                    Text(
                        when {
                            isDownloading -> "${(progress * 100).roundToInt()}%"
                            volume.isDownloaded -> "قراءة"
                            else -> "تحميل"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (isDownloading) {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0.02f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ReaderErrorBox(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Default.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(48.dp)
            )
            Text(
                message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("reader_retry_btn")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("إعادة المحاولة", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChapterPickerModalSheet(
    bookTitle: String,
    chapters: List<BookChapter>,
    selectedChapter: BookChapter?,
    onSelect: (BookChapter) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val normalized = remember(query) { ArabicSearchNormalizer.normalize(query) }
    val filtered = remember(chapters, normalized) {
        if (normalized.isBlank()) chapters
        else chapters.filter {
            ArabicSearchNormalizer.normalize(it.titleAr).contains(normalized) ||
                it.number.toString().contains(normalized)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                "فهرس: $bookTitle",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("ابحث في السور أو الأبواب...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chapter_picker_search")
            )
            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered, key = { it.id }) { chapter ->
                    val isSelected = selectedChapter?.id == chapter.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(chapter) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    chapter.titleAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (chapter.subtitle.isNotBlank()) {
                                    Text(
                                        chapter.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = "محدد حاليًا",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InAppPdfViewerScreen(
    pdfFile: File,
    title: String,
    onNavigateBack: () -> Unit
) {
    var pageCount by remember { mutableIntStateOf(0) }
    var currentPage by remember { mutableIntStateOf(0) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(true) }
    var nightInvertMode by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var pdfError by remember { mutableStateOf<String?>(null) }

    val renderMutex = remember { Mutex() }
    var parcelFd by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var pdfRenderer by remember { mutableStateOf<PdfRenderer?>(null) }

    val context = LocalContext.current
    val perfTier = remember(context) { DevicePerformanceProfile.current(context) }

    DisposableEffect(pdfFile.absolutePath) {
        try {
            val fd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(fd)
            parcelFd = fd
            pdfRenderer = renderer
            pageCount = renderer.pageCount
            currentPage = 0
            pdfError = null
        } catch (t: Throwable) {
            pdfError = t.message ?: "تعذّر فتح ملف الـ PDF"
        }

        onDispose {
            renderedBitmap = null
            try {
                pdfRenderer?.close()
                parcelFd?.close()
            } catch (_: Throwable) {
            }
            pdfRenderer = null
            parcelFd = null
        }
    }

    LaunchedEffect(pdfRenderer, currentPage, pageCount, perfTier.maxPdfDecodeWidthPx) {
        val renderer = pdfRenderer ?: return@LaunchedEffect
        if (currentPage !in 0 until pageCount) return@LaunchedEffect
        isRendering = true
        delay(65L)
        val targetWidth = perfTier.maxPdfDecodeWidthPx
        val bitmap = withContext(Dispatchers.IO) {
            renderMutex.withLock {
                if (!isActive) return@withLock null
                try {
                    renderer.openPage(currentPage).use { page ->
                        val aspect = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                        val targetHeight = (targetWidth * aspect).roundToInt().coerceIn(360, 2200)
                        val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(AndroidColor.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                } catch (_: Throwable) {
                    null
                }
            }
        }
        if (isActive && bitmap != null) {
            renderedBitmap = bitmap
            isRendering = false
            zoomScale = 1f
            offsetX = 0f
            offsetY = 0f
        } else if (isActive) {
            isRendering = false
        }
    }

    val invertColorFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.92f, 0f, 0f, 0f, 240f,
                    0f, -0.92f, 0f, 0f, 236f,
                    0f, 0f, -0.92f, 0f, 224f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    Scaffold(
        containerColor = if (nightInvertMode) Color(0xFF0A0F0D) else MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (pageCount > 0) {
                            Text(
                                "صفحة ${currentPage + 1} من $pageCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pdf_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "إغلاق القارئ")
                    }
                },
                actions = {
                    if (zoomScale > 1.05f) {
                        IconButton(
                            onClick = {
                                zoomScale = 1f
                                offsetX = 0f
                                offsetY = 0f
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.CenterFocusStrong, contentDescription = "إعادة ضبط التكبير")
                        }
                    }
                    IconButton(
                        onClick = { nightInvertMode = !nightInvertMode },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pdf_night_toggle_btn")
                    ) {
                        Icon(
                            if (nightInvertMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "تبديل وضع القراءة الليلي"
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (pageCount > 0) {
                Surface(
                    tonalElevation = 3.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        if (pageCount > 1) {
                            Slider(
                                value = currentPage.toFloat(),
                                onValueChange = { currentPage = it.roundToInt().coerceIn(0, pageCount - 1) },
                                valueRange = 0f..(pageCount - 1).toFloat()
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = { if (currentPage > 0) currentPage-- },
                                enabled = currentPage > 0,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pdf_prev_page_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("السابقة", fontWeight = FontWeight.Bold)
                            }

                            Text(
                                "${currentPage + 1} / $pageCount",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )

                            FilledTonalButton(
                                onClick = { if (currentPage < pageCount - 1) currentPage++ },
                                enabled = currentPage < pageCount - 1,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pdf_next_page_btn")
                            ) {
                                Text("التالية", fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (zoomScale > 1.2f) {
                                zoomScale = 1f
                                offsetX = 0f
                                offsetY = 0f
                            } else {
                                zoomScale = 2.1f
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextZoom = (zoomScale * zoom).coerceIn(1f, 3.5f)
                        zoomScale = nextZoom
                        if (nextZoom > 1.05f) {
                            offsetX += pan.x
                            offsetY += pan.y
                        } else {
                            offsetX = 0f
                            offsetY = 0f
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            when {
                pdfError != null -> {
                    Text(
                        pdfError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(24.dp),
                        textAlign = TextAlign.Center
                    )
                }
                renderedBitmap != null -> {
                    Image(
                        bitmap = renderedBitmap!!.asImageBitmap(),
                        contentDescription = "صفحة ${currentPage + 1}",
                        contentScale = ContentScale.Fit,
                        colorFilter = if (nightInvertMode) invertColorFilter else null,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                                translationX = offsetX
                                translationY = offsetY
                            }
                    )
                    if (isRendering) {
                        CircularProgressIndicator(modifier = Modifier.size(36.dp))
                    }
                }
                else -> {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

private fun copyArabicPassage(context: Context, bookTitle: String, entry: BookTextEntry) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val content = "$bookTitle (${entry.heading})\n\n${entry.body}"
    cm.setPrimaryClip(ClipData.newPlainText("IslamicPassage", content))
    Toast.makeText(context, "تم نسخ النص", Toast.LENGTH_SHORT).show()
}

private fun shareArabicPassage(context: Context, bookTitle: String, entry: BookTextEntry) {
    val content = "$bookTitle — ${entry.heading}\n\n${entry.body}\n\n(من المكتبة الإسلامية في تطبيق هداية)"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, content)
    }
    context.startActivity(Intent.createChooser(intent, "مشاركة الفائدة"))
}
