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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.KortexUiState
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KortexAmber
import com.example.ui.theme.KortexCrimson
import com.example.ui.theme.KortexCyan
import com.example.ui.theme.KortexCyanBorder
import com.example.ui.theme.KortexCyanGlow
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IdeEditorScreen(
    state: KortexUiState,
    onBack: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onRunProve: () -> Unit,
    onCreateFile: (String, String) -> Unit,
    onCreateProject: (String, String) -> Unit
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
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showNewProjectDialog by remember { mutableStateOf(false) }
    val highlighter = remember { IridiumHighlightTransformation() }

    // Automatically collapse bottom drawer when soft keyboard opens so editor + symbol bar stay visible
    val imeVisible = WindowInsets.isImeVisible
    LaunchedEffect(imeVisible) {
        if (imeVisible) {
            bottomExpanded = false
        }
    }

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
                modifier = Modifier.width(276.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Folder, contentDescription = "Explorer", tint = KortexCyan)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("KORTEX EXPLORER", style = MaterialTheme.typography.labelLarge, color = KortexCyan)
                            Text(
                                text = state.activeProjectName,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    // Two prominent cyan-bordered action buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = KortexCyanGlow,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, KortexCyan),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showNewFileDialog = true }
                                .testTag("drawer_new_file_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "New File", tint = KortexCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("+ NEW FILE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 8.5.sp), color = KortexCyan, maxLines = 1)
                            }
                        }
                        Surface(
                            color = KortexCyanGlow,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, KortexCyan),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showNewProjectDialog = true }
                                .testTag("drawer_new_project_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Outlined.CreateNewFolder, contentDescription = "New Project", tint = KortexCyan, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("NEW PROJ", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 8.5.sp), color = KortexCyan, maxLines = 1)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = HairlineBorder)
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(state.explorerFiles, key = { it.name }) { file ->
                            val isOpen = file.name == state.activeIdeTabName
                            Surface(
                                color = if (isOpen) VsCodeActiveLine else Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onSelectTab(file.name)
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
                                        contentDescription = file.name,
                                        tint = when {
                                            file.name.endsWith(".ir") -> KortexCyan
                                            file.name.endsWith(".irx") -> KortexViolet
                                            file.name.endsWith(".cpp") -> KortexEmerald
                                            file.name.endsWith(".py") -> KortexAmber
                                            file.name.endsWith(".kt") -> KortexMagenta
                                            else -> TextSecondary
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(file.name, style = MaterialTheme.typography.labelLarge, color = if (isOpen) KortexCyan else TextPrimary)
                                        Text(file.description, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) {
        // NOTE: imePadding() is applied once on the outer root container in MainActivity.kt
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(VsCodeBackground)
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
                                bottomExpanded = !imeVisible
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

            // Compact inline auto-dispatch status pill strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VsCodeGutter)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val pillWarn = state.autoStatusPill.startsWith("⚠")
                val pillColor = if (pillWarn) KortexAmber else KortexEmerald
                Surface(
                    color = pillColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.8.dp, pillColor.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = state.autoStatusPill,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = pillColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Surface(
                    color = KortexCyanGlow,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.8.dp, KortexCyan.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "SimHash256: ${state.simHashEntries}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp
                        ),
                        color = KortexCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "auto @ir.build_verify • BlackBox ready",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.5.sp
                    ),
                    color = TextMuted
                )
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

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(hScroll)
                        .padding(vertical = 10.dp, horizontal = 8.dp)
                ) {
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

            // Quick-Symbol Accessory Bar docked directly above soft keyboard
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

            // Collapsible Bottom Drawer (auto-collapsed while soft keyboard is visible)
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

                    AnimatedVisibility(visible = bottomExpanded && !imeVisible) {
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

    if (showNewFileDialog) {
        NewFileDialog(
            onDismiss = { showNewFileDialog = false },
            onConfirm = { name, ext ->
                onCreateFile(name, ext)
                showNewFileDialog = false
                scope.launch { drawerState.close() }
            }
        )
    }

    if (showNewProjectDialog) {
        NewProjectDialog(
            onDismiss = { showNewProjectDialog = false },
            onConfirm = { name, target ->
                onCreateProject(name, target)
                showNewProjectDialog = false
                scope.launch { drawerState.close() }
            }
        )
    }
}

@Composable
private fun NewFileDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var fileName by remember { mutableStateOf("") }
    var selectedExt by remember { mutableStateOf(".ir") }
    val extensions = listOf(".ir", ".irx", ".cpp", ".py", ".kt", ".md")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = KortexCyan,
        textContentColor = TextPrimary,
        title = {
            Text("+ NEW FILE", style = MaterialTheme.typography.titleLarge, color = KortexCyan)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text("Filename (without extension)", style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KortexCyan,
                        unfocusedBorderColor = HairlineBorder,
                        focusedContainerColor = ObsidianVoid,
                        unfocusedContainerColor = ObsidianVoid,
                        cursorColor = KortexCyan
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("new_file_name_input")
                )
                Text("EXTENSION", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    extensions.forEach { ext ->
                        val active = ext == selectedExt
                        Surface(
                            color = if (active) KortexCyanGlow else ObsidianVoid,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) KortexCyan else HairlineBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedExt = ext }
                        ) {
                            Text(
                                text = ext,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (active) KortexCyan else TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(fileName.ifBlank { "kernel" }, selectedExt) },
                colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid),
                modifier = Modifier.testTag("confirm_new_file_button")
            ) {
                Text("CREATE", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
        }
    )
}

@Composable
private fun NewProjectDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var projectName by remember { mutableStateOf("") }
    var selectedTarget by remember { mutableStateOf("IRIDIUM Kernel") }
    val targets = listOf("IRIDIUM Kernel", "144Hz Game", "WebAssembly App", "Polyglot Lift")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = KortexCyan,
        textContentColor = TextPrimary,
        title = {
            Text("+ NEW PROJECT", style = MaterialTheme.typography.titleLarge, color = KortexCyan)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = projectName,
                    onValueChange = { projectName = it },
                    label = { Text("Project name", style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KortexCyan,
                        unfocusedBorderColor = HairlineBorder,
                        focusedContainerColor = ObsidianVoid,
                        unfocusedContainerColor = ObsidianVoid,
                        cursorColor = KortexCyan
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("new_project_name_input")
                )
                Text("TARGET TYPE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                targets.forEach { target ->
                    val active = target == selectedTarget
                    Surface(
                        color = if (active) KortexCyanGlow else ObsidianVoid,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (active) KortexCyan else HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedTarget = target }
                    ) {
                        Text(
                            text = target,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) KortexCyan else TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(projectName.ifBlank { "kortex_app" }, selectedTarget) },
                colors = ButtonDefaults.buttonColors(containerColor = KortexCyan, contentColor = ObsidianVoid),
                modifier = Modifier.testTag("confirm_new_project_button")
            ) {
                Text("INITIALIZE", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
        }
    )
}
