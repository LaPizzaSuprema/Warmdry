package com.warmdry.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun DisclaimerDialog(
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    var acceptedTerms by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { /* No dismissible */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer
            )
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Icon
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.error
                )

                // Title
                Text(
                    "⚠️ ADVERTENCIA IMPORTANTE ⚠️",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )

                Divider(color = MaterialTheme.colorScheme.error.copy(alpha = 0.5f))

                // Warning text
                Text(
                    buildString {
                        appendLine("Warmdry genera calor intensivo en tu dispositivo para ayudar a evaporar agua.")
                        appendLine()
                        appendLine("⚠️ RIESGOS:")
                        appendLine()
                        appendLine("• Puede causar sobrecalentamiento del dispositivo")
                        appendLine("• Puede reducir la vida útil de la batería")
                        appendLine("• Puede dañar componentes internos si se usa excesivamente")
                        appendLine("• Puede desencadenar protecciones térmicas del sistema")
                        appendLine("• No sustituye el secado profesional")
                        appendLine()
                        appendLine("⚠️ IMPORTANTE:")
                        appendLine()
                        appendLine("• Usa esta app SOLO en emergencias")
                        appendLine("• No dejes el dispositivo desatendido mientras está activa")
                        appendLine("• Si el dispositivo se calienta excesivamente, detén la app inmediatamente")
                        appendLine("• Esta app NO garantiza que tu dispositivo se seque completamente")
                        appendLine()
                        appendLine("📜 DISCLAIMER LEGAL:")
                        appendLine()
                        append("El desarrollador NO se hace responsable por daños al hardware, pérdida de datos, o cualquier otro daño directo o indirecto causado por el uso de esta aplicación. Usas esta app bajo tu propio riesgo.")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Start,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )

                Divider(color = MaterialTheme.colorScheme.error.copy(alpha = 0.5f))

                // Checkbox
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    Checkbox(
                        checked = acceptedTerms,
                        onCheckedChange = { acceptedTerms = it },
                        colors = CheckboxDefaults.colors(
                            checkmarkColor = MaterialTheme.colorScheme.onError
                        )
                    )
                    Text(
                        "He leído y acepto todos los riesgos mencionados",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                // Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDecline,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Cancelar")
                    }

                    FilledTonalButton(
                        onClick = onAccept,
                        modifier = Modifier.weight(1f),
                        enabled = acceptedTerms,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text("Aceptar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
