package com.example.cyclingpacepartner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.cyclingpacepartner.data.model.PaceMode
import com.example.cyclingpacepartner.data.model.PaceStatus
import com.example.cyclingpacepartner.data.model.TrackingState
import com.example.cyclingpacepartner.data.model.UnitSystem
import com.example.cyclingpacepartner.data.model.UserPreferences

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackingScreen(
    onNavigateToSettings: () -> Unit = {},
    onNavigateToHistory: () -> Unit = {},
    viewModel: TrackingViewModel = hiltViewModel()
) {
    val trackingState by viewModel.trackingState.collectAsState()
    val userPreferences by viewModel.userPreferences.collectAsState()
    var showStartDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cycling Pace Partner") },
                actions = {
                    if (!trackingState.isTracking) {
                        IconButton(onClick = onNavigateToHistory) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.List,
                                contentDescription = "History"
                            )
                        }
                        IconButton(onClick = onNavigateToSettings) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings"
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // GPS Status indicator
            GpsStatusIndicator(isGpsGood = trackingState.isGpsGood)

            Spacer(modifier = Modifier.height(16.dp))

            // Metrics Grid
            MetricsGrid(
                trackingState = trackingState,
                userPreferences = userPreferences,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Control Buttons
            TrackingControls(
                isTracking = trackingState.isTracking,
                isPaused = trackingState.isPaused,
                onStartClick = { showStartDialog = true },
                onPause = { viewModel.pauseTracking() },
                onResume = { viewModel.resumeTracking() },
                onStop = { viewModel.stopTracking() }
            )
        }
    }

    // Start Ride Dialog
    if (showStartDialog) {
        StartRideDialog(
            userPreferences = userPreferences,
            onDismiss = { showStartDialog = false },
            onStart = { paceMode, targetSpeed, targetDistance, targetTime ->
                showStartDialog = false
                when (paceMode) {
                    PaceMode.NONE -> viewModel.startTracking()
                    PaceMode.FIXED_SPEED -> viewModel.startTracking(
                        paceMode = paceMode,
                        targetSpeedMph = targetSpeed
                    )
                    PaceMode.TIME_DISTANCE -> viewModel.startTracking(
                        paceMode = paceMode,
                        targetDistanceMiles = targetDistance,
                        targetTimeMinutes = targetTime
                    )
                    PaceMode.CURRENT_AVERAGE -> viewModel.startTracking(paceMode = paceMode)
                }
            }
        )
    }
}

@Composable
private fun StartRideDialog(
    userPreferences: UserPreferences,
    onDismiss: () -> Unit,
    onStart: (PaceMode, Float, Float, Int) -> Unit
) {
    var selectedMode by remember { mutableStateOf(userPreferences.defaultPaceMode) }
    var targetSpeedText by remember { mutableStateOf(userPreferences.defaultTargetSpeedMph.toString()) }
    var targetDistanceText by remember { mutableStateOf(userPreferences.defaultTargetDistanceMiles.toString()) }
    var targetTimeText by remember { mutableStateOf(userPreferences.defaultTargetTimeMinutes.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start Ride") },
        text = {
            Column(
                modifier = Modifier
                    .selectableGroup()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Select pace mode:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                PaceMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = mode == selectedMode,
                                onClick = { selectedMode = mode },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = mode == selectedMode,
                            onClick = null
                        )
                        Column(modifier = Modifier.padding(start = 12.dp)) {
                            Text(
                                text = when (mode) {
                                    PaceMode.NONE -> "No Target"
                                    PaceMode.FIXED_SPEED -> "Fixed Speed"
                                    PaceMode.TIME_DISTANCE -> "Time + Distance"
                                    PaceMode.CURRENT_AVERAGE -> "Match Average"
                                },
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = when (mode) {
                                    PaceMode.NONE -> "Just track the ride"
                                    PaceMode.FIXED_SPEED -> "Maintain a target speed"
                                    PaceMode.TIME_DISTANCE -> "Complete distance in target time"
                                    PaceMode.CURRENT_AVERAGE -> "Match your session average"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Show target input fields based on selected mode
                when (selectedMode) {
                    PaceMode.FIXED_SPEED -> {
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = targetSpeedText,
                            onValueChange = { targetSpeedText = it },
                            label = { Text("Target Speed (mph)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                    PaceMode.TIME_DISTANCE -> {
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = targetDistanceText,
                            onValueChange = { targetDistanceText = it },
                            label = { Text("Target Distance (miles)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = targetTimeText,
                            onValueChange = { targetTimeText = it },
                            label = { Text("Target Time (minutes)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                    else -> { /* No additional fields needed */ }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val speed = targetSpeedText.toFloatOrNull() ?: userPreferences.defaultTargetSpeedMph
                    val distance = targetDistanceText.toFloatOrNull() ?: userPreferences.defaultTargetDistanceMiles
                    val time = targetTimeText.toIntOrNull() ?: userPreferences.defaultTargetTimeMinutes
                    onStart(selectedMode, speed, distance, time)
                }
            ) {
                Text("Start")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun GpsStatusIndicator(isGpsGood: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(
                    color = if (isGpsGood) Color(0xFF4CAF50) else Color(0xFFFF5722),
                    shape = CircleShape
                )
        )
        Text(
            text = if (isGpsGood) "GPS Ready" else "Waiting for GPS",
            modifier = Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MetricsGrid(
    trackingState: TrackingState,
    userPreferences: UserPreferences,
    modifier: Modifier = Modifier
) {
    val isMetric = userPreferences.unitSystem == UnitSystem.METRIC
    val showPaceMetrics = trackingState.paceMode != PaceMode.NONE && trackingState.isTracking

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Row 1: Speed (buffered) and Target Speed
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricTile(
                label = "Speed",
                value = formatSpeed(trackingState.bufferedSpeedMps, isMetric),
                unit = if (isMetric) "km/h" else "mph",
                modifier = Modifier.weight(1f),
                backgroundColor = getPaceColor(trackingState.paceStatus)
            )
            if (showPaceMetrics && trackingState.targetSpeedMps != null) {
                MetricTile(
                    label = "Target",
                    value = formatSpeed(trackingState.targetSpeedMps ?: 0f, isMetric),
                    unit = if (isMetric) "km/h" else "mph",
                    modifier = Modifier.weight(1f)
                )
            } else {
                MetricTile(
                    label = "Distance",
                    value = formatDistance(trackingState.distanceMeters, isMetric),
                    unit = if (isMetric) "km" else "mi",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Row 2: Time and Avg Speed
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricTile(
                label = "Time",
                value = formatDuration(trackingState.elapsedTimeMillis),
                unit = "",
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "Avg Speed",
                value = formatSpeed(trackingState.averageSpeedMps, isMetric),
                unit = if (isMetric) "km/h" else "mph",
                modifier = Modifier.weight(1f)
            )
        }

        // Row 3: Distance (if pace mode) and Max Speed
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showPaceMetrics && trackingState.targetSpeedMps != null) {
                MetricTile(
                    label = "Distance",
                    value = formatDistance(trackingState.distanceMeters, isMetric),
                    unit = if (isMetric) "km" else "mi",
                    modifier = Modifier.weight(1f)
                )
            } else {
                MetricTile(
                    label = "Max Speed",
                    value = formatSpeed(trackingState.maxSpeedMps, isMetric),
                    unit = if (isMetric) "km/h" else "mph",
                    modifier = Modifier.weight(1f)
                )
            }
            MetricTile(
                label = "Pace",
                value = formatPaceStatus(trackingState.paceStatus),
                unit = "",
                modifier = Modifier.weight(1f),
                backgroundColor = getPaceColor(trackingState.paceStatus)
            )
        }

        // Row 4: Pace metrics (only shown when pace mode is active)
        if (showPaceMetrics) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val timeAhead = trackingState.timeAheadBehindSeconds
                MetricTile(
                    label = if (timeAhead >= 0) "Time Ahead" else "Time Behind",
                    value = formatTimeAheadBehind(timeAhead),
                    unit = "",
                    modifier = Modifier.weight(1f),
                    backgroundColor = if (timeAhead >= 0) Color(0xFF4CAF50).copy(alpha = 0.3f)
                                     else Color(0xFFFF5722).copy(alpha = 0.3f)
                )
                val distAhead = trackingState.distanceAheadBehindMeters
                MetricTile(
                    label = if (distAhead >= 0) "Dist Ahead" else "Dist Behind",
                    value = formatDistanceAheadBehind(distAhead, isMetric),
                    unit = if (isMetric) "m" else "ft",
                    modifier = Modifier.weight(1f),
                    backgroundColor = if (distAhead >= 0) Color(0xFF4CAF50).copy(alpha = 0.3f)
                                     else Color(0xFFFF5722).copy(alpha = 0.3f)
                )
            }

            // Row 5: Max Speed (moved here for pace mode)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    label = "Max Speed",
                    value = formatSpeed(trackingState.maxSpeedMps, isMetric),
                    unit = if (isMetric) "km/h" else "mph",
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceVariant
) {
    Card(
        modifier = modifier.height(120.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (unit.isNotEmpty()) {
                Text(
                    text = unit,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TrackingControls(
    isTracking: Boolean,
    isPaused: Boolean,
    onStartClick: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!isTracking) {
            Button(
                onClick = onStartClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp)
            ) {
                Text("Start Ride", fontSize = 18.sp)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onStop,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Stop", fontSize = 18.sp)
                }

                Button(
                    onClick = if (isPaused) onResume else onPause,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Text(
                        text = if (isPaused) "Resume" else "Pause",
                        fontSize = 18.sp
                    )
                }
            }
        }
    }
}

private fun formatSpeed(speedMps: Float, isMetric: Boolean): String {
    val speed = if (isMetric) speedMps * 3.6f else speedMps * 2.23694f
    return String.format("%.1f", speed)
}

private fun formatDistance(distanceMeters: Float, isMetric: Boolean): String {
    val distance = if (isMetric) distanceMeters / 1000f else distanceMeters / 1609.34f
    return String.format("%.2f", distance)
}

private fun formatDuration(millis: Long): String {
    val seconds = (millis / 1000) % 60
    val minutes = (millis / 1000 / 60) % 60
    val hours = millis / 1000 / 3600
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

private fun formatPaceStatus(status: PaceStatus): String {
    return when (status) {
        is PaceStatus.Ahead -> "Ahead"
        is PaceStatus.Behind -> "Behind"
        is PaceStatus.OnPace -> "On Pace"
    }
}

private fun formatTimeAheadBehind(seconds: Float): String {
    val absSeconds = kotlin.math.abs(seconds)
    val mins = (absSeconds / 60).toInt()
    val secs = (absSeconds % 60).toInt()
    return if (mins > 0) {
        String.format("%d:%02d", mins, secs)
    } else {
        String.format("%ds", secs)
    }
}

private fun formatDistanceAheadBehind(meters: Float, isMetric: Boolean): String {
    val absMeters = kotlin.math.abs(meters)
    return if (isMetric) {
        if (absMeters >= 1000) {
            String.format("%.2f km", absMeters / 1000)
        } else {
            String.format("%.0f", absMeters)
        }
    } else {
        val feet = absMeters * 3.28084f
        if (feet >= 5280) {
            String.format("%.2f mi", feet / 5280)
        } else {
            String.format("%.0f", feet)
        }
    }
}

@Composable
private fun getPaceColor(status: PaceStatus): Color {
    return when (status) {
        is PaceStatus.Ahead -> Color(0xFF4CAF50).copy(alpha = 0.3f)
        is PaceStatus.Behind -> Color(0xFFFF5722).copy(alpha = 0.3f)
        is PaceStatus.OnPace -> MaterialTheme.colorScheme.surfaceVariant
    }
}
