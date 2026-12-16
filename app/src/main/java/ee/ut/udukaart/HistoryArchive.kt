package ee.ut.udukaart

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import javax.crypto.Cipher

@Entity(tableName = "history_archive")
data class HistoryArchiveEntity(
    @PrimaryKey
    val id: Long = 1,
    val blob: ByteArray
)

@Dao
interface HistoryArchiveDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(
        archive: HistoryArchiveEntity
    )

    @Query(
        """SELECT * FROM history_archive
           WHERE id = 1"""
    )
    suspend fun read(): HistoryArchiveEntity?

    @Query("DELETE FROM history_archive")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM history_archive")
    suspend fun count(): Int
}

fun sealHistory(
    points: List<PointEntity>,
    cipher: Cipher
): ByteArray {

    val text = points.joinToString("\n") {

        listOf(
            it.latitude,
            it.longitude,
            it.accuracyMeters,
            it.timeMillis,
            it.speedMs ?: "",
            it.bearing ?: ""
        ).joinToString(",")
    }

    val encrypted = cipher.doFinal(
        text.toByteArray(Charsets.UTF_8)
    )

    return packBlob(
        cipher.iv,
        encrypted
    )
}

fun openHistory(
    blob: ByteArray,
    cipher: Cipher
): String {

    val parts = unpackBlob(blob)

    return cipher.doFinal(
        parts.payload
    ).toString(Charsets.UTF_8)
}