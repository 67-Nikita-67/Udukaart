package ee.ut.udukaart

import android.content.pm.PackageManager
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

@Composable
fun LinkedPlaceScreen(
    latitude: Double,
    longitude: Double,
    onBack: () -> Unit
) {

    val context = LocalContext.current

    val apiKey = remember {

        context.packageManager.getApplicationInfo(
            context.packageName,
            PackageManager.GET_META_DATA
        ).metaData?.getString(
            "com.google.android.geo.API_KEY"
        ).orEmpty()
    }

    val position = LatLng(
        latitude,
        longitude
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),

        verticalArrangement =
            Arrangement.spacedBy(12.dp)
    ) {

        OutlinedButton(
            onClick = onBack
        ) {
            Text("Tagasi")
        }

        Text(
            text = "Jagatud koht",
            style =
                MaterialTheme.typography.headlineSmall
        )

        Text("Laiuskraad: $latitude")

        Text("Pikkuskraad: $longitude")

        if (
            apiKey.isBlank() ||
            !apiKey.startsWith("AIza")
        ) {

            Text("Google Maps API key is missing")

        } else {

            val cameraState =
                rememberCameraPositionState {

                    this.position =
                        CameraPosition.fromLatLngZoom(
                            position,
                            16f
                        )
                }

            val markerState = remember(
                latitude,
                longitude
            ) {
                MarkerState(position = position)
            }

            GoogleMap(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),

                cameraPositionState = cameraState
            ) {

                Marker(
                    state = markerState,
                    title = "Jagatud koht"
                )
            }
        }
    }
}