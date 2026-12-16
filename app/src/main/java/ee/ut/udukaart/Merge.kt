package ee.ut.udukaart

data class MergeSpan(
    val segmentId: Long,
    val fromM: Double,
    val toM: Double,
    val openedAtMillis: Long
)

data class DeleteMarker(
    val segmentIds: Set<Long>,
    val deletedAtMillis: Long
)

data class MergeState(
    val spans: Set<MergeSpan> = emptySet(),
    val deletions: Set<DeleteMarker> = emptySet()
)

fun mergeStates(
    a: MergeState,
    b: MergeState
): MergeState {

    val deletions =
        a.deletions + b.deletions

    val spans =
        (a.spans + b.spans)
            .filter { span ->

                deletions.none { marker ->

                    span.segmentId in
                            marker.segmentIds &&
                            span.openedAtMillis <
                            marker.deletedAtMillis
                }
            }
            .toSet()

    return MergeState(
        spans,
        deletions
    )
}

fun visibleMergedSpans(
    state: MergeState
): List<MergeSpan> {

    val active =
        mergeStates(
            state,
            MergeState()
        ).spans

    val result =
        mutableListOf<MergeSpan>()

    for (
    (segmentId, spans) in
    active.groupBy { it.segmentId }
    ) {

        val boundaries =
            spans.flatMap {

                listOf(
                    it.fromM,
                    it.toM
                )

            }.distinct().sorted()

        for (
        (from, to) in
        boundaries.zipWithNext()
        ) {

            val earliest =
                spans.filter {

                    it.fromM <= from &&
                            it.toM >= to

                }.minOfOrNull {

                    it.openedAtMillis

                } ?: continue

            val previous =
                result.lastOrNull()

            if (
                previous != null &&
                previous.segmentId == segmentId &&
                previous.toM == from &&
                previous.openedAtMillis == earliest
            ) {

                result[result.lastIndex] =
                    previous.copy(
                        toM = to
                    )

            } else {

                result.add(

                    MergeSpan(
                        segmentId,
                        from,
                        to,
                        earliest
                    )
                )
            }
        }
    }

    return result.sortedWith(

        compareBy<MergeSpan> {
            it.segmentId
        }.thenBy {
            it.fromM
        }
    )
}

fun mergedMeters(
    state: MergeState
): Double =

    visibleMergedSpans(state)
        .sumOf {

            it.toM - it.fromM
        }

fun deleteSegments(
    state: MergeState,
    segmentIds: Set<Long>,
    timeMillis: Long
): MergeState =

    mergeStates(
        state,

        MergeState(
            deletions = setOf(
                DeleteMarker(
                    segmentIds,
                    timeMillis
                )
            )
        )
    )

const val DELETE_RETENTION_MS =
    30L * 24 * 60 * 60 * 1000

fun expireDeleteMarkers(
    state: MergeState,
    nowMillis: Long
): MergeState {

    val clean = mergeStates(
        state,
        MergeState()
    )

    return clean.copy(

        deletions =
            clean.deletions.filter {

                nowMillis -
                        it.deletedAtMillis <
                        DELETE_RETENTION_MS

            }.toSet()
    )
}