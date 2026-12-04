package ee.ut.udukaart

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable
fun CoverageHeader(
    city: String,
    percent: Double,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Text(
            text = city,
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            text = "Avastatud: " + "%.1f%%".format(Locale.ROOT, percent),
            style = MaterialTheme.typography.bodyLarge
        )

        LinearProgressIndicator(
            progress = {
                (percent / 100.0).toFloat().coerceIn(0f, 1f)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        )
    }
}
private class CoverageProvider : PreviewParameterProvider<Double> {
    override val values = sequenceOf(0.0, 56.8, 100.0)
}

@Preview(showBackground = true)
@Composable
private fun CoverageHeaderPreview(
    @PreviewParameter(CoverageProvider::class) percent: Double
) {
    UdukaartTheme {
        CoverageHeader(city = "Tartu", percent = percent)
    }
}
@Preview(showBackground = true, widthDp = 240)
@Composable
private fun CoverageHeaderLongNamePreview() {
    UdukaartTheme {
        CoverageHeader(
            city = "Kuressaare linna vanalinn",
            percent = 12.3
        )
    }
}