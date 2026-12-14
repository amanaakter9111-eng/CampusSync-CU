package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.CuCampusData
import com.example.data.RoutineItem
import com.example.data.StudyLog
import com.example.data.ThemeMode
import com.example.data.UserProfile
import com.example.util.BiometricHelper
import com.example.util.ReminderManager
import com.example.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun InsightsSettingsScreen(
    profileState: UiState<UserProfile?>,
    routinesState: UiState<List<RoutineItem>>,
    studyLogsState: UiState<List<StudyLog>>,
    themeMode: ThemeMode,
    biometricLockEnabled: Boolean,
    offlineModeOnly: Boolean,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetBiometricLock: (Boolean) -> Unit,
    onSetOfflineModeOnly: (Boolean) -> Unit,
    onUpdateProfile: (
        displayName: String,
        department: String,
        batch: String,
        hall: String,
        dailyStudyGoalMinutes: Long,
        shuttleDirection: String
    ) -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val profile = (profileState as? UiState.Success)?.data
    val routines = (routinesState as? UiState.Success)?.data.orEmpty()
    val logs = (studyLogsState as? UiState.Success)?.data.orEmpty()

    val studySessions = logs.filter { it.logType == "STUDY_SESSION" }
    val quizAttempts = logs.filter { it.logType == "QUIZ_ATTEMPT" }
    val totalStudyMinutes = studySessions.sumOf { it.durationMinutes }
    val avgQuizScore = if (quizAttempts.isNotEmpty()) {
        quizAttempts.map { it.scorePercent }.average().toInt()
    } else 0
    val completedRoutines = routines.count { it.completed }
    val completionPct = if (routines.isNotEmpty()) {
        ((completedRoutines.toFloat() / routines.size) * 100).toInt()
    } else 0

    // Last 7 days bar data
    val last7Days = remember(studySessions) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelSdf = SimpleDateFormat("EEE", Locale.US)
        (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = sdf.format(cal.time)
            val label = labelSdf.format(cal.time)
            val mins = studySessions.filter { it.dayKey == key }.sumOf { it.durationMinutes }.toFloat()
            label to mins
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ReminderManager.triggerImmediatePreviewReminder(
                context,
                "CU Routine Alerts Active",
                "Push reminders for classes, shuttles, meals, and exams are ready!"
            )
            onShowMessage("Test notification scheduled")
        } else {
            onShowMessage("Please allow notifications in Android Settings")
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Progress & Settings", style = MaterialTheme.typography.headlineMedium)
            }

            // Summary KPI Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnalyticsStatCard("Study Time", "${totalStudyMinutes}m", Modifier.weight(1f))
                    AnalyticsStatCard("Quiz Avg", "$avgQuizScore%", Modifier.weight(1f))
                    AnalyticsStatCard("Routine", "$completionPct%", Modifier.weight(1f))
                }
            }

            // 7-Day Study Minutes Chart
            item {
                val barColor = MaterialTheme.colorScheme.primary
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                val maxVal = (last7Days.maxOfOrNull { it.second } ?: 0f).coerceAtLeast(60f)

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("7-Day Study Minutes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(14.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                        ) {
                            val count = last7Days.size
                            val slotWidth = size.width / count
                            val barWidth = (slotWidth * 0.48f).coerceAtMost(42.dp.toPx())
                            last7Days.forEachIndexed { idx, (_, mins) ->
                                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(x, 0f),
                                    size = Size(barWidth, size.height),
                                    cornerRadius = CornerRadius(12f, 12f)
                                )
                                val barHeight = ((mins / maxVal) * size.height).coerceAtLeast(if (mins > 0) 12f else 0f)
                                if (barHeight > 0f) {
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset(x, size.height - barHeight),
                                        size = Size(barWidth, barHeight),
                                        cornerRadius = CornerRadius(12f, 12f)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            last7Days.forEach { (dayLabel, _) ->
                                Text(dayLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Appearance, Offline & Security Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Night Study & Appearance", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("theme_chip_${mode.name}")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Offline Study Mode", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Use local Firestore cache in low-signal areas",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = offlineModeOnly,
                                onCheckedChange = onSetOfflineModeOnly,
                                modifier = Modifier.testTag("offline_mode_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Biometric App Lock", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Require fingerprint/PIN when opening CU Routine",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = biometricLockEnabled,
                                onCheckedChange = { wantEnable ->
                                    if (!wantEnable) {
                                        onSetBiometricLock(false)
                                    } else if (BiometricHelper.canAuthenticate(context)) {
                                        BiometricHelper.promptUnlock(
                                            context = context,
                                            title = "Confirm Biometric Lock",
                                            subtitle = "Verify your fingerprint or PIN to enable app lock",
                                            onSuccess = { onSetBiometricLock(true) },
                                            onError = { err -> onShowMessage(err) }
                                        )
                                    } else {
                                        onShowMessage("Set up a device fingerprint or screen lock in Android Settings first")
                                    }
                                },
                                modifier = Modifier.testTag("biometric_lock_switch")
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    ReminderManager.triggerImmediatePreviewReminder(
                                        context,
                                        "CU Routine Reminder Test",
                                        "Shuttle, class, meal & exam notifications are working!"
                                    )
                                    onShowMessage("Notification triggered — check your status bar")
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Test Push Reminder Notification")
                        }
                    }
                }
            }

            // Student Profile Editor Card
            item {
                var name by remember(profile) { mutableStateOf(profile?.displayName ?: "") }
                var dept by remember(profile) { mutableStateOf(profile?.department ?: CuCampusData.departments.first()) }
                var batch by remember(profile) { mutableStateOf(profile?.batch ?: "2022-23") }
                var hall by remember(profile) { mutableStateOf(profile?.hall ?: CuCampusData.residentialHalls.first()) }
                var goalMins by remember(profile) { mutableLongStateOf(profile?.dailyStudyGoalMinutes ?: 180L) }
                var shuttleDir by remember(profile) { mutableStateOf(profile?.shuttleDirection ?: "TO_CAMPUS") }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("CU Student Profile", style = MaterialTheme.typography.titleMedium)
                        }

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = dept,
                            onValueChange = { dept = it },
                            label = { Text("Department") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = batch,
                                onValueChange = { batch = it },
                                label = { Text("Batch / Session") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = hall,
                                onValueChange = { hall = it },
                                label = { Text("Hall / Residence") },
                                singleLine = true,
                                modifier = Modifier.weight(1.4f)
                            )
                        }

                        Text("Daily Study Goal: $goalMins mins", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = goalMins.toFloat(),
                            onValueChange = { goalMins = ((it.toInt() / 15) * 15).toLong().coerceIn(30L, 480L) },
                            valueRange = 30f..480f
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = shuttleDir == "TO_CAMPUS",
                                onClick = { shuttleDir = "TO_CAMPUS" },
                                label = { Text("Default: To Campus") }
                            )
                            FilterChip(
                                selected = shuttleDir == "TO_CITY",
                                onClick = { shuttleDir = "TO_CITY" },
                                label = { Text("Default: To City") }
                            )
                        }

                        Button(
                            onClick = { onUpdateProfile(name, dept, batch, hall, goalMins, shuttleDir) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Profile Changes")
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun AnalyticsStatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = MaterialTheme.shapes.large,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
