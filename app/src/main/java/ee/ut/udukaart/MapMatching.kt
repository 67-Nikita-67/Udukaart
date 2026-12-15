package ee.ut.udukaart

import kotlin.math.*

const val MATCH_THRESHOLD_M = 25.0
const val INDEX_CELL_M = 200.0

data class Segment(
    val id: Long,
    val streetId: Long?,
    val name: String,
    val points: List<Point>,
    val oneWay: Boolean = false,
    val footOnly: Boolean = false,
    val district: String? = null,
    val startNode: Long? = null,
    val endNode: Long? = null
) {

    val lengthMeters: Double =
        polylineLengthMeters(points)

    val bounds: BoundingBox = BoundingBox(
        minLat = points.minOf { it.lat },
        maxLat = points.maxOf { it.lat },
        minLon = points.minOf { it.lon },
        maxLon = points.maxOf { it.lon }
    )
}

fun metersBetween(
    a: Point,
    b: Point
): Double {

    val dy = (b.lat - a.lat) * 111320.0

    val dx =
        (b.lon - a.lon) * 111320.0 *
                cos(Math.toRadians(
                    (a.lat + b.lat) / 2.0
                ))

    return hypot(dx, dy)
}

fun polylineLengthMeters(
    points: List<Point>
): Double =
    points.zipWithNext().sumOf { (a, b) ->
        metersBetween(a, b)
    }

fun distanceToSegment(
    point: Point,
    a: Point,
    b: Point
): Pair<Double, Double> {

    val scale =
        111320.0 * cos(Math.toRadians(a.lat))

    val bx = (b.lon - a.lon) * scale
    val by = (b.lat - a.lat) * 111320.0

    val px = (point.lon - a.lon) * scale
    val py = (point.lat - a.lat) * 111320.0

    val lengthSquared = bx * bx + by * by

    val t = if (lengthSquared == 0.0) {
        0.0
    } else {
        ((px * bx + py * by) / lengthSquared)
            .coerceIn(0.0, 1.0)
    }

    val distance =
        hypot(px - t * bx, py - t * by)

    return distance to t
}

fun distanceToPolyline(
    point: Point,
    points: List<Point>
): Double =
    points.zipWithNext()
        .minOfOrNull { (a, b) ->
            distanceToSegment(point, a, b).first
        } ?: Double.POSITIVE_INFINITY

data class Match(
    val segmentId: Long,
    val distanceMeters: Double
)

fun matchPoint(
    point: Point,
    segments: List<Segment>,
    threshold: Double = MATCH_THRESHOLD_M
): Match? {

    return segments.map { segment ->
        Match(
            segment.id,
            distanceToPolyline(
                point,
                segment.points
            )
        )
    }.minByOrNull {
        it.distanceMeters
    }?.takeIf {
        it.distanceMeters <= threshold
    }
}

fun matchTrack(
    points: List<Point>,
    segments: List<Segment>
): List<Match?> =
    points.map {
        matchPoint(it, segments)
    }

class SegmentIndex(
    segments: List<Segment>
) {

    private val cellSize =
        INDEX_CELL_M / 111320.0

    private val longitudeSize =
        INDEX_CELL_M /
                (111320.0 * cos(Math.toRadians(59.0)))

    private val cells =
        mutableMapOf<Pair<Int, Int>, MutableList<Segment>>()

    private fun x(lon: Double): Int =
        floor(lon / longitudeSize).toInt()

    private fun y(lat: Double): Int =
        floor(lat / cellSize).toInt()

    init {

        for (segment in segments) {

            val b = segment.bounds

            for (i in x(b.minLon)..x(b.maxLon)) {
                for (j in y(b.minLat)..y(b.maxLat)) {

                    cells.getOrPut(i to j) {
                        mutableListOf()
                    }.add(segment)
                }
            }
        }
    }

    fun near(point: Point): List<Segment> {

        val result =
            mutableListOf<Segment>()

        val cx = x(point.lon)
        val cy = y(point.lat)

        for (i in cx - 1..cx + 1) {
            for (j in cy - 1..cy + 1) {

                result.addAll(
                    cells[i to j].orEmpty()
                )
            }
        }

        return result.distinctBy { it.id }
    }
}

data class OptimisticFog(
    val opened: Set<Long> = emptySet(),
    val pending: Set<Long> = emptySet()
) {

    fun revealOptimistically(id: Long) =
        copy(pending = pending + id)

    fun confirm(id: Long) =
        copy(
            opened = opened + id,
            pending = pending - id
        )

    fun rollback(id: Long) =
        copy(pending = pending - id)
}

fun simplify(
    points: List<Point>,
    toleranceMeters: Double
): List<Point> {

    if (points.size <= 2) return points

    val a = points.first()
    val b = points.last()

    var maxDistance = 0.0
    var index = 0

    for (i in 1 until points.lastIndex) {

        val distance =
            distanceToSegment(
                points[i], a, b
            ).first

        if (distance > maxDistance) {
            maxDistance = distance
            index = i
        }
    }

    if (maxDistance <= toleranceMeters) {
        return listOf(a, b)
    }

    val left = simplify(
        points.subList(0, index + 1),
        toleranceMeters
    )

    val right = simplify(
        points.subList(index, points.size),
        toleranceMeters
    )

    return left.dropLast(1) + right
}

fun segmentsInView(
    segments: List<Segment>,
    view: BoundingBox
): List<Segment> =
    segments.filter {

        val b = it.bounds

        b.minLat <= view.maxLat &&
                b.maxLat >= view.minLat &&
                b.minLon <= view.maxLon &&
                b.maxLon >= view.minLon
    }