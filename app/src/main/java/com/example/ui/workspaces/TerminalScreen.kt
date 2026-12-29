package com.example.ui.workspaces

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.KaliBootstrapper
import com.example.core.KaliProfile
import com.example.core.KaliSetupState
import com.example.core.KortexUiState
import com.example.ui.GlassCard
import com.example.ui.WorkspaceTopBar
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KortexAmber
import com.example.ui.theme.KortexCrimson
import com.example.ui.theme.KortexCyan
import com.example.ui.theme.KortexCyanBorder
import com.example.ui.theme.KortexCyanGlow
import com.example.ui.theme.KortexEmerald
import com.example.ui.theme.KortexViolet
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianGlassSolid
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun TerminalScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onSubmit: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bootstrapper = remember(context) { KaliBootstrapper(context) }
    val setupState by bootstrapper.state.collectAsState()

    val archivePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                bootstrapper.runSetup(KaliProfile.OFFLINE_LOCAL, localArchiveUri = uri)
            }
        }
    }

    LaunchedEffect(setupState.isInstalled) {
        if (setupState.isInstalled && !setupState.verifierdRunning) {
            bootstrapper.startVerifierdIfReady()
        }
    }

    if (!setupState.isInstalled) {
        KaliSetupWizard(
            setupState = setupState,
            blurDisabled = state.telemetry.blurDisabled,
            onBack = onBack,
            onSelectProfile = { profile ->
                if (profile == KaliProfile.OFFLINE_LOCAL) {
                    archivePicker.launch(arrayOf("*/*"))
                } else {
                    scope.launch {
                        bootstrapper.runSetup(profile)
                    }
                }
            }
        )
    } else {
        KaliInteractivePty(
            state = state,
            setupState = setupState,
            prootCmd = remember(setupState.isInstalled) { bootstrapper.buildProotLaunchCommand() },
            onBack = onBack,
            onResetWizard = { bootstrapper.resetInstallation() },
            onSubmit = onSubmit
        )
    }
}

@Composable
private fun KaliSetupWizard(
    setupState: KaliSetupState,
    blurDisabled: Boolean,
    onBack: () -> Unit,
    onSelectProfile: (KaliProfile) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(
            title = "KALI SETUP WIZARD",
            badge = if (setupState.isRunning) "STEP ${setupState.stepIndex}/4" else "FIRST RUN",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(
                    blurDisabled = blurDisabled,
                    accentBorder = KortexCyanBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "files/kali-fs/bin/bash NOT DETECTED",
                            style = MaterialTheme.typography.labelLarge,
                            color = KortexCyan
                        )
                        Text(
                            text = "Choose an installation profile to bootstrap rootless proot Kali Linux, configure DNS (1.1.1.1), bind-mount /shared & /mnt/sdcard, and auto-start apocrypha-verifierd.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            if (setupState.isRunning || setupState.statusLogs.isNotEmpty()) {
                item {
                    KaliProgressPanel(setupState = setupState, blurDisabled = blurDisabled)
                }
            }

            item {
                WizardProfileCard(
                    profile = KaliProfile.MINIMAL,
                    accent = KortexCyan,
                    icon = Icons.Outlined.CloudDownload,
                    enabled = !setupState.isRunning,
                    blurDisabled = blurDisabled,
                    tag = "kali_card_minimal",
                    onClick = { onSelectProfile(KaliProfile.MINIMAL) }
                )
            }
            item {
                WizardProfileCard(
                    profile = KaliProfile.FULL,
                    accent = KortexViolet,
                    icon = Icons.Outlined.Terminal,
                    enabled = !setupState.isRunning,
                    blurDisabled = blurDisabled,
                    tag = "kali_card_full",
                    onClick = { onSelectProfile(KaliProfile.FULL) }
                )
            }
            item {
                WizardProfileCard(
                    profile = KaliProfile.OFFLINE_LOCAL,
                    accent = KortexEmerald,
                    icon = Icons.Outlined.FolderZip,
                    enabled = !setupState.isRunning,
                    blurDisabled = blurDisabled,
                    tag = "kali_card_offline",
                    onClick = { onSelectProfile(KaliProfile.OFFLINE_LOCAL) }
                )
            }

            if (setupState.errorMessage != null) {
                item {
                    Surface(
                        color = KortexCrimson.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, KortexCrimson),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("BOOTSTRAP ERROR", style = MaterialTheme.typography.labelLarge, color = KortexCrimson)
                            Text(setupState.errorMessage, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text("Tip: Select Card 3 (Import Local Archive) to install offline from Download/.", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardProfileCard(
    profile: KaliProfile,
    accent: Color,
    icon: ImageVector,
    enabled: Boolean,
    blurDisabled: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.45f))),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag),
        color = if (blurDisabled) ObsidianGlassSolid else ObsidianGlass,
        shape = shape
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = profile.title, tint = accent, modifier = Modifier.size(28.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = profile.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Surface(
                        color = accent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = profile.sizeBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = profile.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun KaliProgressPanel(
    setupState: KaliSetupState,
    blurDisabled: Boolean
) {
    val pct = (setupState.progress * 100f).toInt().coerceIn(0, 100)
    GlassCard(
        blurDisabled = blurDisabled,
        accentBorder = KortexCyan,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "INSTALLING: ${setupState.selectedProfile?.title ?: "KALI"}",
                    style = MaterialTheme.typography.labelLarge,
                    color = KortexCyan
                )
                Text(
                    text = "$pct% • ${"%.1f".format(setupState.speedMbPerSec)} MB/s",
                    style = MaterialTheme.typography.labelMedium,
                    color = KortexEmerald
                )
            }
            LinearProgressIndicator(
                progress = { setupState.progress.coerceIn(0f, 1f) },
                color = KortexCyan,
                trackColor = HairlineBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            if (setupState.downloadedMb > 0f) {
                Text(
                    text = "Staged: ${"%.1f".format(setupState.downloadedMb)} MB",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                setupState.statusLogs.takeLast(6).forEach { log ->
                    Text(
                        text = log,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp
                        ),
                        color = if (log.startsWith("[ERROR]")) KortexCrimson else TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun KaliInteractivePty(
    state: KortexUiState,
    setupState: KaliSetupState,
    prootCmd: String,
    onBack: () -> Unit,
    onResetWizard: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(state.terminalLines.size) {
        if (state.terminalLines.isNotEmpty()) {
            listState.animateScrollToItem(state.terminalLines.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(
            title = "KALI TERMINAL",
            badge = if (setupState.verifierdRunning) "VERIFIERD" else "PROOT",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = onResetWizard,
                    modifier = Modifier.testTag("kali_reset_wizard_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Open Kali Setup Wizard",
                        tint = KortexAmber
                    )
                }
            }
        )

        Surface(
            color = ObsidianSurface,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                Text(
                    text = "DNS: 1.1.1.1  •  /shared bound  •  /mnt/sdcard bound  •  apocrypha-verifierd ACTIVE",
                    style = MaterialTheme.typography.labelSmall.copy(color = KortexEmerald)
                )
                Text(
                    text = prootCmd.take(86) + "...",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.5.sp,
                        color = TextMuted
                    ),
                    maxLines = 1
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(state.terminalLines) { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.5.sp,
                        color = if (line.startsWith("kortex@")) KortexCyan else TextPrimary
                    )
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianVoid)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                placeholder = {
                    Text(
                        "help | iridium build | mem | page0",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                },
                textStyle = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = TextPrimary
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KortexCyan,
                    unfocusedBorderColor = HairlineBorder,
                    focusedContainerColor = ObsidianSurface,
                    unfocusedContainerColor = ObsidianSurface,
                    cursorColor = KortexCyan
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("terminal_input")
            )
            Button(
                onClick = {
                    if (input.isNotBlank()) {
                        onSubmit(input)
                        input = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid),
                modifier = Modifier.testTag("terminal_send_button")
            ) {
                Text("RUN", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}
