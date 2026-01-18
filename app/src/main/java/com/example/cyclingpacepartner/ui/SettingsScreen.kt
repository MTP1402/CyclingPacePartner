package com.example.cyclingpacepartner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.cyclingpacepartner.data.model.PaceMode
import com.example.cyclingpacepartner.data.model.UnitSystem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val preferences by viewModel.userPreferences.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Unit System Section
            SettingsSection(title = "Units") {
                UnitSystemSelector(
                    selectedUnit = preferences.unitSystem,
                    onUnitSelected = { viewModel.updateUnitSystem(it) }
                )
            }

            // Auto-Pause Section
            SettingsSection(title = "Auto-Pause") {
                AutoPauseSettings(
                    enabled = preferences.autoPauseEnabled,
                    thresholdMph = preferences.autoPauseThresholdMph,
                    onEnabledChanged = { viewModel.updateAutoPause(it) },
                    onThresholdChanged = { viewModel.updateAutoPause(preferences.autoPauseEnabled, it) }
                )
            }

            // Pace Mode Section
            SettingsSection(title = "Default Pace Mode") {
                PaceModeSelector(
                    selectedMode = preferences.defaultPaceMode,
                    onModeSelected = { viewModel.updateDefaultPaceMode(it) }
                )
            }

            // Pace Targets Section
            SettingsSection(title = "Pace Targets") {
                PaceTargetSettings(
                    targetSpeedMph = preferences.defaultTargetSpeedMph,
                    targetDistanceMiles = preferences.defaultTargetDistanceMiles,
                    targetTimeMinutes = preferences.defaultTargetTimeMinutes,
                    onSpeedChanged = { viewModel.updateTargetSpeed(it) },
                    onDistanceChanged = { viewModel.updateTargetDistance(it) },
                    onTimeChanged = { viewModel.updateTargetTime(it) }
                )
            }

            // Speed Buffer Section
            SettingsSection(title = "Speed Smoothing") {
                SpeedBufferSelector(
                    selectedSeconds = preferences.speedBufferSeconds,
                    onSecondsSelected = { viewModel.updateSpeedBuffer(it) }
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun UnitSystemSelector(
    selectedUnit: UnitSystem,
    onUnitSelected: (UnitSystem) -> Unit
) {
    Column(modifier = Modifier.selectableGroup()) {
        UnitSystem.entries.forEach { unit ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = unit == selectedUnit,
                        onClick = { onUnitSelected(unit) },
                        role = Role.RadioButton
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = unit == selectedUnit,
                    onClick = null
                )
                Column(modifier = Modifier.padding(start = 12.dp)) {
                    Text(
                        text = when (unit) {
                            UnitSystem.IMPERIAL -> "Imperial"
                            UnitSystem.METRIC -> "Metric"
                        },
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = when (unit) {
                            UnitSystem.IMPERIAL -> "Miles, mph"
                            UnitSystem.METRIC -> "Kilometers, km/h"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AutoPauseSettings(
    enabled: Boolean,
    thresholdMph: Float,
    onEnabledChanged: (Boolean) -> Unit,
    onThresholdChanged: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Enable Auto-Pause",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "Pause tracking when speed drops",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onEnabledChanged
            )
        }

        if (enabled) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            var thresholdText by remember(thresholdMph) {
                mutableStateOf(thresholdMph.toString())
            }

            OutlinedTextField(
                value = thresholdText,
                onValueChange = { newValue ->
                    thresholdText = newValue
                    newValue.toFloatOrNull()?.let { onThresholdChanged(it) }
                },
                label = { Text("Threshold Speed (mph)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                supportingText = {
                    Text("Pause when speed drops below this value")
                }
            )
        }
    }
}

@Composable
private fun PaceModeSelector(
    selectedMode: PaceMode,
    onModeSelected: (PaceMode) -> Unit
) {
    Column(modifier = Modifier.selectableGroup()) {
        PaceMode.entries.forEach { mode ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = mode == selectedMode,
                        onClick = { onModeSelected(mode) },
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
                            PaceMode.NONE -> "Track without pace targets"
                            PaceMode.FIXED_SPEED -> "Maintain a target speed (e.g., 15 mph)"
                            PaceMode.TIME_DISTANCE -> "Complete distance in target time"
                            PaceMode.CURRENT_AVERAGE -> "Match your current session average"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedBufferSelector(
    selectedSeconds: Int,
    onSecondsSelected: (Int) -> Unit
) {
    val options = listOf(3, 5, 10)

    Column {
        Text(
            text = "Average speed over time window",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))

        Column(modifier = Modifier.selectableGroup()) {
            options.forEach { seconds ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = seconds == selectedSeconds,
                            onClick = { onSecondsSelected(seconds) },
                            role = Role.RadioButton
                        )
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = seconds == selectedSeconds,
                        onClick = null
                    )
                    Text(
                        text = "$seconds seconds",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PaceTargetSettings(
    targetSpeedMph: Float,
    targetDistanceMiles: Float,
    targetTimeMinutes: Int,
    onSpeedChanged: (Float) -> Unit,
    onDistanceChanged: (Float) -> Unit,
    onTimeChanged: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Target Speed
        var speedText by remember(targetSpeedMph) {
            mutableStateOf(targetSpeedMph.toString())
        }
        OutlinedTextField(
            value = speedText,
            onValueChange = { newValue ->
                speedText = newValue
                newValue.toFloatOrNull()?.let { onSpeedChanged(it) }
            },
            label = { Text("Target Speed (mph)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            supportingText = {
                Text("Used for Fixed Speed mode")
            }
        )

        // Target Distance
        var distanceText by remember(targetDistanceMiles) {
            mutableStateOf(targetDistanceMiles.toString())
        }
        OutlinedTextField(
            value = distanceText,
            onValueChange = { newValue ->
                distanceText = newValue
                newValue.toFloatOrNull()?.let { onDistanceChanged(it) }
            },
            label = { Text("Target Distance (miles)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            supportingText = {
                Text("Used for Time + Distance mode")
            }
        )

        // Target Time
        var timeText by remember(targetTimeMinutes) {
            mutableStateOf(targetTimeMinutes.toString())
        }
        OutlinedTextField(
            value = timeText,
            onValueChange = { newValue ->
                timeText = newValue
                newValue.toIntOrNull()?.let { onTimeChanged(it) }
            },
            label = { Text("Target Time (minutes)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            supportingText = {
                Text("Used for Time + Distance mode")
            }
        )
    }
}
