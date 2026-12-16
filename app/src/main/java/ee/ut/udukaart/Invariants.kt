package ee.ut.udukaart

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

const val INVARIANT_SEED_COUNT = 100

fun generateWalkingTrack(
    seed: Int,
    count: Int? = null,
    start: Point = Point(
        59.437,
        24.745
    )
): List<Point> {

    val random = Random(seed)

    val size =
        count ?: random.nextInt(20, 101)

    require(size >= 0)

    if (size == 0) {

        return emptyList()
    }

    var latitude = start.lat

    var longitude = start.lon

    var direction =
        random.nextDouble(
            0.0,
            Math.PI * 2.0
        )

    val result = mutableListOf<Point>()

    result.add(
        Point(latitude, longitude)
    )

    repeat(size - 1) {

        val stepMeters =
            random.nextDouble(
                0.5,
                2.0
            )

        direction += random.nextDouble(
            -0.5,
            0.5
        )

        if (random.nextInt(10) == 0) {

            direction += random.nextDouble(
                -Math.PI / 2.0,
                Math.PI / 2.0
            )
        }

        val north =
            cos(direction) * stepMeters

        val east =
            sin(direction) * stepMeters

        latitude += north / 111320.0

        longitude += east / (
                111320.0 *
                        cos(Math.toRadians(latitude))
                )

        result.add(
            Point(
                latitude,
                longitude
            )
        )
    }

    return result
}

fun invariantNetwork(): List<Segment> {

    val center = Point(
        59.437,
        24.745
    )

    return listOf(

        Segment(
            id = 1L,
            streetId = 1L,
            name = "North",
            points = listOf(
                center,
                Point(
                    59.439,
                    24.745
                )
            )
        ),

        Segment(
            id = 2L,
            streetId = 2L,
            name = "South",
            points = listOf(
                center,
                Point(
                    59.435,
                    24.745
                )
            )
        ),

        Segment(
            id = 3L,
            streetId = 3L,
            name = "East",
            points = listOf(
                center,
                Point(
                    59.437,
                    24.748
                )
            )
        ),

        Segment(
            id = 4L,
            streetId = 4L,
            name = "West",
            points = listOf(
                center,
                Point(
                    59.437,
                    24.742
                )
            )
        )
    )
}

fun invariantMatches(
    track: List<Point>,
    network: List<Segment>
): Set<Long> {

    val index =
        SegmentIndex(network)

    return track.mapNotNull { point ->

        matchPoint(
            point,
            index.near(point)
        )?.segmentId

    }.toSet()
}

fun invariantCoverage(
    matchedIds: Set<Long>,
    network: List<Segment>
): Double {

    val total =
        network.sumOf {
            it.lengthMeters
        }

    if (total <= 0.0) {

        return 0.0
    }

    val opened =
        network.filter {

            it.id in matchedIds

        }.sumOf {

            it.lengthMeters
        }

    return opened / total
}

fun coverageHistory(
    track: List<Point>,
    network: List<Segment>
): List<Double> {

    val index =
        SegmentIndex(network)

    val matched =
        mutableSetOf<Long>()

    val result =
        mutableListOf(0.0)

    for (point in track) {

        val match =
            matchPoint(
                point,
                index.near(point)
            )

        if (match != null) {

            matched.add(
                match.segmentId
            )
        }

        result.add(
            invariantCoverage(
                matched,
                network
            )
        )
    }

    return result
}