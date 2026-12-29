package com.example.core

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.KortexAmber
import com.example.ui.theme.KortexCyan
import com.example.ui.theme.KortexEmerald
import com.example.ui.theme.KortexMagenta
import com.example.ui.theme.KortexViolet

enum class KortexRoute(
    val title: String,
    val subtitle: String,
    val statusBadge: String,
    val accentColor: Color,
    val secondaryAccent: Color,
    val icon: ImageVector,
    val hasSubHub: Boolean = false,
    val isDashed: Boolean = false
) {
    AI_CHAT("AI CHAT", "Chat, vision & voice assistant", "ONLINE", KortexCyan, KortexEmerald, Icons.Outlined.Forum),
    POLYGLOT_EDITOR("POLYGLOT IDE", "Code editor, converter & AST", "HUB", KortexEmerald, KortexCyan, Icons.Outlined.Code, hasSubHub = true),
    CUSTOM_BOTS("CUSTOM BOTS", "Create & run specialized AI bots", "BUILDER", KortexViolet, KortexCyan, Icons.Outlined.SmartToy, hasSubHub = true),
    LOCAL_MODELS("LOCAL MODELS", "Manage Download/ offline AI", "GGUF", KortexAmber, KortexMagenta, Icons.Outlined.Storage),
    COMPILER_ASM("COMPILER & ASM", "6-Gate prover & disassembly", "ARM64", KortexMagenta, KortexViolet, Icons.Outlined.Memory),
    KALI_TERMINAL("KALI TERMINAL", "Rootless Kali shell & tools", "LINUX", KortexCyan, KortexViolet, Icons.Outlined.Terminal),
    MATHS_LAB("MATHS LAB", "Calculus, physics & equations", "SOLVER", KortexEmerald, KortexAmber, Icons.Outlined.Functions),
    GOTCHAS("GOTCHAS", "Auto-learned error prevention", "GUARD", KortexAmber, KortexCyan, Icons.Outlined.BugReport),
    MEMORY_RAG("MEMORY RAG", "Project & code search vault", "NEON", KortexViolet, KortexEmerald, Icons.Outlined.Psychology),
    BLUEPRINT("BLUEPRINT", "Live specs & task checklist", "TASKS", KortexCyan, KortexEmerald, Icons.Outlined.DataObject),
    RE_LAB("RE LAB", "Unpack apps, games & GGUF", "REVERSE", KortexMagenta, KortexAmber, Icons.Outlined.AutoFixHigh, hasSubHub = true),
    LIVE_SANDBOX("LIVE SANDBOX", "Run games & Wasm previews", "144HZ", KortexEmerald, KortexViolet, Icons.Outlined.Speed),
    AI_BROWSER("AI BROWSER", "Ad-free web & doc scraper", "ADBLOCK", KortexViolet, KortexMagenta, Icons.Outlined.Language),
    RESEARCH_LAB("RESEARCH LAB", "Web research & skill builder", "LEARN", KortexCyan, KortexAmber, Icons.Outlined.School, hasSubHub = true),
    VAULT_SAFETY("VAULT & SAFETY", "API key vault & crash rollback", "ENCRYPT", KortexAmber, KortexEmerald, Icons.Outlined.Lock),
    SKILLS_PLUGINS("SKILLS & PLUGINS", "Cordis extensions & SKILL.md", "CORDIS", KortexEmerald, KortexCyan, Icons.Outlined.Extension),
    ADD_PLUGIN("+ ADD PLUGIN", "Register Cordis extension", "CUSTOM", KortexCyan, KortexViolet, Icons.Outlined.AddBox, isDashed = true)
}

enum class SubScreenTarget {
    IDE_CODE_EDITOR,
    IDE_CONVERTER,
    IDE_AST_GRAPH,
    IDE_PROJECT_FILES,
    RE_PROBE,
    RE_CRAFT_CLONER,
    RE_MODEL_FORGE,
    RE_SILICON_DIFF,
    BOT_CREATE,
    BOT_MY_BOTS,
    BOT_TEMPLATES,
    BOT_LIVE_LOGS,
    RESEARCH_SUBJECT,
    RESEARCH_SKILL_FORGE,
    RESEARCH_KNOWLEDGE_VAULT,
    RESEARCH_VERSION_WATCHDOG
}

data class SubHubTile(
    val label: String,
    val badge: String,
    val detail: String,
    val accent: Color,
    val target: SubScreenTarget,
    val presetIr: String? = null
)

fun subHubTilesFor(route: KortexRoute): List<SubHubTile> = when (route) {
    KortexRoute.POLYGLOT_EDITOR -> listOf(
        SubHubTile("CODE EDITOR", "VSCODE", "Write & edit code with syntax & symbol bar", KortexCyan, SubScreenTarget.IDE_CODE_EDITOR),
        SubHubTile("CONVERT TO IRIDIUM", "LIFT", "Translate Python, C++, JS or ASM into .ir", KortexEmerald, SubScreenTarget.IDE_CONVERTER),
        SubHubTile("AST & CALL GRAPH", "TREE", "Inspect parsed functions & memory tables", KortexViolet, SubScreenTarget.IDE_AST_GRAPH),
        SubHubTile("PROJECT FILES", "STORAGE", "Browse, create or import phone folders", KortexAmber, SubScreenTarget.IDE_PROJECT_FILES)
    )
    KortexRoute.RE_LAB -> listOf(
        SubHubTile("BINARY & APK PROBE", "REA", "Inspect ELF, APK, Unity IL2CPP & GGUF headers", KortexCyan, SubScreenTarget.RE_PROBE),
        SubHubTile("CLEAN-ROOM CLONER", "CRAFT", "Study -> Build -> Check -> Ready reconstruction", KortexEmerald, SubScreenTarget.RE_CRAFT_CLONER),
        SubHubTile("AI MODEL FORGE", "GGUF->IR", "Fuse RMSNorm, Q4_K & SwiGLU into .irb", KortexMagenta, SubScreenTarget.RE_MODEL_FORGE, IridiumEngine.MODEL_FORGE_KERNEL_IR),
        SubHubTile("SILICON LIFT & DIFF", "VERIFY", "64-vector differential fuzz & parity audit", KortexAmber, SubScreenTarget.RE_SILICON_DIFF)
    )
    KortexRoute.CUSTOM_BOTS -> listOf(
        SubHubTile("+ CREATE NEW BOT", "FORGE", "Define a custom bot's goal, persona & skills", KortexCyan, SubScreenTarget.BOT_CREATE),
        SubHubTile("MY BOTS", "ACTIVE", "Launch, pause or edit your saved bots", KortexEmerald, SubScreenTarget.BOT_MY_BOTS),
        SubHubTile("BOT TEMPLATES", "PRESETS", "1-tap Game Optimizer, Repo Watcher & RE bots", KortexViolet, SubScreenTarget.BOT_TEMPLATES),
        SubHubTile("LIVE BOT LOGS", "TRACE", "Inspect background bot runs & token usage", KortexAmber, SubScreenTarget.BOT_LIVE_LOGS)
    )
    KortexRoute.RESEARCH_LAB -> listOf(
        SubHubTile("RESEARCH SUBJECT", "QUERY", "Enter any topic for AI web research & scraping", KortexCyan, SubScreenTarget.RESEARCH_SUBJECT),
        SubHubTile("SKILL & TOOL FORGE", "SYNTH", "Turn researched topics into SKILL.md & .irb tools", KortexEmerald, SubScreenTarget.RESEARCH_SKILL_FORGE),
        SubHubTile("KNOWLEDGE VAULT", "MMAP", "Browse researched.mmap & IRIDIUM ISA specs", KortexViolet, SubScreenTarget.RESEARCH_KNOWLEDGE_VAULT),
        SubHubTile("VERSION WATCHDOG", "SYNC", "Check latest updates for your stack & libraries", KortexAmber, SubScreenTarget.RESEARCH_VERSION_WATCHDOG)
    )
    else -> emptyList()
}

data class ResearchToolLog(
    val id: String,
    val step: Int,
    val tool: String,
    val detail: String,
    val isWarning: Boolean = false
)

data class ResearchBrief(
    val id: String,
    val subject: String,
    val sourceUrl: String,
    val summaryMarkdown: String,
    val keyFindings: List<String>,
    val suggestedIrKernel: String,
    val xxh3Hex: String,
    val updatedAtLabel: String,
    val isLiveWeb: Boolean = false,
    val savedToVault: Boolean = false,
    val forgedSkillName: String? = null
)

data class ForgedSkillArtifact(
    val id: String,
    val briefId: String,
    val title: String,
    val skillFileName: String,
    val markdownContent: String,
    val irKernelSource: String,
    val irbBytes: Int,
    val gatesPassed: Boolean,
    val createdAtLabel: String
)

data class UpstreamDependencyStatus(
    val id: String,
    val name: String,
    val repo: String,
    val localVersion: String,
    val latestVersion: String,
    val status: String,
    val checkedAtLabel: String,
    val notes: String
)

data class CustomBotItem(
    val id: String,
    val name: String,
    val goal: String,
    val triggerMode: String,
    val skills: Set<String>,
    val isActive: Boolean = true,
    val lastRunStatus: String = "IDLE",
    val tokensUsed: Int = 0
)

data class BotLogEntry(
    val id: String,
    val botName: String,
    val summary: String,
    val tokens: Int,
    val timestampLabel: String,
    val success: Boolean = true
)

val AvailableBotSkills = listOf(
    "Compiler",
    "Browser Scraper",
    "Kali Terminal",
    "Maths Lab",
    "Git Push"
)

val BotTriggerModes = listOf("Manual", "On File Save", "Scheduled")

val DefaultBotTemplates = listOf(
    CustomBotItem(
        id = "tpl_game_opt",
        name = "Game Optimizer",
        goal = "Profile 144Hz SoA loops, enforce @stream @unroll 4, and replace slow sqrt with Newton-Raphson vrsqrt~.",
        triggerMode = "On File Save",
        skills = setOf("Compiler", "Maths Lab"),
        lastRunStatus = "TEMPLATE"
    ),
    CustomBotItem(
        id = "tpl_repo_watch",
        name = "Repo Watcher",
        goal = "Monitor upstream specs & commits, scrape docs cleanly, and prepare verified patches for git sync.",
        triggerMode = "Scheduled",
        skills = setOf("Browser Scraper", "Git Push"),
        lastRunStatus = "TEMPLATE"
    ),
    CustomBotItem(
        id = "tpl_re_lifter",
        name = "RE & GGUF Lifter",
        goal = "Inspect ELF/APK/GGUF headers in Kali verifierd, lift hot math kernels to .ir, and run 64-vector fuzz checks.",
        triggerMode = "Manual",
        skills = setOf("Compiler", "Kali Terminal"),
        lastRunStatus = "TEMPLATE"
    ),
    CustomBotItem(
        id = "tpl_math_audit",
        name = "Maths & Unit Auditor",
        goal = "Audit SI dimensional exponents, simplify calculus expressions, and emit 1-cycle trig LUT tables.",
        triggerMode = "On File Save",
        skills = setOf("Maths Lab", "Compiler"),
        lastRunStatus = "TEMPLATE"
    )
)

data class CordisPluginItem(
    val id: String,
    val name: String,
    val category: String,
    val enabled: Boolean,
    val summary: String
)

data class GotchaItem(
    val id: String,
    val code: String,
    val rule: String,
    val hits: Int,
    val severity: String
)

data class Page0Register(
    val offsetBytes: Int,
    val name: String,
    val typeName: String,
    val value: Float
)

data class ModelSpecItem(
    val name: String,
    val role: String,
    val quant: String,
    val sizeMb: Int,
    val loaded: Boolean,
    val tpsEstimate: Float
)

object AdBlockEngine {
    private val blockedHosts = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "google-analytics.com",
        "googletagmanager.com",
        "adservice.google.com",
        "facebook.net",
        "connect.facebook.net",
        "analytics.tiktok.com",
        "ads.twitter.com",
        "scorecardresearch.com",
        "taboola.com",
        "outbrain.com",
        "adnxs.com",
        "criteo.com"
    )

    fun shouldBlock(url: String): Boolean {
        val host = runCatching { android.net.Uri.parse(url).host?.lowercase().orEmpty() }.getOrDefault("")
        if (host.isEmpty()) return false
        return blockedHosts.any { host == it || host.endsWith(".$it") }
    }
}
