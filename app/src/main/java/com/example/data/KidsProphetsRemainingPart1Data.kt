package com.example.data

import com.example.data.kids.KidsRemainingProphetsPart1A
import com.example.data.kids.KidsRemainingProphetsPart1B
import com.example.domain.KidsStoryBook

internal object KidsProphetsRemainingPart1Data {

    fun books(): List<KidsStoryBook> =
        KidsRemainingProphetsPart1A.books() + KidsRemainingProphetsPart1B.books()
}
