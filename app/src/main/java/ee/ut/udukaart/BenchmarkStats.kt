package ee.ut.udukaart

import kotlin.math.ceil

data class BenchmarkSummary(

    val count: Int,

    val minimum: Double,

    val maximum: Double,

    val median: Double,

    val p95: Double
)

fun benchmarkMedian(
    values: List<Double>
): Double {

    require(values.isNotEmpty())

    require(
        values.all {
            it.isFinite() && it >= 0.0
        }
    )

    val sorted = values.sorted()

    val middle =
        sorted.size / 2

    return if (
        sorted.size % 2 == 0
    ) {

        (
                sorted[middle - 1] +
                        sorted[middle]
                ) / 2.0

    } else {

        sorted[middle]
    }
}

fun benchmarkPercentile(
    values: List<Double>,
    percentile: Double
): Double {

    require(values.isNotEmpty())

    require(
        percentile > 0.0 &&
                percentile <= 100.0
    )

    require(

        values.all {

            it.isFinite() &&
                    it >= 0.0
        }
    )

    val sorted =
        values.sorted()

    val rank =
        ceil(
            percentile / 100.0 *
                    sorted.size
        ).toInt()

    return sorted[
        (rank - 1)
            .coerceIn(
                0,
                sorted.lastIndex
            )
    ]
}

fun benchmarkSummary(
    values: List<Double>
): BenchmarkSummary {

    require(values.isNotEmpty())

    return BenchmarkSummary(

        count = values.size,

        minimum = values.minOrNull()!!,

        maximum = values.maxOrNull()!!,

        median = benchmarkMedian(values),

        p95 = benchmarkPercentile(
            values,
            95.0
        )
    )
}

fun benchmarkImprovement(
    before: Double,
    after: Double
): Double {

    require(before.isFinite())

    require(after.isFinite())

    require(before > 0.0)

    require(after >= 0.0)

    return (
            (before - after) / before
            ) * 100.0
}