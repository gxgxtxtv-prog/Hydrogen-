package com.example.data

import com.example.domain.KidsStoryBook
import com.example.domain.KidsStoryCategory
import com.example.domain.StoryCompletionStatus

object KidsStoryCatalog {

    val books: List<KidsStoryBook> by lazy {
        val prophets = (KidsProphetsFlagshipData.books() + KidsProphetsRemainingData.books())
            .sortedBy { it.prophetRankNumber ?: it.orderIndex }
        val quranStories = (KidsQuranStoriesPart1Data.books() + KidsQuranStoriesPart2Data.books())
            .sortedBy { it.orderIndex }
        val sahaba = KidsSahabaAndEthicsData.sahabaBooks().sortedBy { it.orderIndex }
        val ethics = KidsSahabaAndEthicsData.ethicsBooks().sortedBy { it.orderIndex }
        val tales = KidsSahabaAndEthicsData.talesBooks().sortedBy { it.orderIndex }

        prophets + quranStories + sahaba + ethics + tales
    }

    private val categoryMap: Map<KidsStoryCategory, List<KidsStoryBook>> by lazy {
        books.groupBy { it.category }
    }

    val categoryCounts: Map<KidsStoryCategory, Int> by lazy {
        KidsStoryCategory.entries.associateWith { cat -> categoryMap[cat]?.size ?: 0 }
    }

    private val completeBooksCount: Int by lazy {
        books.count { it.status == StoryCompletionStatus.COMPLETE }
    }

    private val partialBooksCount: Int by lazy {
        books.count { it.status == StoryCompletionStatus.PARTIAL }
    }

    fun findBook(id: String): KidsStoryBook? = books.firstOrNull { it.id == id }

    fun booksByCategory(category: KidsStoryCategory): List<KidsStoryBook> =
        categoryMap[category].orEmpty()

    fun completeCount(): Int = completeBooksCount

    fun partialCount(): Int = partialBooksCount
}
