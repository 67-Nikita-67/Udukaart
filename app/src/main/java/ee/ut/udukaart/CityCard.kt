package ee.ut.udukaart
import android.content.res.Configuration
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun CityCard(
    city: String,
    percent: Double,
    walkedMeters: Double,
    totalMeters: Double,
    onShare: () -> Unit,
    onOpenMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val padding =
        dimensionResource(R.dimen.city_card_padding)

    val spacing =
        dimensionResource(R.dimen.city_card_spacing)

    val horizontal =
        integerResource(R.integer.city_card_layout) == 1

    val fog = colorResource(R.color.city_fog)

    val textColor =
        if (fog.luminance() > 0.5f)
            Color.Black
        else
            Color.White

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = fog,
            contentColor = textColor
        )
    ) {
        if (horizontal) {
            Row(
                modifier = Modifier.padding(padding),
                horizontalArrangement =
                    Arrangement.spacedBy(spacing)
            ) {
                CityCardData(
                    city,
                    percent,
                    walkedMeters,
                    totalMeters,
                    Modifier.weight(1f)
                )

                CityCardActions(
                    onShare,
                    onOpenMap,
                    Modifier.weight(1f)
                )
            }
        } else {
            Column(
                modifier = Modifier.padding(padding),
                verticalArrangement =
                    Arrangement.spacedBy(spacing)
            ) {
                CityCardData(
                    city,
                    percent,
                    walkedMeters,
                    totalMeters
                )

                CityCardActions(
                    onShare,
                    onOpenMap
                )
            }
        }
    }
}

@Composable
private fun CityCardData(
    city: String,
    percent: Double,
    walkedMeters: Double,
    totalMeters: Double,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(
            dimensionResource(R.dimen.city_card_spacing)
        )
    ) {
        Text(
            city,
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            stringResource(R.string.discovered, percent),
            style = MaterialTheme.typography.bodyLarge
        )

        Text(
            stringResource(
                R.string.walked_of,
                "%.0f m".format(walkedMeters),
                "%.0f m".format(totalMeters)
            )
        )
    }
}

@Composable
private fun CityCardActions(
    onShare: () -> Unit,
    onOpenMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(
            dimensionResource(R.dimen.city_card_spacing)
        )
    ) {
        Button(
            onClick = onShare,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.intents_share))
        }

        OutlinedButton(
            onClick = onOpenMap,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                stringResource(R.string.intents_map),
                color = LocalContentColor.current
            )
        }
    }
}

@Composable
private fun CityCardSample() {
    CityCard(
        city = "Tartu",
        percent = 56.8,
        walkedMeters = 960.0,
        totalMeters = 1690.0,
        onShare = {},
        onOpenMap = {}
    )
}

@Preview(
    name = "Hele",
    showBackground = true,
    widthDp = 360
)
@Composable
private fun CityCardLight07Preview() {
    UdukaartTheme(dynamicColor = false) {
        CityCardSample()
    }
}

@Preview(
    name = "Tume",
    showBackground = true,
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun CityCardDark07Preview() {
    UdukaartTheme(
        darkTheme = true,
        dynamicColor = false
    ) {
        CityCardSample()
    }
}

@Preview(
    name = "Rõhtpaigutus",
    showBackground = true,
    device = "spec:width=800dp,height=360dp,orientation=landscape"
)
@Composable
private fun CityCardLandscapePreview() {
    UdukaartTheme(dynamicColor = false) {
        CityCardSample()
    }
}

@Preview(
    name = "600 dp",
    showBackground = true,
    device = "spec:width=600dp,height=960dp"
)
@Composable
private fun CityCardTabletPreview() {
    UdukaartTheme(dynamicColor = false) {
        CityCardSample()
    }
}

@Preview(
    name = "Suur font",
    showBackground = true,
    widthDp = 360,
    fontScale = 1.5f
)
@Composable
private fun CityCardLargeFontPreview() {
    UdukaartTheme(dynamicColor = false) {
        CityCardSample()
    }
}