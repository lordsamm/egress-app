package com.he.egress.core

import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class GeoResult(
    val displayName: String,
    val lat: Double,
    val lon: Double,
    val countryCode: String
) {
    val shortName: String get() = displayName.substringBefore(",").trim()
}

object GeocoderClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    // simple in-memory cache so repeat queries are instant and we respect Nominatim's 1req/sec rule
    private val cache = mutableMapOf<String, List<GeoResult>>()

    suspend fun search(query: String): List<GeoResult> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isBlank()) return@withContext emptyList()
        cache[q]?.let { return@withContext it }

        val url = "https://nominatim.openstreetmap.org/search" +
                "?q=${URLEncoder.encode(q, "UTF-8")}" +
                "&format=json&limit=8&addressdetails=1"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Egress/1.0 (android-app)")
            .build()

        try {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val body = resp.body?.string() ?: return@withContext emptyList()
                val arr = JsonParser.parseString(body).asJsonArray
                val list = arr.mapNotNull { el ->
                    try {
                        val obj = el.asJsonObject
                        val lat = obj.get("lat").asString.toDoubleOrNull() ?: return@mapNotNull null
                        val lon = obj.get("lon").asString.toDoubleOrNull() ?: return@mapNotNull null
                        val name = obj.get("display_name").asString
                        val cc = try {
                            obj.getAsJsonObject("address")
                                ?.get("country_code")?.asString?.uppercase() ?: ""
                        } catch (_: Exception) { "" }
                        GeoResult(name, lat, lon, cc)
                    } catch (_: Exception) { null }
                }
                cache[q] = list
                list
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
