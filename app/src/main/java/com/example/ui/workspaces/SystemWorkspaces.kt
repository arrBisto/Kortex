package com.example.ui.workspaces

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.BlackBoxSlot
import com.example.core.KortexUiState
import com.example.core.VaultEntry
import com.example.ui.GlassCard
import com.example.ui.WorkspaceTopBar
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KortexCrimson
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
fun AgentControlScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onRunCommand: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    var cmdText by remember { mutableStateOf("@cmd build") }

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(title = "Autonomous @cmd Agent", badge = "CORDIS", onBack = onBack)
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = cmdText,
                    onValueChange = { cmdText = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelLarge.copy(color = TextPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KortexCyan,
                        unfocusedBorderColor = HairlineBorder,
                        focusedContainerColor = ObsidianSurface,
                        unfocusedContainerColor = ObsidianSurface
                    ),
                    modifier = Modifier.weight(1f).testTag("agent_cmd_input")
                )
                Button(
                    onClick = { onRunCommand(cmdText) },
                    colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid),
                    modifier = Modifier.testTag("agent_run_button")
                ) {
                    Text("EXEC", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("@cmd build", "@cmd snap", "@cmd simhash", "@cmd status").forEach { quick ->
                    Button(
                        onClick = { onRunCommand(quick) },
                        colors = ButtonDefaults.buttonColors(containerColor = KortexCyanGlow, contentColor = KortexCyan),
                        border = BorderStroke(1.dp, KortexCyanBorder),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(quick.removePrefix("@cmd "), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(state.agentLog) { entry ->
                    Surface(color = ObsidianSurface, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, HairlineBorder), modifier = Modifier.fillMaxWidth()) {
                        Text(entry, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = TextSecondary, modifier = Modifier.padding(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ModelManagerScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onToggleModel: (String) -> Unit,
    onRefreshDownloads: () -> Unit,
    onPickedDoc: (String, Long) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            var name = "picked_model.gguf"
            var size = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nIdx >= 0) name = c.getString(nIdx)
                    if (sIdx >= 0) size = c.getLong(sIdx)
                }
            }
            onPickedDoc(name, size)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(title = "GGUF Model Manager", badge = "${state.telemetry.llmActiveRamMb}MB", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                GlassCard(blurDisabled = state.telemetry.blurDisabled, accentBorder = KortexCyanBorder, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ZERO-COPY STORAGE PICKER (SAF)", style = MaterialTheme.typography.labelMedium, color = KortexCyan)
                        Text("Mount .gguf weights without broad storage permissions. Toggle a model to test RamArbiter blur cutoff.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { docPicker.launch(arrayOf("*/*")) },
                                colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid),
                                modifier = Modifier.weight(1f).testTag("mount_gguf_button")
                            ) { Text("PICK .GGUF", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                            Button(
                                onClick = onRefreshDownloads,
                                colors = ButtonDefaults.buttonColors(containerColor = KortexCyanGlow, contentColor = KortexCyan),
                                border = BorderStroke(1.dp, KortexCyanBorder),
                                modifier = Modifier.weight(1f)
                            ) { Text("RESCAN", style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                }
            }
            items(state.models) { model ->
                GlassCard(
                    blurDisabled = state.telemetry.blurDisabled,
                    accentBorder = if (model.loaded) KortexEmerald else HairlineBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(model.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("${model.role} • ${model.quant} • ${model.sizeMb} MB • ${model.tpsEstimate} t/s", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = model.loaded,
                            onCheckedChange = { onToggleModel(model.name) },
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianVoid, checkedTrackColor = KortexCyan)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TerminalPtyScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onSubmit: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    var input by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(title = "Kali proot PTY Shell", badge = "ARM64", onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(state.terminalLines) { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily, color = if (line.startsWith("kortex@")) KortexCyan else TextPrimary)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                placeholder = { Text("help | iridium build | mem | page0", style = MaterialTheme.typography.labelSmall, color = TextMuted) },
                textStyle = MaterialTheme.typography.labelLarge.copy(color = TextPrimary),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = KortexCyan, unfocusedBorderColor = HairlineBorder, focusedContainerColor = ObsidianSurface, unfocusedContainerColor = ObsidianSurface),
                modifier = Modifier.weight(1f).testTag("terminal_input")
            )
            Button(
                onClick = { onSubmit(input); input = "" },
                colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid),
                modifier = Modifier.testTag("terminal_send_button")
            ) {
                Text("RUN", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun Page0BlueprintScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onUpdateRegister: (Int, Float) -> Unit
) {
    BackHandler(onBack = onBack)
    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(title = "Page 0 Blueprint", badge = "REG x28", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                GlassCard(blurDisabled = state.telemetry.blurDisabled, accentBorder = KortexCyanBorder, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "4 KB cache-locked page pinned in ARM64 callee-saved register x28. Sliders update the 144Hz Physics Sandbox in real time.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            items(state.page0Registers) { reg ->
                val range = when (reg.name) {
                    "dt_fixed" -> 0.002f..0.032f
                    "gravity_y" -> -25f..25f
                    "drag_coeff" -> 0.90f..0.999f
                    "well_strength" -> 20f..400f
                    else -> 40f..260f
                }
                GlassCard(blurDisabled = state.telemetry.blurDisabled, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("[x28, #${reg.offsetBytes}] ${reg.name} (${reg.typeName})", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Text("%.3f".format(reg.value), style = MaterialTheme.typography.labelLarge, color = KortexCyan)
                        }
                        Slider(
                            value = reg.value.coerceIn(range.start, range.endInclusive),
                            onValueChange = { onUpdateRegister(reg.offsetBytes, it) },
                            valueRange = range,
                            colors = SliderDefaults.colors(thumbColor = KortexCyan, activeTrackColor = KortexCyan, inactiveTrackColor = HairlineBorder)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SecretVaultScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onStore: (String, String, String) -> Unit,
    onDelete: (String) -> Unit,
    onToggleReveal: (VaultEntry) -> Unit
) {
    BackHandler(onBack = onBack)
    var alias by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(title = "Secret Vault (TEE)", badge = "AES-256", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                GlassCard(blurDisabled = state.telemetry.blurDisabled, accentBorder = KortexCyanBorder, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Hardware Android Keystore AES-256-GCM blind handles (@sec:<alias>). Raw secrets never enter prompt contexts.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        OutlinedTextField(
                            value = alias,
                            onValueChange = { alias = it },
                            label = { Text("Alias (e.g. github_pat)", style = MaterialTheme.typography.labelSmall) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = KortexCyan, unfocusedBorderColor = HairlineBorder),
                            modifier = Modifier.fillMaxWidth().testTag("vault_alias_input")
                        )
                        OutlinedTextField(
                            value = secret,
                            onValueChange = { secret = it },
                            label = { Text("Secret Value", style = MaterialTheme.typography.labelSmall) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = KortexCyan, unfocusedBorderColor = HairlineBorder),
                            modifier = Modifier.fillMaxWidth().testTag("vault_secret_input")
                        )
                        Button(
                            onClick = { onStore(alias, secret, "AGENT_TOOL"); alias = ""; secret = "" },
                            colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid),
                            modifier = Modifier.fillMaxWidth().testTag("vault_seal_button")
                        ) {
                            Text("SEAL WITH ANDROID KEYSTORE", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            if (state.vaultEntries.isEmpty()) {
                item {
                    Text("No sealed @sec: handles yet. Add one above to encrypt it into app-private Keystore storage.", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                }
            } else {
                items(state.vaultEntries) { entry ->
                    val preview = state.vaultPreviewMap[entry.alias]
                    GlassCard(blurDisabled = state.telemetry.blurDisabled, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.blindHandle, style = MaterialTheme.typography.labelLarge, color = KortexCyan)
                                Text(preview ?: "${entry.scope} • AES-256-GCM sealed", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            IconButton(onClick = { onToggleReveal(entry) }) {
                                Icon(
                                    imageVector = if (preview != null) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = "Toggle preview",
                                    tint = KortexCyan
                                )
                            }
                            IconButton(onClick = { onDelete(entry.alias) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete secret", tint = KortexCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BlackBoxScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onSaveSlot: (Int, String) -> Unit,
    onRestoreSlot: (BlackBoxSlot) -> Unit
) {
    BackHandler(onBack = onBack)
    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(title = "BlackBox Recorder", badge = "4-SLOT", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.blackBoxSlots) { slot ->
                GlassCard(
                    blurDisabled = state.telemetry.blurDisabled,
                    accentBorder = if (slot.healthy) HairlineBorder else KortexCrimson,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("SLOT #${slot.slotIndex} • ${slot.label}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("CRC ${slot.checksumHex}", style = MaterialTheme.typography.labelSmall, color = if (slot.healthy) KortexEmerald else KortexCrimson)
                        }
                        Text("${slot.payloadBytes} bytes • ${if (slot.healthy) "VERIFIED" else "CORRUPT"}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onSaveSlot(slot.slotIndex, "MANUAL SNAP #${slot.slotIndex}") },
                                colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid),
                                modifier = Modifier.weight(1f)
                            ) { Text("CAPTURE", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                            Button(
                                onClick = { onRestoreSlot(slot) },
                                enabled = slot.payloadBytes > 0 && slot.healthy,
                                colors = ButtonDefaults.buttonColors(containerColor = KortexCyanGlow, contentColor = KortexCyan),
                                border = BorderStroke(1.dp, KortexCyanBorder),
                                modifier = Modifier.weight(1f)
                            ) { Text("RESTORE", style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                }
            }
        }
    }
}
