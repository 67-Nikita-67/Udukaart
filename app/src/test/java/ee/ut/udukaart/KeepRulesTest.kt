package ee.ut.udukaart

import java.io.File
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class KeepRulesTest {

    private val exampleSites = listOf(

        KeepSite(
            "ee.ut.udukaart.MainActivity",
            "Android"
        ),

        KeepSite(
            "ee.ut.udukaart.RetentionWorker",
            "WorkManager"
        )
    )

    private val completeSeeds =
        """
        ee.ut.udukaart.MainActivity
        ee.ut.udukaart.RetentionWorker
        """.trimIndent()

    @Test
    fun completeEvidenceIsAccepted() {

        val evidence =
            collectKeepEvidence(
                completeSeeds,
                exampleSites
            )

        assertTrue(

            checkKeepRules(
                evidence,
                "",
                exampleSites
            ).isEmpty()
        )
    }

    @Test
    fun missingClassIsDetected() {

        val evidence =
            collectKeepEvidence(

                "ee.ut.udukaart.MainActivity",

                exampleSites
            )

        val findings =
            checkKeepRules(
                evidence,
                "",
                exampleSites
            )

        assertTrue(

            findings.any {

                it.problem ==
                        KeepProblem.MISSING_SITE &&

                        it.detail ==
                        "ee.ut.udukaart.RetentionWorker"
            }
        )
    }

    @Test
    fun memberEvidenceIsRecognised() {

        val evidence =
            collectKeepEvidence(

                "ee.ut.udukaart.MainActivity: " +
                        "void <init>()",

                listOf(exampleSites.first())
            )

        assertNotNull(
            evidence.single().evidence
        )
    }

    @Test
    fun similarClassNameIsNotEvidence() {

        val evidence =
            collectKeepEvidence(

                "ee.ut.udukaart.MainActivityFake",

                listOf(exampleSites.first())
            )

        assertNull(
            evidence.single().evidence
        )
    }

    @Test
    fun broadPackageRuleIsDetected() {

        val evidence =
            collectKeepEvidence(
                completeSeeds,
                exampleSites
            )

        val findings =
            checkKeepRules(

                evidence,

                "-keep class ee.ut.udukaart.** { *; }",

                exampleSites
            )

        assertTrue(

            findings.any {

                it.problem ==
                        KeepProblem.BROAD_RULE
            }
        )
    }

    @Test
    fun keepingEverythingIsDetected() {

        val evidence =
            collectKeepEvidence(
                completeSeeds,
                exampleSites
            )

        val findings =
            checkKeepRules(

                evidence,

                "-keep class ** { *; }",

                exampleSites
            )

        assertTrue(

            findings.any {

                it.problem ==
                        KeepProblem.BROAD_RULE
            }
        )
    }

    @Test
    fun narrowRuleIsAccepted() {

        val evidence =
            collectKeepEvidence(
                completeSeeds,
                exampleSites
            )

        assertTrue(

            checkKeepRules(

                evidence,

                "-keep class " +
                        "ee.ut.udukaart.RetentionWorker",

                exampleSites

            ).isEmpty()
        )
    }

    @Test
    fun ruleSourcesAreRead() {

        val text =
            """
            # The proguard configuration file for the following section is app/proguard-rules.pro
            -keep class example.First
            # The proguard configuration file for the following section is retrofit/proguard.txt
            -keepattributes Signature
            """.trimIndent()

        assertEquals(

            setOf(
                "app/proguard-rules.pro",
                "retrofit/proguard.txt"
            ),

            keepRuleSources(text)
        )
    }

    @Test
    fun retrofitConfigurationIsRecognised() {

        val configuration =
            """
            -keepattributes Signature
            -keepclassmembers interface * {
                @retrofit2.http.* <methods>;
            }
            """.trimIndent()

        assertTrue(
            hasRetrofitRules(configuration)
        )
    }

    @Test
    fun actualReleaseOutputAudit() {

        assumeTrue(
            System.getenv(
                "UDUKAART_R8_AUDIT"
            ) == "1"
        )

        val directory =
            File(
                "build/outputs/mapping/release"
            )

        val seeds =
            File(directory, "seeds.txt")

        val configuration =
            File(directory, "configuration.txt")

        assertTrue(
            "Missing seeds.txt",
            seeds.isFile
        )

        assertTrue(
            "Missing configuration.txt",
            configuration.isFile
        )

        val rulesFile =
            File("proguard-rules.pro")

        val ownRules =
            if (rulesFile.isFile) {

                rulesFile.readText()

            } else {

                ""
            }

        val evidence =
            collectKeepEvidence(
                seeds.readText()
            )

        val findings =
            checkKeepRules(
                evidence,
                ownRules
            )

        println("R8 EVIDENCE")

        evidence.forEach {

            println(
                "${it.site.className} | " +
                        "${it.site.caller} | " +
                        "${it.evidence ?: "MISSING"}"
            )
        }

        println("RULE SOURCES")

        keepRuleSources(
            configuration.readText()
        ).forEach {

            println(it)
        }

        println(
            "Retrofit rules: " +
                    hasRetrofitRules(
                        configuration.readText()
                    )
        )

        println("FINDINGS")

        findings.forEach {
            println(it)
        }

        assertTrue(

            findings.joinToString("\n"),

            findings.isEmpty()
        )
    }
}