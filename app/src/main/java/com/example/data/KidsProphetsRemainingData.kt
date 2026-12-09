package com.example.data

import com.example.data.kids.KidsRemainingProphetsPart2A
import com.example.data.kids.KidsRemainingProphetsPart2B
import com.example.domain.KidsStoryBook

internal object KidsProphetsRemainingData {

    fun books(): List<KidsStoryBook> =
        KidsProphetsRemainingPart1Data.books() +
            KidsRemainingProphetsPart2A.books() +
            KidsRemainingProphetsPart2B.books()
}
