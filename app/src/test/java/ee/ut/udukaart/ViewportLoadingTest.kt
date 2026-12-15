package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test
import kotlin.system.measureNanoTime

class ViewportLoadingTest {

    @Test
    fun viewportExpands() {

        val box = BoundingBox(
            59.0,
            59.01,
            24.0,
            24.01
        )

        val expanded =
            expandViewport(box, 100.0)

        assertTrue(
            expanded.minLat < box.minLat
        )

        assertTrue(
            expanded.maxLon > box.maxLon
        )
    }

    @Test
    fun expandedViewportCoversOriginal() {

        val box = BoundingBox(
            59.0,
            59.01,
            24.0,
            24.01
        )

        assertTrue(
            covers(
                expandViewport(box, 500.0),
                box
            )
        )
    }

    @Test
    fun compareLargeNetwork() {

        val segments = (0 until 20000).map { i ->

            val lat =
                59.0 + (i / 200) * 0.0003

            val lon =
                24.0 + (i % 200) * 0.0003

            Segment(
                id = i.toLong(),
                streetId = null,
                name = "",
                points = listOf(
                    Point(lat, lon),
                    Point(lat + 0.0001, lon)
                )
            )
        }

        val route = (0 until 100).map {

            Point(
                59.005 + it * 0.00001,
                24.005
            )
        }

        val index = SegmentIndex(segments)

        val view = BoundingBox(
            59.0,
            59.01,
            24.0,
            24.01
        )

        val visible =
            segmentsInView(segments, view)

        val localIndex =
            SegmentIndex(visible)

        val fullTime = measureNanoTime {

            route.forEach {
                matchPoint(it, segments)
            }
        } / 1_000_000.0

        val indexTime = measureNanoTime {

            route.forEach {
                matchPoint(
                    it,
                    index.near(it)
                )
            }
        } / 1_000_000.0

        val viewportTime = measureNanoTime {

            route.forEach {
                matchPoint(
                    it,
                    localIndex.near(it)
                )
            }
        } / 1_000_000.0

        println("C11 BENCHMARK")
        println("Network: ${segments.size}")
        println("Visible: ${visible.size}")
        println("Full: $fullTime ms")
        println("Index: $indexTime ms")
        println("Viewport: $viewportTime ms")
        println("Device: ${System.getProperty("os.name")}")
        println("Architecture: ${System.getProperty("os.arch")}")

        assertEquals(
            20000,
            segments.size
        )

        assertTrue(
            visible.size < segments.size
        )
    }
}