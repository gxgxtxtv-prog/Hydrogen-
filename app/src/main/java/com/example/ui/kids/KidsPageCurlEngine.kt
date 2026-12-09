package com.example.ui.kids

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import com.example.ui.components.rememberReducedMotionEnabled
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

enum class CurlTurnDirection {
    NONE,
    NEXT_RTL,
    PREV_RTL
}

@Immutable
data class CurlAxisPoints(
    val topFoldX: Float,
    val midFoldX: Float,
    val bottomFoldX: Float,
    val flapWidth: Float,
    val shadowWidth: Float,
    val flapStrength: Float
)

/**
 * Pure deterministic math engine for RTL physical paper page curl physics,
 * drag threshold commit/cancel evaluation, and conical fold axis geometry.
 */
object CurlPhysicsCalculator {
    const val COMMIT_PROGRESS_THRESHOLD = 0.28f
    const val FLING_VELOCITY_THRESHOLD_PX = 480f
    const val MIN_PROGRESS_FOR_FLING = 0.04f

    fun shouldCommitTurn(
        direction: CurlTurnDirection,
        progress: Float,
        velocityX: Float
    ): Boolean = when (direction) {
        CurlTurnDirection.NEXT_RTL -> {
            progress >= COMMIT_PROGRESS_THRESHOLD ||
                (progress >= MIN_PROGRESS_FOR_FLING && velocityX <= -FLING_VELOCITY_THRESHOLD_PX)
        }

        CurlTurnDirection.PREV_RTL -> {
            progress >= COMMIT_PROGRESS_THRESHOLD ||
                (progress >= MIN_PROGRESS_FOR_FLING && velocityX >= FLING_VELOCITY_THRESHOLD_PX)
        }

        CurlTurnDirection.NONE -> false
    }

    fun computeDragProgress(
        direction: CurlTurnDirection,
        accumulatedDx: Float,
        containerWidthPx: Float
    ): Float {
        if (containerWidthPx <= 1f) return 0f
        val effectiveWidth = (containerWidthPx * 0.85f).coerceAtLeast(1f)
        return when (direction) {
            CurlTurnDirection.NEXT_RTL -> (-accumulatedDx / effectiveWidth).coerceIn(0f, 1f)
            CurlTurnDirection.PREV_RTL -> (accumulatedDx / effectiveWidth).coerceIn(0f, 1f)
            CurlTurnDirection.NONE -> 0f
        }
    }

    fun computeFoldAxis(
        width: Float,
        touchYFraction: Float,
        progress: Float,
        direction: CurlTurnDirection
    ): CurlAxisPoints {
        val p = progress.coerceIn(0f, 1f)
        val clampedY = touchYFraction.coerceIn(0.15f, 0.85f)
        val arch = sin(p * PI.toFloat()).coerceIn(0f, 1f)
        val slantSign = (clampedY - 0.5f) * 2f
        val slant = width * 0.20f * arch * slantSign

        val baseX = when (direction) {
            CurlTurnDirection.NEXT_RTL -> width * (1f - p)
            CurlTurnDirection.PREV_RTL -> width * p
            CurlTurnDirection.NONE -> width
        }

        val topX = when (direction) {
            CurlTurnDirection.NEXT_RTL -> baseX + slant * 0.65f
            CurlTurnDirection.PREV_RTL -> baseX - slant * 0.65f
            CurlTurnDirection.NONE -> width
        }
        val bottomX = when (direction) {
            CurlTurnDirection.NEXT_RTL -> baseX - slant * 0.65f
            CurlTurnDirection.PREV_RTL -> baseX + slant * 0.65f
            CurlTurnDirection.NONE -> width
        }
        val midBow = when (direction) {
            CurlTurnDirection.NEXT_RTL -> -width * 0.045f * arch
            CurlTurnDirection.PREV_RTL -> width * 0.045f * arch
            CurlTurnDirection.NONE -> 0f
        }

        return CurlAxisPoints(
            topFoldX = topX,
            midFoldX = ((topX + bottomX) * 0.5f) + midBow,
            bottomFoldX = bottomX,
            flapWidth = (width * 0.22f * arch).coerceAtLeast(0f),
            shadowWidth = (width * 0.14f * arch).coerceAtLeast(0f),
            flapStrength = arch
        )
    }

    /**
     * Populates pre-allocated [Path] instances in place without allocating on the draw thread.
     */
    fun populateCurlPaths(
        width: Float,
        height: Float,
        axis: CurlAxisPoints,
        direction: CurlTurnDirection,
        outTopSheetClip: Path,
        outBackFlap: Path,
        outShadowBand: Path
    ) {
        outTopSheetClip.reset()
        outBackFlap.reset()
        outShadowBand.reset()

        val cy = height * 0.5f
        when (direction) {
            CurlTurnDirection.NEXT_RTL, CurlTurnDirection.PREV_RTL -> {
                outTopSheetClip.moveTo(0f, 0f)
                outTopSheetClip.lineTo(axis.topFoldX, 0f)
                outTopSheetClip.quadraticTo(axis.midFoldX, cy, axis.bottomFoldX, height)
                outTopSheetClip.lineTo(0f, height)
                outTopSheetClip.close()

                val fTopX = (axis.topFoldX - axis.flapWidth).coerceAtLeast(0f)
                val fMidX = (axis.midFoldX - axis.flapWidth * 1.15f).coerceAtLeast(0f)
                val fBotX = (axis.bottomFoldX - axis.flapWidth).coerceAtLeast(0f)
                outBackFlap.moveTo(axis.topFoldX, 0f)
                outBackFlap.quadraticTo(axis.midFoldX, cy, axis.bottomFoldX, height)
                outBackFlap.lineTo(fBotX, height)
                outBackFlap.quadraticTo(fMidX, cy, fTopX, 0f)
                outBackFlap.close()

                val sTopX = (axis.topFoldX + axis.shadowWidth).coerceAtMost(width)
                val sMidX = (axis.midFoldX + axis.shadowWidth * 1.25f).coerceAtMost(width)
                val sBotX = (axis.bottomFoldX + axis.shadowWidth).coerceAtMost(width)
                outShadowBand.moveTo(axis.topFoldX, 0f)
                outShadowBand.quadraticTo(axis.midFoldX, cy, axis.bottomFoldX, height)
                outShadowBand.lineTo(sBotX, height)
                outShadowBand.quadraticTo(sMidX, cy, sTopX, 0f)
                outShadowBand.close()
            }

            CurlTurnDirection.NONE -> {
                outTopSheetClip.moveTo(0f, 0f)
                outTopSheetClip.lineTo(width, 0f)
                outTopSheetClip.lineTo(width, height)
                outTopSheetClip.lineTo(0f, height)
                outTopSheetClip.close()
            }
        }
    }
}

@Stable
class KidsPageCurlController(
    private val scope: CoroutineScope,
    internal var reducedMotion: Boolean = false
) {
    val progressAnim = Animatable(0f)
    var activeDirection by mutableStateOf(CurlTurnDirection.NONE)
        internal set
    var touchYFraction by mutableFloatStateOf(0.68f)
        internal set
    var isAnimatingTurn by mutableStateOf(false)
        internal set

    fun triggerTurnNext(canTurnNext: Boolean, onCommitNext: () -> Unit) {
        if (!canTurnNext || isAnimatingTurn) return
        if (reducedMotion) {
            onCommitNext()
            return
        }
        scope.launch {
            isAnimatingTurn = true
            try {
                activeDirection = CurlTurnDirection.NEXT_RTL
                touchYFraction = 0.72f
                progressAnim.snapTo(0.02f)
                progressAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                )
                onCommitNext()
            } finally {
                progressAnim.snapTo(0f)
                activeDirection = CurlTurnDirection.NONE
                isAnimatingTurn = false
            }
        }
    }

    fun triggerTurnPrev(canTurnPrev: Boolean, onCommitPrev: () -> Unit) {
        if (!canTurnPrev || isAnimatingTurn) return
        if (reducedMotion) {
            onCommitPrev()
            return
        }
        scope.launch {
            isAnimatingTurn = true
            try {
                activeDirection = CurlTurnDirection.PREV_RTL
                touchYFraction = 0.68f
                progressAnim.snapTo(0.02f)
                progressAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                )
                onCommitPrev()
            } finally {
                progressAnim.snapTo(0f)
                activeDirection = CurlTurnDirection.NONE
                isAnimatingTurn = false
            }
        }
    }

    internal suspend fun settleDrag(
        direction: CurlTurnDirection,
        velocityX: Float,
        onCommitNext: () -> Unit,
        onCommitPrev: () -> Unit
    ) {
        if (direction == CurlTurnDirection.NONE) return
        isAnimatingTurn = true
        try {
            val currentProgress = progressAnim.value
            val commit = CurlPhysicsCalculator.shouldCommitTurn(direction, currentProgress, velocityX)
            if (commit) {
                if (!reducedMotion) {
                    progressAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                    )
                } else {
                    progressAnim.snapTo(1f)
                }
                when (direction) {
                    CurlTurnDirection.NEXT_RTL -> onCommitNext()
                    CurlTurnDirection.PREV_RTL -> onCommitPrev()
                    CurlTurnDirection.NONE -> Unit
                }
            } else {
                if (!reducedMotion) {
                    progressAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                    )
                } else {
                    progressAnim.snapTo(0f)
                }
            }
        } finally {
            progressAnim.snapTo(0f)
            activeDirection = CurlTurnDirection.NONE
            isAnimatingTurn = false
        }
    }
}

@Composable
fun rememberKidsPageCurlController(): KidsPageCurlController {
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotionEnabled()
    return remember(scope, reducedMotion) { KidsPageCurlController(scope, reducedMotion = reducedMotion) }
}

/**
 * Hosts a luxury physical page curl viewport rendering only the active top page and the single
 * revealed adjacent page during active curls. Reads animation state strictly inside the draw
 * phase (`drawWithContent`) so drags & turns cause ZERO per-frame page recompositions or allocations.
 */
@Composable
fun KidsPageCurlBookViewport(
    currentPageIndex: Int,
    maxPageIndex: Int,
    controller: KidsPageCurlController,
    isGestureBlocked: Boolean,
    isDarkPaper: Boolean,
    warmPaper: Boolean,
    onCommitNextPage: () -> Unit,
    onCommitPrevPage: () -> Unit,
    modifier: Modifier = Modifier,
    pageContent: @Composable (pageIndex: Int) -> Unit
) {
    val scope = rememberCoroutineScope()
    val latestCurrent by rememberUpdatedState(currentPageIndex)
    val latestMax by rememberUpdatedState(maxPageIndex)
    val latestBlocked by rememberUpdatedState(isGestureBlocked)
    val latestCommitNext by rememberUpdatedState(onCommitNextPage)
    val latestCommitPrev by rememberUpdatedState(onCommitPrevPage)

    val topClipPath = remember { Path() }
    val backFlapPath = remember { Path() }
    val shadowBandPath = remember { Path() }

    val backPaperColor = when {
        isDarkPaper -> Color(0xFF1E2B2F)
        warmPaper -> Color(0xFFF3E6CA)
        else -> Color(0xFFEBEBF0)
    }
    val foldHighlightColor = if (isDarkPaper) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.65f)
    val edgeStrokeColor = if (isDarkPaper) Color(0xFF425960) else Color(0xFFD5C199)

    // Pre-built unit horizontal brushes (0..1f) scaled via canvas transforms -> 0 per-frame Brush allocations
    val unitShadowBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                Color.Black.copy(alpha = 0.28f),
                Color.Black.copy(alpha = 0.09f),
                Color.Transparent
            ),
            startX = 0f,
            endX = 1f
        )
    }
    val unitFlapHighlightBrush = remember(foldHighlightColor) {
        Brush.horizontalGradient(
            colors = listOf(
                Color.Black.copy(alpha = 0.08f),
                foldHighlightColor,
                Color.Black.copy(alpha = 0.14f)
            ),
            startX = 0f,
            endX = 1f
        )
    }

    LaunchedEffect(currentPageIndex) {
        if (!controller.isAnimatingTurn && controller.progressAnim.value != 0f) {
            controller.progressAnim.snapTo(0f)
            controller.activeDirection = CurlTurnDirection.NONE
        }
    }

    // Boolean derivedStateOf ensures composition only updates when curl starts or ends — never on each frame!
    val isCurling by remember(controller) {
        derivedStateOf {
            controller.activeDirection != CurlTurnDirection.NONE && controller.progressAnim.value > 0.001f
        }
    }
    val activeDir = controller.activeDirection

    Box(
        modifier = modifier.pointerInput(currentPageIndex, maxPageIndex) {
            val touchSlop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (latestBlocked || controller.isAnimatingTurn) return@awaitEachGesture

                var lockedDirection = CurlTurnDirection.NONE
                var totalDx = 0f
                var totalDy = 0f
                var isVerticalScroll = false
                val velocityTracker = VelocityTracker()
                velocityTracker.addPosition(down.uptimeMillis, down.position)

                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        if (lockedDirection != CurlTurnDirection.NONE) {
                            val vx = velocityTracker.calculateVelocity().x
                            val dirSnapshot = lockedDirection
                            scope.launch {
                                controller.settleDrag(
                                    direction = dirSnapshot,
                                    velocityX = vx,
                                    onCommitNext = latestCommitNext,
                                    onCommitPrev = latestCommitPrev
                                )
                            }
                        }
                        break
                    }

                    val delta = change.positionChange()
                    totalDx += delta.x
                    totalDy += delta.y
                    velocityTracker.addPosition(change.uptimeMillis, change.position)

                    if (lockedDirection == CurlTurnDirection.NONE && !isVerticalScroll) {
                        val absDx = abs(totalDx)
                        val absDy = abs(totalDy)
                        if (absDy > touchSlop && absDy > absDx * 1.15f) {
                            isVerticalScroll = true
                        } else if (absDx > touchSlop && absDx > absDy * 1.1f) {
                            val candidate = if (totalDx < 0f) {
                                if (latestCurrent < latestMax) CurlTurnDirection.NEXT_RTL else CurlTurnDirection.NONE
                            } else {
                                if (latestCurrent > 0) CurlTurnDirection.PREV_RTL else CurlTurnDirection.NONE
                            }
                            if (candidate != CurlTurnDirection.NONE) {
                                lockedDirection = candidate
                                controller.activeDirection = candidate
                                controller.touchYFraction = (change.position.y / size.height.coerceAtLeast(1))
                                    .coerceIn(0.18f, 0.82f)
                            } else {
                                break
                            }
                        }
                    }

                    if (lockedDirection != CurlTurnDirection.NONE) {
                        change.consume()
                        val dragProgress = CurlPhysicsCalculator.computeDragProgress(
                            direction = lockedDirection,
                            accumulatedDx = totalDx,
                            containerWidthPx = size.width.toFloat()
                        )
                        controller.touchYFraction = (change.position.y / size.height.coerceAtLeast(1))
                            .coerceIn(0.18f, 0.82f)
                        scope.launch {
                            controller.progressAnim.snapTo(dragProgress)
                        }
                    }
                }
            }
        }
    ) {
        val basePageIndex = if (isCurling && activeDir == CurlTurnDirection.NEXT_RTL) {
            (currentPageIndex + 1).coerceAtMost(maxPageIndex)
        } else {
            currentPageIndex
        }

        Box(modifier = Modifier.fillMaxSize()) {
            pageContent(basePageIndex)
        }

        if (isCurling) {
            val topSheetIndex = when (activeDir) {
                CurlTurnDirection.NEXT_RTL -> currentPageIndex
                CurlTurnDirection.PREV_RTL -> (currentPageIndex - 1).coerceAtLeast(0)
                CurlTurnDirection.NONE -> currentPageIndex
            }

            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val progress = controller.progressAnim.value
                        val dir = controller.activeDirection
                        if (dir == CurlTurnDirection.NONE || progress <= 0.001f) return@drawWithContent
                        val axis = CurlPhysicsCalculator.computeFoldAxis(
                            width = size.width,
                            touchYFraction = controller.touchYFraction,
                            progress = progress,
                            direction = dir
                        )
                        CurlPhysicsCalculator.populateCurlPaths(
                            width = size.width,
                            height = size.height,
                            axis = axis,
                            direction = dir,
                            outTopSheetClip = topClipPath,
                            outBackFlap = backFlapPath,
                            outShadowBand = shadowBandPath
                        )
                        val shadowStart = minOf(axis.topFoldX, axis.bottomFoldX)
                        val shadowW = axis.shadowWidth.coerceAtLeast(1f)
                        clipPath(shadowBandPath) {
                            withTransform({
                                translate(left = shadowStart, top = 0f)
                                scale(scaleX = shadowW, scaleY = 1f, pivot = Offset.Zero)
                            }) {
                                drawRect(
                                    brush = unitShadowBrush,
                                    topLeft = Offset.Zero,
                                    size = Size(1f, size.height),
                                    alpha = axis.flapStrength
                                )
                            }
                        }
                    }
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val progress = controller.progressAnim.value
                        val dir = controller.activeDirection
                        if (dir == CurlTurnDirection.NONE || progress <= 0.001f) {
                            this@drawWithContent.drawContent()
                            return@drawWithContent
                        }
                        val axis = CurlPhysicsCalculator.computeFoldAxis(
                            width = size.width,
                            touchYFraction = controller.touchYFraction,
                            progress = progress,
                            direction = dir
                        )
                        CurlPhysicsCalculator.populateCurlPaths(
                            width = size.width,
                            height = size.height,
                            axis = axis,
                            direction = dir,
                            outTopSheetClip = topClipPath,
                            outBackFlap = backFlapPath,
                            outShadowBand = shadowBandPath
                        )

                        clipPath(topClipPath) {
                            this@drawWithContent.drawContent()
                        }

                        if (axis.flapWidth > 2f) {
                            val flapLeft = (minOf(axis.topFoldX, axis.bottomFoldX) - axis.flapWidth).coerceAtLeast(0f)
                            val flapRight = maxOf(axis.topFoldX, axis.bottomFoldX).coerceAtLeast(flapLeft + 1f)
                            val flapW = (flapRight - flapLeft).coerceAtLeast(1f)

                            drawPath(
                                path = backFlapPath,
                                color = backPaperColor
                            )
                            clipPath(backFlapPath) {
                                withTransform({
                                    translate(left = flapLeft, top = 0f)
                                    scale(scaleX = flapW, scaleY = 1f, pivot = Offset.Zero)
                                }) {
                                    drawRect(
                                        brush = unitFlapHighlightBrush,
                                        topLeft = Offset.Zero,
                                        size = Size(1f, size.height),
                                        alpha = axis.flapStrength.coerceIn(0.25f, 1f)
                                    )
                                }
                            }
                            drawPath(
                                path = backFlapPath,
                                color = edgeStrokeColor.copy(alpha = 0.72f),
                                style = Stroke(width = 1.6f)
                            )
                        }
                    }
            ) {
                pageContent(topSheetIndex)
            }
        }
    }
}
