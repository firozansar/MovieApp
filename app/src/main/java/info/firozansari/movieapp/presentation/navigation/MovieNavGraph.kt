package info.firozansari.movieapp.presentation.navigation

import android.content.Intent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import info.firozansari.movieapp.presentation.Config.ANIME_SERIES
import info.firozansari.movieapp.presentation.Config.POPULAR_TV_SHOWS
import info.firozansari.movieapp.presentation.Config.TRENDING_TV_SHOWS
import info.firozansari.movieapp.presentation.account.AccountRoute
import info.firozansari.movieapp.presentation.auth.AuthActivity
import info.firozansari.movieapp.presentation.detail.MediaDetailRoute
import info.firozansari.movieapp.presentation.detail.MediaDetailViewModel
import info.firozansari.movieapp.presentation.home.HomeRoute
import info.firozansari.movieapp.presentation.movielist.MovieListRoute
import info.firozansari.movieapp.presentation.search.SearchRoute
import info.firozansari.movieapp.presentation.tvlist.TvListRoute
import info.firozansari.movieapp.presentation.ui.theme.BrandPrimary
import info.firozansari.movieapp.presentation.ui.theme.SurfaceBlack
import info.firozansari.movieapp.presentation.ui.theme.SurfaceDark
import info.firozansari.movieapp.presentation.ui.theme.TextSecondary

object Routes {
    const val HOME = "home"
    const val MOVIES = "movies?category={category}"
    const val TV = "tv?category={category}"
    const val SEARCH = "search"
    const val ACCOUNT = "account"
    const val DETAIL = "detail/{${MediaDetailViewModel.ARG_MEDIA_ID}}/{${MediaDetailViewModel.ARG_IS_MOVIE}}"

    fun movies(category: String? = null): String =
        if (category.isNullOrBlank()) "movies" else "movies?category=$category"

    fun tv(category: String? = null): String =
        if (category.isNullOrBlank()) "tv" else "tv?category=$category"

    fun detail(mediaId: Int, isMovie: Boolean): String = "detail/$mediaId/$isMovie"
}

private data class BottomNavTab(
    val route: String,
    val matchPrefix: String,
    val label: String,
    val icon: ImageVector
)

private val bottomNavTabs = listOf(
    BottomNavTab(Routes.HOME, Routes.HOME, "Home", Icons.Default.Home),
    BottomNavTab(Routes.movies(), "movies", "Movies", Icons.Default.Movie),
    BottomNavTab(Routes.tv(), "tv", "TV", Icons.Default.LiveTv),
    BottomNavTab(Routes.SEARCH, Routes.SEARCH, "Search", Icons.Default.Search),
    BottomNavTab(Routes.ACCOUNT, Routes.ACCOUNT, "Account", Icons.Default.AccountCircle)
)

@Composable
fun MovieAppRoot() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute?.startsWith("detail/") != true

    Scaffold(
        containerColor = SurfaceBlack,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = SurfaceDark) {
                    val currentDestination = navBackStackEntry?.destination
                    bottomNavTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { dest ->
                            dest.route?.startsWith(tab.matchPrefix) == true
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BrandPrimary,
                                selectedTextColor = BrandPrimary,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary,
                                indicatorColor = BrandPrimary.copy(alpha = 0.16f)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            composable(Routes.HOME) {
                HomeRoute(
                    onNavigateToDetail = { id, isMovie ->
                        navController.navigate(Routes.detail(id, isMovie))
                    },
                    onNavigateToCategory = { category ->
                        val targetRoute = when (category) {
                            POPULAR_TV_SHOWS, TRENDING_TV_SHOWS, ANIME_SERIES -> Routes.tv(category)
                            else -> Routes.movies(category)
                        }
                        navController.navigate(targetRoute) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToAccount = {
                        navController.navigate(Routes.ACCOUNT) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(
                route = Routes.MOVIES,
                arguments = listOf(
                    navArgument("category") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) {
                MovieListRoute(
                    onNavigateToMovieDetail = { movieId ->
                        navController.navigate(Routes.detail(movieId, isMovie = true))
                    }
                )
            }

            composable(
                route = Routes.TV,
                arguments = listOf(
                    navArgument("category") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) {
                TvListRoute(
                    onNavigateToTvDetail = { tvId ->
                        navController.navigate(Routes.detail(tvId, isMovie = false))
                    }
                )
            }

            composable(Routes.SEARCH) {
                SearchRoute(
                    onNavigateToDetail = { id, isMovie ->
                        navController.navigate(Routes.detail(id, isMovie))
                    },
                    onNavigateToAccount = {
                        navController.navigate(Routes.ACCOUNT) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Routes.ACCOUNT) {
                AccountRoute(
                    onLaunchAuthFlow = {
                        context.startActivity(Intent(context, AuthActivity::class.java))
                    },
                    onNavigateToDetail = { id, isMovie ->
                        navController.navigate(Routes.detail(id, isMovie))
                    }
                )
            }

            composable(
                route = Routes.DETAIL,
                arguments = listOf(
                    navArgument(MediaDetailViewModel.ARG_MEDIA_ID) { type = NavType.IntType },
                    navArgument(MediaDetailViewModel.ARG_IS_MOVIE) { type = NavType.BoolType }
                )
            ) {
                MediaDetailRoute(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToDetail = { id, isMovie ->
                        navController.navigate(Routes.detail(id, isMovie))
                    }
                )
            }
        }
    }
}
