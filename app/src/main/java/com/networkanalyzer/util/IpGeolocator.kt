package com.networkanalyzer.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

data class GeoLocation(
    val ip: String,
    val country: String,
    val city: String,
    val lat: Double,
    val lon: Double,
    val isp: String,
    val asNumber: String
)

@Singleton
class IpGeolocator @Inject constructor(
    private val httpClient: OkHttpClient
) {

    companion object {
        private const val API_BASE = "http://ip-api.com/json"
        private const val CACHE_MAX_SIZE = 100
    }

    // LRU cache backed by LinkedHashMap
    private val cache: LinkedHashMap<String, GeoLocation> =
        object : LinkedHashMap<String, GeoLocation>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: Map.Entry<String, GeoLocation>): Boolean =
                size > CACHE_MAX_SIZE
        }

    /**
     * Looks up geolocation for [ip]. Returns null on failure.
     * Results are cached (LRU, 100 entries).
     */
    suspend fun locate(ip: String): GeoLocation? = withContext(Dispatchers.IO) {
        // Check cache first (synchronize since LinkedHashMap is not thread-safe)
        synchronized(cache) {
            cache[ip]
        }?.let { return@withContext it }

        val url = "$API_BASE/$ip?fields=status,message,country,city,lat,lon,isp,as,query"
        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        return@withContext try {
            val responseBody = httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                response.body?.string() ?: return@withContext null
            }

            val json = JSONObject(responseBody)
            if (json.optString("status") != "success") return@withContext null

            val geo = GeoLocation(
                ip = json.optString("query", ip),
                country = json.optString("country", ""),
                city = json.optString("city", ""),
                lat = json.optDouble("lat", 0.0),
                lon = json.optDouble("lon", 0.0),
                isp = json.optString("isp", ""),
                asNumber = json.optString("as", "")
            )

            synchronized(cache) {
                cache[ip] = geo
            }

            geo
        } catch (e: Exception) {
            null
        }
    }

    /** Remove a single entry from the cache. */
    fun invalidate(ip: String) {
        synchronized(cache) { cache.remove(ip) }
    }

    /** Clear the entire cache. */
    fun clearCache() {
        synchronized(cache) { cache.clear() }
    }
}
