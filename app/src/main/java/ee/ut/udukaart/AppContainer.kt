package ee.ut.udukaart

import android.app.Application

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
        container = AppContainer()
    }
}