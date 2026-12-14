package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.CuCampusData
import com.example.data.RoutineCategory
import com.example.data.RoutineItem
import com.example.data.TransitDirection
import com.example.data.UserProfile
import com.example.ui.components.EmptyFeatureCard
import com.example.ui.components.SyncStatusPill
import com.example.ui.components.categoryContainerColor
import com.example.ui.components.categoryContentColor
import com.example.ui.components.categoryIcon
import com.example.ui.components.currentMinutesOfDay
import com.example.ui.components.formatCountdown
import com.example.ui.components.formatMinutesOfDay
import com.example.util.CalendarExporter
import com.example.util.ReminderManager
import com.example.viewmodel.UiState
import java.util.Calendar
import java.util.Locale

@Composable
fun TodayDashboardScreen(
    profileState: UiState<UserProfile?>,
    routinesState: UiState<List<RoutineItem>>,
    isOnline: Boolean,
    offlineModeOnly: Boolean,
    onToggleComplete: (String, Boolean) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onSeedStarter: () -> Unit,
    onAddRoutine: (
        title: String,
        category: RoutineCategory,
        location: String,
        dayOfWeek: String,
        startTimeMinutes: Long,
        durationMinutes: Long,
        reminderEnabled: Boolean,
        notes: String
    ) -> Unit,
    onShowMessage: (String) -> Unit,
    onNavigateToShuttle: () -> Unit
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<RoutineCategory?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            onShowMessage("Notification permission denied — reminders will stay in-app.")
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val preferredDir = if (profile?.shuttleDirection == "TO_CITY") {
        TransitDirection.TO_CITY
    } else {
        TransitDirection.TO_CAMPUS
    }
    val nowMinutes = remember { currentMinutesOfDay() }
    val nextShuttle = remember(preferredDir, nowMinutes) {
        val dirTrips = CuCampusData.shuttleSchedules.filter { it.direction == preferredDir }
        dirTrips.firstOrNull { it.departureMinutes >= nowMinutes } ?: dirTrips.firstOrNull()
    }

    val todayCode = remember {
        when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY -> "SUN"
            Calendar.MONDAY -> "MON"
            Calendar.TUESDAY -> "TUE"
            Calendar.WEDNESDAY -> "WED"
            Calendar.THURSDAY -> "THU"
            Calendar.FRIDAY -> "FRI"
            Calendar.SATURDAY -> "SAT"
            else -> "SUN"
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_routine_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Routine Block")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 920.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Campus Banner
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .clip(MaterialTheme.shapes.extraLarge)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_campus_hero_1797267205919),
                            contentDescription = "University of Chittagong Campus",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.78f),
                                            Color.Black.copy(alpha = 0.35f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "CHITTAGONG UNIVERSITY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFDE6C4)
                                )
                                SyncStatusPill(isOnline = isOnline, offlineModeOnly = offlineModeOnly)
                            }
                            Column {
                                Text(
                                    text = "Welcome, ${profile?.displayName ?: "CU Scholar"}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${profile?.department ?: "CU"} • ${profile?.hall ?: "Campus"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Next Shuttle Quick Card
                if (nextShuttle != null) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer
                            ),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToShuttle() }
                                .testTag("next_shuttle_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary,
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DirectionsTransit,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .padding(10.dp)
                                                .size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Next ${nextShuttle.type.label} (${nextShuttle.direction.label})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Text(
                                            text = "${nextShuttle.origin} -> ${nextShuttle.destination}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatMinutesOfDay(nextShuttle.departureMinutes),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = formatCountdown(nextShuttle.departureMinutes, nowMinutes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // Routine Progress & Category Filters
                when (routinesState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    is UiState.Error -> {
                        item {
                            EmptyFeatureCard(
                                icon = Icons.Default.Schedule,
                                title = "Unable to load routine",
                                subtitle = routinesState.message
                            )
                        }
                    }

                    is UiState.Success -> {
                        val allItems = routinesState.data
                        val todayOrDaily = allItems.filter {
                            it.dayOfWeek == "DAILY" || it.dayOfWeek == todayCode
                        }.ifEmpty { allItems }

                        val completedCount = todayOrDaily.count { it.completed }
                        val totalCount = todayOrDaily.size
                        val ratio = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f

                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ),
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Today's Routine Balance ($todayCode)",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "$completedCount / $totalCount done",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(MaterialTheme.shapes.small)
                                    )
                                }
                            }
                        }

                        // Category filter row
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null },
                                    label = { Text("All (${allItems.size})") }
                                )
                                RoutineCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = {
                                            selectedCategory = if (selectedCategory == cat) null else cat
                                        },
                                        label = { Text(cat.label) }
                                    )
                                }
                            }
                        }

                        val visibleItems = if (selectedCategory == null) {
                            allItems
                        } else {
                            allItems.filter { it.categoryEnum == selectedCategory }
                        }

                        if (visibleItems.isEmpty()) {
                            item {
                                EmptyFeatureCard(
                                    icon = Icons.Default.AutoAwesome,
                                    title = "Build Your CU Daily Routine",
                                    subtitle = "Balance lectures, shuttle departures, hall meals, library study sessions, and campus events.",
                                    action = {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Button(
                                                onClick = onSeedStarter,
                                                modifier = Modifier.testTag("seed_starter_routine_button")
                                            ) {
                                                Text("Load Starter CU Day")
                                            }
                                            OutlinedButton(onClick = { showAddDialog = true }) {
                                                Text("Add Custom")
                                            }
                                        }
                                    }
                                )
                            }
                        } else {
                            items(visibleItems, key = { it.id }) { item ->
                                RoutineTimelineCard(
                                    item = item,
                                    onToggleComplete = { onToggleComplete(item.id, !item.completed) },
                                    onAddToCalendar = {
                                        CalendarExporter.addRoutineToGoogleCalendar(context, item)
                                            .onFailure { onShowMessage("No calendar app found on device") }
                                    },
                                    onReminderClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                        ) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        ReminderManager.scheduleDailyTimeReminder(
                                            context = context,
                                            uniqueKey = "routine_${item.id}",
                                            title = "${item.categoryEnum.label}: ${item.title}",
                                            message = "Starts at ${formatMinutesOfDay(item.startTimeMinutes.toInt())} • ${item.location}",
                                            timeMinutes = item.startTimeMinutes.toInt(),
                                            leadMinutes = 10
                                        )
                                        onShowMessage("Reminder set 10 mins before ${item.title}")
                                    },
                                    onDelete = { onDeleteRoutine(item.id) }
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showAddDialog) {
        AddRoutineDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, cat, loc, day, mins, duration, rem, notes ->
                if (rem && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                if (rem) {
                    ReminderManager.scheduleDailyTimeReminder(
                        context = context,
                        uniqueKey = "routine_${title.hashCode()}",
                        title = "${cat.label}: $title",
                        message = "Starts at ${formatMinutesOfDay(mins.toInt())} • $loc",
                        timeMinutes = mins.toInt(),
                        leadMinutes = 10
                    )
                }
                onAddRoutine(title, cat, loc, day, mins, duration, rem, notes)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun RoutineTimelineCard(
    item: RoutineItem,
    onToggleComplete: () -> Unit,
    onAddToCalendar: () -> Unit,
    onReminderClick: () -> Unit,
    onDelete: () -> Unit
) {
    val cat = item.categoryEnum
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (item.completed) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("routine_card_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleComplete,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (item.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = if (item.completed) "Completed" else "Mark completed",
                    tint = if (item.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = categoryContainerColor(cat),
                        contentColor = categoryContentColor(cat),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = categoryIcon(cat),
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = cat.label.uppercase(Locale.US),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    Text(
                        text = "${formatMinutesOfDay(item.startTimeMinutes.toInt())} • ${item.durationMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (item.location.isNotBlank() || item.dayOfWeek.isNotBlank()) {
                    Text(
                        text = "${item.dayOfWeek} • ${item.location.ifBlank { "CU Campus" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (item.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = item.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Row {
                    IconButton(onClick = onReminderClick, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = "Schedule reminder",
                            tint = if (item.reminderEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                        )
                    }
                    IconButton(onClick = onAddToCalendar, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Add to Google Calendar",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete routine item",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddRoutineDialog(
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        category: RoutineCategory,
        location: String,
        dayOfWeek: String,
        startTimeMinutes: Long,
        durationMinutes: Long,
        reminderEnabled: Boolean,
        notes: String
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(RoutineCategory.CLASS) }
    var location by remember { mutableStateOf("") }
    var dayOfWeek by remember { mutableStateOf("DAILY") }
    var startHour by remember { mutableIntStateOf(9) }
    var startMinute by remember { mutableIntStateOf(30) }
    var durationMinutes by remember { mutableIntStateOf(60) }
    var reminderEnabled by remember { mutableStateOf(true) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to CU Routine") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (e.g. CSE-311, Lunch, Study)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RoutineCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("DAILY", "SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT").forEach { d ->
                        FilterChip(
                            selected = dayOfWeek == d,
                            onClick = { dayOfWeek = d },
                            label = { Text(d) }
                        )
                    }
                }

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location (e.g. IT Building / Central Library)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val totalMins = startHour * 60 + startMinute
                Text(
                    text = "Start Time: ${formatMinutesOfDay(totalMins)}  •  Duration: ${durationMinutes} min",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Slider(
                    value = (totalMins / 15).toFloat(),
                    onValueChange = { slot ->
                        val m = (slot.toInt() * 15).coerceIn(300, 1380)
                        startHour = m / 60
                        startMinute = m % 60
                    },
                    valueRange = 20f..92f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Push Notification Reminder", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            title,
                            category,
                            location,
                            dayOfWeek,
                            (startHour * 60 + startMinute).toLong(),
                            durationMinutes.toLong(),
                            reminderEnabled,
                            notes
                        )
                    }
                },
                enabled = title.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
