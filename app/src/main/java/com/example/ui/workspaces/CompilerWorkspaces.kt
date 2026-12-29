package com.example.ui.workspaces

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.IridiumEngine
import com.example.core.KortexUiState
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
import kotlin.math.sqrt
import kotlin.random.Random

@Composable
fun PolyglotEditorScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onSourceChange: (String) -> Unit,
    onCompile: () -> Unit
) {
    BackHandler(onBack = onBack)
    val artifact = state.compileArtifact

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(
            title = "Polyglot IDE (.ir)",
            badge = artifact?.let { "${it.tokenSavingsPct}% TOK↓" } ?: "SSA",
            onBack = onBack,
            trailing = {
                Button(
                    onClick = onCompile,
                    colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("compile_iridium_button")
                ) {
                    Text("BUILD", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PresetPill("physics.ir") { onSourceChange(IridiumEngine.DEFAULT_PHYSICS_IR); onCompile() }
                    PresetPill("forge_q4.ir") { onSourceChange(IridiumEngine.MODEL_FORGE_KERNEL_IR); onCompile() }
                    PresetPill("branchless.ir") { onSourceChange(IridiumEngine.BRANCHLESS_SELECT_IR); onCompile() }
                }
            }
            item {
                OutlinedTextField(
                    value = state.irSource,
                    onValueChange = onSourceChange,
                    textStyle = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        color = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .testTag("iridium_source_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KortexCyan,
                        unfocusedBorderColor = HairlineBorder,
                        focusedContainerColor = ObsidianSurface,
                        unfocusedContainerColor = ObsidianSurface,
                        cursorColor = KortexCyan
                    ),
                    label = { Text("Sigil-Typed Fixed-Arity Polish (.ir)", style = MaterialTheme.typography.labelSmall, color = KortexCyan) }
                )
            }
            if (artifact != null) {
                item {
                    GlassCard(
                        blurDisabled = state.telemetry.blurDisabled,
                        accentBorder = if (artifact.succeeded) KortexCyanBorder else KortexCrimson,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (artifact.succeeded) "BUILD VERIFIED • 6/6 GATES" else "VERIFICATION FAILED",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (artifact.succeeded) KortexEmerald else KortexCrimson
                                )
                                Text(
                                    text = if (artifact.cacheHit) "0.00 ms HIT" else "${artifact.compileMicros} µs",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KortexCyan
                                )
                            }
                            Text(
                                text = "Tokens: ${artifact.irTokens} .ir vs ~${artifact.estimatedCppTokens} C++ (${artifact.tokenSavingsPct}% smaller) • ${artifact.irxBytes.size}B .irx • ${artifact.arm64Words.size * 4}B .irb",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "SimHash256: ${artifact.simHashHex.take(32)}...",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
                if (artifact.tables.isNotEmpty()) {
                    items(artifact.tables) { tbl ->
                        GlassCard(blurDisabled = state.telemetry.blurDisabled, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "TABLE ${tbl.name} (:mmap ${tbl.mmapLabel} :align ${tbl.alignBytes} ${if (tbl.packed) ":pack" else ""})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KortexCyan
                                )
                                Text(
                                    text = "${tbl.bytesPerEntity}B/entity • saved ${tbl.savedPaddingBytes}B padding/entity",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KortexEmerald
                                )
                                tbl.columns.forEach { col ->
                                    Text(
                                        text = "  +${col.bitOffset}b [${col.bitWidth}b] ${col.name}: ${col.typeName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    Text(
                        text = "6-GATE VERIFICATION PIPELINE",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(artifact.gates) { gate ->
                    GlassCard(
                        blurDisabled = state.telemetry.blurDisabled,
                        accentBorder = if (gate.passed) HairlineBorder else KortexCrimson,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "GATE ${gate.gateNumber}: ${gate.title}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                    color = if (gate.passed) TextPrimary else KortexCrimson
                                )
                                Text(
                                    text = gate.detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = if (gate.passed) "PASS" else "FAIL",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (gate.passed) KortexEmerald else KortexCrimson,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetPill(label: String, onClick: () -> Unit) {
    Surface(
        color = KortexCyanGlow,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, KortexCyanBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = KortexCyan,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun Arm64DisasmScreen(
    state: KortexUiState,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val artifact = state.compileArtifact

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(
            title = "ARM64 Disassembly (.irb)",
            badge = artifact?.let { "${it.arm64Words.size * 4}B" } ?: "0B",
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                GlassCard(blurDisabled = state.telemetry.blurDisabled, accentBorder = KortexCyanBorder, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("ZERO-HEADER RAW MACHINE CODE (L1 I-CACHE RESIDENT)", style = MaterialTheme.typography.labelMedium, color = KortexCyan)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "memfd_create() -> W^X (PROT_READ|WRITE -> PROT_READ|EXEC) • x28 pinned @page0",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
            if (artifact != null) {
                items(artifact.arm64Words) { insn ->
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "+%03X  %s".format(insn.offsetBytes, insn.hexWord),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KortexCyan
                                )
                                Text(
                                    text = insn.mnemonic,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = insn.comment,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Sandbox144Screen(
    state: KortexUiState,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val count = state.page0Registers.find { it.name == "particle_count" }?.value?.toInt()?.coerceIn(40, 260) ?: 160
    val gravity = state.page0Registers.find { it.name == "gravity_y" }?.value ?: -9.81f
    val drag = state.page0Registers.find { it.name == "drag_coeff" }?.value?.coerceIn(0.90f, 0.999f) ?: 0.992f
    val dt = state.page0Registers.find { it.name == "dt_fixed" }?.value?.coerceIn(0.002f, 0.032f) ?: 0.008f
    val wellStrength = state.page0Registers.find { it.name == "well_strength" }?.value ?: 180f

    val px = remember(count) { FloatArray(count) { Random.nextFloat() } }
    val py = remember(count) { FloatArray(count) { Random.nextFloat() * 0.65f } }
    val vx = remember(count) { FloatArray(count) { (Random.nextFloat() - 0.5f) * 0.35f } }
    val vy = remember(count) { FloatArray(count) { (Random.nextFloat() - 0.5f) * 0.25f } }

    var wellX by remember { mutableFloatStateOf(0.5f) }
    var wellY by remember { mutableFloatStateOf(0.42f) }
    var wellActive by remember { mutableStateOf(true) }
    var tick by remember { mutableIntStateOf(0) }
    var fps by remember { mutableIntStateOf(60) }
    var lastFrameNanos by remember { mutableLongStateOf(0L) }

    LaunchedEffect(count, gravity, drag, dt, wellStrength) {
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val deltaSec = (frameNanos - lastFrameNanos) / 1_000_000_000f
                    if (deltaSec > 0f) fps = (1f / deltaSec).toInt().coerceIn(1, 240)
                }
                lastFrameNanos = frameNanos
                for (i in 0 until count) {
                    var ax = 0f
                    var ay = -gravity * 0.015f
                    if (wellActive) {
                        val dx = wellX - px[i]
                        val dy = wellY - py[i]
                        val distSq = dx * dx + dy * dy + 0.004f
                        val invDist = 1f / sqrt(distSq)
                        val pull = (wellStrength * 0.0022f) * invDist * invDist
                        ax += dx * invDist * pull
                        ay += dy * invDist * pull
                    }
                    vx[i] = (vx[i] + ax * dt) * drag
                    vy[i] = (vy[i] + ay * dt) * drag
                    px[i] += vx[i] * dt * 8f
                    py[i] += vy[i] * dt * 8f
                    if (px[i] < 0.02f) { px[i] = 0.02f; vx[i] = -vx[i] * 0.85f }
                    if (px[i] > 0.98f) { px[i] = 0.98f; vx[i] = -vx[i] * 0.85f }
                    if (py[i] < 0.02f) { py[i] = 0.02f; vy[i] = -vy[i] * 0.85f }
                    if (py[i] > 0.98f) { py[i] = 0.98f; vy[i] = -vy[i] * 0.85f }
                }
                tick++
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(
            title = "144Hz Physics Sandbox",
            badge = "$fps FPS",
            onBack = onBack
        )
        Text(
            text = "Drag anywhere to steer the @page0 gravity well • $count SoA entities • dt=${"%.3f".format(dt)}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(12.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(ObsidianSurface)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        wellX = (offset.x / size.width).coerceIn(0.05f, 0.95f)
                        wellY = (offset.y / size.height).coerceIn(0.05f, 0.95f)
                        wellActive = true
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        wellX = (change.position.x / size.width).coerceIn(0.05f, 0.95f)
                        wellY = (change.position.y / size.height).coerceIn(0.05f, 0.95f)
                        wellActive = true
                    }
                }
                .testTag("sandbox_canvas")
        ) {
            val frameTick = tick
            if (frameTick >= 0) {
                val wx = wellX * size.width
                val wy = wellY * size.height
                drawCircle(color = KortexCyan.copy(alpha = 0.16f), radius = 44.dp.toPx(), center = Offset(wx, wy))
                drawCircle(color = KortexCyan, radius = 5.dp.toPx(), center = Offset(wx, wy))
                for (i in 0 until count) {
                    val x = px[i] * size.width
                    val y = py[i] * size.height
                    val speed = sqrt(vx[i] * vx[i] + vy[i] * vy[i])
                    val col = if (speed > 0.35f) KortexCyan else if (speed > 0.18f) KortexEmerald else Color(0xFF3E78A8)
                    drawCircle(color = col, radius = (2.2f + (speed * 3f)).coerceAtMost(4.5f).dp.toPx(), center = Offset(x, y))
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { wellActive = !wellActive },
                colors = ButtonDefaults.buttonColors(containerColor = KortexCyanGlow, contentColor = KortexCyan),
                border = BorderStroke(1.dp, KortexCyanBorder),
                modifier = Modifier.weight(1f)
            ) {
                Text(if (wellActive) "WELL: ON" else "WELL: OFF", style = MaterialTheme.typography.labelMedium)
            }
            Button(
                onClick = {
                    for (i in 0 until count) {
                        vx[i] = (Random.nextFloat() - 0.5f) * 0.9f
                        vy[i] = (Random.nextFloat() - 0.5f) * 0.9f
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid),
                modifier = Modifier.weight(1f)
            ) {
                Text("BURST IMPULSE", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}
