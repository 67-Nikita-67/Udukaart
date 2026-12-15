package ee.ut.udukaart

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import kotlinx.coroutines.flow.combine

class AppContainer(context: Context) {

    private val scope =
        CoroutineScope(
            SupervisorJob() + Dispatchers.IO
        )

    val database: UdukaartDatabase =
        Room.databaseBuilder(
            context.applicationContext,
            UdukaartDatabase::class.java,
            UdukaartDatabase.NAME
        )
            .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5
            )
            .build()

    val streetRepository: StreetRepository =
        RoomStreetRepository(database.streetDao())

    val settingsRepository =
        SettingsRepository(context.applicationContext)

    val locationSource: LocationSource =
        LocationSourceReal(
            context.applicationContext,
            settingsRepository.settings
        )

    val photoRepository: PhotoRepository by lazy {
        FakePhotoRepository()
    }

    val cityDao = database.cityDao()
    val streetDao = database.streetDao()
    val wayDao = database.wayDao()
    val segmentDao = database.segmentDao()
    val openedSpanDao = database.openedSpanDao()
    val pointDao = database.pointDao()

    private val httpClient: OkHttpClient =
        buildOkHttpClient(
            debug = BuildConfig.DEBUG
        )

    private val overpassApi: OverpassApi =
        PoliteOverpass(
            delegate = buildOverpassApi(
                httpClient,
                "https://overpass-api.de/"
            ),
            logger = { message ->
                if (BuildConfig.DEBUG) {
                    Log.d(
                        "PoliteOverpass",
                        message
                    )
                }
            }
        )

    val cityRepository =
        CityRepository(overpassApi, database)

    val cityCache =
        CityCache(
            db = database,
            repository = cityRepository,
            scope = scope
        )

    val fogState = FogState()

    val spanRecorder = SpanRecorder(
        database,
        fogState
    )

    init {

        scope.launch {

            combine(
                segmentDao.observeAllSegments(),
                openedSpanDao.observeAll()
            ) { segments, spans ->

                segments to spans

            }.collect { (segments, spans) ->

                val shapes =
                    segments.map {
                        it.toMapSegment()
                    }

                fogState.setSegments(shapes)

                fogState.setOpened(spans)
            }
        }
    }
}

class UdukaartApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val scope =
        CoroutineScope(
            SupervisorJob() + Dispatchers.IO
        )

    override fun onCreate() {
        super.onCreate()

        Log.i("Startup", "Application.onCreate")

        container = AppContainer(this)

        scope.launch {
            seedIfEmpty(container.database)
        }
    }
}