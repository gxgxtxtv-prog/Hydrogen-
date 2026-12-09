package com.example.ui.kids

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.example.ui.components.rememberReducedMotionEnabled
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.KidsAgeGroup
import com.example.domain.KidsArtworkBacking
import com.example.domain.KidsReadingProgressRecord
import com.example.domain.KidsStoryBook
import com.example.domain.StoryCompletionStatus
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.CairoFont

/**
 * Physical upright 3D cloth-bound hardcover Arabic storybook resting cleanly on a timber shelf.
 * Renders RTL-authentic geometry: hinged bound spine crease along Start (Right in RTL) and
 * stacked cream paper fore-edges along End (Left in RTL), subtle gold foil double-rule border,
 * story cover plate, ribbon progress marker, and standing shelf contact shadow.
 */
@Composable
fun PhysicalStoryBook3D(
    book: KidsStoryBook,
    isFavorite: Boolean,
    progress: KidsReadingProgressRecord?,
    onOpenBook: () -> Unit,
    onToggleFavorite: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    compactShelfMode: Boolean = false,
    isDark: Boolean = isSystemInDarkTheme() || MaterialTheme.colorScheme.background.red < 0.2f
) {
    val accent = KidsStoryPalette.categoryAccent(book.category)
    val spineDark = KidsStoryPalette.spineBindingColor(book.category)
    val dark = isDark

    val clothTone = remember(book.category, dark) {
        if (dark) spineDark else accent.copy(alpha = 0.94f)
    }
    val coverVignetteBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.Black.copy(alpha = 0.06f),
                Color.Transparent,
                Color.Black.copy(alpha = 0.28f)
            )
        )
    }
    val foreEdgeThickness = if (compactShelfMode) 7.dp else 10.dp
    val thumbW = if (compactShelfMode) 220 else 280
    val thumbH = if (compactShelfMode) 280 else 360

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.69f)
                .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 10.dp, bottomEnd = 10.dp))
                .clickable(onClick = onOpenBook)
                .testTag("kids_book_card_${book.id}")
        ) {
            // 1. Underlying stacked cream paper block (fore-edge at End = Left in RTL)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 2.5.dp)
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val paperBlockBrush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFFE7DEC9), Color(0xFFFDF8EB), Color(0xFFDBD0B8))
                        )
                        onDrawBehind {
                            drawRoundRect(
                                brush = paperBlockBrush,
                                topLeft = Offset.Zero,
                                size = Size(w, h),
                                cornerRadius = CornerRadius(14f, 14f)
                            )
                            // Delicate crisp page trim horizontal rulings
                            val lineCount = 8
                            val step = h / (lineCount + 1)
                            for (i in 1..lineCount) {
                                val y = i * step
                                drawLine(
                                    color = Color(0xFFCBBBA0).copy(alpha = 0.48f),
                                    start = Offset(0f, y),
                                    end = Offset(w, y),
                                    strokeWidth = 1f
                                )
                            }
                        }
                    }
            )

            // 2. Hardcover Front Board shifted away from foreEdgeThickness (lightweight border without heavy hardware shadow layers)
            Surface(
                shape = RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 9.dp, bottomEnd = 9.dp),
                color = clothTone,
                border = BorderStroke(0.8.dp, Color.Black.copy(alpha = 0.16f)),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = foreEdgeThickness)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Decorative gold foil double-rule border & spine binding groove
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val w = size.width
                                val h = size.height
                                val spineWidth = (w * 0.085f).coerceIn(8f, 16f)
                                val spineBrush = Brush.horizontalGradient(
                                    colors = listOf(
                                        spineDark.copy(alpha = 0.95f),
                                        Color.Black.copy(alpha = 0.24f),
                                        Color.White.copy(alpha = 0.14f),
                                        Color.Transparent
                                    ),
                                    startX = w,
                                    endX = w - spineWidth * 1.4f
                                )
                                val goldStroke = Color(0xFFF5D88B).copy(alpha = 0.72f)
                                onDrawBehind {
                                    // Spine groove gradient (on Right edge in RTL, mirrored gracefully)
                                    drawRect(brush = spineBrush)
                                    // Gold foil inner frame inside cover
                                    val pad = w * 0.055f
                                    drawRoundRect(
                                        color = goldStroke,
                                        topLeft = Offset(pad, pad),
                                        size = Size(w - pad * 2.1f, h - pad * 2f),
                                        cornerRadius = CornerRadius(12f, 12f),
                                        style = Stroke(width = 2f)
                                    )
                                }
                            }
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = 11.dp,
                                end = 9.dp,
                                top = 9.dp,
                                bottom = 9.dp
                            ),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top miniature folio plate + rank/favorite badge row
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.56f)
                                .clip(RoundedCornerShape(8.dp))
                        ) {
                            KidsArtworkView(
                                asset = book.coverIllustration,
                                shape = RoundedCornerShape(8.dp),
                                targetWidthPx = thumbW,
                                targetHeightPx = thumbH,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Soft vignette inside framed cover window
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(coverVignetteBrush)
                            )

                            if (book.prophetRankNumber != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF23180E).copy(alpha = 0.80f),
                                    border = BorderStroke(1.dp, Color(0xFFF5D88B).copy(alpha = 0.75f)),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(5.dp)
                                ) {
                                    Text(
                                        "${book.prophetRankNumber}",
                                        color = Color(0xFFFFEAB5),
                                        fontFamily = CairoFont,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        // Lower Cover Band with Printed Title & Status Strip
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.44f)
                                .padding(top = 6.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = book.titleAr,
                                fontFamily = AmiriFont,
                                fontSize = if (compactShelfMode) 14.sp else 16.sp,
                                lineHeight = if (compactShelfMode) 18.sp else 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFFAF0),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (!compactShelfMode) {
                                Text(
                                    text = book.subtitleAr,
                                    fontFamily = CairoFont,
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                    color = Color(0xFFFFF2D6).copy(alpha = 0.88f),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color.Black.copy(alpha = 0.28f)
                                ) {
                                    Text(
                                        text = when {
                                            progress?.activityCompleted == true -> "تم بحمد الله"
                                            progress != null -> "ص ${progress.pageIndex + 1}"
                                            book.status == StoryCompletionStatus.COMPLETE -> "٣ أعمار"
                                            else -> "ملخص"
                                        },
                                        fontFamily = CairoFont,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFFECC2),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }

                                if (onToggleFavorite != null) {
                                    IconButton(
                                        onClick = onToggleFavorite,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .testTag("kids_fav_btn_${book.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = "إضافة للمفضلة",
                                            tint = if (isFavorite) Color(0xFFFFD166) else Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Gold Silk Bookmark Ribbon peeking from top when book is opened/in progress
                    if (progress != null) {
                        Spacer(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 10.dp)
                                .width(10.dp)
                                .height(22.dp)
                                .drawWithCache {
                                    val rw = size.width
                                    val rh = size.height
                                    val ribbon = Path().apply {
                                        moveTo(0f, 0f)
                                        lineTo(rw, 0f)
                                        lineTo(rw, rh)
                                        lineTo(rw * 0.5f, rh * 0.76f)
                                        lineTo(0f, rh)
                                        close()
                                    }
                                    onDrawBehind {
                                        drawPath(ribbon, color = Color(0xFFE7B039))
                                    }
                                }
                        )
                    }
                }
            }
        }

        // Standing contact shadow directly on wooden plank surface
        Spacer(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .height(6.dp)
                .drawWithCache {
                    val shadowBrush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.36f),
                            Color.Black.copy(alpha = 0.42f),
                            Color.Transparent
                        )
                    )
                    onDrawBehind {
                        drawOval(
                            brush = shadowBrush,
                            topLeft = Offset(0f, 0f),
                            size = Size(size.width, size.height)
                        )
                    }
                }
        )
    }
}

/**
 * Warm cedar/walnut wood bookshelf plank with top edge perspective bevel, natural wood grain stripes,
 * soft front edge lip, and realistic wall shadow underneath.
 */
@Composable
fun WarmTimberShelfPlank(
    modifier: Modifier = Modifier,
    plankHeight: Dp = 24.dp,
    isDark: Boolean = isSystemInDarkTheme() || MaterialTheme.colorScheme.background.red < 0.2f
) {
    val dark = isDark
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(plankHeight)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val topSurfaceH = h * 0.30f
                val frontEdgeH = h * 0.42f

                val topWood = if (dark) Color(0xFF5D3A21) else Color(0xFFB57C4C)
                val topWoodHighlight = if (dark) Color(0xFF6E472A) else Color(0xFFCA9463)
                val frontWoodLight = if (dark) Color(0xFF422716) else Color(0xFF88532E)
                val frontWoodDark = if (dark) Color(0xFF28160C) else Color(0xFF5D351A)

                val topBrush = Brush.verticalGradient(
                    colors = listOf(topWood, topWoodHighlight),
                    startY = 0f,
                    endY = topSurfaceH
                )
                val frontBrush = Brush.verticalGradient(
                    colors = listOf(frontWoodLight, frontWoodDark),
                    startY = topSurfaceH,
                    endY = topSurfaceH + frontEdgeH
                )
                val wallShadowBrush = Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.34f), Color.Transparent),
                    startY = topSurfaceH + frontEdgeH,
                    endY = h
                )

                onDrawBehind {
                    // Upper horizontal shelf ledge
                    drawRect(brush = topBrush, topLeft = Offset.Zero, size = Size(w, topSurfaceH))
                    // Subtle warm specular rim between shelf ledge & front thickness
                    drawLine(
                        color = Color(0xFFFFDFB8).copy(alpha = if (dark) 0.14f else 0.32f),
                        start = Offset(0f, topSurfaceH),
                        end = Offset(w, topSurfaceH),
                        strokeWidth = 1.5f
                    )
                    // Vertical plank thickness face
                    drawRect(brush = frontBrush, topLeft = Offset(0f, topSurfaceH), size = Size(w, frontEdgeH))
                    // Subtle wood grain streaks along front face
                    drawLine(
                        color = Color.Black.copy(alpha = 0.15f),
                        start = Offset(w * 0.08f, topSurfaceH + frontEdgeH * 0.38f),
                        end = Offset(w * 0.65f, topSurfaceH + frontEdgeH * 0.38f),
                        strokeWidth = 1.2f
                    )
                    drawLine(
                        color = Color.Black.copy(alpha = 0.12f),
                        start = Offset(w * 0.35f, topSurfaceH + frontEdgeH * 0.70f),
                        end = Offset(w * 0.92f, topSurfaceH + frontEdgeH * 0.70f),
                        strokeWidth = 1.2f
                    )
                    // Cast wall shadow beneath shelf plank
                    drawRect(
                        brush = wallShadowBrush,
                        topLeft = Offset(0f, topSurfaceH + frontEdgeH),
                        size = Size(w, h - (topSurfaceH + frontEdgeH))
                    )
                }
            }
    )
}

/**
 * Full Cover-Inspection Stage when a book is picked up from the shelf: displays the tactile
 * 3D cloth-bound hardcover upright, honest artwork coverage status, verified sources,
 * 3-age difficulty selector, and triggers the hinged cover-opening ritual on launch.
 */
@Composable
fun KidsBookInspectionDialog(
    book: KidsStoryBook,
    preferredAge: KidsAgeGroup,
    savedProgress: KidsReadingProgressRecord?,
    onStartReading: (KidsAgeGroup) -> Unit,
    onDismiss: () -> Unit
) {
    var chosenAge by remember(book.id, preferredAge) { mutableStateOf(preferredAge) }
    val (resolvedAge, _) = book.resolveContent(chosenAge)
    val accent = KidsStoryPalette.categoryAccent(book.category)
    val hasRasterArt = book.coverIllustration.drawableResId != null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, KidsStoryPalette.WarmCreamBorder.copy(alpha = 0.6f)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                    // Close Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = KidsStoryPalette.categoryContainer(book.category)
                        ) {
                            Text(
                                book.category.arabicTitle,
                                fontFamily = CairoFont,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق المعاينة")
                        }
                    }

                    // 3D Physical Hardcover Showcase + Book Details
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.width(122.dp)) {
                            PhysicalStoryBook3D(
                                book = book,
                                isFavorite = false,
                                progress = savedProgress,
                                onOpenBook = { onStartReading(chosenAge) },
                                onToggleFavorite = null,
                                compactShelfMode = true
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                book.titleAr,
                                fontFamily = AmiriFont,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                book.subtitleAr,
                                fontFamily = CairoFont,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = KidsStoryPalette.SageEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    book.authorOrSource,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KidsStoryPalette.SageEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (hasRasterArt) {
                                    KidsStoryPalette.SageEmerald.copy(alpha = 0.14f)
                                } else {
                                    KidsStoryPalette.InkGoldRule.copy(alpha = 0.15f)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (hasRasterArt) KidsStoryPalette.SageEmerald else KidsStoryPalette.InkGoldRule,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        if (hasRasterArt) {
                                            KidsArtworkBacking.BESPOKE_GENERATED_RASTER.labelAr
                                        } else {
                                            KidsArtworkBacking.PROCEDURAL_STORY_SCENE.labelAr
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        book.descriptionAr,
                        fontFamily = AmiriFont,
                        style = MaterialTheme.typography.bodyLarge,
                        lineHeight = 28.sp
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = KidsStoryPalette.categoryContainer(book.category),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Lightbulb, contentDescription = null, tint = accent)
                            Text(
                                "العبرة التربوية: ${book.keyMoralAr}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (book.status != StoryCompletionStatus.COMPLETE && !book.statusNoteAr.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = KidsStoryPalette.HoneyAmber.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                book.statusNoteAr,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Text(
                        "اختر مستوى عمر الطفل للفتح:",
                        fontFamily = CairoFont,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        KidsAgeGroup.entries.forEach { age ->
                            val available = book.ageContents.containsKey(age)
                            val selected = chosenAge == age
                            FilterChip(
                                selected = selected,
                                onClick = { chosenAge = age },
                                label = { Text(if (available) age.labelAr else "${age.badgeAr}*") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    }

                    // Pinned bottom opening action bar so Start Reading is always reachable on compact phones
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Button(
                            onClick = { onStartReading(chosenAge) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("kids_detail_start_reading_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (savedProgress != null) "افتح الكتاب وواصل (${resolvedAge.labelAr})"
                                else "افتح الكتاب واقرأ (${resolvedAge.labelAr})",
                                fontFamily = CairoFont,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("العودة إلى الرف")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Brief hinged 3D Arabic hardcover opening animation (swings right-bound board open along its
 * RTL right spine edge while unveiling crisp cream paper endpaper underneath) before entering reader.
 */
@Composable
fun BookCoverOpeningRitual(
    book: KidsStoryBook,
    onAnimationFinished: () -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val openProgress = remember(book.id) { androidx.compose.animation.core.Animatable(if (reducedMotion) 1f else 0f) }
    val dark = isSystemInDarkTheme() || MaterialTheme.colorScheme.background.red < 0.2f

    androidx.compose.runtime.LaunchedEffect(book.id, reducedMotion) {
        if (reducedMotion) {
            openProgress.snapTo(1f)
            onAnimationFinished()
            return@LaunchedEffect
        }
        openProgress.animateTo(
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.tween(
                durationMillis = 220,
                easing = androidx.compose.animation.core.FastOutSlowInEasing
            )
        )
        onAnimationFinished()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
            .testTag("kids_book_opening_stage")
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .fillMaxWidth(0.76f)
                .aspectRatio(0.70f)
                .graphicsLayer {
                    val scale = 0.88f + 0.14f * openProgress.value
                    scaleX = scale
                    scaleY = scale
                }
        ) {
            // Exposed interior first page underneath cover
            Surface(
                shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 12.dp, bottomEnd = 12.dp),
                color = if (dark) KidsStoryPalette.NightPaper else KidsStoryPalette.CreamPaper,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, if (dark) KidsStoryPalette.NightPaperBorder else KidsStoryPalette.WarmCreamBorder),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "بسم الله الرحمن الرحيم",
                            fontFamily = AmiriFont,
                            style = MaterialTheme.typography.titleMedium,
                            color = KidsStoryPalette.InkGoldRule
                        )
                        Text(
                            book.titleAr,
                            fontFamily = AmiriFont,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = if (dark) Color(0xFFF3ECE0) else Color(0xFF2B2118)
                        )
                    }
                }
            }

            // Swinging 3D hardcover front face anchored to RTL right spine — zero recompositions per frame
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val coverAngle = 112f * openProgress.value
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0.5f)
                        rotationY = coverAngle
                        cameraDistance = 16f * density
                        alpha = if (coverAngle < 90f) 1f else 0f
                    }
            ) {
                PhysicalStoryBook3D(
                    book = book,
                    isFavorite = false,
                    progress = null,
                    onOpenBook = {},
                    onToggleFavorite = null,
                    compactShelfMode = false
                )
            }

            // Reverse inner endpaper face swinging open past 90 degrees cleanly in GPU graphicsLayer
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = KidsStoryPalette.spineBindingColor(book.category),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val coverAngle = 112f * openProgress.value
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0.5f)
                        rotationY = coverAngle
                        cameraDistance = 16f * density
                        alpha = if (coverAngle >= 90f) (1f - (coverAngle - 90f) / 26f).coerceIn(0f, 1f) else 0f
                    }
            ) {}
        }
    }
}

