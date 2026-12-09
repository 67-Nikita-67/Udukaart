package ee.ut.udukaart
import android.app.Application
import android.content.Context
import android.util.Log
import androidx.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
class AppContainer(context: Context) {

    val database: UdukaartDatabase =
        Room.databaseBuilder(
            context.applicationContext,
            UdukaartDatabase::class.java,
            UdukaartDatabase.NAME
        )
            .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3
            )
            .build()

    val streetRepository: StreetRepository =
        RoomStreetRepository(database.streetDao())

    val locationSource: LocationSource =
        FakeLocationSource()

    val photoRepository: PhotoRepository by lazy {
        FakePhotoRepository()
    }

    val cityDao = database.cityDao()
    val streetDao = database.streetDao()
    val wayDao = database.wayDao()
    val segmentDao = database.segmentDao()
    val openedSpanDao = database.openedSpanDao()
    val pointDao = database.pointDao()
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