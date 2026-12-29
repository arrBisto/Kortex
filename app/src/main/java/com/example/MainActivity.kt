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
import androidx.core.view.WindowCompat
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.KortexRoute
import com.example.core.KortexViewModel
import com.example.ui.HomeGridScreen
import com.example.ui.ObsidianBackdrop
import com.example.ui.SubHubScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ObsidianVoid
import com.example.ui.workspaces.AdBlockBrowserScreen
import com.example.ui.workspaces.AgentControlScreen
import com.example.ui.workspaces.AiChatScreen
import com.example.ui.workspaces.Arm64DisasmScreen
import com.example.ui.workspaces.BlackBoxScreen
import com.example.ui.workspaces.GotchasScreen
import com.example.ui.workspaces.HippocampusScreen
import com.example.ui.workspaces.IdeEditorScreen
import com.example.ui.workspaces.ModelManagerScreen
import com.example.ui.workspaces.Page0BlueprintScreen
import com.example.ui.workspaces.ReModelForgeScreen
import com.example.ui.workspaces.Sandbox144Screen
import com.example.ui.workspaces.SecretVaultScreen
import com.example.ui.workspaces.SymMathLabScreen
import com.example.ui.workspaces.TerminalPtyScreen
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
                    state.activeSubHub != null -> {
                        val hub = state.activeSubHub!!
                        SubHubScreen(
                            route = hub,
                            blurDisabled = state.telemetry.blurDisabled,
                            onBack = vm::navigateBack,
                            onSelect = { tile ->
                                if (hub == KortexRoute.AGENT_CONTROL && tile.label.startsWith("@cmd")) {
                                    vm.runAgentCommand(tile.label)
                                }
                                vm.openWorkspaceDirect(hub, presetIr = tile.presetIr)
                            }
                        )
                    }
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
                    state.activeRoute == KortexRoute.POLYGLOT_EDITOR -> IdeEditorScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onSelectTab = vm::selectIdeTab,
                        onCloseTab = vm::closeIdeTab,
                        onContentChange = vm::updateActiveIdeContent,
                        onRunProve = vm::compileNow,
                        onCreateFile = vm::createNewFile,
                        onCreateProject = vm::createNewProject
                    )
                    state.activeRoute == KortexRoute.AGENT_CONTROL -> AgentControlScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onRunCommand = vm::runAgentCommand
                    )
                    state.activeRoute == KortexRoute.MODEL_MANAGER -> ModelManagerScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onToggleModel = vm::toggleModelLoaded,
                        onRefreshDownloads = vm::refreshDownloads,
                        onPickedDoc = vm::registerPickedDocument
                    )
                    state.activeRoute == KortexRoute.ARM64_DISASM -> Arm64DisasmScreen(
                        state = state,
                        onBack = vm::navigateBack
                    )
                    state.activeRoute == KortexRoute.TERMINAL_PTY -> TerminalPtyScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onSubmit = vm::runTerminalCommand
                    )
                    state.activeRoute == KortexRoute.SYMMATH_LAB -> SymMathLabScreen(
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
                    state.activeRoute == KortexRoute.HIPPOCAMPUS -> HippocampusScreen(
                        state = state,
                        onBack = vm::navigateBack
                    )
                    state.activeRoute == KortexRoute.PAGE0_BLUEPRINT -> Page0BlueprintScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onUpdateRegister = vm::updatePage0
                    )
                    state.activeRoute == KortexRoute.RE_MODEL_FORGE -> ReModelForgeScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onProbeSample = vm::probeSampleArtifact,
                        onLoadForgeKernel = { ir -> vm.applyCodeToIde(ir) }
                    )
                    state.activeRoute == KortexRoute.SANDBOX_144 -> Sandbox144Screen(
                        state = state,
                        onBack = vm::navigateBack
                    )
                    state.activeRoute == KortexRoute.ADBLOCK_BROWSER -> AdBlockBrowserScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onBlockedTracker = vm::incrementBlockedTracker
                    )
                    state.activeRoute == KortexRoute.SECRET_VAULT -> SecretVaultScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onStore = vm::saveVaultSecret,
                        onDelete = vm::deleteVaultSecret,
                        onToggleReveal = vm::toggleRevealVault
                    )
                    state.activeRoute == KortexRoute.BLACKBOX -> BlackBoxScreen(
                        state = state,
                        onBack = vm::navigateBack,
                        onSaveSlot = vm::saveBlackBoxSnapshot,
                        onRestoreSlot = vm::restoreBlackBoxSlot
                    )
                    else -> HomeGridScreen(
                        state = state,
                        onTileClick = vm::openTile,
                        onOrbClick = onOrbClick,
                        onQuickVoiceCommand = vm::onVoiceTranscript
                    )
                }
            }
        }
    }
}
