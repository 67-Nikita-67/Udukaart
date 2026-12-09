package ee.ut.udukaart
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.cos
import kotlin.math.hypot

const val UNNAMED_WAYS_ID = 0L

fun StreetRow.toDomain(city: String) = Street(
    id = id ?: UNNAMED_WAYS_ID,
    name = name.orEmpty(),
    city = city,
    meters = meters,
    walkedMeters = walkedMeters
)

class RoomStreetRepository(
    private val streets: StreetDao
) : StreetRepository {

    override fun streets(city: String): Flow<List<Street>> =
        streets.streetsInCity(city).map { rows ->
            rows.map { it.toDomain(city) }
        }

    override suspend fun street(id: Long): Street? =
        streets.street(id, MapViewModel.CITY)
            ?.toDomain(MapViewModel.CITY)
}

suspend fun seedIfEmpty(database: UdukaartDatabase) {
    val name = "Tallinn"
    val cities = database.cityDao()

    if (database.storageDao().cityCount() > 0) return

    database.withTransaction {
        val cityId = cities.insert(
            CityEntity(
                name = name,
                bounds = TALLINN_BOX
            )
        )

        val names = SEED_WAYS
            .mapNotNull { it.street }
            .distinct()

        val streetIds = names.zip(
            database.streetDao().insertAll(
                names.map {
                    StreetEntity(
                        cityId = cityId,
                        name = it
                    )
                }
            )
        ).toMap()

        database.wayDao().insertAll(
            SEED_WAYS.map { way ->
                WayEntity(
                    osmId = way.osmId,
                    cityId = cityId,
                    streetId = way.street?.let {
                        streetIds.getValue(it)
                    },
                    highway = way.highway,
                    footway = way.footway,
                    counted = way.counted
                )
            }
        )

        val segments = SEED_WAYS.flatMap {
            it.segments()
        }

        val segmentIds =
            SpatialIndex(database).insertAll(segments)

        val byKey = segments.zip(segmentIds)
            .associate { (s, id) ->
                (s.wayId to s.seq) to (s to id)
            }

        database.openedSpanDao().insertAll(
            SEED_SPANS.map { span ->
                val (segment, id) =
                    byKey.getValue(
                        span.wayId to span.seq
                    )

                OpenedSpanEntity(
                    segmentId = id,
                    fromM = span.from * segment.lengthMeters,
                    toM = span.to * segment.lengthMeters,
                    openedAtMillis = tallinnTime(span.openedAt)
                )
            }
        )

        database.pointDao().insertAll(SEED_POINTS)
    }
}

val TALLINN_BOX =
    BoundingBox(59.35, 59.50, 24.55, 24.93)

private class SeedNode(
    val id: Long,
    val lat: Double,
    val lon: Double
)

private class SeedWay(
    val osmId: Long,
    val street: String?,
    val highway: String,
    val district: String,
    val nodes: List<SeedNode>,
    val footway: String? = null,
    val counted: Boolean = true
) {
    fun segments(): List<SegmentEntity> =
        nodes.zipWithNext().mapIndexed { seq, (a, b) ->
            SegmentEntity(
                wayId = osmId,
                seq = seq,
                startLat = a.lat,
                startLon = a.lon,
                endLat = b.lat,
                endLon = b.lon,
                startNode = a.id,
                endNode = b.id,
                lengthMeters = seedLengthMeters(a, b),
                district = district
            )
        }
}

private class SeedSpan(
    val wayId: Long,
    val seq: Int,
    val from: Double,
    val to: Double,
    val openedAt: String
)

private fun seedLengthMeters(
    a: SeedNode,
    b: SeedNode
): Double {
    val metersPerLat = 111320.0

    val metersPerLon =
        111320.0 *
                cos(Math.toRadians((a.lat + b.lat) / 2.0))

    return hypot(
        (a.lat - b.lat) * metersPerLat,
        (a.lon - b.lon) * metersPerLon
    )
}

private fun tallinnTime(local: String): Long =
    LocalDateTime.parse(local)
        .atZone(ZoneId.of("Europe/Tallinn"))
        .toInstant()
        .toEpochMilli()

private val SEED_WAYS = listOf(
    SeedWay(
        101, "Pikk", "residential", "Vanalinn",
        listOf(
            SeedNode(1001, 59.43790, 24.74550),
            SeedNode(1002, 59.43880, 24.74640),
            SeedNode(1003, 59.43990, 24.74760),
            SeedNode(1004, 59.44090, 24.74880),
            SeedNode(1005, 59.44150, 24.75000)
        )
    ),

    SeedWay(
        102, "Lai", "residential", "Vanalinn",
        listOf(
            SeedNode(1011, 59.43840, 24.74390),
            SeedNode(1012, 59.43950, 24.74480),
            SeedNode(1013, 59.44060, 24.74580),
            SeedNode(1014, 59.44150, 24.74660)
        )
    ),

    SeedWay(
        103, "Vene", "living_street", "Vanalinn",
        listOf(
            SeedNode(1021, 59.43740, 24.74730),
            SeedNode(1022, 59.43850, 24.74800),
            SeedNode(1023, 59.43960, 24.74860)
        )
    ),

    SeedWay(
        104, "Lühike jalg", "steps", "Vanalinn",
        listOf(
            SeedNode(1031, 59.43660, 24.74300),
            SeedNode(1032, 59.43690, 24.74220)
        )
    ),

    SeedWay(
        105, null, "footway", "Vanalinn",
        listOf(
            SeedNode(1041, 59.43570, 24.73780),
            SeedNode(1042, 59.43640, 24.73880),
            SeedNode(1043, 59.43700, 24.73960)
        )
    ),

    SeedWay(
        106, "Roosikrantsi", "residential", "Tatari",
        listOf(
            SeedNode(1051, 59.43320, 24.74420),
            SeedNode(1052, 59.43220, 24.74330),
            SeedNode(1053, 59.43120, 24.74250)
        ),
        counted = false
    ),

    SeedWay(
        107, "Roosikrantsi", "footway", "Tatari",
        listOf(
            SeedNode(1061, 59.43320, 24.74404),
            SeedNode(1062, 59.43220, 24.74314),
            SeedNode(1063, 59.43120, 24.74234)
        ),
        footway = "sidewalk"
    ),

    SeedWay(
        108, "Roosikrantsi", "footway", "Tatari",
        listOf(
            SeedNode(1071, 59.43320, 24.74436),
            SeedNode(1072, 59.43220, 24.74346),
            SeedNode(1073, 59.43120, 24.74266)
        ),
        footway = "sidewalk"
    )
)

private val SEED_SPANS = listOf(
    SeedSpan(104, 0, 0.0, 1.0, "2026-09-12T17:30"),
    SeedSpan(101, 0, 0.0, 1.0, "2026-09-12T17:40"),
    SeedSpan(101, 1, 0.0, 1.0, "2026-09-12T17:42"),
    SeedSpan(101, 2, 0.0, 0.5, "2026-09-12T17:44"),
    SeedSpan(102, 0, 0.0, 0.4, "2026-09-20T08:15"),
    SeedSpan(108, 0, 0.0, 1.0, "2026-09-25T12:05"),
    SeedSpan(105, 1, 0.2, 0.9, "2026-09-25T12:20")
)
private val SEED_POINTS =
    (0 until 10).map { i ->
        PointEntity(
            latitude = 59.43790 + i * 0.00025,
            longitude = 24.74550 + i * 0.00027,
            accuracyMeters = 6f,
            timeMillis =
                tallinnTime("2026-09-12T17:40") +
                        i * 30000L,
            speedMs = 1.4f
        )
    }