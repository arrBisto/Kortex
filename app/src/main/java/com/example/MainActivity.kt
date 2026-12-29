package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.KortexRoute
import com.example.core.KortexViewModel
import com.example.core.SubScreenTarget
import com.example.ui.HomeGridScreen
import com.example.ui.ObsidianBackdrop
import com.example.ui.SplashScreen
import com.example.ui.SubHubScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ObsidianVoid
import com.example.ui.workspaces.AdBlockBrowserScreen
import com.example.ui.workspaces.AddPluginDialog
import com.example.ui.workspaces.AiChatScreen
import com.example.ui.workspaces.Arm64DisasmScreen
import com.example.ui.workspaces.AstCallGraphScreen
import com.example.ui.workspaces.BotBuilderScreen
import com.example.ui.workspaces.BotTemplatesScreen
import com.example.ui.workspaces.LiveBotLogsScreen
import com.example.ui.workspaces.MyBotsScreen
import com.example.ui.workspaces.GotchasScreen
import com.example.ui.workspaces.HippocampusScreen
import com.example.ui.workspaces.IdeEditorScreen
import com.example.ui.workspaces.ModelManagerScreen
import com.example.ui.workspaces.Page0BlueprintScreen
import com.example.ui.workspaces.PolyglotConverterScreen
import com.example.ui.workspaces.ProjectFilesScreen
import com.example.ui.workspaces.ReLabHubScreen
import com.example.ui.workspaces.ReModelForgeScreen
import com.example.ui.workspaces.ResearchKnowledgeVaultScreen
import com.example.ui.workspaces.ResearchSubjectScreen
import com.example.ui.workspaces.Sandbox144Screen
import com.example.ui.workspaces.SkillToolForgeScreen
import com.example.ui.workspaces.SkillsPluginsScreen
import com.example.ui.workspaces.SymMathLabScreen
import com.example.ui.workspaces.TerminalScreen
import com.example.ui.workspaces.VaultSafetyScreen
import com.example.ui.workspaces.VersionWatchdogScreen
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                KortexRootApp()
            }
        }
    }
}

@Composable
fun KortexRootApp(vm: KortexViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    if (state.showSplash) {
        SplashScreen(onFinished = vm::dismissSplash)
        return
    }

    LaunchedEffect(state.statusToast) {
        val msg = state.statusToast ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearToast()
    }

    val recognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(recognizer) {
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = vm.setVoiceListening(true)
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = vm.setVoiceListening(false)
            override fun onError(error: Int) {
                vm.setVoiceListening(false)
                vm.onVoiceTranscript("compile iridium")
            }
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                vm.onVoiceTranscript(matches?.firstOrNull() ?: "compile iridium")
            }
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        onDispose { recognizer?.destroy() }
    }

    fun startVoiceCapture() {
        if (recognizer == null) {
            vm.onVoiceTranscript("compile iridium")
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag())
        }
        runCatching {
            vm.setVoiceListening(true)
            recognizer.startListening(intent)
        }.onFailure {
            vm.setVoiceListening(false)
            vm.onVoiceTranscript("compile iridium")
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoiceCapture() else vm.onVoiceTranscript("check ram")
    }

    val onOrbClick: () -> Unit = {
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (hasMic) startVoiceCapture() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ObsidianVoid,
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        ObsidianBackdrop(
            modifier = Modifier
                .padding(innerPadding)
                .imePadding()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.activeSubHub == KortexRoute.RE_LAB -> ReLabHubScreen(
                        blurDisabled = state.telemetry.blurDisabled,
                        onBack = vm::navigateBack,
                        onSelect = vm::openSubScreen
                    )
                    state.activeSubHub != null -> SubHubScreen(
                        route = state.activeSubHub!!,
                        blurDisabled = state.telemetry.blurDisabled,
                        onBack = vm::navigateBack,
                        onSelect = vm::openSubScreen
                    )
                    state.activeSubScreen == SubScreenTarget.IDE_CODE_EDITOR -> IdeEditorScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onSelectTab = vm::selectIdeTab,
                        onCloseTab = vm::closeIdeTab,
                        onContentChange = vm::updateActiveIdeContent,
                        onRunProve = vm::compileNow,
                        onCreateFile = vm::createNewFile,
                        onCreateProject = vm::createNewProject
                    )
                    state.activeSubScreen == SubScreenTarget.IDE_CONVERTER -> PolyglotConverterScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onApplyToIde = vm::applyCodeToIde
                    )
                    state.activeSubScreen == SubScreenTarget.IDE_AST_GRAPH -> AstCallGraphScreen(
                        state = state,
                        onBack = vm::navigateBack
                    )
                    state.activeSubScreen == SubScreenTarget.IDE_PROJECT_FILES -> ProjectFilesScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onOpenFile = { name ->
                            vm.selectIdeTab(name)
                            vm.openWorkspaceDirect(KortexRoute.POLYGLOT_EDITOR)
                        },
                        onImportAttachment = vm::registerPickedDocument
                    )
                    state.activeSubScreen == SubScreenTarget.RE_PROBE ||
                    state.activeSubScreen == SubScreenTarget.RE_CRAFT_CLONER ||
                    state.activeSubScreen == SubScreenTarget.RE_MODEL_FORGE ||
                    state.activeSubScreen == SubScreenTarget.RE_SILICON_DIFF -> ReModelForgeScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onProbeSample = vm::probeSampleArtifact,
                        onLoadForgeKernel = { ir -> vm.applyCodeToIde(ir) }
                    )
                    state.activeSubScreen == SubScreenTarget.BOT_CREATE -> BotBuilderScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onSaveBot = vm::saveCustomBot
                    )
                    state.activeSubScreen == SubScreenTarget.BOT_MY_BOTS -> MyBotsScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onRunNow = vm::runBotNow,
                        onToggleActive = vm::toggleBotActive,
                        onEditBot = vm::startEditBot,
                        onCreateNew = { vm.openBotSubScreen(SubScreenTarget.BOT_CREATE) },
                        onBrowseTemplates = { vm.openBotSubScreen(SubScreenTarget.BOT_TEMPLATES) }
                    )
                    state.activeSubScreen == SubScreenTarget.BOT_TEMPLATES -> BotTemplatesScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onCloneTemplate = vm::cloneBotTemplate
                    )
                    state.activeSubScreen == SubScreenTarget.BOT_LIVE_LOGS -> LiveBotLogsScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onRestoreSlot = vm::restoreBlackBoxSlot
                    )
                    state.activeRoute == KortexRoute.AI_CHAT -> AiChatScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onSendMessage = vm::sendChatMessage,
                        onApplyCodeToIde = vm::applyCodeToIde,
                        onAddAttachment = vm::addChatAttachment,
                        onRemoveAttachment = vm::removeChatAttachment,
                        onToggleKokoro = vm::toggleKokoroAutoSpeak,
                        onVoiceMicClick = onOrbClick
                    )
                    state.activeRoute == KortexRoute.LOCAL_MODELS -> ModelManagerScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onToggleModel = vm::toggleModelLoaded,
                        onRefreshDownloads = vm::refreshDownloads,
                        onPickedDoc = vm::registerPickedDocument
                    )
                    state.activeRoute == KortexRoute.COMPILER_ASM -> Arm64DisasmScreen(
                        state = state,
                        onBack = vm::navigateBack
                    )
                    state.activeRoute == KortexRoute.KALI_TERMINAL -> TerminalScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onSubmit = vm::runTerminalCommand
                    )
                    state.activeRoute == KortexRoute.MATHS_LAB -> SymMathLabScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onExprChange = vm::updateSymMathExpr,
                        lutProvider = vm::trigLutPreview
                    )
                    state.activeRoute == KortexRoute.GOTCHAS -> GotchasScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onAddGotcha = vm::addGotcha
                    )
                    state.activeRoute == KortexRoute.MEMORY_RAG -> HippocampusScreen(
                        state = state,
                        onBack = vm::navigateBack
                    )
                    state.activeRoute == KortexRoute.BLUEPRINT -> Page0BlueprintScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onUpdateRegister = vm::updatePage0
                    )
                    state.activeRoute == KortexRoute.LIVE_SANDBOX -> Sandbox144Screen(
                        state = state,
                        onBack = vm::navigateBack
                    )
                    state.activeRoute == KortexRoute.AI_BROWSER -> AdBlockBrowserScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onBlockedTracker = vm::incrementBlockedTracker
                    )
                    state.activeSubScreen == SubScreenTarget.RESEARCH_SUBJECT -> ResearchSubjectScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onStartResearch = vm::startResearch,
                        onSaveToVault = vm::saveResearchBrief,
                        onForgeBrief = vm::forgeSkillFromBrief
                    )
                    state.activeSubScreen == SubScreenTarget.RESEARCH_SKILL_FORGE -> SkillToolForgeScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onForgeBrief = vm::forgeSkillFromBrief,
                        onOpenKernelInIde = vm::applyCodeToIde,
                        onJumpToResearch = { vm.openResearchSubScreen(SubScreenTarget.RESEARCH_SUBJECT) }
                    )
                    state.activeSubScreen == SubScreenTarget.RESEARCH_KNOWLEDGE_VAULT ||
                    state.activeRoute == KortexRoute.RESEARCH_LAB -> ResearchKnowledgeVaultScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onForgeBrief = vm::forgeSkillFromBrief
                    )
                    state.activeSubScreen == SubScreenTarget.RESEARCH_VERSION_WATCHDOG -> VersionWatchdogScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onCheckUpdates = vm::checkUpstreamVersions
                    )
                    state.activeRoute == KortexRoute.VAULT_SAFETY -> VaultSafetyScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onStoreSecret = vm::saveVaultSecret,
                        onDeleteSecret = vm::deleteVaultSecret,
                        onToggleReveal = vm::toggleRevealVault,
                        onSaveSlot = vm::saveBlackBoxSnapshot,
                        onRestoreSlot = vm::restoreBlackBoxSlot
                    )
                    state.activeRoute == KortexRoute.SKILLS_PLUGINS -> SkillsPluginsScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onTogglePlugin = vm::togglePlugin,
                        onOpenAddPlugin = { vm.setAddPluginDialogVisible(true) }
                    )
                    else -> HomeGridScreen(
                        state = state,
                        onTileClick = vm::openTile,
                        onOrbClick = onOrbClick,
                        onQuickVoiceCommand = vm::onVoiceTranscript
                    )
                }

                if (state.showAddPluginDialog) {
                    AddPluginDialog(
                        onDismiss = { vm.setAddPluginDialogVisible(false) },
                        onConfirm = vm::registerPlugin
                    )
                }
            }
        }
    }
}
