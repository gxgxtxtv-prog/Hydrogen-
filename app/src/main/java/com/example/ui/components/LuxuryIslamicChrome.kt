package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.LocalSanctuaryBorderColors
import com.example.ui.theme.SanctuaryBorderColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Architectural geometric star-rosette watermark etched delicately into VIP sanctuary cards.
 */
fun Modifier.islamicGeometricWatermark(
    accentColor: Color,
    lineAlpha: Float = 0.08f
): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val cx = w * 0.14f
    val cy = h * 0.30f
    val outerR = (minOf(w, h) * 0.54f).coerceAtLeast(36f)
    val innerR = outerR * 0.72f
    val coreR = outerR * 0.36f

    val starPath = Path()
    val innerStarPath = Path()
    val points = 16
    for (i in 0..points) {
        val angle1 = (i * 2.0 * PI / points)
        val r1 = if (i % 2 == 0) outerR else innerR
        val x1 = cx + (r1 * cos(angle1)).toFloat()
        val y1 = cy + (r1 * sin(angle1)).toFloat()
        if (i == 0) starPath.moveTo(x1, y1) else starPath.lineTo(x1, y1)

        val angle2 = angle1 + (PI / points)
        val r2 = if (i % 2 == 0) innerR * 0.90f else coreR
        val x2 = cx + (r2 * cos(angle2)).toFloat()
        val y2 = cy + (r2 * sin(angle2)).toFloat()
        if (i == 0) innerStarPath.moveTo(x2, y2) else innerStarPath.lineTo(x2, y2)
    }
    starPath.close()
    innerStarPath.close()

    val glowBrush = Brush.radialGradient(
        colors = listOf(
            accentColor.copy(alpha = lineAlpha * 1.4f),
            Color.Transparent
        ),
        center = Offset(cx, cy),
        radius = outerR * 1.5f
    )

    onDrawBehind {
        drawCircle(brush = glowBrush, radius = outerR * 1.5f, center = Offset(cx, cy))
        drawCircle(
            color = accentColor.copy(alpha = lineAlpha * 0.65f),
            radius = outerR * 0.88f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.0f)
        )
        drawPath(
            path = starPath,
            color = accentColor.copy(alpha = lineAlpha),
            style = Stroke(width = 1.1f)
        )
        drawPath(
            path = innerStarPath,
            color = accentColor.copy(alpha = lineAlpha * 0.7f),
            style = Stroke(width = 0.9f)
        )
    }
}

/**
 * Precision milled hairline specular border calibrated for Alabaster daylight and Midnight/AMOLED obsidian.
 * Implemented as a ModifierNodeElement (DrawModifierNode + CompositionLocalConsumerModifierNode) to
 * completely avoid Modifier.composed sub-composition overhead across lists and navigation transitions.
 */
fun Modifier.luxurySpecularBorder(
    cornerRadius: Dp = 20.dp,
    emphasis: Float = 1f
): Modifier = this then LuxurySpecularBorderElement(cornerRadius = cornerRadius, emphasis = emphasis)

private data class LuxurySpecularBorderElement(
    val cornerRadius: Dp,
    val emphasis: Float
) : ModifierNodeElement<LuxurySpecularBorderNode>() {
    override fun create(): LuxurySpecularBorderNode = LuxurySpecularBorderNode(cornerRadius, emphasis)

    override fun update(node: LuxurySpecularBorderNode) {
        node.updateParams(cornerRadius, emphasis)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "luxurySpecularBorder"
        properties["cornerRadius"] = cornerRadius
        properties["emphasis"] = emphasis
    }
}

private class LuxurySpecularBorderNode(
    private var cornerRadius: Dp,
    private var emphasis: Float
) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {

    private var cachedSize: Size = Size.Unspecified
    private var cachedColors: SanctuaryBorderColors? = null
    private var cachedBrush: Brush? = null
    private var cachedStrokeWidthPx: Float = 0f
    private var cachedCornerRadiusPx: Float = 0f

    fun updateParams(newCornerRadius: Dp, newEmphasis: Float) {
        if (cornerRadius != newCornerRadius || emphasis != newEmphasis) {
            cornerRadius = newCornerRadius
            emphasis = newEmphasis
            cachedBrush = null
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val colors = currentValueOf(LocalSanctuaryBorderColors)
        if (cachedBrush == null || cachedSize != size || cachedColors != colors) {
            cachedSize = size
            cachedColors = colors
            val isAmoled = colors.isAmoled
            cachedStrokeWidthPx = (if (isAmoled) 0.95.dp else 0.75.dp).toPx()
            cachedCornerRadiusPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
            val startAlpha = ((if (isAmoled) 0.56f else 0.36f) * emphasis).coerceIn(0.12f, 0.90f)
            val midAlpha = ((if (isAmoled) 0.38f else 0.30f) * emphasis).coerceIn(0.10f, 0.75f)
            val endAlpha = ((if (isAmoled) 0.48f else 0.32f) * emphasis).coerceIn(0.12f, 0.90f)
            cachedBrush = Brush.linearGradient(
                colors = listOf(
                    colors.gold.copy(alpha = startAlpha),
                    colors.outline.copy(alpha = midAlpha),
                    colors.primary.copy(alpha = endAlpha)
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
        }
        val brush = cachedBrush ?: return
        val halfStroke = cachedStrokeWidthPx / 2f
        val insetWidth = (size.width - cachedStrokeWidthPx).coerceAtLeast(0f)
        val insetHeight = (size.height - cachedStrokeWidthPx).coerceAtLeast(0f)
        val rad = (cachedCornerRadiusPx - halfStroke).coerceAtLeast(0f)
        drawRoundRect(
            brush = brush,
            topLeft = Offset(halfStroke, halfStroke),
            size = Size(insetWidth, insetHeight),
            cornerRadius = CornerRadius(rad, rad),
            style = Stroke(width = cachedStrokeWidthPx)
        )
    }
}

/**
 * Asynchronous, downsampled & memory-cached image renderer for heavy bundled hero/cover/illustration drawables,
 * preventing synchronous main-thread Bitmap decoding stalls during tab switches and navigation.
 */
@Composable
fun SanctuaryAsyncDrawableImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alpha: Float = 1f,
    alignment: Alignment = Alignment.Center,
    targetWidthPx: Int = 0,
    targetHeightPx: Int = 0
) {
    val context = LocalContext.current
    val request = remember(resId, context, targetWidthPx, targetHeightPx) {
        ImageRequest.Builder(context)
            .data(resId)
            .allowRgb565(true)
            .precision(coil.size.Precision.INEXACT)
            .crossfade(false)
            .apply {
                if (targetWidthPx > 0 && targetHeightPx > 0) {
                    size(targetWidthPx, targetHeightPx)
                }
            }
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        alpha = alpha,
        alignment = alignment
    )
}

/**
 * Signature Astrolabe Horizon Prayer Gauge — renders an astronomical horizon arc with calibrated
 * interval ticks, start/end horizon anchors, and an illuminated marker showing exact window progression.
 */
@Composable
fun CelestialPrayerArc(
    progress: Float,
    trackColor: Color,
    activeBrushColor: Color,
    orbColor: Color,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0.02f, 0.98f)
    Canvas(modifier = modifier.fillMaxWidth().height(58.dp)) {
        val strokePx = 3.2.dp.toPx()
        val padH = 16.dp.toPx()
        val arcWidth = size.width - padH * 2f
        val arcHeight = size.height * 1.48f
        val topLeft = Offset(padH, 10.dp.toPx())
        val arcSize = Size(arcWidth, arcHeight)
        val centerX = topLeft.x + arcSize.width / 2f
        val centerY = topLeft.y + arcSize.height / 2f
        val rx = arcSize.width / 2f
        val ry = arcSize.height / 2f

        // Background horizon arc
        drawArc(
            color = trackColor.copy(alpha = 0.24f),
            startAngle = 195f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )

        // Subtle 6-segment horizon interval notches (every 25° along the 150° sweep)
        for (tick in 0..6) {
            val tickFraction = tick / 6f
            val deg = 195.0 + 150.0 * tickFraction
            val rad = Math.toRadians(deg)
            val cosA = cos(rad).toFloat()
            val sinA = sin(rad).toFloat()
            val innerOffset = if (tick == 0 || tick == 3 || tick == 6) 6.dp.toPx() else 3.5.dp.toPx()
            val xOuter = centerX + (rx + 1.dp.toPx()) * cosA
            val yOuter = centerY + (ry + 1.dp.toPx()) * sinA
            val xInner = centerX + (rx - innerOffset) * cosA
            val yInner = centerY + (ry - innerOffset) * sinA
            val isElapsed = tickFraction <= clamped
            drawLine(
                color = if (isElapsed) activeBrushColor.copy(alpha = 0.72f) else trackColor.copy(alpha = 0.30f),
                start = Offset(xOuter, yOuter),
                end = Offset(xInner, yInner),
                strokeWidth = if (tick == 0 || tick == 3 || tick == 6) 1.8.dp.toPx() else 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Active elapsed path
        drawArc(
            color = activeBrushColor,
            startAngle = 195f,
            sweepAngle = 150f * clamped,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx * 1.2f, cap = StrokeCap.Round)
        )

        // Compute glowing celestial marker coordinates on ellipse
        val thetaDeg = 195.0 + 150.0 * clamped
        val thetaRad = Math.toRadians(thetaDeg)
        val cx = centerX + rx * cos(thetaRad).toFloat()
        val cy = centerY + ry * sin(thetaRad).toFloat()

        // Outer halo
        drawCircle(
            color = orbColor.copy(alpha = 0.28f),
            radius = 9.dp.toPx(),
            center = Offset(cx, cy)
        )
        // Bright celestial core
        drawCircle(
            color = orbColor,
            radius = 4.8.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}
