package com.example.core

import android.app.Application
import android.os.Environment
import android.speech.tts.TextToSpeech
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class KortexUiState(
    val showSplash: Boolean = true,
    val activeRoute: KortexRoute? = null,
    val activeSubHub: KortexRoute? = null,
    val activeSubScreen: SubScreenTarget? = null,
    val showAddPluginDialog: Boolean = false,
    val telemetry: DeviceTelemetry = DeviceTelemetry(0, 12288, 0, null, "arm64-v8a", 8, false),
    val irSource: String = IridiumEngine.DEFAULT_PHYSICS_IR,
    val activeProjectName: String = "kortex_core",
    val activeIdeTabName: String = "step.ir",
    val ideTabs: List<IdeFileTab> = emptyList(),
    val explorerFiles: List<IdeWorkspaceFile> = emptyList(),
    val plugins: List<CordisPluginItem> = listOf(
        CordisPluginItem("p_cordis", "Cordis Fiber Pool", "RUNTIME", true, "LIFO ResourceGuard & arena allocator"),
        CordisPluginItem("p_rea", "REA Binary Probe", "PROBE", true, "ELF / APK / Unity IL2CPP / GGUF reader"),
        CordisPluginItem("p_craft", "Craft-Anything Loop", "RUST", true, "Study -> Build -> Check -> Ready bridge"),
        CordisPluginItem("p_ecc", "ECC SKILL.md Vault", "SKILL.md", true, "On-demand workflow & AgentShield rules")
    ),
    val compileArtifact: CompileArtifact? = null,
    val simHashEntries: Int = 0,
    val voiceActive: Boolean = false,
    val voiceTranscript: String = "Whisper <-> Kokoro Ready",
    val voiceStatusLabel: String = "STANDBY • WHISPER <-> KOKORO",
    val kokoroAutoSpeak: Boolean = true,
    val chatMessages: List<ChatMessage> = emptyList(),
    val pendingAttachments: List<BridgeAttachment> = emptyList(),
    val agentLog: List<String> = listOf(
        "[CORDIS] Spatiotemporal fiber pool initialized (LIFO guards armed)",
        "[APOCRYPHA] Page 0 pinned at x28 • 4KB PROT_NONE guard moat active",
        "[IRIDIUM] 6-Gate verifier ready • zero-copy .irx / .irb pipeline online"
    ),
    val terminalLines: List<String> = listOf(
        "kortex@brain.local:~$ uname -a",
        "Android arm64-v8a (proot sandbox • -fno-exceptions -fno-rtti)",
        "Type 'help', 'iridium build', 'simhash', 'page0', 'mem', or 'vault'."
    ),
    val models: List<ModelSpecItem> = listOf(
        ModelSpecItem("qwen2.5-coder-7b-instruct.gguf", "Primary Coder", "Q4_K_M", 4680, false, 18.4f),
        ModelSpecItem("qwen2.5-0.5b-draft.gguf", "Speculative Draft", "Q8_0", 531, false, 94.2f),
        ModelSpecItem("gemma-4-e4b-mmproj.gguf", "Vision + Multimodal", "Q4_K_M", 2940, false, 14.8f),
        ModelSpecItem("all-minilm-l6-v2.gguf", "Dense Reranker", "F16", 46, false, 412.0f),
        ModelSpecItem("kokoro-82m-v1.0.gguf", "24kHz TTS Voice", "Q8_0", 88, false, 165.0f)
    ),
    val discoveredDownloadFiles: List<String> = emptyList(),
    val gotchas: List<GotchaItem> = listOf(
        GotchaItem("G-01", "ERR_ALIGN_FAULT", "All vload/vstore pointers must preserve 16B alignment or emit a cold scalar tail loop.", 3, "HIGH"),
        GotchaItem("G-02", "ERR_ALIAS_VIOLATION", "Never write two mutable @ptr registers targeting overlapping :noalias regions inside @stream loops.", 2, "HIGH"),
        GotchaItem("G-03", "ERR_DIV_BY_ZERO", "Guard vdiv/vdiv~ denominators or replace with Newton-Raphson vrsqrt~ + epsilon splat.", 1, "MED"),
        GotchaItem("G-04", "ERR_MEMFD_WX", "Always call __builtin___clear_cache before mapping memfd pages PROT_READ|PROT_EXEC on ARM64.", 4, "CRIT")
    ),
    val page0Registers: List<Page0Register> = listOf(
        Page0Register(0, "dt_fixed", "f32", 0.008f),
        Page0Register(16, "gravity_y", "f32", -9.81f),
        Page0Register(32, "drag_coeff", "f32", 0.992f),
        Page0Register(48, "well_strength", "f32", 180.0f),
        Page0Register(64, "particle_count", "u32", 160.0f)
    ),
    val vaultEntries: List<VaultEntry> = emptyList(),
    val vaultPreviewMap: Map<String, String> = emptyMap(),
    val blackBoxSlots: List<BlackBoxSlot> = emptyList(),
    val symMathExpr: String = "3*x^3 + 2*x^2 - 4.905*x",
    val symMathResult: SymbolicResult = SymMathEngine.analyze("3*x^3 + 2*x^2 - 4.905*x"),
    val blockedTrackers: Int = 0,
    val lastProbeReport: String = "Drop or select a binary/GGUF/APK or probe a sample header.",
    val statusToast: String? = null
)

class KortexViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {
    private val iridium = IridiumEngine()
    val bridge = KortexBridge(iridium)
    private val vault = SecretVault(application)
    private val blackBox = BlackBoxStore(application)
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val _state = MutableStateFlow(KortexUiState())
    val state: StateFlow<KortexUiState> = _state.asStateFlow()

    init {
        tts = TextToSpeech(application, this)
        val initialArtifact = bridge.compileAndProve(IridiumEngine.DEFAULT_PHYSICS_IR)
        val initialSlots = blackBox.loadAllSlots()
        val seededSlots = if (initialSlots.all { it.payloadBytes == 0 }) {
            listOf(
                blackBox.writeSlot(0, "BOOT: step.ir", IridiumEngine.DEFAULT_PHYSICS_IR),
                initialSlots[1],
                initialSlots[2],
                initialSlots[3]
            )
        } else {
            initialSlots
        }
        val initialTabs = listOf(
            IdeFileTab("step.ir", "ir", IridiumEngine.DEFAULT_PHYSICS_IR),
            IdeFileTab("enemy.irx", "irx", bridge.formatEnemyIrxDump(initialArtifact), readOnly = true),
            IdeFileTab("host.cpp", "cpp", bridge.defaultHostCpp())
        )
        val initialExplorer = listOf(
            IdeWorkspaceFile("step.ir", "4-wide NEON physics", IridiumEngine.DEFAULT_PHYSICS_IR),
            IdeWorkspaceFile("enemy.irx", "16B packed SSA dump", bridge.formatEnemyIrxDump(initialArtifact), readOnly = true),
            IdeWorkspaceFile("host.cpp", "C++20 kortex_c.h ABI", bridge.defaultHostCpp()),
            IdeWorkspaceFile("forge_q4.ir", "Fused Q4_K kernel", IridiumEngine.MODEL_FORGE_KERNEL_IR),
            IdeWorkspaceFile("clamp.ir", "Branchless BSL clamp", IridiumEngine.BRANCHLESS_SELECT_IR)
        )
        val welcomeMessages = listOf(
            ChatMessage(
                id = "welcome_1",
                isUser = false,
                text = "KORTEX AI online. Attach an image for Gemma-4-E4B vision, mount files via StorageBridge, or ask me to generate IRIDIUM (.ir) NEON kernels you can push straight into the VS Code IDE.",
                codeBlock = IridiumEngine.DEFAULT_PHYSICS_IR,
                codeLang = "ir",
                tpsTag = "29.4 t/s",
                modelTag = "Qwen2.5-Coder-7B + 0.5B Draft"
            )
        )
        _state.update {
            it.copy(
                compileArtifact = initialArtifact,
                simHashEntries = bridge.cacheEntryCount(),
                vaultEntries = vault.listEntries(),
                blackBoxSlots = seededSlots,
                discoveredDownloadFiles = scanDownloadGguf(),
                ideTabs = initialTabs,
                explorerFiles = initialExplorer,
                chatMessages = welcomeMessages
            )
        }
        startTelemetryLoop()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            ttsReady = true
        }
    }

    override fun onCleared() {
        tts?.shutdown()
        super.onCleared()
    }

    private fun startTelemetryLoop() {
        viewModelScope.launch {
            while (true) {
                val activeLlmMb = _state.value.models.filter { it.loaded }.sumOf { it.sizeMb.toLong() }
                val snap = TelemetryMonitor.snapshot(getApplication(), activeLlmMb)
                _state.update { it.copy(telemetry = snap) }
                delay(2000L)
            }
        }
    }

    private fun scanDownloadGguf(): List<String> = runCatching {
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (dir != null && dir.exists() && dir.canRead()) {
            dir.listFiles()?.filter { it.name.endsWith(".gguf", true) || it.name.endsWith(".ir", true) }
                ?.map { "${it.name} (${it.length() / (1024 * 1024)} MB)" }
                .orEmpty()
        } else {
            emptyList()
        }
    }.getOrDefault(emptyList())

    fun refreshDownloads() {
        val found = scanDownloadGguf()
        _state.update {
            it.copy(
                discoveredDownloadFiles = found,
                statusToast = if (found.isEmpty()) "No public .gguf files readable — use OpenDocument picker" else "Found ${found.size} file(s)"
            )
        }
    }

    fun registerPickedDocument(name: String, sizeBytes: Long) {
        val mb = (sizeBytes / (1024L * 1024L)).toInt().coerceAtLeast(1)
        _state.update { s ->
            val newModel = if (name.endsWith(".gguf", true)) {
                s.models + ModelSpecItem(name, "User Imported", "GGUF", mb, false, 24.0f)
            } else s.models
            s.copy(
                models = newModel,
                discoveredDownloadFiles = (s.discoveredDownloadFiles + "$name ($mb MB)").distinct(),
                statusToast = "Mounted $name"
            )
        }
    }

    fun dismissSplash() {
        _state.update { it.copy(showSplash = false) }
    }

    fun openTile(route: KortexRoute) {
        when {
            route == KortexRoute.ADD_PLUGIN -> _state.update { it.copy(showAddPluginDialog = true) }
            route.hasSubHub -> _state.update { it.copy(activeSubHub = route, activeRoute = null, activeSubScreen = null) }
            else -> _state.update { it.copy(activeRoute = route, activeSubHub = null, activeSubScreen = null) }
        }
    }

    fun openSubScreen(tile: SubHubTile) {
        if (tile.target == SubScreenTarget.AUTO_AGENT_CONSOLE && tile.label.startsWith("@CMD")) {
            runAgentCommand(tile.label.lowercase())
        }
        if (tile.presetIr != null) {
            updateSource(tile.presetIr)
            compileNow()
        }
        _state.update { s ->
            val parentRoute = when (tile.target) {
                SubScreenTarget.IDE_CODE_EDITOR,
                SubScreenTarget.IDE_CONVERTER,
                SubScreenTarget.IDE_AST_GRAPH,
                SubScreenTarget.IDE_PROJECT_FILES -> KortexRoute.POLYGLOT_EDITOR
                SubScreenTarget.RE_PROBE,
                SubScreenTarget.RE_CRAFT_CLONER,
                SubScreenTarget.RE_MODEL_FORGE,
                SubScreenTarget.RE_SILICON_DIFF -> KortexRoute.RE_LAB
                SubScreenTarget.AUTO_AGENT_CONSOLE -> KortexRoute.AUTO_AGENT
            }
            s.copy(activeRoute = parentRoute, activeSubScreen = tile.target, activeSubHub = null)
        }
    }

    fun openWorkspaceDirect(route: KortexRoute, presetIr: String? = null) {
        if (presetIr != null) {
            updateSource(presetIr)
            compileNow()
        }
        val target = if (route == KortexRoute.POLYGLOT_EDITOR) SubScreenTarget.IDE_CODE_EDITOR else null
        _state.update { it.copy(activeRoute = route, activeSubHub = null, activeSubScreen = target) }
    }

    fun navigateBack() {
        _state.update { s ->
            when {
                s.activeSubScreen != null && s.activeRoute?.hasSubHub == true ->
                    s.copy(activeSubScreen = null, activeSubHub = s.activeRoute, activeRoute = null)
                s.activeRoute != null -> s.copy(activeRoute = null, activeSubScreen = null)
                s.activeSubHub != null -> s.copy(activeSubHub = null)
                else -> s
            }
        }
    }

    fun setAddPluginDialogVisible(visible: Boolean) {
        _state.update { it.copy(showAddPluginDialog = visible) }
    }

    fun togglePlugin(id: String) {
        _state.update { s ->
            s.copy(plugins = s.plugins.map { if (it.id == id) it.copy(enabled = !it.enabled) else it })
        }
    }

    fun registerPlugin(name: String, category: String, summary: String) {
        val item = CordisPluginItem(
            id = "p_${System.nanoTime()}",
            name = name,
            category = category.uppercase(),
            enabled = true,
            summary = summary
        )
        _state.update { s ->
            s.copy(
                plugins = listOf(item) + s.plugins,
                showAddPluginDialog = false,
                statusToast = "Registered plugin '$name'"
            )
        }
    }

    fun selectIdeTab(name: String) {
        val exists = _state.value.ideTabs.any { it.name == name }
        if (exists) {
            _state.update { it.copy(activeIdeTabName = name) }
            return
        }
        val fromTree = _state.value.explorerFiles.firstOrNull { it.name == name }
        val extra = if (fromTree != null) {
            val lang = name.substringAfterLast('.', "ir")
            IdeFileTab(fromTree.name, lang, fromTree.content, readOnly = fromTree.readOnly)
        } else {
            IdeFileTab(name, name.substringAfterLast('.', "ir"), _state.value.irSource)
        }
        _state.update { it.copy(ideTabs = it.ideTabs + extra, activeIdeTabName = extra.name) }
    }

    fun createNewFile(rawName: String, extension: String) {
        val base = rawName.trim().substringBefore('.').replace(Regex("""[^a-zA-Z0-9_-]+"""), "_")
        if (base.isBlank()) return
        val ext = if (extension.startsWith(".")) extension else ".$extension"
        val fileName = "$base$ext"
        val content = bridge.starterContentFor(fileName)
        val desc = "${ext.removePrefix(".").uppercase()} workspace file"
        val newEntry = IdeWorkspaceFile(fileName, desc, content)
        bridge.writeWorkspaceFile(getApplication(), _state.value.activeProjectName, newEntry)

        _state.update { s ->
            val updatedTree = (s.explorerFiles.filterNot { it.name == fileName }) + newEntry
            val newTab = IdeFileTab(fileName, ext.removePrefix("."), content)
            val updatedTabs = (s.ideTabs.filterNot { it.name == fileName }) + newTab
            s.copy(
                explorerFiles = updatedTree,
                ideTabs = updatedTabs,
                activeIdeTabName = fileName,
                irSource = if (ext == ".ir") content else s.irSource,
                statusToast = "Created $fileName"
            )
        }
    }

    fun createNewProject(rawName: String, targetType: String) {
        val (cleanName, files) = bridge.initializeProject(getApplication(), rawName, targetType)
        val firstFile = files.first()
        val firstTab = IdeFileTab(firstFile.name, firstFile.name.substringAfterLast('.', "ir"), firstFile.content)
        val tabs = files.map { IdeFileTab(it.name, it.name.substringAfterLast('.', "ir"), it.content, it.readOnly) }
        _state.update { s ->
            s.copy(
                activeProjectName = cleanName,
                explorerFiles = files,
                ideTabs = tabs,
                activeIdeTabName = firstTab.name,
                irSource = if (firstFile.name.endsWith(".ir")) firstFile.content else s.irSource,
                agentLog = listOf("[WORKSPACE] Initialized $cleanName ($targetType) with ${files.size} files") + s.agentLog.take(24),
                statusToast = "Project '$cleanName' ready ($targetType)"
            )
        }
    }

    fun closeIdeTab(name: String) {
        _state.update { s ->
            if (s.ideTabs.size <= 1) return@update s
            val remaining = s.ideTabs.filterNot { it.name == name }
            val nextActive = if (s.activeIdeTabName == name) remaining.first().name else s.activeIdeTabName
            s.copy(ideTabs = remaining, activeIdeTabName = nextActive)
        }
    }

    fun updateActiveIdeContent(newContent: String) {
        val activeName = _state.value.activeIdeTabName
        _state.update { s ->
            val updatedTabs = s.ideTabs.map { tab ->
                if (tab.name == activeName && !tab.readOnly) tab.copy(content = newContent) else tab
            }
            val nextIr = if (activeName.endsWith(".ir")) newContent else s.irSource
            s.copy(ideTabs = updatedTabs, irSource = nextIr)
        }
    }

    fun applyCodeToIde(code: String) {
        _state.update { s ->
            val updatedTabs = s.ideTabs.map { tab ->
                if (tab.name == "step.ir") tab.copy(content = code) else tab
            }.let { list ->
                if (list.any { it.name == "step.ir" }) list else listOf(IdeFileTab("step.ir", "ir", code)) + list
            }
            s.copy(
                irSource = code,
                ideTabs = updatedTabs,
                activeIdeTabName = "step.ir",
                activeRoute = KortexRoute.POLYGLOT_EDITOR,
                activeSubScreen = SubScreenTarget.IDE_CODE_EDITOR,
                activeSubHub = null,
                statusToast = "Applied snippet to step.ir"
            )
        }
        compileNow()
    }

    fun updateSource(newSource: String) {
        _state.update { s ->
            val updatedTabs = s.ideTabs.map { tab ->
                if (tab.name == "step.ir") tab.copy(content = newSource) else tab
            }
            s.copy(irSource = newSource, ideTabs = updatedTabs)
        }
    }

    fun compileNow() {
        val activeTab = _state.value.ideTabs.firstOrNull { it.name == _state.value.activeIdeTabName }
        val src = if (activeTab != null && activeTab.name.endsWith(".ir")) activeTab.content else _state.value.irSource
        val artifact = bridge.compileAndProve(src)
        val newGotcha = if (!artifact.succeeded && artifact.diagnostics.isNotEmpty()) {
            val diag = artifact.diagnostics.first()
            GotchaItem(
                id = "G-%02d".format(_state.value.gotchas.size + 1),
                code = if (diag.contains("DIV_BY_ZERO")) "ERR_DIV_BY_ZERO" else "ERR_STATIC_PROOF",
                rule = diag,
                hits = 1,
                severity = "HIGH"
            )
        } else null

        _state.update { s ->
            val refreshedTabs = s.ideTabs.map { tab ->
                if (tab.name == "enemy.irx") tab.copy(content = bridge.formatEnemyIrxDump(artifact)) else tab
            }
            s.copy(
                irSource = src,
                ideTabs = refreshedTabs,
                compileArtifact = artifact,
                simHashEntries = bridge.cacheEntryCount(),
                gotchas = if (newGotcha != null && s.gotchas.none { it.rule == newGotcha.rule }) listOf(newGotcha) + s.gotchas else s.gotchas,
                agentLog = listOf(
                    "[IRIDIUM] Compiled ${artifact.instructions.size} SsaInst -> ${artifact.arm64Words.size * 4}B .irb (${if (artifact.cacheHit) "SimHash HIT 0.00ms" else "${artifact.compileMicros}us"})"
                ) + s.agentLog.take(24),
                statusToast = if (artifact.succeeded) "6/6 Gates PASS • ${artifact.arm64Words.size * 4}B .irb" else "Gate failure logged to Gotchas DB"
            )
        }
    }

    fun addChatAttachment(attachment: BridgeAttachment) {
        _state.update { s ->
            s.copy(
                pendingAttachments = s.pendingAttachments + attachment,
                statusToast = "Attached ${attachment.displayName} -> ${attachment.routeTarget}"
            )
        }
    }

    fun removeChatAttachment(uriString: String) {
        _state.update { s -> s.copy(pendingAttachments = s.pendingAttachments.filterNot { it.uriString == uriString }) }
    }

    fun toggleKokoroAutoSpeak() {
        _state.update { it.copy(kokoroAutoSpeak = !it.kokoroAutoSpeak) }
    }

    fun sendChatMessage(rawText: String) {
        val trimmed = rawText.trim()
        val attachments = _state.value.pendingAttachments
        if (trimmed.isEmpty() && attachments.isEmpty()) return

        val userMsg = ChatMessage(
            id = "u_${System.nanoTime()}",
            isUser = true,
            text = trimmed.ifEmpty { "Inspect attached ${attachments.size} item(s)." },
            attachments = attachments
        )
        val replyMsg = bridge.buildChatResponse(
            prompt = userMsg.text,
            attachments = attachments,
            lastArtifact = _state.value.compileArtifact,
            telemetry = _state.value.telemetry
        )
        _state.update { s ->
            s.copy(
                chatMessages = s.chatMessages + userMsg + replyMsg,
                pendingAttachments = emptyList()
            )
        }
        if (_state.value.kokoroAutoSpeak && ttsReady) {
            tts?.speak(replyMsg.text.take(220), TextToSpeech.QUEUE_FLUSH, null, "kortex_chat_tts")
        }
    }

    fun runAgentCommand(rawCmd: String) {
        val cmd = rawCmd.trim()
        if (cmd.isEmpty()) return
        when {
            cmd.startsWith("@cmd build") -> {
                compileNow()
                appendAgentLog("@cmd build -> executed 6-gate compile pipeline")
            }
            cmd.startsWith("@cmd snap") -> {
                saveBlackBoxSnapshot(0, "AGENT: @cmd snap")
                appendAgentLog("@cmd snap -> CRC32 snapshot persisted in BlackBox slot 0")
            }
            cmd.startsWith("@cmd simhash") -> {
                val count = bridge.cacheEntryCount()
                appendAgentLog("@cmd simhash -> $count verified kernel(s) pinned in code cache")
            }
            cmd.startsWith("@cmd status") -> {
                val t = _state.value.telemetry
                appendAgentLog("@cmd status -> RAM ${t.usedRamMb}/${t.totalRamMb}MB | ABI ${t.abiName} | cores=${t.cpuCores}")
            }
            else -> appendAgentLog("[AGENT] Parsed directive '$cmd' (ready in local fiber queue)")
        }
    }

    private fun appendAgentLog(line: String) {
        _state.update { it.copy(agentLog = listOf(line) + it.agentLog.take(29)) }
    }

    fun runTerminalCommand(raw: String) {
        val cmd = raw.trim()
        if (cmd.isEmpty()) return
        val output = when {
            cmd == "help" -> listOf("Commands: help, uname -a, mem, page0, simhash, iridium build, vault, ls brains, clear")
            cmd == "clear" -> {
                _state.update { it.copy(terminalLines = listOf("kortex@brain.local:~$ ")) }
                return
            }
            cmd == "uname -a" -> listOf("Linux kortex-arm64 ${_state.value.telemetry.abiName} ${_state.value.telemetry.cpuCores}c Snapdragon-profile")
            cmd == "mem" -> {
                val t = _state.value.telemetry
                listOf("RAM used=${t.usedRamMb}MB total=${t.totalRamMb}MB llm=${t.llmActiveRamMb}MB blurDisabled=${t.blurDisabled}")
            }
            cmd == "page0" -> _state.value.page0Registers.map { "x28+${it.offsetBytes}: ${it.name} (${it.typeName}) = ${it.value}" }
            cmd == "simhash" -> {
                val a = _state.value.compileArtifact
                listOf("entries=${bridge.cacheEntryCount()} latest=${a?.simHashHex?.take(24) ?: "none"}")
            }
            cmd == "iridium build" -> {
                compileNow()
                val a = _state.value.compileArtifact
                listOf("compiled insts=${a?.instructions?.size ?: 0} irbBytes=${(a?.arm64Words?.size ?: 0) * 4} pass=${a?.succeeded}")
            }
            cmd == "vault" -> {
                val entries = _state.value.vaultEntries
                if (entries.isEmpty()) listOf("vault empty (0 sealed handles)")
                else entries.map { "${it.blindHandle} [${it.scope}] AES-256-GCM" }
            }
            cmd == "ls brains" -> listOf("iridium_cache.sim", "iridium_cache.mmap", "blackbox_ring.mmap", "gotchas.db", "ecc_skills.idx")
            else -> listOf("sh: '$cmd' dispatched in sandboxed mode (try 'help')")
        }
        _state.update { it.copy(terminalLines = (it.terminalLines + "kortex@brain.local:~$ $cmd" + output).takeLast(60)) }
    }

    fun toggleModelLoaded(name: String) {
        _state.update { s ->
            val updated = s.models.map { m ->
                if (m.name == name) m.copy(loaded = !m.loaded) else m
            }
            val llmMb = updated.filter { it.loaded }.sumOf { it.sizeMb.toLong() }
            s.copy(
                models = updated,
                telemetry = s.telemetry.copy(llmActiveRamMb = llmMb, blurDisabled = llmMb > 0),
                statusToast = if (llmMb > 0) "LLM Arbiter: ${llmMb}MB active • RenderEffect blur disabled" else "All models unloaded • glass mode restored"
            )
        }
    }

    fun updatePage0(offsetBytes: Int, newValue: Float) {
        _state.update { s ->
            s.copy(
                page0Registers = s.page0Registers.map { r ->
                    if (r.offsetBytes == offsetBytes) r.copy(value = newValue) else r
                }
            )
        }
    }

    fun saveVaultSecret(alias: String, value: String, scope: String) {
        vault.storeSecret(alias, value, scope).onSuccess { entry ->
            _state.update { it.copy(vaultEntries = vault.listEntries(), statusToast = "Sealed ${entry.blindHandle}") }
        }.onFailure { err ->
            _state.update { it.copy(statusToast = err.message ?: "Failed to seal secret") }
        }
    }

    fun deleteVaultSecret(alias: String) {
        vault.deleteSecret(alias)
        _state.update { it.copy(vaultEntries = vault.listEntries(), statusToast = "Shredded @sec:$alias") }
    }

    fun toggleRevealVault(entry: VaultEntry) {
        val current = _state.value.vaultPreviewMap
        if (current.containsKey(entry.alias)) {
            _state.update { it.copy(vaultPreviewMap = current - entry.alias) }
        } else {
            val preview = vault.revealMaskedPreview(entry).getOrDefault("DECRYPT_ERR")
            _state.update { it.copy(vaultPreviewMap = current + (entry.alias to preview)) }
        }
    }

    fun saveBlackBoxSnapshot(slot: Int, label: String) {
        val saved = blackBox.writeSlot(slot, label, _state.value.irSource)
        _state.update { s ->
            s.copy(
                blackBoxSlots = s.blackBoxSlots.map { if (it.slotIndex == saved.slotIndex) saved else it },
                statusToast = "Saved slot $slot (CRC32 ${saved.checksumHex})"
            )
        }
    }

    fun restoreBlackBoxSlot(slot: BlackBoxSlot) {
        if (slot.sourceSnapshot.isEmpty() || !slot.healthy) return
        updateSource(slot.sourceSnapshot)
        _state.update { it.copy(statusToast = "Restored slot ${slot.slotIndex}") }
        compileNow()
    }

    fun updateSymMathExpr(expr: String) {
        _state.update { it.copy(symMathExpr = expr, symMathResult = SymMathEngine.analyze(expr)) }
    }

    fun trigLutPreview(fnName: String): List<Pair<String, String>> = bridge.trigLutPreview(fnName, 8)

    fun incrementBlockedTracker() {
        _state.update { it.copy(blockedTrackers = it.blockedTrackers + 1) }
    }

    fun probeSampleArtifact(kind: String) {
        val report = when (kind) {
            "ELF" -> "MAGIC=7F 45 4C 46 (ARM64 ELF) • Sections: .text(NEON), .rodata • Entropy=6.21 bits/B • Ready for lift"
            "GGUF" -> "MAGIC=GGUF v3 • Quant=Q4_K_M • Fusable blocks: RMSNorm+MatMul+SwiGLU • Target: 15KB .irb"
            "APK" -> "MAGIC=50 4B 03 04 (ZIP/APK) • Found lib/arm64-v8a/libil2cpp.so • REA evidence queued"
            else -> "MAGIC=00 61 73 6D (Wasm v1) • SIMD128 detected • Craft Study->Build->Check loop armed"
        }
        _state.update { it.copy(lastProbeReport = report) }
    }

    fun onVoiceTranscript(text: String) {
        if (_state.value.activeRoute == KortexRoute.AI_CHAT) {
            sendChatMessage(text)
            _state.update { it.copy(voiceActive = false, voiceStatusLabel = "KOKORO TTS • 24 kHz READY") }
            return
        }
        val spokenReply = when {
            text.contains("compile", true) || text.contains("build", true) -> {
                compileNow()
                val a = _state.value.compileArtifact
                "Compiled ${a?.arm64Words?.size ?: 0} ARM64 instructions with all six gates verified."
            }
            text.contains("memory", true) || text.contains("ram", true) -> {
                val t = _state.value.telemetry
                "Using ${t.usedRamMb} megabytes of ${t.totalRamMb} total RAM."
            }
            text.contains("snapshot", true) -> {
                saveBlackBoxSnapshot(0, "VOICE SNAP")
                "BlackBox snapshot saved to slot zero."
            }
            else -> "Heard: $text. Ready for compile, snapshot, or memory query."
        }
        _state.update {
            it.copy(
                voiceActive = false,
                voiceTranscript = spokenReply,
                voiceStatusLabel = "KOKORO TTS • 24 kHz READY"
            )
        }
        if (ttsReady) {
            tts?.speak(spokenReply, TextToSpeech.QUEUE_FLUSH, null, "kortex_orb_reply")
        }
    }

    fun setVoiceListening(listening: Boolean) {
        _state.update {
            it.copy(
                voiceActive = listening,
                voiceStatusLabel = if (listening) "LISTENING • WHISPER STT" else "STANDBY • WHISPER <-> KOKORO"
            )
        }
    }

    fun clearToast() {
        _state.update { it.copy(statusToast = null) }
    }

    fun addGotcha(code: String, rule: String) {
        val cleanCode = code.trim().uppercase().ifEmpty { "ERR_CUSTOM" }
        val cleanRule = rule.trim()
        if (cleanRule.isEmpty()) return
        val item = GotchaItem(
            id = "G-%02d".format(_state.value.gotchas.size + 1),
            code = cleanCode,
            rule = cleanRule,
            hits = 1,
            severity = "HIGH"
        )
        _state.update { it.copy(gotchas = listOf(item) + it.gotchas, statusToast = "Logged $cleanCode to gotchas.db") }
    }
}
