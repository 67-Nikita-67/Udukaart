package ee.ut.udukaart

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.*

fun expandViewport(
    box: BoundingBox,
    meters: Double
): BoundingBox {

    val latitude =
        (box.minLat + box.maxLat) / 2.0

    val latDegrees =
        meters / 111320.0

    val lonDegrees =
        meters / (
                111320.0 *
                        cos(Math.toRadians(latitude))
                            .coerceAtLeast(0.01)
                )

    return box.expand(
        latDegrees,
        lonDegrees
    )
}

fun covers(
    outer: BoundingBox,
    inner: BoundingBox
): Boolean =
    outer.minLat <= inner.minLat &&
            outer.maxLat >= inner.maxLat &&
            outer.minLon <= inner.minLon &&
            outer.maxLon >= inner.maxLon

class ViewportLoading(
    private val dao: SegmentDao
) {

    private var loadedCity: String? = null

    private var loadedBox: BoundingBox? = null

    private var loaded =
        emptyList<Segment>()

    suspend fun load(
        city: String,
        viewport: BoundingBox
    ): List<Segment> =
        withContext(Dispatchers.IO) {

            val old = loadedBox

            if (
                loadedCity == city &&
                old != null &&
                covers(old, viewport)
            ) {

                return@withContext loaded
            }

            val longest =
                dao.longestSegment(city)

            val cacheBox = expandViewport(
                viewport,
                500.0
            )

            val queryBox = expandViewport(
                cacheBox,
                longest
            )

            val result =
                dao.networkInView(
                    city,
                    queryBox.minLat,
                    queryBox.maxLat,
                    queryBox.minLon,
                    queryBox.maxLon
                ).map {
                    it.toMapSegment()
                }

            loadedCity = city

            loadedBox = cacheBox

            loaded = result

            result
        }

    fun invalidate() {

        loadedCity = null

        loadedBox = null

        loaded = emptyList()
    }
}