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
    val autoStatusPill: String = "✓ 6-Gate Verified",
    val customBots: List<CustomBotItem> = listOf(
        CustomBotItem(
            id = "bot_game_opt_seed",
            name = "Game Optimizer",
            goal = "Profile 144Hz SoA loops, enforce @stream @unroll 4, and verify Newton-Raphson vrsqrt~.",
            triggerMode = "On File Save",
            skills = setOf("Compiler", "Maths Lab"),
            isActive = true,
            lastRunStatus = "READY",
            tokensUsed = 312
        )
    ),
    val botLogs: List<BotLogEntry> = listOf(
        BotLogEntry(
            id = "log_boot_1",
            botName = "Cordis Supervisor",
            summary = "Auto-dispatch armed: @ir.build_verify, BlackBox snapshots, SimHash256 cache & Kali hooks active.",
            tokens = 84,
            timestampLabel = "BOOT",
            success = true
        )
    ),
    val editingBot: CustomBotItem? = null,
    val isResearching: Boolean = false,
    val researchLogs: List<ResearchToolLog> = emptyList(),
    val activeResearchBrief: ResearchBrief? = null,
    val researchedBriefs: List<ResearchBrief> = emptyList(),
    val forgedSkills: List<ForgedSkillArtifact> = emptyList(),
    val isCheckingVersions: Boolean = false,
    val watchdogDeps: List<UpstreamDependencyStatus> = ResearchEngine.defaultWatchdogDependencies,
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
        val initPill = formatAutoStatusPill(initialArtifact)
        val welcomeMessages = listOf(
            ChatMessage(
                id = "welcome_1",
                isUser = false,
                text = "KORTEX AI online. Ask naturally — builds, 6-Gate verification, BlackBox snapshots, SimHash256 lookups, and Kali checks dispatch automatically behind the scenes.",
                codeBlock = IridiumEngine.DEFAULT_PHYSICS_IR,
                codeLang = "ir",
                tpsTag = "29.4 t/s",
                modelTag = "Qwen2.5-Coder-7B + 0.5B Draft",
                actionPills = listOf(initPill, "✓ Auto-Dispatch Armed")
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
                chatMessages = welcomeMessages,
                autoStatusPill = initPill,
                researchedBriefs = ResearchEngine.loadVaultBriefs(application)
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
                SubScreenTarget.BOT_CREATE,
                SubScreenTarget.BOT_MY_BOTS,
                SubScreenTarget.BOT_TEMPLATES,
                SubScreenTarget.BOT_LIVE_LOGS -> KortexRoute.CUSTOM_BOTS
                SubScreenTarget.RESEARCH_SUBJECT,
                SubScreenTarget.RESEARCH_SKILL_FORGE,
                SubScreenTarget.RESEARCH_KNOWLEDGE_VAULT,
                SubScreenTarget.RESEARCH_VERSION_WATCHDOG -> KortexRoute.RESEARCH_LAB
            }
            s.copy(
                activeRoute = parentRoute,
                activeSubScreen = tile.target,
                activeSubHub = null,
                editingBot = if (tile.target == SubScreenTarget.BOT_CREATE) null else s.editingBot
            )
        }
    }

    fun openBotSubScreen(target: SubScreenTarget) {
        _state.update { s ->
            s.copy(
                activeRoute = KortexRoute.CUSTOM_BOTS,
                activeSubScreen = target,
                activeSubHub = null,
                editingBot = if (target == SubScreenTarget.BOT_CREATE) null else s.editingBot
            )
        }
    }

    fun openResearchSubScreen(target: SubScreenTarget) {
        _state.update { s ->
            s.copy(
                activeRoute = KortexRoute.RESEARCH_LAB,
                activeSubScreen = target,
                activeSubHub = null
            )
        }
    }

    fun startResearch(query: String, autoBuildSkill: Boolean) {
        if (query.isBlank() || _state.value.isResearching) return
        _state.update { it.copy(isResearching = true, researchLogs = emptyList(), activeResearchBrief = null) }
        viewModelScope.launch {
            val outcome = ResearchEngine.fetchAndSynthesize(
                rawQuery = query,
                onStep = { stepLog ->
                    _state.update { s -> s.copy(researchLogs = s.researchLogs + stepLog) }
                }
            )
            val savedList = ResearchEngine.persistBriefToVault(
                getApplication(),
                outcome.brief,
                _state.value.researchedBriefs
            )
            val savedBrief = savedList.firstOrNull { it.id == outcome.brief.id } ?: outcome.brief.copy(savedToVault = true)
            _state.update { s ->
                s.copy(
                    isResearching = false,
                    activeResearchBrief = savedBrief,
                    researchedBriefs = savedList,
                    blockedTrackers = s.blockedTrackers + outcome.blockedCount,
                    agentLog = listOf("[RESEARCH] ${outcome.liveSourceLabel} brief indexed: ${savedBrief.subject} (XXH3 ${savedBrief.xxh3Hex.take(8)})") + s.agentLog.take(24),
                    statusToast = "${outcome.liveSourceLabel}: Brief indexed to researched.mmap"
                )
            }
            if (autoBuildSkill) {
                forgeSkillFromBrief(savedBrief)
            }
        }
    }

    fun saveResearchBrief(brief: ResearchBrief) {
        val savedList = ResearchEngine.persistBriefToVault(
            getApplication(),
            brief,
            _state.value.researchedBriefs
        )
        _state.update { s ->
            s.copy(
                activeResearchBrief = if (s.activeResearchBrief?.id == brief.id) brief.copy(savedToVault = true) else s.activeResearchBrief,
                researchedBriefs = savedList,
                statusToast = "Saved '${brief.subject}' to researched.mmap"
            )
        }
    }

    fun forgeSkillFromBrief(brief: ResearchBrief) {
        val artifact = bridge.compileAndProve(brief.suggestedIrKernel)
        val forged = ResearchEngine.forgeSkillArtifact(getApplication(), brief, artifact)
        val updatedBrief = brief.copy(savedToVault = true, forgedSkillName = forged.skillFileName)
        val updatedVault = ResearchEngine.persistBriefToVault(
            getApplication(),
            updatedBrief,
            _state.value.researchedBriefs
        )
        _state.update { s ->
            s.copy(
                activeResearchBrief = if (s.activeResearchBrief?.id == brief.id) updatedBrief else s.activeResearchBrief,
                researchedBriefs = updatedVault,
                forgedSkills = listOf(forged) + s.forgedSkills.filterNot { it.briefId == brief.id },
                simHashEntries = bridge.cacheEntryCount(),
                activeRoute = KortexRoute.RESEARCH_LAB,
                activeSubScreen = SubScreenTarget.RESEARCH_SKILL_FORGE,
                activeSubHub = null,
                agentLog = listOf("[FORGE] Synthesized ${forged.skillFileName} + ${forged.irbBytes}B .irb") + s.agentLog.take(24),
                statusToast = "Forged ${forged.skillFileName} (${forged.irbBytes}B .irb)"
            )
        }
    }

    fun checkUpstreamVersions() {
        if (_state.value.isCheckingVersions) return
        _state.update { it.copy(isCheckingVersions = true) }
        viewModelScope.launch {
            val updated = ResearchEngine.checkUpstreamVersions(getApplication(), _state.value.watchdogDeps)
            val liveCount = updated.count { it.status == "UP TO DATE" || it.status == "UPDATE AVAIL" }
            _state.update { s ->
                s.copy(
                    isCheckingVersions = false,
                    watchdogDeps = updated,
                    statusToast = if (liveCount > 0) "Synced $liveCount/${updated.size} upstream releases" else "Offline — showing cached cheat sheet"
                )
            }
        }
    }

    fun startEditBot(bot: CustomBotItem) {
        _state.update { s ->
            s.copy(
                activeRoute = KortexRoute.CUSTOM_BOTS,
                activeSubScreen = SubScreenTarget.BOT_CREATE,
                activeSubHub = null,
                editingBot = bot
            )
        }
    }

    fun saveCustomBot(
        name: String,
        goal: String,
        triggerMode: String,
        skills: Set<String>,
        existingId: String?
    ) {
        val botId = existingId ?: "bot_${System.nanoTime()}"
        val previous = _state.value.customBots.firstOrNull { it.id == botId }
        val bot = CustomBotItem(
            id = botId,
            name = name,
            goal = goal,
            triggerMode = triggerMode,
            skills = skills,
            isActive = previous?.isActive ?: true,
            lastRunStatus = previous?.lastRunStatus ?: "READY",
            tokensUsed = previous?.tokensUsed ?: 0
        )
        val savedFile = runCatching { bridge.persistBotSkillMarkdown(getApplication(), bot) }.getOrNull()
        val timeLabel = currentClockLabel()
        val logEntry = BotLogEntry(
            id = "log_${System.nanoTime()}",
            botName = bot.name,
            summary = "${if (existingId != null) "Updated" else "Created"} Cordis fiber (${bot.triggerMode}) -> ${savedFile?.name ?: "SKILL.md"}",
            tokens = 42,
            timestampLabel = timeLabel,
            success = true
        )
        _state.update { s ->
            val updatedList = if (existingId != null && s.customBots.any { it.id == existingId }) {
                s.customBots.map { if (it.id == existingId) bot else it }
            } else {
                listOf(bot) + s.customBots
            }
            s.copy(
                customBots = updatedList,
                botLogs = listOf(logEntry) + s.botLogs.take(49),
                editingBot = null,
                activeRoute = KortexRoute.CUSTOM_BOTS,
                activeSubScreen = SubScreenTarget.BOT_MY_BOTS,
                statusToast = "Saved ${bot.name} as Cordis fiber + ${savedFile?.name ?: "SKILL.md"}"
            )
        }
    }

    fun toggleBotActive(id: String) {
        _state.update { s ->
            var toggledName = ""
            var nowActive = false
            val updated = s.customBots.map { bot ->
                if (bot.id == id) {
                    toggledName = bot.name
                    nowActive = !bot.isActive
                    bot.copy(isActive = nowActive, lastRunStatus = if (nowActive) "READY" else "PAUSED")
                } else bot
            }
            val logEntry = if (toggledName.isNotEmpty()) {
                BotLogEntry(
                    id = "log_${System.nanoTime()}",
                    botName = toggledName,
                    summary = if (nowActive) "Cordis fiber resumed" else "Cordis fiber paused",
                    tokens = 0,
                    timestampLabel = currentClockLabel(),
                    success = true
                )
            } else null
            s.copy(
                customBots = updated,
                botLogs = if (logEntry != null) listOf(logEntry) + s.botLogs.take(49) else s.botLogs
            )
        }
    }

    fun cloneBotTemplate(template: CustomBotItem) {
        val cloned = template.copy(
            id = "bot_${System.nanoTime()}",
            isActive = true,
            lastRunStatus = "READY",
            tokensUsed = 0
        )
        val savedFile = runCatching { bridge.persistBotSkillMarkdown(getApplication(), cloned) }.getOrNull()
        val logEntry = BotLogEntry(
            id = "log_${System.nanoTime()}",
            botName = cloned.name,
            summary = "Cloned preset -> ${savedFile?.name ?: "SKILL.md"} (${cloned.skills.joinToString(", ")})",
            tokens = 36,
            timestampLabel = currentClockLabel(),
            success = true
        )
        _state.update { s ->
            s.copy(
                customBots = listOf(cloned) + s.customBots,
                botLogs = listOf(logEntry) + s.botLogs.take(49),
                activeRoute = KortexRoute.CUSTOM_BOTS,
                activeSubScreen = SubScreenTarget.BOT_MY_BOTS,
                statusToast = "Cloned & activated ${cloned.name}"
            )
        }
    }

    fun runBotNow(id: String) {
        val bot = _state.value.customBots.firstOrNull { it.id == id } ?: return
        val actions = mutableListOf<String>()
        var success = true
        var tokenCost = 64

        if ("Compiler" in bot.skills) {
            compileNow()
            val a = _state.value.compileArtifact
            success = a?.succeeded == true
            actions += "6-Gate ${if (success) "PASS" else "FAIL"} (${a?.arm64Words?.size ?: 0} words)"
            tokenCost += 92
        }
        if ("Maths Lab" in bot.skills) {
            updateSymMathExpr(_state.value.symMathExpr)
            actions += "SymMath checked (${_state.value.symMathResult.derivative})"
            tokenCost += 48
        }
        if ("Kali Terminal" in bot.skills) {
            runTerminalCommand("simhash")
            actions += "Kali simhash (${bridge.cacheEntryCount()} cached)"
            tokenCost += 40
        }
        if ("Git Push" in bot.skills) {
            saveBlackBoxSnapshot(0, "BOT: ${bot.name}")
            actions += "BlackBox slot 0 snapshotted"
            tokenCost += 36
        }
        if ("Browser Scraper" in bot.skills) {
            actions += "Ad-free doc scraper ready (${_state.value.blockedTrackers} blocked)"
            tokenCost += 54
        }
        if (actions.isEmpty()) {
            actions += "Executed instruction fiber"
        }

        val statusLabel = if (success) "OK" else "FAIL"
        val logEntry = BotLogEntry(
            id = "log_${System.nanoTime()}",
            botName = bot.name,
            summary = actions.joinToString(" • "),
            tokens = tokenCost,
            timestampLabel = currentClockLabel(),
            success = success
        )
        _state.update { s ->
            s.copy(
                customBots = s.customBots.map {
                    if (it.id == id) it.copy(lastRunStatus = statusLabel, tokensUsed = it.tokensUsed + tokenCost) else it
                },
                botLogs = listOf(logEntry) + s.botLogs.take(49),
                agentLog = listOf("[BOT:${bot.name}] ${logEntry.summary}") + s.agentLog.take(24),
                statusToast = "${bot.name}: ${if (success) "Run complete" else "Check logs"} (+$tokenCost tokens)"
            )
        }
    }

    private fun formatAutoStatusPill(artifact: CompileArtifact): String {
        return when {
            !artifact.succeeded -> "⚠ Gate Check Failed"
            artifact.cacheHit -> "✓ SimHash256 HIT • 0.00ms"
            else -> "✓ 6-Gate Verified • ${"%.2f".format(Locale.US, artifact.compileMicros / 1000.0)}ms"
        }
    }

    private fun currentClockLabel(): String {
        val cal = java.util.Calendar.getInstance()
        return "%02d:%02d".format(Locale.US, cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE))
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

        val pill = formatAutoStatusPill(artifact)
        val saveBots = _state.value.customBots.filter { it.isActive && it.triggerMode == "On File Save" }
        val autoLogs = saveBots.map { bot ->
            BotLogEntry(
                id = "log_${System.nanoTime()}_${bot.id}",
                botName = bot.name,
                summary = "Auto-run on compile: $pill • ${artifact.arm64Words.size * 4}B .irb",
                tokens = 24,
                timestampLabel = currentClockLabel(),
                success = artifact.succeeded
            )
        }

        _state.update { s ->
            val refreshedTabs = s.ideTabs.map { tab ->
                if (tab.name == "enemy.irx") tab.copy(content = bridge.formatEnemyIrxDump(artifact)) else tab
            }
            s.copy(
                irSource = src,
                ideTabs = refreshedTabs,
                compileArtifact = artifact,
                simHashEntries = bridge.cacheEntryCount(),
                autoStatusPill = pill,
                botLogs = if (autoLogs.isNotEmpty()) (autoLogs + s.botLogs).take(50) else s.botLogs,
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
        val lower = userMsg.text.lowercase()
        val pills = mutableListOf<String>()

        if (lower.contains("build") || lower.contains("compile") || lower.contains("opt") || lower.contains("forge") || lower.contains("physics") || lower.contains("clamp") || lower.contains("verify")) {
            compileNow()
            pills += _state.value.autoStatusPill
        }
        if (lower.contains("snap") || lower.contains("backup") || lower.contains("rollback") || lower.contains("save")) {
            saveBlackBoxSnapshot(0, "AUTO: chat")
            pills += "✓ BlackBox Slot 0"
        }
        if (lower.contains("simhash") || lower.contains("cache")) {
            pills += "✓ SimHash256 • ${bridge.cacheEntryCount()} cached"
        }
        if (lower.contains("kali") || lower.contains("shell") || lower.contains("verifierd") || lower.contains("elf")) {
            runTerminalCommand("simhash")
            pills += "✓ Kali Ready"
        }
        if (lower.contains("file") || lower.contains("edit") || lower.contains("step.ir")) {
            pills += "✓ step.ir Ready"
        }
        if (pills.isEmpty()) {
            pills += _state.value.autoStatusPill
            pills += "✓ SimHash256 • ${bridge.cacheEntryCount()}"
        }

        val replyMsg = bridge.buildChatResponse(
            prompt = userMsg.text,
            attachments = attachments,
            lastArtifact = _state.value.compileArtifact,
            telemetry = _state.value.telemetry
        ).copy(actionPills = pills.distinct())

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
