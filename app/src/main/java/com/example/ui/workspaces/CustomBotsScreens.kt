package com.example.ui.workspaces

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AvailableBotSkills
import com.example.core.BlackBoxSlot
import com.example.core.BotTriggerModes
import com.example.core.CustomBotItem
import com.example.core.DefaultBotTemplates
import com.example.core.KortexUiState
import com.example.ui.GlassCard
import com.example.ui.WorkspaceTopBar
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KortexAmber
import com.example.ui.theme.KortexCrimson
import com.example.ui.theme.KortexCyan
import com.example.ui.theme.KortexCyanGlow
import com.example.ui.theme.KortexEmerald
import com.example.ui.theme.KortexViolet
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun BotBuilderScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onSaveBot: (name: String, goal: String, triggerMode: String, skills: Set<String>, existingId: String?) -> Unit
) {
    BackHandler(onBack = onBack)
    val editing = state.editingBot

    var name by remember(editing?.id) { mutableStateOf(editing?.name ?: "") }
    var goal by remember(editing?.id) { mutableStateOf(editing?.goal ?: "") }
    var triggerMode by remember(editing?.id) { mutableStateOf(editing?.triggerMode ?: BotTriggerModes.first()) }
    var selectedSkills by remember(editing?.id) { mutableStateOf(editing?.skills ?: setOf("Compiler")) }

    val canSave = name.isNotBlank() && goal.isNotBlank()

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(
            title = if (editing != null) "EDIT BOT" else "CREATE NEW BOT",
            badge = "FORGE",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BotGlassCard(accent = KortexCyan, blurDisabled = state.telemetry.blurDisabled) {
                Text(
                    text = "BOT IDENTITY",
                    style = MaterialTheme.typography.labelLarge,
                    color = KortexCyan
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Bot Name (e.g., NEON Loop Auditor)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KortexCyan,
                        unfocusedBorderColor = HairlineBorder,
                        focusedContainerColor = ObsidianVoid,
                        unfocusedContainerColor = ObsidianVoid,
                        cursorColor = KortexCyan
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bot_name_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = goal,
                    onValueChange = { goal = it },
                    label = { Text("System Goal / Instructions") },
                    placeholder = { Text("Describe what this autonomous Cordis fiber should inspect, build, or automate...") },
                    minLines = 3,
                    maxLines = 6,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KortexCyan,
                        unfocusedBorderColor = HairlineBorder,
                        focusedContainerColor = ObsidianVoid,
                        unfocusedContainerColor = ObsidianVoid,
                        cursorColor = KortexCyan
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bot_goal_input")
                )
            }

            BotGlassCard(accent = KortexViolet, blurDisabled = state.telemetry.blurDisabled) {
                Text(
                    text = "TRIGGER MODE",
                    style = MaterialTheme.typography.labelLarge,
                    color = KortexViolet
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BotTriggerModes.forEach { mode ->
                        val selected = mode == triggerMode
                        Surface(
                            color = if (selected) KortexViolet.copy(alpha = 0.22f) else ObsidianVoid,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, if (selected) KortexViolet else HairlineBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { triggerMode = mode }
                                .testTag("bot_trigger_${mode.lowercase().replace(' ', '_')}")
                        ) {
                            Text(
                                text = mode,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) KortexViolet else TextSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }

            BotGlassCard(accent = KortexEmerald, blurDisabled = state.telemetry.blurDisabled) {
                Text(
                    text = "CORDIS SKILLS & TOOLS",
                    style = MaterialTheme.typography.labelLarge,
                    color = KortexEmerald
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Toggle capabilities attached to this bot's SKILL.md fiber.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AvailableBotSkills.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { skill ->
                                val active = skill in selectedSkills
                                Surface(
                                    color = if (active) KortexEmerald.copy(alpha = 0.16f) else ObsidianVoid,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.2.dp, if (active) KortexEmerald else HairlineBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            selectedSkills = if (active) selectedSkills - skill else selectedSkills + skill
                                        }
                                        .testTag("bot_skill_${skill.lowercase().replace(' ', '_')}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (active) Icons.Outlined.CheckCircle else Icons.Outlined.Add,
                                            contentDescription = skill,
                                            tint = if (active) KortexEmerald else TextMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = skill,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (active) KortexEmerald else TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (canSave) {
                        onSaveBot(name.trim(), goal.trim(), triggerMode, selectedSkills, editing?.id)
                    }
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = KortexCyan,
                    contentColor = ObsidianVoid,
                    disabledContainerColor = ObsidianSurface,
                    disabledContentColor = TextMuted
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("bot_save_button")
            ) {
                Icon(Icons.Outlined.SmartToy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (editing != null) "UPDATE FIBER + SKILL.MD" else "SAVE AS CORDIS FIBER + SKILL.MD",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }

            Text(
                text = "Saved locally to files/kortex_bots/<slug>_SKILL.md",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun MyBotsScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onRunNow: (String) -> Unit,
    onToggleActive: (String) -> Unit,
    onEditBot: (CustomBotItem) -> Unit,
    onCreateNew: () -> Unit,
    onBrowseTemplates: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(
            title = "MY BOTS",
            badge = "${state.customBots.count { it.isActive }} ACTIVE",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = onCreateNew,
                    modifier = Modifier.testTag("my_bots_create_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Create new bot", tint = KortexCyan)
                }
            }
        )

        if (state.customBots.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                BotGlassCard(accent = KortexCyan, blurDisabled = state.telemetry.blurDisabled) {
                    Text("No custom bots saved yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Build a specialized Cordis fiber bot or clone a ready-made preset from Templates.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onCreateNew,
                            colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("CREATE BOT", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        OutlinedButton(
                            onClick = onBrowseTemplates,
                            border = BorderStroke(1.dp, KortexViolet),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("TEMPLATES", style = MaterialTheme.typography.labelMedium, color = KortexViolet)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.customBots, key = { it.id }) { bot ->
                    val accent = if (bot.isActive) KortexEmerald else KortexAmber
                    BotGlassCard(accent = accent, blurDisabled = state.telemetry.blurDisabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = bot.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        color = accent.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(0.8.dp, accent)
                                    ) {
                                        Text(
                                            text = if (bot.isActive) bot.lastRunStatus else "PAUSED",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${bot.triggerMode} • ${bot.tokensUsed} tokens",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = TextMuted
                                )
                            }
                            Switch(
                                checked = bot.isActive,
                                onCheckedChange = { onToggleActive(bot.id) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianVoid,
                                    checkedTrackColor = KortexEmerald,
                                    uncheckedThumbColor = TextMuted,
                                    uncheckedTrackColor = ObsidianVoid
                                ),
                                modifier = Modifier.testTag("bot_toggle_${bot.id}")
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = bot.goal,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            bot.skills.forEach { skill ->
                                Surface(
                                    color = KortexCyanGlow,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(0.8.dp, KortexCyan.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = skill,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = KortexCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onRunNow(bot.id) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = KortexEmerald,
                                    contentColor = ObsidianVoid
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("bot_run_${bot.id}")
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = "Run bot now", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("RUN NOW", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }

                            OutlinedButton(
                                onClick = { onToggleActive(bot.id) },
                                border = BorderStroke(1.dp, KortexAmber),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (bot.isActive) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                    contentDescription = if (bot.isActive) "Pause bot" else "Resume bot",
                                    tint = KortexAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (bot.isActive) "PAUSE" else "RESUME", style = MaterialTheme.typography.labelSmall, color = KortexAmber)
                            }

                            IconButton(
                                onClick = { onEditBot(bot) },
                                modifier = Modifier.testTag("bot_edit_${bot.id}")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit ${bot.name}", tint = KortexCyan)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BotTemplatesScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onCloneTemplate: (CustomBotItem) -> Unit
) {
    BackHandler(onBack = onBack)

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(
            title = "BOT TEMPLATES",
            badge = "PRESETS",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "1-tap specialist bots tailored for IRIDIUM, Kali verifierd, and local GGUF workflows.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            items(DefaultBotTemplates, key = { it.id }) { tpl ->
                BotGlassCard(accent = KortexViolet, blurDisabled = state.telemetry.blurDisabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = tpl.name, tint = KortexViolet, modifier = Modifier.size(20.dp))
                            Text(
                                text = tpl.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                        }
                        Surface(
                            color = KortexViolet.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.8.dp, KortexViolet)
                        ) {
                            Text(
                                text = tpl.triggerMode.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                color = KortexViolet,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = tpl.goal,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tpl.skills.forEach { skill ->
                            Surface(
                                color = ObsidianVoid,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.8.dp, HairlineBorder)
                            ) {
                                Text(
                                    text = skill,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = KortexCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onCloneTemplate(tpl) },
                        colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("clone_template_${tpl.id}")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CLONE & ACTIVATE", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
fun LiveBotLogsScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onRestoreSlot: (BlackBoxSlot) -> Unit
) {
    BackHandler(onBack = onBack)
    val totalTokens = remember(state.botLogs) { state.botLogs.sumOf { it.tokens } }
    val latestHealthySlot = remember(state.blackBoxSlots) {
        state.blackBoxSlots.firstOrNull { it.healthy && it.sourceSnapshot.isNotEmpty() }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(
            title = "LIVE BOT LOGS",
            badge = "TRACE",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BotGlassCard(accent = KortexAmber, blurDisabled = state.telemetry.blurDisabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("TOKEN TRACE & ROLLBACK", style = MaterialTheme.typography.labelSmall, color = KortexAmber)
                        Text(
                            text = "$totalTokens tokens • ${state.botLogs.size} run(s)",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = TextPrimary
                        )
                    }
                    Button(
                        onClick = { latestHealthySlot?.let(onRestoreSlot) },
                        enabled = latestHealthySlot != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KortexAmber,
                            contentColor = ObsidianVoid,
                            disabledContainerColor = ObsidianSurface,
                            disabledContentColor = TextMuted
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("bot_logs_rollback_button")
                    ) {
                        Icon(Icons.Outlined.Restore, contentDescription = "BlackBox rollback", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ROLLBACK", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.botLogs, key = { it.id }) { entry ->
                val accent = if (entry.success) KortexEmerald else KortexCrimson
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.History, contentDescription = entry.botName, tint = accent, modifier = Modifier.size(18.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = entry.botName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = accent
                                )
                                Text(
                                    text = "${entry.timestampLabel} • ${entry.tokens}t",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp),
                                    color = TextMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = entry.summary,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = TextPrimary,
                                    lineHeight = 16.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BotGlassCard(
    accent: Color,
    blurDisabled: Boolean,
    content: @Composable () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        blurDisabled = blurDisabled,
        accentBorder = accent.copy(alpha = 0.65f)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            content()
        }
    }
}

