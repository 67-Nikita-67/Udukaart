package ee.ut.udukaart

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun DiscoverySettings(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    minAccuracy: Float,
    onMinAccuracyChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    DiscoverySettingsContent(
        enabled,
        onEnabledChange,
        minAccuracy,
        onMinAccuracyChange,
        stringResource(R.string.discovery_enabled),
        stringResource(R.string.min_accuracy, minAccuracy),
        modifier
    )
}

@Composable
private fun DiscoverySettingsContent(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    minAccuracy: Float,
    onMinAccuracyChange: (Float) -> Unit,
    enabledLabel: String,
    accuracyLabel: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = enabledLabel,
                modifier = Modifier.weight(1f)
            )

            Switch(
                checked = enabled,
                onCheckedChange = onEnabledChange
            )
        }

        Text(accuracyLabel)

        Slider(
            value = minAccuracy,
            onValueChange = onMinAccuracyChange,
            valueRange = 5f..50f
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DiscoverySettingsPreview() {
    UdukaartTheme {
        DiscoverySettingsContent(
            true, {}, 15f, {},
            "Avastamine",
            "GPS-i täpsus: 15.0 m"
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DiscoverySettingsDisabledPreview() {
    UdukaartTheme {
        DiscoverySettingsContent(
            false, {}, 25f, {},
            "Avastamine",
            "GPS-i täpsus: 25.0 m"
        )
    }
}

@Preview(
    showBackground = true,
    widthDp = 360,
    fontScale = 2f
)
@Composable
private fun DiscoverySettingsLargeFontPreview() {
    UdukaartTheme {
        DiscoverySettingsContent(
            true, {}, 15f, {},
            "Avastamine",
            "GPS-i täpsus: 15.0 m"
        )
    }
}

