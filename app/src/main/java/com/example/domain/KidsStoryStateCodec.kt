package com.example.domain

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

@JsonClass(generateAdapter = true)
internal data class KidsProgressDto(
    val bookId: String = "",
    val ageGroupName: String = KidsAgeGroup.AGE_7_9.name,
    val chapterIndex: Int = 0,
    val pageIndex: Int = 0,
    val totalPages: Int = 1,
    val activityCompleted: Boolean = false,
    val quizScore: Int = 0,
    val quizTotal: Int = 0,
    val updatedAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
internal data class KidsBookmarkDto(
    val bookId: String = "",
    val bookTitleAr: String = "",
    val chapterId: String = "",
    val pageNumber: Int = 1,
    val ageGroupName: String = KidsAgeGroup.AGE_7_9.name,
    val savedAtMillis: Long = 0L
)

object KidsStoryStateCodec {
    private val moshi = Moshi.Builder().build()

    private val progressListType = Types.newParameterizedType(List::class.java, KidsProgressDto::class.java)
    private val progressAdapter = moshi.adapter<List<KidsProgressDto>>(progressListType)

    private val bookmarkListType = Types.newParameterizedType(List::class.java, KidsBookmarkDto::class.java)
    private val bookmarkAdapter = moshi.adapter<List<KidsBookmarkDto>>(bookmarkListType)

    fun decodeProgressMap(raw: String): Map<String, KidsReadingProgressRecord> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val items = progressAdapter.fromJson(raw).orEmpty()
            items.filter { it.bookId.isNotBlank() }.associate { dto ->
                dto.bookId to KidsReadingProgressRecord(
                    bookId = dto.bookId,
                    ageGroupName = dto.ageGroupName,
                    chapterIndex = dto.chapterIndex.coerceAtLeast(0),
                    pageIndex = dto.pageIndex.coerceAtLeast(0),
                    totalPages = dto.totalPages.coerceAtLeast(1),
                    activityCompleted = dto.activityCompleted,
                    quizScore = dto.quizScore.coerceAtLeast(0),
                    quizTotal = dto.quizTotal.coerceAtLeast(0),
                    updatedAtMillis = dto.updatedAtMillis
                )
            }
        }.getOrDefault(emptyMap())
    }

    fun encodeProgressMap(map: Map<String, KidsReadingProgressRecord>): String {
        val dtos = map.values.sortedByDescending { it.updatedAtMillis }.map { rec ->
            KidsProgressDto(
                bookId = rec.bookId,
                ageGroupName = rec.ageGroupName,
                chapterIndex = rec.chapterIndex,
                pageIndex = rec.pageIndex,
                totalPages = rec.totalPages,
                activityCompleted = rec.activityCompleted,
                quizScore = rec.quizScore,
                quizTotal = rec.quizTotal,
                updatedAtMillis = rec.updatedAtMillis
            )
        }
        return progressAdapter.toJson(dtos)
    }

    fun decodeBookmarks(raw: String): List<KidsBookmarkRecord> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            bookmarkAdapter.fromJson(raw).orEmpty().filter { it.bookId.isNotBlank() }.map { dto ->
                KidsBookmarkRecord(
                    bookId = dto.bookId,
                    bookTitleAr = dto.bookTitleAr,
                    chapterId = dto.chapterId,
                    pageNumber = dto.pageNumber.coerceAtLeast(1),
                    ageGroupName = dto.ageGroupName,
                    savedAtMillis = dto.savedAtMillis
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeBookmarks(list: List<KidsBookmarkRecord>): String {
        val dtos = list.map { bm ->
            KidsBookmarkDto(
                bookId = bm.bookId,
                bookTitleAr = bm.bookTitleAr,
                chapterId = bm.chapterId,
                pageNumber = bm.pageNumber,
                ageGroupName = bm.ageGroupName,
                savedAtMillis = bm.savedAtMillis
            )
        }
        return bookmarkAdapter.toJson(dtos)
    }
}

object KidsStoryOrderingEvaluator {
    fun initialMixedSteps(steps: List<KidsOrderStep>): List<KidsOrderStep> {
        if (steps.size <= 1) return steps
        val sorted = steps.sortedBy { it.correctPosition }
        // Deterministic child-friendly mix guaranteed not equal to solved order
        val rotated = if (sorted.size == 2) {
            listOf(sorted[1], sorted[0])
        } else {
            val mid = sorted.size / 2
            (sorted.drop(mid) + sorted.take(mid)).let { candidate ->
                if (isCorrectOrder(candidate)) sorted.reversed() else candidate
            }
        }
        return rotated
    }

    fun swapSteps(steps: List<KidsOrderStep>, indexA: Int, indexB: Int): List<KidsOrderStep> {
        if (indexA !in steps.indices || indexB !in steps.indices || indexA == indexB) return steps
        return steps.toMutableList().apply {
            val tmp = this[indexA]
            this[indexA] = this[indexB]
            this[indexB] = tmp
        }
    }

    fun isCorrectOrder(steps: List<KidsOrderStep>): Boolean {
        if (steps.isEmpty()) return false
        return steps.zipWithNext().all { (a, b) -> a.correctPosition < b.correctPosition }
    }

    fun countMatchedPositions(steps: List<KidsOrderStep>): Int {
        val expected = steps.sortedBy { it.correctPosition }
        return steps.indices.count { i -> steps[i].stepId == expected[i].stepId }
    }
}
