package ee.ut.udukaart

// Loeng 9 · Linnakataloog: nimest ei saa linna piiri tuletada
//
// ★★★ MIKS SEE FAIL OLEMAS ON. Overpass tahab ala, mitte nime. Kasutaja
// tahab valida NIME, mitte relatsiooni numbrit. Vahe peab keegi täitma — ja
// valikuid on täpselt kolm:
//
//   1. geokodeerimisteenus (Nominatim) — üks võrgupäring juurde, oma
//      päringupiirangud ja oma vead; ja ta annab ka vale vastuse, kui linnu
//      on mitu samanimelist;
//   2. kasutaja joonistab ala ise — töötab, aga esimene samm rakenduses
//      oleks „joonista piir“, mis on halb esimene samm;
//   3. LOETELU koodis — käputäis linnu, mis on kohe kasutatavad.
//
// Udukaart valib kolmanda: sihtrühm on „inimene ja tema oma linn“ ning Eesti
// linnu, mis semestriprojekti mõõtu mahuvad, on kümmekond.
//
// ★★ KATALOOG EI HOIA KASTI. Linn on tema piir — OpenStreetMapi relatsioon.
// Allalaadimise kast arvutatakse piirist (`cityAreaOf`): see on väikseim
// ristkülik, kuhu kogu piir mahub. Lõik läheb võrku ainult siis, kui tema
// keskpunkt on piiri sees (`CityArea`).

/**
 * Üks valitav linn: nimi, mida kasutaja näeb, ja linna piiri relatsioon
 * OpenStreetMapis.
 *
 * ★ KÄSITSI KIRJUTATUD KAST EI OLE LINN. Ümardatud ristkülik jätab linna
 * serva välja või võtab naabri sisse: Tartu omavalitsusse kuuluvad ka
 * Tähtvere külad läänes, Narva ümber tõmmatud kast ulatub üle jõe
 * Ivangorodi. Piir teab mõlemat.
 */
data class CatalogCity(
    val name: String,
    val boundaryRelationId: Long,
)

/**
 * Valitavad linnad.
 *
 * ★ SUURLINN LAADITAKSE OSADE KAUPA. Tallinna võrgu vastus on ühe päringuna
 * ligi 30 MB ja 168 000 lõiku — see ei mahu ühe päringu ajapiiri ega ühte
 * mälutükki. Piiri kast jagatakse võrdseteks osadeks (`tilesOf`), igaüks
 * kuni 25 km², ja küsitakse ainult osi, mida piir puudutab (`CityArea.tiles`).
 *
 * Enamasti on piir omavalitsus (`admin_level=7`). Pärnu, Kuressaare ja Elva
 * on asula (`admin_level=9`): Pärnu omavalitsus hõlmab ka Audru, Paikuse ja
 * Tõstamaa, Kuressaare kuulub Saaremaa ja Elva Elva valda.
 */
val CITY_CATALOG: List<CatalogCity> = listOf(
    CatalogCity("Tallinn", boundaryRelationId = 350902),
    CatalogCity("Narva", boundaryRelationId = 350429),
    CatalogCity("Tartu", boundaryRelationId = 351439),
    CatalogCity("Pärnu", boundaryRelationId = 351785),
    CatalogCity("Viljandi", boundaryRelationId = 351206),
    CatalogCity("Rakvere", boundaryRelationId = 352552),
    CatalogCity("Kuressaare", boundaryRelationId = 350695),
    CatalogCity("Võru", boundaryRelationId = 353009),
    CatalogCity("Elva", boundaryRelationId = 350811),
)

/** Kataloogi linn nime järgi. Tundmatu nimi annab `null`, mitte erindi. */
fun catalogCity(name: String): CatalogCity? =
    CITY_CATALOG.firstOrNull { it.name.equals(name, ignoreCase = true) }

/** Piirkasti ligikaudne pindala ruutkilomeetrites. */
fun boundsAreaKm2(bounds: BoundingBox): Double {
    val latKm = (bounds.maxLat - bounds.minLat) * 111.32
    val lonKm = (bounds.maxLon - bounds.minLon) * 111.32 *
            kotlin.math.cos(Math.toRadians((bounds.maxLat + bounds.minLat) / 2.0))
    return latKm * lonKm
}

/**
 * Ühe allalaadimise osa pindala, mille järgi kast jagatakse.
 *
 * Mõõdetud 30.09: Tallinna kõige tihedam 25 km² osa annab umbes 7 MB
 * vastust — sama palju kui terve Tartu. See mahub ühe päringu ajapiiri
 * (`[timeout:60]`) ja telefoni mällu.
 */
const val TILE_AREA_KM2 = 25.0

/** Mitu osa kummaski suunas: n × n osa, n = ⌈√(pindala / 25 km²)⌉, vähemalt 1. */
fun tileGrid(bounds: BoundingBox): Int =
    kotlin.math.ceil(kotlin.math.sqrt(boundsAreaKm2(bounds) / TILE_AREA_KM2)).toInt()
        .coerceAtLeast(1)

/**
 * Kast n × n võrdseks osaks, lõunast põhja ja läänest itta.
 *
 * ★ NAABEROSAD JAGAVAD SERVA. Overpass annab tee, mis puudutab osa, TERVENA —
 * ka see tee, mis ulatub naaberossa. Nii tuleb serval olev tee kaks korda,
 * ja `IGNORE` (`WayDao.insertAll`) jätab alles esimese. Auku osade vahele ei
 * jää, sest mõlemad servad arvutatakse samast valemist.
 */
fun tilesOf(bounds: BoundingBox): List<BoundingBox> {
    val n = tileGrid(bounds)
    fun lat(i: Int) =
        if (i == n) bounds.maxLat else bounds.minLat + (bounds.maxLat - bounds.minLat) * i / n
    fun lon(j: Int) =
        if (j == n) bounds.maxLon else bounds.minLon + (bounds.maxLon - bounds.minLon) * j / n
    return (0 until n).flatMap { i ->
        (0 until n).map { j -> BoundingBox(lat(i), lat(i + 1), lon(j), lon(j + 1)) }
    }
}
