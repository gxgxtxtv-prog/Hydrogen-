package com.example.domain

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import com.example.ui.theme.AmiriQuranFont

data class QuranVerseSpanMatch(
    val start: Int,
    val endExclusive: Int,
    val verseWithDelimiters: String,
    val innerText: String
)

/**
 * Pure Kotlin detector & AnnotatedString formatter for Qur'anic verses enclosed in ornate brackets `﴿...﴾`.
 * Preserves the exact Qur'anic wording verbatim without alterations while allowing typography separation.
 */
object QuranVerseTextFormatter {

    private val ornateVerseRegex = Regex("﴿([^﴾]+)﴾")

    fun detectVerseSpans(text: String): List<QuranVerseSpanMatch> {
        if (!text.contains('﴿')) return emptyList()
        return ornateVerseRegex.findAll(text).map { match ->
            QuranVerseSpanMatch(
                start = match.range.first,
                endExclusive = match.range.last + 1,
                verseWithDelimiters = match.value,
                innerText = match.groupValues[1].trim()
            )
        }.toList()
    }

    fun formatBodyText(
        text: String,
        verseColor: Color,
        verseFontSize: TextUnit,
        verseBackgroundColor: Color = Color.Transparent
    ): AnnotatedString {
        val spans = detectVerseSpans(text)
        if (spans.isEmpty()) return AnnotatedString(text)

        return buildAnnotatedString {
            append(text)
            for (span in spans) {
                addStyle(
                    style = SpanStyle(
                        fontFamily = AmiriQuranFont,
                        fontWeight = FontWeight.Normal,
                        color = verseColor,
                        fontSize = verseFontSize,
                        background = verseBackgroundColor
                    ),
                    start = span.start,
                    end = span.endExclusive
                )
            }
        }
    }
}
