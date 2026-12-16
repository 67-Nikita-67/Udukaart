package ee.ut.udukaart

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Embedded
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

const val VISIT_END_MS = 15 * 60_000L

@Entity(
    tableName = "visits",
    indices = [
        Index("startedAtMillis")
    ]
)
data class VisitEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val startedAtMillis: Long,

    val lastNewAtMillis: Long,

    val endedAtMillis: Long? = null
)

data class VisitRow(
    @Embedded val visit: VisitEntity,
    val openedMeters: Double
)

enum class VisitStep {
    NONE,
    START,
    CONTINUE,
    END,
    END_AND_START
}

fun isVisitOver(
    open: VisitEntity?,
    nowMillis: Long
): Boolean =
    open != null &&
            nowMillis - open.lastNewAtMillis >= VISIT_END_MS

fun visitEnd(
    visit: VisitEntity
): Long =
    visit.lastNewAtMillis + VISIT_END_MS

fun visitStep(
    open: VisitEntity?,
    nowMillis: Long,
    openedNew: Boolean
): VisitStep = when {

    isVisitOver(open, nowMillis) -> {

        if (openedNew) {
            VisitStep.END_AND_START
        } else {
            VisitStep.END
        }
    }

    open == null -> {

        if (openedNew) {
            VisitStep.START
        } else {
            VisitStep.NONE
        }
    }

    openedNew -> VisitStep.CONTINUE

    else -> VisitStep.NONE
}

@Dao
interface VisitDao {

    @Insert
    suspend fun insert(
        visit: VisitEntity
    ): Long

    @Query(
        """SELECT * FROM visits
           WHERE endedAtMillis IS NULL
           ORDER BY startedAtMillis DESC
           LIMIT 1"""
    )
    suspend fun open(): VisitEntity?

    @Query(
        "SELECT * FROM visits WHERE id = :id"
    )
    suspend fun byId(
        id: Long
    ): VisitEntity?

    @Query(
        """UPDATE visits
           SET lastNewAtMillis = :atMillis
           WHERE id = :id"""
    )
    suspend fun touch(
        id: Long,
        atMillis: Long
    )

    @Query(
        """UPDATE visits
           SET endedAtMillis = :endedAtMillis
           WHERE id = :id"""
    )
    suspend fun end(
        id: Long,
        endedAtMillis: Long
    )

    @Query(
        """SELECT COALESCE(SUM(toM - fromM), 0.0)
           FROM opened_spans
           WHERE openedAtMillis
           BETWEEN :fromMillis AND :toMillis"""
    )
    suspend fun openedMetersBetween(
        fromMillis: Long,
        toMillis: Long
    ): Double

    @Query(
        """SELECT v.*, COALESCE((
               SELECT SUM(o.toM - o.fromM)
               FROM opened_spans o
               WHERE o.openedAtMillis BETWEEN
                   v.startedAtMillis AND v.lastNewAtMillis
           ), 0.0) AS openedMeters
           FROM visits v
           ORDER BY v.startedAtMillis DESC"""
    )
    fun history(): Flow<List<VisitRow>>

    @Query(
        """SELECT v.*, COALESCE((
               SELECT SUM(o.toM - o.fromM)
               FROM opened_spans o
               WHERE o.openedAtMillis BETWEEN
                   v.startedAtMillis AND v.lastNewAtMillis
           ), 0.0) AS openedMeters
           FROM visits v
           WHERE v.endedAtMillis IS NULL
           ORDER BY v.startedAtMillis DESC
           LIMIT 1"""
    )
    fun openRow(): Flow<VisitRow?>

    @Query("SELECT COUNT(*) FROM visits")
    suspend fun count(): Int

    @Query("DELETE FROM visits")
    suspend fun deleteAll()
}

val MIGRATION_7_8 =
    object : Migration(7, 8) {

        override fun migrate(
            db: SupportSQLiteDatabase
        ) {

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS visits (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    startedAtMillis INTEGER NOT NULL,
                    lastNewAtMillis INTEGER NOT NULL,
                    endedAtMillis INTEGER
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE INDEX IF NOT EXISTS
                index_visits_startedAtMillis
                ON visits(startedAtMillis)
                """.trimIndent()
            )
        }
    }

data class C14VisitOutcome(
    val step: VisitStep,
    val endedVisitId: Long? = null,
    val endedMeters: Double = 0.0
)

suspend fun updateVisit(
    database: UdukaartDatabase,
    timeMillis: Long,
    openedNew: Boolean
): C14VisitOutcome {

    val dao = database.visitDao()

    val open = dao.open()

    val step = visitStep(
        open,
        timeMillis,
        openedNew
    )

    var endedId: Long? = null

    var endedMeters = 0.0

    if (
        open != null &&
        (
                step == VisitStep.END ||
                        step == VisitStep.END_AND_START
                )
    ) {

        endedMeters = dao.openedMetersBetween(
            open.startedAtMillis,
            open.lastNewAtMillis
        )

        dao.end(
            open.id,
            visitEnd(open)
        )

        endedId = open.id
    }

    when (step) {

        VisitStep.START,
        VisitStep.END_AND_START -> {

            dao.insert(
                VisitEntity(
                    startedAtMillis = timeMillis,
                    lastNewAtMillis = timeMillis
                )
            )
        }

        VisitStep.CONTINUE -> {

            if (open != null) {

                dao.touch(
                    open.id,
                    timeMillis
                )
            }
        }

        else -> Unit
    }

    return C14VisitOutcome(
        step,
        endedId,
        endedMeters
    )
}