package ee.ut.udukaart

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

        override fun migrate(
            db: SupportSQLiteDatabase
        ) {

            db.execSQL(
                """CREATE INDEX IF NOT EXISTS
                   index_segments_startLat_startLon
                   ON segments(startLat, startLon)"""
            )
        }
    }