package ee.ut.udukaart

import kotlin.math.*

data class MeterRange(
    val fromM: Double,
    val toM: Double
)

fun mergeRanges(
    ranges: List<MeterRange>
): List<MeterRange> {

    val result =
        mutableListOf<MeterRange>()

    for (range in ranges.sortedBy { it.fromM }) {

        val last = result.lastOrNull()

        if (
            last != null &&
            range.fromM <= last.toM
        ) {

            result[result.lastIndex] =
                MeterRange(
                    last.fromM,
                    max(last.toM, range.toM)
                )

        } else {

            result.add(range)
        }
    }

    return result
}

fun intersectRanges(
    left: List<MeterRange>,
    right: List<MeterRange>
): List<MeterRange> {

    val result =
        mutableListOf<MeterRange>()

    for (a in mergeRanges(left)) {

        for (b in mergeRanges(right)) {

            val from = max(a.fromM, b.fromM)

            val to = min(a.toM, b.toM)

            if (from < to) {

                result.add(
                    MeterRange(from, to)
                )
            }
        }
    }

    return mergeRanges(result)
}

fun sideOf(
    centre: Segment,
    point: Point
): Double {

    val a = centre.points.first()
    val b = centre.points.last()

    return (b.lon - a.lon) *
            (point.lat - a.lat) -
            (b.lat - a.lat) *
            (point.lon - a.lon)
}

fun centreOpened(
    centre: Segment,
    holes: List<FogHole>
): List<MeterRange> {

    val left = mutableListOf<MeterRange>()

    val right = mutableListOf<MeterRange>()

    for (hole in holes) {

        val a = pointAtMeter(
            hole.segment,
            hole.fromM
        )

        val b = pointAtMeter(
            hole.segment,
            hole.toM
        )

        val middle = Point(
            (a.lat + b.lat) / 2,
            (a.lon + b.lon) / 2
        )

        if (
            distanceToPolyline(
                middle,
                centre.points
            ) > 30.0
        ) {
            continue
        }

        val start = meterAlong(a, centre)

        val end = meterAlong(b, centre)

        val range = MeterRange(
            min(start, end),
            max(start, end)
        )

        when {

            sideOf(centre, middle) > 0 ->
                left.add(range)

            sideOf(centre, middle) < 0 ->
                right.add(range)
        }
    }

    return intersectRanges(left, right)
}

fun centreHoles(
    centre: Segment,
    holes: List<FogHole>
): List<FogHole> =
    centreOpened(centre, holes).map {

        FogHole(
            centre,
            it.fromM,
            it.toM
        )
    }