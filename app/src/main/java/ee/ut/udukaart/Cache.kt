package ee.ut.udukaart
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

const val CACHE_MAX_AGE_MS = 24 * 60 * 60 * 1000L

fun needsRefresh(
    updatedAtMillis: Long,
    nowMillis: Long = System.currentTimeMillis()
): Boolean {
    return updatedAtMillis == 0L ||
            nowMillis - updatedAtMillis >= CACHE_MAX_AGE_MS
}

sealed interface RefreshState {

    data object Idle : RefreshState

    data object Refreshing : RefreshState

    data object Done : RefreshState

    data class Failed(
        val message: Int
    ) : RefreshState
}

class CityCache(
    private val db: UdukaartDatabase,
    private val repository: CityRepository,
    private val scope: CoroutineScope
) {

    private val cityDao = db.cityDao()

    private val locks =
        ConcurrentHashMap<String, Mutex>()

    private fun lockFor(city: String): Mutex =
        locks.getOrPut(city) {
            Mutex()
        }

    private val _refreshStates =
        MutableStateFlow<Map<String, RefreshState>>(
            emptyMap()
        )

    val refreshStates =
        _refreshStates.asStateFlow()

    private fun setState(
        city: String,
        state: RefreshState
    ) {
        _refreshStates.update {
            it + (city to state)
        }
    }

    fun streets(city: String): Flow<List<Street>> =
        repository.streetsIn(city).onStart {
            scope.launch {
                refresh(city)
            }
        }

    fun observeCity(city: String): Flow<CityEntity?> =
        cityDao.observeCity(city)

    suspend fun refresh(
        city: String,
        force: Boolean = false
    ) {

        lockFor(city).withLock {

            val saved = cityDao.byName(city)

            if (
                !force &&
                saved != null &&
                !needsRefresh(saved.updatedAtMillis)
            ) {
                return@withLock
            }

            setState(
                city,
                RefreshState.Refreshing
            )

            try {

                when (
                    val result = repository.download(city)
                ) {

                    is NetworkResult.Success -> {

                        cityDao.updateRefreshTime(
                            city,
                            System.currentTimeMillis()
                        )

                        setState(
                            city,
                            RefreshState.Done
                        )
                    }

                    NetworkResult.NoConnection ->
                        setState(
                            city,
                            RefreshState.Failed(
                                R.string.download_no_connection
                            )
                        )

                    NetworkResult.Timeout ->
                        setState(
                            city,
                            RefreshState.Failed(
                                R.string.download_timeout
                            )
                        )

                    is NetworkResult.ServerError ->
                        setState(
                            city,
                            RefreshState.Failed(
                                networkErrorMessage(result)
                            )
                        )

                    is NetworkResult.BadResponse ->
                        setState(
                            city,
                            RefreshState.Failed(
                                R.string.download_bad_response
                            )
                        )
                }

            } catch (e: CancellationException) {

                setState(
                    city,
                    RefreshState.Idle
                )

                throw e
            }
        }
    }

    suspend fun refreshAll(
        force: Boolean = false
    ) = supervisorScope {

        cityDao.allCities().forEach { city ->

            launch {
                refresh(city.name, force)
            }
        }
    }
}