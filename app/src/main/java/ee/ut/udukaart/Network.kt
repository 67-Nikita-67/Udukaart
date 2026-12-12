package ee.ut.udukaart
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory

// Loeng 9 · võrgukiht
//
// Kolm asja ühes failis: DTO-d (serveri kuju), Retrofiti liides ja klient.
// Päris projektis elaksid nad paketis `data/network`.

// ── DTO: SERVERI kuju, mitte domeeni oma ─────────────────────────────

@Serializable
data class OverpassResponse(
    // Vaikeväärtus teeb välja valikuliseks: vana klient ei kuku,
    // kui server saadab vastuse ilma selle väljata
    val elements: List<OverpassElement> = emptyList(),
)

@Serializable
data class OverpassElement(
    val id: Long = 0,
    val type: String = "",
    val tags: Map<String, String> = emptyMap(),
    // `out geom` annab tee sõlmede id-d JA koordinaadid, samas järjekorras:
    // `nodes[i]` on punkti `geometry[i]` sõlm. Id-d teevad lõigud naabriteks.
    val nodes: List<Long> = emptyList(),
    val geometry: List<GeoPoint> = emptyList(),
    // Relatsioonil (linna või linnaosa piir) on geomeetria liikmetel
    val members: List<OverpassMember> = emptyList(),
)

/**
 * Relatsiooni liige: piiri puhul üks joon, `role` on „outer“ või „inner“.
 * Liikme id-d (`ref`) ei loe keegi, seega teda DTO-s ei ole.
 */
@Serializable
data class OverpassMember(
    val type: String = "",
    val role: String = "",
    val geometry: List<GeoPoint> = emptyList(),
)

@Serializable
data class GeoPoint(
    // Serveri nimi ja Kotlini nimi ei pea kokku langema
    @SerialName("lat") val latitude: Double = 0.0,
    @SerialName("lon") val longitude: Double = 0.0,
)

// ── Retrofiti liides ─────────────────────────────────────────────────

interface OverpassApi {

    /**
     * Overpass võtab päringu TEKSTINA POST-i kehas, mitte JSON-ina.
     *
     * `suspend`: päring jookseb OkHttp oma lõimel ja funktsiooni võib kutsuda
     * pealõimelt, seega `withContext` siin ümber oleks liigne töö.
     */
    @POST("api/interpreter")
    suspend fun interpreter(@Body query: RequestBody): OverpassResponse
}

// ── Klient ───────────────────────────────────────────────────────────

/**
 * Kes me oleme ja kuidas meiega ühendust saab.
 *
 * ★ PANE SIIA OMA E-POST. Overpass on vabatahtlike ülal peetud ja tema
 * kasutusreeglid nõuavad kontakti: kui üks klient käitub halvasti, peab
 * serveri haldaja saama temaga rääkida, mitte kogu rakendust ära lõikama.
 * Kontaktita päring on see, mille peale server võib vastata 429 või vaikida —
 * ja tal on õigus.
 */
const val USER_AGENT = "Udukaart/0.9 (oppetoo; nikitanorman@ut.ee)"

/**
 * `Json` seadistus, ilma milleta rakendus kukub serveri järgmisel uuendusel.
 *
 * `ignoreUnknownKeys` on siin KÕIGE olulisem rida: vaikimisi on
 * kotlinx.serialization range ja uus väli serveri vastuses oleks erind.
 */
val udukaartJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

/**
 * ÜKS klient rakenduse peale.
 *
 * Iga uus `OkHttpClient` tähendab uut ühenduste kogumit ja uut lõimebasseini.
 * Kaks klienti = kaks korda rohkem ühendusi samale serverile.
 */
fun buildOkHttpClient(debug: Boolean): OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)
    .addInterceptor { chain ->
        // Viisakas klient ütleb, kes ta on ja kuidas temaga ühendust saada
        val request = chain.request().newBuilder()
            .header("User-Agent", USER_AGENT)
            .build()
        chain.proceed(request)
    }
    .apply {
        if (debug) {
            // AINULT silumisehituses: ka BASIC kirjutab Logcati iga päringu aadressi
            addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            })
        }
    }
    .build()

fun buildOverpassApi(client: OkHttpClient, baseUrl: String): OverpassApi =
    Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(udukaartJson.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(OverpassApi::class.java)

/**
 * Overpass QL päring: võrgu teed ühes ristkülikus — ühes allalaadimise osas.
 *
 * Server ainult KITSENDAB vastust; kas tee läheb võrku, otsustab `isInNetwork`
 * (`OsmImport.kt`). Suurem tänav tuleb ainult kõrvaloleva kõnniteega.
 * Jalgrattateed tulevad kõik: ka see, kus jalakäijat ei mainita, võib olla
 * tänava kõrval kulgev joon, mille järgi kesktelg arvestusest välja jääb.
 */
fun walkableWaysQuery(box: BoundingBox): RequestBody {
    val area = "(${box.minLat},${box.minLon},${box.maxLat},${box.maxLon})"
    val walkable = (WALKABLE_HIGHWAYS + "cycleway").joinToString("|")
    val streets = SIDEWALK_STREET_HIGHWAYS.joinToString("|")
    val ql = """
        [out:json][timeout:60];
        (
          way["highway"~"^($walkable)${'$'}"]$area;
          way["highway"~"^($streets)${'$'}"]["sidewalk"~"^(both|left|right|yes)${'$'}"]$area;
          way["highway"~"^($streets)${'$'}"]["sidewalk:both"="yes"]$area;
          way["highway"~"^($streets)${'$'}"]["sidewalk:left"="yes"]$area;
          way["highway"~"^($streets)${'$'}"]["sidewalk:right"="yes"]$area;
        );
        out geom;
    """.trimIndent()
    return ql.toRequestBody("text/plain".toMediaType())
}

/** Overpassi ala id on relatsiooni id pluss see arv — nii eristab server neid. */
const val OVERPASS_AREA_OFFSET = 3_600_000_000L

/**
 * Overpass QL päring: linna piir ja linnaosade piirid — ÜKS päring linna kohta.
 *
 * Linnaosa on esimene, mis leidub: kvartal (`boundary=place` +
 * `place=quarter|suburb`), siis `admin_level=10`, siis `admin_level=9`.
 * ★ KVARTALIL PEAB OLEMA `boundary=place`. Sama silt `place=quarter` on ka
 * mõnel haldusüksusel (Tallinnas Laagri asumil); ilma selle tingimuseta
 * läheks haldusüksus järjekorras kvartalite hulka.
 *
 * Kui piiri relatsiooni ei ole, küsitakse linnaosad kasti järgi.
 */
fun cityAreasQuery(boundaryRelationId: Long?, box: BoundingBox?): RequestBody {
    require(boundaryRelationId != null || box != null) { "piirita linnal peab olema kast" }
    val quarters = """rel["boundary"="place"]["place"~"^(quarter|suburb)${'$'}"]"""
    val admin = """rel["boundary"="administrative"]["admin_level"~"^(9|10)${'$'}"]"""
    val inBox = box?.let { "(${it.minLat},${it.minLon},${it.maxLat},${it.maxLon})" }
    val ql = if (boundaryRelationId != null) """
        [out:json][timeout:60];
        area(id:${OVERPASS_AREA_OFFSET + boundaryRelationId})->.city;
        (
          rel($boundaryRelationId);
          $quarters(area.city);
          $admin(area.city);
        );
        out geom;
    """.trimIndent() else """
        [out:json][timeout:60];
        (
          $quarters$inBox;
          $admin$inBox;
        );
        out geom;
    """.trimIndent()
    return ql.toRequestBody("text/plain".toMediaType())
}
