package ee.ut.udukaart
import androidx.room.withTransaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot

// Loeng 9 · üks tõeallikas
//
// LUGEMINE käib alati andmebaasist. KIRJUTAMINE käib võrgust andmebaasi.
// Nende kahe vahel ei ole otseteed — ekraan ei näe võrgukihti kunagi.

/** Võrgu tulemus TÜÜBINA: iga haru on ekraanil eri olek. */
sealed interface NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>
    data object NoConnection : NetworkResult<Nothing>
    data object Timeout : NetworkResult<Nothing>
    data class ServerError(val code: Int) : NetworkResult<Nothing>
    data class BadResponse(val reason: String) : NetworkResult<Nothing>
}

/**
 * Erindist tüübiks — kogu teisendus ühes kohas, võrgukihi servas.
 *
 * Pärast seda funktsiooni ei näe ükski ülemine kiht enam erindeid ja ekraan
 * saab ammendava `when`-i ilma `else`-haruta.
 */
suspend fun <T> safeCall(
    timeoutMillis: Long = 60_000,
    block: suspend () -> T,
): NetworkResult<T> = try {
    NetworkResult.Success(withTimeout(timeoutMillis) { block() })
} catch (e: TimeoutCancellationException) {
    NetworkResult.Timeout
} catch (e: CancellationException) {
    // EI ole viga: kasutaja lahkus või ulatus lõppes. Viska EDASI.
    throw e
} catch (e: IOException) {
    NetworkResult.NoConnection
} catch (e: HttpException) {
    NetworkResult.ServerError(e.code())
} catch (e: SerializationException) {
    NetworkResult.BadResponse(e.message ?: "tundmatu kuju")
}

class CityRepository(
    private val api: OverpassApi,
    private val database: UdukaartDatabase,
) {
    private val cities: CityDao = database.cityDao()
    private val streets: StreetDao = database.streetDao()
    private val wayDao: WayDao = database.wayDao()
    private val segmentDao: SegmentDao = database.segmentDao()

    /**
     * LUGEMINE: alati andmebaasist, mitte kunagi võrgust.
     *
     * ★ SEE ON `download`-i TEINE POOL ja ta on siin paari pärast: ekraanid
     * lähevad `StreetRepository`-le (loeng 6 liides), see repositoorium on
     * LINNA allalaadimise oma. Kaks meetodit kõrvuti näitavad, et võrk
     * puudutab andmebaasi ja ekraan ei puuduta võrku kunagi.
     */
    fun streetsIn(city: String): Flow<List<Street>> =
        streets.streetsInCity(city).map { rows -> rows.map { it.toDomain(city) } }

    /** LUGEMINE: osakaal tuleb samuti andmebaasist, arvutatud päringuga. */
    fun coverage(city: String): Flow<CoverageRow> = streets.coverage(city)

    /** Pooleli jäänud allalaadimine: linn, tema osad ja osad, mis on juba salvestatud. */
    private class Pending(
        val area: CityArea,
        val tiles: List<BoundingBox>,
        val savedTiles: MutableSet<Int> = mutableSetOf(),
    )

    private val pending = HashMap<String, Pending>()

    // Kaks allalaadimist korraga (ekraan ja taustatöö) ootavad teineteist
    private val downloading = Mutex()

    /**
     * KIRJUTAMINE: võrgust andmebaasi, OSADE KAUPA.
     *
     * Esimene päring toob linna piiri ja linnaosad. Piirist tuleb kast ja
     * kastist osad, mida piir puudutab (`CityArea.tiles`); iga osa tuleb
     * omaette päringuga ja salvestub omaette tehingus. Tagastab, mitu uut teed
     * võrku lisandus. Ekraan ei saa siit andmeid — ta saab nad voost, mis
     * uueneb ise niipea, kui andmebaas muutub.
     *
     * `box` on linnale, keda kataloogis ei ole: kataloogi linna kast tuleb
     * alati tema piirist. `onProgress` saab „k osa N-ist“ — esimest korda kohe
     * pärast piiri, sest osade arv selgub alles temast.
     *
     * ★ KATKESTUS EI VII TEHTUT KAASA. Kui osa 7 kukub, on osad 1–6 kettal ja
     * järgmine kutse alustab osast 7. Pooleli olek elab protsessi mälus: pärast
     * protsessi surma küsitakse ka valmis osad uuesti, ja `IGNORE` teeb
     * korduse kahjutuks.
     */
    suspend fun download(
        city: String,
        box: BoundingBox? = null,
        onProgress: (saved: Int, total: Int) -> Unit = { _, _ -> },
    ): NetworkResult<Int> = downloading.withLock {
        val boundaryId = catalogCity(city)?.boundaryRelationId
        require(boundaryId != null || box != null) {
            "$city: linna ei ole kataloogis ja kasti ei antud"
        }
        val job = pending[city] ?: run {
            val query = cityAreasQuery(boundaryId, box)
            val areas = when (val r = safeCall { api.interpreter(query) }) {
                is NetworkResult.Success -> r.data.elements
                else -> return@withLock r.failure()
            }
            // Piiride kokkupanek on ARVUTUS, mitte ootamine
            val area = withContext(Dispatchers.Default) { cityAreaOf(areas, box, boundaryId) }
                ?: return@withLock NetworkResult.BadResponse("linna piiri vastuses ei ole")
            Pending(area, withContext(Dispatchers.Default) { area.tiles() })
                .also { pending[city] = it }
        }

        var added = 0
        onProgress(job.savedTiles.size, job.tiles.size)
        for ((index, tile) in job.tiles.withIndex()) {
            if (index in job.savedTiles) continue
            val elements = when (val r = safeCall { api.interpreter(walkableWaysQuery(tile)) }) {
                is NetworkResult.Success -> r.data.elements
                else -> return@withLock r.failure()
            }
            val ways = withContext(Dispatchers.Default) { importNetwork(elements, job.area) }
            added += save(city, job.area.bounds, ways)
            job.savedTiles += index
            onProgress(job.savedTiles.size, job.tiles.size)
        }
        pending.remove(city)
        NetworkResult.Success(added)
    }

    /**
     * Ühe osa read ÜHES tehingus: linn, tänavad, teed, lõigud.
     *
     * ★ TEHING ALGAB PÄRAST VÕRKU, MITTE ENNE. Tehing, mis ootab serverit,
     *   hoiab andmebaasi luku all nii kaua, kui server viitsib mõelda.
     *
     * ★★ KÕIK KOLM ON `IGNORE`: tänav nime järgi, tee `osmId` järgi, lõik
     *   `(wayId, seq)` järgi. Osade serval tulev tee ja korduv allalaadimine ei
     *   tee duplikaati ega muuda olemasolevat rida — ja lõigu id jääb samaks
     *   koos avatud meetritega, mis talle viitavad. Hind: OSM-i hilisem
     *   parandus juba laaditud tee kujus siia ei jõua.
     */
    private suspend fun save(city: String, box: BoundingBox, ways: List<ImportedWay>): Int =
        database.withTransaction {
            val cityId = cities.byName(city)?.id
                ?: cities.insert(CityEntity(name = city, bounds = box))

            streets.insertAll(
                ways.mapNotNull { it.streetName }.distinct()
                    .map { StreetEntity(cityId = cityId, name = it) }
            )
            // Uute JA olemasolevate tänavate id-d: IGNORE ei anna vahele jäetu id-d
            val streetIds = streets.inCity(cityId).associate { it.name to it.id }

            val inserted = wayDao.insertAll(
                ways.map { way ->
                    WayEntity(
                        osmId = way.osmId,
                        cityId = cityId,
                        streetId = way.streetName?.let { streetIds[it] },
                        highway = way.highway,
                        footway = way.footway,
                        counted = way.counted,
                    )
                }
            )
            SpatialIndex(database).insertAll(
                ways.flatMap { it.segments }
            )
            inserted.count { it != -1L }
        }
}

/**
 * Viga jääb veaks, ainult tema tüüp muutub — `NetworkResult<Nothing>` sobib
 * iga `NetworkResult<T>` asemele. `else`-haru ei ole: uus haru annab
 * kompileerimisvea just siin.
 */
private fun NetworkResult<*>.failure(): NetworkResult<Nothing> = when (this) {
    is NetworkResult.Success -> error("edu ei ole viga")
    is NetworkResult.NoConnection -> this
    is NetworkResult.Timeout -> this
    is NetworkResult.ServerError -> this
    is NetworkResult.BadResponse -> this
}

/** Kahe punkti kaugus meetrites. Piisavalt täpne linna mõõtkavas. */
fun distanceMeters(a: GeoPoint, b: GeoPoint): Double {
    val metersPerLat = 111_320.0
    val metersPerLon = 111_320.0 * cos(Math.toRadians((a.latitude + b.latitude) / 2.0))
    val dLat = abs(a.latitude - b.latitude) * metersPerLat
    val dLon = abs(a.longitude - b.longitude) * metersPerLon
    return hypot(dLat, dLon)
}
