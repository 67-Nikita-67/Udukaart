package ee.ut.udukaart

import java.util.Locale
import kotlin.math.floor
import kotlin.math.abs

enum class DistanceUnit {
    METRIC,
    IMPERIAL
}

const val METERS_PER_MILE = 1609.344

const val METERS_PER_FOOT = 0.3048

data class UnitLabels(
    val kilometers: String = "%1\$s km",
    val meters: String = "%1\$s m",
    val miles: String = "%1\$s mi",
    val feet: String = "%1\$s ft"
)

fun formatDistance(
    meters: Double,
    locale: Locale,
    unit: DistanceUnit,
    labels: UnitLabels = UnitLabels()
): String {

    require(meters.isFinite())
    require(meters >= 0.0)

    return when {

        unit == DistanceUnit.IMPERIAL &&
                meters >= METERS_PER_MILE -> {

            String.format(
                locale,
                labels.miles,
                String.format(
                    locale,
                    "%.1f",
                    meters / METERS_PER_MILE
                )
            )
        }

        unit == DistanceUnit.IMPERIAL -> {

            String.format(
                locale,
                labels.feet,
                String.format(
                    locale,
                    "%.0f",
                    meters / METERS_PER_FOOT
                )
            )
        }

        meters >= 1000.0 -> {

            String.format(
                locale,
                labels.kilometers,
                String.format(
                    locale,
                    "%.1f",
                    meters / 1000.0
                )
            )
        }

        else -> {

            String.format(
                locale,
                labels.meters,
                String.format(
                    locale,
                    "%.0f",
                    meters
                )
            )
        }
    }
}

fun formatPercent(
    fraction: Double,
    locale: Locale
): String {

    require(fraction.isFinite())

    val percent =
        fraction.coerceIn(0.0, 1.0) * 100.0

    val rounded =
        floor(percent * 10.0 + 1e-9) / 10.0

    return String.format(
        locale,
        "%.1f%%",
        rounded
    )
}

fun formatCoordinateForFile(
    value: Double
): String {

    require(value.isFinite())

    return String.format(
        Locale.US,
        "%.6f",
        value
    )
}

enum class PluralForm {
    ZERO,
    ONE,
    TWO,
    FEW,
    MANY,
    OTHER
}

fun pluralFormsFor(
    language: String
): Int = when (language) {

    "et", "en" -> 2

    "ru" -> 3

    "ar" -> 6

    "ja", "zh" -> 1

    else -> 2
}

fun russianPluralForm(
    count: Int
): PluralForm {

    val number = abs(count.toLong())

    val mod10 = number % 10

    val mod100 = number % 100

    return when {

        mod10 == 1L &&
                mod100 != 11L ->
            PluralForm.ONE

        mod10 in 2L..4L &&
                mod100 !in 12L..14L ->
            PluralForm.FEW

        else ->
            PluralForm.MANY
    }
}

fun estonianPluralForm(
    count: Int
): PluralForm =

    if (count == 1) {

        PluralForm.ONE

    } else {

        PluralForm.OTHER
    }