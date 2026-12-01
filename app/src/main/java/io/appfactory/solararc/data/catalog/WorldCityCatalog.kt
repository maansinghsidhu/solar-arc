package io.appfactory.solararc.data.catalog

import android.content.Context
import io.appfactory.solararc.data.model.WorldCity
import io.appfactory.solararc.domain.math.MathUtils
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.text.Normalizer

class WorldCityCatalog private constructor(private val loader: () -> List<WorldCity>) {
    constructor(context: Context) : this(
        loader = {
            context.applicationContext.assets.open(ASSET_FILE).use { stream ->
                parseStream(stream)
            }
        },
    )

    constructor(cities: List<WorldCity>) : this(loader = { cities })

    private val cachedCities: List<WorldCity> by lazy { loader() }

    fun allCities(): List<WorldCity> = cachedCities

    fun search(query: String, limit: Int = 30): List<WorldCity> {
        val normQuery = normalizeForSearch(query)
        return if (normQuery.isEmpty()) {
            cachedCities.take(limit)
        } else {
            cachedCities
                .mapNotNull { city ->
                    val score = scoreMatch(city, normQuery)
                    if (score > 0) city to score else null
                }
                .sortedWith(compareByDescending<Pair<WorldCity, Int>> { it.second }.thenBy { it.first.name })
                .take(limit)
                .map { it.first }
        }
    }

    fun findNearest(latitudeDeg: Double, longitudeDeg: Double, limit: Int = 5): List<WorldCity> = cachedCities
        .sortedBy { city ->
            MathUtils.haversineDistanceKm(latitudeDeg, longitudeDeg, city.latitude, city.longitude)
        }
        .take(limit)

    fun byRegion(region: String): List<WorldCity> = cachedCities.filter { it.region.equals(region, ignoreCase = true) }

    companion object {
        private const val ASSET_FILE = "world_cities.json"
        private val json = Json { ignoreUnknownKeys = true }

        fun parseStream(inputStream: InputStream): List<WorldCity> {
            val raw = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return json.decodeFromString(raw)
        }
    }
}

private fun scoreMatch(city: WorldCity, normQuery: String): Int {
    val name = normalizeForSearch(city.name)
    val country = normalizeForSearch(city.countryName)
    val region = normalizeForSearch(city.region)
    return when {
        name == normQuery -> 100
        name.startsWith(normQuery) -> 80
        name.contains(normQuery) -> 60
        country.startsWith(normQuery) -> 40
        country.contains(normQuery) || region.contains(normQuery) -> 20
        else -> 0
    }
}

private fun normalizeForSearch(text: String): String {
    val decomposed = Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
    return decomposed.replace(Regex("\\p{M}+"), "").lowercase()
}
