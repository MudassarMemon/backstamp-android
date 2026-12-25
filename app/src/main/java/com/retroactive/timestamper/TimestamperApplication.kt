package com.retroactive.timestamper

import android.app.Application
import com.retroactive.timestamper.domain.OfflineCityGeocoder

class TimestamperApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching {
            assets.open(OfflineCityGeocoder.ASSET_NAME).use { stream ->
                OfflineCityGeocoder.install(OfflineCityGeocoder.load(stream))
            }
        }
    }
}
