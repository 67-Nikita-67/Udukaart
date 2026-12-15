package ee.ut.udukaart

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun FogMap(
    city: String,
    modifier: Modifier = Modifier
) {

    if (!BuildConfig.HAS_MAPS_KEY) {

        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {

            Text("Google Maps API key is missing")
        }

        return
    }

    val context = LocalContext.current

    val container =
        (context.applicationContext
                as UdukaartApplication).container

    val fog = container.fogState
    val centres by remember(city) {

        container.segmentDao.centreNetwork(city)

    }.collectAsStateWithLifecycle(
        initialValue = emptyList()
    )

    val counted by remember(city) {

        container.segmentDao.countedNetwork(city)

    }.collectAsStateWithLifecycle(
        initialValue = emptyList()
    )

    val spans by container.openedSpanDao
        .observeAll()
        .collectAsStateWithLifecycle(
            initialValue = emptyList()
        )

    LaunchedEffect(centres, counted, spans) {

        val segments = counted
            .map { it.toMapSegment() }
            .associateBy { it.id }

        val holes = spans.mapNotNull { span ->

            segments[span.segmentId]?.let {

                FogHole(
                    it,
                    span.fromM,
                    span.toM
                )
            }
        }

        val extra = centres.flatMap {

            centreHoles(
                it.toMapSegment(),
                holes
            )
        }

        fog.setExtraHoles(extra)
    }

    val version by
    fog.changes.collectAsStateWithLifecycle()

    val provider = remember(version) {
        SimpleFogProvider(fog) { null }
    }

    val center = when (city) {

        "Narva" -> LatLng(59.3772, 28.1903)

        "Tartu" -> LatLng(58.3776, 26.7290)

        "Pärnu" -> LatLng(58.3859, 24.4971)

        "Elva" -> LatLng(58.2224, 26.4210)

        else -> LatLng(59.4370, 24.7536)
    }
    val since = LocalDate.now()
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()

    val today by remember(since) {

        container.pointDao.today(since)

    }.collectAsStateWithLifecycle(
        initialValue = emptyList()
    )

    val districts = remember(counted) {

        counted
            .filter { it.district != null }
            .groupBy { it.district }
            .values
            .map { rows ->

                districtHull(
                    rows.map {
                        it.toMapSegment()
                    }
                )
            }
    }

    val camera = rememberCameraPositionState {

        position =
            CameraPosition.fromLatLngZoom(
                center,
                15f
            )
    }

    LaunchedEffect(city) {

        camera.position =
            CameraPosition.fromLatLngZoom(
                center,
                15f
            )
    }
    val viewportLoader = remember {

        ViewportLoading(container.segmentDao)
    }

    var visibleSegments by remember {

        mutableStateOf(
            emptyList<Segment>()
        )
    }

    LaunchedEffect(
        camera.isMoving,
        city,
        version
    ) {

        if (!camera.isMoving) {

            val bounds =
                camera.projection
                    ?.visibleRegion
                    ?.latLngBounds

            if (bounds != null) {

                visibleSegments =
                    viewportLoader.load(
                        city,
                        BoundingBox(
                            minLat =
                                bounds.southwest.latitude,
                            maxLat =
                                bounds.northeast.latitude,
                            minLon =
                                bounds.southwest.longitude,
                            maxLon =
                                bounds.northeast.longitude
                        )
                    )

                android.util.Log.d(
                    "ViewportLoading",
                    "Loaded segments: ${visibleSegments.size}"
                )
            }
        }
    }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = camera
    ) {

        key(version) {

            TileOverlay(
                tileProvider = provider,
                fadeIn = false,
                zIndex = 0f
            )
        }

        for (district in districts) {

            if (district.size >= 3) {

                Polygon(
                    points = district.map {
                        LatLng(it.lat, it.lon)
                    },
                    fillColor = Color.Blue.copy(
                        alpha = 0.10f
                    ),
                    strokeColor = Color.Blue.copy(
                        alpha = 0.7f
                    ),
                    strokeWidth = 3f,
                    zIndex = 1f
                )
            }
        }

        if (
            today.size >= 2 &&
            routeLayer(today.size) ==
            LayerKind.POLYLINE
        ) {

            val route = simplify(
                today.map {
                    Point(
                        it.latitude,
                        it.longitude
                    )
                },
                routeTolerance(camera.position.zoom)
            )

            Polyline(
                points = route.map {
                    LatLng(it.lat, it.lon)
                },
                color = Color(0xFF1565C0),
                width = 8f,
                zIndex = 2f
            )
        }
    }
}