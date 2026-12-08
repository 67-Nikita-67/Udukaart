package ee.ut.udukaart

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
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
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import androidx.navigation.navDeepLink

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

@Composable
fun UdukaartApp() {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val current = entry?.destination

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
                    selected = current?.hierarchy?.any {
                        it.hasRoute(SettingsRoute::class)
                    } == true,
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
                            Text(stringResource(R.string.choose_city))
                        }

                        MapRoute(
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                composable<CityPickerDestination> {
                    CityPickerRoute(
                        onCityClick = { city ->
                            navController.navigate(CityRoute(city)) {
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
                    val route = entry.toRoute<SharedMapRoute>()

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
                            Text(stringResource(R.string.back))
                        }

                        MapRoute(
                            modifier = Modifier.weight(1f),
                            city = route.cityName
                        )
                    }
                }
            }

            composable<StreetListRoute> {
                StreetList(
                    state = StreetListState.Ready(sampleStreets)
                )
            }

            navigation<AlbumGraph>(
                startDestination = AlbumHome
            ) {
                composable<AlbumHome> {
                    AlbumRoute(
                        onOpenPhoto = { id ->
                            navController.navigate(PhotoRoute(id))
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
                            Text(stringResource(R.string.back))
                        }

                        Text(
                            text = photo?.label.orEmpty(),
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }
                }
            }

            composable<SettingsRoute> {
                DiscoverySetupRoute(
                    catalogue = listOf(
                        "Tartu", "Tallinn", "Narva"
                    )
                )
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