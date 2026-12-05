package ee.ut.udukaart

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun DiscoverySetupForm(
    city: String,
    onCityChange: (String) -> Unit,
    accuracy: String,
    onAccuracyChange: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    cityError: String? = null,
    accuracyError: String? = null
) {
    DiscoverySetupContent(
        city = city,
        onCityChange = onCityChange,
        accuracy = accuracy,
        onAccuracyChange = onAccuracyChange,
        onSave = onSave,
        modifier = modifier,
        cityError = cityError,
        accuracyError = accuracyError,
        cityLabel = stringResource(R.string.city_label),
        accuracyLabel = stringResource(R.string.setup_accuracy),
        saveLabel = stringResource(R.string.save)
    )
}

@Composable
private fun DiscoverySetupContent(
    city: String,
    onCityChange: (String) -> Unit,
    accuracy: String,
    onAccuracyChange: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    cityError: String? = null,
    accuracyError: String? = null,
    cityLabel: String,
    accuracyLabel: String,
    saveLabel: String
) {
    val accuracyFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = city,
            onValueChange = onCityChange,
            label = { Text(cityLabel) },
            isError = cityError != null,
            supportingText = {
                cityError?.let { Text(it) }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { accuracyFocus.requestFocus() }
            ),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = accuracy,
            onValueChange = onAccuracyChange,
            label = { Text(accuracyLabel) },
            isError = accuracyError != null,
            supportingText = {
                accuracyError?.let { Text(it) }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { focusManager.clearFocus() }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(accuracyFocus)
        )

        Button(
            onClick = onSave,
            enabled = city.isNotBlank() &&
                    accuracy.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(saveLabel)
        }
    }
}

@Composable
fun DiscoverySetupRoute(
    catalogue: List<String>,
    modifier: Modifier = Modifier
) {
    var city by rememberSaveable { mutableStateOf("") }
    var accuracy by rememberSaveable { mutableStateOf("") }
    var cityInvalid by rememberSaveable { mutableStateOf(false) }
    var accuracyInvalid by rememberSaveable { mutableStateOf(false) }
    var saved by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) {
        DiscoverySetupForm(
            city = city,
            onCityChange = {
                city = it
                saved = false
            },
            accuracy = accuracy,
            onAccuracyChange = {
                accuracy = it
                saved = false
            },
            cityError = if (cityInvalid)
                stringResource(R.string.setup_city_error)
            else null,
            accuracyError = if (accuracyInvalid)
                stringResource(R.string.setup_accuracy_error)
            else null,
            onSave = {
                cityInvalid = catalogue.none {
                    it.equals(city.trim(), ignoreCase = true)
                }

                val number = accuracy.trim().toIntOrNull()

                accuracyInvalid = number == null ||
                        number !in 5..50

                saved = !cityInvalid && !accuracyInvalid
            }
        )

        if (saved) {
            Text(
                text = stringResource(R.string.saved),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(
    name = "Tühi",
    showBackground = true,
    widthDp = 360
)
@Composable
private fun DiscoverySetupEmptyPreview() {
    UdukaartTheme(dynamicColor = false) {
        DiscoverySetupContent(
            city = "",
            onCityChange = {},
            accuracy = "",
            onAccuracyChange = {},
            onSave = {},
            cityLabel = "Linn",
            accuracyLabel = "GPS-i täpsus (m)",
            saveLabel = "Salvesta"
        )
    }
}

@Preview(
    name = "Vigane",
    showBackground = true,
    widthDp = 360
)
@Composable
private fun DiscoverySetupErrorPreview() {
    UdukaartTheme(dynamicColor = false) {
        DiscoverySetupContent(
            city = "Test",
            onCityChange = {},
            accuracy = "80",
            onAccuracyChange = {},
            onSave = {},
            cityError = "Vali linn kataloogist",
            accuracyError = "Sisesta arv vahemikus 5–50",
            cityLabel = "Linn",
            accuracyLabel = "GPS-i täpsus (m)",
            saveLabel = "Salvesta"
        )
    }
}
@Preview(
    name = "Korras",
    showBackground = true,
    widthDp = 360
)
@Composable
private fun DiscoverySetupValidPreview() {
    UdukaartTheme(dynamicColor = false) {
        DiscoverySetupContent(
            city = "Tartu",
            onCityChange = {},
            accuracy = "30",
            onAccuracyChange = {},
            onSave = {},
            cityLabel = "Linn",
            accuracyLabel = "GPS-i täpsus (m)",
            saveLabel = "Salvesta"
        )
    }
}