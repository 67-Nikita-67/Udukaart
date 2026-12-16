package ee.ut.udukaart

import androidx.room.withTransaction
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

fun SegmentEntity.toMapSegment(): Segment =
    Segment(
        id = id,
        streetId = null,
        name = "",
        points = listOf(
            Point(startLat, startLon),
            Point(endLat, endLon)
        ),
        district = district,
        startNode = startNode,
        endNode = endNode
    )

class SpanRecorder(
    private val database: UdukaartDatabase,
    private val fog: FogState
) {

    private val mutex = Mutex()

    private var previous: Placement? = null

    var lastVisitOutcome =
        C14VisitOutcome(
            VisitStep.NONE
        )
        private set

    fun walkStarted() {
        previous = null
    }

    suspend fun record(
        point: TrackPoint
    ): List<SpanWrite> =
        mutex.withLock {

            val p = Point(
                point.latitude,
                point.longitude
            )

            val candidates =
                fog.near(p)

            val placement =
                place(point, candidates)

            val transactionResult =
                database.withTransaction {

                    database.pointDao().insert(
                        point.toPointEntity()
                    )

                    val result =
                        mutableListOf<SpanWrite>()

                    if (placement != null) {

                        val pieces =
                            piecesFor(
                                previous,
                                placement,
                                candidates.associateBy {
                                    it.id
                                }
                            )

                        val dao =
                            database.openedSpanDao()

                        for (piece in pieces) {

                            val opened =
                                dao.forSegment(
                                    piece.segmentId
                                )

                            val missing =
                                subtractOpened(
                                    piece,
                                    opened
                                )

                            for (part in missing) {

                                dao.insert(
                                    OpenedSpanEntity(
                                        segmentId =
                                            part.segmentId,

                                        fromM =
                                            part.fromM,

                                        toM =
                                            part.toM,

                                        openedAtMillis =
                                            point.timeMillis
                                    )
                                )

                                result.add(
                                    SpanWrite.Insert(
                                        part.segmentId,
                                        part.fromM,
                                        part.toM,
                                        point.timeMillis
                                    )
                                )
                            }
                        }
                    }

                    val visit =
                        updateVisit(
                            database,
                            point.timeMillis,
                            result.isNotEmpty()
                        )

                    result.toList() to visit
                }

            previous = placement

            lastVisitOutcome =
                transactionResult.second

            transactionResult.first
        }
}