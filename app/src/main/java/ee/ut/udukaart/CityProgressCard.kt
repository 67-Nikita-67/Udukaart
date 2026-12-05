package ee.ut.udukaart

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable
fun CityProgressCard(
    city: String,
    percent: Double,
    modifier: Modifier = Modifier
) {
    val progress by animateFloatAsState(
        targetValue = (percent / 100.0)
            .toFloat()
            .coerceIn(0f, 1f),
        label = "coverage"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = city,
                style = MaterialTheme.typography.headlineSmall
            )

            Text(
                text = "%.1f%%".format(Locale.ROOT, percent),
                style = MaterialTheme.typography.bodyLarge
            )

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Preview(
    name = "Hele",
    showBackground = true,
    widthDp = 360
)
@Composable
private fun CityProgressCardPreview() {
    UdukaartTheme(
        darkTheme = false,
        dynamicColor = false
    ) {
        CityProgressCard("Tartu", 56.8)
    }
}
@Preview(
    name = "Tume",
    showBackground = true,
    widthDp = 360
)
@Composable
private fun CityProgressCardDarkPreview() {
    UdukaartTheme(
        darkTheme = true,
        dynamicColor = false
    ) {
        CityProgressCard("Tartu", 56.8)
    }
}

@Preview(
    name = "Suur font",
    showBackground = true,
    widthDp = 360,
    fontScale = 1.5f
)
@Composable
private fun CityProgressCardLargeFontPreview() {
    UdukaartTheme(dynamicColor = false) {
        CityProgressCard("Tartu", 56.8)
    }
}
@Preview(
    name = "Äärmused",
    showBackground = true,
    widthDp = 360
)
@Composable
private fun CityProgressCardExtremePreview() {
    UdukaartTheme(dynamicColor = false) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CityProgressCard("Narva", 0.0)

            CityProgressCard("Tallinn", 100.0)

            CityProgressCard(
                "Kuressaare linna ajalooline vanalinn",
                35.5
            )
        }
    }
}