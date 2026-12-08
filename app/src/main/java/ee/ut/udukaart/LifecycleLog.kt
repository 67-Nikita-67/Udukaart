package ee.ut.udukaart
import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

private const val TAG = "Elutsykkel"

@Composable
fun LifecycleEvents(
    onEvent: (Lifecycle.Event) -> Unit
) {
    val owner = LocalLifecycleOwner.current
    val currentCallback by rememberUpdatedState(onEvent)

    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (BuildConfig.DEBUG) {
                Log.d(TAG, event.name)
            }
            currentCallback(event)
        }

        owner.lifecycle.addObserver(observer)

        onDispose {
            owner.lifecycle.removeObserver(observer)
        }
    }
}

@Composable
fun LifecycleRoute(
    modifier: Modifier = Modifier
) {
    val events = rememberSaveable(
        saver = eventListSaver
    ) {
        mutableStateListOf<String>()
    }

    LifecycleEvents { event ->
        events.add(event.name)
    }

    LifecycleScreen(
        events = events,
        modifier = modifier
    )
}

@Composable
fun LifecycleScreen(
    events: List<String>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            stringResource(R.string.lifecycle_title),
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            stringResource(R.string.lifecycle_hint),
            style = MaterialTheme.typography.bodyMedium
        )

        LazyColumn {
            items(events) { name ->
                Text(name)
                HorizontalDivider()
            }
        }
    }
}

@Preview(
    name = "Elutsükkel",
    showBackground = true,
    heightDp = 400
)
@Composable
private fun LifecycleScreenPreview() {
    UdukaartTheme {
        LifecycleScreen(
            listOf(
                "ON_CREATE",
                "ON_START",
                "ON_RESUME",
                "ON_PAUSE",
                "ON_STOP"
            )
        )
    }
}