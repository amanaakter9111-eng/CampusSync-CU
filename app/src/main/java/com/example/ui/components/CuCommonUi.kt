package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PostTag
import com.example.data.RoutineCategory
import java.util.Calendar
import java.util.Locale

fun formatMinutesOfDay(minutesFromMidnight: Int): String {
    val safeMins = ((minutesFromMidnight % 1440) + 1440) % 1440
    val hour24 = safeMins / 60
    val min = safeMins % 60
    val amPm = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(Locale.US, "%02d:%02d %s", hour12, min, amPm)
}

fun currentMinutesOfDay(): Int {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

fun formatCountdown(targetMinutes: Int, nowMinutes: Int): String {
    val diff = targetMinutes - nowMinutes
    return when {
        diff in 0..59 -> "in $diff min"
        diff >= 60 -> {
            val h = diff / 60
            val m = diff % 60
            if (m == 0) "in ${h}h" else "in ${h}h ${m}m"
        }
        else -> "Tomorrow ${formatMinutesOfDay(targetMinutes)}"
    }
}

fun categoryIcon(category: RoutineCategory): ImageVector = when (category) {
    RoutineCategory.CLASS -> Icons.Default.School
    RoutineCategory.SHUTTLE -> Icons.Default.DirectionsTransit
    RoutineCategory.STUDY -> Icons.Default.MenuBook
    RoutineCategory.MEAL -> Icons.Default.Restaurant
    RoutineCategory.EVENT -> Icons.Default.Event
}

@Composable
fun categoryContainerColor(category: RoutineCategory): Color = when (category) {
    RoutineCategory.CLASS -> MaterialTheme.colorScheme.primaryContainer
    RoutineCategory.SHUTTLE -> MaterialTheme.colorScheme.tertiaryContainer
    RoutineCategory.STUDY -> MaterialTheme.colorScheme.secondaryContainer
    RoutineCategory.MEAL -> MaterialTheme.colorScheme.surfaceVariant
    RoutineCategory.EVENT -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
}

@Composable
fun categoryContentColor(category: RoutineCategory): Color = when (category) {
    RoutineCategory.CLASS -> MaterialTheme.colorScheme.onPrimaryContainer
    RoutineCategory.SHUTTLE -> MaterialTheme.colorScheme.onTertiaryContainer
    RoutineCategory.STUDY -> MaterialTheme.colorScheme.onSecondaryContainer
    RoutineCategory.MEAL -> MaterialTheme.colorScheme.onSurfaceVariant
    RoutineCategory.EVENT -> MaterialTheme.colorScheme.onPrimaryContainer
}

@Composable
fun tagBadgeColors(tag: PostTag): Pair<Color, Color> = when (tag) {
    PostTag.SHUTTLE -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    PostTag.ACADEMICS -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    PostTag.EVENTS -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    PostTag.DINING -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    PostTag.GENERAL -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurface
}

@Composable
fun SyncStatusPill(
    isOnline: Boolean,
    offlineModeOnly: Boolean,
    modifier: Modifier = Modifier
) {
    val effectiveOffline = !isOnline || offlineModeOnly
    val container = if (effectiveOffline) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val content = if (effectiveOffline) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val text = when {
        offlineModeOnly -> "Offline Study Mode"
        !isOnline -> "Offline Cache Active"
        else -> "Cloud Synced"
    }

    Surface(
        color = container,
        contentColor = content,
        shape = MaterialTheme.shapes.small,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (effectiveOffline) Icons.Default.CloudOff else Icons.Default.CloudDone,
                contentDescription = text,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun EmptyFeatureCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(14.dp)
                        .size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (action != null) {
                Spacer(modifier = Modifier.height(16.dp))
                action()
            }
        }
    }
}
