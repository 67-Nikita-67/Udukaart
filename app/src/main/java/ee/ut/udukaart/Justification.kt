package ee.ut.udukaart

enum class ConsentFrame {
    EXPLANATION,
    PRECISE_LOCATION,
    ACTIVITY_PERMISSION,
    BACKGROUND_PERMISSION,
    AUTOMATIC_WALK,
    PERSISTENT_NOTIFICATION,
    DENIAL,
    FEATURES_AFTER_DENIAL
}

data class VideoFrame(
    val type: ConsentFrame,
    val seconds: Int,
    val description: String
)

data class PrivacyClaims(
    val backgroundLocation: Boolean,
    val permissionRequired: Boolean,
    val mapWithoutPermission: Boolean,
    val historyWithoutPermission: Boolean,
    val coordinatesInAnalytics: Boolean,
    val automaticCloudBackup: Boolean
)

data class LocationDeclaration(
    val feature: String,
    val whyForegroundInsufficient: String,
    val remainingFeatures: Set<String>,
    val userCanDecline: Boolean,
    val frames: List<VideoFrame>,
    val privacy: PrivacyClaims
)

enum class JustificationProblem {
    UNKNOWN_FEATURE,
    GENERIC_JUSTIFICATION,
    FOREGROUND_REASON_MISSING,
    REMAINING_FEATURES_MISSING,
    USER_CANNOT_DECLINE,
    FRAME_MISSING,
    FRAME_ORDER_WRONG,
    VIDEO_TOO_LONG,
    INVALID_DURATION,
    POLICY_MISMATCH
}

data class JustificationFinding(
    val problem: JustificationProblem,
    val detail: String
)

val requiredConsentFrames =
    ConsentFrame.entries.toList()

val expectedPrivacyClaims = PrivacyClaims(
    backgroundLocation = true,
    permissionRequired = true,
    mapWithoutPermission = true,
    historyWithoutPermission = true,
    coordinatesInAnalytics = false,
    automaticCloudBackup = false
)

val udukaartLocationDeclaration =
    LocationDeclaration(

        feature =
            "Automaatne kõnni avastamine märgib " +
                    "läbitud tänavameetrid kaardile " +
                    "ka siis, kui rakendus on taustal.",

        whyForegroundInsufficient =
            "Kõnni algus käivitab asukohateenuse " +
                    "taustal. Esiplaani loast ei piisa, " +
                    "sest rakendus ei ole nähtav.",

        remainingFeatures =
            setOf("kaart", "ajalugu", "fotod"),

        userCanDecline = true,

        frames = listOf(

            VideoFrame(
                ConsentFrame.EXPLANATION,
                4,
                "Rakendus selgitab asukoha vajadust."
            ),

            VideoFrame(
                ConsentFrame.PRECISE_LOCATION,
                3,
                "Kasutaja lubab täpse asukoha."
            ),

            VideoFrame(
                ConsentFrame.ACTIVITY_PERMISSION,
                3,
                "Kasutaja lubab liikumistuvastuse."
            ),

            VideoFrame(
                ConsentFrame.BACKGROUND_PERMISSION,
                4,
                "Kasutaja valib Luba kogu aeg."
            ),

            VideoFrame(
                ConsentFrame.AUTOMATIC_WALK,
                5,
                "Kõnd käivitab salvestamise automaatselt."
            ),

            VideoFrame(
                ConsentFrame.PERSISTENT_NOTIFICATION,
                3,
                "Püsiteavitus näitab salvestamist."
            ),

            VideoFrame(
                ConsentFrame.DENIAL,
                4,
                "Kasutaja keeldub taustaloast."
            ),

            VideoFrame(
                ConsentFrame.FEATURES_AFTER_DENIAL,
                4,
                "Kaart ja ajalugu jäävad alles."
            )
        ),

        privacy = expectedPrivacyClaims
    )

fun videoDuration(
    frames: List<VideoFrame>
): Int =
    frames.sumOf { it.seconds }

fun checkJustification(
    declaration: LocationDeclaration,
    expectedPrivacy: PrivacyClaims =
        expectedPrivacyClaims
): List<JustificationFinding> {

    val findings =
        mutableListOf<JustificationFinding>()

    fun add(
        problem: JustificationProblem,
        detail: String
    ) {
        findings.add(
            JustificationFinding(
                problem,
                detail
            )
        )
    }

    val feature =
        declaration.feature.lowercase()

    if (!feature.contains("kõnni avastamine")) {

        add(
            JustificationProblem.UNKNOWN_FEATURE,
            "Automaatne kõnni avastamine puudub."
        )
    }

    if (
        feature.length < 40 ||
        !feature.contains("tänava") ||
        !feature.contains("taustal")
    ) {

        add(
            JustificationProblem.GENERIC_JUSTIFICATION,
            "Põhjendus on liiga üldine."
        )
    }

    val reason =
        declaration.whyForegroundInsufficient
            .lowercase()

    if (
        !reason.contains("esiplaani") ||
        !reason.contains("taustal") ||
        !reason.contains("käivitab")
    ) {

        add(
            JustificationProblem.FOREGROUND_REASON_MISSING,
            "Esiplaani loa selgitus puudub."
        )
    }

    if (
        !declaration.remainingFeatures
            .containsAll(
                setOf("kaart", "ajalugu")
            )
    ) {

        add(
            JustificationProblem.REMAINING_FEATURES_MISSING,
            "Kaart ja ajalugu peavad alles jääma."
        )
    }

    if (!declaration.userCanDecline) {

        add(
            JustificationProblem.USER_CANNOT_DECLINE,
            "Kasutaja peab saama keelduda."
        )
    }

    val actualFrames =
        declaration.frames.map {
            it.type
        }

    for (frame in requiredConsentFrames) {

        if (frame !in actualFrames) {

            add(
                JustificationProblem.FRAME_MISSING,
                frame.name
            )
        }
    }

    if (
        actualFrames.containsAll(
            requiredConsentFrames
        ) &&
        actualFrames != requiredConsentFrames
    ) {

        add(
            JustificationProblem.FRAME_ORDER_WRONG,
            "Kaadrid on vales järjekorras."
        )
    }

    if (
        videoDuration(declaration.frames) > 30
    ) {

        add(
            JustificationProblem.VIDEO_TOO_LONG,
            "Video on pikem kui 30 sekundit."
        )
    }

    if (
        declaration.frames.any {
            it.seconds <= 0
        }
    ) {

        add(
            JustificationProblem.INVALID_DURATION,
            "Kaadri kestus on vale."
        )
    }

    if (declaration.privacy != expectedPrivacy) {

        add(
            JustificationProblem.POLICY_MISMATCH,
            "Privaatsuspoliitika ei vasta rakendusele."
        )
    }

    return findings
}