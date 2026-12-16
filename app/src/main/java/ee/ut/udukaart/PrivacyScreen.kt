package ee.ut.udukaart

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.room.withTransaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.Instant

suspend fun collectExportSpans(
    database: UdukaartDatabase
): List<ExportedSpan> =
    database.withTransaction {

        val segments = database.segmentDao()
            .observeAllSegments()
            .first()
            .associateBy { it.id }

        database.openedSpanDao()
            .observeAll()
            .first()
            .mapNotNull { span ->

                val segment = segments[span.segmentId]
                    ?: return@mapNotNull null

                if (segment.lengthMeters <= 0.0) {
                    return@mapNotNull null
                }

                val from = (
                        span.fromM / segment.lengthMeters
                        ).coerceIn(0.0, 1.0)

                val to = (
                        span.toM / segment.lengthMeters
                        ).coerceIn(0.0, 1.0)

                ExportedSpan(
                    wayId = segment.wayId,
                    seq = segment.seq,
                    fromM = span.fromM,
                    toM = span.toM,
                    openedAtMillis = span.openedAtMillis,

                    startLat = segment.startLat +
                            (segment.endLat -
                                    segment.startLat) * from,

                    startLon = segment.startLon +
                            (segment.endLon -
                                    segment.startLon) * from,

                    endLat = segment.startLat +
                            (segment.endLat -
                                    segment.startLat) * to,

                    endLon = segment.startLon +
                            (segment.endLon -
                                    segment.startLon) * to
                )
            }
    }

@Composable
fun PrivacyScreen(
    onBack: () -> Unit
) {

    val context = LocalContext.current

    val application =
        context.applicationContext
                as UdukaartApplication

    val database =
        application.container.database

    val scope = rememberCoroutineScope()

    var message by remember {
        mutableStateOf("")
    }

    var busy by remember {
        mutableStateOf(false)
    }

    var showPassword by remember {
        mutableStateOf(false)
    }

    var password by remember {
        mutableStateOf("")
    }

    var showDelete by remember {
        mutableStateOf(false)
    }

    fun exportTo(
        uri: Uri,
        secret: CharArray? = null
    ) {

        busy = true

        scope.launch {

            try {

                val summary = withContext(
                    Dispatchers.IO
                ) {

                    val spans =
                        collectExportSpans(database)

                    val output =
                        context.contentResolver
                            .openOutputStream(uri)
                            ?: error(
                                "Faili avamine ebaõnnestus"
                            )

                    output.use { stream ->

                        if (secret == null) {

                            writeGeoJson(
                                stream,
                                spans
                            )

                        } else {

                            val buffer =
                                ByteArrayOutputStream()

                            val result = writeGeoJson(
                                buffer,
                                spans
                            )

                            passwordExport(
                                ByteArrayInputStream(
                                    buffer.toByteArray()
                                ),
                                stream,
                                secret
                            )

                            result
                        }
                    }
                }

                val earliest =
                    summary.earliest?.let {
                        Instant.ofEpochMilli(it)
                            .toString()
                    } ?: "-"

                val latest =
                    summary.latest?.let {
                        Instant.ofEpochMilli(it)
                            .toString()
                    } ?: "-"

                message =
                    "Eksport õnnestus\n" +
                            "Lõiguosad: ${summary.count}\n" +
                            "Varaseim: $earliest\n" +
                            "Hiliseim: $latest"

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                message =
                    "Eksport ebaõnnestus: ${e.message}"

            } finally {

                secret?.fill('\u0000')

                password = ""
                busy = false
            }
        }
    }

    val geoJsonLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument(
                "application/geo+json"
            )
        ) { uri ->

            if (uri != null) {
                exportTo(uri)
            }
        }

    val encryptedLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument(
                "application/octet-stream"
            )
        ) { uri ->

            if (uri != null) {

                exportTo(
                    uri,
                    password.toCharArray()
                )

            } else {

                password = ""
            }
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

        OutlinedButton(
            onClick = onBack,
            enabled = !busy
        ) {
            Text("Tagasi")
        }

        Text(
            text = "Privaatsus ja varundus",
            style =
                MaterialTheme.typography.headlineSmall
        )

        Text(
            "GPS-koordinaadid salvestatakse " +
                    "krüpteeritud kujul."
        )

        HorizontalDivider()

        Button(
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
            onClick = {

                geoJsonLauncher.launch(
                    "udukaart.geojson"
                )
            }
        ) {
            Text("Ekspordi kate GeoJSON-ina")
        }

        Button(
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
            onClick = {

                password = ""
                showPassword = true
            }
        ) {
            Text("Krüpteeri eksport parooliga")
        }

        HorizontalDivider()

        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
            onClick = {

                stopTracking(context)

                message =
                    "Salvestamine peatatud"
            }
        ) {
            Text("Peata salvestamine")
        }

        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
            onClick = {
                showDelete = true
            }
        ) {
            Text("Kustuta ajalugu")
        }

        if (busy) {

            CircularProgressIndicator()
        }
        HorizontalDivider()

        RetentionSettings()
        if (message.isNotBlank()) {

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {

                Text(
                    text = message,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }

    if (showPassword) {

        AlertDialog(
            onDismissRequest = {

                showPassword = false
                password = ""
            },

            title = {
                Text("Ekspordi parool")
            },

            text = {

                OutlinedTextField(
                    value = password,

                    onValueChange = {
                        password = it
                    },

                    label = {
                        Text("Parool")
                    },

                    singleLine = true,

                    visualTransformation =
                        PasswordVisualTransformation(),

                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType =
                                KeyboardType.Password
                        )
                )
            },

            confirmButton = {

                TextButton(
                    enabled = password.isNotEmpty(),
                    onClick = {

                        showPassword = false

                        encryptedLauncher.launch(
                            "udukaart.udk"
                        )
                    }
                ) {
                    Text("Ekspordi")
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {

                        showPassword = false
                        password = ""
                    }
                ) {
                    Text("Loobu")
                }
            }
        )
    }

    if (showDelete) {

        AlertDialog(

            onDismissRequest = {
                showDelete = false
            },

            title = {
                Text("Kustuta ajalugu?")
            },

            text = {

                Text(
                    "GPS-punktid, avatud lõiguosad " +
                            "ja ajaloo arhiiv kustutatakse. " +
                            "Kaardid jäävad alles."
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {

                        showDelete = false

                        stopTracking(context)

                        busy = true

                        scope.launch {

                            try {

                                withContext(
                                    Dispatchers.IO
                                ) {
                                    database.withTransaction {

                                        database.pointDao()
                                            .deleteAll()

                                        database.openedSpanDao()
                                            .deleteAll()

                                        database.historyArchiveDao()
                                            .deleteAll()

                                        database.visitDao()
                                            .deleteAll()
                                    }
                                }

                                message =
                                    "Ajalugu kustutatud"

                            } catch (
                                e: CancellationException
                            ) {

                                throw e

                            } catch (e: Exception) {

                                message =
                                    "Kustutamine ebaõnnestus: " +
                                            e.message

                            } finally {

                                busy = false
                            }
                        }
                    }
                ) {
                    Text("Kustuta")
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        showDelete = false
                    }
                ) {
                    Text("Loobu")
                }
            }
        )
    }
}