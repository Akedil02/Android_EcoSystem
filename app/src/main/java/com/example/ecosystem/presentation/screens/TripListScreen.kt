package com.example.ecosystem.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ecosystem.presentation.analytics.logScreenView
import com.example.ecosystem.presentation.components.CampusNavigation
import com.example.ecosystem.presentation.components.CampusTab
import com.example.ecosystem.presentation.theme.EcoSystemTheme
import com.google.firebase.analytics.FirebaseAnalytics
import org.koin.compose.koinInject
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.ContextCompat
import androidx.core.location.LocationCompat
import androidx.core.location.LocationManagerCompat
import com.example.ecosystem.domain.model.Trip
import com.example.ecosystem.presentation.TripListUiState
import com.example.ecosystem.presentation.UiState
import com.example.ecosystem.presentation.components.CampusArt
import com.example.ecosystem.presentation.components.CampusBrand
import com.example.ecosystem.presentation.components.TagChip
import com.example.ecosystem.presentation.components.TripCard
import com.example.ecosystem.presentation.viewmodel.TripListViewModel
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.androidx.compose.koinViewModel
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

private val tripCategories = listOf("All", "Favorites", "Joined", "University", "City", "Morning", "Evening")

@Composable
fun TripListRoute(
    onTripClick: (Int) -> Unit,
    onTab: (CampusTab) -> Unit
) {
    val viewModel: TripListViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val analytics: FirebaseAnalytics = koinInject()
    LaunchedEffect(Unit) { analytics.logScreenView("trip_list") }
    val context = LocalContext.current.applicationContext
    fun useLocation() = viewModel.refreshWeather { currentLocation(context) }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            useLocation()
        } else {
            viewModel.refreshWeather(note = "Location permission denied. Using Almaty instead.")
        }
    }
    TripListScreen(
        uiState = uiState,
        onSearchChange = viewModel::onSearchChange,
        onCategorySelected = viewModel::onCategorySelected,
        onTripClick = onTripClick,
        onTab = onTab,
        onFavorite = viewModel::onFavouriteClick,
        onRetry = viewModel::onRetry,
        onWeatherRetry = {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                useLocation()
            } else {
                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        },
        onAlmatyWeather = { viewModel.refreshWeather() }
    )
}

private suspend fun currentLocation(context: Context): Location? {
    val manager = context.getSystemService(LocationManager::class.java) ?: return null
    if (!LocationManagerCompat.isLocationEnabled(manager)) return null
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null

    val providers = manager.getProviders(true)
    // With no network provider, the emulator may only deliver fixes through GPS.
    val provider = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && LocationManager.NETWORK_PROVIDER !in providers &&
            LocationManager.GPS_PROVIDER in providers -> LocationManager.GPS_PROVIDER
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && LocationManager.FUSED_PROVIDER in providers ->
            LocationManager.FUSED_PROVIDER
        LocationManager.NETWORK_PROVIDER in providers -> LocationManager.NETWORK_PROVIDER
        else -> null
    }
    if (provider != null) {
        val fix = withTimeoutOrNull(4_000L) {
            suspendCancellableCoroutine<Location?> { continuation ->
                val signal = CancellationSignal()
                continuation.invokeOnCancellation { signal.cancel() }
                try {
                    LocationManagerCompat.getCurrentLocation(
                        manager, provider, signal, ContextCompat.getMainExecutor(context)
                    ) { continuation.resume(it) }
                } catch (_: SecurityException) {
                    continuation.resume(null)
                } catch (_: IllegalArgumentException) {
                    continuation.resume(null)
                }
            }
        }
        if (fix != null) return fix
    }

    // A recent fix is accurate enough for weather, even without a network provider.
    val now = SystemClock.elapsedRealtime()
    return providers.mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
        .filter { now - LocationCompat.getElapsedRealtimeMillis(it) in 0L..TimeUnit.MINUTES.toMillis(15) }
        .maxByOrNull { it.elapsedRealtimeNanos }
}

@Composable
fun TripListScreen(
    uiState: TripListUiState,
    onSearchChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onTripClick: (Int) -> Unit,
    onTab: (CampusTab) -> Unit,
    onRetry: () -> Unit,
    onWeatherRetry: () -> Unit,
    onAlmatyWeather: () -> Unit = {},
    onFavorite: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var weatherOpen by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme
    val errorMessage = uiState.errorMessage
    if (weatherOpen) {
        WeatherSheet(uiState, onWeatherRetry, onAlmatyWeather, onDismiss = { weatherOpen = false })
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = { CampusNavigation(CampusTab.Rides, onTab) }
    ) { insets ->
        LazyColumn(
            modifier = Modifier.padding(insets).consumeWindowInsets(insets).imePadding()
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item("header") {
                Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 18.dp)) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        CampusBrand(Modifier.weight(1f))
                        FilledTonalButton(
                            onClick = { weatherOpen = true },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = colors.surface,
                                contentColor = colors.onSurface)
                        ) {
                            Icon(Icons.Rounded.WbSunny, null, Modifier.size(18.dp),
                                tint = androidx.compose.ui.graphics.Color(0xFFE99026))
                            Spacer(Modifier.width(6.dp))
                            Text(when {
                                uiState.weatherLoading -> "Loading…"
                                uiState.weatherError != null -> "Weather"
                                else -> uiState.weatherText?.substringBefore(" · ") ?: "Weather"
                            }, style = MaterialTheme.typography.labelMedium)
                            Icon(Icons.Rounded.ExpandMore, null, Modifier.size(18.dp))
                        }
                    }
                    Box {
                        CampusArt(Modifier.padding(bottom = 41.dp))
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchChange,
                            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                .padding(horizontal = 12.dp).shadow(5.dp, MaterialTheme.shapes.medium),
                            placeholder = { Text("Search places or drivers", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = colors.primary) },
                            trailingIcon = if (uiState.searchQuery.isEmpty()) null else ({
                                IconButton(onClick = { onSearchChange("") }) { Icon(Icons.Rounded.Close, "Clear search") }
                            }),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                            shape = MaterialTheme.shapes.medium,
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = colors.surface, focusedContainerColor = colors.surface,
                                unfocusedBorderColor = colors.surface, focusedBorderColor = colors.primary
                            )
                        )
                    }
                }
            }
            item("filters") {
                Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(top = 22.dp)) {
                    Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Today's rides", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                        if (!uiState.isLoading && errorMessage == null) {
                            Text("${uiState.trips.size} available", style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant)
                        }
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                    ) {
                        items(tripCategories, key = { it }) { category ->
                            TagChip(category, uiState.selectedCategory == category, {
                                focus.clearFocus()
                                onCategorySelected(category)
                            })
                        }
                    }
                }
            }
            when {
                uiState.isLoading -> item {
                    CircularProgressIndicator(Modifier.padding(30.dp))
                }
                errorMessage != null -> item {
                    StatusCard("Couldn't load rides", errorMessage, "Retry", onRetry)
                }
                uiState.trips.isEmpty() -> item {
                    val hint = when {
                        uiState.searchQuery.isNotBlank() -> "Try another place or driver."
                        uiState.selectedCategory == "Favorites" -> "Tap a heart to save a ride here."
                        uiState.selectedCategory == "Joined" -> "Open a ride and tap Join trip to see it here."
                        else -> "Try another category."
                    }
                    StatusCard("No rides found", hint, "See all rides") {
                        onSearchChange("")
                        onCategorySelected("All")
                        focus.clearFocus()
                    }
                }
                else -> items(uiState.trips, key = { it.id }) { trip ->
                    TripCard(
                        trip = trip,
                        modifier = Modifier.widthIn(max = 600.dp).padding(horizontal = 18.dp).padding(bottom = 12.dp),
                        favorite = trip.id in uiState.favoriteTripIds,
                        joined = trip.id in uiState.joinedTripIds,
                        onFavorite = { onFavorite(trip.id) },
                        onClick = { onTripClick(trip.id) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeatherSheet(state: TripListUiState, locate: () -> Unit, almaty: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (state.isAlmatyWeather) "Almaty weather" else "Weather near you",
                style = MaterialTheme.typography.headlineSmall)
            state.weatherNote?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            when {
                state.weatherLoading -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text("Loading live weather…")
                }
                state.weatherError != null -> Text(state.weatherError, color = MaterialTheme.colorScheme.error)
                state.weatherText != null -> Text(state.weatherText, style = MaterialTheme.typography.titleLarge)
                else -> Text("Check conditions before you leave for campus.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = locate, enabled = !state.weatherLoading, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
                Icon(Icons.Rounded.MyLocation, null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (state.weatherNote == null) "Use my location" else "Retry location")
            }
            TextButton(onClick = almaty, enabled = !state.weatherLoading, modifier = Modifier.fillMaxWidth()) {
                Text(if (state.isAlmatyWeather) "Refresh Almaty weather" else "Show Almaty weather")
            }
        }
    }
}

@Composable
private fun StatusCard(title: String, message: String, action: String, onClick: () -> Unit) {
    Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.SearchOff, null, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(message, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = onClick) { Text(action) }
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

private val previewRides = listOf(
    previewTrip,
    Trip(2, "Shared ride from Al-Farabi Avenue to campus", "Dana", "08:10", 2, 1.8, "University", "Al-Farabi Avenue", "KBTU"),
    Trip(3, "Quick morning pickup near Abay Metro for KBTU", "Aliya", "08:45", 1, 1.2, "Morning", "Abay Metro", "KBTU")
)
private val previewContent = TripListUiState(
    trips = previewRides, result = UiState.Success(previewRides),
    favoriteTripIds = setOf(2), joinedTripIds = setOf(3)
)

@Preview(showBackground = true)
@Composable
private fun TripListLoadingPreview() {
    EcoSystemTheme {
        TripListScreen(
            uiState = TripListUiState(result = UiState.Loading),
            onSearchChange = {}, onCategorySelected = {}, onTripClick = {},
            onTab = {}, onRetry = {}, onWeatherRetry = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TripListContentPreview() {
    EcoSystemTheme {
        TripListScreen(
            uiState = previewContent,
            onSearchChange = {}, onCategorySelected = {}, onTripClick = {},
            onTab = {}, onRetry = {}, onWeatherRetry = {}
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
            onTab = {}, onRetry = {}, onWeatherRetry = {}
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
            onTab = {}, onRetry = {}, onWeatherRetry = {}
        )
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TripListDarkPreview() {
    EcoSystemTheme(darkTheme = true) {
        TripListScreen(
            uiState = previewContent,
            onSearchChange = {}, onCategorySelected = {}, onTripClick = {},
            onTab = {}, onRetry = {}, onWeatherRetry = {}
        )
    }
}
