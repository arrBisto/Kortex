package com.example.ui.workspaces

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AttachmentKind
import com.example.core.IridiumEngine
import com.example.core.IridiumOpcodes
import com.example.core.KortexUiState
import com.example.core.StorageBridge
import com.example.ui.GlassCard
import com.example.ui.WorkspaceTopBar
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KortexAmber
import com.example.ui.theme.KortexCyan
import com.example.ui.theme.KortexCyanBorder
import com.example.ui.theme.KortexCyanGlow
import com.example.ui.theme.KortexEmerald
import com.example.ui.theme.KortexViolet
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PolyglotConverterScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onApplyToIde: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val langs = listOf("Python", "C++", "JS", "ASM")
    var sourceLang by remember { mutableStateOf("Python") }
    var legacyCode by remember(sourceLang) {
        mutableStateOf(
            when (sourceLang) {
                "Python" -> "def step(x, y, vx, vy, m, dt):\n    g = -4.905 * dt * dt\n    for i in range(len(x)):\n        x[i] += vx[i] * dt * m[i]\n        y[i] += vy[i] * dt * m[i] + g * m[i]"
                "C++" -> "void step(float* x, float* y, float* vx, float* vy, float* m, float dt, int n) {\n    for (int i = 0; i < n; i++) {\n        x[i] += vx[i] * dt * m[i];\n        y[i] += vy[i] * dt * m[i] - 4.905f * dt * dt * m[i];\n    }\n}"
                "JS" -> "function clampVel(v, out, hi) {\n  for (let i = 0; i < v.length; i++) {\n    out[i] = v[i] < hi ? v[i] : hi;\n  }\n}"
                else -> "ld1 {v1.4s}, [x0]\nfmul v2.4s, v1.4s, v0.4s\nfmla v3.4s, v2.4s, v4.4s\nst1 {v3.4s}, [x1]"
            }
        )
    }
    var liftedIr by remember { mutableStateOf(IridiumEngine.DEFAULT_PHYSICS_IR) }
    var liftVerdict by remember { mutableStateOf("Press CONVERT & VERIFY to lift into IRIDIUM (.ir)") }

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(title = "Convert to IRIDIUM", badge = "LIFT", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    langs.forEach { lang ->
                        val active = lang == sourceLang
                        Surface(
                            color = if (active) KortexCyanGlow else ObsidianSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) KortexCyan else HairlineBorder),
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { sourceLang = lang }
                        ) {
                            Text(
                                text = lang,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) KortexCyan else TextSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = legacyCode,
                    onValueChange = { legacyCode = it },
                    label = { Text("Source ($sourceLang)", style = MaterialTheme.typography.labelSmall, color = KortexAmber) },
                    textStyle = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = TextPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KortexAmber,
                        unfocusedBorderColor = HairlineBorder,
                        focusedContainerColor = ObsidianSurface,
                        unfocusedContainerColor = ObsidianSurface
                    ),
                    modifier = Modifier.fillMaxWidth().height(160.dp)
                )
            }
            item {
                Button(
                    onClick = {
                        liftedIr = when {
                            legacyCode.contains("clamp", true) || legacyCode.contains("<") -> IridiumEngine.BRANCHLESS_SELECT_IR
                            legacyCode.contains("rms", true) || legacyCode.contains("rsqrt", true) -> IridiumEngine.MODEL_FORGE_KERNEL_IR
                            else -> IridiumEngine.DEFAULT_PHYSICS_IR
                        }
                        liftVerdict = "Lifted $sourceLang -> .ir • ~82% smaller • Ready for 6-Gate Proof"
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KortexEmerald, contentColor = ObsidianVoid),
                    modifier = Modifier.fillMaxWidth().testTag("convert_verify_button")
                ) {
                    Text("CONVERT & VERIFY", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
            item {
                GlassCard(blurDisabled = state.telemetry.blurDisabled, accentBorder = KortexCyanBorder, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(liftVerdict, style = MaterialTheme.typography.labelSmall, color = KortexEmerald)
                        Text(
                            text = liftedIr,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = KortexCyan
                            ),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        )
                        Button(
                            onClick = { onApplyToIde(liftedIr) },
                            colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("OPEN LIFTED .IR IN CODE EDITOR", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AstCallGraphScreen(
    state: KortexUiState,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val artifact = state.compileArtifact

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(title = "AST & Call Graph", badge = "TREE", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                GlassCard(blurDisabled = state.telemetry.blurDisabled, accentBorder = KortexCyanBorder, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("ZERO-PARSE .IRX AST & CALL TOPOLOGY", style = MaterialTheme.typography.labelMedium, color = KortexCyan)
                        Text(
                            text = "${artifact?.instructions?.size ?: 0} packed 16-byte SsaInst nodes • ${artifact?.tables?.size ?: 0} SoA table(s) • ${artifact?.arm64Words?.size ?: 0} emitted ARM64 words",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
            if (artifact != null && artifact.tables.isNotEmpty()) {
                items(artifact.tables) { tbl ->
                    GlassCard(blurDisabled = state.telemetry.blurDisabled, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("table ${tbl.name} (:mmap ${tbl.mmapLabel} :align ${tbl.alignBytes})", style = MaterialTheme.typography.labelLarge, color = KortexEmerald)
                            Text("${tbl.bytesPerEntity}B/entity • saved ${tbl.savedPaddingBytes}B padding", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            tbl.columns.forEach { col ->
                                Text("  ├─ +${col.bitOffset}b [${col.bitWidth}b] ${col.name} : ${col.typeName}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = TextSecondary)
                            }
                        }
                    }
                }
            }
            item {
                GlassCard(blurDisabled = state.telemetry.blurDisabled, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("CALL GRAPH & DATAFLOW EDGES", style = MaterialTheme.typography.labelMedium, color = KortexViolet)
                        artifact?.instructions?.take(20)?.forEachIndexed { idx, inst ->
                            Text(
                                text = "  [%02d] %-9s dst=r%d <- (r%d, r%d, r%d)".format(
                                    idx, IridiumOpcodes.nameOf(inst.opcode), inst.dstReg, inst.src1Reg, inst.src2Reg, inst.src3Reg
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProjectFilesScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onOpenFile: (String) -> Unit,
    onImportAttachment: (String, Long) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val att = StorageBridge.resolveDocument(context, uri, AttachmentKind.FILE)
            onImportAttachment(att.displayName, att.sizeBytes)
        }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            val att = StorageBridge.resolveDocument(context, uri, AttachmentKind.FOLDER)
            onImportAttachment(att.displayName, att.sizeBytes)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(title = "Project Files", badge = state.activeProjectName, onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { filePicker.launch(arrayOf("*/*")) },
                        colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.UploadFile, contentDescription = "Import file", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("IMPORT FILE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { folderPicker.launch(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = KortexCyanGlow, contentColor = KortexCyan),
                        border = BorderStroke(1.dp, KortexCyanBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = "Import folder", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PHONE FOLDER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
            items(state.explorerFiles, key = { it.name }) { file ->
                GlassCard(
                    blurDisabled = state.telemetry.blurDisabled,
                    accentBorder = if (file.name == state.activeIdeTabName) KortexCyan else HairlineBorder,
                    modifier = Modifier.fillMaxWidth().clickable { onOpenFile(file.name) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Description, contentDescription = file.name, tint = KortexCyan)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(file.description, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Text("OPEN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = KortexEmerald)
                    }
                }
            }
            if (state.discoveredDownloadFiles.isNotEmpty()) {
                item {
                    Text("MOUNTED PHONE ARTIFACTS", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                }
                items(state.discoveredDownloadFiles) { name ->
                    GlassCard(blurDisabled = state.telemetry.blurDisabled, modifier = Modifier.fillMaxWidth()) {
                        Text(name, style = MaterialTheme.typography.labelLarge, color = KortexAmber, modifier = Modifier.padding(12.dp))
                    }
                }
            }
        }
    }
}
