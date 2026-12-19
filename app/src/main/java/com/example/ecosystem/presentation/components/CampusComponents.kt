package com.example.ecosystem.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ecosystem.R
import com.example.ecosystem.presentation.theme.Mint
import com.example.ecosystem.presentation.theme.Pine

@Composable
fun CampusBrand(modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Box(Modifier.size(36.dp).background(Pine, CircleShape), contentAlignment = Alignment.Center) {
            AppIcon(Icon(Icons.Rounded.Spa), tint = Mint)
        }
        Text("KBTU Green", style = MaterialTheme.typography.titleLarge, maxLines = 1,
            overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun CampusArt(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.almaty_ride),
        contentDescription = null,
        modifier = modifier.fillMaxWidth().aspectRatio(2.2f).clip(MaterialTheme.shapes.large),
        contentScale = ContentScale.Crop
    )
}

@Composable
fun InitialAvatar(name: String, modifier: Modifier = Modifier) {
    Surface(modifier, shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
        Box(contentAlignment = Alignment.Center) {
            Text(name.take(1).uppercase(), style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun FavoriteButton(selected: Boolean, onClick: () -> Unit) {
    IconButton(onClick) {
        AppIcon(Icon(
            if (selected) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            if (selected) "Remove from favorites" else "Add to favorites"
        ), tint = if (selected) Color(0xFFE96348) else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

enum class CampusTab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Rides("Rides", Icons.Rounded.DirectionsCar),
    Cloud("My trips", Icons.Rounded.CloudQueue),
    Profile("Profile", Icons.Rounded.Person)
}

@Composable
fun CampusNavigation(selected: CampusTab, onSelect: (CampusTab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    HorizontalDivider(color = colors.outlineVariant)
    NavigationBar(containerColor = colors.surface, tonalElevation = 0.dp) {
        for (tab in CampusTab.entries) {
            NavigationBarItem(
                selected = selected == tab,
                onClick = { if (selected != tab) onSelect(tab) },
                icon = { AppIcon(Icon(tab.icon)) },
                label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.primary,
                    selectedTextColor = colors.primary,
                    indicatorColor = colors.primaryContainer,
                    unselectedIconColor = colors.onSurfaceVariant,
                    unselectedTextColor = colors.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
fun ConfirmAction(
    title: String,
    message: String,
    action: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    cancelLabel: String = "Cancel"
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = { Text(message) },
        dismissButton = { TextButton(onClick = onCancel) { Text(cancelLabel) } },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(action, color = MaterialTheme.colorScheme.error) }
        }
    )
}
