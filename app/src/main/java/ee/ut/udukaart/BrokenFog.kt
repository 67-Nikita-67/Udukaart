package ee.ut.udukaart

import com.google.android.gms.maps.model.Tile
import com.google.android.gms.maps.model.TileProvider

fun BoundingBox.simpleOverlaps(
    other: BoundingBox
): Boolean =
    minLat <= other.maxLat &&
            other.minLat <= maxLat &&
            minLon <= other.maxLon &&
            other.minLon <= maxLon

class SimpleFogProvider(
    private val state: FogState,
    private val cityBox: () -> BoundingBox?
) : TileProvider {

    private val provider =
        FogTileProvider(state)

    override fun getTile(
        x: Int,
        y: Int,
        zoom: Int
    ): Tile {

        return provider.getTile(
            x,
            y,
            zoom
        )
    }
}

class SimplePendingFog(
    private val fog: FogState,
    private val record:
    suspend (TrackPoint) -> List<SpanWrite>
) {

    suspend fun onPoint(point: TrackPoint) {

        val p = Point(
            point.latitude,
            point.longitude
        )

        val guess = fog.near(p)
            .minByOrNull {
                distanceToPolyline(
                    p,
                    it.points
                )
            }
            ?.takeIf {
                distanceToPolyline(
                    p,
                    it.points
                ) <= MATCH_THRESHOLD_M
            }

        if (guess != null) {

            fog.showPending(
                guess.id,
                meterAlong(p, guess)
            )
        }

        try {

            record(point)

        } finally {

            if (guess != null) {

                fog.clearPending(guess.id)
            }
        }
    }
}