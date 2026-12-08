package ee.ut.udukaart

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

@Composable
fun CityPickerScreen(
    cities: List<String>,
    onCityClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = stringResource(R.string.choose_city),
            style = MaterialTheme.typography.headlineSmall
        )

        LazyColumn {
            items(cities, key = { it }) { city ->
                ListItem(
                    headlineContent = { Text(city) },
                    modifier = Modifier.clickable {
                        onCityClick(city)
                    }
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun CityPickerRoute(
    onCityClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    CityPickerScreen(
        cities = listOf("Tartu", "Tallinn", "Narva"),
        onCityClick = onCityClick,
        modifier = modifier
    )
}
@Preview(
    name = "Linnad",
    showBackground = true,
    widthDp = 360,
    heightDp = 400
)
@Composable
private fun CityPickerPreview() {
    UdukaartTheme {
        CityPickerScreen(
            cities = listOf("Tartu", "Tallinn", "Narva"),
            onCityClick = {}
        )
    }
}
@Preview(
    name = "Tühi",
    showBackground = true,
    widthDp = 360
)
@Composable
private fun CityPickerEmptyPreview() {
    UdukaartTheme {
        CityPickerScreen(
            cities = emptyList(),
            onCityClick = {}
        )
    }
}

class CityPickerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val currentCity =
            intent.getStringExtra(EXTRA_CITY)

        setContent {
            UdukaartTheme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                ) {
                    CityPickerScreen(
                        cities = listOf(
                            "Tartu",
                            "Tallinn",
                            "Pärnu",
                            "Narva"
                        ).let { cities ->
                            if (currentCity in cities) {
                                cities.sortedBy {
                                    it != currentCity
                                }
                            } else {
                                cities
                            }
                        },
                        onCityClick = { city ->
                            setResult(
                                RESULT_OK,
                                Intent().putExtra(
                                    EXTRA_CITY,
                                    city
                                )
                            )

                            finish()
                        }
                    )
                }
            }
        }
    }
    companion object {
        const val EXTRA_CITY = "city"
    }
}