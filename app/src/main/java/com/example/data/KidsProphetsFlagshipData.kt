package com.example.data

import com.example.data.kids.KidsFlagshipProphetsBatch1
import com.example.data.kids.KidsRefNuhStory
import com.example.domain.KidsStoryBook

internal object KidsProphetsFlagshipData {

    fun books(): List<KidsStoryBook> =
        listOf(
            KidsFlagshipProphetsBatch1.adamBook(),
            KidsRefNuhStory.build(),
            KidsFlagshipProphetsBatch1.ibrahimBook(),
            KidsFlagshipProphetsBatch1.ismailBook()
        ) + KidsProphetsFlagshipPart2Data.books()
}
