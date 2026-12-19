package com.example.ecosystem.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.ecosystem.presentation.components.ConfirmAction
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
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
import android.content.res.Configuration
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.ui.graphics.Color
import com.example.ecosystem.presentation.theme.Apricot
import com.example.ecosystem.presentation.theme.Mint
import com.example.ecosystem.presentation.theme.Pine
import com.example.ecosystem.presentation.viewmodel.TripListViewModel

data class ProfileActivityUiState(
    val title: String,
    val detail: String,
    val isFavorite: Boolean,
    val tripId: Int
)

data class ProfileUiState(
    val displayName: String,
    val role: String,
    val ecoCoins: String,
    val co2: String,
    val darkMode: Boolean,
    val activities: List<ProfileActivityUiState>
)

@Composable
fun ProfileRoute(
    viewModel: TripListViewModel,
    darkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onTab: (CampusTab) -> Unit,
    onTripClick: (Int) -> Unit,
    onSignOutClick: () -> Unit
) {
    val analytics: FirebaseAnalytics = koinInject()
    LaunchedEffect(Unit) { analytics.logScreenView("profile") }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val joined = state.joinedTripIds.mapNotNull(viewModel::tripById)
    val favorites = state.favoriteTripIds.mapNotNull(viewModel::tripById)
    ProfileScreen(
        uiState = ProfileUiState(
            displayName = viewModel.email.substringBefore('@').ifBlank { "KBTU Student" },
            role = viewModel.email,
            ecoCoins = (joined.size * 30).toString(),
            co2 = "%.1f kg".format(joined.sumOf { it.co2Saved }),
            darkMode = darkMode,
            activities = joined.map { ProfileActivityUiState(it.title, "Joined · ${it.time}", false, it.id) } +
                favorites.filterNot { it.id in state.joinedTripIds }.map {
                    ProfileActivityUiState(it.title, "Favorite · ${it.time}", true, it.id)
                }
        ),
        onDarkModeChange = onDarkModeChange,
        onTab = onTab,
        onTripClick = onTripClick,
        onSignOutClick = onSignOutClick
    )
}

@Composable
fun ProfileScreen(
    uiState: ProfileUiState,
    onDarkModeChange: (Boolean) -> Unit,
    onTab: (CampusTab) -> Unit,
    onTripClick: (Int) -> Unit,
    onSignOutClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    if (confirmSignOut) {
        ConfirmAction(
            title = "Sign out?",
            message = "Are you sure you want to sign out?",
            action = "Sign out",
            onCancel = { confirmSignOut = false },
            onConfirm = {
                confirmSignOut = false
                onSignOutClick()
            }
        )
    }
    Scaffold(modifier = modifier, bottomBar = { CampusNavigation(CampusTab.Profile, onTab) }) { insets ->
        Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Text("Profile", style = MaterialTheme.typography.headlineMedium) }
                item {
                    Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Box(Modifier.size(72.dp).background(colors.primaryContainer, CircleShape)) {
                            Text(uiState.displayName.take(1).uppercase(), modifier = Modifier.align(Alignment.Center),
                                style = MaterialTheme.typography.headlineMedium, color = colors.primary)
                            Icon(Icons.Rounded.Eco, null, Modifier.align(Alignment.BottomEnd)
                                .background(Pine, CircleShape).padding(5.dp).size(18.dp), tint = Mint)
                        }
                        Column {
                            Text(uiState.displayName, style = MaterialTheme.typography.titleLarge,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(uiState.role, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                    }
                }
                item { ImpactCard(uiState.ecoCoins, uiState.co2) }
                item {
                    Surface(shape = MaterialTheme.shapes.medium, color = colors.surface) {
                        Row(
                            Modifier.fillMaxWidth()
                                .toggleable(uiState.darkMode, role = Role.Switch, onValueChange = onDarkModeChange)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.DarkMode, null,
                                Modifier.background(colors.primaryContainer, CircleShape).padding(10.dp).size(20.dp),
                                tint = colors.primary)
                            Text("Dark mode", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            Switch(checked = uiState.darkMode, onCheckedChange = null)
                        }
                    }
                }
                item {
                    Text("My rides", Modifier.padding(top = 14.dp), style = MaterialTheme.typography.titleLarge)
                    Text("Joined and favorite rides on this device", style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant)
                }
                if (uiState.activities.isEmpty()) {
                    item {
                        Surface(shape = MaterialTheme.shapes.large, color = colors.surface) {
                            Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.FavoriteBorder, null, Modifier.size(32.dp), tint = colors.primary)
                                Text("No saved rides yet", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleMedium)
                                TextButton(onClick = { onTab(CampusTab.Rides) }) { Text("Browse rides") }
                            }
                        }
                    }
                }
                items(uiState.activities, key = { it.tripId }) { ride ->
                    Surface(onClick = { onTripClick(ride.tripId) }, shape = MaterialTheme.shapes.medium, color = colors.surface) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(if (ride.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.DirectionsCar,
                                null, Modifier.background(colors.primaryContainer, CircleShape).padding(10.dp).size(20.dp),
                                tint = colors.primary)
                            Column(Modifier.weight(1f)) {
                                Text(ride.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(ride.detail, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.onSurfaceVariant)
                        }
                    }
                }
                item {
                    TextButton(onClick = { confirmSignOut = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Sign out", color = colors.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun ImpactCard(coins: String, co2: String) {
    Surface(shape = MaterialTheme.shapes.large, color = Pine, contentColor = Color.White) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("YOUR GREEN IMPACT", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = Mint)
                Icon(Icons.Rounded.Spa, null, tint = Mint)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(coins, style = MaterialTheme.typography.headlineMedium, color = Apricot)
                    Text("EcoCoins", style = MaterialTheme.typography.bodyMedium)
                }
                Column(Modifier.weight(1f)) {
                    Text(co2, style = MaterialTheme.typography.headlineMedium, color = Mint)
                    Text("Est. CO₂ saved", style = MaterialTheme.typography.bodyMedium)
                }
            }
            HorizontalDivider(color = Mint.copy(alpha = 0.3f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Stars, null, Modifier.size(19.dp), tint = Apricot)
                Text("30 EcoCoins per joined ride", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private val previewProfile = ProfileUiState(
    displayName = "Akedil",
    role = "KBTU Student",
    ecoCoins = "30",
    co2 = "2.4 kg",
    darkMode = false,
    activities = listOf(
        ProfileActivityUiState("Dostyk to KBTU", "Favorite · 08:30", true, 1),
        ProfileActivityUiState("KBTU to Mega", "Joined · 18:20", false, 2)
    )
)

@Preview(showBackground = true)
@Composable
private fun ProfileScreenPreview() {
    EcoSystemTheme(darkTheme = false) {
        ProfileScreen(uiState = previewProfile, onDarkModeChange = {}, onTab = {}, onTripClick = {})
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ProfileScreenDarkPreview() {
    EcoSystemTheme(darkTheme = true) {
        ProfileScreen(uiState = previewProfile.copy(darkMode = true), onDarkModeChange = {}, onTab = {}, onTripClick = {})
    }
}
