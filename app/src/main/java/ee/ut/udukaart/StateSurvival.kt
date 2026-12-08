package ee.ut.udukaart
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

val eventListSaver: Saver<MutableList<String>, List<String>> =
    Saver(
        save = { it.toList() },
        restore = { restored ->
            mutableStateListOf<String>().apply {
                addAll(restored)
            }
        }
    )

@Composable
fun StateSurvivalScreen(
    modifier: Modifier = Modifier
) {
    var volatileCount by remember {
        mutableIntStateOf(0)
    }

    var savedCount by rememberSaveable {
        mutableIntStateOf(0)
    }

    var note by rememberSaveable {
        mutableStateOf("")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            stringResource(R.string.survival_title),
            style = MaterialTheme.typography.headlineSmall
        )

        CounterCard(
            title = stringResource(R.string.survival_volatile),
            value = volatileCount,
            onClick = { volatileCount++ }
        )

        CounterCard(
            title = stringResource(R.string.survival_saved),
            value = savedCount,
            onClick = { savedCount++ }
        )

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = {
                Text(stringResource(R.string.survival_note))
            },
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            stringResource(R.string.survival_hint),
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun CounterCard(
    title: String,
    value: Int,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                "$value",
                style = MaterialTheme.typography.displaySmall
            )

            Button(onClick = onClick) {
                Text(stringResource(R.string.survival_add))
            }
        }
    }
}

@Preview(
    name = "Oleku ellujäämine",
    showBackground = true,
    heightDp = 560
)
@Composable
private fun StateSurvivalPreview() {
    UdukaartTheme {
        StateSurvivalScreen()
    }
}

@Preview(
    name = "Suur font",
    showBackground = true,
    heightDp = 560,
    fontScale = 1.5f
)
@Composable
private fun StateSurvivalLargeFontPreview() {
    UdukaartTheme {
        StateSurvivalScreen()
    }
}