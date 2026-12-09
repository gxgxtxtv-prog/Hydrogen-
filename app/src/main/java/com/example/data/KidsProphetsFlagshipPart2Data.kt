package com.example.data

import com.example.data.kids.KidsFlagshipProphetsBatch2
import com.example.domain.KidsStoryBook

internal object KidsProphetsFlagshipPart2Data {

    fun books(): List<KidsStoryBook> = listOf(
        KidsFlagshipProphetsBatch2.ayyubBook(),
        KidsFlagshipProphetsBatch2.musaBook(),
        KidsFlagshipProphetsBatch2.dawudBook(),
        KidsFlagshipProphetsBatch2.muhammadBook()
    )
}
