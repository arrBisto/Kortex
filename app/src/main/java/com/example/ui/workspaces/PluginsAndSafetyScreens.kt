package com.example.ui.workspaces

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.BlackBoxSlot
import com.example.core.KortexUiState
import com.example.core.VaultEntry
import com.example.ui.GlassCard
import com.example.ui.WorkspaceTopBar
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.KortexCyan
import com.example.ui.theme.KortexCyanBorder
import com.example.ui.theme.KortexCyanGlow
import com.example.ui.theme.KortexEmerald
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SkillsPluginsScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onTogglePlugin: (String) -> Unit,
    onOpenAddPlugin: () -> Unit
) {
    BackHandler(onBack = onBack)
    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(
            title = "Skills & Plugins",
            badge = "CORDIS",
            onBack = onBack,
            trailing = {
                Button(
                    onClick = onOpenAddPlugin,
                    colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("+ ADD", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        )
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.plugins, key = { it.id }) { plugin ->
                GlassCard(
                    blurDisabled = state.telemetry.blurDisabled,
                    accentBorder = if (plugin.enabled) KortexCyanBorder else HairlineBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${plugin.name} [${plugin.category}]", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(plugin.summary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Switch(
                            checked = plugin.enabled,
                            onCheckedChange = { onTogglePlugin(plugin.id) },
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianVoid, checkedTrackColor = KortexEmerald)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddPluginDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("SKILL.md") }
    var summary by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("+ ADD CORDIS PLUGIN", style = MaterialTheme.typography.titleLarge, color = KortexCyan) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Plugin or skill name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = KortexCyan, unfocusedBorderColor = HairlineBorder)
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (SKILL.md / WASM / PROBE)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = KortexCyan, unfocusedBorderColor = HairlineBorder)
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Short description") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = KortexCyan, unfocusedBorderColor = HairlineBorder)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        name.ifBlank { "Custom Extension" },
                        category.ifBlank { "SKILL.md" },
                        summary.ifBlank { "User-registered Cordis extension." }
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid)
            ) {
                Text("REGISTER", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
        }
    )
}

@Composable
fun VaultSafetyScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onStoreSecret: (String, String, String) -> Unit,
    onDeleteSecret: (String) -> Unit,
    onToggleReveal: (VaultEntry) -> Unit,
    onSaveSlot: (Int, String) -> Unit,
    onRestoreSlot: (BlackBoxSlot) -> Unit
) {
    BackHandler(onBack = onBack)
    var showBlackBox by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { showBlackBox = false },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (!showBlackBox) KortexCyan else KortexCyanGlow,
                    contentColor = if (!showBlackBox) ObsidianVoid else KortexCyan
                ),
                modifier = Modifier.weight(1f)
            ) { Text("KEY VAULT", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
            Button(
                onClick = { showBlackBox = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (showBlackBox) KortexCyan else KortexCyanGlow,
                    contentColor = if (showBlackBox) ObsidianVoid else KortexCyan
                ),
                modifier = Modifier.weight(1f)
            ) { Text("CRASH ROLLBACK", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
        }
        Spacer(modifier = Modifier.height(2.dp))
        if (!showBlackBox) {
            SecretVaultScreen(
                state = state,
                onBack = onBack,
                onStore = onStoreSecret,
                onDelete = onDeleteSecret,
                onToggleReveal = onToggleReveal
            )
        } else {
            BlackBoxScreen(
                state = state,
                onBack = onBack,
                onSaveSlot = onSaveSlot,
                onRestoreSlot = onRestoreSlot
            )
        }
    }
}
