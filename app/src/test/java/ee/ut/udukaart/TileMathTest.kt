package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test

class TileMathTest {

    @Test
    fun worldAtZero() {

        assertEquals(
            256.0,
            worldSizePixels(0),
            0.001
        )
    }

    @Test
    fun zoomDoublesWorld() {

        assertEquals(
            worldSizePixels(14) * 2,
            worldSizePixels(15),
            0.001
        )
    }

    @Test
    fun equatorInCentre() {

        assertEquals(
            128.0,
            latToPixelY(0.0, 0),
            0.001
        )
    }

    @Test
    fun northHasSmallerY() {

        assertTrue(
            latToPixelY(60.0, 14) <
                    latToPixelY(50.0, 14)
        )
    }

    @Test
    fun coordinatesRoundTrip() {

        val lat = 59.437
        val lon = 24.7536

        assertEquals(
            lat,
            pixelYToLat(
                latToPixelY(lat, 16),
                16
            ),
            0.000001
        )

        assertEquals(
            lon,
            pixelXToLon(
                lonToPixelX(lon, 16),
                16
            ),
            0.000001
        )
    }

    @Test
    fun corridorWidthChangesWithZoom() {

        assertEquals(
            metersToPixels(24.0, 59.0, 14) * 2,
            metersToPixels(24.0, 59.0, 15),
            0.001f
        )
    }
}