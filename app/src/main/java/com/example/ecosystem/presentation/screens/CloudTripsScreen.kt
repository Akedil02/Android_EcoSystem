package com.example.ecosystem.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ecosystem.R
import com.example.ecosystem.domain.model.CloudTrip
import com.example.ecosystem.domain.model.Trip
import com.example.ecosystem.presentation.UiState
import com.example.ecosystem.presentation.analytics.logScreenView
import com.example.ecosystem.presentation.components.CampusNavigation
import com.example.ecosystem.presentation.components.CampusTab
import com.example.ecosystem.presentation.components.ConfirmAction
import com.example.ecosystem.presentation.components.TripCard
import com.example.ecosystem.presentation.theme.EcoSystemTheme
import com.example.ecosystem.presentation.viewmodel.TripDraft
import com.example.ecosystem.presentation.viewmodel.TripListViewModel
import com.google.firebase.analytics.FirebaseAnalytics
import org.koin.compose.koinInject

@Composable
fun CloudTripsRoute(
    viewModel: TripListViewModel,
    onTab: (CampusTab) -> Unit,
    onTripClick: (Int) -> Unit
) {
    val state by viewModel.cloudTrips.collectAsStateWithLifecycle()
    val rides by viewModel.uiState.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val analytics: FirebaseAnalytics = koinInject()
    LaunchedEffect(Unit) { analytics.logScreenView("cloud_trips") }
    CloudTripsScreen(
        state = state, draft = draft,
        joined = rides.joinedTripIds.mapNotNull(viewModel::tripById),
        favorites = rides.favoriteTripIds,
        onFavorite = viewModel::onFavouriteClick,
        onChange = viewModel::changeDraft, onAdd = viewModel::addCloudTrip,
        onToggle = viewModel::toggleCloudTrip, onDelete = viewModel::deleteCloudTrip,
        onRetry = viewModel::retryCloudTrips, onTab = onTab, onTripClick = onTripClick
    )
}

@Composable
fun CloudTripsScreen(
    state: UiState<List<CloudTrip>>,
    draft: TripDraft,
    joined: List<Trip>,
    favorites: Set<Int>,
    onFavorite: (Int) -> Unit,
    onChange: (String) -> Unit,
    onAdd: () -> Unit,
    onToggle: (CloudTrip) -> Unit,
    onDelete: (String) -> Unit,
    onRetry: () -> Unit,
    onTab: (CampusTab) -> Unit,
    onTripClick: (Int) -> Unit
) {
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingExit by remember { mutableStateOf<(() -> Unit)?>(null) }
    val dirty = draft.title.isNotBlank() && !draft.saving
    val focus = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme
    fun leave(destination: () -> Unit) {
        if (dirty) pendingExit = destination else destination()
    }
    BackHandler(enabled = dirty) { leave { onTab(CampusTab.Rides) } }
    pendingExit?.let { destination ->
        ConfirmAction(
            title = "Discard this route?",
            message = "You haven't saved this route yet.",
            action = "Discard",
            cancelLabel = "Keep editing",
            onCancel = { pendingExit = null },
            onConfirm = {
                pendingExit = null
                onChange("")
                destination()
            }
        )
    }
    deleteId?.let { id ->
        ConfirmAction(
            title = "Delete this trip?",
            message = "This removes the trip from your account on all devices.",
            action = "Delete",
            onCancel = { deleteId = null },
            onConfirm = { deleteId = null; onDelete(id) }
        )
    }
    Scaffold(bottomBar = { CampusNavigation(CampusTab.Cloud) { tab -> leave { onTab(tab) } } }) { insets ->
        Box(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets).imePadding(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("My trips", style = MaterialTheme.typography.headlineMedium)
                    Text("Joined rides", Modifier.padding(top = 18.dp), style = MaterialTheme.typography.titleLarge)
                    Text(if (joined.isEmpty()) "Join a ride from Rides to see it here." else "Saved on this device",
                        color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
                items(joined, key = { it.id }) { ride ->
                    TripCard(
                        trip = ride, joined = true, favorite = ride.id in favorites,
                        onFavorite = { onFavorite(ride.id) },
                        onClick = { leave { onTripClick(ride.id) } }
                    )
                }
                item {
                    Text("Cloud trips", Modifier.padding(top = 10.dp), style = MaterialTheme.typography.titleLarge)
                    Text("Private routes synced to your account.", color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium)
                }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = colors.surface) {
                        Column {
                            Image(
                                painterResource(R.drawable.kok_tobe), null, contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().aspectRatio(3.05f)
                            )
                            TripEntry(draft, onChange = onChange, onAdd = {
                                focus.clearFocus()
                                onAdd()
                            })
                        }
                    }
                }
                when (state) {
                    UiState.Loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                    is UiState.Error -> item {
                        Text(state.message, color = colors.error)
                        TextButton(onClick = onRetry) { Text("Retry") }
                    }
                    is UiState.Success -> {
                        if (state.items.isEmpty()) {
                            item {
                                Text("No trips planned yet", Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium)
                                Text("Enter a route above to save your first trip.", color = colors.onSurfaceVariant)
                            }
                        } else {
                            val (completed, planned) = state.items.partition { it.done }
                            for ((heading, trips) in listOf("Planned trips" to planned, "Completed trips" to completed)) {
                                if (trips.isEmpty()) continue
                                item { Text(heading, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleLarge) }
                                items(trips, key = { it.id }) { trip ->
                                    CloudTripRow(trip, onToggle = { onToggle(trip) }, onDelete = { deleteId = trip.id })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudTripRow(trip: CloudTrip, onToggle: () -> Unit, onDelete: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.medium, color = colors.surface) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(enabled = !trip.pending, checked = trip.done, onCheckedChange = { onToggle() })
            Column(Modifier.weight(1f)) {
                Text(trip.title, style = MaterialTheme.typography.titleSmall,
                    textDecoration = if (trip.done) TextDecoration.LineThrough else null)
                Text(when {
                    trip.pending -> "Syncing…"
                    trip.done -> "Completed"
                    else -> "Planned"
                }, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(enabled = !trip.pending, onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, "Delete ${trip.title}", tint = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TripEntry(draft: TripDraft, onChange: (String) -> Unit, onAdd: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Plan a trip", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = draft.title, enabled = !draft.saving, onValueChange = onChange, singleLine = true,
            modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
            placeholder = { Text("Dostyk Avenue → KBTU") },
            leadingIcon = { Icon(Icons.Rounded.Route, "Route", tint = colors.primary) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onAdd() }),
            colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = colors.outline.copy(alpha = 0.3f))
        )
        Button(onClick = onAdd, enabled = draft.title.isNotBlank() && !draft.saving, shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            if (!draft.saving) Icon(Icons.Rounded.Add, null)
            Spacer(Modifier.width(6.dp))
            Text(if (draft.saving) "Syncing…" else "Add trip")
        }
        if (draft.saving) Text("Waiting for sync. You can leave this page.", style = MaterialTheme.typography.bodySmall)
        draft.error?.let { Text(it, color = colors.error) }
    }
}

@Preview(showBackground = true)
@Composable
private fun CloudTripsPreview() {
    EcoSystemTheme {
        CloudTripsScreen(UiState.Success(listOf(
            CloudTrip(id = "1", title = "Dostyk → KBTU"),
            CloudTrip(id = "2", title = "KBTU → Mega", done = true)
        )),
            TripDraft(), emptyList(), emptySet(), {}, {}, {}, {}, {}, {}, {}, {})
    }
}
