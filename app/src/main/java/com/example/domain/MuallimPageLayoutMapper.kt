package com.example.domain

import com.example.data.MushafAyahEntity
import com.example.data.remote.QuranComVerseDto
import com.example.data.remote.QuranComWordDto

/**
 * Normalized bounding span for a portion of an Ayah on a single line of the Illustrated Mushaf page.
 * All coordinates are normalized [0f..1f] relative to the rendered Mushaf image bounds.
 */
data class MushafLineHighlightBox(
    val surahId: Int,
    val ayahNumber: Int,
    val globalAyahId: Int,
    val lineNumber: Int,
    val leftFraction: Float,
    val rightFraction: Float,
    val topFraction: Float,
    val bottomFraction: Float
)

/**
 * Normalized bounding box for a single Arabic Quran word inside the Mushaf image,
 * ordered sequentially in recitation order (0..N-1) with normalized timeline fractions [0f..1f]
 * so highlighting advances word-by-word and letter-by-letter in RTL.
 */
data class MushafWordHighlightBox(
    val surahId: Int,
    val ayahNumber: Int,
    val globalAyahId: Int,
    val wordIndex: Int, // 0-based index within the Ayah
    val textUthmani: String,
    val lineNumber: Int,
    val leftFraction: Float,
    val rightFraction: Float,
    val topFraction: Float,
    val bottomFraction: Float,
    val timelineStartFraction: Float,
    val timelineEndFraction: Float
)

data class WordTimelineCursor(
    val activeWordIndex: Int,
    val activeWordCharProgress: Float, // 0f..1f within the active word (RTL right->left)
    val totalAyahFraction: Float
)

data class MushafPageHighlightMap(
    val pageNumber: Int,
    val edition: MushafEdition,
    val boxesByKey: Map<String, List<MushafLineHighlightBox>>,
    val wordBoxesByKey: Map<String, List<MushafWordHighlightBox>>,
    val orderedKeys: List<String>
) {
    fun boxesForAyah(surahId: Int, ayahNumber: Int): List<MushafLineHighlightBox> =
        boxesByKey["$surahId:$ayahNumber"].orEmpty()

    fun wordBoxesForAyah(surahId: Int, ayahNumber: Int): List<MushafWordHighlightBox> =
        wordBoxesByKey["$surahId:$ayahNumber"].orEmpty()

    /**
     * Hit-tests a normalized tap point [normX, normY] inside the Mushaf image bounds and returns
     * the corresponding (surahId, ayahNumber), or null if tapped outside verse bands.
     */
    fun hitTest(normX: Float, normY: Float): Pair<Int, Int>? {
        val allWordBoxes = wordBoxesByKey.values.flatten()
        val exactWord = allWordBoxes.firstOrNull { box ->
            normX in (box.leftFraction - 0.015f)..(box.rightFraction + 0.015f) &&
                normY in (box.topFraction - 0.012f)..(box.bottomFraction + 0.012f)
        }
        if (exactWord != null) return exactWord.surahId to exactWord.ayahNumber

        val allBoxes = boxesByKey.values.flatten()
        val exact = allBoxes.firstOrNull { box ->
            normX in (box.leftFraction - 0.02f)..(box.rightFraction + 0.02f) &&
                normY in (box.topFraction - 0.012f)..(box.bottomFraction + 0.012f)
        }
        if (exact != null) return exact.surahId to exact.ayahNumber

        val sameLine = allBoxes.filter { normY in (it.topFraction - 0.018f)..(it.bottomFraction + 0.018f) }
        val nearest = sameLine.minByOrNull { box ->
            val cx = (box.leftFraction + box.rightFraction) / 2f
            kotlin.math.abs(normX - cx)
        }
        return nearest?.let { it.surahId to it.ayahNumber }
    }
}

object MuallimPageLayoutMapper {

    /**
     * Computes exact active word index and intra-word letter progress [0f..1f] given:
     * - current ExoPlayer playback position & duration (ms)
     * - optional Quran.com word segments `[word_pos_1_based, start_ms, end_ms]`
     * - fallback phonetic-weighted `wordBoxes` timeline
     */
    fun resolveWordCursor(
        positionMs: Long,
        durationMs: Long,
        wordBoxes: List<MushafWordHighlightBox>,
        segments: List<List<Double>> = emptyList()
    ): WordTimelineCursor {
        if (wordBoxes.isEmpty()) {
            val f = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
            return WordTimelineCursor(0, f, f)
        }

        // 1. Prefer real word-level audio segment timestamps when available from Quran.com API
        if (segments.isNotEmpty()) {
            val validSegs = segments.mapNotNull { row ->
                val wPos = row.getOrNull(0)?.toInt() ?: return@mapNotNull null
                val startMs = row.getOrNull(1)?.toFloat() ?: return@mapNotNull null
                val endMs = row.getOrNull(2)?.toFloat() ?: return@mapNotNull null
                if (wPos >= 1 && endMs > startMs) Triple(wPos - 1, startMs, endMs) else null
            }
            if (validSegs.isNotEmpty()) {
                val posF = positionMs.toFloat()
                val activeSeg = validSegs.firstOrNull { posF in it.second..it.third }
                    ?: validSegs.lastOrNull { posF >= it.second }
                    ?: validSegs.first()
                val wIdx = activeSeg.first.coerceIn(0, wordBoxes.lastIndex)
                val segSpan = (activeSeg.third - activeSeg.second).coerceAtLeast(60f)
                val charProgress = ((posF - activeSeg.second) / segSpan).coerceIn(0f, 1f)
                val totalFrac = if (durationMs > 0L) (posF / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                return WordTimelineCursor(wIdx, charProgress, totalFrac)
            }
        }

        // 2. High-precision phonetic-weighted envelope against ExoPlayer position/duration
        val totalDuration = durationMs.coerceAtLeast(1L).toFloat()
        val leadTrimMs = if (totalDuration > 900f) 110f else 0f
        val tailTrimMs = if (totalDuration > 900f) 180f else 0f
        val effectiveDuration = (totalDuration - leadTrimMs - tailTrimMs).coerceAtLeast(totalDuration * 0.65f)
        val fraction = ((positionMs.toFloat() - leadTrimMs) / effectiveDuration).coerceIn(0f, 1f)

        val idx = wordBoxes.indexOfFirst {
            fraction in it.timelineStartFraction..it.timelineEndFraction
        }.let { found ->
            when {
                found >= 0 -> found
                fraction >= 1f -> wordBoxes.lastIndex
                else -> 0
            }
        }
        val box = wordBoxes[idx]
        val span = (box.timelineEndFraction - box.timelineStartFraction).coerceAtLeast(0.01f)
        val charProg = ((fraction - box.timelineStartFraction) / span).coerceIn(0f, 1f)
        return WordTimelineCursor(idx, charProg, fraction)
    }

    /**
     * Maps Quran.com v4 word-level `line_number` items onto the exact Mushaf edition frame
     * (Madani HD vs Color-Coded Dar Al-Maarifah Tajweed) and computes per-word bounding boxes.
     */
    fun mapFromQuranComVerses(
        pageNumber: Int,
        verses: List<QuranComVerseDto>,
        pageAyahs: List<MushafAyahEntity>,
        edition: MushafEdition = MushafEdition.MADANI_HD,
        customFrame: MushafTextFrame? = null
    ): MushafPageHighlightMap {
        val frame = customFrame ?: MushafFrameDetector.defaultFrameFor(pageNumber, edition)
        val ayahLookup = pageAyahs.associateBy { "${it.surahId}:${it.ayahNumber}" }

        // Dar Al-Maarifah Tajweed Edition wraps Al-Fatihah Page 1 differently from King Fahd Madani!
        if (edition == MushafEdition.TAJWEED_COLOR && pageNumber == 1) {
            return buildTajweedFatihahExactMap(frame, verses, pageAyahs)
        }

        val isOpeningDoubleFrame = pageNumber <= 2
        val rawLineNums = verses.flatMap { it.words }
            .filter { it.lineNumber > 0 && (it.pageNumber == 0 || it.pageNumber == pageNumber) }
            .map { it.lineNumber }
        val minLine = if (isOpeningDoubleFrame) (rawLineNums.minOrNull() ?: 2) else 1
        val maxLine = if (isOpeningDoubleFrame) (rawLineNums.maxOrNull() ?: (minLine + 6)) else 15
        val totalLines = if (isOpeningDoubleFrame) {
            (maxLine - minLine + 1).coerceIn(6, 9).toFloat()
        } else {
            15f
        }

        val lineHeight = (frame.bottom - frame.top) / totalLines
        val frameWidth = frame.right - frame.left

        data class WordPlacement(
            val verseKey: String,
            val surahId: Int,
            val ayahNumber: Int,
            val globalAyahId: Int,
            val wordIndexInAyah: Int,
            val textUthmani: String,
            val lineNumber: Int,
            val layoutWeight: Float,
            val phoneticWeight: Float,
            val isVerseEndMarker: Boolean
        )

        val wordsByLine = mutableMapOf<Int, MutableList<WordPlacement>>()
        val orderedKeys = mutableListOf<String>()

        for (verse in verses) {
            val parts = verse.verseKey.split(":")
            val sId = parts.getOrNull(0)?.toIntOrNull() ?: continue
            val aNum = parts.getOrNull(1)?.toIntOrNull() ?: continue
            val key = "$sId:$aNum"
            if (!orderedKeys.contains(key)) orderedKeys.add(key)
            val globalId = ayahLookup[key]?.globalAyahId ?: verse.id

            val pageWords: List<QuranComWordDto> = verse.words.filter {
                it.lineNumber > 0 && (it.pageNumber == 0 || it.pageNumber == pageNumber)
            }
            var speechWordCounter = 0
            pageWords.forEach { w ->
                val isEndMarker = w.charTypeName == "end"
                val wIdx = if (isEndMarker) (speechWordCounter - 1).coerceAtLeast(0) else speechWordCounter++
                val layoutWeight = if (isEndMarker) 2.2f else (w.textUthmani.length.coerceAtLeast(2) + 1.35f)
                val phoneticWeight = if (isEndMarker) 0.1f else estimateArabicPhoneticWeight(w.textUthmani)
                wordsByLine.getOrPut(w.lineNumber) { mutableListOf() }.add(
                    WordPlacement(
                        verseKey = key,
                        surahId = sId,
                        ayahNumber = aNum,
                        globalAyahId = globalId,
                        wordIndexInAyah = wIdx,
                        textUthmani = w.textUthmani,
                        lineNumber = w.lineNumber,
                        layoutWeight = layoutWeight,
                        phoneticWeight = phoneticWeight,
                        isVerseEndMarker = isEndMarker
                    )
                )
            }
        }

        val lineBoxesByKey = mutableMapOf<String, MutableList<MushafLineHighlightBox>>()
        val rawWordBoxesByKey = mutableMapOf<String, MutableList<Pair<WordPlacement, MushafLineHighlightBox>>>()

        // Slight top/bottom vertical trim so highlights sit cleanly on glyph lines without touching neighbor lines
        val verticalInset = lineHeight * 0.10f

        for ((lineNum, placements) in wordsByLine) {
            val totalWeight = placements.sumOf { it.layoutWeight.toDouble() }.toFloat().coerceAtLeast(1f)
            val normalizedLineIndex = if (isOpeningDoubleFrame) {
                (lineNum - minLine).coerceIn(0, (totalLines.toInt() - 1).coerceAtLeast(0))
            } else {
                (lineNum - 1).coerceIn(0, 14)
            }
            val top = frame.top + normalizedLineIndex * lineHeight + verticalInset
            val bottom = (frame.top + (normalizedLineIndex + 1) * lineHeight - verticalInset).coerceAtLeast(top + 0.008f)

            // Center-align short lines on opening pages (like Bismillah or last short line of Al-Fatihah)
            val isCenteredLine = isOpeningDoubleFrame && totalWeight < 28f
            val effectiveLineWidth = if (isCenteredLine) (frameWidth * (totalWeight / 32f).coerceIn(0.42f, 0.94f)) else frameWidth
            val lineRight = if (isCenteredLine) frame.right - (frameWidth - effectiveLineWidth) / 2f else frame.right
            val lineLeft = lineRight - effectiveLineWidth

            var cursorRtl = 0f
            for (p in placements) {
                val startRtl = cursorRtl / totalWeight
                cursorRtl += p.layoutWeight
                val endRtl = cursorRtl / totalWeight
                val wRight = (lineRight - startRtl * effectiveLineWidth).coerceIn(lineLeft, lineRight)
                val wLeft = (lineRight - endRtl * effectiveLineWidth).coerceIn(lineLeft, lineRight)

                if (!p.isVerseEndMarker) {
                    val wordLineRect = MushafLineHighlightBox(
                        surahId = p.surahId,
                        ayahNumber = p.ayahNumber,
                        globalAyahId = p.globalAyahId,
                        lineNumber = lineNum,
                        leftFraction = wLeft,
                        rightFraction = wRight,
                        topFraction = top,
                        bottomFraction = bottom
                    )
                    rawWordBoxesByKey.getOrPut(p.verseKey) { mutableListOf() }.add(p to wordLineRect)
                }
            }

            // Aggregate per-Ayah contiguous spans per line
            var i = 0
            var rtlAgg = 0f
            while (i < placements.size) {
                val curKey = placements[i].verseKey
                val sId = placements[i].surahId
                val aNum = placements[i].ayahNumber
                val gId = placements[i].globalAyahId
                var runWeight = 0f
                while (i < placements.size && placements[i].verseKey == curKey) {
                    runWeight += placements[i].layoutWeight
                    i++
                }
                val startRtl = rtlAgg / totalWeight
                rtlAgg += runWeight
                val endRtl = rtlAgg / totalWeight
                lineBoxesByKey.getOrPut(curKey) { mutableListOf() }.add(
                    MushafLineHighlightBox(
                        surahId = sId,
                        ayahNumber = aNum,
                        globalAyahId = gId,
                        lineNumber = lineNum,
                        leftFraction = (lineRight - endRtl * effectiveLineWidth).coerceIn(lineLeft, lineRight),
                        rightFraction = (lineRight - startRtl * effectiveLineWidth).coerceIn(lineLeft, lineRight),
                        topFraction = top,
                        bottomFraction = bottom
                    )
                )
            }
        }

        // Convert raw word rects into normalized phonetic timelines per Ayah
        val wordBoxesByKey = mutableMapOf<String, List<MushafWordHighlightBox>>()
        for ((key, pairs) in rawWordBoxesByKey) {
            val totalPhonetic = pairs.sumOf { it.first.phoneticWeight.toDouble() }.toFloat().coerceAtLeast(1f)
            var acc = 0f
            wordBoxesByKey[key] = pairs.mapIndexed { idx, (pl, rect) ->
                val tStart = acc / totalPhonetic
                acc += pl.phoneticWeight
                val tEnd = (acc / totalPhonetic).coerceIn(tStart + 0.001f, 1f)
                MushafWordHighlightBox(
                    surahId = pl.surahId,
                    ayahNumber = pl.ayahNumber,
                    globalAyahId = pl.globalAyahId,
                    wordIndex = idx,
                    textUthmani = pl.textUthmani,
                    lineNumber = pl.lineNumber,
                    leftFraction = rect.leftFraction,
                    rightFraction = rect.rightFraction,
                    topFraction = rect.topFraction,
                    bottomFraction = rect.bottomFraction,
                    timelineStartFraction = tStart,
                    timelineEndFraction = tEnd
                )
            }
        }

        return MushafPageHighlightMap(
            pageNumber = pageNumber,
            edition = edition,
            boxesByKey = lineBoxesByKey,
            wordBoxesByKey = wordBoxesByKey,
            orderedKeys = orderedKeys
        )
    }

    /**
     * Dar Al-Maarifah Color-Coded Tajweed Page 1 wraps Al-Fatihah explicitly across 7 ornamental lines
     * (as seen on the printed Dar Al-Maarifah edition: `الرحمن` wraps onto Line 2 and `صراط` wraps onto Line 5).
     */
    private fun buildTajweedFatihahExactMap(
        frame: MushafTextFrame,
        verses: List<QuranComVerseDto>,
        pageAyahs: List<MushafAyahEntity>
    ): MushafPageHighlightMap {
        // Explicit line assignment for each (surah:ayah) word in Dar Al-Maarifah Page 1 (7 lines, 1-based)
        val explicitWordsByLine: Map<Int, List<Pair<Int, String>>> = mapOf(
            1 to listOf(1 to "بِسْمِ", 1 to "اللَّهِ", 1 to "الرَّحْمَٰنِ", 1 to "الرَّحِيمِ"),
            2 to listOf(2 to "الْحَمْدُ", 2 to "لِلَّهِ", 2 to "رَبِّ", 2 to "الْعَالَمِينَ", 3 to "الرَّحْمَٰنِ"),
            3 to listOf(3 to "الرَّحِيمِ", 4 to "مَالِكِ", 4 to "يَوْمِ", 4 to "الدِّينِ"),
            4 to listOf(5 to "إِيَّاكَ", 5 to "نَعْبُدُ", 5 to "وَإِيَّاكَ", 5 to "نَسْتَعِينُ"),
            5 to listOf(6 to "اهْدِنَا", 6 to "الصِّرَاطَ", 6 to "الْمُسْتَقِيمَ", 7 to "صِرَاطَ"),
            6 to listOf(7 to "الَّذِينَ", 7 to "أَنْعَمْتَ", 7 to "عَلَيْهِمْ", 7 to "غَيْرِ", 7 to "الْمَغْضُوبِ"),
            7 to listOf(7 to "عَلَيْهِمْ", 7 to "وَلَا", 7 to "الضَّالِّينَ")
        )
        val globalIds = pageAyahs.associate { it.ayahNumber to it.globalAyahId }
        val lineCount = 7f
        val lineHeight = (frame.bottom - frame.top) / lineCount
        val frameWidth = frame.right - frame.left
        val vInset = lineHeight * 0.11f

        val lineBoxesByKey = mutableMapOf<String, MutableList<MushafLineHighlightBox>>()
        val tempWordPairs = mutableMapOf<String, MutableList<Pair<Float, MushafLineHighlightBox>>>()
        val tempTexts = mutableMapOf<String, MutableList<String>>()

        for ((lineNum, wordList) in explicitWordsByLine) {
            // Reserve ~0.055 width per verse-end rosette on the line for spatial fidelity
            val verseMarkersOnLine = wordList.map { it.first }.distinct().count { a ->
                val isLastOfAyah = explicitWordsByLine.entries
                    .filter { it.key > lineNum }
                    .none { entry -> entry.value.any { it.first == a } }
                isLastOfAyah
            }
            val weights = wordList.map { it.second.length.coerceAtLeast(2) + 1.4f }
            val totalWeight = (weights.sum() + verseMarkersOnLine * 2.2f).coerceAtLeast(1f)
            val isShortLine = lineNum == 1 || lineNum == 7
            val lineW = if (isShortLine) frameWidth * 0.78f else frameWidth
            val lineR = if (isShortLine) frame.right - (frameWidth - lineW) / 2f else frame.right
            val lineL = lineR - lineW
            val top = frame.top + (lineNum - 1) * lineHeight + vInset
            val bottom = (frame.top + lineNum * lineHeight - vInset).coerceAtLeast(top + 0.008f)

            var rtlCursor = 0f
            wordList.forEachIndexed { idx, (ayahNum, wordText) ->
                val wWeight = weights[idx]
                val startRtl = rtlCursor / totalWeight
                rtlCursor += wWeight
                val endRtl = rtlCursor / totalWeight

                val wRight = (lineR - startRtl * lineW).coerceIn(lineL, lineR)
                val wLeft = (lineR - endRtl * lineW).coerceIn(lineL, lineR)
                val key = "1:$ayahNum"
                val gId = globalIds[ayahNum] ?: ayahNum

                val box = MushafLineHighlightBox(
                    surahId = 1,
                    ayahNumber = ayahNum,
                    globalAyahId = gId,
                    lineNumber = lineNum,
                    leftFraction = wLeft,
                    rightFraction = wRight,
                    topFraction = top,
                    bottomFraction = bottom
                )
                lineBoxesByKey.getOrPut(key) { mutableListOf() }.add(box)
                tempWordPairs.getOrPut(key) { mutableListOf() }.add(estimateArabicPhoneticWeight(wordText) to box)
                tempTexts.getOrPut(key) { mutableListOf() }.add(wordText)

                // Account for the Ayah rosette gap right after the last word of that Ayah
                val nextAyahOnLine = wordList.getOrNull(idx + 1)?.first
                val hasMoreBelow = explicitWordsByLine.entries
                    .any { it.key > lineNum && it.value.any { pair -> pair.first == ayahNum } }
                if (nextAyahOnLine != ayahNum && !hasMoreBelow) {
                    rtlCursor += 2.2f
                }
            }
        }

        // Merge consecutive boxes of same ayah on same line for `boxesByKey`
        val mergedLineBoxes = lineBoxesByKey.mapValues { (key, list) ->
            list.groupBy { it.lineNumber }.map { (ln, grp) ->
                MushafLineHighlightBox(
                    surahId = 1,
                    ayahNumber = grp.first().ayahNumber,
                    globalAyahId = grp.first().globalAyahId,
                    lineNumber = ln,
                    leftFraction = grp.minOf { it.leftFraction },
                    rightFraction = grp.maxOf { it.rightFraction },
                    topFraction = grp.minOf { it.topFraction },
                    bottomFraction = grp.maxOf { it.bottomFraction }
                )
            }
        }

        val wordBoxesByKey = mutableMapOf<String, List<MushafWordHighlightBox>>()
        for ((key, pairs) in tempWordPairs) {
            val totalP = pairs.sumOf { it.first.toDouble() }.toFloat().coerceAtLeast(1f)
            val texts = tempTexts[key].orEmpty()
            var acc = 0f
            wordBoxesByKey[key] = pairs.mapIndexed { idx, (pw, rect) ->
                val s = acc / totalP
                acc += pw
                val e = (acc / totalP).coerceIn(s + 0.001f, 1f)
                MushafWordHighlightBox(
                    surahId = rect.surahId,
                    ayahNumber = rect.ayahNumber,
                    globalAyahId = rect.globalAyahId,
                    wordIndex = idx,
                    textUthmani = texts.getOrElse(idx) { "" },
                    lineNumber = rect.lineNumber,
                    leftFraction = rect.leftFraction,
                    rightFraction = rect.rightFraction,
                    topFraction = rect.topFraction,
                    bottomFraction = rect.bottomFraction,
                    timelineStartFraction = s,
                    timelineEndFraction = e
                )
            }
        }

        return MushafPageHighlightMap(
            pageNumber = 1,
            edition = MushafEdition.TAJWEED_COLOR,
            boxesByKey = mergedLineBoxes,
            wordBoxesByKey = wordBoxesByKey,
            orderedKeys = (1..7).map { "1:$it" }
        )
    }

    /**
     * Proportional word-by-word offline fallback map before Quran.com JSON loads,
     * preserving exact per-edition frame coordinates and word-level RTL boxes.
     */
    fun buildOfflineFallbackMap(
        pageNumber: Int,
        pageAyahs: List<MushafAyahEntity>,
        edition: MushafEdition = MushafEdition.MADANI_HD,
        customFrame: MushafTextFrame? = null
    ): MushafPageHighlightMap {
        if (pageAyahs.isEmpty()) {
            return MushafPageHighlightMap(pageNumber, edition, emptyMap(), emptyMap(), emptyList())
        }
        val frame = customFrame ?: MushafFrameDetector.defaultFrameFor(pageNumber, edition)
        if (edition == MushafEdition.TAJWEED_COLOR && pageNumber == 1) {
            return buildTajweedFatihahExactMap(frame, emptyList(), pageAyahs)
        }

        val isOpening = pageNumber <= 2
        val lineCount = if (isOpening) pageAyahs.size.coerceIn(5, 8) else 15
        val totalChars = pageAyahs.sumOf { it.text.length.coerceAtLeast(18) }.coerceAtLeast(1)
        val lineHeight = (frame.bottom - frame.top) / lineCount.toFloat()
        val width = frame.right - frame.left
        val vInset = lineHeight * 0.10f

        val lineBoxes = mutableMapOf<String, MutableList<MushafLineHighlightBox>>()
        val wordBoxes = mutableMapOf<String, List<MushafWordHighlightBox>>()
        val ordered = mutableListOf<String>()

        var consumed = 0f
        for (ayah in pageAyahs) {
            val key = "${ayah.surahId}:${ayah.ayahNumber}"
            ordered.add(key)
            val span = ayah.text.length.coerceAtLeast(18).toFloat() / totalChars.toFloat()
            val startPos = consumed * lineCount
            consumed += span
            val endPos = (consumed * lineCount).coerceAtMost(lineCount.toFloat())

            val firstLine = startPos.toInt().coerceIn(0, lineCount - 1)
            val lastLine = (endPos - 0.001f).toInt().coerceIn(firstLine, lineCount - 1)

            val ayahLineList = mutableListOf<MushafLineHighlightBox>()
            for (ln in firstLine..lastLine) {
                val top = frame.top + ln * lineHeight + vInset
                val bottom = (frame.top + (ln + 1) * lineHeight - vInset).coerceAtLeast(top + 0.008f)
                val lineStartRtl = if (ln == firstLine) (startPos - ln).coerceIn(0f, 0.94f) else 0f
                val lineEndRtl = if (ln == lastLine) (endPos - ln).coerceIn(lineStartRtl + 0.05f, 1f) else 1f
                ayahLineList.add(
                    MushafLineHighlightBox(
                        surahId = ayah.surahId,
                        ayahNumber = ayah.ayahNumber,
                        globalAyahId = ayah.globalAyahId,
                        lineNumber = ln + 1,
                        leftFraction = (frame.right - lineEndRtl * width).coerceIn(frame.left, frame.right),
                        rightFraction = (frame.right - lineStartRtl * width).coerceIn(frame.left, frame.right),
                        topFraction = top,
                        bottomFraction = bottom
                    )
                )
            }
            lineBoxes[key] = ayahLineList

            // Slice line boxes across words of this Ayah proportionally by phonetic weight
            val words = ayah.text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isNotEmpty() && ayahLineList.isNotEmpty()) {
                val totalSpanW = ayahLineList.sumOf { (it.rightFraction - it.leftFraction).toDouble() }.toFloat().coerceAtLeast(0.01f)
                val totalPhonetic = words.sumOf { estimateArabicPhoneticWeight(it).toDouble() }.toFloat().coerceAtLeast(1f)
                var accPhonetic = 0f
                var lineIdx = 0
                var curLineRight = ayahLineList[0].rightFraction
                val builtWords = mutableListOf<MushafWordHighlightBox>()
                words.forEachIndexed { wIdx, wordStr ->
                    val pw = estimateArabicPhoneticWeight(wordStr)
                    val wordSpaceW = (pw / totalPhonetic) * totalSpanW
                    var remainingW = wordSpaceW
                    var assignedBox: MushafLineHighlightBox = ayahLineList[lineIdx]
                    var wordR = curLineRight
                    var wordL = curLineRight
                    while (remainingW > 0.002f && lineIdx < ayahLineList.size) {
                        val seg = ayahLineList[lineIdx]
                        val avail = (curLineRight - seg.leftFraction).coerceAtLeast(0f)
                        if (avail >= remainingW || lineIdx == ayahLineList.lastIndex) {
                            wordR = curLineRight
                            wordL = (curLineRight - remainingW).coerceIn(seg.leftFraction, wordR)
                            assignedBox = seg
                            curLineRight = wordL
                            remainingW = 0f
                        } else {
                            remainingW -= avail
                            lineIdx++
                            if (lineIdx < ayahLineList.size) {
                                curLineRight = ayahLineList[lineIdx].rightFraction
                            }
                        }
                    }
                    val tS = accPhonetic / totalPhonetic
                    accPhonetic += pw
                    val tE = (accPhonetic / totalPhonetic).coerceIn(tS + 0.001f, 1f)
                    builtWords.add(
                        MushafWordHighlightBox(
                            surahId = ayah.surahId,
                            ayahNumber = ayah.ayahNumber,
                            globalAyahId = ayah.globalAyahId,
                            wordIndex = wIdx,
                            textUthmani = wordStr,
                            lineNumber = assignedBox.lineNumber,
                            leftFraction = wordL.coerceAtMost(wordR),
                            rightFraction = wordR,
                            topFraction = assignedBox.topFraction,
                            bottomFraction = assignedBox.bottomFraction,
                            timelineStartFraction = tS,
                            timelineEndFraction = tE
                        )
                    )
                }
                wordBoxes[key] = builtWords
            }
        }

        return MushafPageHighlightMap(pageNumber, edition, lineBoxes, wordBoxes, ordered)
    }

    private fun estimateArabicPhoneticWeight(word: String): Float {
        if (word.isBlank()) return 1f
        var score = 0.8f
        for (ch in word) {
            score += when (ch) {
                'ـ', 'ٓ', 'ٰ' -> 0.55f // Maddah / dagger alif / elongation
                'ّ' -> 0.45f // Shadda takes extra hold time
                'ا', 'و', 'ي', 'ى' -> 1.15f // Long vowels stretch slightly
                in '\u064B'..'\u065F' -> 0.12f // Diacritics
                else -> 0.85f
            }
        }
        return score.coerceAtLeast(1.5f)
    }
}
