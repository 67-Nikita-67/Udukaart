package ee.ut.udukaart

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "photos",
    indices = [
        Index("streetId"),
        Index("takenAtMillis")
    ],
    foreignKeys = [
        ForeignKey(
            entity = StreetEntity::class,
            parentColumns = ["id"],
            childColumns = ["streetId"],
            onDelete = ForeignKey.SET_NULL
        )
    ]
)
data class PhotoEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val fileName: String,

    val thumbnailName: String,

    val takenAtMillis: Long,

    val latitude: Double?,

    val longitude: Double?,

    val streetId: Long?,

    val confidence: String =
        LocationConfidence.UNKNOWN.name,

    val note: String? = null
)

@Dao
interface PhotoDao {

    @Insert
    suspend fun insert(
        photo: PhotoEntity
    ): Long

    @Query(
        """SELECT * FROM photos
           ORDER BY takenAtMillis DESC"""
    )
    fun photos(): Flow<List<PhotoEntity>>

    @Query(
        "SELECT * FROM photos WHERE id = :id"
    )
    suspend fun photo(id: Long): PhotoEntity?

    @Query(
        "SELECT * FROM photos WHERE id = :id"
    )
    fun observe(id: Long): Flow<PhotoEntity?>

    @Query("SELECT COUNT(*) FROM photos")
    suspend fun count(): Int

    @Query(
        "UPDATE photos SET note = :note WHERE id = :id"
    )
    suspend fun updateNote(
        id: Long,
        note: String?
    )

    @Query("DELETE FROM photos WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM photos")
    suspend fun deleteAll()
}

class RoomPhotoRows(
    private val dao: PhotoDao
) : PhotoRows {

    override suspend fun insert(
        photo: PhotoEntity
    ): Long =
        dao.insert(photo)

    override suspend fun photo(
        id: Long
    ): PhotoEntity? =
        dao.photo(id)

    override suspend fun delete(
        id: Long
    ) {
        dao.delete(id)
    }
}

val MIGRATION_6_7 =
    object : Migration(6, 7) {

        override fun migrate(
            db: SupportSQLiteDatabase
        ) {

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS photos (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    fileName TEXT NOT NULL,
                    thumbnailName TEXT NOT NULL,
                    takenAtMillis INTEGER NOT NULL,
                    latitude REAL,
                    longitude REAL,
                    streetId INTEGER,
                    confidence TEXT NOT NULL,
                    note TEXT,
                    FOREIGN KEY(streetId)
                        REFERENCES streets(id)
                        ON UPDATE NO ACTION
                        ON DELETE SET NULL
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE INDEX IF NOT EXISTS
                index_photos_streetId
                ON photos(streetId)
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE INDEX IF NOT EXISTS
                index_photos_takenAtMillis
                ON photos(takenAtMillis)
                """.trimIndent()
            )
        }
    }