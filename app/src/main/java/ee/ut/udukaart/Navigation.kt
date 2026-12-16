package ee.ut.udukaart

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import androidx.navigation.navigation
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable

@Serializable
data object MapGraph

@Serializable
data object AlbumGraph

@Serializable
data object MapHome

@Serializable
data object CityPickerDestination

@Serializable
data class CityRoute(val cityName: String)

@Serializable
data object StreetListRoute

@Serializable
data object AlbumHome

@Serializable
data class PhotoRoute(val photoId: Long)

@Serializable
data object SettingsRoute

@Serializable
data object PrivacyDestination

@Serializable
data object TrackingDiagnosticsDestination
@Serializable
data object StorageDestination
@Serializable
data object CityDownloadDestination
@Serializable
data object LifecycleDestination

@Serializable
data object SurvivalRoute

@Serializable
data object SearchRoute

@Serializable
data class SearchStreetRoute(val id: Long)

@Serializable
data object IntentsRoute

@Composable
fun UdukaartApp(receivedText: String? = null) {

    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val current = entry?.destination

    LaunchedEffect(receivedText) {
        if (
            BuildConfig.DIAGNOSTICS &&
            receivedText != null
        ) {
            navController.navigateToTab(IntentsRoute)
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {

                NavigationBarItem(
                    selected = current?.hierarchy?.any {
                        it.hasRoute(MapGraph::class)
                    } == true,
                    onClick = {
                        navController.navigateToTab(MapGraph)
                    },
                    icon = {
                        Icon(Icons.Default.Map, null)
                    },
                    label = {
                        Text(stringResource(R.string.tab_map))
                    }
                )

                NavigationBarItem(
                    selected = current?.hierarchy?.any {
                        it.hasRoute(StreetListRoute::class)
                    } == true,
                    onClick = {
                        navController.navigateToTab(StreetListRoute)
                    },
                    icon = {
                        Icon(Icons.AutoMirrored.Filled.List, null)
                    },
                    label = {
                        Text(stringResource(R.string.tab_streets))
                    }
                )

                NavigationBarItem(
                    selected = current?.hierarchy?.any {
                        it.hasRoute(AlbumGraph::class)
                    } == true,
                    onClick = {
                        navController.navigateToTab(AlbumGraph)
                    },
                    icon = {
                        Icon(Icons.Default.PhotoLibrary, null)
                    },
                    label = {
                        Text(stringResource(R.string.tab_album))
                    }
                )

                NavigationBarItem(
                    selected = current?.hasRoute(
                        SettingsRoute::class
                    ) == true ||
                            current?.hasRoute(
                                StorageDestination::class
                            ) == true,
                    onClick = {
                        navController.navigateToTab(SettingsRoute)
                    },
                    icon = {
                        Icon(Icons.Default.Settings, null)
                    },
                    label = {
                        Text(stringResource(R.string.tab_settings))
                    }
                )

                NavigationBarItem(
                    selected = current?.hasRoute(
                        SearchRoute::class
                    ) == true ||
                            current?.hasRoute(
                                SearchStreetRoute::class
                            ) == true,
                    onClick = {
                        navController.navigateToTab(SearchRoute)
                    },
                    icon = {
                        Icon(Icons.Default.Search, null)
                    },
                    label = {
                        Text(stringResource(R.string.tab_search))
                    }
                )

                if (BuildConfig.DIAGNOSTICS) {

                    NavigationBarItem(
                        selected = current?.hasRoute(
                            LifecycleDestination::class
                        ) == true,
                        onClick = {
                            navController.navigateToTab(
                                LifecycleDestination
                            )
                        },
                        icon = {
                            Icon(Icons.Default.Refresh, null)
                        },
                        label = {
                            Text(
                                stringResource(
                                    R.string.tab_lifecycle
                                )
                            )
                        }
                    )

                    NavigationBarItem(
                        selected = current?.hasRoute(
                            SurvivalRoute::class
                        ) == true,
                        onClick = {
                            navController.navigateToTab(
                                SurvivalRoute
                            )
                        },
                        icon = {
                            Icon(Icons.Default.Save, null)
                        },
                        label = {
                            Text(
                                stringResource(
                                    R.string.tab_survival
                                )
                            )
                        }
                    )

                    NavigationBarItem(
                        selected = current?.hasRoute(
                            IntentsRoute::class
                        ) == true,
                        onClick = {
                            navController.navigateToTab(
                                IntentsRoute
                            )
                        },
                        icon = {
                            Icon(Icons.Default.Share, null)
                        },
                        label = {
                            Text(
                                stringResource(
                                    R.string.tab_intents
                                )
                            )
                        }
                    )
                }
            }
        }
    ) { innerPadding ->

        NavHost(
            navController = navController,
            startDestination = MapGraph,
            modifier = Modifier.padding(innerPadding)
        ) {

            navigation<MapGraph>(
                startDestination = MapHome
            ) {

                composable<MapHome> {

                    Column(Modifier.fillMaxSize()) {

                        Button(
                            onClick = {
                                navController.navigate(
                                    CityPickerDestination
                                )
                            }
                        ) {
                            Text(
                                stringResource(
                                    R.string.choose_city
                                )
                            )
                        }

                        MapRoute(
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                composable<CityPickerDestination> {

                    CityPickerRoute(
                        onCityClick = { city ->

                            navController.navigate(
                                CityRoute(city)
                            ) {
                                popUpTo<CityPickerDestination> {
                                    inclusive = true
                                }
                            }
                        }
                    )
                }

                composable<SharedMapRoute>(
                    deepLinks = listOf(
                        navDeepLink<SharedMapRoute>(
                            basePath = "udukaart://shared"
                        )
                    )
                ) { entry ->

                    val route =
                        entry.toRoute<SharedMapRoute>()

                    SharedMapScreen(
                        city = route.city,
                        photoId = route.photoId,
                        onBack = {
                            if (!navController.popBackStack()) {
                                navController.navigate(MapGraph)
                            }
                        }
                    )
                }

                composable<CityRoute> { entry ->

                    val route = entry.toRoute<CityRoute>()

                    Column(Modifier.fillMaxSize()) {

                        TextButton(
                            onClick = {
                                navController.popBackStack()
                            }
                        ) {
                            Text(
                                stringResource(R.string.back)
                            )
                        }

                        MapRoute(
                            modifier = Modifier.weight(1f),
                            city = route.cityName
                        )
                    }
                }
            }

            composable<StreetListRoute> {
                DatabaseStreetsRoute()
            }

            navigation<AlbumGraph>(
                startDestination = AlbumHome
            ) {

                composable<AlbumHome> {

                    AlbumRoute(
                        onOpenPhoto = { id ->
                            navController.navigate(
                                PhotoRoute(id)
                            )
                        }
                    )
                }

                composable<PhotoRoute> { entry ->

                    val route = entry.toRoute<PhotoRoute>()

                    val photo = sampleState.photos.find {
                        it.id == route.photoId
                    }

                    Column {

                        TextButton(
                            onClick = {
                                navController.popBackStack()
                            }
                        ) {
                            Text(
                                stringResource(R.string.back)
                            )
                        }

                        Text(
                            text = photo?.label.orEmpty(),
                            style =
                                MaterialTheme.typography.headlineSmall
                        )
                    }
                }
            }

            composable<SettingsRoute> {

                Column(
                    Modifier.fillMaxSize()
                ) {
                    Button(
                        onClick = {
                            navController.navigate(
                                PrivacyDestination
                            )
                        }
                    ) {
                        Text("Privaatsus ja varundus")
                    }

                    Button(
                        onClick = {
                            navController.navigate(
                                StorageDestination
                            )
                        }
                    ) {
                        Text(
                            stringResource(R.string.storage_title)
                        )
                    }

                    Button(
                        onClick = {
                            navController.navigate(
                                CityDownloadDestination
                            )
                        }
                    ) {
                        Text(
                            stringResource(R.string.download_title)
                        )
                    }

                    Button(
                        onClick = {
                            navController.navigate(
                                TrackingDiagnosticsDestination
                            )
                        }
                    ) {
                        Text("Tracking diagnostics")
                    }

                    DiscoverySetupRoute(
                        catalogue = CITY_CATALOG.map {
                            it.name
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            composable<PrivacyDestination> {

                PrivacyScreen(
                    onBack = {

                        navController.popBackStack()
                    }
                )
            }
            composable<TrackingDiagnosticsDestination> {

                TrackingDiagnostics(
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }
            composable<StorageDestination> {

                StorageRoute(
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }
            composable<CityDownloadDestination> {

                CityDownloadRoute(
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable<SearchRoute> {

                SearchRouteContent(
                    onStreetClick = { id ->
                        navController.navigate(
                            SearchStreetRoute(id)
                        )
                    }
                )
            }

            composable<SearchStreetRoute> { entry ->

                val route =
                    entry.toRoute<SearchStreetRoute>()

                val street = sampleStreets.find {
                    it.id == route.id
                }

                Column(
                    Modifier.padding(
                        androidx.compose.ui.unit.Dp(16f)
                    )
                ) {

                    TextButton(
                        onClick = {
                            navController.popBackStack()
                        }
                    ) {
                        Text(
                            stringResource(R.string.back)
                        )
                    }

                    street?.let {

                        Text(
                            it.name,
                            style =
                                MaterialTheme.typography.headlineSmall
                        )

                        Text(it.city)

                        Text(
                            stringResource(
                                R.string.walked_of,
                                "%.0f m".format(it.walkedMeters),
                                "%.0f m".format(it.meters)
                            )
                        )
                    }
                }
            }

            if (BuildConfig.DIAGNOSTICS) {

                composable<LifecycleDestination> {
                    LifecycleRoute()
                }

                composable<SurvivalRoute> {
                    BrokenLifecycleScreen()
                }

                composable<IntentsRoute> {
                    IntentsScreen(receivedText)
                }
            }
        }
    }
}

fun NavController.navigateToTab(route: Any) {

    navigate(route) {

        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }

        launchSingleTop = true
        restoreState = true
    }
}