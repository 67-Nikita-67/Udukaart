package ee.ut.udukaart

import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 =
    object : Migration(1, 2) {

        override fun migrate(db: SupportSQLiteDatabase) {

            db.execSQL(
                "ALTER TABLE points ADD COLUMN bearing REAL"
            )

            db.execSQL(
                """CREATE INDEX IF NOT EXISTS
                   index_points_timeMillis_bearing
                   ON points(timeMillis, bearing)"""
            )
        }
    }

val MIGRATION_2_3 =
    object : Migration(2, 3) {

        override fun migrate(db: SupportSQLiteDatabase) {

            db.execSQL(
                """CREATE TABLE IF NOT EXISTS
                   segment_bounds (
                       segmentId INTEGER NOT NULL PRIMARY KEY,
                       minLat REAL NOT NULL,
                       maxLat REAL NOT NULL,
                       minLon REAL NOT NULL,
                       maxLon REAL NOT NULL,
                       FOREIGN KEY(segmentId)
                           REFERENCES segments(id)
                           ON UPDATE NO ACTION
                           ON DELETE CASCADE
                   )"""
            )

            for (column in listOf(
                "minLat",
                "maxLat",
                "minLon",
                "maxLon"
            )) {
                db.execSQL(
                    """CREATE INDEX IF NOT EXISTS
                       index_segment_bounds_$column
                       ON segment_bounds($column)"""
                )
            }

            db.execSQL(
                """INSERT INTO segment_bounds
                   SELECT id,
                          MIN(startLat, endLat),
                          MAX(startLat, endLat),
                          MIN(startLon, endLon),
                          MAX(startLon, endLon)
                   FROM segments"""
            )
        }
    }

val MIGRATION_3_4 =
    object : Migration(3, 4) {

        override fun migrate(db: SupportSQLiteDatabase) {

            db.execSQL(
                """ALTER TABLE cities
                   ADD COLUMN updatedAtMillis
                   INTEGER NOT NULL DEFAULT 0"""
            )
        }
    }

val MIGRATION_4_5 =
    object : Migration(4, 5) {

        override fun migrate(db: SupportSQLiteDatabase) {

            db.execSQL(
                """CREATE INDEX IF NOT EXISTS
                   index_segments_startLat_startLon
                   ON segments(startLat, startLon)"""
            )
        }
    }

fun migration5To6(cipher: SecretCipher) =
    object : Migration(5, 6) {

        override fun migrate(db: SupportSQLiteDatabase) {

            db.query("PRAGMA secure_delete = ON").use {
                it.moveToFirst()
            }

            db.execSQL(
                """CREATE TABLE IF NOT EXISTS encrypted_points (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    latitude TEXT NOT NULL,
                    longitude TEXT NOT NULL,
                    cellLat INTEGER NOT NULL,
                    cellLon INTEGER NOT NULL,
                    accuracyMeters REAL NOT NULL,
                    timeMillis INTEGER NOT NULL,
                    speedMs REAL,
                    bearing REAL
                )"""
            )

            db.query(
                """SELECT id, latitude, longitude,
                   accuracyMeters, timeMillis,
                   speedMs, bearing FROM points"""
            ).use { cursor ->

                while (cursor.moveToNext()) {

                    val lat = cursor.getDouble(1)
                    val lon = cursor.getDouble(2)

                    db.execSQL(
                        """INSERT INTO encrypted_points
                           (id, latitude, longitude,
                            cellLat, cellLon,
                            accuracyMeters, timeMillis,
                            speedMs, bearing)
                           VALUES (?,?,?,?,?,?,?,?,?)""",

                        arrayOf<Any?>(
                            cursor.getLong(0),
                            cipher.encryptToBase64(lat.toString()),
                            cipher.encryptToBase64(lon.toString()),
                            coordinateCell(lat),
                            coordinateCell(lon),
                            cursor.getDouble(3),
                            cursor.getLong(4),
                            if (cursor.isNull(5))
                                null
                            else
                                cursor.getDouble(5),
                            if (cursor.isNull(6))
                                null
                            else
                                cursor.getDouble(6)
                        )
                    )
                }
            }

            db.execSQL("DROP TABLE points")

            db.execSQL(
                """CREATE INDEX IF NOT EXISTS
                   index_encrypted_points_cellLat_cellLon
                   ON encrypted_points(cellLat, cellLon)"""
            )

            db.execSQL(
                """CREATE INDEX IF NOT EXISTS
                   index_encrypted_points_timeMillis
                   ON encrypted_points(timeMillis)"""
            )

            db.execSQL(
                """CREATE INDEX IF NOT EXISTS
                   index_encrypted_points_timeMillis_bearing
                   ON encrypted_points(timeMillis, bearing)"""
            )

            db.execSQL(
                """CREATE TABLE IF NOT EXISTS history_archive (
                    id INTEGER NOT NULL PRIMARY KEY,
                    blob BLOB NOT NULL
                )"""
            )
        }
    }

val C12_DATABASE_CALLBACK =
    object : RoomDatabase.Callback() {

        override fun onOpen(db: SupportSQLiteDatabase) {

            super.onOpen(db)

            db.query("PRAGMA secure_delete = ON").use {
                it.moveToFirst()
            }

            if (!db.inTransaction()) {
                db.execSQL("VACUUM")
            }
        }
    }