package ee.ut.udukaart

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMapComposable
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberMarkerState

@Composable
@GoogleMapComposable
fun PhotoMarkersLayer(
    photos: List<PhotoEntity>,
    zoom: Int,
    onPhotoClick: (Long) -> Unit,
    onClusterClick: (PhotoCluster) -> Unit
) {

    val points =
        photos.mapNotNull { photo ->

            val lat =
                photo.latitude
                    ?: return@mapNotNull null

            val lon =
                photo.longitude
                    ?: return@mapNotNull null

            if (
                photo.confidence !=
                LocationConfidence.FRESH.name
            ) {
                return@mapNotNull null
            }

            ClusterPhoto(
                photo.id,
                lat,
                lon
            )
        }

    val result =
        clusterPhotos(
            points,
            zoom.coerceIn(0, 22)
        )

    for (photo in result.singles) {

        key(
            photo.id,
            photo.latitude,
            photo.longitude
        ) {

            Marker(
                state = rememberMarkerState(
                    position = LatLng(
                        photo.latitude,
                        photo.longitude
                    )
                ),

                title = "Foto",

                onClick = {

                    onPhotoClick(photo.id)

                    true
                }
            )
        }
    }

    for (cluster in result.clusters) {

        key(
            cluster.members.map { it.id },
            cluster.latitude,
            cluster.longitude
        ) {

            Marker(
                state = rememberMarkerState(
                    position = LatLng(
                        cluster.latitude,
                        cluster.longitude
                    )
                ),

                title = "${cluster.count} fotot",

                onClick = {

                    onClusterClick(cluster)

                    true
                }
            )
        }
    }
}