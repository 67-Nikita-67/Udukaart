package ee.ut.udukaart

enum class ReleaseTrack {
    INTERNAL,
    CLOSED,
    OPEN,
    PRODUCTION
}

enum class ReleaseStatus {
    ACTIVE,
    HALTED,
    COMPLETED
}

enum class ReleaseDecision {
    ADVANCE,
    HOLD,
    HALT
}

data class ReleaseVitals(
    val crashRate: Double,
    val anrRate: Double,
    val users: Int,
    val oneStarReviews: Int = 0
) {

    init {

        require(crashRate in 0.0..1.0)

        require(anrRate in 0.0..1.0)

        require(users >= 0)

        require(oneStarReviews >= 0)
    }
}

data class ReleaseBaseline(
    val versionCode: Int,
    val vitals: ReleaseVitals
)

data class ReleaseHistory(
    val versionCode: Int,
    val percentage: Int,
    val status: ReleaseStatus,
    val reason: String,
    val vitals: ReleaseVitals? = null
)

data class ReleaseChainState(
    val versionCode: Int,
    val track: ReleaseTrack,
    val percentage: Int,
    val status: ReleaseStatus,
    val baseline: ReleaseBaseline,
    val history: List<ReleaseHistory>
)

val releaseSteps =
    listOf(1, 5, 20, 50, 100)

const val RELEASE_MIN_USERS = 500

const val RELEASE_CRASH_LIMIT = 0.0109

const val RELEASE_ANR_LIMIT = 0.0047

fun startRelease(
    versionCode: Int,
    baseline: ReleaseBaseline,
    track: ReleaseTrack =
        ReleaseTrack.PRODUCTION
): ReleaseChainState {

    require(versionCode > baseline.versionCode)

    require(baseline.vitals.users >= RELEASE_MIN_USERS)

    require(
        baseline.vitals.crashRate <
                RELEASE_CRASH_LIMIT
    )

    require(
        baseline.vitals.anrRate <
                RELEASE_ANR_LIMIT
    )

    return ReleaseChainState(

        versionCode = versionCode,

        track = track,

        percentage = 1,

        status = ReleaseStatus.ACTIVE,

        baseline = baseline,

        history = listOf(

            ReleaseHistory(
                versionCode,
                1,
                ReleaseStatus.ACTIVE,
                "Väljalase alustatud"
            )
        )
    )
}

fun releaseDecision(
    current: ReleaseVitals,
    baseline: ReleaseVitals
): ReleaseDecision {

    if (
        current.crashRate >=
        RELEASE_CRASH_LIMIT ||

        current.anrRate >=
        RELEASE_ANR_LIMIT
    ) {

        return ReleaseDecision.HALT
    }

    if (
        current.users < RELEASE_MIN_USERS
    ) {

        return ReleaseDecision.HOLD
    }

    val crashRegression =
        current.crashRate >
                baseline.crashRate * 2 &&

                current.crashRate -
                baseline.crashRate >= 0.001

    val anrRegression =
        current.anrRate >
                baseline.anrRate * 2 &&

                current.anrRate -
                baseline.anrRate >= 0.0005

    if (crashRegression || anrRegression) {

        return ReleaseDecision.HALT
    }

    return ReleaseDecision.ADVANCE
}

private fun appendReleaseHistory(
    state: ReleaseChainState,
    percentage: Int,
    status: ReleaseStatus,
    reason: String,
    vitals: ReleaseVitals? = null
): ReleaseChainState {

    require(percentage >= state.percentage)

    require(percentage in 1..100)

    return state.copy(

        percentage = percentage,

        status = status,

        history = state.history + ReleaseHistory(
            state.versionCode,
            percentage,
            status,
            reason,
            vitals
        )
    )
}

fun haltRelease(
    state: ReleaseChainState,
    reason: String
): ReleaseChainState {

    if (state.status == ReleaseStatus.HALTED) {

        return state
    }

    return appendReleaseHistory(
        state,
        state.percentage,
        ReleaseStatus.HALTED,
        reason
    )
}

fun advanceRelease(
    state: ReleaseChainState,
    current: ReleaseVitals
): ReleaseChainState {

    if (state.status != ReleaseStatus.ACTIVE) {

        return state
    }

    return when (

        releaseDecision(
            current,
            state.baseline.vitals
        )

    ) {

        ReleaseDecision.HALT ->

            appendReleaseHistory(
                state,
                state.percentage,
                ReleaseStatus.HALTED,
                "Halvad mõõdikud",
                current
            )

        ReleaseDecision.HOLD ->

            appendReleaseHistory(
                state,
                state.percentage,
                ReleaseStatus.ACTIVE,
                "Valim on liiga väike",
                current
            )

        ReleaseDecision.ADVANCE -> {

            val next =
                releaseSteps.firstOrNull {
                    it > state.percentage
                } ?: 100

            val status =
                if (next == 100) {

                    ReleaseStatus.COMPLETED

                } else {

                    ReleaseStatus.ACTIVE
                }

            appendReleaseHistory(
                state,
                next,
                status,
                "Väljalaset laiendati",
                current
            )
        }
    }
}

fun recoverRelease(
    stopped: ReleaseChainState,
    newVersionCode: Int,
    newBaseline: ReleaseBaseline
): ReleaseChainState {

    require(
        stopped.status ==
                ReleaseStatus.HALTED
    )

    require(
        newVersionCode > stopped.versionCode
    )

    val recovered = startRelease(
        newVersionCode,
        newBaseline,
        stopped.track
    )

    return recovered.copy(

        history =
            stopped.history + recovered.history
    )
}

fun hasNonDecreasingShares(
    history: List<ReleaseHistory>
): Boolean {

    return history
        .groupBy { it.versionCode }
        .values
        .all { entries ->

            entries.zipWithNext().all {
                    (before, after) ->

                after.percentage >=
                        before.percentage
            }
        }
}