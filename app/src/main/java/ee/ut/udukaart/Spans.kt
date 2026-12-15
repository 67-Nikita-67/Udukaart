package ee.ut.udukaart

import kotlin.math.*

const val SINGLE_POINT_WINDOW_M = 10.0
const val RUN_PAUSE_MS = 30_000L

data class Placement(
    val segmentId: Long,
    val meter: Double,
    val timeMillis: Long
)

data class Piece(
    val segmentId: Long,
    val fromM: Double,
    val toM: Double
)

sealed interface SpanWrite {

    val segmentId: Long

    data class Insert(
        override val segmentId: Long,
        val fromM: Double,
        val toM: Double,
        val openedAtMillis: Long
    ) : SpanWrite

    data class Extend(
        override val segmentId: Long,
        val spanId: Long,
        val fromM: Double,
        val toM: Double
    ) : SpanWrite
}

fun meterAlong(
    point: Point,
    segment: Segment
): Double {

    var offset = 0.0
    var nearest = Double.POSITIVE_INFINITY
    var result = 0.0

    for ((a, b) in segment.points.zipWithNext()) {

        val length = metersBetween(a, b)

        val (distance, fraction) =
            distanceToSegment(point, a, b)

        if (distance < nearest) {

            nearest = distance

            result =
                offset + fraction * length
        }

        offset += length
    }

    return result.coerceIn(
        0.0,
        segment.lengthMeters
    )
}

fun pointAtMeter(
    segment: Segment,
    meter: Double
): Point {

    var remaining = meter.coerceIn(
        0.0,
        segment.lengthMeters
    )

    for ((a, b) in segment.points.zipWithNext()) {

        val length = metersBetween(a, b)

        if (remaining <= length && length > 0) {

            val t = remaining / length

            return Point(
                a.lat + (b.lat - a.lat) * t,
                a.lon + (b.lon - a.lon) * t
            )
        }

        remaining -= length
    }

    return segment.points.last()
}

fun place(
    point: TrackPoint,
    candidates: List<Segment>
): Placement? {

    val p = Point(
        point.latitude,
        point.longitude
    )

    val segment = candidates.minByOrNull {
        distanceToPolyline(p, it.points)
    } ?: return null

    if (
        distanceToPolyline(p, segment.points) >
        MATCH_THRESHOLD_M
    ) {
        return null
    }

    return Placement(
        segment.id,
        meterAlong(p, segment),
        point.timeMillis
    )
}

fun window(
    segment: Segment,
    at: Placement
): Piece = Piece(
    segment.id,
    (at.meter - SINGLE_POINT_WINDOW_M)
        .coerceAtLeast(0.0),
    (at.meter + SINGLE_POINT_WINDOW_M)
        .coerceAtMost(segment.lengthMeters)
)

fun piecesFor(
    previous: Placement?,
    next: Placement,
    segments: Map<Long, Segment>
): List<Piece> {

    val segment =
        segments[next.segmentId]
            ?: return emptyList()

    val current = window(segment, next)

    if (
        previous == null ||
        previous.segmentId != next.segmentId ||
        next.timeMillis - previous.timeMillis >
        RUN_PAUSE_MS
    ) {
        return listOf(current)
    }

    val earlier = window(segment, previous)

    return listOf(
        Piece(
            segment.id,
            min(earlier.fromM, current.fromM),
            max(earlier.toM, current.toM)
        )
    )
}

fun subtractOpened(
    piece: Piece,
    opened: List<OpenedSpanEntity>
): List<Piece> {

    var parts = listOf(piece)

    for (span in opened) {

        if (span.segmentId != piece.segmentId) {
            continue
        }

        parts = parts.flatMap { part ->

            if (
                span.toM <= part.fromM ||
                span.fromM >= part.toM
            ) {
                listOf(part)
            } else {

                buildList {

                    if (span.fromM > part.fromM) {
                        add(
                            part.copy(
                                toM = span.fromM
                            )
                        )
                    }

                    if (span.toM < part.toM) {
                        add(
                            part.copy(
                                fromM = span.toM
                            )
                        )
                    }
                }
            }
        }
    }

    return parts.filter {
        it.toM - it.fromM > 0.01
    }
}