package com.example.core

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.ui.graphics.vector.ImageVector

enum class KortexRoute(
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val hasSubHub: Boolean = false
) {
    POLYGLOT_EDITOR("Polyglot IDE", ".ir / .irx / C++ / Kotlin", "SSA", Icons.Outlined.Code, hasSubHub = true),
    AGENT_CONTROL("Agent @cmd", "Autonomous Fiber Control", "AUT", Icons.Outlined.SmartToy, hasSubHub = true),
    MODEL_MANAGER("Models .gguf", "7B + 0.5B Speculative", "LLM", Icons.Outlined.Storage),
    ARM64_DISASM("ARM64 Disasm", "Live .irb Hex & NEON", "ISA", Icons.Outlined.Memory),
    TERMINAL_PTY("Kali PTY", "Rootless proot Shell", "SH", Icons.Outlined.Terminal),
    SYMMATH_LAB("SymMath Lab", "Calculus & SI Unit Gate", "CAS", Icons.Outlined.Functions),
    GOTCHAS("Gotchas DB", "ADD_GOTCHA Tripwire", "ERR", Icons.Outlined.BugReport),
    HIPPOCAMPUS("Hippocampus", "SimHash256 + MiniLM RAG", "MEM", Icons.Outlined.Psychology),
    PAGE0_BLUEPRINT("Page 0", "x28 Pinned Global State", "x28", Icons.Outlined.DataObject),
    RE_MODEL_FORGE("RE + Forge", "REA / Craft / GGUF->.irb", "REV", Icons.Outlined.AutoFixHigh, hasSubHub = true),
    SANDBOX_144("144Hz Sandbox", "NEON Physics & Wasm", "GPU", Icons.Outlined.Speed),
    ADBLOCK_BROWSER("AI Browser", "Zero-Tracker WebView", "NET", Icons.Outlined.Language),
    KNOWLEDGE_VAULT("Knowledge", "ECC SKILL.md Vault", "RAG", Icons.Outlined.VerifiedUser, hasSubHub = true),
    SECRET_VAULT("Secret Vault", "Keystore AES-256 @sec:", "TEE", Icons.Outlined.Lock),
    BLACKBOX("BlackBox", "4-Slot msync Recorder", "REC", Icons.Outlined.History)
}

data class SubHubTile(
    val label: String,
    val detail: String,
    val metric: String,
    val presetIr: String? = null
)

fun subHubTilesFor(route: KortexRoute): List<SubHubTile> = when (route) {
    KortexRoute.POLYGLOT_EDITOR -> listOf(
        SubHubTile("NEON Physics (.ir)", "4-wide vfma particle step kernel", "88B", IridiumEngine.DEFAULT_PHYSICS_IR),
        SubHubTile("Model Forge Kernel", "Fused Q4_K RMSNorm + SwiGLU", "64B", IridiumEngine.MODEL_FORGE_KERNEL_IR),
        SubHubTile("Branchless Select", "Zero-stall BSL mask clamp", "44B", IridiumEngine.BRANCHLESS_SELECT_IR),
        SubHubTile("Open Full Editor", "Launch live .ir compiler & prover", "LIVE")
    )
    KortexRoute.AGENT_CONTROL -> listOf(
        SubHubTile("@cmd build", "Run 6-gate compile + fuzz suite", "6/6"),
        SubHubTile("@cmd snap", "Persist BlackBox slot 0 checkpoint", "CRC"),
        SubHubTile("@cmd simhash", "Scan cache for 0.00ms reuse", "NEON"),
        SubHubTile("Open Agent Console", "Autonomous fiber command deck", "LIVE")
    )
    KortexRoute.RE_MODEL_FORGE -> listOf(
        SubHubTile("REA Binary Probe", "ELF / APK / GGUF / WASM magic", "READ"),
        SubHubTile("Craft Study Loop", "Study -> Build -> Check -> Ready", "RUST"),
        SubHubTile("GGUF Kernel Fuse", "RMSNorm + Q4_K bfx + SwiGLU", "2-5x"),
        SubHubTile("Open RE + Forge", "Inspect buffer & emit .ir kernel", "LIVE")
    )
    KortexRoute.KNOWLEDGE_VAULT -> listOf(
        SubHubTile("ECC SKILL.md Index", "On-demand workflow partitions", "MMAP"),
        SubHubTile("AgentShield Rules", "Pre-flight safety & policy scan", "SEC"),
        SubHubTile("IRIDIUM ISA Ref", "28-opcode NEON/Wasm mapping", "ISA"),
        SubHubTile("Open Knowledge Lab", "Browse & query indexed vaults", "LIVE")
    )
    else -> emptyList()
}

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
