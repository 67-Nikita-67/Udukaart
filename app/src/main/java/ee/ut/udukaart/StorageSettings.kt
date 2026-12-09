package ee.ut.udukaart
import android.content.Context
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Query
import androidx.room.withTransaction
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.IOException

private val Context.storageStore
        by preferencesDataStore(
            name = "storage_settings",
            produceMigrations = { context ->
                listOf(
                    SharedPreferencesMigration(
                        context,
                        "storage_prefs",
                        setOf("ceiling_mb")
                    )
                )
            }
        )

private val CEILING =
    intPreferencesKey("ceiling_mb")
private val WARN =
    booleanPreferencesKey("storage_warning")
private const val DEFAULT_MB = 100
private const val SEGMENT_BYTES = 160L
private const val SPAN_BYTES = 64L
data class StoragePreferences(
    val ceilingMb: Int,
    val warningEnabled: Boolean
)

class StorageSettings(
    private val context: Context
) {

    val preferences: Flow<StoragePreferences> =
        context.storageStore.data
            .catch { error ->
                if (error is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw error
                }
            }
            .map { preferences ->

                StoragePreferences(
                    ceilingMb =
                        preferences[CEILING]
                            ?: DEFAULT_MB,

                    warningEnabled =
                        preferences[WARN] ?: true
                )
            }

    suspend fun increase() {
        context.storageStore.edit { preferences ->

            val old =
                preferences[CEILING] ?: DEFAULT_MB

            preferences[CEILING] =
                (old.toLong() + 100)
                    .coerceAtMost(
                        Int.MAX_VALUE.toLong()
                    )
                    .toInt()
        }
    }

    suspend fun setCeiling(value: Int) {
        require(value >= 0)

        context.storageStore.edit {
            it[CEILING] = value
        }
    }

    suspend fun setWarning(value: Boolean) {
        context.storageStore.edit {
            it[WARN] = value
        }
    }
}

data class CityStorageRow(
    val id: Long,
    val name: String,
    val segmentCount: Long,
    val spanCount: Long
) {
    val bytes: Long
        get() =
            segmentCount * SEGMENT_BYTES +
                    spanCount * SPAN_BYTES
}

@Dao
interface StorageDao {

    @Query(
        """SELECT c.id, c.name,
             (SELECT COUNT(*)
                FROM segments s
                JOIN ways w ON w.osmId = s.wayId
               WHERE w.cityId = c.id) AS segmentCount,

             (SELECT COUNT(*)
                FROM opened_spans o
                JOIN segments s ON s.id = o.segmentId
                JOIN ways w ON w.osmId = s.wayId
               WHERE w.cityId = c.id) AS spanCount

           FROM cities c
           ORDER BY c.name"""
    )
    fun cityUsage(): Flow<List<CityStorageRow>>

    @Query(
        """DELETE FROM cities
           WHERE id = :id
             AND (SELECT COUNT(*) FROM cities) > 1"""
    )
    suspend fun deleteUnlessLast(id: Long): Int

    @Query("SELECT COUNT(*) FROM cities")
    suspend fun cityCount(): Int
}

class StorageViewModel(
    private val db: UdukaartDatabase,
    private val settings: StorageSettings
) : ViewModel() {

    val preferences =
        settings.preferences.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            StoragePreferences(DEFAULT_MB, true)
        )

    val usage =
        db.storageDao().cityUsage().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    fun increase() {
        viewModelScope.launch {
            settings.increase()
        }
    }

    fun setCeiling(value: Int) {
        viewModelScope.launch {
            settings.setCeiling(value)
        }
    }

    fun setWarning(value: Boolean) {
        viewModelScope.launch {
            settings.setWarning(value)
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            db.storageDao().deleteUnlessLast(id)
        }
    }

    fun addDemoCity() {

        viewModelScope.launch {

            db.withTransaction {

                if (
                    db.cityDao().byName("Narva") != null
                ) {
                    return@withTransaction
                }

                val city = db.cityDao().insert(
                    CityEntity(
                        name = "Narva",
                        bounds = BoundingBox(
                            59.35, 59.45,
                            28.1, 28.3
                        )
                    )
                )

                db.wayDao().insertAll(
                    listOf(
                        WayEntity(
                            900001L,
                            city,
                            null,
                            "footway"
                        )
                    )
                )

                SpatialIndex(db).insertAll(
                    listOf(
                        SegmentEntity(
                            wayId = 900001L,
                            seq = 0,
                            startLat = 59.4,
                            startLon = 28.2,
                            endLat = 59.401,
                            endLon = 28.2,
                            startNode = 9000011L,
                            endNode = 9000012L,
                            lengthMeters = 111.32
                        )
                    )
                )
            }
        }
    }

    companion object {

        val Factory = viewModelFactory {

            initializer {

                val app =
                    this[APPLICATION_KEY]
                            as UdukaartApplication

                StorageViewModel(
                    app.container.database,
                    StorageSettings(app)
                )
            }
        }
    }
}