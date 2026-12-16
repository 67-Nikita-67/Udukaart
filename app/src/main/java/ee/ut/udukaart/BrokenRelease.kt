package ee.ut.udukaart

import java.util.Base64
import java.util.Locale

data class CiSigningConfig(
    val keystoreBytes: ByteArray,
    val storePassword: String,
    val keyAlias: String,
    val keyPassword: String
) {

    override fun toString(): String =
        "CiSigningConfig(redacted)"
}

object CiSigning {

    val requiredSecrets = listOf(
        "UDUKAART_KEYSTORE_BASE64",
        "UDUKAART_STORE_PASSWORD",
        "UDUKAART_KEY_ALIAS",
        "UDUKAART_KEY_PASSWORD"
    )

    fun fromEnvironment(
        env: Map<String, String> = System.getenv()
    ): CiSigningConfig? {

        if (
            requiredSecrets.any {
                env[it].isNullOrBlank()
            }
        ) {
            return null
        }

        val bytes = try {

            Base64.getDecoder().decode(
                env.getValue(
                    "UDUKAART_KEYSTORE_BASE64"
                )
            )

        } catch (e: IllegalArgumentException) {

            return null
        }

        if (bytes.isEmpty()) {
            return null
        }

        return CiSigningConfig(
            keystoreBytes = bytes,
            storePassword =
                env.getValue(
                    "UDUKAART_STORE_PASSWORD"
                ),
            keyAlias =
                env.getValue(
                    "UDUKAART_KEY_ALIAS"
                ),
            keyPassword =
                env.getValue(
                    "UDUKAART_KEY_PASSWORD"
                )
        )
    }
}

fun trackedKeystores(
    files: List<String>
): List<String> =
    files.filter { path ->

        val name = path.lowercase(Locale.ROOT)

        name.endsWith(".jks") ||
                name.endsWith(".keystore") ||
                name.endsWith(".p12") ||
                name.endsWith(".pfx")
    }

enum class UpdateAction {
    NONE,
    OPTIONAL,
    FORCE
}

fun updateAction(
    installedCode: Int,
    latestCode: Int,
    minSupportedCode: Int = 0,
    stalenessDays: Int = 0
): UpdateAction {

    require(installedCode >= 0)
    require(latestCode >= 0)
    require(minSupportedCode in 0..latestCode)
    require(stalenessDays >= 0)

    return when {

        installedCode >= latestCode ->
            UpdateAction.NONE

        installedCode < minSupportedCode ->
            UpdateAction.FORCE

        stalenessDays >= 7 ->
            UpdateAction.OPTIONAL

        else ->
            UpdateAction.NONE
    }
}

data class Metric(
    val name: String,
    val values: Map<String, String>
)

@Suppress("UNUSED_PARAMETER")
fun visitStartedMetric(
    lat: Double,
    lon: Double,
    city: String
): Metric =
    Metric(
        name = "visit_started",
        values = emptyMap()
    )

fun canSendMetric(
    metric: Metric,
    analyticsEnabled: Boolean
): Boolean {

    return analyticsEnabled &&
            metric.name == "visit_started" &&
            metric.values.isEmpty()
}

data class ReleaseFeatureFlag(
    val key: String,
    val rolloutPercent: Int = 100
)

fun releaseFeatureEnabled(
    flag: ReleaseFeatureFlag,
    remote: Map<String, Boolean>?,
    userBucket: Int
): Boolean {

    require(flag.rolloutPercent in 0..100)
    require(userBucket in 0..99)

    val enabled =
        remote?.get(flag.key) ?: false

    return enabled &&
            userBucket < flag.rolloutPercent
}