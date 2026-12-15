package ee.ut.udukaart

import kotlin.math.*

const val TILE_SIZE = 256
const val MAX_LATITUDE = 85.05112878

data class TileId(
    val zoom: Int,
    val x: Int,
    val y: Int
) {
    val gridSize: Int
        get() = 1 shl zoom
}

fun BoundingBox.contains(
    lat: Double,
    lon: Double
): Boolean =
    lat in minLat..maxLat &&
            lon in minLon..maxLon

fun BoundingBox.expand(
    degrees: Double,
    lonDegrees: Double = degrees
): BoundingBox = BoundingBox(
    minLat = minLat - degrees,
    maxLat = maxLat + degrees,
    minLon = minLon - lonDegrees,
    maxLon = maxLon + lonDegrees
)

fun worldSizePixels(zoom: Int): Double =
    TILE_SIZE.toDouble() * 2.0.pow(zoom)

fun lonToPixelX(
    lon: Double,
    zoom: Int
): Double =
    (lon + 180.0) / 360.0 *
            worldSizePixels(zoom)

fun latToPixelY(
    lat: Double,
    zoom: Int
): Double {

    val clamped =
        lat.coerceIn(
            -MAX_LATITUDE,
            MAX_LATITUDE
        )

    val radians = clamped * PI / 180.0

    val y = asinh(tan(radians))

    return (1.0 - y / PI) / 2.0 *
            worldSizePixels(zoom)
}

fun pixelXToLon(
    x: Double,
    zoom: Int
): Double =
    x / worldSizePixels(zoom) *
            360.0 - 180.0

fun pixelYToLat(
    y: Double,
    zoom: Int
): Double {

    val n = PI * (
            1.0 - 2.0 * y /
                    worldSizePixels(zoom)
            )

    return atan(sinh(n)) * 180.0 / PI
}

fun tileOf(
    lat: Double,
    lon: Double,
    zoom: Int
): TileId {

    val size = 1 shl zoom

    val x = floor(
        lonToPixelX(lon, zoom) / TILE_SIZE
    ).toInt()

    val y = floor(
        latToPixelY(lat, zoom) / TILE_SIZE
    ).toInt()

    return TileId(
        zoom,
        x.coerceIn(0, size - 1),
        y.coerceIn(0, size - 1)
    )
}

fun tileBounds(tile: TileId): BoundingBox {

    val north = pixelYToLat(
        tile.y.toDouble() * TILE_SIZE,
        tile.zoom
    )

    val south = pixelYToLat(
        (tile.y + 1).toDouble() * TILE_SIZE,
        tile.zoom
    )

    val west = pixelXToLon(
        tile.x.toDouble() * TILE_SIZE,
        tile.zoom
    )

    val east = pixelXToLon(
        (tile.x + 1).toDouble() * TILE_SIZE,
        tile.zoom
    )

    return BoundingBox(
        minLat = south,
        maxLat = north,
        minLon = west,
        maxLon = east
    )
}

fun pointInTile(
    lat: Double,
    lon: Double,
    tile: TileId
): Pair<Float, Float> {

    val px =
        lonToPixelX(lon, tile.zoom) -
                tile.x.toDouble() * TILE_SIZE

    val py =
        latToPixelY(lat, tile.zoom) -
                tile.y.toDouble() * TILE_SIZE

    return px.toFloat() to py.toFloat()
}

fun metersPerPixel(
    lat: Double,
    zoom: Int
): Double {

    val equator = 40_075_016.686

    return equator *
            cos(lat * PI / 180.0) /
            worldSizePixels(zoom)
}

fun metersToPixels(
    meters: Double,
    lat: Double,
    zoom: Int
): Float =
    (meters / metersPerPixel(lat, zoom))
        .toFloat()

fun zoomForResolution(
    metersPerPixel: Double,
    lat: Double
): Int {

    val equator = 40_075_016.686

    val exact = ln(
        equator * cos(lat * PI / 180.0) /
                (metersPerPixel * TILE_SIZE)
    ) / ln(2.0)

    return ceil(exact)
        .toInt()
        .coerceIn(0, 21)
}