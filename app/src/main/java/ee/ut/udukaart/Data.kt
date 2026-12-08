package ee.ut.udukaart

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

data class Street(
    val id: Long,
    val name: String,
    val city: String,
    val meters: Double,
    val walkedMeters: Double
) {
    val fullyWalked: Boolean
        get() = walkedMeters >= meters
}

data class Point(
    val lat: Double,
    val lon: Double
)

interface StreetRepository {
    fun streets(city: String): Flow<List<Street>>
    suspend fun street(id: Long): Street?
}

interface LocationSource {
    fun points(): Flow<Point>
}

class FakeStreetRepository(
    initial: List<Street> = sampleStreets
) : StreetRepository {

    private val data = MutableStateFlow(initial)

    override fun streets(city: String): Flow<List<Street>> =
        data.map { list -> list.filter { it.city == city } }

    override suspend fun street(id: Long): Street? =
        data.value.find { it.id == id }
}

class FakeLocationSource(
    private val track: List<Point> = sampleTrack
) : LocationSource {

    override fun points(): Flow<Point> = flow {
        while (true) {
            for (p in track) {
                emit(p)
                delay(500)
            }
        }
    }
}
val sampleStreets = listOf(
    Street(1, "Rüütli", "Tartu", 210.0, 210.0),
    Street(2, "Küüni", "Tartu", 260.0, 150.0),
    Street(3, "Lai", "Tartu", 420.0, 0.0),
    Street(4, "Vabaduse pst", "Tartu", 800.0, 600.0),
    Street(5, "Viru", "Tallinn", 540.0, 540.0),
    Street(6, "Pärnu mnt", "Tallinn", 1200.0, 300.0)
)

val sampleTrack = listOf(
    Point(58.3776, 26.7290),
    Point(58.3781, 26.7292),
    Point(58.3790, 26.7301)
)
interface PhotoRepository {
    fun photos(): Flow<List<PhotoItem>>
}

class FakePhotoRepository : PhotoRepository {

    private val data = MutableStateFlow(
        listOf(
            PhotoItem(1, "Rüütli"),
            PhotoItem(2, "Küüni"),
            PhotoItem(3, "Vabaduse pst")
        )
    )

    override fun photos(): Flow<List<PhotoItem>> =
        data
}
class EmptyStreetRepository : StreetRepository {

    override fun streets(city: String): Flow<List<Street>> =
        flow {
            emit(emptyList())
        }

    override suspend fun street(id: Long): Street? =
        null
}

class FailingStreetRepository : StreetRepository {

    override fun streets(city: String): Flow<List<Street>> =
        flow {
            throw IllegalStateException(
                "Repository unavailable"
            )
        }

    override suspend fun street(id: Long): Street? {
        throw IllegalStateException(
            "Repository unavailable"
        )
    }
}