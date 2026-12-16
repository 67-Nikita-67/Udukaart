package ee.ut.udukaart
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import kotlin.math.floor

@Entity(tableName = "cities")
data class CityEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    @Embedded(prefix = "bbox_")
    val bounds: BoundingBox,
    @ColumnInfo(defaultValue = "0")
    val updatedAtMillis: Long = 0L
)

data class BoundingBox(
    val minLat: Double,
    val maxLat: Double,
    val minLon: Double,
    val maxLon: Double
)

@Entity(
    tableName = "streets",
    indices = [
        Index("cityId"),
        Index(value = ["cityId", "name"], unique = true)
    ],
    foreignKeys = [
        ForeignKey(
            entity = CityEntity::class,
            parentColumns = ["id"],
            childColumns = ["cityId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class StreetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val cityId: Long,
    val name: String
)

@Entity(
    tableName = "ways",
    indices = [
        Index("cityId"),
        Index("streetId")
    ],
    foreignKeys = [
        ForeignKey(
            entity = CityEntity::class,
            parentColumns = ["id"],
            childColumns = ["cityId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = StreetEntity::class,
            parentColumns = ["id"],
            childColumns = ["streetId"],
            onDelete = ForeignKey.SET_NULL
        )
    ]
)
data class WayEntity(
    @PrimaryKey
    val osmId: Long,
    val cityId: Long,
    val streetId: Long?,
    val highway: String,
    val footway: String? = null,
    val counted: Boolean = true
)

@Entity(
    tableName = "segments",
    indices = [
        Index(
            value = ["wayId", "seq"],
            unique = true
        ),
        Index("startNode"),
        Index("endNode"),
        Index(
            value = ["startLat", "startLon"]
        )
    ],
    foreignKeys = [
        ForeignKey(
            entity = WayEntity::class,
            parentColumns = ["osmId"],
            childColumns = ["wayId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class SegmentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val wayId: Long,
    val seq: Int,
    val startLat: Double,
    val startLon: Double,
    val endLat: Double,
    val endLon: Double,
    val startNode: Long,
    val endNode: Long,
    val lengthMeters: Double,
    val district: String? = null
)

@Entity(
    tableName = "opened_spans",
    indices = [
        Index("segmentId"),
        Index("openedAtMillis")
    ],
    foreignKeys = [
        ForeignKey(
            entity = SegmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["segmentId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class OpenedSpanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val segmentId: Long,
    val fromM: Double,
    val toM: Double,
    val openedAtMillis: Long
)

data class CityWithStreets(
    @Embedded
    val city: CityEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "cityId"
    )
    val streets: List<StreetEntity>
)

data class StreetRow(
    val id: Long?,
    val name: String?,
    val meters: Double,
    val walkedMeters: Double
)

data class CoverageRow(
    val openedMeters: Double,
    val totalMeters: Double
) {
    val percent: Double
        get() = if (totalMeters <= 0.0) {
            0.0
        } else {
            floorToTenth(
                100.0 * openedMeters / totalMeters
            )
        }
}

fun floorToTenth(percent: Double): Double =
    (floor(percent * 10.0 + 1e-9) / 10.0)
        .coerceIn(0.0, 100.0)

@Dao
interface CityDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(city: CityEntity): Long

    @Query("SELECT * FROM cities WHERE name = :name")
    suspend fun byName(name: String): CityEntity?

    @Transaction
    @Query("SELECT * FROM cities WHERE id = :cityId")
    suspend fun withStreets(
        cityId: Long
    ): CityWithStreets?

    @Query("SELECT * FROM cities")
    suspend fun allCities(): List<CityEntity>

    @Query("SELECT * FROM cities WHERE name = :name")
    fun observeCity(name: String): Flow<CityEntity?>

    @Query(
        "UPDATE cities SET updatedAtMillis = :time WHERE name = :name"
    )
    suspend fun updateRefreshTime(
        name: String,
        time: Long
    )
}

@Dao
interface StreetDao {

    @Query(
        """SELECT w.streetId AS id,
                  st.name AS name,
                  SUM(s.lengthMeters) AS meters,
                  SUM(COALESCE(o.opened, 0)) AS walkedMeters
           FROM ways w
           JOIN cities c ON c.id = w.cityId
           JOIN segments s ON s.wayId = w.osmId
           LEFT JOIN streets st ON st.id = w.streetId
           LEFT JOIN (
               SELECT segmentId,
                      SUM(toM - fromM) AS opened
               FROM opened_spans
               GROUP BY segmentId
           ) o ON o.segmentId = s.id
           WHERE c.name = :city AND w.counted = 1
           GROUP BY w.streetId
           ORDER BY st.name IS NULL, st.name"""
    )
    fun streetsInCity(city: String): Flow<List<StreetRow>>

    @Query(
        """SELECT w.streetId AS id,
                  st.name AS name,
                  SUM(s.lengthMeters) AS meters,
                  SUM(COALESCE(o.opened, 0)) AS walkedMeters
           FROM ways w
           JOIN cities c ON c.id = w.cityId
           JOIN segments s ON s.wayId = w.osmId
           LEFT JOIN streets st ON st.id = w.streetId
           LEFT JOIN (
               SELECT segmentId,
                      SUM(toM - fromM) AS opened
               FROM opened_spans
               GROUP BY segmentId
           ) o ON o.segmentId = s.id
           WHERE c.name = :city
             AND w.counted = 1
             AND COALESCE(w.streetId, 0) = :id
           GROUP BY w.streetId"""
    )
    suspend fun street(
        id: Long,
        city: String
    ): StreetRow?

    @Query(
        """SELECT
             (SELECT COALESCE(SUM(o.toM - o.fromM), 0)
                FROM opened_spans o
                JOIN segments s ON s.id = o.segmentId
                JOIN ways w ON w.osmId = s.wayId
                JOIN cities c ON c.id = w.cityId
               WHERE c.name = :city
                 AND w.counted = 1) AS openedMeters,
             (SELECT COALESCE(SUM(s.lengthMeters), 0)
                FROM segments s
                JOIN ways w ON w.osmId = s.wayId
                JOIN cities c ON c.id = w.cityId
               WHERE c.name = :city
                 AND w.counted = 1) AS totalMeters"""
    )
    fun coverage(city: String): Flow<CoverageRow>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(
        streets: List<StreetEntity>
    ): List<Long>
    @Query("SELECT * FROM streets WHERE cityId = :cityId")
    suspend fun inCity(cityId: Long): List<StreetEntity>
}

@Dao
interface WayDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(
        ways: List<WayEntity>
    ): List<Long>

    @Query("SELECT COUNT(*) FROM ways")
    suspend fun count(): Int
}

@Dao
interface SegmentDao {
    @Query(
        """SELECT s.* FROM segments s
       JOIN ways w ON w.osmId = s.wayId
       JOIN cities c ON c.id = w.cityId
       WHERE c.name = :city
       AND w.counted = 1"""
    )
    fun countedNetwork(
        city: String
    ): Flow<List<SegmentEntity>>

    @Query(
        """SELECT s.* FROM segments s
       JOIN ways w ON w.osmId = s.wayId
       JOIN cities c ON c.id = w.cityId
       WHERE c.name = :city
       AND w.counted = 0"""
    )
    fun centreNetwork(
        city: String
    ): Flow<List<SegmentEntity>>

    @Query(
        """SELECT s.* FROM segments s
       JOIN ways w ON w.osmId = s.wayId
       JOIN cities c ON c.id = w.cityId
       WHERE c.name = :city
       AND w.counted = 1
       AND s.startLat BETWEEN :south AND :north
       AND s.startLon BETWEEN :west AND :east"""
    )
    suspend fun networkInView(
        city: String,
        south: Double,
        north: Double,
        west: Double,
        east: Double
    ): List<SegmentEntity>

    @Query(
        """SELECT COALESCE(MAX(s.lengthMeters), 0)
       FROM segments s
       JOIN ways w ON w.osmId = s.wayId
       JOIN cities c ON c.id = w.cityId
       WHERE c.name = :city"""
    )
    suspend fun longestSegment(
        city: String
    ): Double

    @Query("SELECT * FROM segments")
    fun observeAllSegments(): Flow<List<SegmentEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(
        segments: List<SegmentEntity>
    ): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceAll(
        segments: List<SegmentEntity>
    ): List<Long>

    @Query(
        "SELECT * FROM segments WHERE wayId = :wayId ORDER BY seq"
    )
    suspend fun forWay(wayId: Long): List<SegmentEntity>

    @Query("SELECT COUNT(*) FROM segments")
    suspend fun count(): Int
}

@Dao
interface OpenedSpanDao {

    @Insert
    suspend fun insert(
        span: OpenedSpanEntity
    ): Long

    @Query("SELECT * FROM opened_spans")
    fun observeAll(): Flow<List<OpenedSpanEntity>>

    @Query(
        """UPDATE opened_spans
       SET fromM = :fromM, toM = :toM
       WHERE id = :id"""
    )
    suspend fun extend(
        id: Long,
        fromM: Double,
        toM: Double
    )

    @Insert
    suspend fun insertAll(
        spans: List<OpenedSpanEntity>
    )

    @Query(
        "SELECT * FROM opened_spans WHERE segmentId = :segmentId ORDER BY fromM"
    )
    suspend fun forSegment(
        segmentId: Long
    ): List<OpenedSpanEntity>

    @Query("SELECT COUNT(*) FROM opened_spans")
    suspend fun count(): Int

    @Query("DELETE FROM opened_spans")
    suspend fun deleteAll()
}

@Database(
    entities = [
        CityEntity::class,
        StreetEntity::class,
        WayEntity::class,
        SegmentEntity::class,
        EncryptedPointEntity::class,
        HistoryArchiveEntity::class,
        OpenedSpanEntity::class,
        SegmentBounds::class,
        PhotoEntity::class,
        VisitEntity::class
    ],
    version = 8,
    exportSchema = true
)
abstract class UdukaartDatabase : RoomDatabase() {

    abstract fun cityDao(): CityDao

    abstract fun streetDao(): StreetDao

    abstract fun wayDao(): WayDao

    abstract fun segmentDao(): SegmentDao

    abstract fun encryptedPointDao(): EncryptedPointDao

    fun pointDao(): PointDao =
        PointDao(encryptedPointDao())

    abstract fun historyArchiveDao(): HistoryArchiveDao

    abstract fun openedSpanDao(): OpenedSpanDao

    abstract fun brokenStatsDao(): BrokenStatsDao

    abstract fun storageDao(): StorageDao

    abstract fun spatialDao(): SpatialDao

    abstract fun photoDao(): PhotoDao

    abstract fun visitDao(): VisitDao

    companion object {

        const val NAME = "udukaart.db"
    }
}