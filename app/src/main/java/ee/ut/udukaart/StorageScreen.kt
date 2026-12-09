package ee.ut.udukaart
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun StorageRoute(
    onBack: () -> Unit,
    model: StorageViewModel = viewModel(
        factory = StorageViewModel.Factory
    )
) {

    val prefs by model.preferences
        .collectAsStateWithLifecycle()
    val usage by model.usage
        .collectAsStateWithLifecycle()
    val total = usage.sumOf {
        it.bytes
    }
    var deleting by remember {
        mutableStateOf<CityStorageRow?>(null)
    }
    var input by rememberSaveable {
        mutableStateOf("")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(
                rememberScrollState()
            )
            .padding(16.dp),

        verticalArrangement =
            Arrangement.spacedBy(12.dp)
    ) {

        TextButton(onClick = onBack) {
            Text(
                stringResource(R.string.back)
            )
        }

        Text(
            text = stringResource(
                R.string.storage_title
            ),
            style =
                MaterialTheme.typography.headlineSmall
        )

        Text(
            stringResource(
                R.string.storage_ceiling,
                prefs.ceilingMb
            )
        )

        Button(
            onClick = model::increase
        ) {
            Text(
                stringResource(
                    R.string.storage_increase
                )
            )
        }

        OutlinedTextField(
            value = input,
            onValueChange = {
                input = it
            },
            label = {
                Text(
                    stringResource(
                        R.string.storage_new_limit
                    )
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            enabled =
                input.toIntOrNull()
                    ?.let { it >= 0 } == true,

            onClick = {
                input.toIntOrNull()
                    ?.let(model::setCeiling)
            }
        ) {
            Text(
                stringResource(R.string.save)
            )
        }

        Row {

            Text(
                text = stringResource(
                    R.string.storage_warn
                ),
                modifier = Modifier.weight(1f)
            )

            Switch(
                checked = prefs.warningEnabled,
                onCheckedChange = model::setWarning
            )
        }

        Text(
            stringResource(
                R.string.storage_total,
                total
            )
        )

        if (
            prefs.warningEnabled &&
            total > prefs.ceilingMb.toLong() *
            1000000L
        ) {

            Text(
                text = stringResource(
                    R.string.storage_over
                ),
                color =
                    MaterialTheme.colorScheme.error
            )
        }

        usage.forEach { city ->

            HorizontalDivider()

            Text(
                text = city.name,
                style =
                    MaterialTheme.typography.titleMedium
            )

            Text(
                stringResource(
                    R.string.storage_row,
                    city.segmentCount,
                    city.spanCount,
                    city.bytes
                )
            )

            OutlinedButton(
                enabled = usage.size > 1,
                onClick = {
                    deleting = city
                }
            ) {
                Text(
                    stringResource(
                        R.string.storage_delete
                    )
                )
            }
        }

        if (
            BuildConfig.DIAGNOSTICS &&
            usage.none { it.name == "Narva" }
        ) {
            Button(
                onClick = model::addDemoCity
            ) {
                Text(
                    stringResource(
                        R.string.storage_demo
                    )
                )
            }
        }
    }

    deleting?.let { city ->

        AlertDialog(
            onDismissRequest = {
                deleting = null
            },

            title = {
                Text(
                    stringResource(
                        R.string.storage_delete
                    )
                )
            },

            text = {
                Text(
                    stringResource(
                        R.string.storage_confirm,
                        city.name
                    )
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {
                        model.delete(city.id)
                        deleting = null
                    }
                ) {
                    Text(
                        stringResource(
                            R.string.storage_delete
                        )
                    )
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        deleting = null
                    }
                ) {
                    Text(
                        stringResource(
                            R.string.back
                        )
                    )
                }
            }
        )
    }
}