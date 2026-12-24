package com.example

import android.app.Application
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import java.io.File

/**
 * Configures GPU hardware-accelerated image decoding, large texture memory cache,
 * OSMDroid tile caching/threads, and background pre-warming of core Home drawables.
 */
class QuickiApplication : Application(), ImageLoaderFactory {

    private val warmupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        initOsmDroid()
        warmupHomeImages()
    }

    private fun initOsmDroid() {
        runCatching {
            val baseDir = File(cacheDir, "osmdroid").apply { mkdirs() }
            val tileCacheDir = File(baseDir, "tiles").apply { mkdirs() }
            // Clear stale cached CARTO tiles (which may contain "API key required" watermarks)
            listOf("CartoVoyager", "CartoPositron").forEach { legacy ->
                File(tileCacheDir, legacy).takeIf { it.exists() }?.deleteRecursively()
            }
            Configuration.getInstance().apply {
                userAgentValue = "QuikiApp/${BuildConfig.VERSION_NAME} ($packageName; Android)"
                osmdroidBasePath = baseDir
                osmdroidTileCache = tileCacheDir
                tileDownloadThreads = 2
                tileFileSystemThreads = 4
                cacheMapTileCount = 128
                tileFileSystemCacheMaxBytes = 64L * 1024L * 1024L
                tileFileSystemCacheTrimBytes = 48L * 1024L * 1024L
                isMapViewHardwareAccelerated = true
            }
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .allowHardware(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            .allowRgb565(false)
            .crossfade(false)
            .respectCacheHeaders(false)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.28)
                    .strongReferencesEnabled(true)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("quicki_img_cache"))
                    .maxSizeBytes(48L * 1024L * 1024L)
                    .build()
            }
            .build()
    }

    private fun warmupHomeImages() {
        warmupScope.launch {
            val loader = coil.Coil.imageLoader(this@QuickiApplication)
            val criticalResIds = intArrayOf(
                R.drawable.img_onboard_biryani_bowl,
                R.drawable.img_onboard_grocery_bowl,
                R.drawable.img_onboard_services_kit,
                R.drawable.img_cat_biryani,
                R.drawable.img_cat_north_indian,
                R.drawable.img_cat_south_indian,
                R.drawable.img_cat_chai_snacks,
                R.drawable.img_cat_desserts,
                R.drawable.img_food_showcase,
                R.drawable.img_cat_produce,
                R.drawable.img_cat_dairy_bakery
            )
            for (resId in criticalResIds) {
                val request = ImageRequest.Builder(this@QuickiApplication)
                    .data(resId)
                    .precision(Precision.INEXACT)
                    .allowHardware(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .build()
                loader.enqueue(request)
            }
        }
    }
}
