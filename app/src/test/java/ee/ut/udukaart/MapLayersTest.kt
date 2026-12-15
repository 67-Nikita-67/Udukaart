package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test

class MapLayersTest {

    @Test
    fun smallRouteUsesPolyline() {

        assertEquals(
            LayerKind.POLYLINE,
            routeLayer(100)
        )
    }

    @Test
    fun largeRouteUsesTiles() {

        assertEquals(
            LayerKind.TILE,
            routeLayer(20000)
        )
    }

    @Test
    fun toleranceDependsOnZoom() {

        assertTrue(
            routeTolerance(10f) >
                    routeTolerance(18f)
        )
    }

    @Test
    fun straightRouteIsSimplified() {

        val points = (0..100).map {

            Point(
                59.0 + it * 0.0001,
                24.0
            )
        }

        assertEquals(
            2,
            simplify(points, 5.0).size
        )
    }

    @Test
    fun emptyDistrictHasNoPolygon() {

        assertTrue(
            districtHull(emptyList()).isEmpty()
        )
    }
}