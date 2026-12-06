package com.he.egress.core

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonObject

data class CityPreset(val name: String, val lat: Double, val lon: Double, val tz: String)
data class CountryPreset(val code: String, val name: String, val cities: List<CityPreset>)

object RegionCatalog {

    private var countries: List<CountryPreset> = emptyList()

    fun load(context: Context) {
        if (countries.isNotEmpty()) return
        val raw = context.assets.open("world_cities.json").bufferedReader().use { it.readText() }
        val root = Gson().fromJson(raw, JsonObject::class.java)
        val out = mutableListOf<CountryPreset>()
        for ((code, node) in root.entrySet()) {
            val obj = node.asJsonObject
            val name = obj.get("name").asString
            val cities = obj.getAsJsonArray("cities").map { el ->
                val c = el.asJsonObject
                CityPreset(
                    c.get("name").asString,
                    c.get("lat").asDouble,
                    c.get("lon").asDouble,
                    c.get("tz").asString
                )
            }
            out.add(CountryPreset(code, name, cities))
        }
        countries = out.sortedBy { it.name }
    }

    fun all(): List<CountryPreset> = countries
    fun citiesFor(code: String): List<CityPreset> =
        countries.firstOrNull { it.code.equals(code, true) }?.cities.orEmpty()
    fun countryName(code: String): String =
        countries.firstOrNull { it.code.equals(code, true) }?.name ?: code
}
