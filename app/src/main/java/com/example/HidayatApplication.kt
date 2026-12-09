package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import coil.Coil
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.AppDatabase
import com.example.data.HidayatPreferences
import com.example.data.HidayatRepository
import com.example.domain.AdhanCacheManager
import com.example.domain.AdhanCatalogRepository
import com.example.domain.DevicePerformanceProfile
import com.example.notifications.CompanionNotificationHelper
import com.example.notifications.PrayerAlarmScheduler
import com.example.notifications.PrayerNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class HidayatApplication : Application(), ImageLoaderFactory {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
    val preferences: HidayatPreferences by lazy { HidayatPreferences(this) }
    val repository: HidayatRepository by lazy { HidayatRepository(database.hidayatDao(), preferences) }

    override fun onCreate() {
        super.onCreate()
        PrayerNotificationHelper.ensureChannels(this)
        CompanionNotificationHelper.ensureChannels(this)
        // Stagger cold-start I/O sequentially so weak eMMC flash & <=4-core CPUs prioritize UI frame 1
        appScope.launch {
            repository.ensureSeeded()
            delay(250L)
            AdhanCacheManager.invalidateLegacyCacheIfNeeded(this@HidayatApplication)
            AdhanCatalogRepository.loadPersistedIndex(this@HidayatApplication)
            delay(150L)
            PrayerAlarmScheduler.rescheduleFromPreferences(this@HidayatApplication)
        }
    }

    override fun newImageLoader(): ImageLoader {
        val tier = DevicePerformanceProfile.current(this)
        return ImageLoader.Builder(this)
            .allowRgb565(true)
            .crossfade(false)
            .respectCacheHeaders(false)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(tier.coilMemoryCachePercent)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(tier.coilDiskCacheBytes)
                    .build()
            }
            .build()
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            runCatching { Coil.imageLoader(this).memoryCache?.clear() }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        runCatching { Coil.imageLoader(this).memoryCache?.clear() }
    }
}
