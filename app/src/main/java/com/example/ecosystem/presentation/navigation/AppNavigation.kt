package com.example.ecosystem.presentation.navigation

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
    const val Profile = "profile"

    fun tripDetails(tripId: Int) = "trip/$tripId"
}

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController(),
    modifier: Modifier = Modifier
) {
    val activity = LocalActivity.current as? ComponentActivity
        ?: error("App navigation requires a ComponentActivity")
    val authViewModel: AuthViewModel = koinViewModel(viewModelStoreOwner = activity)
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val startDestination = if (authState.isAuthenticated) Destinations.Trips else Destinations.Login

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
            TripListRoute(
                onTripClick = { tripId ->
                    navController.navigate(Destinations.tripDetails(tripId))
                },
                onProfileClick = {
                    navController.navigate(Destinations.Profile) {
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(
            route = Destinations.TripDetails,
            arguments = listOf(navArgument("tripId") { type = NavType.IntType })
        ) { backStackEntry ->
            val tripId = backStackEntry.arguments?.getInt("tripId") ?: -1
            TripDetailsRoute(
                tripId = tripId,
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(Destinations.Profile) {
            ProfileRoute(
                onBackClick = {
                    if (!navController.popBackStack()) {
                        navController.navigate(Destinations.Trips) {
                            launchSingleTop = true
                        }
                    }
                },
                onTripsClick = {
                    navController.navigate(Destinations.Trips) {
                        popUpTo(Destinations.Trips) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onSignOutClick = {
                    authViewModel.signOut()
                    navController.navigate(Destinations.Login) {
                        popUpTo(navController.graph.startDestinationId) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}
