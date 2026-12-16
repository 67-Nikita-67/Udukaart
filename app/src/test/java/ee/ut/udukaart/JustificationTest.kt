package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test

class JustificationTest {

    private val valid =
        udukaartLocationDeclaration

    private fun problems(
        declaration: LocationDeclaration
    ): List<JustificationProblem> =
        checkJustification(declaration)
            .map { it.problem }

    @Test
    fun completeDeclarationIsAccepted() {

        assertTrue(
            checkJustification(valid).isEmpty()
        )
    }

    @Test
    fun videoIsThirtySeconds() {

        assertEquals(
            30,
            videoDuration(valid.frames)
        )
    }

    @Test
    fun generalFeatureIsRejected() {

        val invalid = valid.copy(
            feature = "GPS on vajalik."
        )

        assertTrue(
            JustificationProblem.UNKNOWN_FEATURE
                    in problems(invalid)
        )

        assertTrue(
            JustificationProblem.GENERIC_JUSTIFICATION
                    in problems(invalid)
        )
    }

    @Test
    fun foregroundReasonIsRequired() {

        val invalid = valid.copy(
            whyForegroundInsufficient = ""
        )

        assertTrue(
            JustificationProblem.FOREGROUND_REASON_MISSING
                    in problems(invalid)
        )
    }

    @Test
    fun mapAndHistoryMustRemain() {

        val invalid = valid.copy(
            remainingFeatures = setOf("fotod")
        )

        assertTrue(
            JustificationProblem.REMAINING_FEATURES_MISSING
                    in problems(invalid)
        )
    }

    @Test
    fun userMustBeAbleToDecline() {

        val invalid = valid.copy(
            userCanDecline = false
        )

        assertTrue(
            JustificationProblem.USER_CANNOT_DECLINE
                    in problems(invalid)
        )
    }

    @Test
    fun missingFrameIsDetected() {

        val invalid = valid.copy(

            frames = valid.frames.filter {
                it.type != ConsentFrame.DENIAL
            }
        )

        assertTrue(

            checkJustification(invalid).any {

                it.problem ==
                        JustificationProblem.FRAME_MISSING &&

                        it.detail == "DENIAL"
            }
        )
    }

    @Test
    fun allRequiredFramesAreChecked() {

        for (frame in requiredConsentFrames) {

            val invalid = valid.copy(

                frames = valid.frames.filter {
                    it.type != frame
                }
            )

            assertTrue(
                "Missing frame: $frame",
                checkJustification(invalid).any {

                    it.problem ==
                            JustificationProblem.FRAME_MISSING &&

                            it.detail == frame.name
                }
            )
        }
    }

    @Test
    fun wrongFrameOrderIsDetected() {

        val invalid = valid.copy(
            frames = valid.frames.reversed()
        )

        assertTrue(
            JustificationProblem.FRAME_ORDER_WRONG
                    in problems(invalid)
        )
    }

    @Test
    fun longVideoIsSeparateProblem() {

        val invalid = valid.copy(

            frames = valid.frames.map {
                it.copy(seconds = 10)
            }
        )

        val result = problems(invalid)

        assertTrue(
            JustificationProblem.VIDEO_TOO_LONG
                    in result
        )

        assertFalse(
            JustificationProblem.FRAME_MISSING
                    in result
        )
    }

    @Test
    fun negativeDurationIsRejected() {

        val invalid = valid.copy(

            frames = valid.frames.map {
                it.copy(seconds = -1)
            }
        )

        assertTrue(
            JustificationProblem.INVALID_DURATION
                    in problems(invalid)
        )
    }

    @Test
    fun wrongPrivacyClaimIsDetected() {

        val invalid = valid.copy(

            privacy = valid.privacy.copy(
                coordinatesInAnalytics = true
            )
        )

        assertTrue(
            JustificationProblem.POLICY_MISMATCH
                    in problems(invalid)
        )
    }

    @Test
    fun incompleteDeclarationIsRejected() {

        val invalid = valid.copy(
            feature = "GPS",
            frames = emptyList(),
            userCanDecline = false
        )

        val findings =
            checkJustification(invalid)

        assertTrue(findings.size > 3)

        println(findings)
    }
}