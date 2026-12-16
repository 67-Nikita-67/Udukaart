package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test
import java.util.Base64

class BrokenReleaseTest {

    private val fakeKey =
        byteArrayOf(1, 2, 3, 4)

    private val validEnv = mapOf(
        "UDUKAART_KEYSTORE_BASE64" to
                Base64.getEncoder()
                    .encodeToString(fakeKey),

        "UDUKAART_STORE_PASSWORD" to
                "test-store-password",

        "UDUKAART_KEY_ALIAS" to
                "test-alias",

        "UDUKAART_KEY_PASSWORD" to
                "test-key-password"
    )

    @Test
    fun missingSecretsAreRejected() {

        assertNull(
            CiSigning.fromEnvironment(
                emptyMap()
            )
        )
    }

    @Test
    fun everySecretIsRequired() {

        for (key in CiSigning.requiredSecrets) {

            assertNull(
                "Missing secret: $key",
                CiSigning.fromEnvironment(
                    validEnv - key
                )
            )
        }
    }

    @Test
    fun validSecretsDecodeKey() {

        val config =
            CiSigning.fromEnvironment(validEnv)

        assertNotNull(config)

        assertArrayEquals(
            fakeKey,
            config!!.keystoreBytes
        )

        assertEquals(
            "test-alias",
            config.keyAlias
        )
    }

    @Test
    fun invalidBase64IsRejected() {

        val env = validEnv + (
                "UDUKAART_KEYSTORE_BASE64" to "invalid!"
                )

        assertNull(
            CiSigning.fromEnvironment(env)
        )
    }

    @Test
    fun secretsAreNotPrinted() {

        val config =
            CiSigning.fromEnvironment(validEnv)!!

        assertFalse(
            config.toString()
                .contains("test-store-password")
        )

        assertFalse(
            config.toString()
                .contains("test-key-password")
        )
    }

    @Test
    fun trackedKeyIsDetected() {

        assertEquals(
            listOf(
                "ci/upload.jks",
                "keys/test.keystore"
            ),
            trackedKeystores(
                listOf(
                    "README.md",
                    "ci/upload.jks",
                    "keys/test.keystore"
                )
            )
        )
    }

    @Test
    fun ordinaryFilesAreAllowed() {

        assertTrue(
            trackedKeystores(
                listOf("README.md", "MainActivity.kt")
            ).isEmpty()
        )
    }

    @Test
    fun compatibleVersionIsNotForced() {

        assertEquals(
            UpdateAction.NONE,
            updateAction(100, 101, 90, 1)
        )
    }

    @Test
    fun incompatibleVersionIsForced() {

        assertEquals(
            UpdateAction.FORCE,
            updateAction(80, 101, 90, 1)
        )
    }

    @Test
    fun oldCompatibleVersionIsOptional() {

        assertEquals(
            UpdateAction.OPTIONAL,
            updateAction(100, 101, 90, 30)
        )
    }

    @Test
    fun latestVersionNeedsNoUpdate() {

        assertEquals(
            UpdateAction.NONE,
            updateAction(101, 101, 90, 30)
        )
    }

    @Test
    fun analyticsHasNoLocation() {

        assertTrue(
            visitStartedMetric(
                59.437,
                24.745,
                "Tallinn"
            ).values.isEmpty()
        )
    }

    @Test
    fun analyticsRequiresConsent() {

        val metric =
            visitStartedMetric(
                59.437,
                24.745,
                "Tallinn"
            )

        assertFalse(
            canSendMetric(metric, false)
        )

        assertTrue(
            canSendMetric(metric, true)
        )
    }

    @Test
    fun roundedCoordinatesAreRejected() {

        val metric = Metric(
            "visit_started",
            mapOf(
                "lat" to "59.437",
                "lon" to "24.745"
            )
        )

        assertFalse(
            canSendMetric(metric, true)
        )
    }

    @Test
    fun offlineFeatureIsDisabled() {

        assertFalse(
            releaseFeatureEnabled(
                ReleaseFeatureFlag("new_fog"),
                null,
                0
            )
        )
    }

    @Test
    fun featureRespectsPercentage() {

        val flag =
            ReleaseFeatureFlag("new_fog", 20)

        val remote =
            mapOf("new_fog" to true)

        assertTrue(
            releaseFeatureEnabled(
                flag, remote, 19
            )
        )

        assertFalse(
            releaseFeatureEnabled(
                flag, remote, 20
            )
        )
    }

    @Test
    fun serverCanDisableFeature() {

        assertFalse(
            releaseFeatureEnabled(
                ReleaseFeatureFlag("new_fog"),
                mapOf("new_fog" to false),
                0
            )
        )
    }
}