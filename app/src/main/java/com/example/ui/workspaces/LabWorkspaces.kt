package com.example.ui.workspaces

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.AdBlockEngine
import com.example.core.IridiumEngine
import com.example.core.KortexUiState
import com.example.ui.GlassCard
import com.example.ui.WorkspaceTopBar
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KortexAmber
import com.example.ui.theme.KortexCyan
import com.example.ui.theme.KortexCyanBorder
import com.example.ui.theme.KortexCyanGlow
import com.example.ui.theme.KortexEmerald
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.ByteArrayInputStream

@Composable
fun SymMathLabScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onExprChange: (String) -> Unit,
    lutProvider: (String) -> List<Pair<String, String>>
) {
    BackHandler(onBack = onBack)
    var lutFn by remember { mutableStateOf("sin") }
    val lut = remember(lutFn) { lutProvider(lutFn) }
    val res = state.symMathResult

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(title = "SymMath & LUT Lab", badge = "MPFR", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                OutlinedTextField(
                    value = state.symMathExpr,
                    onValueChange = onExprChange,
                    label = { Text("Polynomial f(x)", style = MaterialTheme.typography.labelSmall) },
                    textStyle = MaterialTheme.typography.labelLarge.copy(color = TextPrimary),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = KortexCyan, unfocusedBorderColor = HairlineBorder, focusedContainerColor = ObsidianSurface, unfocusedContainerColor = ObsidianSurface),
                    modifier = Modifier.fillMaxWidth().testTag("symmath_input")
                )
            }
            item {
                GlassCard(blurDisabled = state.telemetry.blurDisabled, accentBorder = KortexCyanBorder, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("f(x)   = ${res.simplified}", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Text("f'(x)  = ${res.derivative}", style = MaterialTheme.typography.labelLarge, color = KortexCyan)
                        Text("SI     = ${res.siUnitTag}", style = MaterialTheme.typography.labelSmall, color = KortexEmerald)
                        Text("Drift  = ${res.mpfrDrift}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("IRIDIUM: ${res.iridiumHint}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("sin", "cos", "exp").forEach { fn ->
                        Button(
                            onClick = { lutFn = fn },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (lutFn == fn) KortexCyan else KortexCyanGlow,
                                contentColor = if (lutFn == fn) ObsidianVoid else KortexCyan
                            ),
                            modifier = Modifier.weight(1f)
                        ) { Text("$fn LUT", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                    }
                }
            }
            item {
                GlassCard(blurDisabled = state.telemetry.blurDisabled, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("COMPILE-TIME 1-CYCLE LDR LUT ($lutFn)", style = MaterialTheme.typography.labelMedium, color = KortexCyan)
                        lut.forEach { (x, y) ->
                            Text("  $lutFn($x) = $y", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GotchasScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onAddGotcha: (String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    var code by remember { mutableStateOf("") }
    var rule by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(title = "Universal Gotchas DB", badge = "${state.gotchas.size}", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                GlassCard(blurDisabled = state.telemetry.blurDisabled, accentBorder = KortexCyanBorder, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code (e.g. ERR_ALIGN_FAULT)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = rule, onValueChange = { rule = it }, label = { Text("Permanent prevention rule") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = { onAddGotcha(code, rule); code = ""; rule = "" },
                            colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("ADD_GOTCHA", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                    }
                }
            }
            items(state.gotchas) { g ->
                GlassCard(blurDisabled = state.telemetry.blurDisabled, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${g.id} • ${g.code}", style = MaterialTheme.typography.labelLarge, color = KortexAmber)
                            Text("${g.severity} • ${g.hits}x", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Text(g.rule, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun HippocampusScreen(
    state: KortexUiState,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val a = state.compileArtifact
    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(title = "Hippocampus Memory", badge = "NEON", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                GlassCard(blurDisabled = state.telemetry.blurDisabled, accentBorder = KortexCyanBorder, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("CONTENT-ADDRESSED SIMHASH256 INDEX", style = MaterialTheme.typography.labelMedium, color = KortexCyan)
                        Text("Active Entries: ${state.simHashEntries} verified kernel(s)", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        Text("Latest Hash: ${a?.simHashHex ?: "none"}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = TextSecondary)
                        Text("Lookup Instruction: ARM64 veorq_u8 + vcntq_u8 (< 40 ns)", style = MaterialTheme.typography.labelSmall, color = KortexEmerald)
                    }
                }
            }
            item {
                GlassCard(blurDisabled = state.telemetry.blurDisabled, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("MEMORY PARTITIONS (sparse mmap)", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        listOf(
                            "iridium_cache.sim" to "256 slots • 48B SimHashEntry",
                            "iridium_cache.mmap" to "Executable .irb machine word pool",
                            "blackbox_ring.mmap" to "4x 64KB msync crash-safe slots",
                            "gotchas.db" to "${state.gotchas.size} permanent survival rules"
                        ).forEach { (name, desc) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(name, style = MaterialTheme.typography.labelLarge.copy(color = KortexCyan))
                                Text(desc, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReModelForgeScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onProbeSample: (String) -> Unit,
    onLoadForgeKernel: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(title = "RE Lab & Model Forge", badge = "REA", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                GlassCard(blurDisabled = state.telemetry.blurDisabled, accentBorder = KortexCyanBorder, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("MAGIC & ENTROPY PROBE (rust-craft bridge)", style = MaterialTheme.typography.labelMedium, color = KortexCyan)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("ELF", "GGUF", "APK", "WASM").forEach { kind ->
                                Surface(
                                    color = KortexCyanGlow,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, KortexCyanBorder),
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { onProbeSample(kind) }
                                ) {
                                    Text(kind, style = MaterialTheme.typography.labelMedium, color = KortexCyan, modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp))
                                }
                            }
                        }
                        Text(state.lastProbeReport, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = TextSecondary)
                    }
                }
            }
            item {
                GlassCard(blurDisabled = state.telemetry.blurDisabled, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("MODEL FORGE: GGUF -> FUSED .IRB", style = MaterialTheme.typography.labelMedium, color = KortexEmerald)
                        Text("Fuses RMSNorm + Q4_K Dequant (bfx) + @mat4 MatMul + SwiGLU into a single register-resident NEON pass.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Button(
                            onClick = { onLoadForgeKernel(IridiumEngine.MODEL_FORGE_KERNEL_IR) },
                            colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("LOAD & COMPILE FUSED KERNEL", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AdBlockBrowserScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onBlockedTracker: () -> Unit
) {
    BackHandler(onBack = onBack)
    var urlInput by remember { mutableStateOf("https://developer.android.com/compose") }
    var activeUrl by remember { mutableStateOf("https://developer.android.com/compose") }

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(title = "Ad-Blocked AI Browser", badge = "${state.blockedTrackers} BLK", onBack = onBack)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.labelLarge.copy(color = TextPrimary),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = KortexCyan, unfocusedBorderColor = HairlineBorder, focusedContainerColor = ObsidianSurface, unfocusedContainerColor = ObsidianSurface),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    activeUrl = if (urlInput.startsWith("https://")) urlInput else "https://${urlInput.removePrefix("http://")}"
                },
                colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid)
            ) { Text("GO", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
        }
        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                            val reqUrl = request?.url?.toString().orEmpty()
                            if (AdBlockEngine.shouldBlock(reqUrl)) {
                                view?.post { onBlockedTracker() }
                                return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                            }
                            return super.shouldInterceptRequest(view, request)
                        }
                    }
                    loadUrl(activeUrl)
                }
            },
            update = { webView ->
                if (webView.url != activeUrl) webView.loadUrl(activeUrl)
            }
        )
    }
}

@Composable
fun KnowledgeVaultScreen(
    state: KortexUiState,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val isaEntries = listOf(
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
    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(title = "Knowledge & ISA Vault", badge = "ECC", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text("IRIDIUM ARM64 NEON ENCODING REFERENCE", style = MaterialTheme.typography.labelMedium, color = KortexCyan)
                Spacer(modifier = Modifier.height(4.dp))
            }
            items(isaEntries) { (op, enc) ->
                GlassCard(blurDisabled = state.telemetry.blurDisabled, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(op, style = MaterialTheme.typography.labelLarge, color = KortexCyan)
                        Text(enc, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = TextSecondary)
                    }
                }
            }
        }
    }
}
