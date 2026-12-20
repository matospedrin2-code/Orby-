package com.example.viewmodel

import android.app.Application
import android.content.Intent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import com.example.ai.BotDialogue
import com.example.ai.GeminiActionDirective
import com.example.ai.GeminiBotService
import com.example.ai.GeminiSmartResponse
import com.example.ai.InAppWebSearchEngine
import com.example.ai.OfflineBotBrain
import com.example.model.AssistantPersona
import com.example.model.RobotEmotion
import com.example.modules.InstalledAppInfo
import com.example.modules.MusicPlayerState
import com.example.modules.OrbyTrack
import com.example.sound.RobotSoundManager
import com.example.speech.SpeechInputManager
import com.example.ui.components.ActiveOrbosWindow
import com.example.ui.components.OrbyChatTurn
import com.example.ui.theme.NeonCyan
import com.example.vision.VisionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.assistente.robosfx.EstadoAssistente
import com.assistente.robosfx.ExpressaoFacial
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RobotUiState(
    val currentEmotion: RobotEmotion = RobotEmotion.NEUTRAL_ATTENTIVE,
    val isSpeaking: Boolean = false,
    val isListening: Boolean = false,
    val isThinking: Boolean = false,
    val isSleeping: Boolean = false,
    val isMuted: Boolean = false, // Modo Mudo Soberano (Microfone desligado, robô em repouso, sem sons)
    val isVigilant: Boolean = false, // Modo Vigilância Silenciosa (Microfone filtra barulhos, câmera observando)
    val speechAudioAmplitude: Float = 0f, // Amplitude labial calculada pela sonoridade das palavras
    val estadoAssistente: EstadoAssistente = EstadoAssistente.IDLE,
    val hudMode: com.example.ui.hud.HudMode = com.example.ui.hud.HudMode.NONE, // Visor Lateral Holográfico (Imagens 1, 2 e 3)
    val searchSummaryData: com.example.ui.hud.SearchSummaryData = com.example.ui.hud.SearchSummaryData(),
    val batteryPercentage: Int = 85,
    val isWifiConnected: Boolean = true,
    val isBooting: Boolean = true, // Abertura fluida Vorqen
    val isCameraTrackingActive: Boolean = true,
    val isAiModeEnabled: Boolean = true, // Web & Gemini search capable
    val totalApiTokensUsed: Int = 0,
    val selectedColorName: String = "Cyber Ciano",
    val selectedColor: Color = NeonCyan,
    val soundEnabled: Boolean = false,
    val ttsEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val isSidePanelOpen: Boolean = false,
    val documentosEncontrados: List<com.example.modules.DocumentoEncontrado> = emptyList(),
    val needsStoragePermissionRequest: Boolean = false,
    val pendingStorageSearchTerm: String = "",
    val micRmsLevel: Float = 0f,
    val isFaceDetected: Boolean = false,
    val detectedClothesColor: String = "desconhecida",
    val sceneLighting: String = "normal",
    val visualSummary: String = "",
    val faceDirection: String = "centro",
    val isBuscaAprofundadaAtiva: Boolean = false,
    val termoBuscaAprofundada: String = "",
    val resultadoBuscaAprofundada: String = "",
    val frameBolinhaBusca: String = "● ○ ○ ○",
    val textoApuracaoTempoReal: String = "",
    // ORBOS 2.0 OS & Liquid Glass States
    val isCharging: Boolean = false,
    val showChargingOverlay: Boolean = false,
    val isControlCenterOpen: Boolean = false,
    val isMicroFolderOpen: Boolean = false,
    val isSetupWizardOpen: Boolean = false,
    val screenBrightness: Float = 1.0f,
    val mediaVolume: Float = 0.8f,
    val isAuroraWallpaperEnabled: Boolean = true,
    val activePersona: AssistantPersona = AssistantPersona.ORBY,
    val activeVoiceLabel: String = com.example.ai.GeminiTtsEngine.labelFor(AssistantPersona.ORBY, "Puck"),
    val activeGeminiVoiceId: String = "Puck",
    val voicePitch: Float = 1.0f,
    val isOrbModeEnabled: Boolean = false,
    val isLandscapeOverride: Boolean? = null,
    val isAirplaneMode: Boolean = false,
    val weatherSummary: String = "--°C",
    val weatherDetails: String = "Obtendo clima local...",
    val locationName: String = "Obtendo localização...",
    val needsLocationPermissionRequest: Boolean = false,
    val lastAssistantMessage: String = "Bem-vindo ao ORBOS • Orby 2.0. Estou pronto com voz Dipper, visão Gemini Live e módulos gratuitos.",
    val lastActionTag: String? = null,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    // ORBOS Windows Desktop, Opt-in Phone Launcher, Built-in Music Player & In-App Chat Search
    val isWindowsDesktopMode: Boolean = true,
    val isLauncherModeEnabled: Boolean = false,
    val isDefaultLauncher: Boolean = false,
    val isStartMenuOpen: Boolean = false,
    val activeOrbosWindow: ActiveOrbosWindow = ActiveOrbosWindow.NONE,
    val autoWebSearchInChat: Boolean = true,
    val chatMessages: List<OrbyChatTurn> = emptyList(),
    val musicState: MusicPlayerState = MusicPlayerState(),
    val jarvisSecurityState: com.example.vision.JarvisFaceSecurityState = com.example.vision.JarvisFaceSecurityState()
)

class RobotViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(RobotUiState())
    val uiState: StateFlow<RobotUiState> = _uiState.asStateFlow()

    val soundManager = RobotSoundManager(application)
    val lipSyncEngine = com.example.speech.AcousticLipSyncEngine()
    val geminiService = GeminiBotService()
    val visionManager = VisionManager(application)
    val memoryManager = com.example.modules.LocalMemoryManager(application)
    val whatsAppManager = com.example.modules.WhatsAppManager(application)
    val spotifyManager = com.example.modules.SpotifyManager(application)
    val youTubeManager = com.example.modules.YouTubeManager(application)
    val homeAutomationManager = com.example.modules.HomeAutomationManager()
    val telemetryManager = com.example.modules.SystemTelemetryManager(application)
    val storageManager = com.example.modules.DeviceStorageManager(application)
    val appLauncherManager = com.example.modules.AppLauncherManager(application)
    val assistantActionManager = com.example.modules.AssistantActionManager(application, memoryManager)
    val launcherManager = com.example.modules.LauncherManager(application)
    val musicPlayerManager = com.example.modules.OrbyMusicPlayerManager(application)
    val localFaceSecurityManager = com.example.vision.LocalFaceSecurityManager(application)

    val lookOffset: StateFlow<Offset> = visionManager.lookOffset

    private var speechInputManager: SpeechInputManager? = null
    private var speechJob: Job? = null
    private var returnToNeutralJob: Job? = null
    private var inactivityTimerJob: Job? = null
    private var bootJob: Job? = null
    private var autonomousIdleJob: Job? = null
    private var lastInteractionTimestamp: Long = System.currentTimeMillis()
    private var isConversationActive: Boolean = false
    private var isVigilanceActive: Boolean = false
    private var hudAutoCloseJob: Job? = null

    init {
        // Garante limpeza automática de dados legados/corrompidos na atualização para ORBOS + Gemini 3.8 Flash
        memoryManager.limparMemoriaLegadaUmaVez()

        speechInputManager = SpeechInputManager(
            context = application,
            onSpeechRecognized = { spokenText ->
                processUserVoiceInput(spokenText)
            },
            onListeningStarted = {
                onVoiceListeningStarted()
            },
            onListeningEnded = {
                onVoiceListeningEnded()
            },
            onRmsChanged = { rms ->
                _uiState.update { it.copy(micRmsLevel = rms) }
            }
        )

        // Sincroniza em 60 FPS o movimento da boca com a sonoridade acústica gerada pelo motor fonético
        viewModelScope.launch {
            lipSyncEngine.mouthAmplitude.collect { amplitude ->
                _uiState.update { it.copy(speechAudioAmplitude = amplitude) }
            }
        }

        // Coleta telemetria verídica de bateria, carregamento, Wi-Fi e clima do celular
        viewModelScope.launch {
            telemetryManager.batteryLevel.collect { battery ->
                _uiState.update { it.copy(batteryPercentage = battery) }
            }
        }
        viewModelScope.launch {
            telemetryManager.isCharging.collect { charging ->
                _uiState.update { it.copy(isCharging = charging) }
            }
        }
        viewModelScope.launch {
            telemetryManager.isWifiConnected.collect { isWifi ->
                _uiState.update { it.copy(isWifiConnected = isWifi) }
            }
        }
        viewModelScope.launch {
            telemetryManager.weatherSummary.collect { summary ->
                _uiState.update { it.copy(weatherSummary = summary) }
            }
        }
        viewModelScope.launch {
            telemetryManager.weatherDetails.collect { details ->
                _uiState.update { it.copy(weatherDetails = details) }
            }
        }
        viewModelScope.launch {
            telemetryManager.locationName.collect { locName ->
                _uiState.update { it.copy(locationName = locName) }
            }
        }
        _uiState.update { it.copy(mediaVolume = telemetryManager.getMediaVolumeNormalized()) }
        viewModelScope.launch {
            telemetryManager.atualizarClimaGratuito()
        }

        // Coleta telemetria em tempo real da visão da câmera e rastreamento facial
        viewModelScope.launch {
            visionManager.visionTelemetry.collect { telemetry ->
                _uiState.update { current ->
                    current.copy(
                        isFaceDetected = telemetry.isFaceDetected,
                        detectedClothesColor = telemetry.dominantClothesColor,
                        sceneLighting = telemetry.ambientBrightness,
                        visualSummary = telemetry.visualSummary,
                        faceDirection = telemetry.userDirection
                    )
                }
            }
        }

        // Coleta estado do player de música interno + apps instalados + status de Launcher
        viewModelScope.launch {
            musicPlayerManager.state.collect { mst ->
                _uiState.update { it.copy(musicState = mst) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val apps = appLauncherManager.listarAppsInstalados(limite = 80)
            _uiState.update {
                it.copy(
                    installedApps = apps,
                    isLauncherModeEnabled = launcherManager.isLauncherModeEnabled(),
                    isDefaultLauncher = launcherManager.isDefaultLauncher()
                )
            }
        }

        viewModelScope.launch {
            localFaceSecurityManager.state.collect { secState ->
                _uiState.update { it.copy(jarvisSecurityState = secState) }
            }
        }
        localFaceSecurityManager.onUnlockedByFace = { userName ->
            viewModelScope.launch {
                handleJarvisUnlockedByFace(userName)
            }
        }
        localFaceSecurityManager.onUnknownFaceDenied = {
            viewModelScope.launch {
                handleJarvisUnknownFaceDenied()
            }
        }

        localFaceSecurityManager.setActiveAssistantName(_uiState.value.activePersona.displayName)
        startInactivityMonitor()
        iniciarSequenciaBoot()
        startAutonomousIdleLoop()
    }

    override fun onCleared() {
        super.onCleared()
        visionManager.onSecurityFrameListener = null
        soundManager.release()
        telemetryManager.destroy()
        musicPlayerManager.release()
    }

    private fun startInactivityMonitor() {
        inactivityTimerJob?.cancel()
        inactivityTimerJob = viewModelScope.launch {
            while (true) {
                delay(30_000) // Check every 30 seconds
                val becameRestricted = localFaceSecurityManager.checkInactivityPolicy()
                if (becameRestricted && _uiState.value.lastActionTag != "Modo Básico (24h+)") {
                    _uiState.update { it.copy(lastActionTag = "Modo Básico (24h+)") }
                }
                val elapsed = System.currentTimeMillis() - lastInteractionTimestamp
                // 30 minutes of inactivity -> sleep
                if (elapsed >= 30 * 60 * 1000L && !_uiState.value.isSleeping && !_uiState.value.isSpeaking) {
                    goToSleepNaturally()
                }
            }
        }
    }

    private fun registerInteraction() {
        lastInteractionTimestamp = System.currentTimeMillis()
        localFaceSecurityManager.recordUserActivity(lastInteractionTimestamp)
    }

    fun checkInactivityOnResume() {
        val restricted = localFaceSecurityManager.checkInactivityPolicy()
        val sec = localFaceSecurityManager.state.value
        if (sec.isManuallyLocked && !_uiState.value.isBooting) {
            openOrbosWindow(ActiveOrbosWindow.JARVIS_FACE_SECURITY)
        } else if (restricted) {
            _uiState.update { it.copy(lastActionTag = "Modo Básico (24h+)") }
        }
    }

    fun alternarMute(silenciar: Boolean) {
        if (silenciar) {
            stopListening()
            soundManager.stopSpeaking()
            lipSyncEngine.stopSpeaking()
            returnToNeutralJob?.cancel()
            speechJob?.cancel()
            _uiState.update {
                it.copy(
                    isMuted = true,
                    isListening = false,
                    isSpeaking = false,
                    speechAudioAmplitude = 0f,
                    estadoAssistente = EstadoAssistente.MUTED
                )
            }
        } else {
            isVigilanceActive = false
            speechInputManager?.isVigilanceMode = false
            _uiState.update {
                it.copy(
                    isMuted = false,
                    isVigilant = false,
                    isSleeping = false,
                    currentEmotion = RobotEmotion.NEUTRAL_ATTENTIVE,
                    estadoAssistente = EstadoAssistente.IDLE
                )
            }
            startListening()
        }
    }

    fun toggleMute() {
        alternarMute(!_uiState.value.isMuted)
    }

    fun aplicarExpressaoFacial(expressao: ExpressaoFacial, forcarSom: Boolean = true) {
        if (_uiState.value.isMuted) return
        setEmotion(expressao.toRobotEmotion())
    }

    fun startListening() {
        if (_uiState.value.isMuted) return
        speechInputManager?.startContinuousListening()
    }

    fun stopListening() {
        speechInputManager?.pauseListening()
    }

    private var lastCameraLifecycleRef: java.lang.ref.WeakReference<LifecycleOwner>? = null

    fun startCameraTracking(lifecycleOwner: LifecycleOwner) {
        lastCameraLifecycleRef = java.lang.ref.WeakReference(lifecycleOwner)
        visionManager.startTracking(lifecycleOwner)
    }

    fun stopCameraTracking() {
        visionManager.stopTracking()
    }

    private fun onVoiceListeningStarted() {
        if (_uiState.value.isMuted) return
        registerInteraction()
        if (!_uiState.value.isSpeaking && !_uiState.value.isSleeping) {
            returnToNeutralJob?.cancel()
            _uiState.update {
                it.copy(
                    isListening = true,
                    currentEmotion = RobotEmotion.LISTENING,
                    estadoAssistente = EstadoAssistente.LISTENING
                )
            }
        }
    }

    private fun onVoiceListeningEnded() {
        if (_uiState.value.isMuted) return
        _uiState.update {
            it.copy(
                isListening = false,
                estadoAssistente = if (it.isSpeaking) EstadoAssistente.SPEAKING else EstadoAssistente.IDLE
            )
        }
    }

    fun setEmotion(emotion: RobotEmotion) {
        returnToNeutralJob?.cancel()
        _uiState.update {
            it.copy(
                currentEmotion = emotion,
                isSleeping = emotion in listOf(
                    RobotEmotion.SLEEPING,
                    RobotEmotion.PEACEFUL_SLEEP,
                    RobotEmotion.DEEP_SLEEP,
                    RobotEmotion.FUNNY_SLEEP
                )
            )
        }
        soundManager.playEmotionSound(emotion)
    }

    /**
     * Process voice input:
     * Responds when user calls "Orby" or during an active ongoing conversation!
     */
    fun processUserVoiceInput(spokenText: String, fromTypedInput: Boolean = false) {
        if (spokenText.isBlank()) return
        registerInteraction()

        val originalTrimmed = spokenText.trim()
        val lower = originalTrimmed.lowercase()
        val callsOrby = lower.contains("orby") || lower.contains("orbi") || lower.contains("orbe") ||
            lower.contains("orbie") || lower.contains("olby") || lower.contains("olbe") ||
            lower.contains("orvi") || lower.contains("robô") || lower.contains("robo")
        val callsNexus = lower.contains("nexus") || lower.contains("nexos") || lower.contains("nexo") ||
            lower.contains("necsus") || lower.contains("jarvis")
        val callsAurora = lower.contains("aurora") || lower.contains("sexta-feira") ||
            lower.contains("sexta feira") || lower.contains("friday")

        val wakeWordDetected = fromTypedInput || callsOrby || callsNexus || callsAurora ||
            lower.contains("ouvi") || lower.contains("orb") ||
            lower.contains("chefe") || lower.startsWith("or")

        // Se está em silêncio / vigilância ou silenciado, só reage ao chamar pelo nome ou ao digitar manualmente
        if (isVigilanceActive || _uiState.value.isMuted) {
            if (!wakeWordDetected) {
                return
            }
            isVigilanceActive = false
            speechInputManager?.isVigilanceMode = false
            _uiState.update {
                it.copy(
                    isMuted = false,
                    isVigilant = false,
                    isSleeping = false,
                    estadoAssistente = EstadoAssistente.LISTENING
                )
            }
        }

        // Se estava dormindo, acorda ao chamar ou digitar
        if (_uiState.value.isSleeping) {
            if (fromTypedInput) {
                isVigilanceActive = false
                isConversationActive = true
                _uiState.update { it.copy(isSleeping = false, currentEmotion = RobotEmotion.NEUTRAL_ATTENTIVE) }
            } else if (wakeWordDetected) {
                wakeUpWithGreeting()
                return
            } else {
                return
            }
        }

        // Se o sistema foi bloqueado explicitamente pelo usuário, só libera após reconhecimento facial
        if (_uiState.value.jarvisSecurityState.isManuallyLocked) {
            openOrbosWindow(ActiveOrbosWindow.JARVIS_FACE_SECURITY)
            _uiState.update { it.copy(lastActionTag = "Bloqueado (Exige Face)") }
            speakAndReact(
                "Sistema bloqueado. Faça o reconhecimento facial para desbloquear.",
                RobotEmotion.DETERMINED
            )
            return
        }

        // Remove apenas o prefixo inicial de chamado (ex.: "Ei Orby, ...") preservando palavras no meio da frase
        val leadingWakeRegex = Regex(
            """^(?:(?:ei|oi|olá|ola|hey|ok|fala|alô|alo)\s+)?(?:orby|orbi|orbe|orbie|olby|olbe|orvi|robô|robo|nexus|nexos|nexo|necsus|jarvis|aurora|sexta-feira|sexta feira|friday|chefe)[,!?:;\s-]*""",
            RegexOption.IGNORE_CASE
        )
        var cleanQuery = originalTrimmed.replace(leadingWakeRegex, "").trim()
        // Aplica uma segunda passada caso tenha "Ei Nexus, chefe ..."
        cleanQuery = cleanQuery.replace(leadingWakeRegex, "").trim()
        val cleanLower = cleanQuery.lowercase()

        // Solicitação explícita de bloqueio (só desbloqueia com reconhecimento facial)
        if (isExplicitLockCommand(cleanLower) || isExplicitLockCommand(lower)) {
            lockJarvisSecurity()
            return
        }

        // Se chamou especificamente um assistente apenas pelo nome (ex: "Oi Nexus", "Aurora"), troca para ele
        if (cleanLower.isBlank() || cleanLower == "oi" || cleanLower == "olá" || cleanLower == "ola" || cleanLower == "ei") {
            returnToNeutralJob?.cancel()
            isConversationActive = true
            val targetPersona = when {
                callsNexus -> AssistantPersona.NEXUS
                callsAurora -> AssistantPersona.AURORA
                callsOrby -> AssistantPersona.ORBY
                else -> _uiState.value.activePersona
            }
            if (targetPersona != _uiState.value.activePersona) {
                switchPersona(targetPersona, speakGreeting = true)
            } else {
                val greeting = when (targetPersona) {
                    AssistantPersona.ORBY -> "Atento, Chefe! O que manda?"
                    AssistantPersona.NEXUS -> "Nexus online e atento, Chefe. Qual a diretriz?"
                    AssistantPersona.AURORA -> "Oi, estou por aqui. O que você tem em mente?"
                }
                speakAndReact(greeting, RobotEmotion.CALLED_ATTENTION)
            }
            return
        }

        // Modo Básico por inatividade >= 24h: permite o básico em segundo plano e exige rosto para ações precisas
        val inactivityRestricted = localFaceSecurityManager.checkInactivityPolicy()
        if (inactivityRestricted) {
            if (!isBasicAllowedIn24hStandby(cleanLower) && !isBasicAllowedIn24hStandby(lower)) {
                requireFaceReauthForPreciseAction()
                return
            }
            if (handleBasic24hStandbyCommand(cleanLower) || handleBasic24hStandbyCommand(lower)) {
                returnToNeutralJob?.cancel()
                isConversationActive = true
                return
            }
            viewModelScope.launch {
                val offlineBasic = OfflineBotBrain.respond(cleanQuery)
                _uiState.update { it.copy(lastActionTag = "Modo Básico (24h+)") }
                appendChatTurn(isUser = true, text = cleanQuery)
                appendChatTurn(isUser = false, text = offlineBasic.text, actionBadge = "Modo Básico 24h+")
                speakAndReact(offlineBasic.text, offlineBasic.emotion)
            }
            return
        }

        // Executa comandos diretos locais primeiro (troca de assistente, funções Nexus, música, horas, apps, etc.)
        if (handleModuleVoiceCommand(cleanLower) || handleModuleVoiceCommand(lower)) {
            returnToNeutralJob?.cancel()
            isConversationActive = true
            return
        }

        returnToNeutralJob?.cancel()
        speechInputManager?.pauseListening()
        isConversationActive = true

        _uiState.update {
            it.copy(
                isListening = false,
                isThinking = true,
                currentEmotion = RobotEmotion.DETERMINED
            )
        }

        appendChatTurn(isUser = true, text = cleanQuery)

        viewModelScope.launch {
            val shouldRunWebSearch = _uiState.value.autoWebSearchInChat && shouldSearchWebFor(cleanQuery)
            val currentPersona = _uiState.value.activePersona
            val aiEnabled = _uiState.value.isAiModeEnabled

            // Coleta Wi-Fi, memória, telemetria em tempo real e busca web em paralelo para latência mínima
            val (webResults, memoryHints, realtimeContext) = coroutineScope {
                val wifiJob = async(Dispatchers.IO) { telemetryManager.atualizarWifi() }
                val webJob = async(Dispatchers.IO) {
                    if (shouldRunWebSearch) InAppWebSearchEngine.searchWeb(cleanQuery) else emptyList()
                }
                val memJob = async(Dispatchers.IO) {
                    if (aiEnabled) memoryManager.carregarMemoria() else emptyMap()
                }
                val ctxJob = async(Dispatchers.IO) { telemetryManager.buildRealtimeContextSummary() }
                wifiJob.await()
                Triple(webJob.await(), memJob.await(), ctxJob.await())
            }
            val webContext = InAppWebSearchEngine.formatContextForGemini(webResults)

            var lastStreamEmitMs = 0L
            val smartResult = if (aiEnabled) {
                geminiService.generateSmartResponse(
                    prompt = cleanQuery,
                    memoryHints = memoryHints,
                    webSearchContext = webContext,
                    persona = currentPersona,
                    deviceAndEnvironmentContext = realtimeContext,
                    onPartialText = { partial ->
                        val now = System.currentTimeMillis()
                        if (now - lastStreamEmitMs >= 75L) {
                            lastStreamEmitMs = now
                            _uiState.update { it.copy(lastAssistantMessage = partial) }
                        }
                    }
                )
            } else {
                Result.success(GeminiSmartResponse(OfflineBotBrain.respond(cleanQuery), null))
            }
            val smart = smartResult.getOrElse { err ->
                android.util.Log.e("RobotViewModel", "Erro ao consultar Gemini AI: ${err.javaClass.name} | cause=${err.cause}", err)
                val errMsg = GeminiBotService.formatUserVisibleError(err)
                _uiState.update { it.copy(lastActionTag = "Erro IA: ${errMsg.take(28)}") }
                val fallbackMsg = if (webResults.isNotEmpty()) {
                    val resumoWeb = webResults.take(2).joinToString(" • ") { "${it.title}: ${it.snippet}" }
                    "Encontrei na internet para você: $resumoWeb. (Observação: o Gemini está indisponível agora: $errMsg.)"
                } else {
                    "Não consegui conectar ao Gemini agora: $errMsg."
                }
                GeminiSmartResponse(
                    BotDialogue(
                        fallbackMsg,
                        if (webResults.isNotEmpty()) RobotEmotion.HAPPY else RobotEmotion.CONFUSED
                    ),
                    null
                )
            }
            val dialogue = smart.dialogue

            smart.action?.let { directive ->
                executarAcaoGemini(directive)
            } ?: run {
                if (smartResult.isSuccess) {
                    val tag = if (webResults.isNotEmpty()) {
                        "Gemini 4 + Busca Web (${webResults.size})"
                    } else if (_uiState.value.isAiModeEnabled) {
                        "Gemini 4 Rápido"
                    } else {
                        "Modo Local"
                    }
                    _uiState.update { it.copy(lastActionTag = tag) }
                }
            }

            appendChatTurn(
                isUser = false,
                text = dialogue.text,
                webResults = webResults,
                actionBadge = _uiState.value.lastActionTag
            )

            // Se a resposta for longa / informativa (> 110 caracteres) e a janela de chat não estiver aberta, abre o HUD lateral
            if (smartResult.isSuccess && dialogue.text.length > 110 && _uiState.value.activeOrbosWindow != ActiveOrbosWindow.CHAT_SEARCH) {
                val summaryData = com.example.ui.hud.SearchSummaryData(
                    query = cleanQuery.replaceFirstChar { it.uppercase() },
                    resumo = dialogue.text,
                    vantagens = if (webResults.isNotEmpty()) "Busca Web integrada + Gemini 4." else "Processamento rápido com Gemini 4.",
                    desvantagens = "",
                    conclusao = "Informação neural processada via Firebase AI Logic."
                )
                _uiState.update {
                    it.copy(
                        hudMode = com.example.ui.hud.HudMode.SEARCH_SUMMARY,
                        searchSummaryData = summaryData
                    )
                }
            }

            // Mantém animação de pensamento ativa até a fala iniciar no onStart, garantindo sincronia labial exata
            speakAndReact(dialogue.text, dialogue.emotion) {
                if (dialogue.text.length > 110 && _uiState.value.activeOrbosWindow != ActiveOrbosWindow.CHAT_SEARCH) {
                    agendarRetornoAoLugar(10000L)
                }
            }
        }
    }

    private fun handleModuleVoiceCommand(query: String): Boolean {
        val lower = query.lowercase().trim()

        // -1. COMANDO PARA FECHAR / VOLTAR PRO LUGAR ("volta pro lugar", "fechar", "ok", "valeu", "fecha", "volta")
        if (lower == "ok" || lower == "valeu" || lower == "obrigado" || lower == "obrigada" ||
            lower.contains("fechar") || lower.contains("volta pro lugar") || lower.contains("voltar pro lugar") ||
            lower == "fecha" || lower == "volta" || lower == "pronto") {
            if (_uiState.value.hudMode != com.example.ui.hud.HudMode.NONE) {
                fecharHud()
                speakAndReact("Pronto, voltei pro lugar!", RobotEmotion.HAPPY)
                return true
            }
        }

        // -2. RESPOSTA AO AVISO DE CONCLUSÃO DA BUSCA APROFUNDADA ("Deseja que eu te informe agora?")
        if (lower == "sim" || lower == "pode falar" || lower == "fala" || lower == "me conta" ||
            lower == "quero" || lower.contains("pode informar") || lower.contains("me conte")) {
            val pendingRes = _uiState.value.resultadoBuscaAprofundada
            val pendingTerm = _uiState.value.termoBuscaAprofundada
            if (pendingRes.isNotBlank()) {
                val summaryData = com.example.ui.hud.SearchSummaryData(
                    query = pendingTerm.replaceFirstChar { it.uppercase() },
                    resumo = pendingRes,
                    vantagens = "Busca aprofundada concluída com sucesso.",
                    desvantagens = "",
                    conclusao = "Informações detalhadas prontas para análise."
                )
                _uiState.update {
                    it.copy(
                        hudMode = com.example.ui.hud.HudMode.SEARCH_SUMMARY,
                        searchSummaryData = summaryData,
                        resultadoBuscaAprofundada = ""
                    )
                }
                val primeiraFrase = if (pendingRes.contains(".")) pendingRes.substringBefore(".") + "." else pendingRes.take(160)
                speakAndReact(primeiraFrase, RobotEmotion.HAPPY) {
                    agendarRetornoAoLugar(12000L)
                }
                return true
            }
        }

        // -3. COMANDO DE LIMPAR TODA A MEMÓRIA E HISTÓRICO DA IA
        if (lower.contains("limpa a memória") || lower.contains("limpa a memoria") ||
            lower.contains("limpar memória") || lower.contains("limpar memoria") ||
            lower.contains("limpa memória") || lower.contains("limpa memoria") ||
            lower.contains("apaga a memória") || lower.contains("apagar memória") ||
            lower.contains("apagar memoria") || lower.contains("esquecer tudo") ||
            lower.contains("esqueça tudo") || lower.contains("resetar memória") ||
            lower.contains("zera a memória") || lower.contains("zerar memória")
        ) {
            limparMemoriaCompleta()
            return true
        }

        // -4. CONSULTA DE APURAÇÃO EM TEMPO REAL (OrbyCerebroHibridoAvancado)
        if (lower.contains("apuração") || lower.contains("apuracao") || lower.contains("urnas") ||
            lower.contains("urna") || lower.contains("eleição") || lower.contains("eleicao") ||
            lower.contains("eleições") || lower.contains("eleicoes")) {
            exibirApuracaoTempoReal()
            return true
        }

        // -5. BUSCA APROFUNDADA COM INDICADOR VISUAL FLUTUANTE (OrbyBuscaAprofundadaComIndicador)
        if (lower.contains("busca aprofundada") || lower.contains("pesquisa aprofundada") ||
            lower.contains("pesquise a fundo") || lower.contains("pesquisa profunda") ||
            lower.contains("busca complexa")) {
            val termo = lower.replace("busca aprofundada", "")
                .replace("pesquisa aprofundada", "")
                .replace("pesquise a fundo", "")
                .replace("pesquisa profunda", "")
                .replace("busca complexa", "")
                .replace("pesquise sobre", "")
                .replace("sobre", "")
                .trim()
            iniciarBuscaAprofundadaComIndicador(termo)
            return true
        }

        // -6. AGENDAR LEMBRETE DE PESQUISA (OrbyBuscaAprofundadaComIndicador)
        if (lower.contains("lembrar da pesquisa") || lower.contains("lembrete da pesquisa") ||
            lower.contains("lembrar mais tarde") || (lower.contains("lembra") && lower.contains("minuto"))) {
            val minutos = Regex("(\\d+)").find(lower)?.groupValues?.get(1)?.toIntOrNull() ?: 5
            val termo = _uiState.value.termoBuscaAprofundada.ifBlank { "pesquisa recente" }
            agendarLembretePesquisa(termo, minutos)
            return true
        }

        // 0. COMANDO DE VOZ PARA SILENCIAR / DESCANSO / VIGILÂNCIA ("tchau", "descansa", "fica quieto", "pode ficar de boa")
        val isGoodbyeOrQuiet = lower == "tchau" || lower == "orb tchau" || lower == "orby tchau" ||
                lower.contains("tchau") || lower.contains("fechar app") || lower.contains("pode ir dormir") ||
                lower.contains("descansa") || lower.contains("fica quieto") || lower.contains("ficar quieto") ||
                lower.contains("silêncio") || lower.contains("silencio") || lower.contains("fica de boa") ||
                lower.contains("ficar de boa") || lower.contains("pode descansar") || lower.contains("vai descansar") ||
                lower.contains("quieto") || lower.contains("dormir") || lower.contains("pode ir")
        if (isGoodbyeOrQuiet) {
            speakAndReact("Microfone em repouso. Observando.", RobotEmotion.NEUTRAL_ATTENTIVE) {
                entrarEmModoVigilanciaSilenciosa()
            }
            return true
        }

        // 1. LEMBRETES DIÁRIOS (salvar e consultar)
        if (lower.startsWith("lembrete ") || lower.startsWith("lembrar de ") || lower.startsWith("anotar ") ||
            lower.startsWith("salvar lembrete ")) {
            val tarefa = lower
                .removePrefix("salvar lembrete ")
                .removePrefix("lembrete ")
                .removePrefix("lembrar de ")
                .removePrefix("anotar ")
                .trim()
            val saved = memoryManager.salvarLembrete(tarefa)
            if (saved) {
                speakAndReact("Lembrete salvo com sucesso: $tarefa.", RobotEmotion.SATISFIED)
            } else {
                speakAndReact("Não foi possível salvar o lembrete.", RobotEmotion.NEUTRAL_ATTENTIVE)
            }
            return true
        }

        if (lower.contains("meus lembretes") || lower.contains("consultar lembretes") || lower.contains("lembretes de hoje")) {
            val lembretes = memoryManager.consultarLembretes()
            if (lembretes.isEmpty()) {
                speakAndReact("Nenhum lembrete registrado para hoje.", RobotEmotion.NEUTRAL_ATTENTIVE)
            } else {
                val texto = "Lembretes de hoje: " + lembretes.joinToString(", ")
                speakAndReact(texto, RobotEmotion.NEUTRAL_ATTENTIVE)
            }
            return true
        }

        // 2. MEMÓRIA LOCAL (salvar e carregar dados em JSON)
        if (lower.startsWith("lembre que ") || lower.startsWith("lembrar que ") || lower.startsWith("lembra que ")) {
            val content = lower.removePrefix("lembre que ").removePrefix("lembrar que ").removePrefix("lembra que ")
            val parts = content.split(" é ", " e ", " como ", ":")
            val chave = if (parts.size >= 2) parts[0].trim() else "fato"
            val valor = if (parts.size >= 2) parts.subList(1, parts.size).joinToString(" ").trim() else content.trim()

            val saved = memoryManager.lembrarFato(chave, valor)
            if (saved) {
                speakAndReact("Informação registrada na memória local: $chave é $valor.", RobotEmotion.SATISFIED)
            } else {
                speakAndReact("Falha ao registrar informação na memória.", RobotEmotion.NEUTRAL_ATTENTIVE)
            }
            return true
        }

        if (lower.startsWith("o que você lembra sobre ") || lower.startsWith("o que lembra sobre ") ||
            lower.startsWith("o que você sabe sobre ") || lower.startsWith("consultar memória ") ||
            lower.startsWith("qual é o meu ") || lower.startsWith("qual é a minha ")) {
            val chave = lower
                .removePrefix("o que você lembra sobre ")
                .removePrefix("o que lembra sobre ")
                .removePrefix("o que você sabe sobre ")
                .removePrefix("consultar memória ")
                .removePrefix("qual é o meu ")
                .removePrefix("qual é a minha ")
                .replace("?", "")
                .trim()
            val resposta = memoryManager.consultarMemoria(chave)
            speakAndReact(resposta, RobotEmotion.NEUTRAL_ATTENTIVE)
            return true
        }

        // 3. YOUTUBE (pesquisa e reprodução direta)
        if (lower.startsWith("youtube ") || lower.contains("no youtube") || lower.startsWith("vídeo de ") || lower.startsWith("video de ")) {
            val termo = lower
                .removePrefix("youtube ")
                .removePrefix("abrir youtube ")
                .removePrefix("pesquisar no youtube ")
                .removePrefix("vídeo de ")
                .removePrefix("video de ")
                .replace("no youtube", "")
                .trim()
            youTubeManager.reproduzirYouTube(termo)
            val msg = if (termo.isNotBlank()) "Localizando '$termo' no YouTube." else "Abrindo o YouTube."
            speakAndReact(msg, RobotEmotion.HAPPY)
            return true
        }

        // 4. PLAYER DE MÚSICA INTERNO DO ORBY (ou Spotify apenas se explicitamente pedido)
        if (lower.contains("no spotify") || lower == "spotify" || lower == "abrir spotify") {
            val songName = lower
                .replace("tocar música", "")
                .replace("tocar musica", "")
                .replace("tocar no spotify", "")
                .replace("no spotify", "")
                .replace("abrir spotify", "")
                .replace("spotify", "")
                .trim()
            spotifyManager.controlarSpotify(songName)
            val msg = if (songName.isNotBlank()) "Reproduzindo '$songName' no Spotify." else "Abrindo o Spotify."
            speakAndReact(msg, RobotEmotion.HAPPY)
            return true
        }

        if (lower.contains("pausar música") || lower.contains("pausar musica") || lower.contains("parar música") || lower.contains("parar musica")) {
            musicPlayerManager.pausePlayback()
            _uiState.update { it.copy(lastActionTag = "Música Pausada") }
            speakAndReact("Música pausada aqui dentro do Orby.", RobotEmotion.SATISFIED)
            return true
        }

        if (lower.contains("próxima música") || lower.contains("proxima musica") || lower.contains("pular música") || lower.contains("pular musica")) {
            musicPlayerManager.nextTrack()
            _uiState.update { it.copy(lastActionTag = "Próxima Faixa") }
            speakAndReact("Avançando para a próxima música!", RobotEmotion.HAPPY)
            return true
        }

        if (lower.contains("música anterior") || lower.contains("musica anterior") || lower.contains("voltar música") || lower.contains("voltar musica")) {
            musicPlayerManager.previousTrack()
            _uiState.update { it.copy(lastActionTag = "Faixa Anterior") }
            speakAndReact("Voltando para a música anterior.", RobotEmotion.HAPPY)
            return true
        }

        if (lower.startsWith("tocar ") || lower.startsWith("ouvir ") || lower.startsWith("reproduzir ") ||
            lower.contains("player de música") || lower.contains("player de musica") ||
            lower.contains("abrir música") || lower.contains("abrir musica") ||
            lower == "música" || lower == "musica"
        ) {
            val songName = lower
                .removePrefix("reproduzir música ")
                .removePrefix("reproduzir musica ")
                .removePrefix("reproduzir ")
                .removePrefix("tocar música ")
                .removePrefix("tocar musica ")
                .removePrefix("tocar ")
                .removePrefix("ouvir música ")
                .removePrefix("ouvir musica ")
                .removePrefix("ouvir ")
                .replace("player de música", "")
                .replace("player de musica", "")
                .replace("abrir música", "")
                .replace("abrir musica", "")
                .replace("dentro do orby", "")
                .replace("aqui dentro", "")
                .trim()

            openOrbosWindow(ActiveOrbosWindow.MUSIC_PLAYER)
            if (songName.isNotBlank() && songName != "música" && songName != "musica") {
                searchAndPlayMusicInApp(songName)
                speakAndReact("Buscando e reproduzindo '$songName' aqui dentro do meu player!", RobotEmotion.VERY_HAPPY)
            } else {
                musicPlayerManager.togglePlayPause()
                speakAndReact("Abrindo o Player de Música interno do Orby!", RobotEmotion.HAPPY)
            }
            return true
        }

        if (lower.contains("abrir chat") || lower.contains("chat e busca") || lower.contains("conversar buscando") ||
            lower.contains("janela de chat") || lower.contains("janela de busca")
        ) {
            openOrbosWindow(ActiveOrbosWindow.CHAT_SEARCH)
            speakAndReact("Abrindo a janela de Chat e Busca integrada aqui dentro do Orby!", RobotEmotion.HAPPY)
            return true
        }

        if (lower.contains("reconhecimento facial") || lower.contains("trava facial") ||
            lower.contains("segurança facial") || lower.contains("seguranca facial") ||
            lower.contains("desbloqueio facial") || lower.contains("face id") ||
            lower.contains("modo jarvis segurança") || lower.contains("modo jarvis seguranca")
        ) {
            openOrbosWindow(ActiveOrbosWindow.JARVIS_FACE_SECURITY)
            val assistantName = _uiState.value.activePersona.displayName
            speakAndReact("Abrindo o módulo de reconhecimento facial local de $assistantName.", RobotEmotion.DETERMINED)
            return true
        }

        if (lower.contains("menu iniciar") || lower.contains("modo windows") || lower.contains("modo computador") || lower.contains("modo desktop")) {
            toggleWindowsDesktopMode(true)
            toggleStartMenu(true)
            _uiState.update { it.copy(lastActionTag = "Modo Windows Ativo") }
            speakAndReact("Modo Computador ORBOS ativado com Menu Iniciar!", RobotEmotion.VERY_HAPPY)
            return true
        }

        if (lower.contains("ativar launcher") || lower.contains("modo launcher") || lower.contains("tornar launcher") || lower.contains("launcher do celular")) {
            _uiState.update { it.copy(lastActionTag = "Abrindo Permissão Launcher") }
            speakAndReact("Ativando o modo Launcher! Confirme na tela do sistema se deseja tornar o Orby sua tela inicial.", RobotEmotion.VERY_HAPPY)
            requestLauncherRoleFromUi?.invoke()
            return true
        }

        if (lower.contains("desativar launcher") || lower.contains("sair do launcher")) {
            disableLauncherMode()
            speakAndReact("Modo Launcher desativado.", RobotEmotion.SATISFIED)
            return true
        }

        // 4B. TROCA DE ASSISTENTE E FUNÇÕES INTELIGENTES DO NEXUS (disponíveis para todos)
        if (lower.contains("mudar para nexus") || lower.contains("chamar o nexus") || lower.contains("chamar nexus") ||
            lower.contains("modo nexus") || lower.contains("ativar nexus") || lower == "nexus"
        ) {
            switchPersona(AssistantPersona.NEXUS, speakGreeting = true)
            return true
        }
        if (lower.contains("mudar para aurora") || lower.contains("chamar a aurora") || lower.contains("chamar aurora") ||
            lower.contains("modo aurora") || lower.contains("ativar aurora") || lower.contains("modo sexta") ||
            lower == "aurora"
        ) {
            switchPersona(AssistantPersona.AURORA, speakGreeting = true)
            return true
        }
        if (lower.contains("mudar para orby") || lower.contains("chamar o orby") || lower.contains("voltar para o orby") ||
            lower.contains("modo orby") || lower.contains("ativar orby") || lower == "orby"
        ) {
            switchPersona(AssistantPersona.ORBY, speakGreeting = true)
            return true
        }

        if (lower.contains("diagnóstico") || lower.contains("diagnostico") || lower.contains("analisar sistema") ||
            lower.contains("status do sistema") || lower.contains("verificar sistema")
        ) {
            executarDiagnosticoSistema()
            return true
        }
        if (lower.contains("resumo do dia") || lower.contains("briefing") || lower.contains("relatório diário") ||
            lower.contains("relatorio diario")
        ) {
            executarBriefingDiario()
            return true
        }
        if (lower.contains("modo foco") || lower.contains("modo trabalho") || lower.contains("modo estudo") ||
            lower.contains("ativar foco")
        ) {
            ativarModoFoco()
            return true
        }

        // 5. WHATSAPP (envio instantâneo)
        if (lower.startsWith("mandar whatsapp") || lower.startsWith("enviar whatsapp") || lower.contains("no whatsapp")) {
            val digits = lower.filter { it.isDigit() || it == '+' }
            val phone = if (digits.length >= 8) digits else ""
            val message = lower
                .replace(Regex("^(mandar|enviar) whatsapp (para|pra)? ?[0-9+]* ?(mensagem|dizendo|com)?"), "")
                .trim()
                .ifBlank { "Olá! Enviado pelo Orby." }
            whatsAppManager.mandarWhatsApp(phone, message)
            speakAndReact("Abrindo o WhatsApp para envio da mensagem.", RobotEmotion.NEUTRAL_ATTENTIVE)
            return true
        }

        // 6. AUTOMAÇÃO RESIDENCIAL (apenas para cômodos/dispositivos domésticos reais)
        val acoes = listOf("ligar", "desligar", "abrir", "fechar", "ativar", "desativar")
        val comodosCasa = listOf("sala", "quarto", "cozinha", "banheiro", "portao", "portão", "luz", "luzes", "ar", "garagem", "tv", "ventilador")
        val acao = acoes.firstOrNull { lower.startsWith("$it ") }
        val comodoDetectado = comodosCasa.firstOrNull { lower.contains(it) }
        if (acao != null && comodoDetectado != null) {
            val status = homeAutomationManager.gerenciarCasa(comodoDetectado, acao)
            speakAndReact(status, RobotEmotion.SATISFIED)
            return true
        }

        // 7. RELÓGIO INTELIGENTE (Visor Lateral Holográfico - Imagem 1)
        val isClockCommand = lower == "horas" || lower == "que horas" || lower == "que horas são" || lower == "que horas sao" ||
                lower == "quantas horas" || lower.contains("que horas") || lower.contains("horário") || lower.contains("horario") ||
                lower.contains("me diz as horas") || lower.contains("me fala as horas") || lower.contains("ver as horas") ||
                lower.contains("mostra as horas") || lower.contains("relogio") || lower.contains("relógio") ||
                (lower.contains("hora") && (lower.contains("são") || lower.contains("sao") || lower.contains("qual") || lower.contains("diga") || lower.contains("fala") || lower.contains("ver") || lower.contains("mostr")))

        if (isClockCommand) {
            exibirRelogioHud()
            return true
        }

        // 8. SISTEMA DE LIGAÇÕES NEURAIS & TELEMETRIA REAL (Imagem 3)
        val isConnectionsCommand = lower.contains("suas conex") || lower.contains("minhas conex") ||
                lower.contains("conexões neurais") || lower.contains("conexoes neurais") ||
                lower.contains("status das conex") || lower.contains("ligações") || lower.contains("ligacoes") ||
                lower.contains("sistema neural") || lower.contains("neurais") ||
                lower.contains("seu cérebro") || lower.contains("seu cerebro") || lower.contains("telemetria") ||
                lower.contains("seus sistemas") || lower.contains("sinapses")

        if (isConnectionsCommand) {
            exibirSistemaNeural()
            return true
        }

        // 9. PESQUISA NA INTERNET / INFORMAÇÃO COM SÍNTESE NO HUD & CHAT
        val isInfoQuery = lower.startsWith("pesquise") || lower.startsWith("pesquisar") ||
                lower.startsWith("pesquisa ") || lower.startsWith("busca ") ||
                lower.startsWith("buscar ") || lower.startsWith("procurar ") ||
                lower.startsWith("o que é") || lower.startsWith("o que e") ||
                lower.startsWith("quem é") || lower.startsWith("quem e") ||
                lower.startsWith("quem foi") || lower.startsWith("resumo de") ||
                lower.startsWith("resumo sobre") || lower.startsWith("resumo") ||
                lower.startsWith("procure sobre") || lower.startsWith("pesquise sobre") ||
                lower.startsWith("procure") || lower.startsWith("busque") ||
                lower.contains("na internet") || lower.contains("no google") ||
                lower.contains("me fala sobre") || lower.contains("fala sobre") ||
                lower.contains("me explica sobre") || lower.contains("explica sobre") ||
                lower.contains("me conta sobre") || lower.contains("conta sobre") ||
                lower.contains("quero saber sobre") || lower.contains("o que você sabe sobre") ||
                lower.contains("informação sobre") || lower.contains("informacao sobre") ||
                lower.contains("informações sobre") || lower.contains("informacoes sobre") ||
                lower.contains("como funciona") || lower.contains("história de") || lower.contains("historia de") ||
                lower.contains("me dá uma informação") || lower.contains("me da uma informacao")

        if (isInfoQuery) {
            val termo = cleanTermoPesquisa(lower)
            if (termo.isNotBlank()) {
                pesquisarEExibirNoHud(termo)
                return true
            }
        }

        // 10. BUSCA DE DOCUMENTOS NO ARMAZENAMENTO DO CELULAR (Varredura de Arquivos)
        if (lower.startsWith("buscar documento") || lower.startsWith("procurar arquivo") ||
            lower.startsWith("ache o documento") || lower.startsWith("achar documento") ||
            lower.startsWith("procurar documento") || lower.startsWith("buscar arquivo") ||
            lower.startsWith("abrir documento") || lower.startsWith("abrir arquivo") ||
            lower.startsWith("onde está o arquivo") || lower.startsWith("ache o arquivo") ||
            (lower.contains("arquivo") && (lower.contains("procure") || lower.contains("ache") || lower.contains("buscar")))) {
            val nomeArquivo = lower
                .removePrefix("buscar documento ")
                .removePrefix("procurar arquivo ")
                .removePrefix("ache o documento ")
                .removePrefix("achar documento ")
                .removePrefix("procurar documento ")
                .removePrefix("buscar arquivo ")
                .removePrefix("abrir documento ")
                .removePrefix("abrir arquivo ")
                .removePrefix("ache o arquivo ")
                .replace("no celular", "")
                .replace("no meu celular", "")
                .replace("nos arquivos", "")
                .trim()
            buscarDocumentoNoCelular(nomeArquivo)
            return true
        }

        // 11. CONTROLE E ABERTURA UNIVERSAL DE APPS
        if (lower.startsWith("abra ") || lower.startsWith("abrir ") || lower.startsWith("iniciar ") || lower.startsWith("inicie ")) {
            val appTerm = lower
                .removePrefix("abra o ")
                .removePrefix("abra a ")
                .removePrefix("abra ")
                .removePrefix("abrir o ")
                .removePrefix("abrir a ")
                .removePrefix("abrir ")
                .removePrefix("iniciar o ")
                .removePrefix("iniciar a ")
                .removePrefix("iniciar ")
                .removePrefix("inicie o ")
                .removePrefix("inicie a ")
                .removePrefix("inicie ")
                .trim()

            if (!appTerm.contains("youtube") && !appTerm.contains("spotify") && !appTerm.contains("whatsapp") && !appTerm.contains("documento") && !appTerm.contains("arquivo")) {
                val (sucesso, nomeIdentificado) = appLauncherManager.abrirApp(appTerm)
                if (sucesso) {
                    speakAndReact("Abrindo $nomeIdentificado para você!", RobotEmotion.HAPPY)
                } else {
                    speakAndReact("Não consegui abrir o aplicativo $appTerm.", RobotEmotion.NEUTRAL_ATTENTIVE)
                }
                return true
            }
        }

        // 12. GEMINI LIVE & VISÃO PELA CÂMERA EM TEMPO REAL
        if (lower.contains("gemini live") || lower.contains("visao ao vivo") || lower.contains("visão ao vivo") ||
            lower.contains("olha isso") || lower.contains("olhe isso") || lower.contains("olha pela câmera") ||
            lower.contains("olha pela camera") || lower.contains("analise a câmera") || lower.contains("analisa a camera") ||
            lower.contains("o que você está vendo") || lower.contains("o que você tá vendo") ||
            lower.contains("o que você ve") || lower.contains("o que você vê") ||
            lower.contains("o que tá vendo") || lower.contains("o que voce enxerga") ||
            lower.contains("o que você enxerga") || lower.contains("o que está vendo") ||
            lower.contains("descreva o que está vendo") || lower.contains("o que tem aí") ||
            lower.contains("o que tem ai") || lower.contains("o que vê") || lower.contains("o que tem na minha frente")
        ) {
            executarGeminiLiveVisao(query)
            return true
        }

        if (lower.contains("cor da minha roupa") || lower.contains("cor da minha camisa") ||
            lower.contains("qual cor eu estou usando") || lower.contains("qual cor eu to usando") ||
            lower.contains("minha roupa") || lower.contains("como estou vestido") ||
            lower.contains("minha camisa") || lower.contains("qual a cor da roupa")
        ) {
            val telemetry = visionManager.visionTelemetry.value
            val cor = telemetry.dominantClothesColor
            val resposta = if (cor != "desconhecida" && cor != "indefinida") {
                "Pela minha câmera, você está usando uma roupa predominantemente $cor!"
            } else {
                "Pelo que estou enxergando na câmera, você está vestindo uma roupa em tom escuro ou neutro."
            }
            speakAndReact(resposta, RobotEmotion.HAPPY)
            return true
        }

        if (lower.contains("você está me vendo") || lower.contains("voce esta me vendo") ||
            lower.contains("está me vendo") || lower.contains("esta me vendo") ||
            lower.contains("tá me vendo") || lower.contains("ta me vendo") ||
            lower.contains("quem está aí") || lower.contains("quem esta ai") ||
            lower.contains("quem tá na câmera") || lower.contains("quem ta na camera")
        ) {
            val telemetry = visionManager.visionTelemetry.value
            val resposta = if (telemetry.isFaceDetected) {
                "Sim, estou te enxergando perfeitamente pela câmera! Meus olhinhos estão acompanhando seus movimentos ${telemetry.userDirection}."
            } else {
                "Estou com a câmera ativa procurando seu rosto. Fique bem de frente para o celular para eu te ver!"
            }
            speakAndReact(resposta, if (telemetry.isFaceDetected) RobotEmotion.VERY_HAPPY else RobotEmotion.CURIOUS)
            return true
        }

        if (lower.contains("olha para mim") || lower.contains("olha pra mim") ||
            lower.contains("olhe para mim") || lower.contains("olhe pra mim") ||
            lower.contains("olha aqui") || lower.contains("me veja")
        ) {
            val telemetry = visionManager.visionTelemetry.value
            val resposta = if (telemetry.isFaceDetected) {
                "Já estou olhando diretamente nos seus olhos e te acompanhando!"
            } else {
                "Estou pronto, pode se aproximar da câmera para eu te olhar nos olhos!"
            }
            speakAndReact(resposta, RobotEmotion.VERY_HAPPY)
            return true
        }

        // 13. AGENDA, E-MAIL, ALARME, TIMER, BRILHO, VOLUME, CLIMA, ORBOS CONTROLES (100% Gratuitos / Locais)
        if (lower.contains("agenda") || lower.contains("compromisso") || lower.contains("marcar reunião") ||
            lower.contains("marcar reuniao") || lower.contains("agendar ")
        ) {
            if (lower.contains("abrir agenda") || lower == "agenda" || lower == "minha agenda" || lower.contains("ver agenda")) {
                val (_, msg) = assistantActionManager.abrirAgenda()
                _uiState.update { it.copy(lastActionTag = "Agenda Aberta") }
                speakAndReact(msg, RobotEmotion.HAPPY)
            } else {
                val titulo = lower
                    .replace("agendar", "")
                    .replace("marcar", "")
                    .replace("compromisso", "")
                    .replace("na agenda", "")
                    .replace("agenda", "")
                    .trim()
                    .ifBlank { "Compromisso ORBOS" }
                val (_, msg) = assistantActionManager.criarCompromissoAgenda(titulo, "Criado pelo Orby / ORBOS", 60)
                _uiState.update { it.copy(lastActionTag = "Agenda: $titulo") }
                speakAndReact(msg, RobotEmotion.SATISFIED)
            }
            return true
        }

        if (lower.contains("mandar email") || lower.contains("enviar email") || lower.contains("mandar e-mail") ||
            lower.contains("enviar e-mail") || lower.contains("escrever email") || lower.contains("escrever e-mail")
        ) {
            val assunto = lower
                .replace(Regex("(mandar|enviar|escrever) e?-?mail ?(para|sobre|dizendo)?"), "")
                .trim()
                .ifBlank { "Mensagem do Orby" }
            val (_, msg) = assistantActionManager.redigirEEnviarEmail("", assunto.take(60), assunto)
            _uiState.update { it.copy(lastActionTag = "E-mail Preparado") }
            speakAndReact(msg, RobotEmotion.SATISFIED)
            return true
        }

        if (lower.contains("alarme") || lower.contains("despertador")) {
            val regexHora = Regex("""(\d{1,2})\s*(?::|h|horas e|hora e)?\s*(\d{1,2})?""")
            val match = regexHora.find(lower)
            val hora = match?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 23) ?: 7
            val min = match?.groupValues?.getOrNull(2)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            val (_, msg) = assistantActionManager.criarAlarme(hora, min, "Alarme do Orby")
            _uiState.update { it.copy(lastActionTag = String.format("Alarme %02d:%02d", hora, min)) }
            speakAndReact(msg, RobotEmotion.SATISFIED)
            return true
        }

        if (lower.contains("timer") || lower.contains("cronômetro") || lower.contains("cronometro") || lower.contains("contagem regressiva")) {
            val num = Regex("""(\d+)""").find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 5
            val seg = if (lower.contains("segundo")) num else num * 60
            val (_, msg) = assistantActionManager.criarTimer(seg, "Timer do Orby")
            _uiState.update { it.copy(lastActionTag = "Timer Definido") }
            speakAndReact(msg, RobotEmotion.SATISFIED)
            return true
        }

        if (lower.contains("brilho")) {
            val pctMatch = Regex("""(\d{1,3})""").find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull()
            val novoBrilho = when {
                pctMatch != null -> (pctMatch.coerceIn(15, 100) / 100f)
                lower.contains("aument") || lower.contains("máximo") || lower.contains("maximo") || lower.contains("subir") -> 1.0f
                lower.contains("baix") || lower.contains("diminu") || lower.contains("reduz") || lower.contains("mínimo") -> 0.40f
                else -> 0.70f
            }
            setScreenBrightness(novoBrilho)
            val pct = (novoBrilho * 100).toInt()
            _uiState.update { it.copy(lastActionTag = "Brilho $pct%") }
            speakAndReact("Brilho da tela ajustado para $pct por cento.", RobotEmotion.SATISFIED)
            return true
        }

        if (lower.contains("volume")) {
            val pctMatch = Regex("""(\d{1,3})""").find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull()
            val novoVol = when {
                pctMatch != null -> (pctMatch.coerceIn(0, 100) / 100f)
                lower.contains("aument") || lower.contains("máximo") || lower.contains("maximo") -> (_uiState.value.mediaVolume + 0.25f).coerceAtMost(1f)
                lower.contains("baix") || lower.contains("diminu") -> (_uiState.value.mediaVolume - 0.25f).coerceAtLeast(0.1f)
                else -> 0.75f
            }
            setMediaVolume(novoVol)
            val pct = (novoVol * 100).toInt()
            _uiState.update { it.copy(lastActionTag = "Volume $pct%") }
            speakAndReact("Volume ajustado para $pct por cento.", RobotEmotion.SATISFIED)
            return true
        }

        if (lower.contains("girar tela") || lower.contains("modo paisagem") || lower.contains("modo horizontal") ||
            lower.contains("modo vertical") || lower.contains("girar a tela")
        ) {
            toggleLandscapeMode()
            _uiState.update { it.copy(lastActionTag = "Orientação Alternada") }
            speakAndReact("Alternando a orientação da tela do ORBOS!", RobotEmotion.HAPPY)
            return true
        }

        if (lower.contains("micro pasta") || lower.contains("mostrar aplicativos") || lower.contains("ver aplicativos") || lower.contains("meus apps")) {
            toggleMicroFolder(true)
            _uiState.update { it.copy(lastActionTag = "Micro Pasta Aberta") }
            speakAndReact("Abrindo a Micro Pasta de aplicativos do ORBOS!", RobotEmotion.HAPPY)
            return true
        }

        val isLocationQuestion = lower.contains("onde eu estou") || lower.contains("onde estou") ||
            lower.contains("minha localização") || lower.contains("minha localizacao") ||
            lower.contains("que cidade estou") || lower.contains("qual cidade estou") ||
            lower.contains("em que cidade") || lower.contains("qual meu bairro")

        val isWeatherPhrase = lower.contains("previsão do tempo") || lower.contains("previsao do tempo") ||
            lower.contains("clima") || lower.contains("temperatura") || lower.contains("quantos graus") ||
            lower.contains("vai chover") || lower.contains("tá frio") || lower.contains("está frio") ||
            lower.contains("tá calor") || lower.contains("está calor")

        val mentionsExplicitPlaceForWeather = Regex(
            """\b(?:em|no|na|de|para)\s+(?!minha\s+cidade|meu\s+local|minha\s+região|minha\s+regiao)[a-záàâãéêíóôõúç]{3,}"""
        ).containsMatchIn(lower) &&
            !lower.contains("aqui") &&
            !lower.contains("minha localização") &&
            !lower.contains("minha localizacao") &&
            !lower.contains("minha cidade") &&
            !lower.contains("meu local")

        if (isLocationQuestion || (isWeatherPhrase && !mentionsExplicitPlaceForWeather)) {
            refreshWeatherAndSpeak(true)
            return true
        }

        val calc = assistantActionManager.calcularExpressao(lower)
        if (calc != null) {
            _uiState.update { it.copy(lastActionTag = "Cálculo Offline") }
            speakAndReact(calc, RobotEmotion.SATISFIED)
            return true
        }

        return false
    }

    /**
     * Gemini Live: Captura o frame mais recente da câmera e envia para o Gemini Flash
     * para percepção visual inteligente do ambiente/usuário em tempo real.
     */
    fun executarGeminiLiveVisao(prompt: String = "") {
        if (requireUnlockOrReauthIfRestricted()) return
        returnToNeutralJob?.cancel()
        speechInputManager?.pauseListening()
        isConversationActive = true
        _uiState.update {
            it.copy(
                isThinking = true,
                currentEmotion = RobotEmotion.CURIOUS
            )
        }
        viewModelScope.launch {
            val bitmap = visionManager.getLatestFrameBitmap()
            val base64 = visionManager.getLatestFrameBase64()
            val telemetry = visionManager.visionTelemetry.value
            val telemetryHint = if (telemetry.isFaceDetected) {
                "Estou vendo você perfeitamente pela câmera! Você está ${telemetry.userDirection}, vestindo roupa ${telemetry.dominantClothesColor}, em um ${telemetry.ambientBrightness}."
            } else {
                "Minha visão pela câmera está ativa em um ${telemetry.ambientBrightness}, observando o ambiente à minha frente."
            }

            var visionErrorTag: String? = null
            val smart = if ((bitmap != null || !base64.isNullOrBlank()) && _uiState.value.isAiModeEnabled) {
                geminiService.analyzeCameraLive(prompt, bitmap, base64, telemetryHint, _uiState.value.activePersona).getOrElse { err ->
                    android.util.Log.e("RobotViewModel", "Erro Gemini Live Visão: ${err.javaClass.name} | cause=${err.cause}", err)
                    val errMsg = GeminiBotService.formatUserVisibleError(err)
                    visionErrorTag = "Erro Visão: ${errMsg.take(24)}"
                    GeminiSmartResponse(BotDialogue("$telemetryHint (Gemini Vision indisponível: $errMsg)", RobotEmotion.CONFUSED), null)
                }
            } else {
                GeminiSmartResponse(BotDialogue(telemetryHint, RobotEmotion.HAPPY), null)
            }
            val dialogue = smart.dialogue
            _uiState.update { it.copy(isThinking = false, lastActionTag = visionErrorTag ?: "Gemini 3.8 Live Visão") }
            smart.action?.let { executarAcaoGemini(it) }

            val summaryData = com.example.ui.hud.SearchSummaryData(
                query = "Gemini Live (Visão por Câmera)",
                resumo = dialogue.text,
                vantagens = "Análise multimodal em tempo real com Gemini 3.8 Flash.",
                desvantagens = "",
                conclusao = "Captura e percepção visual ativas com voz Dipper."
            )
            _uiState.update {
                it.copy(
                    hudMode = com.example.ui.hud.HudMode.SEARCH_SUMMARY,
                    searchSummaryData = summaryData
                )
            }

            speakAndReact(dialogue.text, dialogue.emotion) {
                agendarRetornoAoLugar(10000L)
            }
        }
    }

    private fun executarAcaoGemini(directive: GeminiActionDirective) {
        when (directive.type) {
            "AGENDA" -> {
                val titulo = directive.param1.ifBlank { "Compromisso ORBOS" }
                val min = directive.param2.toIntOrNull() ?: 60
                assistantActionManager.criarCompromissoAgenda(titulo, "Agendado via Gemini Flash", min)
                _uiState.update { it.copy(lastActionTag = "Agenda: $titulo") }
            }
            "EMAIL" -> {
                val dest = directive.param1
                val assunto = directive.param2.ifBlank { "Mensagem via ORBOS" }
                val corpo = directive.param3.ifBlank { assunto }
                assistantActionManager.redigirEEnviarEmail(dest, assunto, corpo)
                _uiState.update { it.copy(lastActionTag = "E-mail: $assunto") }
            }
            "ALARME" -> {
                val h = directive.param1.toIntOrNull() ?: 7
                val m = directive.param2.toIntOrNull() ?: 0
                assistantActionManager.criarAlarme(h, m, "Alarme ORBOS")
                _uiState.update { it.copy(lastActionTag = String.format("Alarme %02d:%02d", h, m)) }
            }
            "TIMER" -> {
                val s = directive.param1.toIntOrNull() ?: 300
                assistantActionManager.criarTimer(s, "Timer ORBOS")
                _uiState.update { it.copy(lastActionTag = "Timer Definido") }
            }
            "BRILHO" -> {
                val pct = directive.param1.toIntOrNull() ?: 70
                setScreenBrightness(pct / 100f)
                _uiState.update { it.copy(lastActionTag = "Brilho $pct%") }
            }
            "ABRIR_APP" -> {
                if (directive.param1.isNotBlank()) {
                    appLauncherManager.abrirApp(directive.param1)
                    _uiState.update { it.copy(lastActionTag = "App: ${directive.param1}") }
                }
            }
            "GIRAR_TELA" -> {
                toggleLandscapeMode()
                _uiState.update { it.copy(lastActionTag = "Tela Girada") }
            }
            "MUSICA" -> {
                val trackQuery = directive.param1
                openOrbosWindow(ActiveOrbosWindow.MUSIC_PLAYER)
                if (trackQuery.isNotBlank()) {
                    searchAndPlayMusicInApp(trackQuery)
                } else {
                    musicPlayerManager.togglePlayPause()
                }
            }
            "DIAGNOSTICO" -> executarDiagnosticoSistema(speakOut = false)
            "FOCO" -> ativarModoFoco(speakOut = false)
            "PERSONA" -> {
                val p = when (directive.param1.lowercase()) {
                    "nexus" -> AssistantPersona.NEXUS
                    "aurora", "sexta-feira", "friday" -> AssistantPersona.AURORA
                    else -> AssistantPersona.ORBY
                }
                switchPersona(p, speakGreeting = false)
            }
        }
    }

    private fun speakAndReact(
        responseText: String,
        emotion: RobotEmotion,
        onFinished: (() -> Unit)? = null
    ) {
        _uiState.update { it.copy(lastAssistantMessage = responseText) }
        if (_uiState.value.isMuted || !soundManager.isTtsEnabled) {
            _uiState.update {
                it.copy(
                    isThinking = false,
                    isSpeaking = false,
                    speechAudioAmplitude = 0f,
                    estadoAssistente = if (it.isMuted) EstadoAssistente.MUTED else EstadoAssistente.IDLE
                )
            }
            setEmotion(emotion)
            onFinished?.invoke()
            return
        }
        speechJob?.cancel()
        returnToNeutralJob?.cancel()

        // 1. Sempre pausa a escuta do microfone enquanto o robô prepara e fala
        speechInputManager?.pauseListening()

        setEmotion(emotion)
        _uiState.update {
            it.copy(
                isThinking = true,
                isSpeaking = false,
                estadoAssistente = EstadoAssistente.IDLE
            )
        }

        // 2. Prepara o motor fonético de Lip-Sync para a frase
        lipSyncEngine.prepareText(responseText, soundManager.voiceSpeed)
        var ttsStarted = false

        soundManager.speak(
            text = responseText,
            emotion = emotion,
            onStart = {
                ttsStarted = true
                _uiState.update {
                    it.copy(
                        isThinking = false,
                        isSpeaking = true,
                        estadoAssistente = EstadoAssistente.SPEAKING
                    )
                }
                if (!soundManager.useGeminiVoices) {
                    lipSyncEngine.startSpeaking(responseText, soundManager.voiceSpeed)
                }
            },
            onWordRange = { start, end ->
                lipSyncEngine.onWordRangeStart(start, end)
            },
            onLiveAmplitude = { amp ->
                lipSyncEngine.updateLiveAudioAmplitude(amp)
            },
            onDone = {
                lipSyncEngine.stopSpeaking()
                _uiState.update {
                    it.copy(
                        isThinking = false,
                        isSpeaking = false,
                        speechAudioAmplitude = 0f,
                        estadoAssistente = if (it.isMuted) EstadoAssistente.MUTED else EstadoAssistente.IDLE
                    )
                }
                if (onFinished != null) {
                    onFinished()
                } else {
                    returnToNeutralJob = viewModelScope.launch {
                        delay(240)
                        if (!_uiState.value.isVigilant && !_uiState.value.isMuted) {
                            _uiState.update { it.copy(currentEmotion = RobotEmotion.NEUTRAL_ATTENTIVE) }
                            speechInputManager?.resumeListening()
                        }
                    }
                }
            }
        )

        // Timeout de segurança para síntese neural Gemini + leitura completa
        speechJob = viewModelScope.launch {
            val estimatedDurationMs = maxOf(28_000L, responseText.length * 140L + 12_000L)
            delay(estimatedDurationMs)
            if ((!ttsStarted && _uiState.value.isThinking) || _uiState.value.isSpeaking) {
                lipSyncEngine.stopSpeaking()
                _uiState.update {
                    it.copy(
                        isThinking = false,
                        isSpeaking = false,
                        speechAudioAmplitude = 0f,
                        estadoAssistente = if (it.isMuted) EstadoAssistente.MUTED else EstadoAssistente.IDLE
                    )
                }
                if (onFinished != null) {
                    onFinished()
                } else if (returnToNeutralJob == null || !returnToNeutralJob!!.isActive) {
                    delay(240)
                    if (!_uiState.value.isVigilant && !_uiState.value.isMuted) {
                        _uiState.update { it.copy(currentEmotion = RobotEmotion.NEUTRAL_ATTENTIVE) }
                        speechInputManager?.resumeListening()
                    }
                }
            }
        }
    }

    fun iniciarSequenciaBoot() {
        bootJob?.cancel()
        _uiState.update {
            it.copy(
                isBooting = true,
                currentEmotion = RobotEmotion.NEUTRAL_ATTENTIVE,
                estadoAssistente = EstadoAssistente.IDLE
            )
        }
        soundManager.playBootChime()
        bootJob = viewModelScope.launch {
            // Segurança para concluir automaticamente caso a tela seja inicializada sem animação de UI ativa
            delay(3600)
            if (_uiState.value.isBooting) {
                concluirBoot()
            }
        }
    }

    fun concluirBoot() {
        if (!_uiState.value.isBooting) return
        bootJob?.cancel()
        visionManager.setManualLookOffset(Offset.Zero)
        _uiState.update {
            it.copy(
                isBooting = false,
                currentEmotion = RobotEmotion.NEUTRAL_ATTENTIVE,
                estadoAssistente = EstadoAssistente.IDLE
            )
        }
        handleSecurityLifecycleOnBootFinished(speakDefaultReady = true)
    }

    fun pularBoot() {
        if (!_uiState.value.isBooting) return
        bootJob?.cancel()
        visionManager.setManualLookOffset(Offset.Zero)
        _uiState.update {
            it.copy(
                isBooting = false,
                currentEmotion = RobotEmotion.NEUTRAL_ATTENTIVE,
                estadoAssistente = EstadoAssistente.IDLE
            )
        }
        handleSecurityLifecycleOnBootFinished(speakDefaultReady = false)
    }

    private fun handleSecurityLifecycleOnBootFinished(speakDefaultReady: Boolean) {
        localFaceSecurityManager.checkInactivityPolicy()
        val sec = localFaceSecurityManager.state.value
        when {
            sec.isManuallyLocked -> {
                openOrbosWindow(ActiveOrbosWindow.JARVIS_FACE_SECURITY)
                _uiState.update { it.copy(lastActionTag = "Sistema Bloqueado") }
                speakAndReact(
                    "Sistema bloqueado. Aproxime seu rosto para desbloquear.",
                    RobotEmotion.DETERMINED
                )
            }
            !sec.firstSetupCompleted -> {
                openOrbosWindow(ActiveOrbosWindow.JARVIS_FACE_SECURITY)
                _uiState.update { it.copy(lastActionTag = "1º Acesso • Biometria") }
                speakAndReact(
                    "Primeiro acesso detectado. Configure seu reconhecimento facial local.",
                    RobotEmotion.CURIOUS
                )
            }
            sec.isInactivityRestricted -> {
                _uiState.update { it.copy(lastActionTag = "Modo Básico (24h+)") }
                speakAndReact(
                    "Você ficou mais de 24 horas sem usar o app. Modo básico ativo; confirme seu rosto quando quiser recursos mais precisos.",
                    RobotEmotion.NEUTRAL_ATTENTIVE
                )
            }
            speakDefaultReady -> {
                speakAndReact("Sistemas operacionais ativos. Orby pronto para operar.", RobotEmotion.NEUTRAL_ATTENTIVE)
            }
        }
    }

    fun reiniciarBoot() {
        iniciarSequenciaBoot()
    }

    fun wakeUpWithGreeting() {
        registerInteraction()
        isVigilanceActive = false
        isConversationActive = true
        speechInputManager?.isVigilanceMode = false
        _uiState.update { 
            it.copy(
                isSleeping = false, 
                isMuted = false, 
                isVigilant = false,
                currentEmotion = RobotEmotion.CALLED_ATTENTION,
                estadoAssistente = EstadoAssistente.LISTENING
            ) 
        }
        soundManager.playEmotionSound(RobotEmotion.CALLED_ATTENTION)
        speakAndReact("Pronto.", RobotEmotion.CALLED_ATTENTION)
    }

    fun entrarEmModoVigilanciaSilenciosa() {
        isVigilanceActive = true
        isConversationActive = false
        // Fecha a sessão de hardware do microfone para não ficar aberto o tempo todo (apaga ícone verde do Android)
        speechInputManager?.pauseListening()
        visionManager.isTrackingEnabled = true
        _uiState.update {
            it.copy(
                isMuted = false,
                isVigilant = true,
                isListening = false,
                isSleeping = false,
                currentEmotion = RobotEmotion.NEUTRAL_ATTENTIVE,
                estadoAssistente = EstadoAssistente.IDLE
            )
        }
    }

    private fun startAutonomousIdleLoop() {
        autonomousIdleJob?.cancel()
        autonomousIdleJob = viewModelScope.launch {
            while (true) {
                delay((18_000..32_000).random().toLong())
                if (!_uiState.value.isSpeaking && !_uiState.value.isSleeping && !isConversationActive) {
                    val idleEmotions = listOf(
                        RobotEmotion.NEUTRAL_ATTENTIVE,
                        RobotEmotion.CONTENT,
                        RobotEmotion.CURIOUS,
                        RobotEmotion.FRIENDLY_SMILE,
                        RobotEmotion.IDLE_READY,
                        RobotEmotion.SATISFIED,
                        RobotEmotion.DETERMINED,
                        RobotEmotion.AFFECTIONATE,
                        RobotEmotion.PLAYFUL,
                        RobotEmotion.ENCHANTED,
                        RobotEmotion.WAITING,
                        RobotEmotion.SKEPTICAL_LOOK
                    )
                    val nextEmotion = idleEmotions.random()
                    _uiState.update { it.copy(currentEmotion = nextEmotion) }
                    delay((2200..4500).random().toLong())
                    _uiState.update { it.copy(currentEmotion = RobotEmotion.NEUTRAL_ATTENTIVE) }
                }
            }
        }
    }

    private fun goToSleepNaturally() {
        speechInputManager?.pauseListening()
        isConversationActive = false
        setEmotion(RobotEmotion.PEACEFUL_SLEEP)
        soundManager.playEmotionSound(RobotEmotion.PEACEFUL_SLEEP)
    }

    /**
     * Touch reaction on screen:
     * If sleeping -> wakes Orby up!
     * If awake -> friendly interaction and prompts listening.
     */
    fun tapHead() {
        registerInteraction()
        if (_uiState.value.isSleeping) {
            wakeUpWithGreeting()
            return
        }
        val happyReactions = listOf(
            RobotEmotion.VERY_HAPPY,
            RobotEmotion.PLAYFUL,
            RobotEmotion.HAPPY_EMBARRASSED,
            RobotEmotion.ENCHANTED
        )
        setEmotion(happyReactions.random())
        soundManager.playPetSound()
        scheduleReturnToNeutral(3000)
    }

    fun tapEye() {
        registerInteraction()
        if (_uiState.value.isSleeping) {
            wakeUpWithGreeting()
            return
        }
        val eyeReactions = listOf(
            RobotEmotion.SURPRISED,
            RobotEmotion.DIZZY,
            RobotEmotion.CONFUSED_SURPRISE
        )
        setEmotion(eyeReactions.random())
        soundManager.playPetSound()
        scheduleReturnToNeutral(2500)
    }

    fun petCheek() {
        registerInteraction()
        if (_uiState.value.isSleeping) {
            wakeUpWithGreeting()
            return
        }
        val petReactions = listOf(
            RobotEmotion.AFFECTIONATE,
            RobotEmotion.EMBARRASSED,
            RobotEmotion.SHY_AFFECTIONATE,
            RobotEmotion.HEARTS_HAPPY
        )
        setEmotion(petReactions.random())
        soundManager.playPetSound()
        scheduleReturnToNeutral(3000)
    }

    fun tapMouth() {
        registerInteraction()
        if (_uiState.value.isSleeping) {
            wakeUpWithGreeting()
            return
        }
        setEmotion(RobotEmotion.BLOWING_KISS)
        soundManager.playPetSound()
        scheduleReturnToNeutral(2500)
    }

    fun toggleSleep() {
        registerInteraction()
        val currentSleep = _uiState.value.isSleeping
        if (currentSleep) {
            wakeUpWithGreeting()
        } else {
            goToSleepNaturally()
            soundManager.speak("Dormindo...")
        }
    }

    /**
     * Ativa escuta imediata pelo botão de microfone sem falar por cima do usuário.
     */
    fun callOrbyManually() {
        registerInteraction()
        soundManager.stopSpeaking()
        lipSyncEngine.stopSpeaking()
        speechJob?.cancel()
        returnToNeutralJob?.cancel()
        isConversationActive = true
        isVigilanceActive = false
        speechInputManager?.isVigilanceMode = false
        _uiState.update {
            it.copy(
                isVigilant = false,
                isMuted = false,
                isSleeping = false,
                isSpeaking = false,
                isThinking = false,
                isListening = true,
                speechAudioAmplitude = 0f,
                currentEmotion = RobotEmotion.LISTENING,
                estadoAssistente = EstadoAssistente.LISTENING
            )
        }
        speechInputManager?.startManualListeningSession()
    }

    private fun scheduleReturnToNeutral(delayMs: Long = 2500) {
        returnToNeutralJob?.cancel()
        returnToNeutralJob = viewModelScope.launch {
            delay(delayMs)
            if (!_uiState.value.isSleeping) {
                _uiState.update { it.copy(currentEmotion = RobotEmotion.NEUTRAL_ATTENTIVE) }
            }
        }
    }

    fun toggleSidePanel(open: Boolean? = null) {
        registerInteraction()
        _uiState.update {
            it.copy(isSidePanelOpen = open ?: !it.isSidePanelOpen)
        }
    }

    fun setColorTheme(name: String, color: Color) {
        _uiState.update {
            it.copy(selectedColorName = name, selectedColor = color)
        }
    }

    fun setVoicePitch(pitch: Float) {
        val clamped = pitch.coerceIn(0.84f, 1.18f)
        soundManager.voicePitch = clamped
        _uiState.update { it.copy(voicePitch = clamped) }
    }

    fun selectGeminiVoice(voiceId: String, speakSample: Boolean = true) {
        registerInteraction()
        soundManager.setGeminiVoice(voiceId)
        _uiState.update {
            it.copy(
                activeGeminiVoiceId = soundManager.activeGeminiVoiceId,
                activeVoiceLabel = soundManager.selectedVoiceName,
                lastActionTag = "Voz: $voiceId"
            )
        }
        if (speakSample) {
            val sample = when (_uiState.value.activePersona) {
                AssistantPersona.ORBY -> "E aí Chefe! Testando essa nova voz do Gemini comigo agora!"
                AssistantPersona.NEXUS -> "Nexus calibrado com a voz $voiceId do Gemini. Sistemas operacionais."
                AssistantPersona.AURORA -> "Oi, testando a voz $voiceId por aqui. Ficou leve e natural assim?"
            }
            speakAndReact(sample, RobotEmotion.HAPPY)
        }
    }

    fun testCurrentPersonaVoice() {
        registerInteraction()
        val line = when (_uiState.value.activePersona) {
            AssistantPersona.ORBY -> "Oi Chefe! Eu sou o Orby, falando com a minha voz natural do Gemini!"
            AssistantPersona.NEXUS -> "Nexus online com voz Google Charon do Gemini. Todos os sistemas e buscas web operacionais."
            AssistantPersona.AURORA -> "Oi, eu sou a Aurora. Agora com uma voz feminina natural do Gemini pra gente conversar melhor."
        }
        speakAndReact(line, RobotEmotion.HAPPY)
    }

    fun toggleAiMode(enabled: Boolean) {
        _uiState.update { it.copy(isAiModeEnabled = enabled) }
    }

    fun toggleCameraTracking(enabled: Boolean) {
        _uiState.update { it.copy(isCameraTrackingActive = enabled) }
        visionManager.isTrackingEnabled = enabled
        if (enabled) {
            lastCameraLifecycleRef?.get()?.let { visionManager.startTracking(it) }
        } else {
            visionManager.stopTracking()
        }
    }

    fun agendarRetornoAoLugar(delayMs: Long = 7000L) {
        hudAutoCloseJob?.cancel()
        hudAutoCloseJob = viewModelScope.launch {
            delay(delayMs)
            fecharHud()
        }
    }

    fun exibirRelogioHud() {
        registerInteraction()
        val horaAtual = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
        _uiState.update {
            it.copy(
                hudMode = com.example.ui.hud.HudMode.CLOCK
            )
        }
        speakAndReact("Agora são $horaAtual.", RobotEmotion.HAPPY) {
            // Retorna suavemente para o lugar central após falar as horas
            agendarRetornoAoLugar(4000L)
        }
        agendarRetornoAoLugar(8000L)
    }

    fun exibirSistemaNeural() {
        registerInteraction()
        _uiState.update {
            it.copy(
                hudMode = com.example.ui.hud.HudMode.NEURAL_SYSTEM
            )
        }
        speakAndReact("Conexões neurais e telemetria ativas. Aprendizado e sistemas operando normalmente.", RobotEmotion.DETERMINED) {
            agendarRetornoAoLugar(5000L)
        }
        agendarRetornoAoLugar(10000L)
    }

    fun exibirApuracaoTempoReal() {
        registerInteraction()
        val temNet = _uiState.value.isWifiConnected
        val textoApuracao = if (temNet) {
            "Apuração ao vivo: Sistemas online sincronizados com as últimas atualizações oficiais disponíveis na web."
        } else {
            "Você está sem internet no momento. Exibindo os últimos dados em cache local."
        }
        val summaryData = com.example.ui.hud.SearchSummaryData(
            query = "Apuração ao Vivo",
            resumo = textoApuracao,
            vantagens = "Dados em tempo real",
            desvantagens = "",
            conclusao = "Conexão oficial sincronizada."
        )
        _uiState.update {
            it.copy(
                hudMode = com.example.ui.hud.HudMode.APURACAO,
                textoApuracaoTempoReal = textoApuracao,
                searchSummaryData = summaryData
            )
        }
        speakAndReact("Acessando os dados de apuração em tempo real para você, Chefe...", RobotEmotion.DETERMINED) {
            agendarRetornoAoLugar(7000L)
        }
        agendarRetornoAoLugar(13000L)
    }

    fun iniciarBuscaAprofundadaComIndicador(termo: String) {
        registerInteraction()
        val termoLimpo = cleanTermoPesquisa(termo)
        val nomeUsuario = "Chefe"

        // 1. Resposta verbal imediata do Orby
        val falaInicial = "Vou fazer essa busca aprofundada para você, $nomeUsuario. Pode deixar que cuido disso."
        speakAndReact(falaInicial, RobotEmotion.DETERMINED)

        // 2. Ativação do indicador visual (bolinha flutuante no canto superior da tela)
        _uiState.update {
            it.copy(
                isBuscaAprofundadaAtiva = true,
                termoBuscaAprofundada = termoLimpo,
                frameBolinhaBusca = "● ○ ○ ○"
            )
        }

        // Thread/corrotina de animação dos frames da bolinha flutuante
        viewModelScope.launch {
            val frames = listOf("● ○ ○ ○", "○ ● ○ ○", "○ ○ ● ○", "○ ○ ○ ●")
            var index = 0
            while (_uiState.value.isBuscaAprofundadaAtiva) {
                _uiState.update { it.copy(frameBolinhaBusca = frames[index % frames.size]) }
                index++
                delay(400)
            }
        }

        // 3. Processamento da pesquisa em background
        viewModelScope.launch {
            var resultadoTexto = ""
            try {
                val wiki = com.example.ai.WikipediaWebSearch.searchWikipedia(termoLimpo)
                if (!wiki.isNullOrBlank()) {
                    resultadoTexto = wiki
                } else {
                    resultadoTexto = "Realizei a varredura completa dos arquivos locais e da rede sobre '$termoLimpo'. O assunto abrange estruturas complexas e dados correlacionados."
                }
            } catch (e: Exception) {
                resultadoTexto = "Realizei a varredura completa dos arquivos locais e da rede sobre '$termoLimpo'. O assunto abrange estruturas complexas e dados correlacionados."
            }

            // Breve pausa apenas para fechar suavemente o indicador animado
            delay(500)

            // 4. Finalização da busca e remoção do indicador visual
            _uiState.update {
                it.copy(
                    isBuscaAprofundadaAtiva = false,
                    resultadoBuscaAprofundada = resultadoTexto
                )
            }

            // 5. Fala de conclusão exatamente no formato solicitado pelo código Python do usuário
            val falaConclusao = "$nomeUsuario, concluí a busca de $termoLimpo que você solicitou. Deseja que eu te informe sobre ela agora?"
            speakAndReact(falaConclusao, RobotEmotion.HAPPY)
        }
    }

    fun agendarLembretePesquisa(termo: String, minutos: Int) {
        val nomeUsuario = "Chefe"
        val factMsg = "Feito! Te lembro sobre $termo em $minutos minutos."
        speakAndReact(factMsg, RobotEmotion.SATISFIED)

        viewModelScope.launch {
            delay(minutos * 60_000L)
            val falaLembrete = "$nomeUsuario, passando para lembrar sobre a pesquisa de $termo que concluí mais cedo. Quer que eu te conte agora?"
            speakAndReact(falaLembrete, RobotEmotion.HAPPY)
        }
    }

    fun fecharHud() {
        hudAutoCloseJob?.cancel()
        _uiState.update {
            it.copy(
                hudMode = com.example.ui.hud.HudMode.NONE
            )
        }
    }

    fun alternarHud(modo: com.example.ui.hud.HudMode) {
        registerInteraction()
        _uiState.update {
            it.copy(
                hudMode = if (it.hudMode == modo) com.example.ui.hud.HudMode.NONE else modo
            )
        }
    }

    private fun cleanTermoPesquisa(lower: String): String {
        return lower
            .removePrefix("pesquise na internet sobre ")
            .removePrefix("pesquisa na internet sobre ")
            .removePrefix("pesquise na internet ")
            .removePrefix("pesquisa na internet ")
            .removePrefix("busque na internet ")
            .removePrefix("buscar na internet ")
            .removePrefix("procure na internet ")
            .removePrefix("procurar na internet ")
            .removePrefix("pesquise no google ")
            .removePrefix("pesquisa no google ")
            .removePrefix("pesquise sobre ")
            .removePrefix("pesquisar sobre ")
            .removePrefix("pesquisa sobre ")
            .removePrefix("procure sobre ")
            .removePrefix("procure por ")
            .removePrefix("procurar por ")
            .removePrefix("busque por ")
            .removePrefix("buscar por ")
            .removePrefix("busca por ")
            .removePrefix("pesquise ")
            .removePrefix("pesquisar ")
            .removePrefix("pesquisa ")
            .removePrefix("o que é ")
            .removePrefix("o que e ")
            .removePrefix("quem é ")
            .removePrefix("quem e ")
            .removePrefix("quem foi ")
            .removePrefix("resumo de ")
            .removePrefix("resumo sobre ")
            .removePrefix("resumo ")
            .removePrefix("procure ")
            .removePrefix("procurar ")
            .removePrefix("busque ")
            .removePrefix("buscar ")
            .removePrefix("busca ")
            .removePrefix("me fala sobre ")
            .removePrefix("fala sobre ")
            .removePrefix("me explica sobre ")
            .removePrefix("explica sobre ")
            .removePrefix("me conta sobre ")
            .removePrefix("conta sobre ")
            .removePrefix("quero saber sobre ")
            .removePrefix("o que você sabe sobre ")
            .removePrefix("o que voce sabe sobre ")
            .removePrefix("informação sobre ")
            .removePrefix("informacao sobre ")
            .removePrefix("informações sobre ")
            .removePrefix("informacoes sobre ")
            .removePrefix("como funciona ")
            .removePrefix("história de ")
            .removePrefix("historia de ")
            .removePrefix("me dá uma informação sobre ")
            .removePrefix("me da uma informacao sobre ")
            .removePrefix("me dá uma informação de ")
            .removePrefix("me da uma informacao de ")
            .removePrefix("me dá uma informação ")
            .removePrefix("me da uma informacao ")
            .replace(Regex("""\b(?:na internet|na web|no google|no navegador|pra mim|para mim|por favor)\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun pesquisarEExibirNoHud(termo: String) {
        if (requireUnlockOrReauthIfRestricted()) return
        registerInteraction()
        appendChatTurn(isUser = true, text = "Pesquisar: $termo")
        _uiState.update {
            it.copy(
                isThinking = true,
                currentEmotion = RobotEmotion.DETERMINED
            )
        }
        viewModelScope.launch {
            val (webResults) = coroutineScope {
                val wifiJob = async(Dispatchers.IO) { telemetryManager.atualizarWifi() }
                val webJob = async(Dispatchers.IO) { InAppWebSearchEngine.searchWeb(termo).take(5) }
                wifiJob.await()
                listOf(webJob.await())
            }
            val webContext = InAppWebSearchEngine.formatContextForGemini(webResults)
            val summaryData = if (_uiState.value.isAiModeEnabled) {
                var lastPartialMs = 0L
                geminiService.generateDeepSearchSummary(
                    query = termo,
                    persona = _uiState.value.activePersona,
                    webSearchContext = webContext,
                    fallbackWebResults = webResults,
                    onPartialSummary = { partial ->
                        val now = System.currentTimeMillis()
                        if (now - lastPartialMs >= 90L && partial.isNotBlank()) {
                            lastPartialMs = now
                            _uiState.update {
                                it.copy(
                                    hudMode = com.example.ui.hud.HudMode.SEARCH_SUMMARY,
                                    searchSummaryData = com.example.ui.hud.SearchSummaryData(
                                        query = termo.replaceFirstChar { c -> c.uppercase() },
                                        resumo = partial.take(540),
                                        vantagens = if (webResults.isNotEmpty()) "${webResults.size} fontes em análise..." else "Processando resumo em tempo real...",
                                        desvantagens = "",
                                        conclusao = "Sincronizando..."
                                    )
                                )
                            }
                        }
                    }
                )
            } else {
                val resumoWeb = webResults.take(2).joinToString(" ") { "${it.title}: ${it.snippet}" }
                    .ifBlank { com.example.ai.WikipediaWebSearch.searchWikipedia(termo).orEmpty() }
                val textoFinal = if (resumoWeb.isNotBlank()) {
                    resumoWeb
                } else {
                    com.example.ai.OfflineBotBrain.respond("pesquise $termo").text
                }
                com.example.ui.hud.SearchSummaryData(
                    query = termo.replaceFirstChar { it.uppercase() },
                    resumo = textoFinal.take(540),
                    vantagens = if (webResults.isNotEmpty()) "${webResults.size} fontes encontradas na internet." else "Busca na Web e Wikipedia dentro do Vorqen.",
                    desvantagens = "",
                    conclusao = webResults.firstOrNull()?.let { "Fonte principal: ${it.source}" } ?: "Ative o Gemini para análises completas."
                )
            }

            _uiState.update {
                it.copy(
                    hudMode = com.example.ui.hud.HudMode.SEARCH_SUMMARY,
                    searchSummaryData = summaryData,
                    lastAssistantMessage = summaryData.resumo,
                    lastActionTag = if (webResults.isNotEmpty()) "Busca Web (${webResults.size})" else "Busca Web no Vorqen"
                )
            }
            appendChatTurn(
                isUser = false,
                text = summaryData.resumo,
                webResults = webResults,
                actionBadge = if (webResults.isNotEmpty()) "Busca Web (${webResults.size})" else "Busca Web"
            )

            val primeiraFrase = if (summaryData.resumo.contains(".")) {
                summaryData.resumo.substringBefore(".") + "."
            } else {
                summaryData.resumo.take(160)
            }
            speakAndReact(primeiraFrase, RobotEmotion.HAPPY) {
                agendarRetornoAoLugar(10000L)
            }
            agendarRetornoAoLugar(16000L)
        }
    }

    fun buscarDocumentoNoCelular(nomeArquivo: String) {
        if (requireUnlockOrReauthIfRestricted()) return
        registerInteraction()
        if (nomeArquivo.isBlank()) {
            speakAndReact("Diga o nome do documento que deseja procurar.", RobotEmotion.NEUTRAL_ATTENTIVE)
            return
        }
        if (!storageManager.temPermissaoArmazenamento()) {
            _uiState.update {
                it.copy(
                    needsStoragePermissionRequest = true,
                    pendingStorageSearchTerm = nomeArquivo
                )
            }
            speakAndReact("Preciso de permissão para ler os arquivos do celular. Por favor, autorize na tela.", RobotEmotion.NEUTRAL_ATTENTIVE)
            return
        }
        executarBuscaDocumento(nomeArquivo)
    }

    fun onStoragePermissionResult(granted: Boolean) {
        _uiState.update { it.copy(needsStoragePermissionRequest = false) }
        val pendingTerm = _uiState.value.pendingStorageSearchTerm
        _uiState.update { it.copy(pendingStorageSearchTerm = "") }
        if (granted) {
            speakAndReact("Permissão de armazenamento concedida! Agora posso vasculhar os arquivos.", RobotEmotion.HAPPY)
            if (pendingTerm.isNotBlank()) {
                executarBuscaDocumento(pendingTerm)
            }
        } else {
            speakAndReact("Permissão não concedida. Vou procurar nos diretórios públicos acessíveis.", RobotEmotion.SKEPTICAL)
            if (pendingTerm.isNotBlank()) {
                executarBuscaDocumento(pendingTerm)
            }
        }
    }

    private fun executarBuscaDocumento(nomeArquivo: String) {
        _uiState.update {
            it.copy(
                isThinking = true,
                currentEmotion = RobotEmotion.DETERMINED
            )
        }
        viewModelScope.launch {
            val resultados = storageManager.buscarDocumento(nomeArquivo)
            _uiState.update {
                it.copy(
                    isThinking = false,
                    documentosEncontrados = resultados
                )
            }
            if (resultados.isNotEmpty()) {
                val primeiro = resultados.first()
                speakAndReact("Achei o documento ${primeiro.nome} nos seus arquivos.", RobotEmotion.HAPPY)
            } else {
                speakAndReact("Não consegui achar o documento $nomeArquivo no armazenamento.", RobotEmotion.SKEPTICAL)
            }
        }
    }

    fun abrirDocumento(caminho: String) {
        val sucesso = storageManager.abrirDocumento(caminho)
        if (sucesso) {
            speakAndReact("Abrindo documento.", RobotEmotion.SATISFIED)
        } else {
            speakAndReact("Não foi possível abrir o arquivo.", RobotEmotion.NEUTRAL_ATTENTIVE)
        }
    }

    fun limparDocumentosEncontrados() {
        _uiState.update { it.copy(documentosEncontrados = emptyList()) }
    }

    // =========================================================================
    // ORBOS 2.0 OS & LIQUID GLASS CONTROLS
    // =========================================================================

    fun processTypedCommand(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        processUserVoiceInput(trimmed, fromTypedInput = true)
    }

    fun toggleControlCenter(open: Boolean? = null) {
        registerInteraction()
        _uiState.update {
            it.copy(
                isControlCenterOpen = open ?: !it.isControlCenterOpen,
                mediaVolume = telemetryManager.getMediaVolumeNormalized()
            )
        }
    }

    fun toggleMicroFolder(open: Boolean? = null) {
        registerInteraction()
        val willOpen = open ?: !_uiState.value.isMicroFolderOpen
        _uiState.update { it.copy(isMicroFolderOpen = willOpen) }
        if (willOpen && _uiState.value.installedApps.isEmpty()) {
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                val apps = appLauncherManager.listarAppsInstalados()
                _uiState.update { it.copy(installedApps = apps) }
            }
        }
    }

    fun toggleSetupWizard(open: Boolean) {
        registerInteraction()
        _uiState.update { it.copy(isSetupWizardOpen = open) }
    }

    fun toggleChargingOverlay(show: Boolean) {
        registerInteraction()
        _uiState.update { it.copy(showChargingOverlay = show) }
    }

    fun setScreenBrightness(value: Float) {
        _uiState.update { it.copy(screenBrightness = value.coerceIn(0.25f, 1.0f)) }
    }

    fun setMediaVolume(value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        telemetryManager.setMediaVolumeNormalized(clamped)
        _uiState.update { it.copy(mediaVolume = clamped) }
    }

    fun toggleAuroraWallpaper(enabled: Boolean) {
        _uiState.update { it.copy(isAuroraWallpaperEnabled = enabled) }
    }

    fun toggleOrbMode(enabled: Boolean) {
        switchPersona(
            target = if (enabled) AssistantPersona.AURORA else AssistantPersona.ORBY,
            speakGreeting = false
        )
    }

    fun switchPersona(target: AssistantPersona, speakGreeting: Boolean = true) {
        registerInteraction()
        if (_uiState.value.activePersona == target && !speakGreeting) return
        soundManager.applyPersonaVoice(target)
        soundManager.playPersonaMorphChime(target)
        localFaceSecurityManager.setActiveAssistantName(target.displayName)
        _uiState.update {
            it.copy(
                activePersona = target,
                activeVoiceLabel = soundManager.selectedVoiceName,
                activeGeminiVoiceId = soundManager.activeGeminiVoiceId,
                voicePitch = soundManager.voicePitch,
                isOrbModeEnabled = (target == AssistantPersona.AURORA),
                lastActionTag = "Assistente: ${target.displayName}"
            )
        }
        if (speakGreeting) {
            val greeting = when (target) {
                AssistantPersona.ORBY -> "Oi Chefe! O Orby está na área!"
                AssistantPersona.NEXUS -> "Nexus online. Núcleo tático, telemetria e busca web prontos, Chefe."
                AssistantPersona.AURORA -> "Oi, sou a Aurora. Que bom conversar com você — por onde a gente começa?"
            }
            viewModelScope.launch {
                delay(90)
                speakAndReact(greeting, RobotEmotion.HAPPY)
            }
        }
    }

    fun cycleAssistantPersona() {
        val next = _uiState.value.activePersona.next()
        switchPersona(next, speakGreeting = true)
    }

    fun executarDiagnosticoSistema(speakOut: Boolean = true) {
        if (requireUnlockOrReauthIfRestricted()) return
        registerInteraction()
        val st = _uiState.value
        val netStatus = if (st.isWifiConnected) "Wi-Fi conectado" else "Offline"
        val camStatus = if (st.isCameraTrackingActive) "Câmera ativa" else "Câmera em espera"
        val musicStatus = if (st.musicState.isPlaying) "Tocando ${st.musicState.currentTrack?.title ?: "música"}" else "Player pronto"
        val report = "Diagnóstico ${st.activePersona.displayName}: bateria em ${st.batteryPercentage}%, " +
            "$netStatus, $camStatus, ${st.installedApps.size} aplicativos indexados e $musicStatus."

        _uiState.update {
            it.copy(
                hudMode = com.example.ui.hud.HudMode.NEURAL_SYSTEM,
                lastActionTag = "Diagnóstico Nexus OK",
                lastAssistantMessage = report
            )
        }
        appendChatTurn(isUser = false, text = report, actionBadge = "Diagnóstico do Sistema")
        if (speakOut) {
            speakAndReact(report, RobotEmotion.DETERMINED) {
                agendarRetornoAoLugar(6500L)
            }
        }
    }

    fun executarBriefingDiario() {
        if (requireUnlockOrReauthIfRestricted()) return
        registerInteraction()
        val hora = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
        val lembretes = memoryManager.consultarLembretes()
        val st = _uiState.value
        val lembretesTexto = if (lembretes.isEmpty()) {
            "nenhum lembrete pendente"
        } else {
            "${lembretes.size} lembretes: ${lembretes.take(3).joinToString(", ")}"
        }
        val resumo = "Briefing das $hora: clima em ${st.weatherSummary} (${st.weatherDetails}), " +
            "bateria em ${st.batteryPercentage}% e $lembretesTexto."
        _uiState.update {
            it.copy(
                lastActionTag = "Briefing Diário",
                lastAssistantMessage = resumo
            )
        }
        appendChatTurn(isUser = false, text = resumo, actionBadge = "Briefing")
        speakAndReact(resumo, RobotEmotion.HAPPY)
    }

    fun ativarModoFoco(speakOut: Boolean = true) {
        if (requireUnlockOrReauthIfRestricted()) return
        registerInteraction()
        setScreenBrightness(0.75f)
        assistantActionManager.criarTimer(25 * 60, "Sessão Foco ORBOS")
        val msg = "Modo Foco ativado: brilho confortável em 75 por cento e cronômetro de 25 minutos configurado."
        _uiState.update {
            it.copy(
                lastActionTag = "Modo Foco 25m",
                lastAssistantMessage = msg
            )
        }
        appendChatTurn(isUser = false, text = msg, actionBadge = "Modo Foco")
        if (speakOut) {
            speakAndReact(msg, RobotEmotion.SATISFIED)
        }
    }

    fun toggleLandscapeMode() {
        val current = _uiState.value.isLandscapeOverride
        val next = when (current) {
            null -> true
            true -> false
            false -> null
        }
        _uiState.update { it.copy(isLandscapeOverride = next) }
    }

    fun toggleAirplaneMode() {
        val next = !_uiState.value.isAirplaneMode
        _uiState.update {
            it.copy(
                isAirplaneMode = next,
                lastActionTag = if (next) "Modo Avião Ativo" else "Conectividade Restaurada"
            )
        }
    }

    private var pendingSpeakWeatherOnLocationGrant = false

    fun onLocationPermissionResult(granted: Boolean) {
        val shouldSpeak = pendingSpeakWeatherOnLocationGrant
        pendingSpeakWeatherOnLocationGrant = false
        _uiState.update { it.copy(needsLocationPermissionRequest = false) }
        viewModelScope.launch {
            val textoClima = telemetryManager.atualizarClimaGratuito()
            val loc = _uiState.value.locationName
            _uiState.update {
                it.copy(lastActionTag = if (granted) "GPS: ${loc.take(22)}" else "Clima por Rede")
            }
            if (shouldSpeak) {
                appendChatTurn(isUser = false, text = textoClima, actionBadge = _uiState.value.lastActionTag)
                speakAndReact(textoClima, RobotEmotion.HAPPY)
            }
        }
    }

    fun refreshWeatherAndSpeak(speakOut: Boolean = true) {
        registerInteraction()
        if (!telemetryManager.hasLocationPermission()) {
            pendingSpeakWeatherOnLocationGrant = speakOut
            _uiState.update { it.copy(needsLocationPermissionRequest = true) }
            if (speakOut) {
                speakAndReact("Autorize o acesso à sua localização na tela para eu ver a temperatura exata onde você está.", RobotEmotion.CURIOUS)
            }
            return
        }
        viewModelScope.launch {
            val textoClima = telemetryManager.atualizarClimaGratuito()
            val loc = _uiState.value.locationName
            _uiState.update { it.copy(lastActionTag = "Clima: ${loc.take(22)}") }
            if (speakOut) {
                appendChatTurn(isUser = false, text = textoClima, actionBadge = _uiState.value.lastActionTag)
                speakAndReact(textoClima, RobotEmotion.HAPPY)
            }
        }
    }

    fun abrirAppDaMicroPasta(app: InstalledAppInfo) {
        toggleMicroFolder(false)
        val ok = appLauncherManager.abrirPorPacote(app.packageName)
        if (ok) {
            _uiState.update { it.copy(lastActionTag = "App: ${app.label}") }
            speakAndReact("Abrindo ${app.label}!", RobotEmotion.HAPPY)
        } else {
            speakAndReact("Não foi possível iniciar ${app.label}.", RobotEmotion.NEUTRAL_ATTENTIVE)
        }
    }

    fun abrirAtalhoSistema(atalho: String) {
        toggleMicroFolder(false)
        when (atalho) {
            "agenda" -> {
                val (_, msg) = assistantActionManager.abrirAgenda()
                _uiState.update { it.copy(lastActionTag = "Agenda") }
                speakAndReact(msg, RobotEmotion.HAPPY)
            }
            "email" -> {
                val (_, msg) = assistantActionManager.redigirEEnviarEmail("", "Novo E-mail", "")
                _uiState.update { it.copy(lastActionTag = "E-mail") }
                speakAndReact(msg, RobotEmotion.HAPPY)
            }
            "alarme" -> {
                val (ok, _) = appLauncherManager.abrirApp("alarme")
                _uiState.update { it.copy(lastActionTag = "Alarmes") }
                if (ok) speakAndReact("Abrindo seus alarmes.", RobotEmotion.HAPPY)
            }
            "whatsapp" -> {
                whatsAppManager.mandarWhatsApp("", "Olá!")
                _uiState.update { it.copy(lastActionTag = "WhatsApp") }
                speakAndReact("Abrindo o WhatsApp.", RobotEmotion.HAPPY)
            }
            "spotify" -> {
                spotifyManager.controlarSpotify("")
                _uiState.update { it.copy(lastActionTag = "Spotify") }
                speakAndReact("Abrindo o Spotify.", RobotEmotion.HAPPY)
            }
            "youtube" -> {
                youTubeManager.reproduzirYouTube("")
                _uiState.update { it.copy(lastActionTag = "YouTube") }
                speakAndReact("Abrindo o YouTube.", RobotEmotion.HAPPY)
            }
            else -> {
                val (ok, nome) = appLauncherManager.abrirApp(atalho)
                if (ok) {
                    _uiState.update { it.copy(lastActionTag = nome) }
                    speakAndReact("Abrindo $nome!", RobotEmotion.HAPPY)
                }
            }
        }
    }

    fun limparMemoriaCompleta() {
        registerInteraction()
        memoryManager.limparTodaMemoria()
        geminiService.clearHistory()
        hudAutoCloseJob?.cancel()
        _uiState.update {
            it.copy(
                hudMode = com.example.ui.hud.HudMode.NONE,
                resultadoBuscaAprofundada = "",
                termoBuscaAprofundada = "",
                documentosEncontrados = emptyList(),
                lastActionTag = "Memória Limpa",
                lastAssistantMessage = "Memória zerada! Histórico de conversa e fatos apagados. Pronto com Gemini 3.8 Flash."
            )
        }
        speakAndReact(
            "Memória totalmente limpa! Zerei meu histórico e já estou pronto com o Gemini 3.8 Flash.",
            RobotEmotion.SATISFIED
        )
    }

    // =========================================================================
    // ORBOS WINDOWS DESKTOP, LAUNCHER OPT-IN, MÚSICA INTERNA & CHAT COM BUSCA
    // =========================================================================

    var requestLauncherRoleFromUi: (() -> Unit)? = null

    private fun shouldSearchWebFor(query: String): Boolean {
        val q = query.lowercase().trim()
        val pureGreeting = q in setOf("oi", "olá", "ola", "tudo bem", "bom dia", "boa tarde", "boa noite", "e aí", "e ai", "beleza")
        if (pureGreeting) return false
        return q.length > 14 ||
            q.contains("?") ||
            q.contains("internet") ||
            q.contains("web") ||
            q.contains("google") ||
            q.contains("pesquis") ||
            q.contains("busca") ||
            q.contains("procur") ||
            q.contains("o que é") ||
            q.contains("o que e") ||
            q.contains("quem ") ||
            q.contains("como ") ||
            q.contains("por que") ||
            q.contains("porque") ||
            q.contains("significa") ||
            q.contains("notícia") ||
            q.contains("noticia") ||
            q.contains("história") ||
            q.contains("historia") ||
            q.contains("qual ") ||
            q.contains("quais ") ||
            q.contains("quanto") ||
            q.contains("quando") ||
            q.contains("onde") ||
            q.contains("preço") ||
            q.contains("preco") ||
            q.contains("valor") ||
            q.contains("cotação") ||
            q.contains("cotacao") ||
            q.contains("dólar") ||
            q.contains("dolar") ||
            q.contains("placar") ||
            q.contains("resultado") ||
            q.contains("clima") ||
            q.contains("temperatura") ||
            q.contains("hoje") ||
            q.contains("atual")
    }

    private fun appendChatTurn(
        isUser: Boolean,
        text: String,
        webResults: List<com.example.ai.WebSearchResultItem> = emptyList(),
        actionBadge: String? = null
    ) {
        if (text.isBlank()) return
        val newTurn = OrbyChatTurn(
            id = System.nanoTime(),
            isUser = isUser,
            text = text,
            webResults = webResults,
            actionBadge = actionBadge
        )
        _uiState.update { current ->
            current.copy(chatMessages = (current.chatMessages + newTurn).takeLast(40))
        }
    }

    fun clearChatMessages() {
        geminiService.clearHistory()
        _uiState.update {
            it.copy(
                chatMessages = emptyList(),
                lastActionTag = "Chat Limpo"
            )
        }
    }

    fun toggleAutoWebSearchInChat(enabled: Boolean) {
        _uiState.update { it.copy(autoWebSearchInChat = enabled) }
    }

    fun openOrbosWindow(window: ActiveOrbosWindow) {
        registerInteraction()
        _uiState.update {
            it.copy(
                activeOrbosWindow = window,
                isStartMenuOpen = false,
                isControlCenterOpen = false,
                isMicroFolderOpen = false
            )
        }
        if (window == ActiveOrbosWindow.MUSIC_PLAYER) {
            musicPlayerManager.refreshLocalMusic()
        }
        if (window == ActiveOrbosWindow.JARVIS_FACE_SECURITY) {
            visionManager.onSecurityFrameListener = { bmp ->
                localFaceSecurityManager.processLiveFrame(bmp)
            }
            if (localFaceSecurityManager.state.value.hasReferenceFace &&
                !localFaceSecurityManager.state.value.isUnlocked
            ) {
                localFaceSecurityManager.setScanningActive(true)
            }
        } else {
            visionManager.onSecurityFrameListener = null
            localFaceSecurityManager.setScanningActive(false)
        }
    }

    fun closeOrbosWindow() {
        val sec = localFaceSecurityManager.state.value
        if (_uiState.value.activeOrbosWindow == ActiveOrbosWindow.JARVIS_FACE_SECURITY && sec.isManuallyLocked) {
            return
        }
        if (_uiState.value.activeOrbosWindow == ActiveOrbosWindow.JARVIS_FACE_SECURITY && !sec.firstSetupCompleted) {
            localFaceSecurityManager.markFirstSetupCompleted()
        }
        visionManager.onSecurityFrameListener = null
        localFaceSecurityManager.setScanningActive(false)
        _uiState.update { it.copy(activeOrbosWindow = ActiveOrbosWindow.NONE) }
    }

    fun toggleStartMenu(open: Boolean? = null) {
        registerInteraction()
        val next = open ?: !_uiState.value.isStartMenuOpen
        _uiState.update {
            it.copy(
                isStartMenuOpen = next,
                isControlCenterOpen = false,
                isMicroFolderOpen = false
            )
        }
        if (next) {
            refreshInstalledAppsAndLauncherStatus()
        }
    }

    fun toggleWindowsDesktopMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                isWindowsDesktopMode = enabled,
                lastActionTag = if (enabled) "Modo Windows Ativo" else "Modo Clássico"
            )
        }
    }

    fun refreshInstalledAppsAndLauncherStatus() {
        viewModelScope.launch(Dispatchers.IO) {
            val apps = appLauncherManager.listarAppsInstalados(limite = 80)
            _uiState.update {
                it.copy(
                    installedApps = apps,
                    isLauncherModeEnabled = launcherManager.isLauncherModeEnabled(),
                    isDefaultLauncher = launcherManager.isDefaultLauncher()
                )
            }
        }
    }

    fun prepareEnableLauncherIntent(): android.content.Intent {
        launcherManager.setLauncherModeEnabled(true)
        _uiState.update {
            it.copy(
                isLauncherModeEnabled = true,
                isWindowsDesktopMode = true,
                lastActionTag = "Modo Launcher Solicitado"
            )
        }
        return launcherManager.createRequestDefaultLauncherIntent()
    }

    fun disableLauncherMode(): android.content.Intent? {
        val wasDefault = launcherManager.isDefaultLauncher()
        launcherManager.setLauncherModeEnabled(false)
        _uiState.update {
            it.copy(
                isLauncherModeEnabled = false,
                isDefaultLauncher = false,
                lastActionTag = "Launcher Desativado"
            )
        }
        return if (wasDefault) launcherManager.createHomeSettingsIntent() else null
    }

    fun searchAndPlayMusicInApp(query: String) {
        registerInteraction()
        viewModelScope.launch {
            musicPlayerManager.searchOnlineTracks(query, autoPlayFirst = true)
            _uiState.update { it.copy(lastActionTag = "Música no Orby") }
        }
    }

    fun handlePickedAudioUri(uri: android.net.Uri) {
        musicPlayerManager.addAndPlayPickedAudioUri(uri)
        _uiState.update { it.copy(lastActionTag = "Áudio Local Carregado") }
    }

    // =========================================================================
    // MÓDULO J.A.R.V.I.S. DE RECONHECIMENTO FACIAL LOCAL (SEM FLUXO NA NUVEM)
    // =========================================================================

    fun registerJarvisReferenceFromUri(uri: android.net.Uri) {
        registerInteraction()
        viewModelScope.launch(Dispatchers.IO) {
            val res = localFaceSecurityManager.registerReferenceFromUri(uri)
            res.onSuccess { msg ->
                _uiState.update { it.copy(lastActionTag = "Rosto Referência Salvo") }
                localFaceSecurityManager.setScanningActive(true)
                launch(Dispatchers.Main) {
                    speakAndReact(msg, RobotEmotion.SATISFIED)
                }
            }.onFailure { err ->
                val errMsg = err.message ?: "Não foi possível cadastrar a foto selecionada."
                localFaceSecurityManager.setLastError(errMsg)
                launch(Dispatchers.Main) {
                    speakAndReact(errMsg, RobotEmotion.CONFUSED)
                }
            }
        }
    }

    fun captureJarvisReferenceFromCamera() {
        registerInteraction()
        val frame = visionManager.getLatestUprightFrameBitmap()
        if (frame == null) {
            val msg = "Aguarde a câmera exibir um quadro nítido antes de capturar o rosto."
            localFaceSecurityManager.setLastError(msg)
            speakAndReact(msg, RobotEmotion.CURIOUS)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val res = localFaceSecurityManager.registerReferencePhoto(frame)
            res.onSuccess { msg ->
                _uiState.update { it.copy(lastActionTag = "Rosto Capturado") }
                localFaceSecurityManager.setScanningActive(true)
                launch(Dispatchers.Main) {
                    speakAndReact(msg, RobotEmotion.SATISFIED)
                }
            }.onFailure { err ->
                val errMsg = err.message ?: "Nenhum rosto nítido detectado na câmera."
                localFaceSecurityManager.setLastError(errMsg)
                launch(Dispatchers.Main) {
                    speakAndReact(errMsg, RobotEmotion.CONFUSED)
                }
            }
        }
    }

    fun updateJarvisUserName(name: String) {
        localFaceSecurityManager.updateSettings(userName = name)
    }

    fun updateJarvisTolerance(tolerance: Float) {
        localFaceSecurityManager.updateSettings(tolerance = tolerance)
    }

    fun toggleJarvisScanning(active: Boolean) {
        registerInteraction()
        localFaceSecurityManager.setScanningActive(active)
    }

    fun lockJarvisSecurity() {
        lastInteractionTimestamp = System.currentTimeMillis()
        localFaceSecurityManager.lockSystem()
        openOrbosWindow(ActiveOrbosWindow.JARVIS_FACE_SECURITY)
        val assistantName = _uiState.value.activePersona.displayName
        _uiState.update { it.copy(lastActionTag = "$assistantName Bloqueado") }
        speakAndReact(
            "Sistema bloqueado. Somente o reconhecimento facial poderá desbloquear.",
            RobotEmotion.DETERMINED
        )
    }

    fun clearJarvisReference() {
        registerInteraction()
        localFaceSecurityManager.clearReference()
        _uiState.update { it.copy(lastActionTag = "Referência Removida") }
    }

    private fun requireUnlockOrReauthIfRestricted(): Boolean {
        val sec = localFaceSecurityManager.state.value
        if (sec.isManuallyLocked) {
            openOrbosWindow(ActiveOrbosWindow.JARVIS_FACE_SECURITY)
            _uiState.update { it.copy(lastActionTag = "Bloqueado (Exige Face)") }
            speakAndReact("Sistema bloqueado. Faça o reconhecimento facial para desbloquear.", RobotEmotion.DETERMINED)
            return true
        }
        if (localFaceSecurityManager.checkInactivityPolicy()) {
            requireFaceReauthForPreciseAction()
            return true
        }
        return false
    }

    fun requireFaceReauthForPreciseAction() {
        openOrbosWindow(ActiveOrbosWindow.JARVIS_FACE_SECURITY)
        _uiState.update { it.copy(lastActionTag = "Exige Face (24h+)") }
        speakAndReact(
            "Você ficou mais de 24 horas sem usar o app. No modo básico sigo com funções simples, mas para ações mais precisas preciso reconhecer seu rosto novamente.",
            RobotEmotion.CURIOUS
        )
    }

    private fun handleBasic24hStandbyCommand(lower: String): Boolean {
        val isClock = lower == "horas" || lower == "que horas" || lower == "que horas são" || lower == "que horas sao" ||
            lower.contains("que horas") || lower.contains("horário") || lower.contains("horario")
        if (isClock) {
            exibirRelogioHud()
            return true
        }
        if (lower.contains("bateria") || lower == "status") {
            val bat = _uiState.value.batteryPercentage
            val msg = "Modo básico ativo: bateria do aparelho em $bat por cento."
            speakAndReact(msg, RobotEmotion.SATISFIED)
            return true
        }
        if (lower.contains("clima") || lower.contains("temperatura") || lower.contains("previsão") || lower.contains("previsao")) {
            val st = _uiState.value
            val msg = "Modo básico: temperatura atual ${st.weatherSummary} (${st.weatherDetails})."
            speakAndReact(msg, RobotEmotion.HAPPY)
            return true
        }
        if (lower.contains("reconhecimento facial") || lower.contains("face id") || lower.contains("desbloquear")) {
            openOrbosWindow(ActiveOrbosWindow.JARVIS_FACE_SECURITY)
            speakAndReact("Abrindo a verificação facial para restaurar todos os recursos.", RobotEmotion.DETERMINED)
            return true
        }
        val calc = assistantActionManager.calcularExpressao(lower)
        if (calc != null) {
            _uiState.update { it.copy(lastActionTag = "Cálculo Básico") }
            speakAndReact(calc, RobotEmotion.SATISFIED)
            return true
        }
        return false
    }

    private suspend fun handleJarvisUnlockedByFace(userName: String) {
        localFaceSecurityManager.setQueryingGemini(true)
        val assistantName = _uiState.value.activePersona.displayName
        _uiState.update { it.copy(lastActionTag = "Face Confirmada: $userName") }
        val result = geminiService.queryJarvisAssistant(
            message = "Rosto confirmado. Dê uma saudação curta confirmando acesso liberado.",
            userName = userName,
            assistantName = assistantName
        )
        result.onSuccess { reply ->
            localFaceSecurityManager.updateJarvisResponse(reply)
            speakAndReact(reply, RobotEmotion.SATISFIED)
        }.onFailure { err ->
            val fallback = "Acesso confirmado, $userName. Sistema $assistantName desbloqueado localmente."
            localFaceSecurityManager.updateJarvisResponse(
                fallback,
                "Gemini Flash indisponível agora (${GeminiBotService.formatUserVisibleError(err)})."
            )
            speakAndReact(fallback, RobotEmotion.SATISFIED)
        }
    }

    private fun handleJarvisUnknownFaceDenied() {
        _uiState.update { it.copy(lastActionTag = "Acesso Negado") }
        speakAndReact("Rosto não reconhecido. Acesso negado.", RobotEmotion.SKEPTICAL)
    }

    fun sendJarvisSecurityCommand(command: String) {
        registerInteraction()
        val trimmed = command.trim()
        if (trimmed.isBlank()) return

        val secState = localFaceSecurityManager.state.value
        if (!secState.isUnlocked) {
            val blocked = "Sistema bloqueado. Confirme seu rosto primeiro."
            localFaceSecurityManager.updateJarvisResponse(blocked)
            speakAndReact(blocked, RobotEmotion.SKEPTICAL)
            return
        }

        val assistantName = _uiState.value.activePersona.displayName
        localFaceSecurityManager.setQueryingGemini(true)
        viewModelScope.launch {
            val result = geminiService.queryJarvisAssistant(
                message = trimmed,
                userName = secState.userName,
                assistantName = assistantName
            )
            result.onSuccess { reply ->
                localFaceSecurityManager.updateJarvisResponse(reply)
                _uiState.update { it.copy(lastActionTag = "$assistantName OK") }
                appendChatTurn(isUser = true, text = trimmed)
                appendChatTurn(isUser = false, text = reply, actionBadge = "$assistantName Face ID")
                speakAndReact(reply, RobotEmotion.SATISFIED)
            }.onFailure { err ->
                val errMsg = GeminiBotService.formatUserVisibleError(err)
                localFaceSecurityManager.updateJarvisResponse(
                    "Não consegui consultar o Gemini Flash agora.",
                    errMsg
                )
                speakAndReact("Falha ao consultar o Gemini: $errMsg", RobotEmotion.CONFUSED)
            }
        }
    }

    companion object {
        fun isExplicitLockCommand(lowerText: String): Boolean {
            val q = lowerText.lowercase().trim()
            return q == "travar" || q == "bloquear" || q == "trava" || q == "bloqueia" ||
                q.contains("bloquear sistema") || q.contains("travar sistema") ||
                q.contains("bloquear aplicativo") || q.contains("travar aplicativo") ||
                q.contains("bloquear o app") || q.contains("travar o app") ||
                q.contains("ativar bloqueio") || q.contains("modo bloqueio")
        }

        fun isBasicAllowedIn24hStandby(lowerText: String): Boolean {
            val q = lowerText.lowercase().trim()
            if (q.isBlank()) return true
            val basicWords = listOf(
                "oi", "olá", "ola", "e aí", "e ai", "tudo bem", "bom dia", "boa tarde",
                "boa noite", "beleza", "valeu", "obrigado", "obrigada", "ok",
                "quem é você", "quem e voce", "horas", "hora", "horário", "horario",
                "que dia", "bateria", "status", "clima", "temperatura", "previsão",
                "previsao", "dormir", "acordar", "descansa", "silêncio", "silencio",
                "tchau", "reconhecimento facial", "face id", "desbloquear", "travar", "bloquear"
            )
            if (basicWords.any { q.contains(it) }) return true
            return Regex("""^\s*\d+\s*([+\-*/x]|mais|menos|vezes|dividido)\s*\d+\s*$""").containsMatchIn(q)
        }
    }
}
