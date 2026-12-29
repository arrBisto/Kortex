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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import com.example.core.KortexUiState
import com.example.core.ResearchBrief
import com.example.ui.GlassCard
import com.example.ui.WorkspaceTopBar
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KortexAmber
import com.example.ui.theme.KortexCyan
import com.example.ui.theme.KortexCyanGlow
import com.example.ui.theme.KortexEmerald
import com.example.ui.theme.KortexViolet
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val IridiumIsaReference = listOf(
    "vload" to "LD1 {Vt.4S}, [Xn]  • 0x4C407800",
    "vstore" to "ST1 {Vt.4S}, [Xn]  • 0x4C007800",
    "p0_ld" to "LDR Xt, [x28,#imm] • 0xF9400380 (1 cyc)",
    "vadd" to "FADD Vd.4S,Vn,Vm   • 0x4E20D400",
    "vmul" to "FMUL Vd.4S,Vn,Vm   • 0x6E20DC00",
    "vfma" to "FMLA Vd.4S,Vn,Vm   • 0x4E20CC00 (1 cyc)",
    "vrsqrt~" to "FRSQRTE + FRSQRTS  • 0x6EA1D800 (3 cyc)",
    "vsplat" to "DUP Vd.4S, Vn.S[0] • 0x4E040400",
    "sel" to "BSL Vd.16B,Vn,Vm   • 0x6E601C00 (0 stall)",
    "ret" to "RET (X30)          • 0xD65F03C0"
)

@Composable
private fun ResearchGlassCard(
    accent: Color,
    blurDisabled: Boolean,
    content: @Composable () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        blurDisabled = blurDisabled,
        accentBorder = accent.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            content()
        }
    }
}

/**
 * Tile 1: Autonomous Research Console (RESEARCH SUBJECT [QUERY]).
 * Single imePadding() discipline: outer root handles IME insets; do not add imePadding() here.
 */
@Composable
fun ResearchSubjectScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onStartResearch: (query: String, autoBuildSkill: Boolean) -> Unit,
    onSaveToVault: (ResearchBrief) -> Unit,
    onForgeBrief: (ResearchBrief) -> Unit
) {
    BackHandler(onBack = onBack)
    var query by remember { mutableStateOf("") }
    var autoBuildSkill by remember { mutableStateOf(false) }

    val quickTopics = listOf("ARM Neon", "llama.cpp", "SymEngine", "WebAssembly SIMD")
    val activeBrief = state.activeResearchBrief

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(
            title = "RESEARCH SUBJECT",
            badge = "QUERY",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ResearchGlassCard(accent = KortexCyan, blurDisabled = state.telemetry.blurDisabled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Language, contentDescription = "Research topic or URL", tint = KortexCyan, modifier = Modifier.size(18.dp))
                        Text(
                            text = "AUTONOMOUS RESEARCH CONSOLE",
                            style = MaterialTheme.typography.labelLarge,
                            color = KortexCyan
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Subject, framework, or documentation URL") },
                        placeholder = { Text("e.g. ARM Neon or https://developer.android.com/compose") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = KortexCyan,
                            unfocusedBorderColor = HairlineBorder,
                            focusedContainerColor = ObsidianVoid,
                            unfocusedContainerColor = ObsidianVoid,
                            cursorColor = KortexCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("research_query_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickTopics.forEach { topic ->
                            Surface(
                                color = ObsidianVoid,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.8.dp, HairlineBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { query = topic }
                            ) {
                                Text(
                                    text = topic,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Auto-Build Skill & .ir Kernel when done",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = autoBuildSkill,
                            onCheckedChange = { autoBuildSkill = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianVoid,
                                checkedTrackColor = KortexEmerald,
                                uncheckedThumbColor = TextMuted,
                                uncheckedTrackColor = ObsidianVoid
                            ),
                            modifier = Modifier.testTag("research_auto_build_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (query.isNotBlank() && !state.isResearching) {
                                onStartResearch(query.trim(), autoBuildSkill)
                            }
                        },
                        enabled = query.isNotBlank() && !state.isResearching,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KortexCyan,
                            contentColor = ObsidianVoid,
                            disabledContainerColor = ObsidianSurface,
                            disabledContentColor = TextMuted
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("start_research_button")
                    ) {
                        if (state.isResearching) {
                            CircularProgressIndicator(
                                color = KortexCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("RESEARCHING...", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        } else {
                            Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("START RESEARCH", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            if (state.researchLogs.isNotEmpty()) {
                item {
                    ResearchGlassCard(accent = KortexEmerald, blurDisabled = state.telemetry.blurDisabled) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Terminal, contentDescription = "Tool execution feed", tint = KortexEmerald, modifier = Modifier.size(18.dp))
                            Text(
                                text = "LIVE TOOL EXECUTION FEED",
                                style = MaterialTheme.typography.labelLarge,
                                color = KortexEmerald
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.researchLogs.forEach { log ->
                                val tone = if (log.isWarning) KortexAmber else KortexEmerald
                                Surface(
                                    color = ObsidianVoid,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(0.8.dp, tone.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "[${log.step}]",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = tone
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = log.tool,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = log.detail,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 9.5.sp
                                                ),
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (activeBrief != null) {
                item {
                    ResearchGlassCard(accent = KortexViolet, blurDisabled = state.telemetry.blurDisabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SYNTHESIZED TECHNICAL BRIEF",
                                style = MaterialTheme.typography.labelLarge,
                                color = KortexViolet,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = (if (activeBrief.isLiveWeb) KortexEmerald else KortexAmber).copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.8.dp, if (activeBrief.isLiveWeb) KortexEmerald else KortexAmber)
                            ) {
                                Text(
                                    text = if (activeBrief.isLiveWeb) "LIVE WEB" else "OFFLINE BRIEF",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                    color = if (activeBrief.isLiveWeb) KortexEmerald else KortexAmber,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = activeBrief.subject,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = "XXH3 ${activeBrief.xxh3Hex} • ${activeBrief.updatedAtLabel}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp),
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = activeBrief.summaryMarkdown,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.5.sp,
                                lineHeight = 15.sp
                            ),
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSaveToVault(activeBrief) },
                                border = BorderStroke(1.dp, if (activeBrief.savedToVault) KortexEmerald else KortexCyan),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("save_research_vault_button")
                            ) {
                                Icon(
                                    imageVector = if (activeBrief.savedToVault) Icons.Outlined.BookmarkAdded else Icons.Outlined.Save,
                                    contentDescription = "Save to Knowledge Vault",
                                    tint = if (activeBrief.savedToVault) KortexEmerald else KortexCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (activeBrief.savedToVault) "SAVED" else "SAVE TO VAULT",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (activeBrief.savedToVault) KortexEmerald else KortexCyan,
                                    maxLines = 1
                                )
                            }
                            Button(
                                onClick = { onForgeBrief(activeBrief) },
                                colors = ButtonDefaults.buttonColors(containerColor = KortexEmerald, contentColor = ObsidianVoid),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("forge_skill_from_brief_button")
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = "Forge skill and IR", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "FORGE SKILL/.IR",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tile 2: SKILL & TOOL FORGE ([SYNTH]).
 */
@Composable
fun SkillToolForgeScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onForgeBrief: (ResearchBrief) -> Unit,
    onOpenKernelInIde: (String) -> Unit,
    onJumpToResearch: () -> Unit
) {
    BackHandler(onBack = onBack)
    val candidates = remember(state.researchedBriefs, state.activeResearchBrief) {
        buildList {
            state.activeResearchBrief?.let { add(it) }
            state.researchedBriefs.forEach { b -> if (none { it.id == b.id }) add(b) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(
            title = "SKILL & TOOL FORGE",
            badge = "SYNTH",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Convert researched briefs into verified ECC SKILL.md cards (ecc_skills.mmap) and compiled .irb helper kernels.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            if (candidates.isEmpty()) {
                item {
                    ResearchGlassCard(accent = KortexCyan, blurDisabled = state.telemetry.blurDisabled) {
                        Text("No research briefs available yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Run a query in RESEARCH SUBJECT first to synthesize a brief you can forge into a skill and .irb tool.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onJumpToResearch,
                            colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("OPEN RESEARCH SUBJECT", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            } else {
                item {
                    Text("SOURCE RESEARCH BRIEFS", style = MaterialTheme.typography.labelMedium, color = KortexCyan)
                }
                items(candidates, key = { it.id }) { brief ->
                    ResearchGlassCard(accent = KortexCyan, blurDisabled = state.telemetry.blurDisabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(brief.subject, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                Text("XXH3 ${brief.xxh3Hex.take(12)} • ${brief.updatedAtLabel}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = TextMuted)
                            }
                            if (brief.forgedSkillName != null) {
                                Surface(
                                    color = KortexEmerald.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(0.8.dp, KortexEmerald)
                                ) {
                                    Text("FORGED", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold), color = KortexEmerald, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { onForgeBrief(brief) },
                            colors = ButtonDefaults.buttonColors(containerColor = KortexEmerald, contentColor = ObsidianVoid),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("synthesize_skill_${brief.id}")
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SYNTHESIZE SKILL.MD + COMPILE .IRB", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            if (state.forgedSkills.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("FORGED ARTIFACTS (ecc_skills.mmap)", style = MaterialTheme.typography.labelMedium, color = KortexEmerald)
                }
                items(state.forgedSkills, key = { it.id }) { sk ->
                    ResearchGlassCard(accent = KortexEmerald, blurDisabled = state.telemetry.blurDisabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(sk.skillFileName, style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold), color = KortexEmerald, modifier = Modifier.weight(1f))
                            Text(
                                text = "${sk.irbBytes}B .irb • ${if (sk.gatesPassed) "6/6 PASS" else "CHECK"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp),
                                color = if (sk.gatesPassed) KortexCyan else KortexAmber
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = ObsidianVoid,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.8.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = sk.markdownContent,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.5.sp, lineHeight = 14.sp),
                                color = TextSecondary,
                                maxLines = 10,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onOpenKernelInIde(sk.irKernelSource) },
                            border = BorderStroke(1.dp, KortexCyan),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Code, contentDescription = "Open in IDE", tint = KortexCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("OPEN .IR KERNEL IN IDE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = KortexCyan)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tile 3: KNOWLEDGE VAULT ([MMAP]).
 * Houses researched.mmap entries (with search & XXH3 timestamps) alongside the IRIDIUM ISA encoding reference.
 */
@Composable
fun ResearchKnowledgeVaultScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onForgeBrief: (ResearchBrief) -> Unit
) {
    BackHandler(onBack = onBack)
    var search by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf("ALL") }

    val q = search.trim().lowercase()
    val filteredBriefs = remember(state.researchedBriefs, q) {
        if (q.isEmpty()) state.researchedBriefs
        else state.researchedBriefs.filter {
            it.subject.lowercase().contains(q) ||
                it.summaryMarkdown.lowercase().contains(q) ||
                it.xxh3Hex.lowercase().contains(q)
        }
    }
    val filteredIsa = remember(q) {
        if (q.isEmpty()) IridiumIsaReference
        else IridiumIsaReference.filter { it.first.lowercase().contains(q) || it.second.lowercase().contains(q) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(
            title = "KNOWLEDGE VAULT",
            badge = "MMAP",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Search vault", tint = KortexViolet) },
                placeholder = { Text("Filter researched.mmap, XXH3 hash, or ISA opcode...") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KortexViolet,
                    unfocusedBorderColor = HairlineBorder,
                    focusedContainerColor = ObsidianSurface,
                    unfocusedContainerColor = ObsidianSurface,
                    cursorColor = KortexViolet
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("knowledge_vault_search")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL", "RESEARCHED.MMAP", "IRIDIUM ISA").forEach { tab ->
                    val selected = filterTab == tab
                    Surface(
                        color = if (selected) KortexViolet.copy(alpha = 0.22f) else ObsidianVoid,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) KortexViolet else HairlineBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { filterTab = tab }
                    ) {
                        Text(
                            text = tab,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal),
                            color = if (selected) KortexViolet else TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filterTab == "ALL" || filterTab == "RESEARCHED.MMAP") {
                item {
                    Text(
                        text = "RESEARCHED.MMAP (${filteredBriefs.size} entries)",
                        style = MaterialTheme.typography.labelMedium,
                        color = KortexCyan
                    )
                }
                if (filteredBriefs.isEmpty()) {
                    item {
                        ResearchGlassCard(accent = KortexCyan, blurDisabled = state.telemetry.blurDisabled) {
                            Text(
                                text = "No saved research entries match your filter. Use RESEARCH SUBJECT to scrape and save topics into researched.mmap.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    items(filteredBriefs, key = { it.id }) { brief ->
                        ResearchGlassCard(accent = KortexCyan, blurDisabled = state.telemetry.blurDisabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(brief.subject, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary, modifier = Modifier.weight(1f))
                                Text(
                                    text = "XXH3 ${brief.xxh3Hex.take(8)} • ${brief.updatedAtLabel}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 8.5.sp),
                                    color = KortexEmerald
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = brief.keyFindings.firstOrNull() ?: brief.summaryMarkdown,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { onForgeBrief(brief) },
                                border = BorderStroke(1.dp, KortexEmerald),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = "Forge skill", tint = KortexEmerald, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("FORGE INTO SKILL / .IR", style = MaterialTheme.typography.labelSmall, color = KortexEmerald)
                            }
                        }
                    }
                }
            }

            if (filterTab == "ALL" || filterTab == "IRIDIUM ISA") {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "IRIDIUM ARM64 NEON ENCODING REFERENCE",
                        style = MaterialTheme.typography.labelMedium,
                        color = KortexViolet
                    )
                }
                items(filteredIsa, key = { it.first }) { (op, enc) ->
                    GlassCard(blurDisabled = state.telemetry.blurDisabled, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.Memory, contentDescription = op, tint = KortexCyan, modifier = Modifier.size(16.dp))
                                Text(op, style = MaterialTheme.typography.labelLarge, color = KortexCyan)
                            }
                            Text(enc, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tile 4: VERSION WATCHDOG ([SYNC]).
 * Checks upstream GitHub releases/tags and refreshes local cheat sheet.
 */
@Composable
fun VersionWatchdogScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(
            title = "VERSION WATCHDOG",
            badge = "SYNC",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ResearchGlassCard(accent = KortexAmber, blurDisabled = state.telemetry.blurDisabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("UPSTREAM RELEASE CHECKER", style = MaterialTheme.typography.labelLarge, color = KortexAmber)
                            Text(
                                text = "Refreshes local version_cheatsheet.md from GitHub releases/tags when online.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(KortexAmber.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Sync, contentDescription = "Version Watchdog", tint = KortexAmber, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onCheckUpdates,
                        enabled = !state.isCheckingVersions,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KortexAmber,
                            contentColor = ObsidianVoid,
                            disabledContainerColor = ObsidianSurface,
                            disabledContentColor = TextMuted
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("watchdog_check_updates_button")
                    ) {
                        if (state.isCheckingVersions) {
                            CircularProgressIndicator(color = KortexAmber, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("SYNCING UPSTREAM...", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        } else {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CHECK ALL UPDATES", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            items(state.watchdogDeps, key = { it.id }) { dep ->
                val accent = when (dep.status) {
                    "UP TO DATE" -> KortexEmerald
                    "UPDATE AVAIL" -> KortexCyan
                    "CACHED" -> KortexAmber
                    else -> TextMuted
                }
                ResearchGlassCard(accent = accent, blurDisabled = state.telemetry.blurDisabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dep.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                            Text(dep.repo, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = TextMuted)
                        }
                        Surface(
                            color = accent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.8.dp, accent)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (dep.status == "UP TO DATE") {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(11.dp))
                                } else if (dep.status == "CACHED") {
                                    Icon(Icons.Outlined.Warning, contentDescription = null, tint = accent, modifier = Modifier.size(11.dp))
                                }
                                Text(
                                    text = dep.status,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                    color = accent
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Local: ${dep.localVersion}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = TextSecondary
                        )
                        Text(
                            text = "Latest: ${dep.latestVersion}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                            color = accent
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${dep.notes} • Checked: ${dep.checkedAtLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}
