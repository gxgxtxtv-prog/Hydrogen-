package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil

data class KhatmaPreset(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val targetDays: Int
)

data class KhatmaProgressSummary(
    val isActive: Boolean,
    val targetDays: Int,
    val dailyPagesTarget: Int,
    val currentPage: Int,
    val currentJuz: Int,
    val pagesRemaining: Int,
    val completionFraction: Float,
    val completionPercent: Int,
    val pagesReadToday: Int,
    val dailyGoalFraction: Float,
    val isTodayGoalMet: Boolean,
    val streakDays: Int,
    val estimatedDaysLeft: Int,
    val estimatedFinishDateFormatted: String,
    val recommendedTodayRangeLabel: String
)

object KhatmaPlannerEngine {
    const val TOTAL_MUSHAF_PAGES = 604

    val presets: List<KhatmaPreset> = listOf(
        KhatmaPreset("fast_15", "ختمة ١٥ يومًا", "٤١ صفحة يوميًا (جزآن تقريبًا)", 15),
        KhatmaPreset("month_30", "ختمة ٣٠ يومًا", "٢٠ صفحة يوميًا (جزء كل يوم)", 30),
        KhatmaPreset("balanced_60", "ختمة ٦٠ يومًا", "١٠ صفحات يوميًا (نصف جزء)", 60),
        KhatmaPreset("gentle_90", "ختمة ٩٠ يومًا", "٧ صفحات يوميًا — ثبات مستمر", 90)
    )

    fun calculateDailyQuota(targetDays: Int): Int {
        val clampedDays = targetDays.coerceIn(7, 365)
        return ceil(TOTAL_MUSHAF_PAGES.toDouble() / clampedDays.toDouble()).toInt().coerceAtLeast(1)
    }

    fun juzForPage(page: Int): Int {
        val p = page.coerceIn(1, TOTAL_MUSHAF_PAGES)
        return when {
            p <= 21 -> 1
            p >= 582 -> 30
            else -> (((p - 2) / 20) + 1).coerceIn(1, 30)
        }
    }

    fun summarize(
        isActive: Boolean,
        targetDays: Int,
        currentPage: Int,
        pagesReadToday: Int,
        streakDays: Int,
        referenceTimeMillis: Long = System.currentTimeMillis()
    ): KhatmaProgressSummary {
        val clampedDays = targetDays.coerceIn(7, 365)
        val clampedPage = currentPage.coerceIn(1, TOTAL_MUSHAF_PAGES)
        val dailyQuota = calculateDailyQuota(clampedDays)
        val remainingPages = (TOTAL_MUSHAF_PAGES - clampedPage).coerceAtLeast(0)
        val completionFraction = (clampedPage.toFloat() / TOTAL_MUSHAF_PAGES.toFloat()).coerceIn(0f, 1f)
        val todayRead = pagesReadToday.coerceAtLeast(0)
        val dailyFraction = (todayRead.toFloat() / dailyQuota.toFloat()).coerceIn(0f, 1f)
        val daysLeft = if (remainingPages == 0) 0 else ceil(remainingPages.toDouble() / dailyQuota.toDouble()).toInt()

        val finishCal = Calendar.getInstance().apply {
            timeInMillis = referenceTimeMillis
            add(Calendar.DAY_OF_YEAR, daysLeft)
        }
        val finishDateText = SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("ar")).format(finishCal.time)

        val endTodayPage = (clampedPage + (dailyQuota - todayRead).coerceAtLeast(1) - 1).coerceAtMost(TOTAL_MUSHAF_PAGES)
        val rangeLabel = if (todayRead >= dailyQuota) {
            "أتممت ورد اليوم ما شاء الله ($todayRead / $dailyQuota ص)"
        } else {
            "من ص $clampedPage إلى ص $endTodayPage"
        }

        return KhatmaProgressSummary(
            isActive = isActive,
            targetDays = clampedDays,
            dailyPagesTarget = dailyQuota,
            currentPage = clampedPage,
            currentJuz = juzForPage(clampedPage),
            pagesRemaining = remainingPages,
            completionFraction = completionFraction,
            completionPercent = (completionFraction * 100f).toInt(),
            pagesReadToday = todayRead,
            dailyGoalFraction = dailyFraction,
            isTodayGoalMet = todayRead >= dailyQuota,
            streakDays = streakDays.coerceAtLeast(0),
            estimatedDaysLeft = daysLeft,
            estimatedFinishDateFormatted = finishDateText,
            recommendedTodayRangeLabel = rangeLabel
        )
    }
}
