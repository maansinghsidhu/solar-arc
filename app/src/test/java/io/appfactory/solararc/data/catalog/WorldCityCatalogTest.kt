package io.appfactory.solararc.data.catalog

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class WorldCityCatalogTest {
    @Test
    fun bundledCatalog_hasAtLeast500ValidWorldCities() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = WorldCityCatalog(context)
        val cities = catalog.allCities()

        assertTrue("Expected >= 500 world cities, found ${cities.size}", cities.size >= 500)
        val distinctIds = cities.map { it.id }.toSet()
        assertEquals("City IDs must be unique", cities.size, distinctIds.size)

        for (city in cities) {
            assertTrue(city.name.isNotBlank())
            assertTrue(city.countryName.isNotBlank())
            assertTrue(city.latitude in -90.0..90.0)
            assertTrue(city.longitude in -180.0..180.0)
            // Verify every timezoneId parses with java.time.ZoneId
            ZoneId.of(city.timezoneId)
        }
    }

    @Test
    fun searchAndNearestCity_returnsAccurateMatches() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = WorldCityCatalog(context)

        val tokyoResults = catalog.search("tokyo", limit = 5)
        assertTrue(tokyoResults.isNotEmpty())
        assertEquals("Tokyo", tokyoResults.first().name)

        val nearest = catalog.findNearest(latitudeDeg = 35.68, longitudeDeg = 139.65, limit = 3)
        assertEquals(3, nearest.size)
        assertEquals("Tokyo", nearest.first().name)
    }
}
