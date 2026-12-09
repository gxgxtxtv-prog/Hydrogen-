package com.example.domain

import android.graphics.Bitmap
import kotlin.math.max
import kotlin.math.min

/**
 * Calibrated normalized [0f..1f] inner text frame of a Mushaf page scan, excluding any
 * outer paper padding and ornamental borders (crucial for Dar Al-Maarifah Tajweed vs Madani HD).
 */
data class MushafTextFrame(
    val left: Float,
    val right: Float,
    val top: Float,
    val bottom: Float
)

object MushafFrameDetector {

    fun defaultFrameFor(pageNumber: Int, edition: MushafEdition): MushafTextFrame {
        val isOpening = pageNumber <= 2
        return when (edition) {
            MushafEdition.TAJWEED_COLOR -> if (isOpening) {
                // Dar Al-Maarifah ornate wide floral frame around Al-Fatihah / start of Al-Baqarah
                MushafTextFrame(left = 0.258f, right = 0.742f, top = 0.296f, bottom = 0.775f)
            } else {
                MushafTextFrame(left = 0.106f, right = 0.894f, top = 0.088f, bottom = 0.908f)
            }
            MushafEdition.MADANI_HD -> if (isOpening) {
                MushafTextFrame(left = 0.165f, right = 0.835f, top = 0.305f, bottom = 0.768f)
            } else {
                MushafTextFrame(left = 0.068f, right = 0.932f, top = 0.064f, bottom = 0.934f)
            }
        }
    }

    /**
     * Scans the actual decoded Mushaf page bitmap to detect where the ornate colorful/line border
     * ends and the inner crisp reading area begins, making Muallim word tracking edition-accurate
     * across both Tajweed and Madani scans regardless of CDN aspect ratio.
     */
    fun detectFromBitmap(
        bitmap: Bitmap,
        pageNumber: Int,
        edition: MushafEdition
    ): MushafTextFrame {
        val fallback = defaultFrameFor(pageNumber, edition)
        val w = bitmap.width
        val h = bitmap.height
        if (w < 120 || h < 160) return fallback

        return try {
            val isOpening = pageNumber <= 2
            val isTajweed = edition == MushafEdition.TAJWEED_COLOR

            // Check if image has bright background paper (Tajweed JPG/PNG or Madani white-paper PNG)
            val centerPixel = bitmap.getPixel(w / 2, h / 2)
            val centerAlpha = (centerPixel ushr 24) and 0xFF
            if (centerAlpha < 40) {
                // Transparent-background Madani PNG: scan non-transparent ink bounding box!
                return detectTransparentInkFrame(bitmap, isOpening, fallback)
            }

            // Opaque white/cream paper scan (especially Dar Al-Maarifah Tajweed ornate frame!)
            val sampleYs = if (isOpening) {
                listOf((h * 0.42f).toInt(), (h * 0.52f).toInt(), (h * 0.62f).toInt())
            } else {
                listOf((h * 0.30f).toInt(), (h * 0.50f).toInt(), (h * 0.70f).toInt())
            }

            val leftCandidates = mutableListOf<Float>()
            val rightCandidates = mutableListOf<Float>()
            val minBorderStart = if (isTajweed) 0.04f else 0.02f
            val maxBorderEnd = if (isOpening) 0.36f else 0.22f

            for (y in sampleYs) {
                val borderLeftEnd = findOrnateBorderInnerEdge(bitmap, y, fromLeft = true, minBorderStart, maxBorderEnd)
                if (borderLeftEnd != null) leftCandidates.add(borderLeftEnd)

                val borderRightEnd = findOrnateBorderInnerEdge(bitmap, y, fromLeft = false, minBorderStart, maxBorderEnd)
                if (borderRightEnd != null) rightCandidates.add(borderRightEnd)
            }

            val detectedLeft = if (leftCandidates.isNotEmpty()) {
                leftCandidates.sorted()[leftCandidates.size / 2] + if (isTajweed) 0.014f else 0.008f
            } else fallback.left

            val detectedRight = if (rightCandidates.isNotEmpty()) {
                rightCandidates.sorted()[rightCandidates.size / 2] - if (isTajweed) 0.014f else 0.008f
            } else fallback.right

            // Validate sanity before replacing calibrated fallback
            val validWidth = (detectedRight - detectedLeft) in 0.36f..0.90f
            MushafTextFrame(
                left = if (validWidth) detectedLeft.coerceIn(0.04f, 0.35f) else fallback.left,
                right = if (validWidth) detectedRight.coerceIn(0.65f, 0.96f) else fallback.right,
                top = fallback.top,
                bottom = fallback.bottom
            )
        } catch (_: Exception) {
            fallback
        }
    }

    private fun findOrnateBorderInnerEdge(
        bitmap: Bitmap,
        y: Int,
        fromLeft: Boolean,
        minStartFrac: Float,
        maxEndFrac: Float
    ): Float? {
        val w = bitmap.width
        val step = max(1, w / 400)
        val startX = (w * minStartFrac).toInt()
        val endX = (w * maxEndFrac).toInt()

        var seenBorderInk = false
        var cleanPaperRun = 0
        val requiredCleanPixels = max(6, (w * 0.016f).toInt())

        var offset = startX
        while (offset <= endX) {
            val x = if (fromLeft) offset else (w - 1 - offset)
            val px = bitmap.getPixel(x, y)
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val maxC = max(r, max(g, b))
            val minC = min(r, min(g, b))
            val isBorderPixel = (maxC - minC > 24) || (minC < 200)

            if (isBorderPixel) {
                seenBorderInk = true
                cleanPaperRun = 0
            } else if (seenBorderInk) {
                cleanPaperRun += step
                if (cleanPaperRun >= requiredCleanPixels) {
                    val innerX = if (fromLeft) x - cleanPaperRun else x + cleanPaperRun
                    return innerX.toFloat() / w.toFloat()
                }
            }
            offset += step
        }
        return null
    }

    private fun detectTransparentInkFrame(
        bitmap: Bitmap,
        isOpening: Boolean,
        fallback: MushafTextFrame
    ): MushafTextFrame {
        val w = bitmap.width
        val h = bitmap.height
        val stepX = max(2, w / 260)
        val stepY = max(2, h / 320)
        var minX = w
        var maxX = 0
        val yStart = (h * (if (isOpening) 0.28f else 0.05f)).toInt()
        val yEnd = (h * (if (isOpening) 0.80f else 0.95f)).toInt()
        var y = yStart
        while (y < yEnd) {
            var x = (w * 0.03f).toInt()
            val xLimit = (w * 0.97f).toInt()
            while (x < xLimit) {
                val alpha = (bitmap.getPixel(x, y) ushr 24) and 0xFF
                if (alpha > 45) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                }
                x += stepX
            }
            y += stepY
        }
        if (maxX <= minX + w * 0.35f) return fallback
        return MushafTextFrame(
            left = (minX.toFloat() / w.toFloat()).coerceIn(0.04f, 0.32f),
            right = (maxX.toFloat() / w.toFloat()).coerceIn(0.68f, 0.96f),
            top = fallback.top,
            bottom = fallback.bottom
        )
    }
}
