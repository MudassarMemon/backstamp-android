package com.retroactive.timestamper

import android.app.Application
import com.retroactive.timestamper.data.CacheCleanup
import com.retroactive.timestamper.domain.OfflineCityGeocoder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TimestamperApplication : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _geocoderReady = MutableStateFlow(false)
    val geocoderReady: StateFlow<Boolean> = _geocoderReady.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        CacheCleanup.deleteOrphanedCaptures(cacheDir)
        scope.launch {
            runCatching {
                assets.open(OfflineCityGeocoder.ASSET_NAME).use { stream ->
                    OfflineCityGeocoder.install(OfflineCityGeocoder.load(stream))
                }
            }
            _geocoderReady.value = true
        }
    }
}
