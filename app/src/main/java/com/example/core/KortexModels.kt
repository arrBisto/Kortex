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
    AUTO_AGENT("AUTO AGENT", "AI full-IDE task automation", "AUTONOMOUS", KortexViolet, KortexCyan, Icons.Outlined.SmartToy, hasSubHub = true),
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
    RESEARCH_LAB("RESEARCH LAB", "Web research & skill builder", "LEARN", KortexCyan, KortexAmber, Icons.Outlined.School),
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
    AUTO_AGENT_CONSOLE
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
    KortexRoute.AUTO_AGENT -> listOf(
        SubHubTile("@CMD BUILD", "6/6", "Run 6-gate compile + fuzz verification", KortexCyan, SubScreenTarget.AUTO_AGENT_CONSOLE),
        SubHubTile("@CMD SNAP", "CRC", "Persist BlackBox slot 0 checkpoint", KortexEmerald, SubScreenTarget.AUTO_AGENT_CONSOLE),
        SubHubTile("@CMD SIMHASH", "NEON", "Scan cache for 0.00ms kernel reuse", KortexViolet, SubScreenTarget.AUTO_AGENT_CONSOLE),
        SubHubTile("AGENT CONSOLE", "LIVE", "Autonomous fiber command deck", KortexAmber, SubScreenTarget.AUTO_AGENT_CONSOLE)
    )
    else -> emptyList()
}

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
