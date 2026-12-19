package com.example.ecosystem.presentation.navigation

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import com.example.ecosystem.presentation.components.CampusTab
import com.example.ecosystem.presentation.screens.CloudTripsRoute
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.ecosystem.presentation.viewmodel.TripListViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ecosystem.presentation.screens.AuthRoute
import com.example.ecosystem.presentation.screens.ProfileRoute
import com.example.ecosystem.presentation.screens.TripDetailsRoute
import com.example.ecosystem.presentation.screens.TripListRoute
import com.example.ecosystem.presentation.viewmodel.AuthViewModel
import org.koin.androidx.compose.koinViewModel

private object Destinations {
    const val Login = "login"
    const val Trips = "trips"
    const val TripDetails = "trip/{tripId}"
    const val Cloud = "cloud"
    const val Profile = "profile"

    fun tripDetails(tripId: Int) = "trip/$tripId"
}

@Composable
fun AppNavigation(
    darkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    navController: NavHostController = rememberNavController(),
    modifier: Modifier = Modifier
) {
    val activity = LocalActivity.current as? ComponentActivity
        ?: error("App navigation requires a ComponentActivity")
    val authViewModel: AuthViewModel = koinViewModel(viewModelStoreOwner = activity)
    val startDestination = remember {
        if (authViewModel.uiState.value.isAuthenticated) Destinations.Trips else Destinations.Login
    }

    val selectTab: (CampusTab) -> Unit = { tab ->
        val route = when (tab) {
            CampusTab.Rides -> Destinations.Trips
            CampusTab.Cloud -> Destinations.Cloud
            CampusTab.Profile -> Destinations.Profile
        }
        navController.navigate(route) {
            popUpTo(Destinations.Trips) { inclusive = false }
            launchSingleTop = true
        }
    }
    val openTrip: (Int) -> Unit = { id ->
        navController.navigate(Destinations.tripDetails(id)) { launchSingleTop = true }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(Destinations.Login) {
            AuthRoute(
                onAuthenticated = {
                    navController.navigate(Destinations.Trips) {
                        popUpTo(Destinations.Login) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(Destinations.Trips) {
            TripListRoute(onTripClick = openTrip, onTab = selectTab)
        }
        composable(Destinations.Cloud) { entry ->
            val owner = remember(entry) { navController.getBackStackEntry(Destinations.Trips) }
            CloudTripsRoute(
                viewModel = koinViewModel(viewModelStoreOwner = owner),
                onTab = selectTab,
                onTripClick = openTrip
            )
        }
        composable(
            route = Destinations.TripDetails,
            arguments = listOf(navArgument("tripId") { type = NavType.IntType })
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getInt("tripId") ?: -1
            val owner = remember(backStackEntry) { navController.getBackStackEntry(Destinations.Trips) }
            TripDetailsRoute(
                viewModel = koinViewModel<TripListViewModel>(viewModelStoreOwner = owner),
                tripId = tripId,
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(Destinations.Profile) { entry ->
            val owner = remember(entry) { navController.getBackStackEntry(Destinations.Trips) }
            ProfileRoute(
                viewModel = koinViewModel<TripListViewModel>(viewModelStoreOwner = owner),
                darkMode = darkMode,
                onDarkModeChange = onDarkModeChange,
                onTab = selectTab,
                onTripClick = openTrip,
                onSignOutClick = {
                    authViewModel.signOut()
                    navController.navigate(Destinations.Login) {
                        popUpTo(Destinations.Trips) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}
