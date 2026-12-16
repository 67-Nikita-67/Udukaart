package ee.ut.udukaart

private val releaseVersionPattern =
    Regex(
        """^(\d+)\.(\d+)\.(\d+)(?:-rc([1-9]\d?))?$"""
    )

fun versionCodeOf(
    versionName: String
): Int {

    val match =
        releaseVersionPattern.matchEntire(
            versionName
        ) ?: throw IllegalArgumentException(
            "Invalid version: $versionName"
        )

    val major =
        match.groupValues[1].toInt()

    val minor =
        match.groupValues[2].toInt()

    val patch =
        match.groupValues[3].toInt()

    val suffix =
        match.groupValues[4]

    require(major in 0..99)

    require(minor in 0..99)

    require(patch in 0..99)

    val slot =
        if (suffix.isEmpty()) {

            99

        } else {

            suffix.toInt().also {

                require(it in 1..98)
            }
        }

    return major * 1_000_000 +
            minor * 10_000 +
            patch * 100 +
            slot
}