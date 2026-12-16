package ee.ut.udukaart

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import kotlin.math.floor

const val POINT_CELL_SIZE = 0.01

fun coordinateCell(coordinate: Double): Int =
    floor(coordinate / POINT_CELL_SIZE).toInt()

@Entity(
    tableName = "encrypted_points",
    indices = [
        Index(value = ["cellLat", "cellLon"]),
        Index(value = ["timeMillis"]),
        Index(value = ["timeMillis", "bearing"])
    ]
)
@TypeConverters(SecretConverters::class)
data class EncryptedPointEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val latitude: SecretText,
    val longitude: SecretText,
    val cellLat: Int,
    val cellLon: Int,
    val accuracyMeters: Float,
    val timeMillis: Long,
    val speedMs: Float? = null,
    val bearing: Float? = null
)

fun PointEntity.toEncryptedPoint(): EncryptedPointEntity =
    EncryptedPointEntity(
        id = id,
        latitude = SecretText(latitude.toString()),
        longitude = SecretText(longitude.toString()),
        cellLat = coordinateCell(latitude),
        cellLon = coordinateCell(longitude),
        accuracyMeters = accuracyMeters,
        timeMillis = timeMillis,
        speedMs = speedMs,
        bearing = bearing
    )

fun EncryptedPointEntity.toPlainPoint(): PointEntity =
    PointEntity(
        id = id,
        latitude = latitude.value.toDouble(),
        longitude = longitude.value.toDouble(),
        accuracyMeters = accuracyMeters,
        timeMillis = timeMillis,
        speedMs = speedMs,
        bearing = bearing
    )

@Dao
interface EncryptedPointDao {

    @Insert
    suspend fun insert(
        point: EncryptedPointEntity
    ): Long

    @Insert
    suspend fun insertAll(
        points: List<EncryptedPointEntity>
    )

    @Query(
        """SELECT * FROM encrypted_points
           ORDER BY timeMillis"""
    )
    suspend fun all(): List<EncryptedPointEntity>

    @Query(
        """SELECT * FROM encrypted_points
           ORDER BY timeMillis DESC
           LIMIT 1"""
    )
    fun latest(): Flow<EncryptedPointEntity?>

    @Query(
        """SELECT * FROM encrypted_points
           WHERE timeMillis >= :since
           ORDER BY timeMillis"""
    )
    fun today(
        since: Long
    ): Flow<List<EncryptedPointEntity>>

    @Query(
        """SELECT * FROM encrypted_points
           WHERE cellLat BETWEEN :south AND :north
           AND cellLon BETWEEN :west AND :east
           ORDER BY timeMillis"""
    )
    suspend fun candidates(
        south: Int,
        north: Int,
        west: Int,
        east: Int
    ): List<EncryptedPointEntity>

    @Query(
        """SELECT * FROM encrypted_points
           WHERE timeMillis BETWEEN :from AND :to
           AND bearing IS NOT NULL
           ORDER BY timeMillis"""
    )
    suspend fun withBearing(
        from: Long,
        to: Long
    ): List<EncryptedPointEntity>

    @Query("SELECT COUNT(*) FROM encrypted_points")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM encrypted_points")
    fun observeCount(): Flow<Int>

    @Query(
        """SELECT COUNT(*) FROM encrypted_points
           WHERE timeMillis < :threshold"""
    )
    suspend fun countOlderThan(
        threshold: Long
    ): Int

    @Query(
        """DELETE FROM encrypted_points
           WHERE timeMillis < :threshold"""
    )
    suspend fun deleteOlderThan(
        threshold: Long
    ): Int

    @Query("DELETE FROM encrypted_points WHERE id IN (:ids)")
    suspend fun deleteByIds(
        ids: List<Long>
    ): Int

    @Query("DELETE FROM encrypted_points")
    suspend fun deleteAll()
}

@Database(
    entities = [EncryptedPointEntity::class],
    version = 1,
    exportSchema = false
)
abstract class EncryptedPointsDatabase : RoomDatabase() {

    abstract fun points(): EncryptedPointDao
}

class EncryptedPointRepository(
    private val dao: EncryptedPointDao
) {

    suspend fun insert(point: PointEntity): Long =
        dao.insert(point.toEncryptedPoint())

    suspend fun all(): List<PointEntity> =
        dao.all().map {
            it.toPlainPoint()
        }

    suspend fun inBox(
        south: Double,
        north: Double,
        west: Double,
        east: Double
    ): List<PointEntity> {

        require(south <= north)
        require(west <= east)

        return dao.candidates(
            coordinateCell(south),
            coordinateCell(north),
            coordinateCell(west),
            coordinateCell(east)
        ).map {

            it.toPlainPoint()

        }.filter {

            it.latitude in south..north &&
                    it.longitude in west..east
        }
    }
}