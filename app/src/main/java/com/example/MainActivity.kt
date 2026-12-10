package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SettingsEthernet
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.authStateFlow
import com.example.data.model.MovieItem
import com.example.data.model.WatchProgress
import com.example.data.model.WatchlistItem
import com.example.di.AppContainer
import com.example.ui.navigation.DetailRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.LibraryRoute
import com.example.ui.navigation.PlayerRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.screens.AuthenticatedLibraryScreen
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibrarySignInGate
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CineBoxTheme
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSlate
import com.example.ui.theme.MistGray
import com.example.ui.theme.PearlWhite
import com.example.ui.viewmodel.DetailViewModel
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.PlayerViewModel
import com.example.ui.viewmodel.SearchViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val appContainer by lazy { AppContainer(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            CineBoxTheme {
                CineBoxApp(container = appContainer)
            }
        }
    }
}

private data class NavTab(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
    val matches: (NavDestination?) -> Boolean,
)

@Composable
private fun CineBoxApp(container: AppContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope,
        )
    }

    val uid = currentUser?.uid
    if (uid != null) {
        key(uid) {
            val libraryViewModel: LibraryViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        LibraryViewModel(
                            repository = container.userLibraryRepository,
                            currentUserId = uid,
                        )
                    }
                },
            )
            val watchlistState by libraryViewModel.watchlistState.collectAsStateWithLifecycle()
            val historyState by libraryViewModel.historyState.collectAsStateWithLifecycle()
            val actionMessage by libraryViewModel.actionMessage.collectAsStateWithLifecycle()

            val watchlistItems = (watchlistState as? UiState.Success)?.data.orEmpty()
            val historyItems = (historyState as? UiState.Success)?.data.orEmpty()

            CineBoxMainShell(
                container = container,
                currentUserUid = uid,
                userDisplayName = currentUser?.displayName.orEmpty(),
                currentUser = currentUser,
                watchlistItems = watchlistItems,
                historyItems = historyItems,
                libraryViewModel = libraryViewModel,
                actionMessage = actionMessage,
                onClearActionMessage = libraryViewModel::clearActionMessage,
                onToggleWatchlist = libraryViewModel::toggleWatchlist,
            )
        }
    } else {
        CineBoxMainShell(
            container = container,
            currentUserUid = null,
            userDisplayName = "",
            currentUser = null,
            watchlistItems = emptyList(),
            historyItems = emptyList(),
            libraryViewModel = null,
            actionMessage = null,
            onClearActionMessage = {},
            onToggleWatchlist = null,
        )
    }
}

@Composable
private fun CineBoxMainShell(
    container: AppContainer,
    currentUserUid: String?,
    userDisplayName: String,
    currentUser: com.google.firebase.auth.FirebaseUser?,
    watchlistItems: List<WatchlistItem>,
    historyItems: List<WatchProgress>,
    libraryViewModel: LibraryViewModel?,
    actionMessage: String?,
    onClearActionMessage: () -> Unit,
    onToggleWatchlist: ((MovieItem) -> Unit)?,
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(actionMessage) {
        if (!actionMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(actionMessage)
            onClearActionMessage()
        }
    }

    val watchlistIds = remember(watchlistItems) {
        watchlistItems.map { it.subjectId }.toSet()
    }

    val homeViewModel: HomeViewModel = viewModel(
        factory = viewModelFactory {
            initializer { HomeViewModel(container.movieBoxApi) }
        }
    )
    val searchViewModel: SearchViewModel = viewModel(
        factory = viewModelFactory {
            initializer { SearchViewModel(container.movieBoxApi) }
        }
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = viewModelFactory {
            initializer { SettingsViewModel(container.settingsStore, container.movieBoxApi) }
        }
    )

    val tabs = remember {
        listOf(
            NavTab(
                route = HomeRoute,
                label = "Beranda",
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                tag = "nav_home",
                matches = { it?.hasRoute<HomeRoute>() == true },
            ),
            NavTab(
                route = SearchRoute,
                label = "Cari",
                selectedIcon = Icons.Rounded.Search,
                unselectedIcon = Icons.Outlined.Search,
                tag = "nav_search",
                matches = { it?.hasRoute<SearchRoute>() == true },
            ),
            NavTab(
                route = LibraryRoute,
                label = "Koleksi",
                selectedIcon = Icons.Rounded.Bookmarks,
                unselectedIcon = Icons.Outlined.Bookmarks,
                tag = "nav_library",
                matches = { it?.hasRoute<LibraryRoute>() == true },
            ),
            NavTab(
                route = SettingsRoute,
                label = "Koneksi",
                selectedIcon = Icons.Rounded.SettingsEthernet,
                unselectedIcon = Icons.Outlined.SettingsEthernet,
                tag = "nav_settings",
                matches = { it?.hasRoute<SettingsRoute>() == true },
            ),
        )
    }

    val isPlayerRoute = currentDestination?.hasRoute<PlayerRoute>() == true
    val isDetailRoute = currentDestination?.hasRoute<DetailRoute>() == true
    val showTopLevelChrome = !isPlayerRoute && !isDetailRoute

    val navigateToDetail: (MovieItem) -> Unit = { item ->
        navController.navigate(
            DetailRoute(
                subjectId = item.subjectId,
                detailPath = item.detailPath,
                title = item.title,
                posterUrl = item.posterUrl,
                backdropUrl = item.backdropUrl,
                subjectType = item.subjectType,
                releaseYear = item.releaseYear,
                rating = item.rating,
            )
        )
    }

    val navigateToPlayer: (MovieItem, Int, Int, String, Long) -> Unit = { item, se, ep, epTitle, startPos ->
        navController.navigate(
            PlayerRoute(
                subjectId = item.subjectId,
                detailPath = item.detailPath,
                title = item.title,
                posterUrl = item.posterUrl,
                backdropUrl = item.backdropUrl,
                subjectType = item.subjectType,
                seasonNumber = if (item.isSeries && se <= 0) 1 else se,
                episodeNumber = if (item.isSeries && ep <= 0) 1 else ep,
                episodeTitle = epTitle,
                startPositionMs = startPos,
            )
        )
    }

    val navigateToProgressPlayer: (WatchProgress) -> Unit = { prog ->
        navController.navigate(
            PlayerRoute(
                subjectId = prog.subjectId,
                detailPath = prog.detailPath,
                title = prog.title,
                posterUrl = prog.posterUrl,
                backdropUrl = prog.backdropUrl,
                subjectType = prog.subjectType.toInt(),
                seasonNumber = prog.seasonNumber.toInt(),
                episodeNumber = prog.episodeNumber.toInt(),
                episodeTitle = prog.episodeTitle,
                startPositionMs = prog.positionMs,
            )
        )
    }

    val handleWatchlistToggle: (MovieItem) -> Unit = { item ->
        if (onToggleWatchlist != null) {
            onToggleWatchlist(item)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Masuk dengan Google di tab Koleksi untuk menyimpan Daftar Saya.")
            }
            navController.navigate(LibraryRoute) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val navigateToTab: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaObsidian),
    ) {
        val useNavRail = maxWidth >= 840.dp

        Scaffold(
            containerColor = CinemaObsidian,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showTopLevelChrome && !useNavRail) {
                    NavigationBar(
                        containerColor = CinemaSlate.copy(alpha = 0.96f),
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        tabs.forEach { tab ->
                            val selected = tab.matches(currentDestination)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CinemaCrimson,
                                    selectedTextColor = PearlWhite,
                                    indicatorColor = CinemaCrimson.copy(alpha = 0.16f),
                                    unselectedIconColor = MistGray,
                                    unselectedTextColor = MistGray,
                                ),
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showTopLevelChrome && useNavRail) {
                    NavigationRail(
                        containerColor = CinemaSlate,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding(),
                    ) {
                        tabs.forEach { tab ->
                            val selected = tab.matches(currentDestination)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CinemaCrimson,
                                    selectedTextColor = PearlWhite,
                                    indicatorColor = CinemaCrimson.copy(alpha = 0.16f),
                                    unselectedIconColor = MistGray,
                                    unselectedTextColor = MistGray,
                                ),
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                    ) {
                        composable<HomeRoute> {
                            HomeScreen(
                                viewModel = homeViewModel,
                                watchlistIds = watchlistIds,
                                continueWatching = historyItems,
                                onMovieClick = navigateToDetail,
                                onPlayClick = { item ->
                                    if (item.isSeries) {
                                        navigateToDetail(item)
                                    } else {
                                        val saved = historyItems.firstOrNull { it.subjectId == item.subjectId }
                                        navigateToPlayer(item, 0, 0, "", saved?.positionMs ?: 0L)
                                    }
                                },
                                onContinueClick = navigateToProgressPlayer,
                                onToggleWatchlist = handleWatchlistToggle,
                                onOpenSettings = { navigateToTab(SettingsRoute) },
                            )
                        }

                        composable<SearchRoute> {
                            SearchScreen(
                                viewModel = searchViewModel,
                                onMovieClick = navigateToDetail,
                                onOpenSettings = { navigateToTab(SettingsRoute) },
                            )
                        }

                        composable<LibraryRoute> {
                            if (currentUserUid != null && libraryViewModel != null) {
                                AuthenticatedLibraryScreen(
                                    viewModel = libraryViewModel,
                                    userDisplayName = userDisplayName,
                                    onMovieClick = navigateToDetail,
                                    onResumeClick = navigateToProgressPlayer,
                                )
                            } else {
                                LibrarySignInGate(
                                    onAuthSuccess = {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Berhasil masuk. Koleksi siap disinkronkan.")
                                        }
                                    },
                                )
                            }
                        }

                        composable<SettingsRoute> {
                            SettingsScreen(
                                viewModel = settingsViewModel,
                                currentUser = currentUser,
                                onAuthChanged = {},
                            )
                        }

                        composable<DetailRoute> { backStackEntry ->
                            val route = backStackEntry.toRoute<DetailRoute>()
                            val initialItem = remember(route.subjectId) {
                                MovieItem(
                                    subjectId = route.subjectId,
                                    title = route.title,
                                    posterUrl = route.posterUrl,
                                    backdropUrl = route.backdropUrl,
                                    subjectType = route.subjectType,
                                    releaseYear = route.releaseYear,
                                    rating = route.rating,
                                    detailPath = route.detailPath,
                                )
                            }
                            val detailViewModel: DetailViewModel = viewModel(
                                key = "detail_${route.subjectId}",
                                factory = viewModelFactory {
                                    initializer {
                                        DetailViewModel(
                                            apiClient = container.movieBoxApi,
                                            subjectId = route.subjectId,
                                            detailPath = route.detailPath,
                                            initialItem = initialItem,
                                        )
                                    }
                                },
                            )
                            val savedProgress = historyItems.firstOrNull { it.subjectId == route.subjectId }
                            DetailScreen(
                                viewModel = detailViewModel,
                                inWatchlist = watchlistIds.contains(route.subjectId),
                                savedProgress = savedProgress,
                                onBack = { navController.popBackStack() },
                                onPlay = { item, se, ep, epTitle, startPos ->
                                    navigateToPlayer(item, se, ep, epTitle, startPos)
                                },
                                onToggleWatchlist = handleWatchlistToggle,
                                onRecommendationClick = navigateToDetail,
                            )
                        }

                        composable<PlayerRoute> { backStackEntry ->
                            val route = backStackEntry.toRoute<PlayerRoute>()
                            val playerViewModel: PlayerViewModel = viewModel(
                                key = "player_${route.subjectId}_${route.seasonNumber}_${route.episodeNumber}",
                                factory = viewModelFactory {
                                    initializer {
                                        PlayerViewModel(
                                            apiClient = container.movieBoxApi,
                                            settingsStore = container.settingsStore,
                                            libraryRepository = container.userLibraryRepository,
                                            subjectId = route.subjectId,
                                            detailPath = route.detailPath,
                                            title = route.title,
                                            posterUrl = route.posterUrl,
                                            backdropUrl = route.backdropUrl,
                                            subjectType = route.subjectType,
                                            seasonNumber = route.seasonNumber,
                                            episodeNumber = route.episodeNumber,
                                            episodeTitle = route.episodeTitle,
                                        )
                                    }
                                },
                            )
                            val epLabel = if (route.subjectType == 2 && route.episodeNumber > 0) {
                                buildString {
                                    append("Musim ${route.seasonNumber} • Episode ${route.episodeNumber}")
                                    if (route.episodeTitle.isNotBlank()) append(" — ${route.episodeTitle}")
                                }
                            } else {
                                ""
                            }
                            PlayerScreen(
                                viewModel = playerViewModel,
                                okHttpClient = container.movieBoxApi.okHttpClient,
                                title = route.title,
                                episodeLabel = epLabel,
                                startPositionMs = route.startPositionMs,
                                onBack = { navController.popBackStack() },
                                onOpenSettings = {
                                    navController.popBackStack()
                                    navigateToTab(SettingsRoute)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
