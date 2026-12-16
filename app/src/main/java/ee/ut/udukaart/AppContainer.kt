package ee.ut.udukaart

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine
import okhttp3.OkHttpClient

class AppContainer(
    context: Context,
    private val pointCipher: SecretCipher =
        AesSecretCipher(pointsKey())
) {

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
                MIGRATION_4_5,
                migration5To6(pointCipher),
                MIGRATION_6_7,
                MIGRATION_7_8
            )
            .addTypeConverter(
                SecretConverters(pointCipher)
            )
            .setJournalMode(
                RoomDatabase.JournalMode.TRUNCATE
            )
            .addCallback(C12_DATABASE_CALLBACK)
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

open class UdukaartApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val scope =
        CoroutineScope(
            SupervisorJob() + Dispatchers.IO
        )

    protected open fun createContainer(): AppContainer {
        return AppContainer(this)
    }

    override fun onCreate() {

        super.onCreate()

        Log.i("Startup", "Application.onCreate")

        container = createContainer()

        scope.launch {
            seedIfEmpty(container.database)
        }
    }
}