package com.example.ecosystem.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ecosystem.domain.model.Trip
import com.example.ecosystem.presentation.theme.EcoSystemTheme

@Composable
fun RideStops(trip: Trip, modifier: Modifier = Modifier, detailed: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Row(modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.fillMaxHeight().padding(top = if (detailed) 24.dp else 4.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            AppIcon(Icon(Icons.Rounded.RadioButtonChecked, "Pickup"), Modifier.size(16.dp), colors.primary)
            Box(Modifier.width(2.dp).weight(1f).background(colors.primary.copy(alpha = 0.35f)))
            AppIcon(Icon(Icons.Rounded.LocationOn, "Destination"), Modifier.size(18.dp), colors.primary)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for ((stop, place) in listOf("PICKUP" to trip.pickupPoint, "DESTINATION" to trip.destination)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (detailed) Text(stop, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Text(place, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
fun TripCard(
    trip: Trip,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    favorite: Boolean = false,
    joined: Boolean = false,
    onFavorite: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick, modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        color = colors.surface, border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.12f))
    ) {
        Column(Modifier.padding(horizontal = 16.dp).padding(top = 6.dp, bottom = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(trip.time, style = MaterialTheme.typography.titleLarge, color = colors.primary)
                Text("  ·  ${trip.category}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (joined) {
                    Text("Joined", Modifier.background(colors.primaryContainer, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium,
                        color = colors.primary)
                }
                FavoriteButton(favorite, onFavorite)
            }
            RideStops(trip)
            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = colors.outlineVariant)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                InitialAvatar(trip.driver, Modifier.size(28.dp))
                Text(trip.driver, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                AppIcon(Icon(Icons.Rounded.AirlineSeatReclineNormal), Modifier.size(17.dp), colors.onSurfaceVariant)
                Text(if (trip.seats == 1) "1 seat" else "${trip.seats} seats", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.width(2.dp))
                AppIcon(Icon(Icons.Rounded.Eco), Modifier.size(17.dp), colors.primary)
                Text("${trip.co2Saved} kg CO₂", style = MaterialTheme.typography.labelMedium, color = colors.primary)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TripCardPreview() {
    EcoSystemTheme {
        TripCard(
            trip = Trip(
                id = 1,
                title = "Morning ride from Dostyk Avenue to KBTU",
                driver = "Ayan",
                time = "08:30",
                seats = 3,
                co2Saved = 2.4,
                category = "University",
                pickupPoint = "Dostyk Avenue",
                destination = "KBTU"
            ),
            onClick = {}
        )
    }
}
