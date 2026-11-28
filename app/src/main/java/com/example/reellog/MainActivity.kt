// MainActivity.kt
// The app's only Activity. It sets up the theme, an outer Scaffold with the bottom NavigationBar,
// and the NavHost that swaps between the four screens.
// The bottom bar is shown only on the two tab screens (Diary, Watchlist) and hidden on
// Add/Edit and Detail.
// P11: screens cross-fade (300 ms) when navigating.
// Reference: GenAI see prompt (P3, P6, P11) in report
package com.example.reellog

import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.reellog.ui.navigation.AddEditRoute
import com.example.reellog.ui.navigation.DetailRoute
import com.example.reellog.ui.navigation.DiaryRoute
import com.example.reellog.ui.navigation.WatchlistRoute
import com.example.reellog.ui.screens.AddEditFilmScreen
import com.example.reellog.ui.screens.DiaryScreen
import com.example.reellog.ui.screens.FilmDetailScreen
import com.example.reellog.ui.screens.WatchlistScreen
import com.example.reellog.ui.theme.ReelLogTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ReelLogTheme {
                ReelLogNavApp()
            }
        }
    }
}

/** Length of the cross-fade between screens. */
private const val SCREEN_FADE_MILLIS = 300

/** One tab in the bottom bar: where it goes, its label and its icon. */
private data class TopLevelTab(
    val route: Any,
    @param:StringRes val labelRes: Int,   // @param: = annotate the constructor parameter
    @param:DrawableRes val iconRes: Int
)

private val topLevelTabs = listOf(
    TopLevelTab(DiaryRoute, R.string.nav_diary, R.drawable.ic_diary),
    TopLevelTab(WatchlistRoute, R.string.nav_watchlist, R.drawable.ic_watchlist)
)

/** True if [destination] is (or is inside) the screen for [route]. */
private fun NavDestination?.isOn(route: Any): Boolean =
    this?.hierarchy?.any { it.hasRoute(route::class) } == true

@Composable
fun ReelLogNavApp() {
    val navController = rememberNavController()

    // Recomposes whenever the user navigates, so the bar's selection and visibility stay correct.
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = currentDestination == null ||
            topLevelTabs.any { currentDestination.isOn(it.route) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    topLevelTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentDestination.isOn(tab.route),
                            onClick = { navController.navigateToTab(tab.route) },
                            // The label already names the tab, so the icon is decorative.
                            icon = { Icon(painterResource(tab.iconRes), contentDescription = null) },
                            label = { Text(stringResource(tab.labelRes)) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = DiaryRoute,
            // consumeWindowInsets stops each screen's own Scaffold adding the
            // bottom system-bar padding a second time.
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            // Short cross-fade between screens (e.g. list -> Detail), instead of the 700 ms default (P11).
            enterTransition = { fadeIn(tween(SCREEN_FADE_MILLIS)) },
            exitTransition = { fadeOut(tween(SCREEN_FADE_MILLIS)) },
            popEnterTransition = { fadeIn(tween(SCREEN_FADE_MILLIS)) },
            popExitTransition = { fadeOut(tween(SCREEN_FADE_MILLIS)) }
        ) {
            composable<DiaryRoute> {
                DiaryScreen(
                    onAddFilm = { navController.navigate(AddEditRoute()) },
                    onFilmClick = { id -> navController.navigate(DetailRoute(id)) }
                )
            }
            composable<WatchlistRoute> {
                WatchlistScreen(
                    onAddFilm = { navController.navigate(AddEditRoute(watchlistMode = true)) },
                    onFilmClick = { id -> navController.navigate(DetailRoute(id)) }
                )
            }
            composable<AddEditRoute> { entry ->
                // toRoute() rebuilds the typed route (with its arguments) from the back stack entry.
                val route = entry.toRoute<AddEditRoute>()
                AddEditFilmScreen(
                    filmId = route.filmId,
                    watchlistMode = route.watchlistMode,
                    markAsWatched = route.markAsWatched,
                    onBack = { navController.popBackStack() }
                )
            }
            composable<DetailRoute> { entry ->
                val route = entry.toRoute<DetailRoute>()
                FilmDetailScreen(
                    filmId = route.filmId,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(AddEditRoute(filmId = route.filmId)) },
                    onMarkWatched = {
                        navController.navigate(AddEditRoute(filmId = route.filmId, markAsWatched = true))
                    }
                )
            }
        }
    }
}

/**
 * Switches bottom-bar tabs the standard way:
 *  - popUpTo(start) + saveState: tabs don't pile up on the back stack; Back from Watchlist goes to Diary
 *  - launchSingleTop: tapping the current tab again doesn't open a second copy
 *  - restoreState: returning to a tab brings back its previous state (e.g. scroll position)
 */
private fun NavHostController.navigateToTab(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
