package com.example.core

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.Forum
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
    val hasSubHub: Boolean = false
) {
    AI_CHAT("AI CHAT", "Gemma-4 & Qwen2.5", "ONLINE", KortexCyan, KortexEmerald, Icons.Outlined.Forum),
    POLYGLOT_EDITOR("POLYGLOT IDE", "VS Code Mobile", "VSCODE", KortexEmerald, KortexCyan, Icons.Outlined.Code),
    AGENT_CONTROL("AGENT @CMD", "Fiber Control", "CORDIS", KortexViolet, KortexCyan, Icons.Outlined.SmartToy, hasSubHub = true),
    MODEL_MANAGER("MODELS .GGUF", "7B + 0.5B Draft", "Q4_K", KortexAmber, KortexMagenta, Icons.Outlined.Storage),
    ARM64_DISASM("ARM64 DISASM", "Live .irb Hex", "NEON", KortexMagenta, KortexViolet, Icons.Outlined.Memory),
    TERMINAL_PTY("KALI PTY", "Rootless proot", "SHELL", KortexCyan, KortexViolet, Icons.Outlined.Terminal),
    SYMMATH_LAB("SYMMATH LAB", "Calculus + LUT", "MPFR", KortexEmerald, KortexAmber, Icons.Outlined.Functions),
    GOTCHAS("GOTCHAS DB", "ADD_GOTCHA", "RULES", KortexAmber, KortexCyan, Icons.Outlined.BugReport),
    HIPPOCAMPUS("HIPPOCAMPUS", "SimHash256 RAG", "MEM", KortexViolet, KortexEmerald, Icons.Outlined.Psychology),
    PAGE0_BLUEPRINT("PAGE 0", "x28 Globals", "X28", KortexCyan, KortexEmerald, Icons.Outlined.DataObject),
    RE_MODEL_FORGE("RE + FORGE", "REA / Craft", "REV", KortexMagenta, KortexAmber, Icons.Outlined.AutoFixHigh, hasSubHub = true),
    SANDBOX_144("144HZ SANDBOX", "NEON Physics", "GPU", KortexEmerald, KortexViolet, Icons.Outlined.Speed),
    ADBLOCK_BROWSER("AI BROWSER", "Zero-Tracker", "CLEAN", KortexViolet, KortexMagenta, Icons.Outlined.Language),
    SECRET_VAULT("SECRET VAULT", "Keystore TEE", "AES256", KortexAmber, KortexEmerald, Icons.Outlined.Lock),
    BLACKBOX("BLACKBOX", "4-Slot msync", "RING", KortexMagenta, KortexCyan, Icons.Outlined.History)
}

data class SubHubTile(
    val label: String,
    val detail: String,
    val metric: String,
    val presetIr: String? = null
)

fun subHubTilesFor(route: KortexRoute): List<SubHubTile> = when (route) {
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
