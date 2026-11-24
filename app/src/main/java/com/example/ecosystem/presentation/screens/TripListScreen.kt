package com.example.ecosystem.presentation.screens

import android.Manifest
import androidx.activity.ComponentActivity
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import com.example.ecosystem.presentation.TripListUiState
import com.example.ecosystem.presentation.UiState

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.LocalActivity
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.androidx.compose.koinViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ecosystem.domain.model.Trip
import com.example.ecosystem.presentation.components.AppIcon
import com.example.ecosystem.presentation.components.Icon as EcoIconSpec
import com.example.ecosystem.presentation.components.SectionHeader
import com.example.ecosystem.presentation.components.TagChip
import com.example.ecosystem.presentation.components.TripCard
import com.example.ecosystem.presentation.theme.EcoSystemTheme
import com.example.ecosystem.presentation.theme.Spacing
import com.example.ecosystem.presentation.viewmodel.TripListViewModel

private val tripCategories = listOf("All", "University", "City", "Morning", "Evening")

@Composable
fun TripListRoute(
    onTripClick: (Int) -> Unit,
    onProfileClick: () -> Unit
) {
    val activity = LocalActivity.current as? ComponentActivity
        ?: error("Trip list requires a ComponentActivity")
    val viewModel: TripListViewModel = koinViewModel(viewModelStoreOwner = activity)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            loadWeatherForCurrentLocation(context, viewModel)
        } else {
            viewModel.onWeatherLocationUnavailable("Location permission is needed to show weather near you.")
        }
    }
    val onWeatherRetry = remember(context, viewModel, locationPermissionLauncher) {
        {
            viewModel.onWeatherLoading()
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                loadWeatherForCurrentLocation(context, viewModel)
            } else {
                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        }
    }
    TripListScreen(
        uiState = uiState,
        onSearchChange = viewModel::onSearchChange,
        onCategorySelected = viewModel::onCategorySelected,
        onTripClick = onTripClick,
        onProfileClick = onProfileClick,
        onRetry = viewModel::onRetry,
        onWeatherRetry = onWeatherRetry
    )
}

private fun loadWeatherForCurrentLocation(context: Context, viewModel: TripListViewModel) {
    try {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        fun loadWeather(location: Location?) {
            if (location != null) {
                viewModel.refreshWeather(location.latitude, location.longitude)
                return
            }

            val lastKnownLocation = locationManager.getProviders(false)
                .mapNotNull { provider -> runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull() }
                .maxByOrNull(Location::getTime)

            if (lastKnownLocation != null) {
                viewModel.refreshWeather(lastKnownLocation.latitude, lastKnownLocation.longitude)
            } else {
                viewModel.onWeatherLocationUnavailable(
                    "Couldn't get your location. Turn on Location, then set a location in the emulator's Extended Controls and retry."
                )
            }
        }

        val provider = locationManager.getProviders(true)
            .firstOrNull { it == LocationManager.NETWORK_PROVIDER }
            ?: locationManager.getProviders(true).firstOrNull()

        if (provider == null) {
            loadWeather(null)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            locationManager.getCurrentLocation(provider, null, context.mainExecutor, ::loadWeather)
        } else {
            loadWeather(null)
        }
    } catch (exception: SecurityException) {
        viewModel.onWeatherLocationUnavailable("Location permission is needed to show weather near you.")
    } catch (exception: Exception) {
        viewModel.onWeatherLocationUnavailable(
            "Couldn't get your location. Turn on Location, then set a location in the emulator's Extended Controls and retry."
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripListScreen(
    uiState: TripListUiState,
    onSearchChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onTripClick: (Int) -> Unit,
    onProfileClick: () -> Unit,
    onRetry: () -> Unit,
    onWeatherRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val errorMessage = uiState.errorMessage
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(title = { Text("Carpool", style = MaterialTheme.typography.titleLarge) })
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = true,
                    onClick = {},
                    icon = { AppIcon(EcoIconSpec(Icons.Filled.DirectionsCar)) },
                    label = { Text("Trips") }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onProfileClick,
                    icon = { AppIcon(EcoIconSpec(Icons.Filled.Person)) },
                    label = { Text("Me") }
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = Spacing.md,
                top = Spacing.md,
                end = Spacing.md,
                bottom = Spacing.lg
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            item(key = "intro") {
                SectionHeader(
                    title = "Today's Trips",
                    subtitle = "Share a ride to KBTU and make every journey greener"
                )
            }
            item(key = "weather") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text("Weather near you", style = MaterialTheme.typography.titleMedium)
                        when {
                            uiState.weatherLoading -> Text("Loading live weather…")
                            uiState.weatherError != null -> {
                                Text(uiState.weatherError, color = MaterialTheme.colorScheme.error)
                                Button(onClick = onWeatherRetry) { Text("Use my location / retry") }
                            }
                            else -> {
                                Text(uiState.weatherText ?: "Allow location to see local weather")
                                Button(onClick = onWeatherRetry) { Text("Use my location") }
                            }
                        }
                    }
                }
            }
            item(key = "search") {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = {
                        AppIcon(EcoIconSpec(Icons.Filled.Search))
                    },
                    placeholder = {
                        Text(
                            text = "Search destination",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge,
                    shape = RoundedCornerShape(Spacing.md)
                )
            }
            item(key = "categories") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    contentPadding = PaddingValues(vertical = Spacing.xs)
                ) {
                    items(tripCategories, key = { it }) { category ->
                        TagChip(
                            text = category,
                            selected = uiState.selectedCategory == category,
                            onClick = { onCategorySelected(category) }
                        )
                    }
                }
            }
            item(key = "results-heading") {
                SectionHeader(
                    title = "Recommended",
                    subtitle = if (uiState.isLoading) {
                        "Loading local trips"
                    } else if (errorMessage != null) {
                        "Trips could not be loaded"
                    } else {
                        "${uiState.trips.size} rides available"
                    }
                )
            }
            when {
                uiState.isLoading -> item(key = "loading") {
                    StatusCard {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(Spacing.sm))
                        Text("Loading trips…", style = MaterialTheme.typography.bodyLarge)
                    }
                }

                errorMessage != null -> item(key = "error") {
                    StatusCard {
                        Text("Couldn't load trips", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = onRetry, modifier = Modifier.height(48.dp)) {
                            Text("Retry")
                        }
                    }
                }

                uiState.trips.isEmpty() -> item(key = "empty") {
                    StatusCard {
                        AppIcon(
                            icon = EcoIconSpec(Icons.Filled.Search),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text("No trips found", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Try another category or search for a different destination.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> items(uiState.trips, key = { it.id }) { trip ->
                    TripCard(trip = trip, onClick = { onTripClick(trip.id) })
                }
            }
        }
    }
}

@Composable
private fun StatusCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )
    }
}

private val previewTrip = Trip(
    id = 1,
    title = "Morning ride from Dostyk Avenue to KBTU",
    driver = "Ayan",
    time = "08:30",
    seats = 3,
    co2Saved = 2.4,
    category = "University",
    pickupPoint = "Dostyk Avenue",
    destination = "KBTU"
)

@Preview(showBackground = true)
@Composable
private fun TripListLoadingPreview() {
    EcoSystemTheme {
        TripListScreen(
            uiState = TripListUiState(result = UiState.Loading),
            onSearchChange = {}, onCategorySelected = {}, onTripClick = {},
            onProfileClick = {}, onRetry = {}, onWeatherRetry = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TripListContentPreview() {
    EcoSystemTheme {
        TripListScreen(
            uiState = TripListUiState(trips = listOf(previewTrip), result = UiState.Success(listOf(previewTrip))),
            onSearchChange = {}, onCategorySelected = {}, onTripClick = {},
            onProfileClick = {}, onRetry = {}, onWeatherRetry = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TripListEmptyPreview() {
    EcoSystemTheme {
        TripListScreen(
            uiState = TripListUiState(result = UiState.Success(emptyList())),
            onSearchChange = {}, onCategorySelected = {}, onTripClick = {},
            onProfileClick = {}, onRetry = {}, onWeatherRetry = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TripListErrorPreview() {
    EcoSystemTheme {
        TripListScreen(
            uiState = TripListUiState(result = UiState.Error("Please try again.")),
            onSearchChange = {}, onCategorySelected = {}, onTripClick = {},
            onProfileClick = {}, onRetry = {}, onWeatherRetry = {}
        )
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TripListDarkPreview() {
    EcoSystemTheme(darkTheme = true) {
        TripListScreen(
            uiState = TripListUiState(trips = listOf(previewTrip), result = UiState.Success(listOf(previewTrip))),
            onSearchChange = {}, onCategorySelected = {}, onTripClick = {},
            onProfileClick = {}, onRetry = {}, onWeatherRetry = {}
        )
    }
}
