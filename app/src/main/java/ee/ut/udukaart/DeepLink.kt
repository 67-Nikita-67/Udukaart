package ee.ut.udukaart

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder

sealed interface LinkDestination {

    data class Place(
        val latitude: Double,
        val longitude: Double
    ) : LinkDestination

    data class District(
        val city: String,
        val name: String
    ) : LinkDestination

    data object Album : LinkDestination

    data object Map : LinkDestination

    data object History : LinkDestination
}

enum class LinkError {
    MALFORMED,
    WRONG_SCHEME,
    UNKNOWN_DESTINATION,
    MISSING_PARAMETER,
    UNKNOWN_PARAMETER,
    INVALID_COORDINATE,
    INVALID_PARAMETER,
    LOCKED_CONTENT
}

sealed interface LinkResult {

    data class Accepted(
        val destination: LinkDestination
    ) : LinkResult

    data class Rejected(
        val reason: LinkError
    ) : LinkResult
}

private fun decodeLinkValue(
    value: String
): String =
    URLDecoder.decode(value, "UTF-8")

private fun encodeLinkValue(
    value: String
): String =
    URLEncoder.encode(value, "UTF-8")
        .replace("+", "%20")

fun parseDeepLink(
    text: String,
    unlocked: Boolean = false
): LinkResult {

    fun reject(error: LinkError) =
        LinkResult.Rejected(error)

    if (text.isBlank() || text.length > 2048) {
        return reject(LinkError.MALFORMED)
    }

    try {

        val uri = URI(text)

        if (uri.scheme != "udukaart") {
            return reject(
                LinkError.WRONG_SCHEME
            )
        }

        if (
            uri.rawFragment != null ||
            uri.rawUserInfo != null ||
            uri.port != -1 ||
            !uri.rawPath.isNullOrEmpty()
        ) {
            return reject(
                LinkError.MALFORMED
            )
        }

        val destination =
            uri.host ?: return reject(
                LinkError.MALFORMED
            )

        val parameters =
            mutableMapOf<String, String>()

        val query = uri.rawQuery

        if (!query.isNullOrEmpty()) {

            for (part in query.split("&")) {

                val pieces =
                    part.split("=", limit = 2)

                if (pieces.size != 2) {
                    return reject(
                        LinkError.MALFORMED
                    )
                }

                val key =
                    decodeLinkValue(pieces[0])

                val value =
                    decodeLinkValue(pieces[1])

                if (parameters.containsKey(key)) {
                    return reject(
                        LinkError.INVALID_PARAMETER
                    )
                }

                parameters[key] = value
            }
        }

        return when (destination) {

            "koht" -> {

                if (
                    parameters.keys.any {
                        it !in setOf("lat", "lon")
                    }
                ) {
                    return reject(
                        LinkError.UNKNOWN_PARAMETER
                    )
                }

                val latText =
                    parameters["lat"]
                        ?: return reject(
                            LinkError.MISSING_PARAMETER
                        )

                val lonText =
                    parameters["lon"]
                        ?: return reject(
                            LinkError.MISSING_PARAMETER
                        )

                val latitude =
                    latText.toDoubleOrNull()

                val longitude =
                    lonText.toDoubleOrNull()

                if (
                    latitude == null ||
                    longitude == null ||
                    !latitude.isFinite() ||
                    !longitude.isFinite() ||
                    latitude !in -90.0..90.0 ||
                    longitude !in -180.0..180.0
                ) {

                    return reject(
                        LinkError.INVALID_COORDINATE
                    )
                }

                LinkResult.Accepted(
                    LinkDestination.Place(
                        latitude,
                        longitude
                    )
                )
            }

            "linnaosa" -> {

                if (
                    parameters.keys.any {
                        it !in setOf("city", "name")
                    }
                ) {
                    return reject(
                        LinkError.UNKNOWN_PARAMETER
                    )
                }

                val city =
                    parameters["city"]
                        ?: return reject(
                            LinkError.MISSING_PARAMETER
                        )

                val name =
                    parameters["name"]
                        ?: return reject(
                            LinkError.MISSING_PARAMETER
                        )

                if (
                    city.isBlank() ||
                    name.isBlank() ||
                    city.length > 100 ||
                    name.length > 100 ||
                    city.any { it.isISOControl() } ||
                    name.any { it.isISOControl() }
                ) {
                    return reject(
                        LinkError.INVALID_PARAMETER
                    )
                }

                LinkResult.Accepted(
                    LinkDestination.District(
                        city,
                        name
                    )
                )
            }

            "album" -> {

                if (parameters.isNotEmpty()) {
                    return reject(
                        LinkError.UNKNOWN_PARAMETER
                    )
                }

                LinkResult.Accepted(
                    LinkDestination.Album
                )
            }

            "kaart" -> {

                if (parameters.isNotEmpty()) {
                    return reject(
                        LinkError.UNKNOWN_PARAMETER
                    )
                }

                LinkResult.Accepted(
                    LinkDestination.Map
                )
            }

            "ajalugu" -> {

                if (parameters.isNotEmpty()) {
                    return reject(
                        LinkError.UNKNOWN_PARAMETER
                    )
                }

                if (!unlocked) {

                    reject(
                        LinkError.LOCKED_CONTENT
                    )

                } else {

                    LinkResult.Accepted(
                        LinkDestination.History
                    )
                }
            }

            else -> reject(
                LinkError.UNKNOWN_DESTINATION
            )
        }

    } catch (e: Exception) {

        return reject(LinkError.MALFORMED)
    }
}

fun placeLink(
    latitude: Double,
    longitude: Double
): String {

    require(latitude.isFinite())
    require(longitude.isFinite())
    require(latitude in -90.0..90.0)
    require(longitude in -180.0..180.0)

    return "udukaart://koht" +
            "?lat=$latitude&lon=$longitude"
}

fun districtLink(
    city: String,
    name: String
): String {

    require(city.isNotBlank())
    require(name.isNotBlank())
    require(city.length <= 100)
    require(name.length <= 100)
    require(city.none { it.isISOControl() })
    require(name.none { it.isISOControl() })

    return "udukaart://linnaosa" +
            "?city=${encodeLinkValue(city)}" +
            "&name=${encodeLinkValue(name)}"
}

fun albumLink(): String =
    "udukaart://album"

fun mapLink(): String =
    "udukaart://kaart"

fun historyLink(): String =
    "udukaart://ajalugu"

fun linkErrorMessage(
    error: LinkError
): String = when (error) {

    LinkError.MALFORMED ->
        "Vigane link"

    LinkError.WRONG_SCHEME ->
        "Vale lingi skeem"

    LinkError.UNKNOWN_DESTINATION ->
        "Tundmatu sihtkoht"

    LinkError.MISSING_PARAMETER ->
        "Puuduv parameeter"

    LinkError.UNKNOWN_PARAMETER ->
        "Tundmatu parameeter"

    LinkError.INVALID_COORDINATE ->
        "Vigased koordinaadid"

    LinkError.INVALID_PARAMETER ->
        "Vigane parameeter"

    LinkError.LOCKED_CONTENT ->
        "Sisu on lukustatud"
}