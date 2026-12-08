package ee.ut.udukaart
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.saveable.rememberSaveable
fun shareProgress(
    context: Context,
    city: String,
    percent: Double
) {
    val text = context.getString(
        R.string.intents_share_text,
        percent,
        city
    )

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }

    context.startActivity(
        Intent.createChooser(intent, null)
    )
}

fun openCityMap(
    context: Context,
    city: String
) {
    val intent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("geo:0,0?q=${Uri.encode(city)}")
    )

    try {
        context.startActivity(intent)
    } catch (e: android.content.ActivityNotFoundException) {
        Toast.makeText(
            context,
            R.string.map_app_missing,
            Toast.LENGTH_SHORT
        ).show()
    }
}

@Composable
fun IntentsScreen(receivedText: String?) {
    var selectedCity by rememberSaveable {
        mutableStateOf("Tartu")
    }

    val cityLauncher =
        rememberLauncherForActivityResult(PickCity()) { city ->
            if (city != null) {
                selectedCity = city
            }
        }
    val context = LocalContext.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            stringResource(R.string.intents_title),
            style = MaterialTheme.typography.headlineSmall
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stringResource(R.string.city_label))

            Button(
                onClick = {
                    cityLauncher.launch(selectedCity)
                }
            ) {
                Text(selectedCity)
            }
        }
        val cityState = sharedMapState(
            selectedCity,
            null
        )

        CityCard(
            city = selectedCity,
            percent = cityState.coveragePercent,
            walkedMeters = cityState.walkedMeters,
            totalMeters = cityState.totalMeters,
            onShare = {
                shareProgress(
                    context,
                    selectedCity,
                    cityState.coveragePercent
                )
            },
            onOpenMap = {
                openCityMap(context, selectedCity)
            }
        )

        HorizontalDivider()

        Text(
            stringResource(R.string.intents_received),
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            receivedText
                ?: stringResource(R.string.intents_no_text)
        )
    }
}