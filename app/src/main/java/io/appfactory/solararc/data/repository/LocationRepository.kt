package io.appfactory.solararc.data.repository

import io.appfactory.solararc.data.local.db.SavedLocationDao
import io.appfactory.solararc.data.local.db.SavedLocationEntity
import io.appfactory.solararc.data.local.db.toDomain
import io.appfactory.solararc.data.local.db.toEntity
import io.appfactory.solararc.data.model.SavedLocation
import io.appfactory.solararc.data.model.WorldCity
import io.appfactory.solararc.domain.model.GeoCoordinate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class LocationRepository(
    private val dao: SavedLocationDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    val locations: Flow<List<SavedLocation>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    val activeLocation: Flow<SavedLocation?> =
        dao.observeActive().map { entity -> entity?.toDomain() }

    suspend fun ensureSeeded() {
        withContext(ioDispatcher) {
            if (dao.count() == 0) {
                val now = System.currentTimeMillis()
                dao.upsertAll(defaultCuratedLocations(now))
            }
        }
    }

    suspend fun pinWorldCity(city: WorldCity, makeActive: Boolean = true): SavedLocation = withContext(ioDispatcher) {
        val saved =
            SavedLocation(
                id = "city-${city.id}",
                name = city.name,
                subtitle = "${city.countryName} · ${city.region}",
                latitudeDeg = city.latitude,
                longitudeDeg = city.longitude,
                elevationMeters = city.elevationMeters.toDouble(),
                timezoneId = city.timezoneId,
                isActive = makeActive,
                isDefaultSeed = false,
                createdAtEpochMs = System.currentTimeMillis(),
            )
        if (makeActive) {
            dao.clearAllActive()
        }
        dao.upsert(saved.toEntity())
        saved
    }

    suspend fun addCustomLocation(
        name: String,
        coordinate: GeoCoordinate,
        timezoneId: String,
        makeActive: Boolean = true,
        subtitle: String = "Custom Coordinate Pin",
    ): SavedLocation = withContext(ioDispatcher) {
        val saved =
            SavedLocation(
                id = "pin-${UUID.randomUUID()}",
                name = name.trim().ifBlank { "Custom Pin" },
                subtitle = subtitle,
                latitudeDeg = coordinate.latitudeDeg,
                longitudeDeg = coordinate.longitudeDeg,
                elevationMeters = coordinate.elevationMeters,
                timezoneId = timezoneId,
                isActive = makeActive,
                isDefaultSeed = false,
                createdAtEpochMs = System.currentTimeMillis(),
            )
        if (makeActive) {
            dao.clearAllActive()
        }
        dao.upsert(saved.toEntity())
        saved
    }

    suspend fun setActiveLocation(locationId: String) {
        withContext(ioDispatcher) {
            dao.setActiveLocation(locationId)
        }
    }

    suspend fun deleteLocation(locationId: String) {
        withContext(ioDispatcher) {
            dao.deleteById(locationId)
            val remaining = dao.getAllOnce()
            if (remaining.isNotEmpty() && remaining.none { it.isActive }) {
                dao.markActive(remaining.first().id)
            }
        }
    }
}

private data class SeedSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val lat: Double,
    val lon: Double,
    val elev: Double,
    val tz: String,
    val notes: String,
)

private val curatedSeeds = listOf(
    SeedSpec(
        "seed-san-francisco",
        "San Francisco",
        "United States · Golden Gate",
        37.7749,
        -122.4194,
        16.0,
        "America/Los_Angeles",
        "Coastal fog & western horizon sunset arc",
    ),
    SeedSpec(
        "seed-new-york",
        "New York",
        "United States · Manhattan",
        40.7549,
        -73.9840,
        10.0,
        "America/New_York",
        "42nd St Manhattanhenge axis (~299°)",
    ),
    SeedSpec(
        "seed-tokyo",
        "Tokyo",
        "Japan · Kanto",
        35.6762,
        139.6503,
        40.0,
        "Asia/Tokyo",
        "Mt Fuji winter sunset alignments",
    ),
    SeedSpec(
        "seed-london",
        "London",
        "United Kingdom · Thames",
        51.5074,
        -0.1278,
        11.0,
        "Europe/London",
        "Long summer twilight windows",
    ),
    SeedSpec(
        "seed-reykjavik",
        "Reykjavik",
        "Iceland · Subarctic",
        64.1466,
        -21.9426,
        15.0,
        "Atlantic/Reykjavik",
        "Extended golden & blue hour arcs",
    ),
    SeedSpec(
        "seed-sydney",
        "Sydney",
        "Australia · Harbour",
        -33.8688,
        151.2093,
        19.0,
        "Australia/Sydney",
        "Southern hemisphere northern solar arc",
    ),
)

private fun defaultCuratedLocations(baseTimeMs: Long): List<SavedLocationEntity> =
    curatedSeeds.mapIndexed { idx, spec ->
        SavedLocationEntity(
            id = spec.id,
            name = spec.name,
            subtitle = spec.subtitle,
            latitudeDeg = spec.lat,
            longitudeDeg = spec.lon,
            elevationMeters = spec.elev,
            timezoneId = spec.tz,
            isActive = idx == 0,
            isDefaultSeed = true,
            notes = spec.notes,
            createdAtEpochMs = baseTimeMs + idx,
        )
    }
