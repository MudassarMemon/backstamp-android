package com.retroactive.timestamper.domain

import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class PlaceMatch(
    val city: String,
    val state: String,
    val country: String,
    val distanceKm: Double,
)

class OfflineCityGeocoder private constructor(
    private val cities: List<CityRecord>,
    private val buckets: Map<Long, IntArray>,
) {
    fun lookup(latitude: Double, longitude: Double, maxDistanceKm: Double = MAX_DISTANCE_KM): PlaceMatch? {
        if (!GpsFormatter.isValidCoordinate(latitude, longitude) || cities.isEmpty()) return null
        val latBucket = bucket(latitude)
        val lonBucket = bucket(longitude)
        var best: CityRecord? = null
        var bestDistance = Double.POSITIVE_INFINITY
        val lonSpan = longitudeSpan(latitude)
        for (dLat in -SEARCH_RADIUS..SEARCH_RADIUS) {
            for (dLon in -lonSpan..lonSpan) {
                val key = pack(latBucket + dLat, wrapLonBucket(lonBucket + dLon))
                val indexes = buckets[key] ?: continue
                for (index in indexes) {
                    val city = cities[index]
                    val distance = haversineKm(latitude, longitude, city.latitude, city.longitude)
                    if (distance < bestDistance) {
                        bestDistance = distance
                        best = city
                    }
                }
            }
        }
        if (best == null || bestDistance > maxDistanceKm) return null
        return PlaceMatch(best.city, best.state, best.country, bestDistance)
    }

    companion object {
        const val ASSET_NAME = "world_cities.bin"
        const val MAX_DISTANCE_KM = 100.0
        private const val SEARCH_RADIUS = 2
        private const val EARTH_KM = 6371.0

        @Volatile
        private var shared: OfflineCityGeocoder? = null

        fun sharedOrNull(): OfflineCityGeocoder? = shared

        fun install(geocoder: OfflineCityGeocoder) {
            shared = geocoder
        }

        fun load(stream: InputStream): OfflineCityGeocoder {
            val buffered = if (stream is BufferedInputStream) stream else BufferedInputStream(stream)
            buffered.mark(2)
            val first = buffered.read()
            val second = buffered.read()
            buffered.reset()
            val decoded = if (first == 0x1f && second == 0x8b) GZIPInputStream(buffered) else buffered
            val cities = mutableListOf<CityRecord>()
            BufferedReader(InputStreamReader(decoded, Charsets.UTF_8)).use { reader ->
                reader.lineSequence().forEach { raw ->
                    val line = raw.trim()
                    if (line.isEmpty() || line.startsWith("#")) return@forEach
                    val cols = line.split('\t')
                    if (cols.size < 5) return@forEach
                    val lat = cols[0].toDoubleOrNull() ?: return@forEach
                    val lon = cols[1].toDoubleOrNull() ?: return@forEach
                    cities += CityRecord(lat, lon, cols[2], cols[3], cols[4])
                }
            }
            val grouped = HashMap<Long, MutableList<Int>>()
            cities.forEachIndexed { index, city ->
                val key = pack(bucket(city.latitude), bucket(city.longitude))
                grouped.getOrPut(key) { mutableListOf() }.add(index)
            }
            val buckets = grouped.mapValues { it.value.toIntArray() }
            return OfflineCityGeocoder(cities, buckets)
        }

        fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
            return 2 * EARTH_KM * atan2(sqrt(a), sqrt(1 - a))
        }

        private fun bucket(value: Double): Int = kotlin.math.floor(value).toInt()

        private fun wrapLonBucket(value: Int): Int {
            var wrapped = value
            while (wrapped < -180) wrapped += 360
            while (wrapped >= 180) wrapped -= 360
            return wrapped
        }

        private fun longitudeSpan(latitude: Double): Int {
            val cosine = cos(Math.toRadians(latitude)).coerceAtLeast(0.15)
            return kotlin.math.ceil(SEARCH_RADIUS / cosine).toInt().coerceAtMost(12)
        }

        private fun pack(latBucket: Int, lonBucket: Int): Long {
            return (latBucket.toLong() shl 32) xor (lonBucket.toLong() and 0xffffffffL)
        }
    }
}

private data class CityRecord(
    val latitude: Double,
    val longitude: Double,
    val city: String,
    val state: String,
    val country: String,
)
