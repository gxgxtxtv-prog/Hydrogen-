package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MushafAyahEntity
import com.example.domain.MushafWordHighlightBox
import com.example.ui.components.sanctuaryEnterTransition
import com.example.ui.components.sanctuaryExitTransition
import com.example.ui.components.sanctuaryMotionMillis
import com.example.ui.theme.AmiriFont
import com.example.viewmodel.MuallimPlaybackState
import com.example.viewmodel.ReciterOption
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MuallimControlDeck(
    pageNumber: Int,
    pageAyahs: List<MushafAyahEntity>,
    activeWordBoxes: List<MushafWordHighlightBox>,
    muallimState: MuallimPlaybackState,
    reciters: List<ReciterOption>,
    selectedReciterId: String,
    isNightPaper: Boolean,
    surfaceChrome: Color,
    inkColor: Color,
    frameGold: Color,
    frameAccent: Color,
    bannerBg: Color,
    onPlayOrPause: () -> Unit,
    onStop: () -> Unit,
    onPrevAyah: () -> Unit,
    onNextAyah: () -> Unit,
    onSelectAyah: (MushafAyahEntity) -> Unit,
    onToggleHifzBound: (MushafAyahEntity) -> Unit,
    onClearHifzRange: () -> Unit,
    onCycleRepeat: () -> Unit,
    onCycleSpeed: () -> Unit,
    onCycleStudentPause: () -> Unit,
    onToggleLoopPage: () -> Unit,
    onToggleAutoFlip: () -> Unit,
    onOpenReciterSheet: () -> Unit,
    onOpenTafsir: (MushafAyahEntity) -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    isSidePanel: Boolean = false,
    modifier: Modifier = Modifier
) {
    val activeAyah = muallimState.activeAyah
    val activeReciterName = reciters.firstOrNull { it.id == selectedReciterId }?.nameAr ?: "الحصري"
    val repeatLabel = when (muallimState.repeatPerAyah) {
        0 -> "تكرار ∞"
        1 -> "تكرار ١×"
        else -> "تكرار ${muallimToArabicDigits(muallimState.repeatPerAyah)}×"
    }
    val hasRange = muallimState.rangeStartGlobalId != null
    val chipSurface = if (isNightPaper) Color(0xFF132D24) else Color(0xFFF3F7F5)
    val ayahStripBg = if (isNightPaper) Color(0xFF0D211A) else Color(0xFFFAFCFB)
    val deckShape = if (isSidePanel) {
        RoundedCornerShape(20.dp)
    } else {
        RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    }

    Surface(
        color = surfaceChrome,
        shadowElevation = 3.dp,
        shape = deckShape,
        modifier = modifier
            .then(if (isSidePanel) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
            .border(
                0.9.dp,
                Brush.horizontalGradient(
                    listOf(frameGold.copy(alpha = 0.5f), frameAccent.copy(alpha = 0.4f), frameGold.copy(alpha = 0.5f))
                ),
                deckShape
            )
            .testTag("muallim_control_deck")
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxWidth()
                .then(if (isSidePanel) Modifier.fillMaxHeight() else Modifier)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = if (isSidePanel) {
                    Modifier.weight(1f).verticalScroll(rememberScrollState())
                } else {
                    Modifier.fillMaxWidth()
                },
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            // Header row: active reciter selector + page switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bannerBg,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(min = 48.dp)
                        .border(0.8.dp, frameAccent.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenReciterSheet)
                        .testTag("muallim_reciter_chip")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = frameAccent, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            activeReciterName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = inkColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = frameGold, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                    IconButton(onClick = onPrevPage, enabled = pageNumber > 1, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "الصفحة السابقة", tint = frameAccent)
                    }
                    Text(
                        "ص ${muallimToArabicDigits(pageNumber)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = inkColor
                    )
                    IconButton(onClick = onNextPage, enabled = pageNumber < 604, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "الصفحة التالية", tint = frameAccent)
                    }
                }
            }

            // Live Word-by-Word & Letter-by-Letter Synchronized Arabic Text Bar + Instant Tafsir
            AnimatedVisibility(
                visible = activeAyah != null || muallimState.errorMessage != null,
                enter = sanctuaryEnterTransition(),
                exit = sanctuaryExitTransition()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ayahStripBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, frameAccent.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        if (muallimState.errorMessage != null) {
                            Text(
                                muallimState.errorMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else if (activeAyah != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    buildString {
                                        append("سورة ${activeAyah.surahName} • آية ${muallimToArabicDigits(activeAyah.ayahNumber)}")
                                        if (muallimState.repeatPerAyah != 1) {
                                            val rem = if (muallimState.repeatPerAyah == 0) "∞" else muallimToArabicDigits(muallimState.remainingRepeats)
                                            append(" • متبقي $rem")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = frameAccent
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (muallimState.isWaitingStudentRepeat) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = frameAccent.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                "ردّد الآن (${muallimToArabicDigits(muallimState.studentPauseCountdownSec)}ث)",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = frameAccent,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = frameGold.copy(alpha = 0.14f),
                                        modifier = Modifier
                                            .clickable { onOpenTafsir(activeAyah) }
                                            .testTag("muallim_tafsir_btn")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = frameGold, modifier = Modifier.size(13.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("التفسير", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = frameGold)
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))

                            val displayWords = if (activeWordBoxes.isNotEmpty()) {
                                activeWordBoxes.map { it.textUthmani }
                            } else {
                                activeAyah.text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                            }
                            val curWordIdx = muallimState.activeWordIndex.coerceIn(0, (displayWords.size - 1).coerceAtLeast(0))
                            val charProg = muallimState.activeWordCharProgress.coerceIn(0f, 1f)

                            val annotatedAyah = buildAnnotatedString {
                                displayWords.forEachIndexed { idx, w ->
                                    when {
                                        idx < curWordIdx -> {
                                            withStyle(SpanStyle(color = frameAccent, fontWeight = FontWeight.Bold)) {
                                                append(w)
                                            }
                                        }
                                        idx == curWordIdx && muallimState.isPlaying -> {
                                            val splitIdx = (w.length * charProg).roundToInt().coerceIn(0, w.length)
                                            val recitedPart = w.substring(0, splitIdx)
                                            val pendingPart = w.substring(splitIdx)
                                            if (recitedPart.isNotEmpty()) {
                                                withStyle(
                                                    SpanStyle(
                                                        color = frameAccent,
                                                        background = frameGold.copy(alpha = 0.28f),
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                ) {
                                                    append(recitedPart)
                                                }
                                            }
                                            if (pendingPart.isNotEmpty()) {
                                                withStyle(
                                                    SpanStyle(
                                                        color = inkColor,
                                                        background = frameGold.copy(alpha = 0.12f),
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                ) {
                                                    append(pendingPart)
                                                }
                                            }
                                        }
                                        else -> {
                                            withStyle(SpanStyle(color = inkColor.copy(alpha = 0.78f))) {
                                                append(w)
                                            }
                                        }
                                    }
                                    if (idx < displayWords.lastIndex) append(" ")
                                }
                                append(" ﴿${muallimToArabicDigits(activeAyah.ayahNumber)}﴾")
                            }

                            Text(
                                text = annotatedAyah,
                                fontFamily = AmiriFont,
                                fontSize = 19.sp,
                                lineHeight = 32.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { muallimState.ayahPlaybackFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = frameAccent,
                                trackColor = frameGold.copy(alpha = 0.18f)
                            )
                        }
                    }
                }
            }

            // Ayah Quick-Jump Chips on Current Page
            if (pageAyahs.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        if (hasRange) "نطاق:" else "الآيات:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = frameAccent
                    )
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(pageAyahs, key = { it.globalAyahId }) { ayah ->
                            val isActive = activeAyah?.globalAyahId == ayah.globalAyahId
                            val inRange = muallimState.rangeStartGlobalId != null && (
                                ayah.globalAyahId == muallimState.rangeStartGlobalId ||
                                    (muallimState.rangeEndGlobalId != null &&
                                        ayah.globalAyahId in muallimState.rangeStartGlobalId..muallimState.rangeEndGlobalId)
                                )
                            val chipColorMs = sanctuaryMotionMillis(180)
                            val chipBg by animateColorAsState(
                                targetValue = when {
                                    isActive -> frameAccent
                                    inRange -> frameGold.copy(alpha = 0.25f)
                                    else -> chipSurface
                                },
                                animationSpec = tween(chipColorMs),
                                label = "ayahChipBg"
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = chipBg,
                                modifier = Modifier
                                    .border(
                                        0.8.dp,
                                        if (isActive) frameAccent else if (inRange) frameGold else frameAccent.copy(alpha = 0.2f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .combinedClickable(
                                        onClick = { onSelectAyah(ayah) },
                                        onLongClick = { onToggleHifzBound(ayah) }
                                    )
                                    .testTag("muallim_ayah_chip_${ayah.ayahNumber}")
                            ) {
                                Text(
                                    muallimToArabicDigits(ayah.ayahNumber),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isActive) Color.White else inkColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    if (hasRange) {
                        IconButton(onClick = onClearHifzRange, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "إلغاء نطاق الحفظ", tint = frameGold, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Teacher Tools Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MuallimOptionPill(
                    label = repeatLabel,
                    icon = Icons.Default.Repeat,
                    active = muallimState.repeatPerAyah != 1,
                    frameGold = frameGold,
                    frameAccent = frameAccent,
                    chipSurface = chipSurface,
                    inkColor = inkColor,
                    onClick = onCycleRepeat,
                    testTag = "muallim_repeat_btn"
                )
                MuallimOptionPill(
                    label = "${muallimState.playbackSpeed}×",
                    icon = Icons.Default.Speed,
                    active = muallimState.playbackSpeed != 1.0f,
                    frameGold = frameGold,
                    frameAccent = frameAccent,
                    chipSurface = chipSurface,
                    inkColor = inkColor,
                    onClick = onCycleSpeed,
                    testTag = "muallim_speed_btn"
                )
                MuallimOptionPill(
                    label = if (muallimState.pauseBetweenAyahsSec == 0) "ترديد: ٠ث" else "ترديد: ${muallimToArabicDigits(muallimState.pauseBetweenAyahsSec)}ث",
                    icon = Icons.Default.HourglassBottom,
                    active = muallimState.pauseBetweenAyahsSec > 0,
                    frameGold = frameGold,
                    frameAccent = frameAccent,
                    chipSurface = chipSurface,
                    inkColor = inkColor,
                    onClick = onCycleStudentPause,
                    testTag = "muallim_pause_btn"
                )
                MuallimOptionPill(
                    label = "تكرار الصفحة",
                    icon = Icons.Default.Loop,
                    active = muallimState.loopPage,
                    frameGold = frameGold,
                    frameAccent = frameAccent,
                    chipSurface = chipSurface,
                    inkColor = inkColor,
                    onClick = onToggleLoopPage,
                    testTag = "muallim_loop_page_btn"
                )
                MuallimOptionPill(
                    label = if (muallimState.autoFlipPages) "تقليب تلقائي ✓" else "تقليب يدوي",
                    icon = Icons.Default.AutoStories,
                    active = muallimState.autoFlipPages,
                    frameGold = frameGold,
                    frameAccent = frameAccent,
                    chipSurface = chipSurface,
                    inkColor = inkColor,
                    onClick = onToggleAutoFlip,
                    testTag = "muallim_auto_flip_btn"
                )
            }
            }

            // Sleek Balanced Transport Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "المس أي آية • مطوّلاً لتحديد الحفظ",
                    style = MaterialTheme.typography.labelSmall,
                    color = inkColor.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = chipSurface,
                        modifier = Modifier
                            .size(48.dp)
                            .border(0.8.dp, frameAccent.copy(alpha = 0.25f), CircleShape)
                            .clickable(enabled = activeAyah != null, onClick = onPrevAyah)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.SkipPrevious,
                                contentDescription = "الآية السابقة",
                                tint = if (activeAyah != null) frameAccent else inkColor.copy(alpha = 0.3f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(frameAccent, frameGold)))
                            .clickable(onClick = onPlayOrPause)
                            .testTag("muallim_play_pause_btn")
                    ) {
                        if (muallimState.isBuffering && muallimState.isPlaying) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.2.dp)
                        } else {
                            Icon(
                                if (muallimState.isPlaying && !muallimState.isPaused) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (muallimState.isPlaying && !muallimState.isPaused) "إيقاف مؤقت" else "بدء التلاوة المعلمة",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = chipSurface,
                        modifier = Modifier
                            .size(48.dp)
                            .border(0.8.dp, frameAccent.copy(alpha = 0.25f), CircleShape)
                            .clickable(enabled = activeAyah != null, onClick = onNextAyah)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.SkipNext,
                                contentDescription = "الآية التالية",
                                tint = if (activeAyah != null) frameAccent else inkColor.copy(alpha = 0.3f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    if (muallimState.isPlaying) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(onClick = onStop)
                                .testTag("muallim_stop_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Stop, contentDescription = "إيقاف التلاوة", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MuallimOptionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    frameGold: Color,
    frameAccent: Color,
    chipSurface: Color,
    inkColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) frameAccent.copy(alpha = 0.16f) else chipSurface,
        modifier = Modifier
            .border(
                0.8.dp,
                if (active) frameAccent.copy(alpha = 0.7f) else inkColor.copy(alpha = 0.14f),
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (active) frameAccent else inkColor.copy(alpha = 0.65f),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) frameAccent else inkColor
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuallimReciterPickerSheet(
    reciters: List<ReciterOption>,
    selectedReciterId: String,
    onSelectReciter: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                "قارئ المصحف المعلم",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                "اختر الشيخ المعلم للتلاوة المظللة كلمةً بكلمة",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            reciters.forEach { reciter ->
                val selected = reciter.id == selectedReciterId
                ListItem(
                    headlineContent = {
                        Text(
                            reciter.nameAr,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    trailingContent = {
                        if (selected) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "مختار", tint = MaterialTheme.colorScheme.primary)
                        }
                    },
                    modifier = Modifier.clickable {
                        onSelectReciter(reciter.id)
                        onDismiss()
                    }
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuallimAyahTafsirSheet(
    ayah: MushafAyahEntity,
    tafsirText: String?,
    isLoading: Boolean,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "التفسير الميسّر • سورة ${ayah.surahName}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "الآية ${muallimToArabicDigits(ayah.ayahNumber)} • صفحة ${muallimToArabicDigits(ayah.pageNumber)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق")
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "${ayah.text} ﴿${muallimToArabicDigits(ayah.ayahNumber)}﴾",
                    fontFamily = AmiriFont,
                    fontSize = 21.sp,
                    lineHeight = 36.sp,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.padding(14.dp)
                )
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                Text(
                    tafsirText.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge,
                    lineHeight = 28.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

private fun muallimToArabicDigits(number: Int): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
        if (ch in '0'..'9') arabicDigits[ch - '0'] else ch
    }.joinToString("")
}
