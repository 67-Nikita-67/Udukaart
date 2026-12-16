package ee.ut.udukaart

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class PointEntity(
    val id: Long = 0,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val timeMillis: Long,
    val speedMs: Float? = null,
    val bearing: Float? = null
)

class PointDao(
    private val encrypted: EncryptedPointDao
) {

    fun latest(): Flow<PointEntity?> =
        encrypted.latest().map {
            it?.toPlainPoint()
        }

    fun today(
        since: Long
    ): Flow<List<PointEntity>> =
        encrypted.today(since).map { rows ->
            rows.map {
                it.toPlainPoint()
            }
        }

    suspend fun insert(
        point: PointEntity
    ): Long =
        encrypted.insert(
            point.toEncryptedPoint()
        )

    suspend fun insertAll(
        points: List<PointEntity>
    ) =
        encrypted.insertAll(
            points.map {
                it.toEncryptedPoint()
            }
        )

    suspend fun all(): List<PointEntity> =
        encrypted.all().map {
            it.toPlainPoint()
        }

    suspend fun count(): Int =
        encrypted.count()

    fun observeCount(): Flow<Int> =
        encrypted.observeCount()

    suspend fun countOlderThan(
        threshold: Long
    ): Int =
        encrypted.countOlderThan(threshold)

    suspend fun deleteOlderThan(
        threshold: Long
    ): Int =
        encrypted.deleteOlderThan(threshold)

    suspend fun deleteAll() =
        encrypted.deleteAll()

    suspend fun withBearing(
        from: Long,
        to: Long
    ): List<PointEntity> =
        encrypted.withBearing(from, to).map {
            it.toPlainPoint()
        }

    suspend fun inBox(
        south: Double,
        north: Double,
        west: Double,
        east: Double
    ): List<PointEntity> =
        EncryptedPointRepository(encrypted).inBox(
            south,
            north,
            west,
            east
        )
}