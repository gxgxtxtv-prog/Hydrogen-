package com.example.domain

import android.app.ActivityManager
import android.content.Context
import kotlin.math.min

/**
 * Runtime hardware profile used to keep Hidayat responsive on <= 4 GB RAM
 * and entry-level multi-core devices without altering visual quality or features.
 */
data class DeviceHardwareTier(
    val totalRamMb: Long,
    val cpuCores: Int,
    val isLowRamDevice: Boolean,
    val isConstrainedDevice: Boolean
) {
    val coilMemoryCachePercent: Double
        get() = if (isLowRamDevice || totalRamMb in 1..3072) 0.08
        else if (isConstrainedDevice) 0.11
        else 0.16

    val coilDiskCacheBytes: Long
        get() = if (isConstrainedDevice) 48L * 1024L * 1024L else 96L * 1024L * 1024L

    val maxMushafDecodeWidthPx: Int
        get() = when {
            isLowRamDevice || totalRamMb in 1..2560 -> 960
            isConstrainedDevice -> 1120
            else -> 1360
        }

    val maxMushafDecodeHeightPx: Int
        get() = when {
            isLowRamDevice || totalRamMb in 1..2560 -> 1480
            isConstrainedDevice -> 1720
            else -> 2080
        }

    val maxPdfDecodeWidthPx: Int
        get() = when {
            isLowRamDevice || totalRamMb in 1..2560 -> 880
            isConstrainedDevice -> 1040
            else -> 1280
        }

    val mushafPrefetchAdjacentCount: Int
        get() = if (isConstrainedDevice) 1 else 2

    val maxMushafPageCacheEntries: Int
        get() = if (isConstrainedDevice) 18 else 32
}

object DevicePerformanceProfile {
    @Volatile
    private var cachedTier: DeviceHardwareTier? = null

    fun current(context: Context): DeviceHardwareTier {
        cachedTier?.let { return it }
        val computed = inspect(context.applicationContext)
        cachedTier = computed
        return computed
    }

    internal fun evaluate(
        totalRamBytes: Long,
        cpuCores: Int,
        isLowRamDevice: Boolean
    ): DeviceHardwareTier {
        val ramMb = if (totalRamBytes > 0L) totalRamBytes / (1024L * 1024L) else 4096L
        val safeCores = cpuCores.coerceAtLeast(1)
        // Treat <= 4.3 GB advertised physical RAM (~4 GB Android phones report ~3600-4096 MB)
        // or <= 4 CPU cores or ActivityManager.isLowRamDevice as constrained.
        val constrained = isLowRamDevice || ramMb <= 4400L || safeCores <= 4
        return DeviceHardwareTier(
            totalRamMb = ramMb,
            cpuCores = safeCores,
            isLowRamDevice = isLowRamDevice,
            isConstrainedDevice = constrained
        )
    }

    private fun inspect(context: Context): DeviceHardwareTier {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        val totalMem = runCatching {
            am?.getMemoryInfo(memInfo)
            memInfo.totalMem
        }.getOrDefault(0L)
        val isLowRam = runCatching { am?.isLowRamDevice ?: false }.getOrDefault(false)
        val cores = min(Runtime.getRuntime().availableProcessors().coerceAtLeast(1), 16)
        return evaluate(
            totalRamBytes = totalMem,
            cpuCores = cores,
            isLowRamDevice = isLowRam
        )
    }
}
