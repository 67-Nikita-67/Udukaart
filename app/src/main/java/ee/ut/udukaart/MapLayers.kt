package ee.ut.udukaart

enum class LayerKind {
    TILE,
    POLYLINE,
    POLYGON
}

const val MAX_ROUTE_POINTS = 10000

fun routeLayer(
    pointCount: Int
): LayerKind =
    if (pointCount > MAX_ROUTE_POINTS) {
        LayerKind.TILE
    } else {
        LayerKind.POLYLINE
    }

fun routeTolerance(zoom: Float): Double =
    when {
        zoom >= 18f -> 1.0
        zoom >= 15f -> 5.0
        zoom >= 12f -> 20.0
        else -> 100.0
    }

fun districtHull(
    segments: List<Segment>
): List<Point> {

    val points = segments
        .flatMap { it.points }
        .distinct()
        .sortedWith(
            compareBy<Point> { it.lon }
                .thenBy { it.lat }
        )

    if (points.size < 3) {
        return emptyList()
    }

    fun cross(
        a: Point,
        b: Point,
        c: Point
    ): Double =
        (b.lon - a.lon) *
                (c.lat - a.lat) -
                (b.lat - a.lat) *
                (c.lon - a.lon)

    val lower =
        mutableListOf<Point>()

    for (p in points) {

        while (
            lower.size >= 2 &&
            cross(
                lower[lower.size - 2],
                lower.last(),
                p
            ) <= 0
        ) {
            lower.removeAt(lower.lastIndex)
        }

        lower.add(p)
    }

    val upper =
        mutableListOf<Point>()

    for (p in points.asReversed()) {

        while (
            upper.size >= 2 &&
            cross(
                upper[upper.size - 2],
                upper.last(),
                p
            ) <= 0
        ) {
            upper.removeAt(upper.lastIndex)
        }

        upper.add(p)
    }

    return lower.dropLast(1) +
            upper.dropLast(1)
}

/*
Valikureegel:

TILE:
Kogu maailma kattev udu.
Rohkem kui 10 000 rajapunkti.

POLYLINE:
Kuni 10 000 punkti.
Sageli muutuv tänane rada.
Lihtsustamise tolerants sõltub suumist.

POLYGON:
Suletud alla vähemalt kolme punktiga.
Linnaosa ümbris, täide ja äärejoon.

10 000 on esialgne katsepiir.
Seda tuleb mõõtmisega kontrollida.
*/