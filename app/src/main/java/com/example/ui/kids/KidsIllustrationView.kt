package com.example.ui.kids

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.KidsIllustrationAsset
import com.example.domain.KidsSceneBeat
import com.example.domain.KidsSceneMotif
import com.example.domain.KidsStoryCategory
import com.example.ui.components.SanctuaryAsyncDrawableImage
import com.example.ui.theme.CairoFont
import kotlin.math.abs

object KidsStoryPalette {
    val HoneyAmber = Color(0xFFD98B1E)
    val HoneyContainerLight = Color(0xFFFFF1D6)
    val HoneyContainerDark = Color(0xFF312510)

    val SkyLapis = Color(0xFF287394)
    val SkyContainerLight = Color(0xFFE2F4FA)
    val SkyContainerDark = Color(0xFF122B35)

    val SageEmerald = Color(0xFF1E7E5B)
    val SageContainerLight = Color(0xFFE2F5EC)
    val SageContainerDark = Color(0xFF102E23)

    val CoralBerry = Color(0xFFC9553E)
    val CoralContainerLight = Color(0xFFFFECE6)
    val CoralContainerDark = Color(0xFF331A14)

    val IndigoTwilight = Color(0xFF4A5894)
    val IndigoContainerLight = Color(0xFFEBEEFA)
    val IndigoContainerDark = Color(0xFF1A1F36)

    // Physical book & warm timber shelf tones
    val TimberHallLight = Color(0xFFF3ECE0)
    val TimberHallDark = Color(0xFF151210)
    val TimberHallAmoled = Color(0xFF0A0908)

    val ShelfCedarTop = Color(0xFF9C6940)
    val ShelfCedarFace = Color(0xFF774A28)
    val ShelfCedarEdgeDark = Color(0xFF4E2F18)
    val ShelfBackWallShadow = Color(0xFF2D1B0F)

    val CreamPaper = Color(0xFFFFFBF2)
    val CreamPaperEdge = Color(0xFFF4EAD2)
    val WarmCreamBorder = Color(0xFFE5D5B5)
    val NightPaper = Color(0xFF141E21)
    val NightPaperEdge = Color(0xFF1E2D32)
    val NightPaperBorder = Color(0xFF2B3E44)
    val InkGoldRule = Color(0xFFB8893A)

    @Composable
    fun categoryAccent(category: KidsStoryCategory): Color = when (category) {
        KidsStoryCategory.PROPHETS -> HoneyAmber
        KidsStoryCategory.QURAN_STORIES -> SkyLapis
        KidsStoryCategory.SAHABA -> SageEmerald
        KidsStoryCategory.MANNERS_ETHICS -> CoralBerry
        KidsStoryCategory.TALES_LESSONS -> IndigoTwilight
    }

    fun spineBindingColor(category: KidsStoryCategory): Color = when (category) {
        KidsStoryCategory.PROPHETS -> Color(0xFF8C5616)
        KidsStoryCategory.QURAN_STORIES -> Color(0xFF1B4F6B)
        KidsStoryCategory.SAHABA -> Color(0xFF14563F)
        KidsStoryCategory.MANNERS_ETHICS -> Color(0xFF873225)
        KidsStoryCategory.TALES_LESSONS -> Color(0xFF2F3B6D)
    }

    @Composable
    fun categoryContainer(category: KidsStoryCategory): Color {
        val dark = isSystemInDarkTheme() || MaterialTheme.colorScheme.background.red < 0.2f
        return when (category) {
            KidsStoryCategory.PROPHETS -> if (dark) HoneyContainerDark else HoneyContainerLight
            KidsStoryCategory.QURAN_STORIES -> if (dark) SkyContainerDark else SkyContainerLight
            KidsStoryCategory.SAHABA -> if (dark) SageContainerDark else SageContainerLight
            KidsStoryCategory.MANNERS_ETHICS -> if (dark) CoralContainerDark else CoralContainerLight
            KidsStoryCategory.TALES_LESSONS -> if (dark) IndigoContainerDark else IndigoContainerLight
        }
    }
}

@Composable
fun KidsArtworkView(
    asset: KidsIllustrationAsset,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    showZoomHint: Boolean = false,
    targetWidthPx: Int = 0,
    targetHeightPx: Int = 0,
    onClickZoom: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (onClickZoom != null) {
                    Modifier.clickable(onClick = onClickZoom)
                } else {
                    Modifier
                }
            )
    ) {
        if (asset.drawableResId != null) {
            SanctuaryAsyncDrawableImage(
                resId = asset.drawableResId,
                contentDescription = asset.captionAr,
                contentScale = ContentScale.Crop,
                targetWidthPx = targetWidthPx,
                targetHeightPx = targetHeightPx,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            KidsWatercolorVectorScene(
                motif = asset.sceneMotif,
                beat = asset.sceneBeat,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (showZoomHint && onClickZoom != null) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.46f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.ZoomIn,
                        contentDescription = "تكبير الرسم",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        "تكبير",
                        color = Color.White,
                        fontFamily = CairoFont,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Multi-layered gouache/watercolor painterly storybook scene renderer driven by both [motif]
 * and page-level [beat] so every page portrays its specific story event without repetition.
 * Uses [drawWithCache] so all Path, Brush, and geometry objects are precomputed once —
 * ZERO per-frame allocations on low-RAM hardware.
 */
@Composable
fun KidsWatercolorVectorScene(
    motif: KidsSceneMotif,
    beat: KidsSceneBeat = KidsSceneBeat.DEFAULT,
    modifier: Modifier = Modifier
) {
    val palette = remember(motif, beat) { motifPaletteFor(motif, beat) }
    val skyBrush = remember(palette) { Brush.verticalGradient(palette.skyColors) }

    Spacer(
        modifier = modifier
            .background(skyBrush)
            .drawWithCache {
                val w = size.width.coerceAtLeast(1f)
                val h = size.height.coerceAtLeast(1f)
                val minDim = minOf(w, h)

                val glowCenter = Offset(w * palette.sunX, h * palette.sunY)
                val glowRadius = (w * 0.46f).coerceAtLeast(1f)
                val glowBrush = Brush.radialGradient(
                    colors = listOf(
                        palette.glowColor.copy(alpha = 0.62f),
                        palette.glowColor.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = glowCenter,
                    radius = glowRadius
                )

                val mistBrush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, palette.mistColor.copy(alpha = 0.34f)),
                    startY = h * 0.42f,
                    endY = h * 0.72f
                )

                val farRidge = Path().apply {
                    moveTo(0f, h * 0.66f)
                    quadraticTo(w * 0.18f, h * 0.50f, w * 0.38f, h * 0.61f)
                    quadraticTo(w * 0.58f, h * 0.44f, w * 0.78f, h * 0.58f)
                    quadraticTo(w * 0.90f, h * 0.52f, w, h * 0.60f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }

                val midHill = Path().apply {
                    moveTo(0f, h * 0.74f)
                    quadraticTo(w * 0.28f, h * 0.59f, w * 0.58f, h * 0.71f)
                    quadraticTo(w * 0.80f, h * 0.79f, w, h * 0.67f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }

                val foreGround = Path().apply {
                    moveTo(0f, h * 0.80f)
                    quadraticTo(w * 0.34f, h * 0.75f, w * 0.68f, h * 0.82f)
                    quadraticTo(w * 0.86f, h * 0.85f, w, h * 0.79f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }

                val waveBand1 = Path().apply {
                    moveTo(0f, h * 0.54f)
                    quadraticTo(w * 0.25f, h * 0.47f, w * 0.50f, h * 0.55f)
                    quadraticTo(w * 0.75f, h * 0.62f, w, h * 0.52f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }

                val partedSeaLeft = Path().apply {
                    moveTo(0f, h * 0.42f)
                    quadraticTo(w * 0.24f, h * 0.46f, w * 0.36f, h * 0.78f)
                    lineTo(w * 0.28f, h)
                    lineTo(0f, h)
                    close()
                }

                val partedSeaRight = Path().apply {
                    moveTo(w, h * 0.42f)
                    quadraticTo(w * 0.76f, h * 0.46f, w * 0.64f, h * 0.78f)
                    lineTo(w * 0.72f, h)
                    lineTo(w, h)
                    close()
                }

                val riverRibbon = Path().apply {
                    moveTo(w * 0.48f, h * 0.57f)
                    quadraticTo(w * 0.62f, h * 0.68f, w * 0.42f, h * 0.80f)
                    quadraticTo(w * 0.30f, h * 0.90f, w * 0.44f, h)
                    lineTo(w * 0.64f, h)
                    quadraticTo(w * 0.54f, h * 0.87f, w * 0.66f, h * 0.75f)
                    quadraticTo(w * 0.74f, h * 0.65f, w * 0.54f, h * 0.57f)
                    close()
                }

                val mihrabArch = Path().apply {
                    val archLeft = w * 0.34f
                    val archRight = w * 0.66f
                    val archTop = h * 0.36f
                    val archSpringY = h * 0.54f
                    moveTo(archLeft, h * 0.82f)
                    lineTo(archLeft, archSpringY)
                    quadraticTo(archLeft, archTop + h * 0.04f, w * 0.50f, archTop)
                    quadraticTo(archRight, archTop + h * 0.04f, archRight, archSpringY)
                    lineTo(archRight, h * 0.82f)
                    close()
                }

                val arkHull = Path().apply {
                    moveTo(w * 0.22f, h * 0.56f)
                    lineTo(w * 0.78f, h * 0.56f)
                    lineTo(w * 0.69f, h * 0.70f)
                    lineTo(w * 0.31f, h * 0.70f)
                    close()
                }

                val arkCabin = Path().apply {
                    moveTo(w * 0.34f, h * 0.46f)
                    lineTo(w * 0.66f, h * 0.46f)
                    lineTo(w * 0.68f, h * 0.56f)
                    lineTo(w * 0.32f, h * 0.56f)
                    close()
                }

                val cliffLeft = Path().apply {
                    moveTo(0f, h * 0.30f)
                    lineTo(w * 0.28f, h * 0.38f)
                    lineTo(w * 0.35f, h * 0.82f)
                    lineTo(0f, h * 0.82f)
                    close()
                }

                val cliffRight = Path().apply {
                    moveTo(w, h * 0.30f)
                    lineTo(w * 0.72f, h * 0.38f)
                    lineTo(w * 0.65f, h * 0.82f)
                    lineTo(w, h * 0.82f)
                    close()
                }

                val whaleTail = Path().apply {
                    moveTo(w * 0.68f, h * 0.69f)
                    lineTo(w * 0.82f, h * 0.58f)
                    lineTo(w * 0.80f, h * 0.77f)
                    close()
                }

                val caveSunBeam = Path().apply {
                    moveTo(w * 0.64f, 0f)
                    lineTo(w * 0.78f, 0f)
                    lineTo(w * 0.54f, h * 0.80f)
                    lineTo(w * 0.36f, h * 0.80f)
                    close()
                }

                val vignetteBrush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.20f)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = (maxOf(w, h) * 0.78f).coerceAtLeast(1f)
                )

                onDrawBehind {
                    drawCircle(brush = glowBrush, radius = glowRadius, center = glowCenter)
                    drawRect(brush = mistBrush, topLeft = Offset(0f, h * 0.42f), size = Size(w, h * 0.32f))

                    // Render beat-specific base environment + storytelling focal props
                    if (beat != KidsSceneBeat.DEFAULT) {
                        drawBeatScene(
                            beat = beat,
                            w = w,
                            h = h,
                            minDim = minDim,
                            skyTop = palette.skyColors.first(),
                            farRidge = farRidge,
                            midHill = midHill,
                            foreGround = foreGround,
                            waveBand = waveBand1,
                            partedLeft = partedSeaLeft,
                            partedRight = partedSeaRight,
                            riverRibbon = riverRibbon,
                            mihrabArch = mihrabArch,
                            arkHull = arkHull,
                            arkCabin = arkCabin,
                            cliffLeft = cliffLeft,
                            cliffRight = cliffRight,
                            whaleTail = whaleTail,
                            caveSunBeam = caveSunBeam
                        )
                    } else {
                        drawMotifFallback(
                            motif = motif,
                            w = w,
                            h = h,
                            minDim = minDim,
                            skyTop = palette.skyColors.first(),
                            farRidge = farRidge,
                            midHill = midHill,
                            foreGround = foreGround,
                            waveBand1 = waveBand1,
                            partedSeaLeft = partedSeaLeft,
                            partedSeaRight = partedSeaRight,
                            riverRibbon = riverRibbon,
                            mihrabArch = mihrabArch,
                            arkHull = arkHull,
                            arkCabin = arkCabin,
                            cliffLeft = cliffLeft,
                            cliffRight = cliffRight,
                            whaleTail = whaleTail
                        )
                    }

                    drawRect(brush = vignetteBrush)
                }
            }
    )
}

private fun DrawScope.drawBeatScene(
    beat: KidsSceneBeat,
    w: Float,
    h: Float,
    minDim: Float,
    skyTop: Color,
    farRidge: Path,
    midHill: Path,
    foreGround: Path,
    waveBand: Path,
    partedLeft: Path,
    partedRight: Path,
    riverRibbon: Path,
    mihrabArch: Path,
    arkHull: Path,
    arkCabin: Path,
    cliffLeft: Path,
    cliffRight: Path,
    whaleTail: Path,
    caveSunBeam: Path
) {
    when (beat) {
        KidsSceneBeat.CREATION_DAWN, KidsSceneBeat.MERCY_REPENTANCE -> {
            drawCircle(Color(0xFFFFE599).copy(alpha = 0.90f), minDim * 0.12f, Offset(w * 0.50f, h * 0.30f))
            drawPath(farRidge, color = Color(0xFF4F8E77).copy(alpha = 0.62f))
            drawPath(midHill, color = Color(0xFF3E7F61))
            drawPath(riverRibbon, color = Color(0xFF6BC7D6).copy(alpha = 0.92f))
            drawPath(foreGround, color = Color(0xFF285F47).copy(alpha = 0.90f))
            drawBotanicalCanopy(w * 0.18f, h * 0.62f, minDim * 0.13f, Color(0xFF215E42))
            drawBotanicalCanopy(w * 0.83f, h * 0.60f, minDim * 0.14f, Color(0xFF1F543D))
            if (beat == KidsSceneBeat.MERCY_REPENTANCE) {
                listOf(0.32f, 0.45f, 0.62f).forEach { rx ->
                    drawCircle(Color(0xFFE7FBFF).copy(alpha = 0.72f), minDim * 0.015f, Offset(w * rx, h * 0.40f))
                }
            }
        }

        KidsSceneBeat.KNOWLEDGE_LIGHT, KidsSceneBeat.WISDOM_SCROLLS -> {
            drawPath(farRidge, color = Color(0xFF839B76).copy(alpha = 0.55f))
            drawPath(midHill, color = Color(0xFF567D5B))
            drawPath(foreGround, color = Color(0xFF355C45))
            // Open illuminated parchment scroll centerpiece
            drawRoundRect(Color(0xFFFFF5DA), Offset(w * 0.27f, h * 0.42f), Size(w * 0.46f, h * 0.32f), CornerRadius(14f, 14f))
            drawRoundRect(Color(0xFFD0A354), Offset(w * 0.25f, h * 0.40f), Size(w * 0.05f, h * 0.36f), CornerRadius(10f, 10f))
            drawRoundRect(Color(0xFFD0A354), Offset(w * 0.70f, h * 0.40f), Size(w * 0.05f, h * 0.36f), CornerRadius(10f, 10f))
            listOf(0.49f, 0.56f, 0.63f).forEach { ly ->
                drawLine(Color(0xFF9C7B4C), Offset(w * 0.34f, h * ly), Offset(w * 0.66f, h * ly), strokeWidth = 3f, cap = StrokeCap.Round)
            }
        }

        KidsSceneBeat.CARPENTRY_SHIPYARD, KidsSceneBeat.ANIMAL_PAIRS -> {
            drawPath(farRidge, color = Color(0xFF9C7B53).copy(alpha = 0.55f))
            drawPath(midHill, color = Color(0xFF6B8A5B))
            drawPath(foreGround, color = Color(0xFF91673D))
            // Cedar timber ark on dry hillside dock + wooden ribs
            drawPath(arkCabin, color = Color(0xFFA06A3E))
            drawPath(arkHull, color = Color(0xFF724626))
            for (r in 0..4) {
                val rx = w * (0.30f + r * 0.09f)
                drawLine(Color(0xFFD2A469), Offset(rx, h * 0.56f), Offset(rx, h * 0.70f), strokeWidth = 2.6f)
            }
            if (beat == KidsSceneBeat.ANIMAL_PAIRS) {
                // Wooden boarding ramp & peaceful twin birds flying in pair
                drawLine(Color(0xFF8B5D36), Offset(w * 0.14f, h * 0.84f), Offset(w * 0.34f, h * 0.68f), strokeWidth = 8f, cap = StrokeCap.Round)
                drawBirdSilhouette(Offset(w * 0.40f, h * 0.27f), minDim * 0.045f, Color(0xFF3E352D))
                drawBirdSilhouette(Offset(w * 0.49f, h * 0.24f), minDim * 0.042f, Color(0xFF3E352D))
            }
        }

        KidsSceneBeat.FLOOD_WAVES -> {
            drawPath(farRidge, color = Color(0xFF1A4B63).copy(alpha = 0.55f))
            drawPath(waveBand, color = Color(0xFF144E68))
            drawPath(foreGround, color = Color(0xFF0A2C3E))
            // Diagonal rain streaks
            listOf(0.18f, 0.30f, 0.44f, 0.58f, 0.74f, 0.86f).forEach { rx ->
                drawLine(Color(0xFFD5EEFA).copy(alpha = 0.42f), Offset(w * rx, h * 0.12f), Offset(w * (rx - 0.06f), h * 0.38f), strokeWidth = 2.5f, cap = StrokeCap.Round)
            }
            drawPath(arkCabin, color = Color(0xFF8F5D37))
            drawPath(arkHull, color = Color(0xFF603B1F))
        }

        KidsSceneBeat.RAINBOW_LANDING -> {
            val rainbowColors = listOf(Color(0xFFE58C6A), Color(0xFFF3C86A), Color(0xFF7EC5A5), Color(0xFF7CB7DB))
            rainbowColors.forEachIndexed { idx, col ->
                drawArc(
                    color = col.copy(alpha = 0.52f),
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * (0.14f + idx * 0.025f), h * (0.14f + idx * 0.03f)),
                    size = Size(w * (0.72f - idx * 0.05f), h * 0.56f),
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )
            }
            drawPath(farRidge, color = Color(0xFF4F7A65).copy(alpha = 0.65f))
            drawPath(midHill, color = Color(0xFF3D6F52))
            drawPath(foreGround, color = Color(0xFF2B563F))
            drawBirdSilhouette(Offset(w * 0.54f, h * 0.38f), minDim * 0.05f, Color.White.copy(alpha = 0.90f))
        }

        KidsSceneBeat.STARLIGHT_WONDER, KidsSceneBeat.STAR_DREAM -> {
            drawCrescent(Offset(w * 0.78f, h * 0.22f), minDim * 0.088f, skyTop, Color(0xFFFFE28A))
            drawConstellationEleven(w, h)
            drawPath(farRidge, color = Color(0xFF324D6B).copy(alpha = 0.72f))
            drawPath(midHill, color = Color(0xFF4B687D))
            drawPath(foreGround, color = Color(0xFF283C4E))
        }

        KidsSceneBeat.FIRE_COOLNESS -> {
            drawPath(farRidge, color = Color(0xFF8B5842).copy(alpha = 0.62f))
            drawPath(midHill, color = Color(0xFF3C7856))
            drawPath(foreGround, color = Color(0xFF24573D))
            // Cool radiant garden blossoms emerging inside amber light halo
            drawCircle(Color(0xFFFFD87D).copy(alpha = 0.35f), minDim * 0.22f, Offset(w * 0.50f, h * 0.62f))
            drawBotanicalCanopy(w * 0.50f, h * 0.64f, minDim * 0.14f, Color(0xFF2E7855))
            listOf(0.42f to 0.58f, 0.50f to 0.53f, 0.58f to 0.59f, 0.47f to 0.66f, 0.55f to 0.65f).forEach { (fx, fy) ->
                drawCircle(Color(0xFFFFB299), minDim * 0.025f, Offset(w * fx, h * fy))
            }
        }

        KidsSceneBeat.KAABA_FOUNDATIONS -> {
            drawPath(farRidge, color = Color(0xFFA7784C).copy(alpha = 0.58f))
            drawPath(midHill, color = Color(0xFFC7955D))
            drawPath(foreGround, color = Color(0xFF9F6E3E))
            // Rising limestone & warm sandstone sanctuary courses
            drawRect(Color(0xFF3A3027), Offset(w * 0.36f, h * 0.34f), Size(w * 0.28f, h * 0.46f))
            drawRect(Color(0xFFD9AE58), Offset(w * 0.36f, h * 0.44f), Size(w * 0.28f, h * 0.045f))
        }

        KidsSceneBeat.ZAMZAM_SPRING, KidsSceneBeat.MANNA_OASIS -> {
            drawPath(farRidge, color = Color(0xFFBA8B59).copy(alpha = 0.56f))
            drawPath(midHill, color = Color(0xFF538E64))
            drawOval(Color(0xFF47B3D6), Offset(w * 0.22f, h * 0.66f), Size(w * 0.56f, h * 0.22f))
            drawOval(Color(0xFF9AE8FA), Offset(w * 0.36f, h * 0.70f), Size(w * 0.28f, h * 0.11f))
            drawPath(foreGround, color = Color(0xFF2E6E4E).copy(alpha = 0.80f))
        }

        KidsSceneBeat.DESERT_WELL -> {
            drawCrescent(Offset(w * 0.24f, h * 0.22f), minDim * 0.08f, skyTop, Color(0xFFFFE38F))
            drawStarsScattered(w, h)
            drawPath(farRidge, color = Color(0xFF7D5C3E).copy(alpha = 0.55f))
            drawPath(midHill, color = Color(0xFFA87844))
            drawRoundRect(Color(0xFF6B533E), Offset(w * 0.41f, h * 0.58f), Size(w * 0.18f, h * 0.22f), CornerRadius(10f, 10f))
            drawRoundRect(Color(0xFF9C7B5C), Offset(w * 0.39f, h * 0.56f), Size(w * 0.22f, h * 0.055f), CornerRadius(8f, 8f))
            drawPath(foreGround, color = Color(0xFF785330))
        }

        KidsSceneBeat.PALACE_WISDOM, KidsSceneBeat.CRYSTAL_COURT -> {
            drawPath(farRidge, color = Color(0xFFB58958).copy(alpha = 0.42f))
            drawPath(mihrabArch, color = Color(0xFFDFC79F))
            drawPath(mihrabArch, color = Color(0xFFC29547), style = Stroke(width = 4f))
            drawPath(foreGround, color = Color(0xFF458F9E).copy(alpha = 0.75f))
            // Shimmering water reflections inside court
            drawLine(Color.White.copy(alpha = 0.55f), Offset(w * 0.30f, h * 0.87f), Offset(w * 0.70f, h * 0.87f), strokeWidth = 3f)
        }

        KidsSceneBeat.GRAIN_HARVEST -> {
            drawPath(farRidge, color = Color(0xFFAC834E).copy(alpha = 0.55f))
            drawPath(midHill, color = Color(0xFFCE9D59))
            drawPath(foreGround, color = Color(0xFF9C7037))
            for (i in 0..6) {
                val wx = w * (0.18f + i * 0.105f)
                drawLine(Color(0xFFF0C259), Offset(wx, h * 0.84f), Offset(wx + w * 0.015f, h * 0.50f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                drawOval(Color(0xFFFFDB77), Offset(wx - minDim * 0.01f, h * 0.45f), Size(minDim * 0.032f, minDim * 0.07f))
            }
        }

        KidsSceneBeat.NILE_BASKET -> {
            drawCrescent(Offset(w * 0.26f, h * 0.22f), minDim * 0.08f, skyTop, Color(0xFFFFE599))
            drawStarsScattered(w, h)
            drawPath(waveBand, color = Color(0xFF1F5D78))
            drawPath(foreGround, color = Color(0xFF113C52))
            // Woven floating basket + reeds on foreground riverbanks
            drawOval(Color(0xFFB8874D), Offset(w * 0.39f, h * 0.62f), Size(w * 0.22f, h * 0.12f))
            drawOval(Color(0xFF8C6030), Offset(w * 0.42f, h * 0.63f), Size(w * 0.16f, h * 0.07f), style = Stroke(width = 2.5f))
            listOf(0.14f, 0.19f, 0.82f, 0.87f).forEach { rx ->
                drawLine(Color(0xFF2D6C4D), Offset(w * rx, h * 0.92f), Offset(w * (rx + 0.01f), h * 0.52f), strokeWidth = 4.5f, cap = StrokeCap.Round)
            }
        }

        KidsSceneBeat.SINAI_FLAME -> {
            drawCircle(Color(0xFFFFE89E).copy(alpha = 0.88f), minDim * 0.13f, Offset(w * 0.50f, h * 0.44f))
            drawPath(cliffLeft, color = Color(0xFF475C5B))
            drawPath(cliffRight, color = Color(0xFF394A4B))
            drawPath(foreGround, color = Color(0xFF2B413C))
            listOf(-0.20f, 0f, 0.20f).forEach { rx ->
                drawLine(Color(0xFFFFF5CE).copy(alpha = 0.46f), Offset(w * 0.50f, h * 0.44f), Offset(w * (0.50f + rx), h * 0.08f), strokeWidth = 8f, cap = StrokeCap.Round)
            }
        }

        KidsSceneBeat.PARTED_SEA_CROSSING -> {
            drawCircle(Color(0xFFFFE599).copy(alpha = 0.88f), minDim * 0.11f, Offset(w * 0.50f, h * 0.34f))
            drawPath(farRidge, color = Color(0xFF7B5E42).copy(alpha = 0.55f))
            drawPath(foreGround, color = Color(0xFFD8AF73))
            drawPath(partedLeft, color = Color(0xFF165F73))
            drawPath(partedRight, color = Color(0xFF165F73))
            drawLine(Color(0xFFE7FAFF).copy(alpha = 0.72f), Offset(w * 0.25f, h * 0.49f), Offset(w * 0.35f, h * 0.76f), strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(Color(0xFFE7FAFF).copy(alpha = 0.72f), Offset(w * 0.75f, h * 0.49f), Offset(w * 0.65f, h * 0.76f), strokeWidth = 4f, cap = StrokeCap.Round)
        }

        KidsSceneBeat.HOOPOE_FLIGHT, KidsSceneBeat.BIRDS_ABABIL -> {
            drawPath(farRidge, color = Color(0xFF6B9C7C).copy(alpha = 0.60f))
            drawPath(midHill, color = Color(0xFF3D7D5C))
            drawPath(foreGround, color = Color(0xFF275B43))
            drawBirdSilhouette(Offset(w * 0.36f, h * 0.26f), minDim * 0.06f, Color(0xFF423127))
            drawBirdSilhouette(Offset(w * 0.54f, h * 0.20f), minDim * 0.05f, Color(0xFF423127))
            if (beat == KidsSceneBeat.BIRDS_ABABIL) {
                drawBirdSilhouette(Offset(w * 0.68f, h * 0.29f), minDim * 0.052f, Color(0xFF423127))
            }
        }

        KidsSceneBeat.ANT_VALLEY -> {
            drawPath(farRidge, color = Color(0xFF759F76).copy(alpha = 0.56f))
            drawPath(midHill, color = Color(0xFF568D5E))
            drawPath(foreGround, color = Color(0xFFC5935A))
            // Cozy golden earth anthill domes among lush green clover
            drawOval(Color(0xFFA4703F), Offset(w * 0.36f, h * 0.68f), Size(w * 0.26f, h * 0.16f))
            drawBotanicalCanopy(w * 0.18f, h * 0.70f, minDim * 0.10f, Color(0xFF2B6F4A))
        }

        KidsSceneBeat.WHALE_DEPTHS -> {
            drawPath(farRidge, color = Color(0xFF1F5D78).copy(alpha = 0.42f))
            drawPath(waveBand, color = Color(0xFF195874))
            drawPath(foreGround, color = Color(0xFF0E394E))
            drawOval(Color(0xFF0D2E42), Offset(w * 0.23f, h * 0.58f), Size(w * 0.48f, h * 0.24f))
            drawPath(whaleTail, color = Color(0xFF0D2E42))
            drawLine(Color(0xFFFFE6A8).copy(alpha = 0.40f), Offset(w * 0.50f, 0f), Offset(w * 0.45f, h * 0.62f), strokeWidth = w * 0.10f)
        }

        KidsSceneBeat.PUMPKIN_SHORE -> {
            drawPath(farRidge, color = Color(0xFF287C94).copy(alpha = 0.48f))
            drawPath(waveBand, color = Color(0xFF2B8BA1))
            drawPath(foreGround, color = Color(0xFFE0BA82))
            // Broad shady gourd leaves over sandy beach
            drawBotanicalCanopy(w * 0.34f, h * 0.68f, minDim * 0.16f, Color(0xFF2E7E52))
            drawCircle(Color(0xFFF09841), minDim * 0.048f, Offset(w * 0.44f, h * 0.78f))
        }

        KidsSceneBeat.CAVE_SLEEPERS, KidsSceneBeat.HIJRAH_SPIDER_CAVE, KidsSceneBeat.ROCK_CAVE_THREE -> {
            drawPath(farRidge, color = Color(0xFF394D54).copy(alpha = 0.65f))
            drawPath(mihrabArch, color = Color(0xFF172227))
            drawPath(caveSunBeam, color = Color(0xFFFFEAAD).copy(alpha = 0.30f))
            drawPath(foreGround, color = Color(0xFF354A41))
            if (beat == KidsSceneBeat.HIJRAH_SPIDER_CAVE) {
                // Fine silver cobweb strands across upper cave corner
                val cx = w * 0.36f
                val cy = h * 0.44f
                listOf(0.50f to 0.37f, 0.58f to 0.47f, 0.48f to 0.56f).forEach { (ex, ey) ->
                    drawLine(Color(0xFFE9F4F7).copy(alpha = 0.75f), Offset(cx, cy), Offset(w * ex, h * ey), strokeWidth = 1.6f)
                }
            }
        }

        KidsSceneBeat.MORNING_MARKET -> {
            drawPath(farRidge, color = Color(0xFFD5A164).copy(alpha = 0.55f))
            drawPath(midHill, color = Color(0xFFE2BA81))
            drawPath(foreGround, color = Color(0xFFB56E37))
            drawRoundRect(Color(0xFF8C5A34), Offset(w * 0.34f, h * 0.52f), Size(w * 0.32f, h * 0.26f), CornerRadius(14f, 14f))
            drawCircle(Color(0xFFF3C152), minDim * 0.055f, Offset(w * 0.44f, h * 0.64f))
            drawCircle(Color(0xFFE8A646), minDim * 0.055f, Offset(w * 0.56f, h * 0.64f))
        }

        KidsSceneBeat.ELEPHANT_MIRACLE -> {
            drawPath(cliffLeft, color = Color(0xFF8C5336))
            drawPath(farRidge, color = Color(0xFFA86A43).copy(alpha = 0.72f))
            drawPath(midHill, color = Color(0xFFC28352))
            drawPath(foreGround, color = Color(0xFF9C603A))
        }

        KidsSceneBeat.MADINAH_LANTERNS, KidsSceneBeat.BREAD_SHARING -> {
            drawCrescent(Offset(w * 0.24f, h * 0.22f), minDim * 0.08f, skyTop, Color(0xFFFFDE7D))
            drawStarsScattered(w, h)
            drawPath(mihrabArch, color = Color(0xFF1F5352))
            drawPath(mihrabArch, color = Color(0xFFD9AE5F).copy(alpha = 0.55f), style = Stroke(width = 3f))
            drawCircle(Color(0xFFFFD872), minDim * 0.044f, Offset(w * 0.50f, h * 0.52f))
            drawPath(foreGround, color = Color(0xFF11292B))
            if (beat == KidsSceneBeat.BREAD_SHARING) {
                drawOval(Color(0xFFD9A66A), Offset(w * 0.38f, h * 0.77f), Size(w * 0.24f, h * 0.11f))
            }
        }

        KidsSceneBeat.WATER_BOWL_MERCY -> {
            drawPath(farRidge, color = Color(0xFFC79658).copy(alpha = 0.58f))
            drawPath(midHill, color = Color(0xFFDDA867))
            drawPath(foreGround, color = Color(0xFFB37941))
            drawOval(Color(0xFF6B4E34), Offset(w * 0.36f, h * 0.67f), Size(w * 0.28f, h * 0.14f))
            drawOval(Color(0xFF67C9E0), Offset(w * 0.39f, h * 0.69f), Size(w * 0.22f, h * 0.09f))
        }

        KidsSceneBeat.PARENTS_HOME -> {
            drawPath(farRidge, color = Color(0xFF6A9D7A).copy(alpha = 0.62f))
            drawPath(midHill, color = Color(0xFF4F875D))
            drawPath(foreGround, color = Color(0xFF396B49))
            drawRoundRect(Color(0xFFF3DEC0), Offset(w * 0.33f, h * 0.52f), Size(w * 0.34f, h * 0.28f), CornerRadius(12f, 12f))
            drawCircle(Color(0xFFFFD473), minDim * 0.045f, Offset(w * 0.50f, h * 0.64f))
            drawBotanicalCanopy(w * 0.78f, h * 0.60f, minDim * 0.13f, Color(0xFF286043))
        }

        KidsSceneBeat.RAIN_CLOUD_FARM -> {
            val cColor = Color(0xFFFDFBF6).copy(alpha = 0.92f)
            drawCircle(cColor, minDim * 0.095f, Offset(w * 0.38f, h * 0.23f))
            drawCircle(cColor, minDim * 0.125f, Offset(w * 0.49f, h * 0.20f))
            drawCircle(cColor, minDim * 0.095f, Offset(w * 0.60f, h * 0.24f))
            listOf(0.40f, 0.47f, 0.54f, 0.60f).forEach { rx ->
                drawLine(Color(0xFF5FAEC9).copy(alpha = 0.78f), Offset(w * rx, h * 0.35f), Offset(w * (rx - 0.02f), h * 0.50f), strokeWidth = 3.5f, cap = StrokeCap.Round)
            }
            drawPath(farRidge, color = Color(0xFF6BA684).copy(alpha = 0.65f))
            drawPath(midHill, color = Color(0xFF429164))
            drawPath(foreGround, color = Color(0xFF2B6B49))
        }

        KidsSceneBeat.IRON_BARRIER -> {
            drawPath(cliffLeft, color = Color(0xFF3E4B52))
            drawPath(cliffRight, color = Color(0xFF323E45))
            drawRect(Color(0xFF7B573A), Offset(w * 0.32f, h * 0.44f), Size(w * 0.36f, h * 0.42f))
            for (row in 0..4) {
                val ry = h * (0.48f + row * 0.07f)
                drawLine(Color(0xFFD59B56).copy(alpha = 0.72f), Offset(w * 0.33f, ry), Offset(w * 0.67f, ry), strokeWidth = 3.5f)
            }
            drawPath(foreGround, color = Color(0xFF293533))
        }

        KidsSceneBeat.TWO_SEAS_BOAT -> {
            drawPath(farRidge, color = Color(0xFF287382).copy(alpha = 0.50f))
            drawPath(waveBand, color = Color(0xFF1D6B7D))
            drawRect(Color(0xFF12465D), Offset(0f, h * 0.72f), Size(w * 0.50f, h * 0.28f))
            drawRect(Color(0xFF228489), Offset(w * 0.50f, h * 0.72f), Size(w * 0.50f, h * 0.28f))
            drawLine(Color(0xFFE0F8FA).copy(alpha = 0.55f), Offset(w * 0.50f, h * 0.58f), Offset(w * 0.50f, h), strokeWidth = 4f)
            drawPath(arkHull, color = Color(0xFF7B4E2D))
        }

        KidsSceneBeat.VALLEY_WARNING_DAWN -> {
            drawCircle(Color(0xFFFFDE8F).copy(alpha = 0.85f), minDim * 0.11f, Offset(w * 0.72f, h * 0.28f))
            drawPath(farRidge, color = Color(0xFF7B8E6C).copy(alpha = 0.65f))
            drawPath(midHill, color = Color(0xFF537550))
            // Peaceful mud-brick village homes nestled among hills
            drawRoundRect(Color(0xFFD9C19E), Offset(w * 0.26f, h * 0.61f), Size(w * 0.14f, h * 0.14f), CornerRadius(6f, 6f))
            drawRoundRect(Color(0xFFCBB08A), Offset(w * 0.44f, h * 0.64f), Size(w * 0.16f, h * 0.13f), CornerRadius(6f, 6f))
            drawPath(foreGround, color = Color(0xFF3E613E))
            drawBotanicalCanopy(w * 0.78f, h * 0.66f, minDim * 0.11f, Color(0xFF2D5937))
        }

        KidsSceneBeat.VILLAGE_COURTYARD_DIALOGUE -> {
            drawPath(farRidge, color = Color(0xFFB59668).copy(alpha = 0.48f))
            drawPath(midHill, color = Color(0xFFCFA772))
            drawPath(mihrabArch, color = Color(0xFFE7D3B0))
            drawPath(mihrabArch, color = Color(0xFFC59B57), style = Stroke(width = 3f))
            drawPath(foreGround, color = Color(0xFFA67847))
            drawBotanicalCanopy(w * 0.20f, h * 0.62f, minDim * 0.12f, Color(0xFF3F7749))
        }

        KidsSceneBeat.TIMBER_PLANKS_WORKSHOP -> {
            drawPath(farRidge, color = Color(0xFF9E805A).copy(alpha = 0.55f))
            drawPath(midHill, color = Color(0xFF7D9368))
            drawPath(foreGround, color = Color(0xFF8C633B))
            // Stacked long cedar planks and half-built wooden hull frames
            for (p in 0..3) {
                val py = h * (0.56f + p * 0.055f)
                drawRoundRect(Color(0xFF9F6A3E), Offset(w * 0.22f, py), Size(w * 0.56f, h * 0.036f), CornerRadius(6f, 6f))
                drawLine(Color(0xFF6B4223), Offset(w * 0.24f, py + h * 0.018f), Offset(w * 0.76f, py + h * 0.018f), strokeWidth = 1.6f)
            }
            drawLine(Color(0xFF5A371D), Offset(w * 0.34f, h * 0.44f), Offset(w * 0.34f, h * 0.78f), strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(Color(0xFF5A371D), Offset(w * 0.66f, h * 0.44f), Offset(w * 0.66f, h * 0.78f), strokeWidth = 6f, cap = StrokeCap.Round)
        }

        KidsSceneBeat.DARK_CLOUDS_RISING -> {
            drawPath(farRidge, color = Color(0xFF2E495C).copy(alpha = 0.65f))
            drawPath(midHill, color = Color(0xFF273E4A))
            val stormCloud = Color(0xFF283745).copy(alpha = 0.88f)
            drawCircle(stormCloud, minDim * 0.14f, Offset(w * 0.36f, h * 0.25f))
            drawCircle(stormCloud, minDim * 0.17f, Offset(w * 0.52f, h * 0.22f))
            drawCircle(stormCloud, minDim * 0.13f, Offset(w * 0.67f, h * 0.26f))
            drawPath(foreGround, color = Color(0xFF1A2932))
        }

        KidsSceneBeat.DOVE_OLIVE_HORIZON, KidsSceneBeat.SUNRISE_THANKSGIVING -> {
            drawCircle(Color(0xFFFFE599).copy(alpha = 0.90f), minDim * 0.12f, Offset(w * 0.50f, h * 0.32f))
            drawPath(farRidge, color = Color(0xFF5D8777).copy(alpha = 0.68f))
            drawPath(midHill, color = Color(0xFF3E7059))
            drawPath(waveBand, color = Color(0xFF4BA0B5).copy(alpha = 0.55f))
            drawPath(foreGround, color = Color(0xFF2B5C44))
            drawBirdSilhouette(Offset(w * 0.44f, h * 0.28f), minDim * 0.055f, Color.White.copy(alpha = 0.95f))
            drawBirdSilhouette(Offset(w * 0.58f, h * 0.24f), minDim * 0.042f, Color.White.copy(alpha = 0.82f))
        }

        KidsSceneBeat.SHEPHERD_HILLS, KidsSceneBeat.OLIVE_GROVE_HEALING -> {
            drawPath(farRidge, color = Color(0xFF7DA37D).copy(alpha = 0.62f))
            drawPath(midHill, color = Color(0xFF528C5C))
            drawPath(foreGround, color = Color(0xFF376E44))
            drawBotanicalCanopy(w * 0.24f, h * 0.62f, minDim * 0.13f, Color(0xFF3D7D4E))
            drawBotanicalCanopy(w * 0.76f, h * 0.60f, minDim * 0.14f, Color(0xFF2E6B42))
        }

        KidsSceneBeat.WELL_CARAVAN_LANTERN, KidsSceneBeat.QUIET_NIGHT_PRAYER -> {
            drawCrescent(Offset(w * 0.25f, h * 0.22f), minDim * 0.082f, skyTop, Color(0xFFFFE599))
            drawStarsScattered(w, h)
            drawPath(farRidge, color = Color(0xFF2B4158).copy(alpha = 0.70f))
            drawPath(midHill, color = Color(0xFF1F384A))
            drawCircle(Color(0xFFFFD872).copy(alpha = 0.45f), minDim * 0.11f, Offset(w * 0.50f, h * 0.58f))
            drawCircle(Color(0xFFFFE79E), minDim * 0.032f, Offset(w * 0.50f, h * 0.58f))
            drawPath(foreGround, color = Color(0xFF152735))
        }

        KidsSceneBeat.STONE_VALLEY_CAMEL, KidsSceneBeat.STORM_WIND_DESERT -> {
            drawPath(cliffLeft, color = Color(0xFFA2653E))
            drawPath(cliffRight, color = Color(0xFF8C5332))
            drawPath(midHill, color = Color(0xFFC98B56))
            drawPath(foreGround, color = Color(0xFFA66B3B))
            if (beat == KidsSceneBeat.STORM_WIND_DESERT) {
                listOf(0.28f, 0.44f, 0.60f).forEach { wy ->
                    drawLine(Color(0xFFFFE9C4).copy(alpha = 0.45f), Offset(w * 0.14f, h * wy), Offset(w * 0.86f, h * (wy - 0.05f)), strokeWidth = 4f, cap = StrokeCap.Round)
                }
            }
        }

        KidsSceneBeat.FOUNTAIN_PALMS, KidsSceneBeat.MIHRAB_BLOSSOMS -> {
            drawPath(farRidge, color = Color(0xFF6DA686).copy(alpha = 0.58f))
            drawPath(mihrabArch, color = Color(0xFFF3E2C3))
            drawPath(mihrabArch, color = Color(0xFFC8984C), style = Stroke(width = 3.5f))
            drawOval(Color(0xFF5CC4DE), Offset(w * 0.28f, h * 0.72f), Size(w * 0.44f, h * 0.15f))
            drawPath(foreGround, color = Color(0xFF337352).copy(alpha = 0.85f))
        }

        KidsSceneBeat.HARBOR_SAIL -> {
            drawPath(farRidge, color = Color(0xFF3C7E96).copy(alpha = 0.48f))
            drawPath(waveBand, color = Color(0xFF1D6A85))
            drawPath(arkHull, color = Color(0xFF7A4B2A))
            drawLine(Color(0xFF5A371E), Offset(w * 0.50f, h * 0.24f), Offset(w * 0.50f, h * 0.56f), strokeWidth = 5f)
            drawRoundRect(Color(0xFFFFF4DC), Offset(w * 0.51f, h * 0.25f), Size(w * 0.18f, h * 0.26f), CornerRadius(12f, 12f))
            drawPath(foreGround, color = Color(0xFF114459))
        }

        KidsSceneBeat.ARMOR_FORGE_MOUNTAIN -> {
            drawPath(farRidge, color = Color(0xFF475761))
            drawPath(midHill, color = Color(0xFF36454E))
            drawCircle(Color(0xFFFFB25C).copy(alpha = 0.52f), minDim * 0.14f, Offset(w * 0.50f, h * 0.62f))
            drawRoundRect(Color(0xFF574A44), Offset(w * 0.41f, h * 0.62f), Size(w * 0.18f, h * 0.16f), CornerRadius(8f, 8f))
            drawPath(foreGround, color = Color(0xFF283238))
        }

        KidsSceneBeat.DEFAULT -> Unit
    }
}

private fun DrawScope.drawMotifFallback(
    motif: KidsSceneMotif,
    w: Float,
    h: Float,
    minDim: Float,
    skyTop: Color,
    farRidge: Path,
    midHill: Path,
    foreGround: Path,
    waveBand1: Path,
    partedSeaLeft: Path,
    partedSeaRight: Path,
    riverRibbon: Path,
    mihrabArch: Path,
    arkHull: Path,
    arkCabin: Path,
    cliffLeft: Path,
    cliffRight: Path,
    whaleTail: Path
) {
    when (motif) {
        KidsSceneMotif.PARADISE_RIVERS_GARDEN -> {
            drawPath(farRidge, color = Color(0xFF4E8C75).copy(alpha = 0.60f))
            drawPath(midHill, color = Color(0xFF3E7D5E))
            drawPath(riverRibbon, color = Color(0xFF6BC7D6).copy(alpha = 0.90f))
            drawPath(foreGround, color = Color(0xFF285F47).copy(alpha = 0.88f))
            drawBotanicalCanopy(w * 0.18f, h * 0.62f, minDim * 0.14f, Color(0xFF215E42))
            drawBotanicalCanopy(w * 0.84f, h * 0.60f, minDim * 0.15f, Color(0xFF1F543D))
        }
        KidsSceneMotif.PARTED_SEA_SUNRISE -> {
            drawCircle(Color(0xFFFFE599).copy(alpha = 0.88f), minDim * 0.11f, Offset(w * 0.50f, h * 0.34f))
            drawPath(farRidge, color = Color(0xFF7B5E42).copy(alpha = 0.55f))
            drawPath(foreGround, color = Color(0xFFD8AF73))
            drawPath(partedSeaLeft, color = Color(0xFF165F73))
            drawPath(partedSeaRight, color = Color(0xFF165F73))
        }
        KidsSceneMotif.YUSUF_WELL_STARS_WHEAT, KidsSceneMotif.DESERT_STARS_WELL -> {
            drawCrescent(Offset(w * 0.78f, h * 0.22f), minDim * 0.085f, skyTop, Color(0xFFFFE28A))
            drawConstellationEleven(w, h)
            drawPath(farRidge, color = Color(0xFF8C6944).copy(alpha = 0.52f))
            drawPath(midHill, color = Color(0xFFB5864D))
            drawRoundRect(Color(0xFF6B533E), Offset(w * 0.43f, h * 0.63f), Size(w * 0.18f, h * 0.18f), CornerRadius(10f, 10f))
        }
        KidsSceneMotif.WHALE_DEEP_SEA, KidsSceneMotif.OCEAN_ARK -> {
            drawPath(farRidge, color = Color(0xFF1F5D78).copy(alpha = 0.42f))
            drawPath(waveBand1, color = Color(0xFF195874))
            drawPath(foreGround, color = Color(0xFF0E394E))
            if (motif == KidsSceneMotif.OCEAN_ARK) {
                drawPath(arkCabin, color = Color(0xFF96633B))
                drawPath(arkHull, color = Color(0xFF6C4223))
            } else {
                drawOval(Color(0xFF0D2E42), Offset(w * 0.23f, h * 0.58f), Size(w * 0.48f, h * 0.24f))
                drawPath(whaleTail, color = Color(0xFF0D2E42))
            }
        }
        KidsSceneMotif.TWO_SEAS_CONFLUENCE -> {
            drawPath(farRidge, color = Color(0xFF287382).copy(alpha = 0.50f))
            drawPath(waveBand1, color = Color(0xFF1D6B7D))
            drawRect(Color(0xFF12465D), Offset(0f, h * 0.72f), Size(w * 0.50f, h * 0.28f))
            drawRect(Color(0xFF228489), Offset(w * 0.50f, h * 0.72f), Size(w * 0.50f, h * 0.28f))
            drawPath(arkHull, color = Color(0xFF7B4E2D))
        }
        KidsSceneMotif.IRON_GATES_MOUNTAIN -> {
            drawPath(cliffLeft, color = Color(0xFF3E4B52))
            drawPath(cliffRight, color = Color(0xFF323E45))
            drawRect(Color(0xFF7B573A), Offset(w * 0.32f, h * 0.44f), Size(w * 0.36f, h * 0.42f))
            drawPath(foreGround, color = Color(0xFF293533))
        }
        KidsSceneMotif.THAMUD_ROCK_VALLEY, KidsSceneMotif.AD_DESERT_WINDS -> {
            drawPath(cliffLeft, color = Color(0xFFA66642))
            drawPath(farRidge, color = Color(0xFF8C5336).copy(alpha = 0.75f))
            drawPath(midHill, color = Color(0xFFC28352))
            drawPath(foreGround, color = Color(0xFF9C603A))
        }
        KidsSceneMotif.MAKKAH_NIGHT_HIJRAH, KidsSceneMotif.OLIVE_CAVE_DAWN, KidsSceneMotif.STARLIGHT_SANCTUARY -> {
            drawCrescent(Offset(w * 0.24f, h * 0.22f), minDim * 0.08f, skyTop, Color(0xFFFFE184))
            drawStarsScattered(w, h)
            drawPath(farRidge, color = Color(0xFF2B4154).copy(alpha = 0.75f))
            drawPath(mihrabArch, color = Color(0xFF16242C))
            drawPath(foreGround, color = Color(0xFF203330))
        }
        KidsSceneMotif.MOSQUE_CRESCENT_NIGHT -> {
            drawCrescent(Offset(w * 0.24f, h * 0.22f), minDim * 0.08f, skyTop, Color(0xFFFFDE7D))
            drawStarsScattered(w, h)
            drawPath(mihrabArch, color = Color(0xFF1F5352))
            drawCircle(Color(0xFFFFD872), minDim * 0.042f, Offset(w * 0.50f, h * 0.54f))
            drawPath(foreGround, color = Color(0xFF11292B))
        }
        KidsSceneMotif.PALM_OASIS_SPRING,
        KidsSceneMotif.CLOUD_RAIN_GARDEN,
        KidsSceneMotif.HOOPOE_GARDEN,
        KidsSceneMotif.TWO_GARDENS_VINEYARD -> {
            drawPath(farRidge, color = Color(0xFF69A886).copy(alpha = 0.65f))
            drawPath(midHill, color = Color(0xFF3E8C62))
            drawOval(Color(0xFF53B2D1), Offset(w * 0.22f, h * 0.72f), Size(w * 0.56f, h * 0.18f))
            drawPath(foreGround, color = Color(0xFF2D6D4D).copy(alpha = 0.85f))
        }
        KidsSceneMotif.KIND_SCALES_MARKET -> {
            drawPath(farRidge, color = Color(0xFFD5A164).copy(alpha = 0.55f))
            drawPath(foreGround, color = Color(0xFFB56E37))
            val cx = w * 0.50f
            drawLine(Color(0xFF5D371F), Offset(cx, h * 0.80f), Offset(cx, h * 0.28f), strokeWidth = 8f, cap = StrokeCap.Round)
            drawLine(Color(0xFF5D371F), Offset(cx - w * 0.19f, h * 0.34f), Offset(cx + w * 0.19f, h * 0.34f), strokeWidth = 6f, cap = StrokeCap.Round)
        }
        KidsSceneMotif.SINAI_LIGHT_MOUNTAIN,
        KidsSceneMotif.MOUNTAIN_LIGHT_DAWN,
        KidsSceneMotif.MECCA_VALLEY_ELEPHANTS -> {
            drawCircle(Color(0xFFFFE59A).copy(alpha = 0.88f), minDim * 0.13f, Offset(w * 0.50f, h * 0.40f))
            drawPath(farRidge, color = Color(0xFF476D6A))
            drawPath(midHill, color = Color(0xFF2D504E))
            drawPath(foreGround, color = Color(0xFF4B6D52))
        }
    }
}

private data class MotifPalette(
    val skyColors: List<Color>,
    val glowColor: Color,
    val mistColor: Color,
    val sunX: Float = 0.65f,
    val sunY: Float = 0.26f
)

private fun motifPaletteFor(motif: KidsSceneMotif, beat: KidsSceneBeat): MotifPalette {
    if (beat == KidsSceneBeat.FLOOD_WAVES || beat == KidsSceneBeat.WHALE_DEPTHS || beat == KidsSceneBeat.DARK_CLOUDS_RISING) {
        return MotifPalette(
            skyColors = listOf(Color(0xFF223C54), Color(0xFF1F546E), Color(0xFF123649)),
            glowColor = Color(0xFFBBE6F5),
            mistColor = Color(0xFF81B9CE),
            sunX = 0.55f,
            sunY = 0.22f
        )
    }
    if (beat == KidsSceneBeat.RAINBOW_LANDING || beat == KidsSceneBeat.CREATION_DAWN || beat == KidsSceneBeat.DOVE_OLIVE_HORIZON || beat == KidsSceneBeat.SUNRISE_THANKSGIVING) {
        return MotifPalette(
            skyColors = listOf(Color(0xFFBBE7E5), Color(0xFFDFEFE1), Color(0xFFA6D3AF)),
            glowColor = Color(0xFFFFF3C4),
            mistColor = Color(0xFFEFFFF4),
            sunX = 0.52f,
            sunY = 0.24f
        )
    }
    if (beat == KidsSceneBeat.NILE_BASKET || beat == KidsSceneBeat.DESERT_WELL || beat == KidsSceneBeat.HIJRAH_SPIDER_CAVE || beat == KidsSceneBeat.WELL_CARAVAN_LANTERN || beat == KidsSceneBeat.QUIET_NIGHT_PRAYER) {
        return MotifPalette(
            skyColors = listOf(Color(0xFF142744), Color(0xFF284F6D), Color(0xFF7CA4A0)),
            glowColor = Color(0xFFFFF1B8),
            mistColor = Color(0xFF9AC6C4),
            sunX = 0.26f,
            sunY = 0.22f
        )
    }
    return when (motif) {
        KidsSceneMotif.PARADISE_RIVERS_GARDEN -> MotifPalette(
            skyColors = listOf(Color(0xFFBBE7E5), Color(0xFFDFEFE1), Color(0xFFA6D3AF)),
            glowColor = Color(0xFFFFF3C4),
            mistColor = Color(0xFFEFFFF4),
            sunX = 0.52f,
            sunY = 0.24f
        )
        KidsSceneMotif.PARTED_SEA_SUNRISE -> MotifPalette(
            skyColors = listOf(Color(0xFFFED8A3), Color(0xFFBCE1E4), Color(0xFF3E8C9E)),
            glowColor = Color(0xFFFFF3BA),
            mistColor = Color(0xFFFFF6DC),
            sunX = 0.50f,
            sunY = 0.34f
        )
        KidsSceneMotif.YUSUF_WELL_STARS_WHEAT,
        KidsSceneMotif.DESERT_STARS_WELL -> MotifPalette(
            skyColors = listOf(Color(0xFF172B4B), Color(0xFF35587B), Color(0xFFC3985B)),
            glowColor = Color(0xFFFFE59E),
            mistColor = Color(0xFFF3D49B),
            sunX = 0.78f,
            sunY = 0.22f
        )
        KidsSceneMotif.STARLIGHT_SANCTUARY,
        KidsSceneMotif.MAKKAH_NIGHT_HIJRAH,
        KidsSceneMotif.MOSQUE_CRESCENT_NIGHT -> MotifPalette(
            skyColors = listOf(Color(0xFF142744), Color(0xFF284F6D), Color(0xFF7CA4A0)),
            glowColor = Color(0xFFFFF1B8),
            mistColor = Color(0xFF9AC6C4),
            sunX = 0.24f,
            sunY = 0.22f
        )
        KidsSceneMotif.WHALE_DEEP_SEA,
        KidsSceneMotif.OCEAN_ARK,
        KidsSceneMotif.TWO_SEAS_CONFLUENCE -> MotifPalette(
            skyColors = listOf(Color(0xFF7AC2D4), Color(0xFF2B7A9B), Color(0xFF134157)),
            glowColor = Color(0xFFFFF2C2),
            mistColor = Color(0xFFBBE8F2),
            sunX = 0.62f,
            sunY = 0.22f
        )
        KidsSceneMotif.PALM_OASIS_SPRING,
        KidsSceneMotif.HOOPOE_GARDEN,
        KidsSceneMotif.CLOUD_RAIN_GARDEN,
        KidsSceneMotif.TWO_GARDENS_VINEYARD -> MotifPalette(
            skyColors = listOf(Color(0xFFC8ECF6), Color(0xFF98D2B4), Color(0xFF4A9875)),
            glowColor = Color(0xFFFFF7CF),
            mistColor = Color(0xFFE7F9F2),
            sunX = 0.74f,
            sunY = 0.20f
        )
        KidsSceneMotif.THAMUD_ROCK_VALLEY,
        KidsSceneMotif.AD_DESERT_WINDS,
        KidsSceneMotif.MECCA_VALLEY_ELEPHANTS,
        KidsSceneMotif.KIND_SCALES_MARKET -> MotifPalette(
            skyColors = listOf(Color(0xFFFFE2B3), Color(0xFFF0B462), Color(0xFFC98042)),
            glowColor = Color(0xFFFFF3CC),
            mistColor = Color(0xFFFFEBD0),
            sunX = 0.50f,
            sunY = 0.28f
        )
        KidsSceneMotif.IRON_GATES_MOUNTAIN,
        KidsSceneMotif.SINAI_LIGHT_MOUNTAIN,
        KidsSceneMotif.OLIVE_CAVE_DAWN,
        KidsSceneMotif.MOUNTAIN_LIGHT_DAWN -> MotifPalette(
            skyColors = listOf(Color(0xFFFFD8A6), Color(0xFF97C2C7), Color(0xFF396966)),
            glowColor = Color(0xFFFFF0BC),
            mistColor = Color(0xFFE9F2ED),
            sunX = 0.50f,
            sunY = 0.38f
        )
    }
}

private fun DrawScope.drawCrescent(center: Offset, radius: Float, skyMask: Color, moonColor: Color) {
    drawCircle(color = moonColor, radius = radius, center = center)
    drawCircle(color = skyMask, radius = radius * 0.84f, center = Offset(center.x + radius * 0.28f, center.y - radius * 0.12f))
}

private fun DrawScope.drawBirdSilhouette(center: Offset, wingSpan: Float, color: Color) {
    drawLine(color, Offset(center.x - wingSpan, center.y - wingSpan * 0.28f), center, strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawLine(color, center, Offset(center.x + wingSpan, center.y - wingSpan * 0.28f), strokeWidth = 3.2f, cap = StrokeCap.Round)
}

private fun DrawScope.drawStarsScattered(w: Float, h: Float) {
    val stars = listOf(
        0.16f to 0.20f, 0.28f to 0.14f, 0.42f to 0.24f,
        0.56f to 0.15f, 0.65f to 0.29f, 0.85f to 0.18f
    )
    stars.forEachIndexed { idx, (sx, sy) ->
        drawCircle(
            color = Color(0xFFFFF5C7).copy(alpha = 0.88f),
            radius = if (idx % 2 == 0) 4.2f else 2.8f,
            center = Offset(w * sx, h * sy)
        )
    }
}

private fun DrawScope.drawConstellationEleven(w: Float, h: Float) {
    val stars = listOf(
        0.12f to 0.16f, 0.20f to 0.22f, 0.28f to 0.14f, 0.36f to 0.25f,
        0.44f to 0.18f, 0.52f to 0.13f, 0.59f to 0.24f, 0.66f to 0.16f,
        0.72f to 0.30f, 0.86f to 0.17f, 0.90f to 0.28f
    )
    stars.forEachIndexed { idx, (sx, sy) ->
        drawCircle(
            color = Color(0xFFFFF4BD).copy(alpha = 0.94f),
            radius = if (idx % 3 == 0) 4.5f else 3f,
            center = Offset(w * sx, h * sy)
        )
    }
}

private fun DrawScope.drawBotanicalCanopy(cx: Float, cy: Float, radius: Float, color: Color) {
    drawCircle(color = color, radius = radius, center = Offset(cx, cy))
    drawCircle(color = color.copy(alpha = 0.88f), radius = radius * 0.78f, center = Offset(cx - radius * 0.65f, cy + radius * 0.18f))
    drawCircle(color = color.copy(alpha = 0.92f), radius = radius * 0.72f, center = Offset(cx + radius * 0.62f, cy + radius * 0.16f))
}

@Composable
fun KidsArtworkZoomDialog(
    asset: KidsIllustrationAsset,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 3.5f)
        offset = if (scale > 1.02f) offset + panChange else Offset.Zero
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.92f),
            modifier = Modifier
                .fillMaxSize()
                .testTag("kids_zoom_dialog")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.2f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.2f
                                    }
                                }
                            )
                        }
                        .transformable(state = transformState)
                ) {
                    KidsArtworkView(
                        asset = asset,
                        targetWidthPx = 1080,
                        targetHeightPx = 1080,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .testTag("kids_zoom_close_btn")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق التكبير", tint = Color.White)
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFFFD873),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            "${asset.captionAr} • اضغط مرتين للتكبير",
                            color = Color.White,
                            fontFamily = CairoFont,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
