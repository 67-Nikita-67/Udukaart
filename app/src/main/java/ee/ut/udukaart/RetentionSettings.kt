package ee.ut.udukaart

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RetentionSettings() {

    val context =
        LocalContext.current

    var lastSuccess by remember {

        mutableLongStateOf(
            RetentionState.lastSuccess(
                context
            )
        )
    }

    var deleted by remember {

        mutableIntStateOf(
            RetentionState.lastCount(
                context
            )
        )
    }

    LaunchedEffect(Unit) {

        while (true) {

            lastSuccess =
                RetentionState.lastSuccess(
                    context
                )

            deleted =
                RetentionState.lastCount(
                    context
                )

            delay(1000)
        }
    }

    val formatted =

        if (lastSuccess == 0L) {

            "Koristust pole veel tehtud"

        } else {

            SimpleDateFormat(
                "dd.MM.yyyy HH:mm:ss",
                Locale.getDefault()
            ).format(
                Date(lastSuccess)
            )
        }

    Column(

        modifier = Modifier.fillMaxWidth(),

        verticalArrangement =
            Arrangement.spacedBy(8.dp)
    ) {

        Text(

            text = "Andmete säilitamine",

            style =
                MaterialTheme.typography
                    .titleMedium
        )

        Text("GPS-punktide tähtaeg: 30 päeva")

        Text("Viimane koristus: $formatted")

        Text("Kustutatud punkte: $deleted")

        OutlinedButton(

            onClick = {

                runRetentionNow(context)
            }

        ) {

            Text("Käivita koristus")
        }
    }
}