package ee.ut.udukaart
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry
            .getInstrumentation(),
        UdukaartDatabase::class.java
    )

    @Test
    fun oldPointSurvivesWithNullBearing() {

        val name = "migration-test.db"

        InstrumentationRegistry
            .getInstrumentation()
            .targetContext
            .deleteDatabase(name)

        helper.createDatabase(name, 1)
            .apply {

                execSQL(
                    """INSERT INTO points (
                           id,
                           latitude,
                           longitude,
                           accuracyMeters,
                           timeMillis,
                           speedMs
                       ) VALUES (
                           7, 59.4, 24.7,
                           5.0, 1000, NULL
                       )"""
                )

                close()
            }

        helper.runMigrationsAndValidate(
            name,
            2,
            true,
            MIGRATION_1_2
        ).use { db ->

            db.query(
                """SELECT id, latitude,
                          timeMillis, bearing
                   FROM points"""
            ).use { cursor ->

                assertTrue(cursor.moveToFirst())

                assertEquals(
                    7L,
                    cursor.getLong(0)
                )

                assertEquals(
                    59.4,
                    cursor.getDouble(1),
                    0.0001
                )

                assertEquals(
                    1000L,
                    cursor.getLong(2)
                )

                assertTrue(cursor.isNull(3))

                assertFalse(cursor.moveToNext())
            }
        }
    }
}