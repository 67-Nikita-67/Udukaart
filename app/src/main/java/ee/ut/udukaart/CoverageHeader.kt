package ee.ut.udukaart

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider

@Composable
fun CoverageHeader(
    city: String,
    percent: Double,
    modifier: Modifier = Modifier
) {

    AccessibleCoverage(
        city = city,
        percent = percent,
        modifier = modifier
    )
}

private class CoverageProvider :
    PreviewParameterProvider<Double> {

    override val values =
        sequenceOf(
            0.0,
            56.8,
            100.0
        )
}

@Preview(showBackground = true)
@Composable
private fun CoverageHeaderPreview(
    @PreviewParameter(
        CoverageProvider::class
    )
    percent: Double
) {

    UdukaartTheme {

        CoverageHeader(
            city = "Tartu",
            percent = percent
        )
    }
}

@Preview(
    showBackground = true,
    widthDp = 240,
    fontScale = 2f
)
@Composable
private fun CoverageHeaderLargeFontPreview() {

    UdukaartTheme {

        CoverageHeader(
            city = "Kuressaare linna vanalinn",
            percent = 12.3
        )
    }
}