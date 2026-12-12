package ee.ut.udukaart
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun TrackingDiagnostics(
    onBack: () -> Unit
) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val preferences = remember {
        context.getSharedPreferences(
            "replay_thresholds",
            Context.MODE_PRIVATE
        )
    }

    var accuracy by remember {
        mutableStateOf(
            preferences.getFloat("accuracy", 30f).toString()
        )
    }

    var minMove by remember {
        mutableStateOf(
            preferences.getFloat("minMove", 10f).toString()
        )
    }

    var minSpeed by remember {
        mutableStateOf(
            preferences.getFloat("minSpeed", 0.3f).toString()
        )
    }

    var maxSpeed by remember {
        mutableStateOf(
            preferences.getFloat("maxSpeed", 3f).toString()
        )
    }

    var minSteps by remember {
        mutableStateOf(
            preferences.getInt("minSteps", 10).toString()
        )
    }

    var result by remember {
        mutableStateOf("")
    }

    fun thresholds(): ReplayThresholds? {

        val a = accuracy.toFloatOrNull() ?: return null
        val move = minMove.toDoubleOrNull() ?: return null
        val low = minSpeed.toDoubleOrNull() ?: return null
        val high = maxSpeed.toDoubleOrNull() ?: return null
        val steps = minSteps.toIntOrNull() ?: return null

        if (
            !a.isFinite() ||
            !move.isFinite() ||
            !low.isFinite() ||
            !high.isFinite() ||
            a !in 5f..100f ||
            move !in 1.0..100.0 ||
            low < 0 ||
            high <= low ||
            steps !in 1..100
        ) {
            return null
        }

        return ReplayThresholds(
            maxAccuracy = a,
            minMove = move,
            minSpeed = low,
            maxSpeed = high,
            minSteps = steps
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),

        verticalArrangement =
            Arrangement.spacedBy(12.dp)
    ) {

        TextButton(onClick = onBack) {
            Text("Back")
        }

        Text(
            text = "Tracking diagnostics",
            style = MaterialTheme.typography.headlineSmall
        )

        OutlinedTextField(
            value = accuracy,
            onValueChange = { accuracy = it },
            label = { Text("GPS accuracy (m)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = minMove,
            onValueChange = { minMove = it },
            label = { Text("Minimum movement (m)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = minSpeed,
            onValueChange = { minSpeed = it },
            label = { Text("Minimum speed (m/s)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = maxSpeed,
            onValueChange = { maxSpeed = it },
            label = { Text("Maximum speed (m/s)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = minSteps,
            onValueChange = { minSteps = it },
            label = { Text("Minimum steps") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Button(
            modifier = Modifier.fillMaxWidth(),

            onClick = {

                val settings = thresholds()

                if (settings == null) {

                    result = "Invalid thresholds"

                } else {

                    preferences.edit()
                        .putFloat(
                            "accuracy",
                            settings.maxAccuracy
                        )
                        .putFloat(
                            "minMove",
                            settings.minMove.toFloat()
                        )
                        .putFloat(
                            "minSpeed",
                            settings.minSpeed.toFloat()
                        )
                        .putFloat(
                            "maxSpeed",
                            settings.maxSpeed.toFloat()
                        )
                        .putInt(
                            "minSteps",
                            settings.minSteps
                        )
                        .apply()

                    result = "Settings saved"
                }
            }
        ) {
            Text("Save thresholds")
        }

        Button(
            modifier = Modifier.fillMaxWidth(),

            onClick = {

                val settings = thresholds()

                if (settings == null) {

                    result = "Invalid thresholds"

                } else {

                    scope.launch {

                        result = withContext(Dispatchers.IO) {

                            try {

                                val recorder = ReplayRecorder(
                                    File(
                                        context.filesDir,
                                        "tracking_replay.csv"
                                    )
                                )

                                val entries = recorder.read()

                                if (entries.isEmpty()) {

                                    "No recorded points"

                                } else {

                                    val updated =
                                        replay(entries, settings)

                                    val oldAccepted =
                                        entries.count {
                                            it.accepted
                                        }

                                    val newAccepted =
                                        updated.count {
                                            it.accepted
                                        }

                                    val oldFiltered =
                                        pairwiseFilter(
                                            entries.map { it.point }
                                        ).size

                                    val windowFiltered =
                                        windowFilter(
                                            entries.map { it.point }
                                        ).size

                                    """
                                    Recorded points: ${entries.size}
                                    Originally accepted: $oldAccepted
                                    Replay accepted: $newAccepted
                                    Replay rejected: ${entries.size - newAccepted}

                                    Pairwise filter: $oldFiltered
                                    Window filter: $windowFiltered
                                    """.trimIndent()
                                }

                            } catch (e: Exception) {

                                "Replay failed: ${e.message}"
                            }
                        }
                    }
                }
            }
        ) {
            Text("Replay recorded route")
        }

        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),

            onClick = {

                val settings = thresholds()

                if (settings == null) {

                    result = "Invalid thresholds"

                } else {

                    val point = TrackPoint(
                        latitude = 59.4,
                        longitude = 24.7,
                        accuracyMeters = 35f,
                        timeMillis = 1000L,
                        speedMs = 1.4f
                    )

                    val entries = listOf(
                        evaluatePoint(
                            null,
                            point,
                            true,
                            0,
                            ReplayThresholds()
                        )
                    )

                    val updated = replay(
                        entries,
                        settings
                    )

                    result = """
                        Synthetic experiment
                        GPS accuracy: 35 m
                        Old limit: 30 m
                        New limit: ${settings.maxAccuracy} m

                        Old accepted: ${entries.count { it.accepted }}
                        New accepted: ${updated.count { it.accepted }}

                        Reason: ${updated.first().reason}
                    """.trimIndent()
                }
            }
        ) {
            Text("Run synthetic experiment")
        }

        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),

            onClick = {

                accuracy = "30"
                minMove = "10"
                minSpeed = "0.3"
                maxSpeed = "3"
                minSteps = "10"

                result = "Default values restored. Press Save."
            }
        ) {
            Text("Restore defaults")
        }

        HorizontalDivider()

        Text(result)
    }
}