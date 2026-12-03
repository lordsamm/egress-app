package com.he.egress.core

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonObject

data class CityPreset(val name: String, val lat: Double, val lon: Double, val tz: String)

object RegionCatalog {

    private var cache: Map<String, Pair<String, List<CityPreset>>> = emptyMap()

    fun load(context: Context) {
        if (cache.isNotEmpty()) return
        val raw = context.assets.open("us_cities.json").bufferedReader().use { it.readText() }
        val root = Gson().fromJson(raw, JsonObject::class.java)
        val out = mutableMapOf<String, Pair<String, List<CityPreset>>>()
        for ((code, node) in root.entrySet()) {
            val obj = node.asJsonObject
            val countryName = obj.get("name").asString
            val cities = obj.getAsJsonArray("cities").map { el ->
                val c = el.asJsonObject
                CityPreset(
                    c.get("name").asString,
                    c.get("lat").asDouble,
                    c.get("lon").asDouble,
                    c.get("tz").asString
                )
            }
            out[code] = countryName to cities
        }
        cache = out
    }

    fun citiesFor(countryCode: String): List<CityPreset> =
        cache[countryCode.uppercase()]?.second.orEmpty()

    fun countryName(countryCode: String): String =
        cache[countryCode.uppercase()]?.first ?: countryCode
}
