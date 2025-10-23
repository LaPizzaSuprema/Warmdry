package com.warmdry.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.warmdry.data.WarmDryConfig
import com.warmdry.ui.MainViewModel

enum class AppMode {
    SIMPLE, EXPERT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity

    // State from ViewModel
    val disclaimerAccepted by viewModel.disclaimerAccepted.collectAsStateWithLifecycle()
    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()

    // UI state
    var currentMode by remember { mutableStateOf(AppMode.SIMPLE) }
    var config by remember { mutableStateOf(WarmDryConfig.simplePreset()) }

    // Show disclaimer if not accepted
    if (!disclaimerAccepted) {
        DisclaimerDialog(
            onAccept = { viewModel.acceptDisclaimer() },
            onDecline = { activity?.finish() }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Whatshot,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Warmdry",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    // Mode toggle
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = currentMode == AppMode.SIMPLE,
                            onClick = {
                                currentMode = AppMode.SIMPLE
                                config = WarmDryConfig.simplePreset()
                            },
                            label = { Text("Simple") },
                            leadingIcon = if (currentMode == AppMode.SIMPLE) {
                                { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                            } else null
                        )
                        FilterChip(
                            selected = currentMode == AppMode.EXPERT,
                            onClick = {
                                currentMode = AppMode.EXPERT
                                config = config.copy(isExpertMode = true)
                            },
                            label = { Text("Experto") },
                            leadingIcon = if (currentMode == AppMode.EXPERT) {
                                { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                            } else null
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    ) { padding ->
        AnimatedContent(
            targetState = currentMode,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            label = "mode_transition"
        ) { mode ->
            when (mode) {
                AppMode.SIMPLE -> SimpleModeScreen(
                    config = config,
                    sessionState = sessionState,
                    onConfigChange = { config = it },
                    onStart = { viewModel.startSession(config) },
                    onStop = { viewModel.stopSession() }
                )
                AppMode.EXPERT -> ExpertModeScreen(
                    config = config,
                    sessionState = sessionState,
                    onConfigChange = { config = it },
                    onStart = { viewModel.startSession(config) },
                    onStop = { viewModel.stopSession() }
                )
            }
        }
    }
}
