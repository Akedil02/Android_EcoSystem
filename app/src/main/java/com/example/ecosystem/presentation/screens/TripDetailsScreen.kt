package com.example.ecosystem.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.ecosystem.presentation.components.ConfirmAction
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ecosystem.presentation.analytics.logScreenView
import com.example.ecosystem.presentation.theme.EcoSystemTheme
import com.google.firebase.analytics.FirebaseAnalytics
import org.koin.compose.koinInject
import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import com.example.ecosystem.R
import com.example.ecosystem.domain.model.Trip
import com.example.ecosystem.presentation.components.FavoriteButton
import com.example.ecosystem.presentation.components.InitialAvatar
import com.example.ecosystem.presentation.components.RideStops
import com.example.ecosystem.presentation.components.SectionHeader
import com.example.ecosystem.presentation.viewmodel.TripListViewModel

data class TripDetailsUiState(
    val trip: Trip? = null,
    val isFavorite: Boolean = false,
    val isJoined: Boolean = false
)

@Composable
fun TripDetailsRoute(
    viewModel: TripListViewModel,
    tripId: Int,
    onBackClick: () -> Unit
) {
    val analytics: FirebaseAnalytics = koinInject()
    LaunchedEffect(Unit) { analytics.logScreenView("trip_details") }
    val listState by viewModel.uiState.collectAsStateWithLifecycle()
    val uiState = TripDetailsUiState(
        trip = viewModel.tripById(tripId),
        isFavorite = tripId in listState.favoriteTripIds,
        isJoined = tripId in listState.joinedTripIds
    )
    TripDetailsScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onFavoriteClick = { viewModel.onFavouriteClick(tripId) },
        onJoinClick = { viewModel.setJoined(tripId, !uiState.isJoined) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripDetailsScreen(
    uiState: TripDetailsUiState,
    onBackClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onJoinClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trip = uiState.trip
    val colors = MaterialTheme.colorScheme
    var confirmLeave by rememberSaveable(trip?.id) { mutableStateOf(false) }
    if (confirmLeave && uiState.isJoined && trip != null) {
        ConfirmAction(
            title = "Leave this trip?",
            message = "You'll give up your seat on the ${trip.time} ride and lose 30 EcoCoins.",
            action = "Leave trip",
            onCancel = { confirmLeave = false },
            onConfirm = {
                confirmLeave = false
                onJoinClick()
            }
        )
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background),
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                    }
                },
                title = { Text("Ride details", style = MaterialTheme.typography.titleMedium) },
                actions = { if (trip != null) FavoriteButton(uiState.isFavorite, onFavoriteClick) }
            )
        },
        bottomBar = {
            if (trip != null) {
                Surface(color = colors.surface, shadowElevation = 6.dp) {
                    Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(if (uiState.isJoined) "Joined" else "Today", style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant)
                            Text(trip.time, style = MaterialTheme.typography.titleLarge)
                        }
                        Button(
                            onClick = { if (uiState.isJoined) confirmLeave = true else onJoinClick() },
                            enabled = uiState.isJoined || trip.seats > 0,
                            modifier = Modifier.weight(1.7f).heightIn(min = 54.dp), shape = MaterialTheme.shapes.medium,
                            colors = if (uiState.isJoined) ButtonDefaults.filledTonalButtonColors() else ButtonDefaults.buttonColors()
                        ) {
                            Text(when {
                                uiState.isJoined -> "Leave trip"
                                trip.seats == 0 -> "Full"
                                else -> "Join trip"
                            }, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    ) { insets ->
        Box(Modifier.padding(insets).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp).padding(bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (trip == null) {
                    SectionHeader("Ride not found", "This ride is no longer available.")
                    return@Column
                }
                Box {
                    Image(
                        painter = painterResource(R.drawable.trip_route),
                        contentDescription = "Illustration of a campus ride",
                        modifier = Modifier.fillMaxWidth().aspectRatio(2.25f).clip(MaterialTheme.shapes.large)
                    )
                    Text("Route illustration", Modifier.align(Alignment.BottomStart).padding(10.dp)
                        .background(colors.surface, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.bodySmall)
                }
                Column {
                    Text(trip.category.uppercase(), color = colors.primary, style = MaterialTheme.typography.labelSmall)
                    Text(trip.title, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.headlineSmall)
                }
                Surface(shape = MaterialTheme.shapes.large, color = colors.surface) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        RideStops(trip, Modifier.fillMaxWidth(), detailed = true)
                        HorizontalDivider(color = colors.outlineVariant)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            InitialAvatar(trip.driver, Modifier.size(42.dp))
                            Column(Modifier.weight(1f)) {
                                Text(trip.driver, style = MaterialTheme.typography.titleMedium)
                                Text("Driver", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                            Icon(Icons.Rounded.AirlineSeatReclineNormal, null, tint = colors.primary)
                            Text(if (trip.seats == 1) "1 seat open" else "${trip.seats} seats open",
                                style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().background(colors.primaryContainer, MaterialTheme.shapes.medium).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Eco, null, tint = colors.primary)
                    Column {
                        Text("Est. ${trip.co2Saved} kg CO₂ saved", style = MaterialTheme.typography.titleSmall)
                        Text(if (uiState.isJoined) "Joined on this device · +30 EcoCoins" else "Join to earn 30 EcoCoins",
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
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
private fun TripDetailsScreenPreview() {
    EcoSystemTheme {
        TripDetailsScreen(
            uiState = TripDetailsUiState(trip = previewTrip),
            onBackClick = {}, onFavoriteClick = {}, onJoinClick = {}
        )
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TripDetailsScreenDarkPreview() {
    EcoSystemTheme(darkTheme = true) {
        TripDetailsScreen(
            uiState = TripDetailsUiState(trip = previewTrip, isFavorite = true),
            onBackClick = {}, onFavoriteClick = {}, onJoinClick = {}
        )
    }
}
