package com.fretpro.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** The main areas of the wide layout. The rail switches between them. */
internal enum class Destination(val label: String) {
    EXPLORE("Explore"),
    SONG("Song"),
}

/**
 * The Navigation rail of the wide layout. Explore gives the board the full width.
 * Song opens the song sections in a pane next to the board. Settings opens the Settings dialog.
 */
@Composable
internal fun FretProNavigationRail(
    destination: Destination,
    onDestinationChange: (Destination) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationRail(
        modifier = modifier.fillMaxHeight(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Spacer(Modifier.height(12.dp))
        Destination.entries.forEach { item ->
            NavigationRailItem(
                selected = item == destination,
                onClick = { onDestinationChange(item) },
                icon = {
                    Icon(
                        imageVector = when (item) {
                            Destination.EXPLORE -> FretProIcons.Explore
                            Destination.SONG -> FretProIcons.Song
                        },
                        contentDescription = null,
                    )
                },
                label = { Text(item.label) },
            )
        }
        Spacer(Modifier.weight(1f))
        NavigationRailItem(
            selected = false,
            onClick = onOpenSettings,
            icon = { Icon(FretProIcons.Settings, contentDescription = null) },
            label = { Text("Settings") },
        )
        Spacer(Modifier.height(12.dp))
    }
}
