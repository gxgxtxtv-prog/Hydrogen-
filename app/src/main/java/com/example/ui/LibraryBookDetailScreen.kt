package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ArchiveVolume
import com.example.domain.BookChapter
import com.example.domain.BookContentStatus
import com.example.domain.IslamicBook
import com.example.domain.LibraryRecommendationEngine
import com.example.domain.ReadingListCollection
import com.example.domain.ReadingProgressRecord
import com.example.ui.components.luxurySpecularBorder
import com.example.ui.theme.AmiriFont
import com.example.viewmodel.BookDetailUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LibraryBookDetailScreen(
    detailState: BookDetailUiState,
    isFavorite: Boolean,
    isDownloaded: Boolean,
    savedProgress: ReadingProgressRecord?,
    readingLists: List<ReadingListCollection>,
    onToggleFavorite: () -> Unit,
    onReadFromBeginningOrResume: (IslamicBook) -> Unit,
    onReadSpecificChapter: (IslamicBook, BookChapter) -> Unit,
    onOpenArchiveVolume: (IslamicBook, ArchiveVolume) -> Unit,
    onSelectRelatedBook: (IslamicBook) -> Unit,
    onToggleBookInList: (String, String) -> Unit,
    onCreateListWithBook: (String, String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val book = detailState.book ?: return
    val context = LocalContext.current
    var showReadingListPicker by remember { mutableStateOf(false) }

    BackHandler { onNavigateBack() }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "بطاقة الكتاب",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("book_detail_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "العودة")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showReadingListPicker = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("book_detail_add_to_list_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = "إضافة إلى قائمة قراءة")
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("book_detail_fav_btn")
                    ) {
                        Icon(
                            if (isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "المفضلة",
                            tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            val shareText = buildString {
                                appendLine("«${book.title}»")
                                appendLine("تأليف: ${book.author} (${book.authorDeathHijri})")
                                appendLine("التصنيف: ${book.category.arabicTitle} — ${book.subCategory}")
                                appendLine()
                                appendLine(book.description)
                                append("عبر المكتبة الإسلامية في تطبيق هداية")
                            }
                            context.startActivity(
                                Intent.createChooser(
                                    Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    },
                                    "مشاركة بطاقة الكتاب"
                                )
                            )
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("book_detail_share_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "مشاركة الكتاب")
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Editorial Presentation Hero Header
                item {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .luxurySpecularBorder(cornerRadius = 28.dp, emphasis = 1.2f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                                            MaterialTheme.colorScheme.surface
                                        )
                                    )
                                )
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LibraryBookCover(
                                    book = book,
                                    width = 124.dp,
                                    height = 176.dp,
                                    isDownloaded = isDownloaded,
                                    compactTitleLines = 4
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        book.title,
                                        fontFamily = AmiriFont,
                                        fontSize = 23.sp,
                                        lineHeight = 31.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "${book.author} • ${book.authorDeathHijri}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                        ) {
                                            Text(
                                                "${book.category.badgeTitle} • ${book.subCategory}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        BookContentStatusBadge(
                                            status = book.contentStatus,
                                            isCachedOffline = isDownloaded
                                        )
                                    }
                                    if (savedProgress != null) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                "وصلت إلى: ${savedProgress.chapterTitle}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            LinearProgressIndicator(
                                                progress = { savedProgress.progressFraction },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(5.dp)
                                                    .clip(RoundedCornerShape(3.dp)),
                                                color = MaterialTheme.colorScheme.primary,
                                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            // Primary Read CTA
                            Button(
                                onClick = { onReadFromBeginningOrResume(book) },
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("book_detail_read_cta")
                            ) {
                                Icon(
                                    if (book.isLiveTextReader) Icons.AutoMirrored.Filled.MenuBook else Icons.Default.PictureAsPdf,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    when {
                                        savedProgress != null -> "متابعة القراءة — ${savedProgress.chapterTitle}"
                                        book.isLiveTextReader -> "فتح الكتاب وبدء القراءة"
                                        else -> "عرض مجلدات PDF المتاحة"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // 2. Editorial Synopsis & Key Topics
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .luxurySpecularBorder(cornerRadius = 24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "التعريف العلمي بالكتاب",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                book.description,
                                style = MaterialTheme.typography.bodyMedium,
                                lineHeight = 24.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                book.keyTopics.forEach { topic ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            topic,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Edition, Provenance & Transparent Content Status Card
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .luxurySpecularBorder(cornerRadius = 24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    "توثيق المصدر والنسخة",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            ProvenanceLine("حالة المحتوى", book.contentStatus.arabicLabel)
                            Text(
                                book.contentStatus.descriptionAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            ProvenanceLine("المصدر الرقمي", book.sourceLabel)
                            ProvenanceLine("الترخيص والنشر", book.licenseLabel)
                            ProvenanceLine("عدد الأجزاء / المجلدات", "${book.volumesCount} مجلد / قسم")
                        }
                    }
                }

                // 4. Verified Chapter Index (especially highlighted for Qisas al-Anbiya & live books)
                if (book.isLiveTextReader) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                if (book.id == "book_qisas_anbiya_ibn_kathir") {
                                    "فهرس قصص الأنبياء الموثق (${detailState.chapters.size} باباً)"
                                } else {
                                    "فهرس الأبواب والسور"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (detailState.isLoadingChapters) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text("جارٍ تحميل الفهرس...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    val previewChapters = if (book.id == "book_qisas_anbiya_ibn_kathir") {
                        detailState.chapters
                    } else {
                        detailState.chapters.take(18)
                    }

                    items(previewChapters, key = { "detail_ch_${it.id}" }) { chapter ->
                        val isSavedChapter = savedProgress?.chapterId == chapter.id
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSavedChapter) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp)
                                .luxurySpecularBorder(cornerRadius = 16.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onReadSpecificChapter(book, chapter) }
                                .testTag("detail_chapter_${chapter.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            "${chapter.number}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        chapter.titleAr,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (chapter.subtitle.isNotBlank()) {
                                        Text(
                                            chapter.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Icon(
                                    Icons.Default.ChevronLeft,
                                    contentDescription = "قراءة الفصل",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (detailState.chapters.size > previewChapters.size) {
                        item {
                            TextButton(
                                onClick = { onReadFromBeginningOrResume(book) },
                                modifier = Modifier
                                    .padding(horizontal = 18.dp)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("عرض كامل الفهرس (${detailState.chapters.size} قسماً) داخل القارئ")
                            }
                        }
                    }
                }

                // 5. PDF Backup Edition Section (Archive PDF volumes for Archive books or alternate PDFs)
                if (detailState.alternateArchiveVolumes.isNotEmpty() || !book.isLiveTextReader) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp)
                                .luxurySpecularBorder(cornerRadius = 24.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    if (book.alternateArchiveKey != null) "النسخة المصورة الاحتياطية (Archive.org PDF)"
                                    else "مجلدات النسخة المصورة (PDF)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (detailState.isLoadingArchiveVolumes) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Text("جارٍ التحقق من ملفات Archive.org...", style = MaterialTheme.typography.bodySmall)
                                    }
                                } else {
                                    detailState.alternateArchiveVolumes.take(6).forEach { vol ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { onOpenArchiveVolume(book, vol) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(
                                                        if (vol.isDownloaded) Icons.Default.CheckCircle else Icons.Default.PictureAsPdf,
                                                        contentDescription = null,
                                                        tint = if (vol.isDownloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        vol.displayTitle,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    if (vol.isDownloaded) "فتح" else "تحميل",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. Related Books Rail (Grounded Metadata Links)
                if (detailState.relatedBooks.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "كتب ذات صلة بهذا الكتاب",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(detailState.relatedBooks, key = { "rel_${it.book.id}" }) { rec ->
                                    Column(
                                        modifier = Modifier
                                            .width(136.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onSelectRelatedBook(rec.book) },
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        LibraryBookCover(
                                            book = rec.book,
                                            width = 136.dp,
                                            height = 182.dp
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

    if (showReadingListPicker) {
        ReadingListPickerDialog(
            book = book,
            lists = readingLists,
            onToggleList = { listId -> onToggleBookInList(listId, book.id) },
            onCreateList = { title -> onCreateListWithBook(title, book.id) },
            onDismiss = { showReadingListPicker = false }
        )
    }
}

@Composable
private fun ProvenanceLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.38f)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.62f)
        )
    }
}

@Composable
fun ReadingListPickerDialog(
    book: IslamicBook,
    lists: List<ReadingListCollection>,
    onToggleList: (String) -> Unit,
    onCreateList: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newListTitle by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("إضافة إلى قائمة قراءة", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    book.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                lists.forEach { list ->
                    val checked = book.id in list.bookIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onToggleList(list.id) }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = checked, onCheckedChange = { onToggleList(list.id) })
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(list.title, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            "${list.bookIds.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider()
                OutlinedTextField(
                    value = newListTitle,
                    onValueChange = { newListTitle = it },
                    singleLine = true,
                    placeholder = { Text("إنشاء قائمة جديدة (مثلاً: كتب رمضان)") },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (newListTitle.isNotBlank()) {
                                    onCreateList(newListTitle)
                                    newListTitle = ""
                                }
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "إضافة قائمة")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("تم") }
        }
    )
}
