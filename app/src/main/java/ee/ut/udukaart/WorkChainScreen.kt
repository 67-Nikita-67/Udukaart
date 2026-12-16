package ee.ut.udukaart

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.work.WorkInfo
import androidx.work.WorkManager
import kotlinx.coroutines.flow.collect

@Composable
fun WorkChainScreen(
    onBack: () -> Unit
) {

    val context = LocalContext.current

    val manager = remember {

        WorkManager.getInstance(context)
    }

    var works by remember {

        mutableStateOf<List<WorkInfo>>(
            emptyList()
        )
    }

    LaunchedEffect(manager) {

        manager.getWorkInfosForUniqueWorkFlow(
            C14_CHAIN_NAME
        ).collect {

            works = it
        }
    }

    val running = works.firstOrNull {

        it.state == WorkInfo.State.RUNNING
    }

    val failed = works.firstOrNull {

        it.state == WorkInfo.State.FAILED
    }

    val cancelled = works.any {

        it.state == WorkInfo.State.CANCELLED
    }

    val finished =
        works.isNotEmpty() &&
                works.all {

                    it.state ==
                            WorkInfo.State.SUCCEEDED
                }

    val active = works.any {

        it.state == WorkInfo.State.RUNNING ||
                it.state == WorkInfo.State.ENQUEUED ||
                it.state == WorkInfo.State.BLOCKED
    }

    val completedCount = works.count {

        it.state == WorkInfo.State.SUCCEEDED
    }

    val percent = when {

        finished -> 100

        running != null ->

            running.progress.getInt(
                "percent",
                completedCount * 100 / 3
            )

        else -> completedCount * 100 / 3
    }.coerceIn(0, 100)

    val stepName = running?.progress
        ?.getString("stepName")
        ?: chainPlan()
            .getOrNull(completedCount)
            ?.title
        ?: "Valmis"

    Column(

        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),

        verticalArrangement =
            Arrangement.spacedBy(12.dp)
    ) {

        OutlinedButton(
            onClick = onBack
        ) {
            Text("Tagasi")
        }

        Text(
            text = "Taustatööde ahel",
            style =
                MaterialTheme.typography.headlineSmall
        )

        Text("1. Andmete kontrollimine")

        Text("2. Linna uuendamine")

        Text("3. Aruande koostamine")

        HorizontalDivider()

        Text("Samm: $stepName")

        Text("Edenemine: $percent%")

        LinearProgressIndicator(
            progress = {
                percent / 100f
            },

            modifier =
                Modifier.fillMaxWidth()
        )

        when {

            failed != null -> {

                Text(
                    text =
                        failed.outputData
                            .getString("error")
                            ?: "Töö ebaõnnestus",

                    color =
                        MaterialTheme.colorScheme.error
                )
            }

            cancelled -> {

                Text("Töö katkestatud")
            }

            finished -> {

                Text("Kõik tööd lõpetatud")

                works.mapNotNull {

                    it.outputData
                        .getString("report")

                }.forEach {

                    Text(it)
                }
            }

            active && running == null -> {

                Text(
                    "Ootab töö käivitamist " +
                            "või võrguühendust"
                )
            }

            running != null -> {

                Text("Töö käib")
            }

            else -> {

                Text("Töö ei ole käivitatud")
            }
        }

        Button(

            enabled = !active,

            onClick = {

                startWorkChain(context)
            }

        ) {

            Text("Käivita tööde ahel")
        }

        OutlinedButton(

            enabled = active,

            onClick = {

                cancelWorkChain(context)
            }

        ) {

            Text("Katkesta")
        }
    }
}