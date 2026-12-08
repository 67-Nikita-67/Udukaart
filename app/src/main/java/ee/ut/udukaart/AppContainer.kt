package ee.ut.udukaart
import android.app.Application
import android.util.Log

class AppContainer {

    val streetRepository: StreetRepository by lazy {
        FakeStreetRepository()
    }

    val locationSource: LocationSource by lazy {
        FakeLocationSource()
    }
    val photoRepository: PhotoRepository by lazy {
        FakePhotoRepository()
    }
}
class UdukaartApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()

        Log.i("Startup", "Application.onCreate")

        container = AppContainer()
    }
}