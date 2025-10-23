package com.warmdry.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.warmdry.data.SessionState
import com.warmdry.data.WarmDryConfig
import kotlin.math.roundToInt

@Composable
fun ExpertModeScreen(
    config: WarmDryConfig,
    sessionState: SessionState,
    onConfigChange: (WarmDryConfig) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Modo Experto",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Control granular de cada componente",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Live status
        if (sessionState.isRunning) {
            LiveStatusCard(sessionState)
        }

        // CPU Control
        ControlCard(
            title = "CPU Stress",
            icon = Icons.Default.Memory,
            description = "Threads de cálculos intensivos"
        ) {
            SliderControl(
                value = config.cpuThreads.toFloat(),
                onValueChange = { onConfigChange(config.copy(cpuThreads = it.roundToInt())) },
                valueRange = 1f..Runtime.getRuntime().availableProcessors().toFloat(),
                steps = Runtime.getRuntime().availableProcessors() - 2,
                label = "${config.cpuThreads} threads",
                enabled = !sessionState.isRunning
            )
        }

        // GPU Control
        ControlCard(
            title = "GPU Rendering",
            icon = Icons.Default.Videocam,
            description = "Carga de renderizado OpenGL"
        ) {
            SliderControl(
                value = config.gpuLoadPercent.toFloat(),
                onValueChange = { onConfigChange(config.copy(gpuLoadPercent = it.roundToInt())) },
                valueRange = 0f..100f,
                steps = 9,
                label = "${config.gpuLoadPercent}%",
                enabled = !sessionState.isRunning
            )
        }

        // Brightness Control
        ControlCard(
            title = "Brillo de Pantalla",
            icon = Icons.Default.LightMode,
            description = "Nivel de brillo"
        ) {
            SliderControl(
                value = config.brightnessPercent.toFloat(),
                onValueChange = { onConfigChange(config.copy(brightnessPercent = it.roundToInt())) },
                valueRange = 50f..100f,
                steps = 4,
                label = "${config.brightnessPercent}%",
                enabled = !sessionState.isRunning
            )
        }

        // Vibration Control
        ControlCard(
            title = "Vibración",
            icon = Icons.Default.Vibration,
            description = "Motor de vibración continua"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (config.vibrationEnabled) "Activada" else "Desactivada",
                    style = MaterialTheme.typography.bodyLarge
                )
                Switch(
                    checked = config.vibrationEnabled,
                    onCheckedChange = {
                        onConfigChange(config.copy(vibrationEnabled = it))
                    },
                    enabled = !sessionState.isRunning
                )
            }
        }

        // Duration Control
        ControlCard(
            title = "Duración",
            icon = Icons.Default.Timer,
            description = "Tiempo de operación"
        ) {
            SliderControl(
                value = config.durationMinutes.toFloat(),
                onValueChange = { onConfigChange(config.copy(durationMinutes = it.roundToInt())) },
                valueRange = 1f..15f,
                steps = 13,
                label = "${config.durationMinutes} min",
                enabled = !sessionState.isRunning
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Start/Stop Button
        StartStopButton(
            isRunning = sessionState.isRunning,
            onClick = {
                if (sessionState.isRunning) {
                    onStop()
                } else {
                    onStart()
                }
            }
        )
    }
}

@Composable
private fun LiveStatusCard(sessionState: SessionState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatusItem(
                icon = Icons.Default.Whatshot,
                value = "${sessionState.currentTemperature.toInt()}°C",
                label = "Temp"
            )
            StatusItem(
                icon = Icons.Default.Battery6Bar,
                value = "${sessionState.batteryPercent}%",
                label = "Batería"
            )
            StatusItem(
                icon = Icons.Default.Timer,
                value = formatTime(sessionState.timeRemainingSeconds),
                label = "Restante"
            )
        }
    }
}

@Composable
private fun StatusItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun ControlCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun SliderControl(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    label: String,
    enabled: Boolean
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled
        )
    }
}

private fun formatTime(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "%02d:%02d".format(mins, secs)
}
