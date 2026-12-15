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

    fun walkStarted() {
        previous = null
    }

    suspend fun record(
        point: TrackPoint
    ): List<SpanWrite> = mutex.withLock {

        val p = Point(
            point.latitude,
            point.longitude
        )

        val candidates = fog.near(p)

        val placement = place(
            point,
            candidates
        )

        val writes = database.withTransaction {

            database.pointDao().insert(
                point.toPointEntity()
            )

            if (placement == null) {

                return@withTransaction emptyList<SpanWrite>()
            }

            val pieces = piecesFor(
                previous,
                placement,
                candidates.associateBy { it.id }
            )

            val result =
                mutableListOf<SpanWrite>()

            val dao = database.openedSpanDao()

            for (piece in pieces) {

                val opened = dao.forSegment(
                    piece.segmentId
                )

                val missing = subtractOpened(
                    piece,
                    opened
                )

                for (part in missing) {

                    dao.insert(
                        OpenedSpanEntity(
                            segmentId = part.segmentId,
                            fromM = part.fromM,
                            toM = part.toM,
                            openedAtMillis = point.timeMillis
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

            result
        }

        previous = placement

        writes
    }
}