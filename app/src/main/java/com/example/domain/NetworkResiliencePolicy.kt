package com.example.domain

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

enum class ApiCircuitState(val arabicLabel: String) {
    HEALTHY("متصل ويعمل بكفاءة"),
    DEGRADED("استجابة بطيئة"),
    OPEN_OFFLINE_FALLBACK("وضع الطوارئ المحلي (أوفلاين مؤقت)")
}

data class ServiceHealthSnapshot(
    val serviceId: String,
    val displayNameAr: String,
    val baseUrl: String,
    val requiresApiKey: Boolean,
    val state: ApiCircuitState,
    val consecutiveFailures: Int,
    val successCount: Int,
    val lastLatencyMs: Long
)

/**
 * Lightweight thread-safe Circuit Breaker & Health Telemetry registry for Hidayat's external Islamic APIs.
 * Prevents cascading retry storms when offline or rate-limited and exposes real diagnostics to Settings.
 */
object NetworkResilienceRegistry {

    private data class ServiceMeta(
        val displayNameAr: String,
        val baseUrl: String,
        val requiresApiKey: Boolean
    )

    private class Tracker(val meta: ServiceMeta) {
        val consecutiveFailures = AtomicInteger(0)
        val successCount = AtomicInteger(0)
        val openedUntilMs = AtomicLong(0L)
        val lastLatencyMs = AtomicLong(0L)
    }

    private val trackers = ConcurrentHashMap<String, Tracker>().apply {
        put("alquran_cloud", Tracker(ServiceMeta("AlQuran Cloud API", "https://api.alquran.cloud/v1", false)))
        put("quran_com_v4", Tracker(ServiceMeta("Quran.com API v4", "https://api.quran.com/api/v4", false)))
        put("aladhan", Tracker(ServiceMeta("AlAdhan Prayer Times API", "https://api.aladhan.com/v1", false)))
        put("mp3quran_v3", Tracker(ServiceMeta("MP3Quran Radios v3", "https://www.mp3quran.net/api/v3", false)))
        put("hadith_api", Tracker(ServiceMeta("FawazAhmed0 Hadith CDN", "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1", false)))
        put("tafsir_api", Tracker(ServiceMeta("Spa5k Tafsir CDN", "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main", false)))
        put("wikisource", Tracker(ServiceMeta("Arabic Wikisource API", "https://ar.wikisource.org/w/api.php", false)))
        put("archive_org", Tracker(ServiceMeta("Internet Archive Audio/PDF", "https://archive.org", false)))
    }

    private const val FAILURE_THRESHOLD = 3
    private const val COOLDOWN_MS = 60_000L

    fun classifyServiceId(fullUrl: String): String {
        val lower = fullUrl.lowercase()
        return when {
            lower.contains("alquran.cloud") -> "alquran_cloud"
            lower.contains("quran.com") -> "quran_com_v4"
            lower.contains("aladhan.com") -> "aladhan"
            lower.contains("mp3quran.net") -> "mp3quran_v3"
            lower.contains("fawazahmed0/hadith-api") || lower.contains("ahmedbaset/hadith-json") -> "hadith_api"
            lower.contains("spa5k/tafsir_api") -> "tafsir_api"
            lower.contains("wikisource.org") -> "wikisource"
            lower.contains("archive.org") -> "archive_org"
            else -> lower.substringAfter("://").substringBefore('/')
        }
    }

    fun isValidPdfHeader(bytes: ByteArray, length: Int = bytes.size): Boolean {
        if (length < 5 || bytes.size < 5) return false
        return bytes[0] == '%'.code.toByte() &&
            bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'D'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[4] == '-'.code.toByte()
    }

    fun allowRequest(serviceId: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val tracker = trackers[serviceId] ?: return true
        val openedUntil = tracker.openedUntilMs.get()
        return openedUntil == 0L || nowMs >= openedUntil
    }

    fun recordSuccess(serviceId: String, latencyMs: Long = 0L) {
        val tracker = trackers[serviceId] ?: return
        tracker.consecutiveFailures.set(0)
        tracker.openedUntilMs.set(0L)
        tracker.successCount.incrementAndGet()
        if (latencyMs > 0L) tracker.lastLatencyMs.set(latencyMs)
    }

    fun recordFailure(serviceId: String, nowMs: Long = System.currentTimeMillis()) {
        val tracker = trackers[serviceId] ?: return
        val failures = tracker.consecutiveFailures.incrementAndGet()
        if (failures >= FAILURE_THRESHOLD) {
            tracker.openedUntilMs.set(nowMs + COOLDOWN_MS)
        }
    }

    fun resetAll() {
        trackers.values.forEach {
            it.consecutiveFailures.set(0)
            it.openedUntilMs.set(0L)
        }
    }

    fun snapshots(nowMs: Long = System.currentTimeMillis()): List<ServiceHealthSnapshot> {
        return trackers.entries.map { (id, t) ->
            val failures = t.consecutiveFailures.get()
            val openedUntil = t.openedUntilMs.get()
            val state = when {
                openedUntil > nowMs -> ApiCircuitState.OPEN_OFFLINE_FALLBACK
                failures > 0 -> ApiCircuitState.DEGRADED
                else -> ApiCircuitState.HEALTHY
            }
            ServiceHealthSnapshot(
                serviceId = id,
                displayNameAr = t.meta.displayNameAr,
                baseUrl = t.meta.baseUrl,
                requiresApiKey = t.meta.requiresApiKey,
                state = state,
                consecutiveFailures = failures,
                successCount = t.successCount.get(),
                lastLatencyMs = t.lastLatencyMs.get()
            )
        }.sortedBy { it.serviceId }
    }
}
