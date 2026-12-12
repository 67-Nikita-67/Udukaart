package ee.ut.udukaart

const val WINDOW_JUMP_M = 50.0
const val WINDOW_RETURN_M = 25.0

fun isSingleJump(
    previous: TrackPoint,
    middle: TrackPoint,
    next: TrackPoint,
    jumpMeters: Double = WINDOW_JUMP_M,
    returnMeters: Double = WINDOW_RETURN_M
): Boolean {

    val before =
        distanceMeters(previous, middle)

    val after =
        distanceMeters(middle, next)

    val direct =
        distanceMeters(previous, next)

    return before > jumpMeters &&
            after > jumpMeters &&
            direct <= returnMeters
}

fun pairwiseFilter(
    points: List<TrackPoint>,
    maxAccuracyM: Float = MAX_ACCURACY_M
): List<TrackPoint> {

    val accepted =
        mutableListOf<TrackPoint>()

    for (point in points) {

        if (
            judge(
                accepted.lastOrNull(),
                point,
                maxAccuracyM
            ) == PointVerdict.Accepted
        ) {
            accepted.add(point)
        }
    }

    return accepted
}

fun windowFilter(
    points: List<TrackPoint>,
    jumpMeters: Double = WINDOW_JUMP_M,
    returnMeters: Double = WINDOW_RETURN_M
): List<TrackPoint> {

    val filtered =
        pairwiseFilter(points)

    if (filtered.size < 3) {
        return filtered
    }

    val result =
        mutableListOf<TrackPoint>()

    result.add(filtered.first())

    for (i in 1 until filtered.lastIndex) {

        val previous = result.last()

        val middle = filtered[i]

        val next = filtered[i + 1]

        if (
            !isSingleJump(
                previous,
                middle,
                next,
                jumpMeters,
                returnMeters
            )
        ) {
            result.add(middle)
        }
    }

    result.add(filtered.last())

    return pairwiseFilter(result)
}