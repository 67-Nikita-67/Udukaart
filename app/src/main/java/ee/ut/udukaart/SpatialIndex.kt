package ee.ut.udukaart
import androidx.room.*
import kotlin.math.*

@Entity(
    tableName = "segment_bounds",

    foreignKeys = [
        ForeignKey(
            entity = SegmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["segmentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],

    indices = [
        Index("minLat"),
        Index("maxLat"),
        Index("minLon"),
        Index("maxLon")
    ]
)
data class SegmentBounds(
    @PrimaryKey
    val segmentId: Long,
    val minLat: Double,
    val maxLat: Double,
    val minLon: Double,
    val maxLon: Double
)

fun boundsOf(
    segment: SegmentEntity
): SegmentBounds {

    return SegmentBounds(
        segmentId = segment.id,

        minLat = min(
            segment.startLat,
            segment.endLat
        ),

        maxLat = max(
            segment.startLat,
            segment.endLat
        ),

        minLon = min(
            segment.startLon,
            segment.endLon
        ),

        maxLon = max(
            segment.startLon,
            segment.endLon
        )
    )
}

private const val METERS_PER_DEGREE =
    111320.0

fun metersToLatitude(
    meters: Double
): Double =
    meters / METERS_PER_DEGREE

fun metersToLongitude(
    meters: Double,
    latitude: Double
): Double =
    meters / (
            METERS_PER_DEGREE *
                    cos(Math.toRadians(latitude))
            )

fun searchBox(
    point: Point,
    radius: Double
): BoundingBox {

    require(
        radius.isFinite() &&
                radius >= 0 &&
                abs(point.lat) < 89.0
    )

    val dy =
        metersToLatitude(radius)

    val dx =
        metersToLongitude(
            radius,
            point.lat
        )

    return BoundingBox(
        minLat = point.lat - dy,
        maxLat = point.lat + dy,
        minLon = point.lon - dx,
        maxLon = point.lon + dx
    )
}

fun distanceMeters(
    point: Point,
    segment: SegmentEntity
): Double {

    val scale =
        METERS_PER_DEGREE *
                cos(Math.toRadians(point.lat))

    val ax =
        (segment.startLon - point.lon) *
                scale

    val ay =
        (segment.startLat - point.lat) *
                METERS_PER_DEGREE

    val bx =
        (segment.endLon - point.lon) *
                scale

    val by =
        (segment.endLat - point.lat) *
                METERS_PER_DEGREE

    val dx = bx - ax
    val dy = by - ay

    val length2 =
        dx * dx + dy * dy

    val t =
        if (length2 == 0.0) {
            0.0
        } else {
            (
                    -(ax * dx + ay * dy) /
                            length2
                    ).coerceIn(0.0, 1.0)
        }

    return hypot(
        ax + t * dx,
        ay + t * dy
    )
}

@Dao
interface SpatialDao {

    @Insert(
        onConflict = OnConflictStrategy.REPLACE
    )
    suspend fun insertAll(
        rows: List<SegmentBounds>
    )

    @Query(
        """SELECT s.*
           FROM segment_bounds b
           JOIN segments s ON s.id = b.segmentId
           WHERE b.minLat <= :maxLat
             AND b.maxLat >= :minLat
             AND b.minLon <= :maxLon
             AND b.maxLon >= :minLon"""
    )
    suspend fun candidates(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double
    ): List<SegmentEntity>

    @Query("SELECT * FROM segments")
    suspend fun allSegments(): List<SegmentEntity>

    @Query(
        "SELECT COUNT(*) FROM segment_bounds"
    )
    suspend fun count(): Int

    @Query(
        "DELETE FROM segments WHERE id = :id"
    )
    suspend fun deleteSegment(
        id: Long
    )
}

class SpatialIndex(
    private val db: UdukaartDatabase
) {

    suspend fun insertAll(
        segments: List<SegmentEntity>
    ): List<Long> = db.withTransaction {

        val ids =
            db.segmentDao().insertAll(segments)

        val bounds =
            segments.zip(ids)
                .filter {
                    it.second != -1L
                }
                .map { (segment, id) ->
                    boundsOf(
                        segment.copy(id = id)
                    )
                }

        db.spatialDao().insertAll(bounds)

        ids
    }

    suspend fun candidates(
        point: Point,
        radius: Double
    ): List<SegmentEntity> {

        val box = searchBox(
            point,
            radius
        )

        return db.spatialDao().candidates(
            box.minLat,
            box.maxLat,
            box.minLon,
            box.maxLon
        )
    }

    suspend fun nearby(
        point: Point,
        radius: Double
    ): List<SegmentEntity> =
        candidates(point, radius)
            .filter {
                distanceMeters(point, it) <= radius
            }

    suspend fun naive(
        point: Point,
        radius: Double
    ): List<SegmentEntity> =
        db.spatialDao().allSegments()
            .filter {
                distanceMeters(point, it) <= radius
            }

    suspend fun delete(id: Long) {
        db.spatialDao().deleteSegment(id)
    }
}