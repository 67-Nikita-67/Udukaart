package ee.ut.udukaart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.util.Locale

fun isValidCity(city: String): Boolean = city.trim().length >= 2

@Composable
fun SettingsForm(
    city: String,
    onCityChange: (String) -> Unit,
    minAccuracy: Float,
    onMinAccuracyChange: (Float) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    cityError: String? = null,
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = city,
            onValueChange = onCityChange,
            label = { Text(stringResource(R.string.city_label)) },
            isError = cityError != null,
            singleLine = true,
            supportingText = { cityError?.let { Text(it) } },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) },
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        Text(
            text = stringResource(R.string.accuracy_label) +
                    " %.0f m".format(Locale.ROOT, minAccuracy),
            style = MaterialTheme.typography.bodyMedium,
        )

        Slider(
            value = minAccuracy,
            onValueChange = onMinAccuracyChange,
            valueRange = 5f..50f,
            modifier = Modifier.fillMaxWidth(),
        )

        Button(
            onClick = onSave,
            enabled = city.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.save))
        }
    }
}

@Preview(name = "Korras", showBackground = true, widthDp = 360)
@Composable
private fun SettingsFormPreview() {
    UdukaartTheme {
        SettingsForm("Tartu", {}, 30f, {}, {})
    }
}

@Preview(name = "Vigane väli", showBackground = true, widthDp = 360)
@Composable
private fun SettingsFormErrorPreview() {
    UdukaartTheme {
        SettingsForm(
            "T", {}, 15f, {}, {},
            cityError = stringResource(R.string.city_error),
        )
    }
}

@Preview(
    name = "Suur font",
    showBackground = true,
    widthDp = 360,
    fontScale = 1.5f
)
@Composable
private fun SettingsFormLargeFontPreview() {
    UdukaartTheme {
        SettingsForm("Tartu", {}, 50f, {}, {})
    }
}