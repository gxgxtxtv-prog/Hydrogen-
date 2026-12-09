package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.BookContentStatus
import com.example.domain.IslamicBook
import com.example.domain.LibraryCategory
import com.example.ui.components.SanctuaryAsyncDrawableImage
import com.example.ui.components.islamicGeometricWatermark
import com.example.ui.theme.AmiriFont

data class LibraryCategoryPalette(
    val coverTop: Color,
    val coverBottom: Color,
    val spineDark: Color,
    val goldAccent: Color,
    val badgeTint: Color
)

fun categoryPaletteFor(category: LibraryCategory, spineStyleIndex: Int = 0): LibraryCategoryPalette {
    val shift = (spineStyleIndex % 3) * 0.04f
    return when (category) {
        LibraryCategory.TAFSIR -> LibraryCategoryPalette(
            coverTop = Color(0xFF0E4D40).copy(alpha = 1f - shift),
            coverBottom = Color(0xFF06261F),
            spineDark = Color(0xFF041914),
            goldAccent = Color(0xFFEAC87C),
            badgeTint = Color(0xFF22A07E)
        )
        LibraryCategory.HADITH -> LibraryCategoryPalette(
            coverTop = Color(0xFF1A4158),
            coverBottom = Color(0xFF0C202D),
            spineDark = Color(0xFF07141C),
            goldAccent = Color(0xFFEAC87C),
            badgeTint = Color(0xFF3A7CA5)
        )
        LibraryCategory.FIQH -> LibraryCategoryPalette(
            coverTop = Color(0xFF4D3719),
            coverBottom = Color(0xFF261A0A),
            spineDark = Color(0xFF170F05),
            goldAccent = Color(0xFFF3D58D),
            badgeTint = Color(0xFFC29044)
        )
        LibraryCategory.SEERAH_HISTORY -> LibraryCategoryPalette(
            coverTop = Color(0xFF471F28),
            coverBottom = Color(0xFF220C11),
            spineDark = Color(0xFF140609),
            goldAccent = Color(0xFFEAC87C),
            badgeTint = Color(0xFFB35D6E)
        )
        LibraryCategory.TAZKIYAH_AQEEDAH -> LibraryCategoryPalette(
            coverTop = Color(0xFF1B4548),
            coverBottom = Color(0xFF0B2123),
            spineDark = Color(0xFF061517),
            goldAccent = Color(0xFFEBD299),
            badgeTint = Color(0xFF398388)
        )
    }
}

/**
 * Bespoke Editorial Book Cover renderer:
 * - Renders custom illuminated manuscript art for featured works (`قصص الأنبياء`)
 * - Renders category-coded classic bound folios for every other volume in the collection
 */
@Composable
fun LibraryBookCover(
    book: IslamicBook,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    isDownloaded: Boolean = false,
    compactTitleLines: Int = 3
) {
    val palette = categoryPaletteFor(book.category, book.spineStyleIndex)
    val coverShape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = 6.dp, bottomEnd = 6.dp)
    val isQisasAnbiya = book.id == "book_qisas_anbiya_ibn_kathir"

    Surface(
        shape = coverShape,
        shadowElevation = 1.dp,
        modifier = modifier
            .width(width)
            .height(height)
            .clip(coverShape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!isQisasAnbiya) {
                        Modifier
                            .background(Brush.verticalGradient(listOf(palette.coverTop, palette.coverBottom)))
                            .islamicGeometricWatermark(accentColor = palette.goldAccent, lineAlpha = 0.14f)
                    } else Modifier
                )
        ) {
            if (isQisasAnbiya) {
                SanctuaryAsyncDrawableImage(
                    resId = R.drawable.img_cover_qisas_anbiya_1796415409835,
                    contentDescription = book.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x66061A14),
                                    Color(0x99061A14),
                                    Color(0xCC04120D)
                                )
                            )
                        )
                )
            }

            // Right RTL book spine edge
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width((width.value * 0.085f).coerceIn(7f, 14f).dp)
                    .fillMaxHeight()
                    .background(palette.spineDark.copy(alpha = 0.72f))
            )

            // Fine manuscript inner border frame
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 7.dp, bottom = 7.dp, start = 7.dp, end = 14.dp)
                    .border(
                        width = 0.75.dp,
                        color = palette.goldAccent.copy(alpha = if (isQisasAnbiya) 0.58f else 0.42f),
                        shape = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 3.dp, bottomEnd = 3.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = palette.goldAccent.copy(alpha = 0.22f)
                        ) {
                            Text(
                                book.category.badgeTitle,
                                fontSize = if (width >= 130.dp) 9.5.sp else 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.goldAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1
                            )
                        }
                        if (isDownloaded) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "محفوظ",
                                tint = Color(0xFF4CDDB2),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    // Typographic centerpiece plaque
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            book.title,
                            fontFamily = AmiriFont,
                            fontSize = when {
                                width >= 150.dp -> 17.sp
                                width >= 120.dp -> 14.sp
                                else -> 12.sp
                            },
                            fontWeight = FontWeight.Bold,
                            lineHeight = when {
                                width >= 150.dp -> 23.sp
                                width >= 120.dp -> 19.sp
                                else -> 16.sp
                            },
                            color = Color(0xFFFCF8EE),
                            maxLines = compactTitleLines,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height(0.8.dp)
                                .background(palette.goldAccent.copy(alpha = 0.55f))
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            book.author,
                            fontSize = if (width >= 130.dp) 10.sp else 8.5.sp,
                            color = palette.goldAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/**
 * Transparent content availability indicator badge (`FULL_TEXT_AVAILABLE`, `PARTIAL_CONTENT`,
 * `EXTERNAL_REFERENCE`, `NOT_AVAILABLE`). Never misleads about text availability.
 */
@Composable
fun BookContentStatusBadge(
    status: BookContentStatus,
    isCachedOffline: Boolean = false,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon, label) = when {
        isCachedOffline && status == BookContentStatus.PARTIAL_CONTENT -> QuadrupleStatus(
            Color(0xFF0E6B4F).copy(alpha = 0.14f),
            Color(0xFF0E6B4F),
            Icons.Default.CheckCircle,
            "أجزاء محفوظة محلياً + فهرس"
        )
        status == BookContentStatus.FULL_TEXT_AVAILABLE -> QuadrupleStatus(
            Color(0xFF0E6B4F).copy(alpha = 0.14f),
            Color(0xFF0E6B4F),
            Icons.Default.Description,
            status.shortBadge
        )
        status == BookContentStatus.PARTIAL_CONTENT -> QuadrupleStatus(
            Color(0xFFB57C16).copy(alpha = 0.15f),
            Color(0xFF94610A),
            Icons.Default.CloudDownload,
            status.shortBadge
        )
        status == BookContentStatus.EXTERNAL_REFERENCE -> QuadrupleStatus(
            Color(0xFF285B7B).copy(alpha = 0.14f),
            Color(0xFF285B7B),
            Icons.Default.CloudDownload,
            status.shortBadge
        )
        else -> QuadrupleStatus(
            Color(0xFF6B7280).copy(alpha = 0.15f),
            Color(0xFF4B5563),
            Icons.Default.Schedule,
            status.shortBadge
        )
    }

    Surface(
        shape = CircleShape,
        color = bg,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(12.dp)
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

private data class QuadrupleStatus(
    val bg: Color,
    val fg: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String
)
