package ee.ut.udukaart
import androidx.room.*

@Entity(
    tableName = "points",
    indices = [
        Index("timeMillis"),
        Index(
            value = ["timeMillis", "bearing"]
        )
    ]
)
data class PointEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val timeMillis: Long,
    val speedMs: Float? = null,
    val bearing: Float? = null
)

@Dao
interface PointDao {

    @Query(
        "SELECT * FROM points ORDER BY timeMillis DESC LIMIT 1"
    )
    fun latest(): kotlinx.coroutines.flow.Flow<PointEntity?>

    @Query(
        """SELECT * FROM points
       WHERE timeMillis >= :since
       ORDER BY timeMillis"""
    )
    fun today(
        since: Long
    ): kotlinx.coroutines.flow.Flow<List<PointEntity>>

    @Insert
    suspend fun insert(
        point: PointEntity
    ): Long

    @Insert
    suspend fun insertAll(
        points: List<PointEntity>
    )
    @Query(
        "SELECT * FROM points ORDER BY timeMillis"
    )
    suspend fun all(): List<PointEntity>

    @Query("SELECT COUNT(*) FROM points")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM points")
    fun observeCount(): kotlinx.coroutines.flow.Flow<Int>
    @Query(
        "SELECT COUNT(*) FROM points WHERE timeMillis < :threshold"
    )
    suspend fun countOlderThan(
        threshold: Long
    ): Int

    @Query(
        "DELETE FROM points WHERE timeMillis < :threshold"
    )
    suspend fun deleteOlderThan(
        threshold: Long
    ): Int

    @Query("DELETE FROM points")
    suspend fun deleteAll()

    @Query(
        """SELECT * FROM points
           WHERE timeMillis BETWEEN :from AND :to
             AND bearing IS NOT NULL
           ORDER BY timeMillis"""
    )
    suspend fun withBearing(
        from: Long,
        to: Long
    ): List<PointEntity>
}