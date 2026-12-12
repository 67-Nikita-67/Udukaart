package ee.ut.udukaart
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface DownloadState {

    data object Idle : DownloadState

    data class Loading(
        val saved: Int,
        val total: Int
    ) : DownloadState

    data class Failed(
        @StringRes val message: Int
    ) : DownloadState

    data class Done(
        val added: Int
    ) : DownloadState
}

@StringRes
fun networkErrorMessage(
    result: NetworkResult<*>
): Int = when (result) {

    is NetworkResult.Success ->
        error("Success is not an error")

    NetworkResult.NoConnection ->
        R.string.download_no_connection

    NetworkResult.Timeout ->
        R.string.download_timeout

    is NetworkResult.ServerError ->
        when {
            result.code == 429 ->
                R.string.download_rate_limit

            result.code in 500..599 ->
                R.string.download_server_error

            else ->
                R.string.download_request_error
        }

    is NetworkResult.BadResponse ->
        R.string.download_bad_response
}

typealias DownloadAction =
        suspend (String, (Int, Int) -> Unit) ->
        NetworkResult<Int>

@OptIn(ExperimentalCoroutinesApi::class)
class CityDownloadViewModel(
    private val downloadAction: DownloadAction,
    private val observeStreets:
        (String) -> Flow<List<Street>>
) : ViewModel() {

    private val _city =
        MutableStateFlow("Narva")

    val city = _city.asStateFlow()

    private val _state =
        MutableStateFlow<DownloadState>(
            DownloadState.Idle
        )

    val state = _state.asStateFlow()

    private var downloadJob: Job? = null

    val streets =
        city.flatMapLatest { name ->
            observeStreets(name)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    fun selectCity(name: String) {
        if (downloadJob?.isActive == true) return

        _city.value = name
        _state.value = DownloadState.Idle
    }

    fun download() {

        if (downloadJob?.isActive == true) return

        val name = _city.value

        _state.value =
            DownloadState.Loading(0, 0)

        downloadJob = viewModelScope.launch {

            try {

                val result =
                    downloadAction(name) {
                            saved, total ->

                        _state.value =
                            DownloadState.Loading(
                                saved,
                                total
                            )
                    }

                _state.value = when (result) {

                    is NetworkResult.Success ->
                        DownloadState.Done(
                            result.data
                        )

                    NetworkResult.NoConnection ->
                        DownloadState.Failed(
                            networkErrorMessage(result)
                        )

                    NetworkResult.Timeout ->
                        DownloadState.Failed(
                            networkErrorMessage(result)
                        )

                    is NetworkResult.ServerError ->
                        DownloadState.Failed(
                            networkErrorMessage(result)
                        )

                    is NetworkResult.BadResponse ->
                        DownloadState.Failed(
                            networkErrorMessage(result)
                        )
                }

            } catch (e: CancellationException) {

                _state.value =
                    DownloadState.Idle

                throw e
            }
        }
    }

    fun cancel() {
        downloadJob?.cancel()
        _state.value = DownloadState.Idle
    }

    companion object {

        val Factory = viewModelFactory {

            initializer {

                val app =
                    this[APPLICATION_KEY]
                            as UdukaartApplication

                val repository =
                    app.container.cityRepository

                CityDownloadViewModel(
                    downloadAction = { city, progress ->
                        repository.download(
                            city,
                            onProgress = progress
                        )
                    },
                    observeStreets =
                        repository::streetsIn
                )
            }
        }
    }
}

@Composable
fun CityDownloadRoute(
    onBack: () -> Unit,
    model: CityDownloadViewModel =
        viewModel(
            factory =
                CityDownloadViewModel.Factory
        )
) {

    val city by model.city
        .collectAsStateWithLifecycle()

    val state by model.state
        .collectAsStateWithLifecycle()

    val streets by model.streets
        .collectAsStateWithLifecycle()

    CityDownloadScreen(
        city = city,
        state = state,
        streetCount = streets.count {
            it.id != UNNAMED_WAYS_ID
        },
        onCity = model::selectCity,
        onDownload = model::download,
        onCancel = model::cancel,
        onBack = onBack
    )
}

@Composable
fun CityDownloadScreen(
    city: String,
    state: DownloadState,
    streetCount: Int,
    onCity: (String) -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onBack: () -> Unit
) {

    var expanded by remember {
        mutableStateOf(false)
    }

    val loading =
        state is DownloadState.Loading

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
                R.string.download_title
            ),
            style =
                MaterialTheme.typography.headlineSmall
        )

        Text(
            stringResource(R.string.download_city)
        )

        Box {

            OutlinedButton(
                enabled = !loading,
                onClick = {
                    expanded = true
                }
            ) {
                Text(city)
            }

            DropdownMenu(
                expanded = expanded && !loading,
                onDismissRequest = {
                    expanded = false
                }
            ) {
                CITY_CATALOG.forEach { item ->

                    DropdownMenuItem(
                        text = {
                            Text(item.name)
                        },
                        onClick = {
                            onCity(item.name)
                            expanded = false
                        }
                    )
                }
            }
        }

        Text(
            stringResource(
                R.string.download_streets,
                streetCount
            )
        )

        when (state) {

            DownloadState.Idle -> {

                Text(
                    stringResource(
                        R.string.download_idle
                    )
                )

                Button(onClick = onDownload) {
                    Text(
                        stringResource(
                            R.string.download_start
                        )
                    )
                }
            }

            is DownloadState.Loading -> {

                if (state.total == 0) {

                    LinearProgressIndicator(
                        Modifier.fillMaxWidth()
                    )

                    Text(
                        stringResource(
                            R.string.download_preparing
                        )
                    )

                } else {

                    LinearProgressIndicator(
                        progress = {
                            state.saved.toFloat() /
                                    state.total
                        },
                        modifier =
                            Modifier.fillMaxWidth()
                    )

                    Text(
                        stringResource(
                            R.string.download_progress,
                            state.saved,
                            state.total
                        )
                    )
                }

                OutlinedButton(
                    onClick = onCancel
                ) {
                    Text(
                        stringResource(
                            R.string.download_cancel
                        )
                    )
                }
            }

            is DownloadState.Failed -> {

                Text(
                    text =
                        stringResource(state.message),
                    color =
                        MaterialTheme.colorScheme.error
                )

                Button(onClick = onDownload) {
                    Text(
                        stringResource(
                            R.string.download_retry
                        )
                    )
                }
            }

            is DownloadState.Done -> {

                Text(
                    stringResource(
                        R.string.download_done,
                        state.added
                    )
                )

                Button(onClick = onDownload) {
                    Text(
                        stringResource(
                            R.string.download_start
                        )
                    )
                }
            }
        }
    }
}