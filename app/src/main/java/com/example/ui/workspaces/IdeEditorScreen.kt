package com.example.ui.workspaces

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.KortexUiState
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KortexAmber
import com.example.ui.theme.KortexCrimson
import com.example.ui.theme.KortexCyan
import com.example.ui.theme.KortexEmerald
import com.example.ui.theme.KortexMagenta
import com.example.ui.theme.KortexViolet
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VsCodeActiveLine
import com.example.ui.theme.VsCodeBackground
import com.example.ui.theme.VsCodeGutter
import com.example.ui.theme.VsCodeTabBar
import kotlinx.coroutines.launch

private val IridiumSyntaxOpcodes = Regex(
    """\b(fn|table|col|loop|vfma|vload|vstore|vsplat|vadd|vsub|vmul|vdiv~|vdiv|vrsqrt~|vmin|vmax|vdot|vhsum|sel|cmp_lt|cmp_eq|p0_ld|p0_st|bfx|bfi|prefetch|call_ir|call_host|return|int32_t|size_t|uint32_t|const|if)\b"""
)
private val IridiumDirectives = Regex("""(@stream|@fuse|@unroll|@tile|:mmap|:align|:pack|:noalias|#include)""")
private val IridiumSigils = Regex("""([@%#]\d+[fdiuhb](?::[a-zA-Z0-9_]+)?)""")
private val IridiumNumbers = Regex("""\b-?\d+(?:\.\d+)?(?:KB|MB)?\b""")

private class IridiumHighlightTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val styled = buildAnnotatedString {
            append(raw)
            var cursor = 0
            for (line in raw.split("\n")) {
                val commentIdx = when {
                    line.contains(";") -> line.indexOf(";")
                    line.contains("//") -> line.indexOf("//")
                    else -> -1
                }
                val codeEnd = if (commentIdx >= 0) commentIdx else line.length
                val codePart = line.substring(0, codeEnd)

                IridiumNumbers.findAll(codePart).forEach { m ->
                    addStyle(SpanStyle(color = KortexMagenta), cursor + m.range.first, cursor + m.range.last + 1)
                }
                IridiumSyntaxOpcodes.findAll(codePart).forEach { m ->
                    addStyle(SpanStyle(color = KortexAmber, fontWeight = FontWeight.SemiBold), cursor + m.range.first, cursor + m.range.last + 1)
                }
                IridiumDirectives.findAll(codePart).forEach { m ->
                    addStyle(SpanStyle(color = KortexEmerald, fontWeight = FontWeight.Medium), cursor + m.range.first, cursor + m.range.last + 1)
                }
                IridiumSigils.findAll(codePart).forEach { m ->
                    addStyle(SpanStyle(color = KortexCyan, fontWeight = FontWeight.SemiBold), cursor + m.range.first, cursor + m.range.last + 1)
                }
                if (commentIdx >= 0) {
                    addStyle(SpanStyle(color = Color(0xFF5D7A68)), cursor + commentIdx, cursor + line.length)
                }
                cursor += line.length + 1
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }
}

private enum class IdeDrawerTab(val label: String) {
    PROVER("6-GATE PROVER"),
    DISASM("ARM64 DISASM"),
    GOTCHAS("GOTCHAS"),
    OUTPUT("OUTPUT")
}

@Composable
fun IdeEditorScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onRunProve: () -> Unit
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BackHandler {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            onBack()
        }
    }

    val activeTab = state.ideTabs.firstOrNull { it.name == state.activeIdeTabName }
        ?: state.ideTabs.firstOrNull()
    val currentText = activeTab?.content ?: state.irSource

    var tfv by remember(state.activeIdeTabName) {
        mutableStateOf(TextFieldValue(currentText, TextRange(currentText.length)))
    }
    LaunchedEffect(currentText) {
        if (currentText != tfv.text) {
            tfv = TextFieldValue(currentText, TextRange(tfv.selection.start.coerceIn(0, currentText.length)))
        }
    }

    val undoStack = remember(state.activeIdeTabName) { mutableStateListOf<String>() }
    var bottomExpanded by remember { mutableStateOf(false) }
    var bottomTab by remember { mutableStateOf(IdeDrawerTab.PROVER) }
    val highlighter = remember { IridiumHighlightTransformation() }

    val explorerFiles = listOf(
        "step.ir" to "4-wide NEON physics",
        "enemy.irx" to "16B packed SSA dump",
        "host.cpp" to "C++20 kortex_c.h ABI",
        "forge_q4.ir" to "Fused Q4_K kernel",
        "clamp.ir" to "Branchless BSL clamp"
    )

    fun insertToken(tok: String) {
        if (activeTab?.readOnly == true) return
        undoStack.add(tfv.text)
        if (undoStack.size > 25) undoStack.removeAt(0)
        val sel = tfv.selection
        val start = sel.min.coerceIn(0, tfv.text.length)
        val end = sel.max.coerceIn(0, tfv.text.length)
        val updated = tfv.text.replaceRange(start, end, tok)
        val nextPos = start + tok.length
        tfv = TextFieldValue(updated, TextRange(nextPos))
        onContentChange(updated)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = VsCodeTabBar,
                drawerContentColor = TextPrimary,
                modifier = Modifier.width(260.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Folder, contentDescription = "Explorer", tint = KortexCyan)
                        Text("KORTEX EXPLORER", style = MaterialTheme.typography.labelLarge, color = KortexCyan)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = HairlineBorder)
                    Spacer(modifier = Modifier.height(10.dp))
                    explorerFiles.forEach { (fileName, desc) ->
                        val isOpen = fileName == state.activeIdeTabName
                        Surface(
                            color = if (isOpen) VsCodeActiveLine else Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onSelectTab(fileName)
                                    scope.launch { drawerState.close() }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Description,
                                    contentDescription = fileName,
                                    tint = when {
                                        fileName.endsWith(".ir") -> KortexCyan
                                        fileName.endsWith(".irx") -> KortexViolet
                                        else -> KortexEmerald
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(fileName, style = MaterialTheme.typography.labelLarge, color = if (isOpen) KortexCyan else TextPrimary)
                                    Text(desc, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(VsCodeBackground)
                .imePadding()
        ) {
            // Top bar: Hamburger + Back + Scrollable Open File Tabs + Green RUN/PROVE button
            Surface(color = VsCodeTabBar, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { scope.launch { drawerState.open() } },
                        modifier = Modifier.testTag("ide_explorer_button")
                    ) {
                        Icon(Icons.Outlined.Menu, contentDescription = "Toggle File Explorer", tint = KortexCyan)
                    }
                    IconButton(onClick = onBack, modifier = Modifier.testTag("workspace_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Home", tint = TextSecondary)
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        state.ideTabs.forEach { tab ->
                            val active = tab.name == state.activeIdeTabName
                            Column(
                                modifier = Modifier
                                    .clickable { onSelectTab(tab.name) }
                                    .background(if (active) VsCodeBackground else Color.Transparent)
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = tab.name,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (active) KortexCyan else TextSecondary
                                    )
                                    if (state.ideTabs.size > 1) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Close ${tab.name}",
                                            tint = TextMuted,
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clickable { onCloseTab(tab.name) }
                                        )
                                    }
                                }
                                if (active) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(2.dp)
                                            .background(KortexCyan)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        color = KortexEmerald,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onRunProve()
                                bottomExpanded = true
                                bottomTab = IdeDrawerTab.PROVER
                            }
                            .testTag("ide_run_prove_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = "Run and Prove", tint = ObsidianVoid, modifier = Modifier.size(16.dp))
                            Text(
                                text = "RUN / PROVE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.5.sp),
                                color = ObsidianVoid
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = HairlineBorder)

            // Center full-height monospace code canvas with gutter + active-line highlight
            val vScroll = rememberScrollState()
            val hScroll = rememberScrollState()
            val lines = tfv.text.split("\n")
            val activeLineIndex = remember(tfv.text, tfv.selection.start) {
                tfv.text.take(tfv.selection.start.coerceIn(0, tfv.text.length)).count { it == '\n' }
            }
            val lineHeightSp = 19.sp
            val lineHeightDp = 19.dp

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(vScroll)
            ) {
                // Gutter line numbers
                Column(
                    modifier = Modifier
                        .width(42.dp)
                        .background(VsCodeGutter)
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    lines.forEachIndexed { idx, _ ->
                        Box(
                            modifier = Modifier
                                .height(lineHeightDp)
                                .fillMaxWidth()
                                .background(if (idx == activeLineIndex) VsCodeActiveLine else Color.Transparent),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    lineHeight = lineHeightSp
                                ),
                                color = if (idx == activeLineIndex) KortexCyan else TextMuted
                            )
                        }
                    }
                }

                // Editable syntax-highlighted code canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(hScroll)
                        .padding(vertical = 10.dp, horizontal = 8.dp)
                ) {
                    // Active-line highlight band
                    Column {
                        repeat(lines.size) { idx ->
                            Box(
                                modifier = Modifier
                                    .width(720.dp)
                                    .height(lineHeightDp)
                                    .background(if (idx == activeLineIndex) VsCodeActiveLine else Color.Transparent)
                            )
                        }
                    }
                    BasicTextField(
                        value = tfv,
                        onValueChange = { next ->
                            if (activeTab?.readOnly != true) {
                                if (next.text != tfv.text) {
                                    undoStack.add(tfv.text)
                                    if (undoStack.size > 25) undoStack.removeAt(0)
                                }
                                tfv = next
                                onContentChange(next.text)
                            }
                        },
                        readOnly = activeTab?.readOnly == true,
                        visualTransformation = highlighter,
                        cursorBrush = SolidColor(KortexCyan),
                        textStyle = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            lineHeight = lineHeightSp,
                            color = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("iridium_source_input")
                    )
                }
            }

            // Quick-Symbol Accessory Bar docked above soft keyboard
            Surface(color = VsCodeTabBar, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("%", "#", "@", ":", "=", "vfma ", "vload ", "Tab", "Undo").forEach { key ->
                        Surface(
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    when (key) {
                                        "Tab" -> insertToken("  ")
                                        "Undo" -> {
                                            if (undoStack.isNotEmpty()) {
                                                val prev = undoStack.removeAt(undoStack.lastIndex)
                                                tfv = TextFieldValue(prev, TextRange(prev.length))
                                                onContentChange(prev)
                                            }
                                        }
                                        else -> insertToken(key)
                                    }
                                }
                                .testTag("ide_key_${key.trim().lowercase()}")
                        ) {
                            Text(
                                text = key.trim(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (key.trim() in listOf("%", "#", "@")) KortexCyan else if (key.trim() in listOf("vfma", "vload")) KortexAmber else TextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            // Collapsible Bottom Drawer (6-GATE PROVER, ARM64 DISASM, GOTCHAS, OUTPUT)
            HorizontalDivider(color = KortexCyan.copy(alpha = 0.35f))
            Surface(color = VsCodeGutter, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { bottomExpanded = !bottomExpanded }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("ide_bottom_drawer_toggle"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IdeDrawerTab.entries.forEach { tab ->
                                val selected = bottomTab == tab
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (selected) KortexCyan else TextMuted,
                                    modifier = Modifier
                                        .clickable {
                                            bottomTab = tab
                                            bottomExpanded = true
                                        }
                                        .padding(vertical = 4.dp, horizontal = 2.dp)
                                )
                            }
                        }
                        Icon(
                            imageVector = if (bottomExpanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowUp,
                            contentDescription = "Toggle Bottom Drawer",
                            tint = KortexCyan
                        )
                    }

                    AnimatedVisibility(visible = bottomExpanded) {
                        val artifact = state.compileArtifact
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .background(ObsidianVoid),
                            contentPadding = PaddingValues(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            when (bottomTab) {
                                IdeDrawerTab.PROVER -> {
                                    if (artifact != null) {
                                        items(artifact.gates) { g ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(ObsidianSurface, RoundedCornerShape(6.dp))
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("G${g.gateNumber}: ${g.title}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                                    Text(g.detail, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = TextMuted)
                                                }
                                                Text(
                                                    text = if (g.passed) "PASS" else "FAIL",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (g.passed) KortexEmerald else KortexCrimson
                                                )
                                            }
                                        }
                                    }
                                }
                                IdeDrawerTab.DISASM -> {
                                    if (artifact != null) {
                                        items(artifact.arm64Words) { insn ->
                                            Text(
                                                text = "+%03X  %s  %-26s ; %s".format(insn.offsetBytes, insn.hexWord, insn.mnemonic, insn.comment),
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, color = KortexCyan)
                                            )
                                        }
                                    }
                                }
                                IdeDrawerTab.GOTCHAS -> {
                                    items(state.gotchas) { g ->
                                        Text(
                                            text = "[${g.code}] ${g.rule}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, color = KortexAmber)
                                        )
                                    }
                                }
                                IdeDrawerTab.OUTPUT -> {
                                    item {
                                        Text(
                                            text = artifact?.let {
                                                "BUILD ${if (it.succeeded) "OK" else "FAIL"} • ${it.instructions.size} SsaInst • ${it.irxBytes.size}B .irx • ${it.arm64Words.size * 4}B .irb • ${it.tokenSavingsPct}% token savings • SimHash ${it.simHashHex.take(16)}"
                                            } ?: "Press RUN / PROVE to compile active .ir buffer.",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, color = KortexEmerald)
                                        )
                                    }
                                    items(state.agentLog.take(8)) { line ->
                                        Text(line, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, color = TextSecondary))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
