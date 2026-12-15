package ee.ut.udukaart

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.util.LruCache
import com.google.android.gms.maps.model.Tile
import com.google.android.gms.maps.model.TileProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.ByteArrayOutputStream

const val CLEAR_WIDTH_M = 24.0

data class FogHole(
    val segment: Segment,
    val fromM: Double,
    val toM: Double
)

class FogState {

    private val _changes = MutableStateFlow(0)

    val changes = _changes.asStateFlow()

    @Volatile
    private var segments =
        emptyMap<Long, Segment>()

    @Volatile
    private var spans =
        emptyList<OpenedSpanEntity>()

    @Volatile
    private var pending =
        emptyMap<Long, Double>()

    @Volatile
    private var extra =
        emptyList<FogHole>()

    fun version(): Int = _changes.value

    @Synchronized
    fun setSegments(items: List<Segment>) {

        segments = items.associateBy { it.id }

        bump()
    }

    @Synchronized
    fun setOpened(
        spans: List<OpenedSpanEntity>,
        shapes: Map<Long, Segment> = emptyMap()
    ) {

        this.spans = spans

        segments = segments + shapes

        bump()
    }

    @Synchronized
    fun setExtraHoles(holes: List<FogHole>) {

        extra = holes

        bump()
    }

    fun near(point: Point): List<Segment> =
        segments.values.filter {
            distanceToPolyline(
                point,
                it.points
            ) <= 100.0
        }

    @Synchronized
    fun showPending(
        segmentId: Long,
        meter: Double
    ) {

        pending = pending + (segmentId to meter)

        bump()
    }

    @Synchronized
    fun clearPending(segmentId: Long) {

        pending = pending - segmentId

        bump()
    }

    @Synchronized
    fun holesIn(area: BoundingBox): List<FogHole> {

        val result =
            mutableListOf<FogHole>()

        for (span in spans) {

            val segment =
                segments[span.segmentId]
                    ?: continue

            result.add(
                FogHole(
                    segment,
                    span.fromM,
                    span.toM
                )
            )
        }

        for ((id, meter) in pending) {

            val segment =
                segments[id] ?: continue

            result.add(
                FogHole(
                    segment,
                    (meter - 10.0).coerceAtLeast(0.0),
                    (meter + 10.0)
                        .coerceAtMost(
                            segment.lengthMeters
                        )
                )
            )
        }

        result.addAll(extra)

        return result.filter { hole ->

            val b = hole.segment.bounds

            b.minLat <= area.maxLat &&
                    b.maxLat >= area.minLat &&
                    b.minLon <= area.maxLon &&
                    b.maxLon >= area.minLon
        }
    }

    private fun bump() {
        _changes.value = _changes.value + 1
    }
}

class FogTileProvider(
    private val state: FogState
) : TileProvider {

    private val cache =
        object : LruCache<String, ByteArray>(
            8 * 1024 * 1024
        ) {

            override fun sizeOf(
                key: String,
                value: ByteArray
            ): Int = value.size
        }

    override fun getTile(
        x: Int,
        y: Int,
        zoom: Int
    ): Tile {

        val tile = TileId(zoom, x, y)

        val key =
            "$zoom/$x/$y@${state.version()}"

        cache.get(key)?.let {

            return Tile(
                TILE_SIZE,
                TILE_SIZE,
                it
            )
        }

        val bounds = tileBounds(tile)

        val bitmap = Bitmap.createBitmap(
            TILE_SIZE,
            TILE_SIZE,
            Bitmap.Config.ARGB_8888
        )

        val canvas = Canvas(bitmap)

        canvas.drawColor(
            Color.argb(210, 206, 214, 224)
        )

        val latitude =
            (bounds.minLat + bounds.maxLat) / 2

        val paint = Paint(
            Paint.ANTI_ALIAS_FLAG
        ).apply {

            style = Paint.Style.STROKE

            strokeCap = Paint.Cap.ROUND

            strokeJoin = Paint.Join.ROUND

            strokeWidth = metersToPixels(
                CLEAR_WIDTH_M,
                latitude,
                zoom
            )

            xfermode = PorterDuffXfermode(
                PorterDuff.Mode.CLEAR
            )
        }

        for (
        hole in state.holesIn(
            bounds.expand(0.001)
        )
        ) {

            val a = pointAtMeter(
                hole.segment,
                hole.fromM
            )

            val b = pointAtMeter(
                hole.segment,
                hole.toM
            )

            val (ax, ay) = pointInTile(
                a.lat, a.lon, tile
            )

            val (bx, by) = pointInTile(
                b.lat, b.lon, tile
            )

            canvas.drawLine(
                ax, ay,
                bx, by,
                paint
            )
        }

        val output = ByteArrayOutputStream()

        bitmap.compress(
            Bitmap.CompressFormat.PNG,
            100,
            output
        )

        bitmap.recycle()

        val bytes = output.toByteArray()

        cache.put(key, bytes)

        return Tile(
            TILE_SIZE,
            TILE_SIZE,
            bytes
        )
    }
}