package com.example.domain

import android.content.Context
import com.example.domain.PreAdhanAudioManager
import java.io.File

enum class CompanionAudioCategory(val titleAr: String) {
    DHIKR("أذكار دورية"),
    DAILY_ADHKAR("الأذكار اليومية"),
    PRAYER_PREP("تنبيهات الاستعداد للصلوات")
}

enum class CompanionAudioSourceKind(val labelAr: String) {
    BUNDLED_RAW("ملف مدمج داخل التطبيق"),
    USER_IMPORTED("ملف مستورد من جهازك"),
    ARCHIVE_CACHED("ملف بشري محفوظ محليًا"),
    SYSTEM_FALLBACK("غير متوفر مدمجًا (يستخدم نغمة النظام)")
}

data class CompanionAudioSlotSpec(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val category: CompanionAudioCategory,
    val expectedAssetFileName: String,
    val rawResName: String,
    val suggestedFormatsNote: String,
    val phraseId: String? = null,
    val adhkarCategoryId: Int? = null,
    val prayerKey: String? = null
)

data class CompanionAudioSlotStatus(
    val spec: CompanionAudioSlotSpec,
    val sourceKind: CompanionAudioSourceKind,
    val isDedicatedAudioReady: Boolean,
    val fileSizeKb: Long = 0L
)

object CompanionAudioLibrary {
    val allSlots: List<CompanionAudioSlotSpec> = listOf(
        CompanionAudioSlotSpec(
            id = "dhikr_salawat",
            titleAr = "الصلاة على النبي ﷺ",
            subtitleAr = "اللهم صلِّ وسلم على نبينا محمد ﷺ",
            category = CompanionAudioCategory.DHIKR,
            expectedAssetFileName = "dhikr_salawat.ogg",
            rawResName = "companion_dhikr_salawat",
            suggestedFormatsNote = "مقطع قصير 3–6 ثوانٍ بصيغة OGG/Opus أو M4A (~25 ك.ب)",
            phraseId = "salawat"
        ),
        CompanionAudioSlotSpec(
            id = "dhikr_istighfar",
            titleAr = "الاستغفار",
            subtitleAr = "أستغفر الله العظيم وأتوب إليه",
            category = CompanionAudioCategory.DHIKR,
            expectedAssetFileName = "dhikr_istighfar.ogg",
            rawResName = "companion_dhikr_istighfar",
            suggestedFormatsNote = "مقطع قصير 3–6 ثوانٍ بصيغة OGG/Opus أو M4A (~25 ك.ب)",
            phraseId = "istighfar"
        ),
        CompanionAudioSlotSpec(
            id = "dhikr_tasbih",
            titleAr = "التسبيح",
            subtitleAr = "سبحان الله وبحمده، سبحان الله العظيم",
            category = CompanionAudioCategory.DHIKR,
            expectedAssetFileName = "dhikr_tasbih.ogg",
            rawResName = "companion_dhikr_tasbih",
            suggestedFormatsNote = "مقطع قصير 3–6 ثوانٍ بصيغة OGG/Opus أو M4A (~25 ك.ب)",
            phraseId = "tasbih"
        ),
        CompanionAudioSlotSpec(
            id = "adhkar_morning",
            titleAr = "أذكار الصباح",
            subtitleAr = "تنبيه صوتي لبداية ورد أذكار الصباح",
            category = CompanionAudioCategory.DAILY_ADHKAR,
            expectedAssetFileName = "adhkar_morning.ogg",
            rawResName = "companion_adhkar_morning",
            suggestedFormatsNote = "مقطع هادئ 4–8 ثوانٍ بصيغة OGG/Opus أو M4A (~30 ك.ب)",
            adhkarCategoryId = 1
        ),
        CompanionAudioSlotSpec(
            id = "adhkar_evening",
            titleAr = "أذكار المساء",
            subtitleAr = "تنبيه صوتي لبداية ورد أذكار المساء",
            category = CompanionAudioCategory.DAILY_ADHKAR,
            expectedAssetFileName = "adhkar_evening.ogg",
            rawResName = "companion_adhkar_evening",
            suggestedFormatsNote = "مقطع هادئ 4–8 ثوانٍ بصيغة OGG/Opus أو M4A (~30 ك.ب)",
            adhkarCategoryId = 2
        ),
        CompanionAudioSlotSpec(
            id = "prep_fajr",
            titleAr = "تذكير الاستعداد للفجر",
            subtitleAr = "نداء الاستعداد والتهيؤ قبل أذان الفجر",
            category = CompanionAudioCategory.PRAYER_PREP,
            expectedAssetFileName = "prep_fajr.ogg",
            rawResName = "companion_prep_fajr",
            suggestedFormatsNote = "نداء بشري 4–8 ثوانٍ بصيغة OGG/M4A أو MP3 (~35 ك.ب)",
            prayerKey = "fajr"
        ),
        CompanionAudioSlotSpec(
            id = "prep_dhuhr",
            titleAr = "تذكير الاستعداد للظهر",
            subtitleAr = "نداء الاستعداد والتهيؤ قبل أذان الظهر",
            category = CompanionAudioCategory.PRAYER_PREP,
            expectedAssetFileName = "prep_dhuhr.ogg",
            rawResName = "companion_prep_dhuhr",
            suggestedFormatsNote = "نداء بشري 4–8 ثوانٍ بصيغة OGG/M4A أو MP3 (~35 ك.ب)",
            prayerKey = "dhuhr"
        ),
        CompanionAudioSlotSpec(
            id = "prep_asr",
            titleAr = "تذكير الاستعداد للعصر",
            subtitleAr = "نداء الاستعداد والتهيؤ قبل أذان العصر",
            category = CompanionAudioCategory.PRAYER_PREP,
            expectedAssetFileName = "prep_asr.ogg",
            rawResName = "companion_prep_asr",
            suggestedFormatsNote = "نداء بشري 4–8 ثوانٍ بصيغة OGG/M4A أو MP3 (~35 ك.ب)",
            prayerKey = "asr"
        ),
        CompanionAudioSlotSpec(
            id = "prep_maghrib",
            titleAr = "تذكير الاستعداد للمغرب",
            subtitleAr = "نداء الاستعداد والتهيؤ قبل أذان المغرب",
            category = CompanionAudioCategory.PRAYER_PREP,
            expectedAssetFileName = "prep_maghrib.ogg",
            rawResName = "companion_prep_maghrib",
            suggestedFormatsNote = "نداء بشري 4–8 ثوانٍ بصيغة OGG/M4A أو MP3 (~35 ك.ب)",
            prayerKey = "maghrib"
        ),
        CompanionAudioSlotSpec(
            id = "prep_isha",
            titleAr = "تذكير الاستعداد للعشاء",
            subtitleAr = "نداء الاستعداد والتهيؤ قبل أذان العشاء",
            category = CompanionAudioCategory.PRAYER_PREP,
            expectedAssetFileName = "prep_isha.ogg",
            rawResName = "companion_prep_isha",
            suggestedFormatsNote = "نداء بشري 4–8 ثوانٍ بصيغة OGG/M4A أو MP3 (~35 ك.ب)",
            prayerKey = "isha"
        )
    )

    fun findSlotById(slotId: String): CompanionAudioSlotSpec? =
        allSlots.firstOrNull { it.id == slotId }

    fun resolveSlotIdForEvent(
        eventType: CompanionEventType?,
        phraseId: String = "",
        adhkarCategoryId: Int = 0,
        prayerKey: String = ""
    ): String? {
        if (prayerKey.isNotBlank() &&
            (eventType == CompanionEventType.PRE_PRAYER_AUDIO || eventType == CompanionEventType.NEXT_PRAYER_PREP)
        ) {
            return "prep_$prayerKey"
        }
        if (eventType == CompanionEventType.DAILY_ADHKAR) {
            return when (adhkarCategoryId) {
                1 -> "adhkar_morning"
                2 -> "adhkar_evening"
                else -> null
            }
        }
        if (eventType == CompanionEventType.RECURRING_DHIKR && phraseId.isNotBlank()) {
            return allSlots.firstOrNull { it.phraseId == phraseId }?.id
        }
        if (prayerKey.isNotBlank()) return "prep_$prayerKey"
        if (phraseId.isNotBlank()) return allSlots.firstOrNull { it.phraseId == phraseId }?.id
        return null
    }

    fun slotsDir(context: Context): File =
        File(File(context.filesDir, "companion_audio"), "slots").apply { if (!exists()) mkdirs() }

    fun getSlotCustomFile(context: Context, slotId: String): File? {
        val cleanId = slotId.replace(Regex("[^a-zA-Z0-9_]"), "")
        if (cleanId.isBlank()) return null
        val file = File(slotsDir(context), "$cleanId.audio")
        return if (AdhanCacheManager.isValidAudioFile(file)) file else null
    }

    fun getBundledRawResId(context: Context, spec: CompanionAudioSlotSpec): Int {
        return runCatching {
            context.resources.getIdentifier(spec.rawResName, "raw", context.packageName)
        }.getOrDefault(0)
    }

    fun inspectAllSlots(context: Context): List<CompanionAudioSlotStatus> {
        return allSlots.map { spec ->
            val rawId = getBundledRawResId(context, spec)
            val customSlotFile = getSlotCustomFile(context, spec.id)
            val preAdhanFile = spec.prayerKey?.let { PreAdhanAudioManager.getCachedAudioFile(context, it) }

            when {
                customSlotFile != null -> CompanionAudioSlotStatus(
                    spec = spec,
                    sourceKind = CompanionAudioSourceKind.USER_IMPORTED,
                    isDedicatedAudioReady = true,
                    fileSizeKb = (customSlotFile.length() / 1024L).coerceAtLeast(1L)
                )
                preAdhanFile != null -> CompanionAudioSlotStatus(
                    spec = spec,
                    sourceKind = CompanionAudioSourceKind.ARCHIVE_CACHED,
                    isDedicatedAudioReady = true,
                    fileSizeKb = (preAdhanFile.length() / 1024L).coerceAtLeast(1L)
                )
                rawId != 0 -> CompanionAudioSlotStatus(
                    spec = spec,
                    sourceKind = CompanionAudioSourceKind.BUNDLED_RAW,
                    isDedicatedAudioReady = true,
                    fileSizeKb = 0L
                )
                else -> CompanionAudioSlotStatus(
                    spec = spec,
                    sourceKind = CompanionAudioSourceKind.SYSTEM_FALLBACK,
                    isDedicatedAudioReady = false,
                    fileSizeKb = 0L
                )
            }
        }
    }
}
