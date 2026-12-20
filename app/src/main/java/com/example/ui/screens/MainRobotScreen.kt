package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.AssistantPersona
import com.example.model.RobotEmotion
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.TravelExplore
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.ui.components.ActiveOrbosWindow
import com.example.ui.components.AnimatedAssistantStage
import com.example.ui.components.AuroraWallpaper
import com.example.ui.components.ChargingEnergyOverlay
import com.example.ui.components.JarvisFaceSecurityWindow
import com.example.ui.components.LiquidGlassControlCenter
import com.example.ui.components.MicroPastaOverlay
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleOut
import com.example.ui.components.OrbosAiOrb
import com.example.ui.components.VorqenBootOverlay
import com.example.ui.components.OrbosSetupWizardModal
import com.example.ui.components.OrbosStartMenuModal
import com.example.ui.components.OrbosStatusHeader
import com.example.ui.components.OrbosWindowsTaskbar
import com.example.ui.components.OrbyChatSearchWindow
import com.example.ui.components.OrbyMusicPlayerWindow
import com.example.ui.components.liquidGlassSurface
import com.example.ui.face.RobotFaceCanvas
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.OrbosEmerald
import com.example.ui.theme.OrbosSky
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.viewmodel.RobotViewModel

@Composable
fun MainRobotScreen(viewModel: RobotViewModel) {
    val state by viewModel.uiState.collectAsState()
    val lookOffset by viewModel.lookOffset.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val storagePermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.READ_MEDIA_VIDEO
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    val locationPermissions = remember {
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    }

    val initialPermissions = remember {
        val base = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            base.add(Manifest.permission.READ_MEDIA_IMAGES)
            base.add(Manifest.permission.READ_MEDIA_AUDIO)
            base.add(Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            base.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        base.toTypedArray()
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val anyGranted = results.values.any { it }
        viewModel.onStoragePermissionResult(anyGranted)
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val anyGranted = results.values.any { it }
        viewModel.onLocationPermissionResult(anyGranted)
    }

    // Gatilho automático caso a busca de documentos solicite permissão em tempo de execução
    LaunchedEffect(state.needsStoragePermissionRequest) {
        if (state.needsStoragePermissionRequest) {
            storagePermissionLauncher.launch(storagePermissions)
        }
    }

    // Gatilho automático caso o clima/localização solicite permissão em tempo de execução
    LaunchedEffect(state.needsLocationPermissionRequest) {
        if (state.needsLocationPermissionRequest) {
            locationPermissionLauncher.launch(locationPermissions)
        }
    }

    // Request Camera, Audio, Location and Storage permissions seamlessly on launch
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val audioGranted = permissions[Manifest.permission.RECORD_AUDIO] == true
        val cameraGranted = permissions[Manifest.permission.CAMERA] == true
        val locationGranted = locationPermissions.any { permissions[it] == true }
        val storageGranted = storagePermissions.any { permissions[it] == true }

        if (audioGranted) {
            viewModel.startListening()
        }
        if (cameraGranted) {
            viewModel.startCameraTracking(lifecycleOwner)
        }
        if (locationGranted) {
            viewModel.onLocationPermissionResult(true)
        }
        if (storageGranted) {
            viewModel.onStoragePermissionResult(true)
        }
    }

    LaunchedEffect(Unit) {
        val hasAudio = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val hasCamera = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val hasLocation = locationPermissions.any {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        val hasStorage = storagePermissions.any {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }

        if (hasAudio) {
            viewModel.startListening()
        }
        if (hasCamera) {
            viewModel.startCameraTracking(lifecycleOwner)
        }
        if (hasLocation) {
            viewModel.onLocationPermissionResult(true)
        }

        if (!hasAudio || !hasCamera || !hasLocation || !hasStorage) {
            permissionLauncher.launch(initialPermissions)
        }
    }

    val launcherRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshInstalledAppsAndLauncherStatus()
    }

    val pickAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.handlePickedAudioUri(it) }
    }

    val pickJarvisFacePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.registerJarvisReferenceFromUri(it) }
    }

    DisposableEffect(viewModel) {
        viewModel.requestLauncherRoleFromUi = {
            launcherRoleLauncher.launch(viewModel.prepareEnableLauncherIntent())
        }
        onDispose {
            viewModel.requestLauncherRoleFromUi = null
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshInstalledAppsAndLauncherStatus()
                viewModel.checkInactivityOnResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopListening()
            viewModel.stopCameraTracking()
        }
    }

    // Controle real de orientação da Activity quando solicitado via ORBOS / Voz
    LaunchedEffect(state.isLandscapeOverride) {
        val activity = context as? Activity ?: return@LaunchedEffect
        activity.requestedOrientation = when (state.isLandscapeOverride) {
            true -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            false -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            null -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    var typedCommand by remember { mutableStateOf("") }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack)
    ) {
        val isLandscape = maxWidth > maxHeight
        val hasActiveHud = state.hudMode != com.example.ui.hud.HudMode.NONE

        // Wallpaper Dinâmico ORBOS Aurora ou OLED Puro
        if (state.isAuroraWallpaperEnabled) {
            AuroraWallpaper(accentColor = state.selectedColor)
        }

        // Fechar janelas internas, Menu Iniciar, HUD ou proteger tela inicial quando atuar como Launcher
        BackHandler(enabled = state.activeOrbosWindow != ActiveOrbosWindow.NONE) {
            if (state.activeOrbosWindow == ActiveOrbosWindow.JARVIS_FACE_SECURITY &&
                state.jarvisSecurityState.isManuallyLocked
            ) {
                // Bloqueado manualmente: só desbloqueia via reconhecimento facial
            } else {
                viewModel.closeOrbosWindow()
            }
        }
        BackHandler(enabled = state.isStartMenuOpen) {
            viewModel.toggleStartMenu(false)
        }
        BackHandler(enabled = hasActiveHud) {
            viewModel.fecharHud()
        }
        BackHandler(
            enabled = state.isLauncherModeEnabled &&
                !hasActiveHud &&
                !state.isSidePanelOpen &&
                !state.isControlCenterOpen &&
                !state.isMicroFolderOpen &&
                state.activeOrbosWindow == ActiveOrbosWindow.NONE &&
                !state.isStartMenuOpen
        ) {
            /* Em modo Launcher, o botão Voltar mantém a tela inicial do Orby ativa */
        }

        if (hasActiveHud) {
            // Layout com Visor HUD Sci-Fi fixado no Canto Esquerdo e o robô deslizando para a direita
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("robot_main_surface_container")
            ) {
                AnimatedVisibility(
                    visible = hasActiveHud,
                    enter = slideInHorizontally(
                        initialOffsetX = { -it },
                        animationSpec = tween(380, easing = LinearEasing)
                    ) + fadeIn(animationSpec = tween(250)),
                    exit = slideOutHorizontally(
                        targetOffsetX = { -it },
                        animationSpec = tween(300, easing = LinearEasing)
                    ) + fadeOut(animationSpec = tween(200)),
                    modifier = Modifier
                        .weight(if (isLandscape) 0.60f else 0.62f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    com.example.ui.hud.CyberHudPanel(
                        mode = state.hudMode,
                        searchData = state.searchSummaryData,
                        batteryPercentage = state.batteryPercentage,
                        isWifiActive = state.isWifiConnected,
                        neonColor = state.selectedColor,
                        onClose = { viewModel.fecharHud() }
                    )
                }

                val hudLookOffset = androidx.compose.ui.geometry.Offset(-22f, 0f)
                Box(
                    modifier = Modifier
                        .weight(if (isLandscape) 0.40f else 0.38f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedAssistantStage(
                        activePersona = state.activePersona,
                        emotion = state.currentEmotion,
                        accentColor = state.selectedColor,
                        isListening = state.isListening,
                        isSpeaking = state.isSpeaking,
                        isThinking = state.isThinking,
                        speechAudioAmplitude = state.speechAudioAmplitude,
                        lookOffset = lookOffset + hudLookOffset,
                        orbSize = 156.dp,
                        onTapHead = { viewModel.tapHead() },
                        onTapEye = { viewModel.tapEye() },
                        onTapCheek = { viewModel.petCheek() },
                        onTapMouth = { viewModel.tapMouth() },
                        onLongPressOrby = { viewModel.fecharHud() },
                        onTapAssistantCore = { viewModel.fecharHud() }
                    )
                }
            }
        } else {
            // TELA PRINCIPAL ORBOS • ORBY 2.0 (Adapta entre Vertical e Horizontal estilo Nexus/ORBOS)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("robot_main_surface_container")
            ) {
                // Barra Superior ORBOS (Relógio, Identidade Ativa ORBY/NEXUS/AURORA, Clima + Alça Liquid Glass)
                val personaBadgeColor = when (state.activePersona) {
                    AssistantPersona.ORBY -> state.selectedColor
                    AssistantPersona.NEXUS -> Color(0xFF00E5FF)
                    AssistantPersona.AURORA -> com.example.ui.theme.OrbosMagenta
                }
                OrbosStatusHeader(
                    batteryPercentage = state.batteryPercentage,
                    isCharging = state.isCharging,
                    isWifiConnected = state.isWifiConnected,
                    isAirplaneMode = state.isAirplaneMode,
                    weatherSummary = state.weatherSummary,
                    accentColor = state.selectedColor,
                    assistantName = state.activePersona.badgeLabel,
                    assistantBadgeColor = personaBadgeColor,
                    onAssistantBadgeClick = { viewModel.cycleAssistantPersona() },
                    onOpenControlCenter = { viewModel.toggleControlCenter(true) },
                    onWeatherTap = { viewModel.refreshWeatherAndSpeak(true) }
                )

                if (state.jarvisSecurityState.isInactivityRestricted && !state.jarvisSecurityState.isManuallyLocked) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(NeonAmber.copy(alpha = 0.14f))
                            .border(1.dp, NeonAmber.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .clickable { viewModel.openOrbosWindow(ActiveOrbosWindow.JARVIS_FACE_SECURITY) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("inactivity_basic_mode_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Modo Básico (24h+ sem uso) • Toque para confirmar rosto",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = NeonAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Default.Face,
                            contentDescription = "Confirmar rosto",
                            tint = NeonAmber,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (isLandscape) {
                    // MODO HORIZONTAL (Paisagem): Coluna Esquerda = Rosto/Orbe | Coluna Direita = Resposta, Sugestões & Comando
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.45f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                OrbyCenterStage(
                                    state = state,
                                    lookOffset = lookOffset,
                                    orbSize = 148.dp,
                                    viewModel = viewModel
                                )
                            }
                            OrbyVoiceStatusBar(state = state, viewModel = viewModel)
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.55f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Spacer(modifier = Modifier.height(4.dp))
                            OrbosResponseGlassCard(
                                message = state.lastAssistantMessage,
                                actionTag = state.lastActionTag,
                                accentColor = state.selectedColor,
                                isThinking = state.isThinking
                            )
                            OrbosQuickSuggestions(
                                accentColor = state.selectedColor,
                                onSelect = { cmd ->
                                    when (cmd) {
                                        "Música" -> viewModel.openOrbosWindow(ActiveOrbosWindow.MUSIC_PLAYER)
                                        "Chat & Busca" -> viewModel.openOrbosWindow(ActiveOrbosWindow.CHAT_SEARCH)
                                        "Face ID" -> viewModel.openOrbosWindow(ActiveOrbosWindow.JARVIS_FACE_SECURITY)
                                        "Diagnóstico" -> viewModel.executarDiagnosticoSistema()
                                        "Briefing" -> viewModel.executarBriefingDiario()
                                        "Modo Foco" -> viewModel.ativarModoFoco()
                                        "Menu Iniciar" -> viewModel.toggleStartMenu(true)
                                        "Gemini Live" -> viewModel.executarGeminiLiveVisao("O que você está vendo agora pela câmera?")
                                        "Girar Tela" -> viewModel.toggleLandscapeMode()
                                        "Micro Pasta" -> viewModel.toggleMicroFolder(true)
                                        else -> viewModel.processTypedCommand(cmd)
                                    }
                                }
                            )
                            OrbosBottomCommandBar(
                                typedCommand = typedCommand,
                                assistantName = state.activePersona.displayName,
                                isListening = state.isListening,
                                isMuted = state.isMuted,
                                onValueChange = { typedCommand = it },
                                onSend = {
                                    viewModel.processTypedCommand(typedCommand)
                                    typedCommand = ""
                                },
                                onMicTap = { viewModel.callOrbyManually() },
                                onOpenMicroFolder = { viewModel.toggleMicroFolder(true) },
                                accentColor = state.selectedColor
                            )
                            if (state.isWindowsDesktopMode) {
                                OrbosWindowsTaskbar(
                                    activeWindow = state.activeOrbosWindow,
                                    isStartMenuOpen = state.isStartMenuOpen,
                                    isMusicPlaying = state.musicState.isPlaying,
                                    currentTrackTitle = state.musicState.currentTrack?.title,
                                    isLauncherModeEnabled = state.isLauncherModeEnabled,
                                    accentColor = state.selectedColor,
                                    onToggleStartMenu = { viewModel.toggleStartMenu() },
                                    onOpenChatSearch = { viewModel.openOrbosWindow(ActiveOrbosWindow.CHAT_SEARCH) },
                                    onOpenMusicPlayer = { viewModel.openOrbosWindow(ActiveOrbosWindow.MUSIC_PLAYER) },
                                    onOpenJarvisSecurity = { viewModel.openOrbosWindow(ActiveOrbosWindow.JARVIS_FACE_SECURITY) },
                                    onOpenFiles = { viewModel.buscarDocumentoNoCelular("pdf") },
                                    onOpenMicroFolder = { viewModel.toggleMicroFolder(true) }
                                )
                            }
                        }
                    }
                } else {
                    // MODO VERTICAL (Retrato): Rosto/Orbe no Centro + Dock Liquid Glass embaixo
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Palco Central do Rosto Orby (RoboEyes 56 Expressões) ou Orbe ORBOS
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            OrbyCenterStage(
                                state = state,
                                lookOffset = lookOffset,
                                orbSize = 182.dp,
                                viewModel = viewModel
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OrbyVoiceStatusBar(state = state, viewModel = viewModel)

                            OrbosResponseGlassCard(
                                message = state.lastAssistantMessage,
                                actionTag = state.lastActionTag,
                                accentColor = state.selectedColor,
                                isThinking = state.isThinking
                            )

                            OrbosQuickSuggestions(
                                accentColor = state.selectedColor,
                                onSelect = { cmd ->
                                    when (cmd) {
                                        "Música" -> viewModel.openOrbosWindow(ActiveOrbosWindow.MUSIC_PLAYER)
                                        "Chat & Busca" -> viewModel.openOrbosWindow(ActiveOrbosWindow.CHAT_SEARCH)
                                        "Face ID" -> viewModel.openOrbosWindow(ActiveOrbosWindow.JARVIS_FACE_SECURITY)
                                        "Diagnóstico" -> viewModel.executarDiagnosticoSistema()
                                        "Briefing" -> viewModel.executarBriefingDiario()
                                        "Modo Foco" -> viewModel.ativarModoFoco()
                                        "Menu Iniciar" -> viewModel.toggleStartMenu(true)
                                        "Gemini Live" -> viewModel.executarGeminiLiveVisao("O que você está vendo agora pela câmera?")
                                        "Girar Tela" -> viewModel.toggleLandscapeMode()
                                        "Micro Pasta" -> viewModel.toggleMicroFolder(true)
                                        else -> viewModel.processTypedCommand(cmd)
                                    }
                                }
                            )

                            OrbosBottomCommandBar(
                                typedCommand = typedCommand,
                                assistantName = state.activePersona.displayName,
                                isListening = state.isListening,
                                isMuted = state.isMuted,
                                onValueChange = { typedCommand = it },
                                onSend = {
                                    viewModel.processTypedCommand(typedCommand)
                                    typedCommand = ""
                                },
                                onMicTap = { viewModel.callOrbyManually() },
                                onOpenMicroFolder = { viewModel.toggleMicroFolder(true) },
                                accentColor = state.selectedColor
                            )

                            if (state.isWindowsDesktopMode) {
                                OrbosWindowsTaskbar(
                                    activeWindow = state.activeOrbosWindow,
                                    isStartMenuOpen = state.isStartMenuOpen,
                                    isMusicPlaying = state.musicState.isPlaying,
                                    currentTrackTitle = state.musicState.currentTrack?.title,
                                    isLauncherModeEnabled = state.isLauncherModeEnabled,
                                    accentColor = state.selectedColor,
                                    onToggleStartMenu = { viewModel.toggleStartMenu() },
                                    onOpenChatSearch = { viewModel.openOrbosWindow(ActiveOrbosWindow.CHAT_SEARCH) },
                                    onOpenMusicPlayer = { viewModel.openOrbosWindow(ActiveOrbosWindow.MUSIC_PLAYER) },
                                    onOpenJarvisSecurity = { viewModel.openOrbosWindow(ActiveOrbosWindow.JARVIS_FACE_SECURITY) },
                                    onOpenFiles = { viewModel.buscarDocumentoNoCelular("pdf") },
                                    onOpenMicroFolder = { viewModel.toggleMicroFolder(true) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Botão discreto da Cartela 56 / Módulos + Bolinha flutuante de Busca Aprofundada no canto direito
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 46.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (state.isBuscaAprofundadaAtiva) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(CyberDarkSurface.copy(alpha = 0.92f))
                        .border(1.5.dp, state.selectedColor.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = state.frameBolinhaBusca,
                            color = state.selectedColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                        Text(
                            text = "Buscando...",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (state.activePersona == AssistantPersona.ORBY) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .liquidGlassSurface(cornerRadius = 14.dp)
                        .clickable { viewModel.toggleSidePanel(true) }
                        .testTag("corner_settings_square"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Configurações e Cartela 56",
                        tint = state.selectedColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Camada Real de Brilho da Tela (controlada por voz ou pelo slider do Control Center)
        if (state.screenBrightness < 0.99f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = ((1f - state.screenBrightness) * 0.78f).coerceIn(0f, 0.72f)))
            )
        }

        // POPUP MODAL: Documentos encontrados no celular (Armazenamento Interno)
        if (state.documentosEncontrados.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable { viewModel.limparDocumentosEncontrados() },
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .padding(16.dp)
                        .clickable(enabled = false) {},
                    colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                    shape = RoundedCornerShape(20.dp),
                    border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(state.selectedColor))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Storage, contentDescription = null, tint = state.selectedColor)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Arquivos Encontrados no Celular", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                            }
                            IconButton(onClick = { viewModel.limparDocumentosEncontrados() }) {
                                Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.LightGray)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                            items(state.documentosEncontrados) { doc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 5.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.Black.copy(alpha = 0.45f))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(doc.nome, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(doc.tamanhoFormatado, color = state.selectedColor, fontSize = 11.sp)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = { viewModel.abrirDocumento(doc.caminho) },
                                        colors = ButtonDefaults.buttonColors(containerColor = state.selectedColor, contentColor = CyberBlack),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Abrir", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // GAVETA LATERAL (Cartela 56, Módulos Offline, Ajustes)
        if (state.isSidePanelOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable { viewModel.toggleSidePanel(false) }
            )
            BackHandler {
                viewModel.toggleSidePanel(false)
            }
        }

        AnimatedVisibility(
            visible = state.isSidePanelOpen,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            LateralSettingsDrawer(
                viewModel = viewModel,
                onRequestLauncherRole = {
                    launcherRoleLauncher.launch(viewModel.prepareEnableLauncherIntent())
                },
                onDisableLauncher = {
                    val intent = viewModel.disableLauncherMode()
                    if (intent != null) {
                        launcherRoleLauncher.launch(intent)
                    }
                },
                onClose = { viewModel.toggleSidePanel(false) }
            )
        }

        // PAINEL DE CONTROLE LIQUID GLASS (Pull-down ORBOS)
        if (state.isControlCenterOpen) {
            BackHandler { viewModel.toggleControlCenter(false) }
            LiquidGlassControlCenter(
                isWifiConnected = state.isWifiConnected,
                isAirplaneMode = state.isAirplaneMode,
                isCameraTrackingActive = state.isCameraTrackingActive,
                isMuted = state.isMuted,
                isAiModeEnabled = state.isAiModeEnabled,
                isAuroraWallpaperEnabled = state.isAuroraWallpaperEnabled,
                isOrbModeEnabled = state.isOrbModeEnabled,
                screenBrightness = state.screenBrightness,
                mediaVolume = state.mediaVolume,
                accentColor = state.selectedColor,
                onToggleAirplane = { viewModel.toggleAirplaneMode() },
                onToggleCamera = { viewModel.toggleCameraTracking(!state.isCameraTrackingActive) },
                onToggleMute = { viewModel.toggleMute() },
                onToggleAi = { viewModel.toggleAiMode(!state.isAiModeEnabled) },
                onToggleOrientation = { viewModel.toggleLandscapeMode() },
                onToggleAurora = { viewModel.toggleAuroraWallpaper(!state.isAuroraWallpaperEnabled) },
                onToggleOrbMode = { viewModel.toggleOrbMode(!state.isOrbModeEnabled) },
                onBrightnessChange = { viewModel.setScreenBrightness(it) },
                onVolumeChange = { viewModel.setMediaVolume(it) },
                onTriggerCharging = {
                    viewModel.toggleControlCenter(false)
                    viewModel.toggleChargingOverlay(true)
                },
                onRestartBoot = {
                    viewModel.toggleControlCenter(false)
                    viewModel.reiniciarBoot()
                },
                onOpenWizard = {
                    viewModel.toggleControlCenter(false)
                    viewModel.toggleSetupWizard(true)
                },
                onOpenOrbyDrawer = {
                    viewModel.toggleControlCenter(false)
                    viewModel.toggleSidePanel(true)
                },
                onClearMemory = {
                    viewModel.toggleControlCenter(false)
                    viewModel.limparMemoriaCompleta()
                },
                onDismiss = { viewModel.toggleControlCenter(false) }
            )
        }

        // MICRO PASTA LIQUID GLASS (Atalhos & Apps Instalados)
        if (state.isMicroFolderOpen) {
            BackHandler { viewModel.toggleMicroFolder(false) }
            MicroPastaOverlay(
                installedApps = state.installedApps,
                accentColor = state.selectedColor,
                onLaunchShortcut = { viewModel.abrirAtalhoSistema(it) },
                onLaunchInstalledApp = { viewModel.abrirAppDaMicroPasta(it) },
                onDismiss = { viewModel.toggleMicroFolder(false) }
            )
        }

        // PLAYER DE MÚSICA INTERNO DO ORBY (Online gratuito + Músicas do Celular)
        if (state.activeOrbosWindow == ActiveOrbosWindow.MUSIC_PLAYER) {
            OrbyMusicPlayerWindow(
                musicState = state.musicState,
                accentColor = state.selectedColor,
                onSearchTracks = { viewModel.searchAndPlayMusicInApp(it) },
                onSelectTabLocal = { viewModel.musicPlayerManager.setTabLocal(it) },
                onPickAudioFile = { pickAudioLauncher.launch(arrayOf("audio/*")) },
                onPlayTrack = { viewModel.musicPlayerManager.playTrack(it) },
                onTogglePlayPause = { viewModel.musicPlayerManager.togglePlayPause() },
                onNext = { viewModel.musicPlayerManager.nextTrack() },
                onPrevious = { viewModel.musicPlayerManager.previousTrack() },
                onSeekTo = { viewModel.musicPlayerManager.seekTo(it) },
                onMinimize = { viewModel.closeOrbosWindow() },
                onClose = {
                    viewModel.musicPlayerManager.pausePlayback()
                    viewModel.closeOrbosWindow()
                }
            )
        }

        // JANELA DE CONVERSA + BUSCA WEB INTEGRADA DENTRO DO ORBY
        if (state.activeOrbosWindow == ActiveOrbosWindow.CHAT_SEARCH) {
            OrbyChatSearchWindow(
                chatMessages = state.chatMessages,
                autoWebSearchEnabled = state.autoWebSearchInChat,
                isThinking = state.isThinking,
                accentColor = state.selectedColor,
                onToggleAutoWebSearch = { viewModel.toggleAutoWebSearchInChat(it) },
                onSendQuery = { viewModel.processTypedCommand(it) },
                onMicTap = { viewModel.callOrbyManually() },
                onClearChat = { viewModel.clearChatMessages() },
                onMinimize = { viewModel.closeOrbosWindow() },
                onClose = { viewModel.closeOrbosWindow() }
            )
        }

        // JANELA DE RECONHECIMENTO FACIAL LOCAL (SEM FLUXO NA NUVEM)
        if (state.activeOrbosWindow == ActiveOrbosWindow.JARVIS_FACE_SECURITY) {
            JarvisFaceSecurityWindow(
                securityState = state.jarvisSecurityState,
                assistantName = state.activePersona.displayName,
                accentColor = state.selectedColor,
                onPickReferencePhoto = {
                    pickJarvisFacePhotoLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onCaptureCurrentCameraFace = { viewModel.captureJarvisReferenceFromCamera() },
                onUpdateUserName = { viewModel.updateJarvisUserName(it) },
                onUpdateTolerance = { viewModel.updateJarvisTolerance(it) },
                onToggleScanning = { viewModel.toggleJarvisScanning(it) },
                onLockSystem = { viewModel.lockJarvisSecurity() },
                onSendJarvisCommand = { viewModel.sendJarvisSecurityCommand(it) },
                onClearReference = { viewModel.clearJarvisReference() },
                onMinimize = { viewModel.closeOrbosWindow() },
                onClose = { viewModel.closeOrbosWindow() }
            )
        }

        // MENU INICIAR ESTILO WINDOWS + LAUNCHER OPT-IN DO CELULAR
        if (state.isStartMenuOpen) {
            OrbosStartMenuModal(
                installedApps = state.installedApps,
                isLauncherModeEnabled = state.isLauncherModeEnabled,
                isDefaultLauncher = state.isDefaultLauncher,
                activeAssistantName = state.activePersona.displayName,
                accentColor = state.selectedColor,
                onOpenChatSearch = { viewModel.openOrbosWindow(ActiveOrbosWindow.CHAT_SEARCH) },
                onOpenMusicPlayer = { viewModel.openOrbosWindow(ActiveOrbosWindow.MUSIC_PLAYER) },
                onOpenJarvisSecurity = { viewModel.openOrbosWindow(ActiveOrbosWindow.JARVIS_FACE_SECURITY) },
                onOpenCameraLive = {
                    viewModel.toggleStartMenu(false)
                    viewModel.executarGeminiLiveVisao("O que você está vendo agora pela câmera?")
                },
                onOpenFiles = {
                    viewModel.toggleStartMenu(false)
                    viewModel.buscarDocumentoNoCelular("pdf")
                },
                onOpenControlCenter = { viewModel.toggleControlCenter(true) },
                onOpenSettingsDrawer = { viewModel.toggleSidePanel(true) },
                onRequestLauncherRole = {
                    launcherRoleLauncher.launch(viewModel.prepareEnableLauncherIntent())
                },
                onDisableLauncher = {
                    val intent = viewModel.disableLauncherMode()
                    if (intent != null) {
                        launcherRoleLauncher.launch(intent)
                    }
                },
                onLaunchInstalledApp = { app ->
                    viewModel.toggleStartMenu(false)
                    viewModel.abrirAppDaMicroPasta(app)
                },
                onLaunchShortcut = { shortcut ->
                    viewModel.toggleStartMenu(false)
                    viewModel.abrirAtalhoSistema(shortcut)
                },
                onDismiss = { viewModel.toggleStartMenu(false) }
            )
        }

        // TELA ENERGY RING DE CARREGAMENTO
        if (state.showChargingOverlay) {
            BackHandler { viewModel.toggleChargingOverlay(false) }
            ChargingEnergyOverlay(
                batteryPercentage = state.batteryPercentage,
                isCharging = state.isCharging,
                accentColor = state.selectedColor,
                onDismiss = { viewModel.toggleChargingOverlay(false) }
            )
        }

        // BOAS-VINDAS / SETUP WIZARD
        if (state.isSetupWizardOpen) {
            BackHandler { viewModel.toggleSetupWizard(false) }
            OrbosSetupWizardModal(
                accentColor = state.selectedColor,
                onFinish = { viewModel.toggleSetupWizard(false) }
            )
        }

        // ANIMAÇÃO FLUIDA DE ABERTURA VORQEN
        AnimatedVisibility(
            visible = state.isBooting,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(520, easing = FastOutSlowInEasing)) +
                scaleOut(targetScale = 1.05f, animationSpec = tween(520, easing = FastOutSlowInEasing))
        ) {
            VorqenBootOverlay(
                activePersona = state.activePersona,
                accentColor = state.selectedColor,
                onBootComplete = { viewModel.concluirBoot() },
                onSkip = { viewModel.pularBoot() }
            )
        }
    }
}

@Composable
private fun OrbyCenterStage(
    state: com.example.viewmodel.RobotUiState,
    lookOffset: androidx.compose.ui.geometry.Offset,
    orbSize: androidx.compose.ui.unit.Dp,
    viewModel: RobotViewModel
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            AnimatedAssistantStage(
                activePersona = state.activePersona,
                emotion = state.currentEmotion,
                accentColor = state.selectedColor,
                isListening = state.isListening,
                isSpeaking = state.isSpeaking,
                isThinking = state.isThinking,
                speechAudioAmplitude = state.speechAudioAmplitude,
                lookOffset = lookOffset,
                orbSize = orbSize,
                onTapHead = { viewModel.tapHead() },
                onTapEye = { viewModel.tapEye() },
                onTapCheek = { viewModel.petCheek() },
                onTapMouth = { viewModel.tapMouth() },
                onLongPressOrby = { viewModel.toggleSleep() },
                onTapAssistantCore = { viewModel.callOrbyManually() }
            )
        }

        val statusHint = when {
            state.isMuted -> "Microfone cortado • Toque em Som"
            state.isThinking -> "${state.activePersona.displayName} processando com inteligência..."
            state.isSpeaking -> "Falando (${state.activeVoiceLabel})..."
            state.isFaceDetected -> "Olhos acompanhando você (${state.faceDirection})"
            state.isListening -> "${state.activePersona.displayName} ouvindo continuamente..."
            else -> "Chame por ${state.activePersona.displayName} ou digite abaixo"
        }
        Text(
            text = statusHint,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = OrbosSky.copy(alpha = 0.9f),
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )
    }
}

@Composable
private fun OrbyVoiceStatusBar(
    state: com.example.viewmodel.RobotUiState,
    viewModel: RobotViewModel
) {
    val corMuted = Color(0xFFFF5050)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Botão Som / Mudo
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (state.isMuted) corMuted.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.11f)
                )
                .border(
                    1.dp,
                    if (state.isMuted) corMuted else Color.White.copy(alpha = 0.22f),
                    RoundedCornerShape(14.dp)
                )
                .clickable { viewModel.toggleMute() }
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("mute_toggle_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = if (state.isMuted) "Desativar Mudo" else "Silenciar Orby",
                tint = if (state.isMuted) corMuted else Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (state.isMuted) "Mudo" else "Som",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (state.isMuted) corMuted else Color.White
            )
        }

        // Botão Gemini Live (Câmera em Tempo Real)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(state.selectedColor.copy(alpha = 0.16f))
                .border(1.dp, state.selectedColor.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                .clickable { viewModel.executarGeminiLiveVisao("O que você está vendo agora pela câmera?") }
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("gemini_live_button")
        ) {
            Icon(
                imageVector = Icons.Default.CameraAlt,
                contentDescription = "Gemini Live Visão por Câmera",
                tint = state.selectedColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "Gemini Live",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = state.selectedColor
            )
        }

        // Alternador cíclico dos 3 formatos de assistente: Orby -> Nexus -> Aurora
        val personaBorderColor = when (state.activePersona) {
            AssistantPersona.ORBY -> state.selectedColor
            AssistantPersona.NEXUS -> Color(0xFF00E5FF)
            AssistantPersona.AURORA -> com.example.ui.theme.OrbosMagenta
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(personaBorderColor.copy(alpha = 0.16f))
                .border(1.dp, personaBorderColor.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                .clickable { viewModel.cycleAssistantPersona() }
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("toggle_face_orb_button")
        ) {
            Icon(
                imageVector = Icons.Default.Face,
                contentDescription = "Alternar Assistente (Orby, Nexus, Aurora)",
                tint = personaBorderColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = state.activePersona.displayName,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun OrbosResponseGlassCard(
    message: String,
    actionTag: String?,
    accentColor: Color,
    isThinking: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(cornerRadius = 22.dp)
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.22f))
                .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(15.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isThinking) "Analisando sua solicitação..." else message,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = Color.White.copy(alpha = 0.95f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (!actionTag.isNullOrBlank()) {
                val isErrorTag = actionTag.startsWith("Erro", ignoreCase = true)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (isErrorTag) Color(0xFFEF4444).copy(alpha = 0.16f)
                            else Color.White.copy(alpha = 0.14f)
                        )
                        .border(
                            1.dp,
                            if (isErrorTag) Color(0xFFFCA5A5).copy(alpha = 0.45f)
                            else Color.White.copy(alpha = 0.22f),
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = if (isErrorTag) Icons.Default.WarningAmber else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (isErrorTag) NeonAmber else OrbosEmerald,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = actionTag,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isErrorTag) Color(0xFFFDE68A) else Color(0xFFBAE6FD)
                    )
                }
            }
        }
    }
}

@Composable
private fun OrbosQuickSuggestions(
    accentColor: Color,
    onSelect: (String) -> Unit
) {
    val suggestions = remember {
        listOf(
            "Música",
            "Chat & Busca",
            "Face ID",
            "Diagnóstico",
            "Briefing",
            "Modo Foco",
            "Menu Iniciar",
            "Gemini Live",
            "Abrir WhatsApp",
            "Agenda",
            "Brilho 40%",
            "Girar Tela",
            "Micro Pasta"
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        suggestions.forEach { label ->
            val highlight = label in listOf("Música", "Chat & Busca", "Face ID", "Diagnóstico", "Briefing", "Modo Foco", "Menu Iniciar", "Girar Tela", "Gemini Live")
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(
                        1.dp,
                        if (highlight) accentColor.copy(alpha = 0.45f)
                        else Color.White.copy(alpha = 0.20f),
                        RoundedCornerShape(50)
                    )
                    .clickable { onSelect(label) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (label in listOf("Música", "Chat & Busca", "Face ID", "Diagnóstico", "Briefing", "Modo Foco", "Menu Iniciar")) label else "\"$label\"",
                    fontSize = 11.sp,
                    color = if (highlight) accentColor else Color.White.copy(alpha = 0.90f),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun OrbosBottomCommandBar(
    typedCommand: String,
    assistantName: String,
    isListening: Boolean,
    isMuted: Boolean,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onMicTap: () -> Unit,
    onOpenMicroFolder: () -> Unit,
    accentColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Barra Liquid Glass de Entrada de Comando
        Row(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .liquidGlassSurface(cornerRadius = 24.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isMuted -> Color.Red.copy(alpha = 0.22f)
                            isListening -> OrbosEmerald.copy(alpha = 0.34f)
                            else -> accentColor.copy(alpha = 0.22f)
                        }
                    )
                    .border(
                        1.dp,
                        when {
                            isMuted -> Color.Red.copy(alpha = 0.6f)
                            isListening -> OrbosEmerald
                            else -> accentColor.copy(alpha = 0.45f)
                        },
                        CircleShape
                    )
                    .clickable { onMicTap() }
                    .testTag("bottom_mic_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                    contentDescription = "Falar com $assistantName",
                    tint = if (isListening && !isMuted) OrbosEmerald else Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (typedCommand.isEmpty()) {
                    Text(
                        text = "Fale com $assistantName ou digite...",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.50f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = typedCommand,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                    cursorBrush = SolidColor(accentColor),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSend() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("orbos_command_input")
                )
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (typedCommand.isNotBlank()) accentColor else Color.White.copy(alpha = 0.12f))
                    .clickable { onSend() }
                    .testTag("orbos_command_send"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Enviar Comando",
                    tint = if (typedCommand.isNotBlank()) CyberBlack else Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Botão da Micro Pasta no Canto Inferior Direito
        Box(
            modifier = Modifier
                .size(48.dp)
                .liquidGlassSurface(cornerRadius = 18.dp)
                .clickable { onOpenMicroFolder() }
                .testTag("micro_folder_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Apps,
                contentDescription = "Abrir Micro Pasta",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun LateralSettingsDrawer(
    viewModel: RobotViewModel,
    onRequestLauncherRole: () -> Unit,
    onDisableLauncher: () -> Unit,
    onClose: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var selectedDrawerTab by remember { mutableIntStateOf(0) } // 0 = Cartela 56, 1 = Módulos, 2 = Ajustes

    Surface(
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(0.85f)
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = CyberDarkSurface,
        shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, CyberCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            // Drawer Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Orby",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Assistente Robótico Autônomo",
                        fontSize = 11.sp,
                        color = state.selectedColor
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Fechar menu", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Lateral Tab Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CyberBlack)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                DrawerTabButton(
                    title = "Cartela",
                    icon = Icons.Default.GridOn,
                    isSelected = selectedDrawerTab == 0,
                    selectedColor = state.selectedColor
                ) { selectedDrawerTab = 0 }

                DrawerTabButton(
                    title = "Módulos",
                    icon = Icons.Default.Extension,
                    isSelected = selectedDrawerTab == 1,
                    selectedColor = state.selectedColor
                ) { selectedDrawerTab = 1 }

                DrawerTabButton(
                    title = "Ajustes",
                    icon = Icons.Default.Settings,
                    isSelected = selectedDrawerTab == 2,
                    selectedColor = state.selectedColor
                ) { selectedDrawerTab = 2 }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (selectedDrawerTab == 0) {
                // Cartela das 56 Expressões
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(RobotEmotion.entries, key = { it.id }) { emotion ->
                        val isCurrent = state.currentEmotion == emotion
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    viewModel.setEmotion(emotion)
                                    // Seleciona a animacao em silencio absoluto sem falar o nome
                                },
                            colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                            border = CardDefaults.outlinedCardBorder().copy(
                                brush = androidx.compose.ui.graphics.SolidColor(
                                    if (isCurrent) state.selectedColor else CyberCardBorder
                                )
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "#${emotion.id}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrent) state.selectedColor else NeonAmber
                                )
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CyberBlack),
                                    contentAlignment = Alignment.Center
                                ) {
                                    RobotFaceCanvas(
                                        emotion = emotion,
                                        neonColor = state.selectedColor
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = emotion.title,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else if (selectedDrawerTab == 1) {
                // Módulos Locais: Memória, WhatsApp, Spotify, Automação Residencial
                Box(modifier = Modifier.weight(1f)) {
                    ModulesTabContent(
                        viewModel = viewModel,
                        selectedColor = state.selectedColor
                    )
                }
            } else {
                // Configurações
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Identidade & Voz (Orby / Nexus / Aurora)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                        shape = RoundedCornerShape(14.dp),
                        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(CyberCardBorder))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.RecordVoiceOver, contentDescription = "Voz", tint = state.selectedColor)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Assistente & Voz (${state.activePersona.displayName})", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Cada identidade usa sua voz neural oficial do Gemini: Orby (Puck • divertido), Nexus (Charon • grave tático) e Aurora (Aoede • feminina natural).",
                                fontSize = 11.sp,
                                color = Color.LightGray
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AssistantPersona.entries.forEach { persona ->
                                    val selected = state.activePersona == persona
                                    Button(
                                        onClick = { viewModel.switchPersona(persona, speakGreeting = true) },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (selected) state.selectedColor else CyberDarkSurface,
                                            contentColor = if (selected) CyberBlack else Color.White
                                        ),
                                        border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, CyberCardBorder)
                                    ) {
                                        Text(persona.displayName, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Voz Gemini para ${state.activePersona.displayName}:", fontSize = 11.sp, color = Color.LightGray)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                com.example.ai.GeminiTtsEngine.AVAILABLE_VOICES.forEach { option ->
                                    val selectedVoice = state.activeGeminiVoiceId.equals(option.id, ignoreCase = true)
                                    Surface(
                                        onClick = { viewModel.selectGeminiVoice(option.id, speakSample = true) },
                                        shape = RoundedCornerShape(50),
                                        color = if (selectedVoice) state.selectedColor else CyberDarkSurface,
                                        border = if (selectedVoice) null else androidx.compose.foundation.BorderStroke(1.dp, CyberCardBorder)
                                    ) {
                                        Text(
                                            text = option.displayTitle,
                                            color = if (selectedVoice) CyberBlack else Color.White,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Afinação fina do timbre Gemini:", fontSize = 11.sp, color = Color.LightGray)
                            Slider(
                                value = state.voicePitch.coerceIn(0.85f, 1.15f),
                                onValueChange = { viewModel.setVoicePitch(it) },
                                valueRange = 0.85f..1.15f,
                                colors = SliderDefaults.colors(thumbColor = state.selectedColor, activeTrackColor = state.selectedColor)
                            )

                            Button(
                                onClick = { viewModel.testCurrentPersonaVoice() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = state.selectedColor)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Testar", tint = CyberBlack)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Testar Voz de ${state.activePersona.displayName}", color = CyberBlack, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }

                    // 2. Acesso à Web / Google Search em Tempo Real
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                        shape = RoundedCornerShape(14.dp),
                        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(NeonGreen.copy(alpha = 0.5f)))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Public, contentDescription = "Gemini AI", tint = NeonGreen)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Gemini 3.8 Flash (Firebase AI)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                                }
                                Switch(
                                    checked = state.isAiModeEnabled,
                                    onCheckedChange = { viewModel.toggleAiMode(it) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = CyberBlack, checkedTrackColor = NeonGreen)
                                )
                            }
                            Text(
                                "IA real integrada via Firebase AI Logic (sem precisar de chave de API), com raciocínio avançado e visão pela câmera.",
                                fontSize = 10.sp,
                                color = Color.LightGray
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    onClose()
                                    viewModel.limparMemoriaCompleta()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("clear_memory_settings_button"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, state.selectedColor.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = "Limpar Memória", tint = state.selectedColor, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Limpar Memória & Histórico IA", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }

                    // 2B. Modo Computador Windows & Launcher Opcional do Celular
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                        shape = RoundedCornerShape(14.dp),
                        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(state.selectedColor.copy(alpha = 0.7f)))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Computer, contentDescription = "Modo Windows", tint = state.selectedColor)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Modo Windows & Launcher", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                                }
                                Switch(
                                    checked = state.isWindowsDesktopMode,
                                    onCheckedChange = { viewModel.toggleWindowsDesktopMode(it) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = CyberBlack, checkedTrackColor = state.selectedColor)
                                )
                            }
                            Text(
                                text = if (state.isDefaultLauncher) {
                                    "Orby está ativo como Launcher padrão do celular, com Barra de Tarefas, Player de Música e Chat com Busca Web."
                                } else {
                                    "Opcional: se você permitir, o Orby se torna o Launcher principal do celular e mantém janelas estilo Windows aqui dentro."
                                },
                                fontSize = 10.sp,
                                color = if (state.isDefaultLauncher) OrbosEmerald else Color.LightGray
                            )
                            Button(
                                onClick = {
                                    if (state.isDefaultLauncher) {
                                        onDisableLauncher()
                                    } else {
                                        onRequestLauncherRole()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("toggle_phone_launcher_button"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.isDefaultLauncher) OrbosEmerald else state.selectedColor,
                                    contentColor = CyberBlack
                                )
                            ) {
                                Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (state.isDefaultLauncher) "Launcher Padrão Ativo (Desativar)" else if (state.isLauncherModeEnabled) "Definir como Launcher Padrão" else "Permitir como Launcher do Celular",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        onClose()
                                        viewModel.openOrbosWindow(ActiveOrbosWindow.MUSIC_PLAYER)
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, OrbosEmerald.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = OrbosEmerald, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Player Música", fontSize = 10.sp, color = Color.White)
                                }
                                Button(
                                    onClick = {
                                        onClose()
                                        viewModel.openOrbosWindow(ActiveOrbosWindow.CHAT_SEARCH)
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, state.selectedColor.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.TravelExplore, contentDescription = null, tint = state.selectedColor, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Chat & Busca", fontSize = 10.sp, color = Color.White)
                                }
                            }
                            Button(
                                onClick = {
                                    onClose()
                                    viewModel.openOrbosWindow(ActiveOrbosWindow.JARVIS_FACE_SECURITY)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_jarvis_face_settings_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00FF78).copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Face, contentDescription = null, tint = Color(0xFF00FF78), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Face ID Local • ${state.activePersona.displayName}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }

                    // Modo Mudo Soberano (Microfone Cortado / Silenciado)
                    val corMuted = Color(0xFFFF5050)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                        shape = RoundedCornerShape(14.dp),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = androidx.compose.ui.graphics.SolidColor(if (state.isMuted) corMuted else CyberCardBorder)
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (state.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                        contentDescription = "Mudo",
                                        tint = if (state.isMuted) corMuted else state.selectedColor
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "Modo Mudo (Microfone Cortado)",
                                        fontWeight = FontWeight.Bold,
                                        color = if (state.isMuted) corMuted else Color.White,
                                        fontSize = 13.sp
                                    )
                                }
                                Switch(
                                    checked = state.isMuted,
                                    onCheckedChange = { viewModel.alternarMute(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = corMuted
                                    )
                                )
                            }
                            Text(
                                if (state.isMuted) "Microfone cortado. Orby em repouso estático, sem captação de voz e sem emissão de áudio." else "Microfone ativo e pronto para comandos locais.",
                                fontSize = 10.sp,
                                color = if (state.isMuted) corMuted.copy(alpha = 0.9f) else Color.LightGray
                            )
                        }
                    }

                    // MÓDULOS CIBERNÉTICOS & VISOR HOLOGRÁFICO (Imagens 1, 2 e 3)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                        shape = RoundedCornerShape(14.dp),
                        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(state.selectedColor.copy(alpha = 0.6f)))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Extension, contentDescription = null, tint = state.selectedColor)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Visor Lateral Sci-Fi & Módulos", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Exibe o painel holográfico dinâmico na lateral direita com o rostinho do Orby à esquerda:", fontSize = 11.sp, color = Color.LightGray)
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        onClose()
                                        viewModel.exibirRelogioHud()
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, state.selectedColor.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Schedule, contentDescription = null, tint = state.selectedColor, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Relógio", fontSize = 10.sp, color = Color.White)
                                }

                                Button(
                                    onClick = {
                                        onClose()
                                        viewModel.pesquisarEExibirNoHud("Painéis Solares")
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, state.selectedColor.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = null, tint = state.selectedColor, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Resumo", fontSize = 10.sp, color = Color.White)
                                }

                                Button(
                                    onClick = {
                                        onClose()
                                        viewModel.exibirSistemaNeural()
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, state.selectedColor.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Psychology, contentDescription = null, tint = state.selectedColor, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Neural", fontSize = 10.sp, color = Color.White)
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    onClose()
                                    viewModel.buscarDocumentoNoCelular("pdf")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, state.selectedColor.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Storage, contentDescription = null, tint = state.selectedColor, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Acessar Arquivos do Celular (Storage)", fontSize = 11.sp, color = Color.White)
                            }
                        }
                    }

                    // 3. Câmera e Microfone
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                        shape = RoundedCornerShape(14.dp),
                        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(CyberCardBorder))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = "Câmera", tint = state.selectedColor)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Olhar para Você (Câmera)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                                }
                                Switch(
                                    checked = state.isCameraTrackingActive,
                                    onCheckedChange = { viewModel.toggleCameraTracking(it) }
                                )
                            }
                        }
                    }

                    // 4. Cores do Visor Neon
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                        shape = RoundedCornerShape(14.dp),
                        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(CyberCardBorder))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Cor Neon do Visor", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                listOf(
                                    Pair("Ciano", NeonCyan),
                                    Pair("Verde", NeonGreen),
                                    Pair("Rosa", NeonPink),
                                    Pair("Ouro", NeonAmber),
                                    Pair("Roxo", NeonPurple)
                                ).forEach { (name, color) ->
                                    val isSelected = state.selectedColor == color
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .border(if (isSelected) 3.dp else 1.dp, if (isSelected) Color.White else Color.Transparent, CircleShape)
                                            .clickable { viewModel.setColorTheme(name, color) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(Icons.Default.Check, contentDescription = "Ativo", tint = CyberBlack, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. Animação de Abertura (Boot)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
                        shape = RoundedCornerShape(14.dp),
                        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(CyberCardBorder))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Animação de Abertura (Boot)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text("Executar sequência de inicialização e calibração", fontSize = 11.sp, color = Color.LightGray)
                                }
                                Button(
                                    onClick = {
                                        onClose()
                                        viewModel.reiniciarBoot()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = state.selectedColor, contentColor = CyberBlack),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Executar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerTabButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) selectedColor else Color.Transparent,
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isSelected) CyberBlack else Color.Gray,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                fontSize = 11.sp,
                color = if (isSelected) CyberBlack else Color.LightGray
            )
        }
    }
}

@Composable
private fun ModulesTabContent(
    viewModel: RobotViewModel,
    selectedColor: Color
) {
    var memoKey by remember { mutableStateOf("") }
    var memoVal by remember { mutableStateOf("") }
    var memoStatus by remember { mutableStateOf<String?>(null) }
    var memoryDump by remember { mutableStateOf<Map<String, String>>(viewModel.memoryManager.carregarMemoria()) }

    var whatsAppPhone by remember { mutableStateOf("+55") }
    var whatsAppMsg by remember { mutableStateOf("Olá! Mensagem enviada pelo Orby, meu amigo robô!") }

    var spotifySong by remember { mutableStateOf("") }

    var selectedRoom by remember { mutableStateOf("sala") }
    var homeStatus by remember { mutableStateOf<Map<String, String>>(viewModel.homeAutomationManager.getStatus()) }
    var homeFeedback by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Cabeçalho dos Módulos Locais 100% Gratuitos
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
            shape = RoundedCornerShape(14.dp),
            border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(NeonGreen.copy(alpha = 0.5f)))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Extension, contentDescription = "Módulos", tint = NeonGreen)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Módulos 100% Locais & Gratuitos", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Operam no celular ou via script Python sem gastar nenhuma chave de API. Respondem também por voz!",
                    fontSize = 10.sp,
                    color = Color.LightGray
                )
            }
        }

        // 1. MÓDULO DE MEMÓRIA LOCAL (JSON)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
            shape = RoundedCornerShape(14.dp),
            border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(CyberCardBorder))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Storage, contentDescription = "Memória", tint = selectedColor)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("1. Memória Local (JSON)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                }
                Text(
                    "Persistência em 'memoria_assistente.json'. Orby se lembra de você sem limites.",
                    fontSize = 10.sp,
                    color = Color.Gray
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = memoKey,
                        onValueChange = { memoKey = it },
                        label = { Text("Chave (ex: amigo)", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = selectedColor,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    OutlinedTextField(
                        value = memoVal,
                        onValueChange = { memoVal = it },
                        label = { Text("Valor (ex: Pedrinho)", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = selectedColor,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            if (memoKey.isNotBlank() && memoVal.isNotBlank()) {
                                viewModel.memoryManager.lembrarFato(memoKey, memoVal)
                                memoryDump = viewModel.memoryManager.carregarMemoria()
                                memoStatus = "Salvo: '$memoKey' = '$memoVal'"
                                viewModel.soundManager.speak("Fato guardado na memória!")
                                memoKey = ""
                                memoVal = ""
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = selectedColor)
                    ) {
                        Text("Lembrar", fontSize = 11.sp, color = CyberBlack, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            if (memoKey.isNotBlank()) {
                                val res = viewModel.memoryManager.consultarMemoria(memoKey)
                                memoStatus = "Resultado: $res"
                                viewModel.soundManager.speak(res)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface)
                    ) {
                        Text("Consultar", fontSize = 11.sp, color = selectedColor, fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = {
                        viewModel.limparMemoriaCompleta()
                        memoryDump = emptyMap()
                        memoStatus = "Memória e histórico completamente limpos!"
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clear_memory_modules_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberBlack),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF5050).copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "Limpar Memória", tint = Color(0xFFFF7070), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Limpar Toda a Memória", fontSize = 11.sp, color = Color(0xFFFF9090), fontWeight = FontWeight.Bold)
                }

                val currentMemoStatus = memoStatus
                if (currentMemoStatus != null) {
                    Text(currentMemoStatus, fontSize = 11.sp, color = NeonGreen, fontWeight = FontWeight.SemiBold)
                }

                if (memoryDump.isNotEmpty()) {
                    Text("Fatos Registrados:", fontSize = 10.sp, color = Color.LightGray, fontWeight = FontWeight.Bold)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyberBlack)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for ((k, v) in memoryDump.toList().take(5)) {
                            Text("• $k: $v", fontSize = 10.sp, color = selectedColor)
                        }
                    }
                }
            }
        }

        // 2. MÓDULO DE WHATSAPP
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
            shape = RoundedCornerShape(14.dp),
            border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(CyberCardBorder))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "WhatsApp", tint = NeonGreen)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("2. Módulo de WhatsApp", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                }
                Text(
                    "Envio instantâneo mantendo pontuação e caracteres especiais intactos.",
                    fontSize = 10.sp,
                    color = Color.Gray
                )

                OutlinedTextField(
                    value = whatsAppPhone,
                    onValueChange = { whatsAppPhone = it },
                    label = { Text("Telefone (+55 DDD Número)", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonGreen,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                OutlinedTextField(
                    value = whatsAppMsg,
                    onValueChange = { whatsAppMsg = it },
                    label = { Text("Mensagem com pontuação", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonGreen,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                Button(
                    onClick = {
                        viewModel.whatsAppManager.mandarWhatsApp(whatsAppPhone, whatsAppMsg)
                        viewModel.soundManager.speak("Enviando mensagem no WhatsApp!")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar", tint = CyberBlack, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Disparar no WhatsApp", fontSize = 11.sp, color = CyberBlack, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 3. MÓDULO DE ENTRETENIMENTO (SPOTIFY)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
            shape = RoundedCornerShape(14.dp),
            border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(CyberCardBorder))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MusicNote, contentDescription = "Spotify", tint = selectedColor)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("3. Entretenimento (Spotify)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                }
                Text(
                    "Abre o Spotify para tocar suas músicas favoritas sem custos de API.",
                    fontSize = 10.sp,
                    color = Color.Gray
                )

                OutlinedTextField(
                    value = spotifySong,
                    onValueChange = { spotifySong = it },
                    label = { Text("Nome da música ou artista", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = selectedColor,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                Button(
                    onClick = {
                        viewModel.spotifyManager.controlarSpotify(spotifySong)
                        val txt = if (spotifySong.isNotBlank()) "Buscando $spotifySong no Spotify!" else "Abrindo o Spotify!"
                        viewModel.soundManager.speak(txt)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = selectedColor)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Tocar", tint = CyberBlack, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tocar no Spotify", fontSize = 11.sp, color = CyberBlack, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 3.1 MÓDULO YOUTUBE
        var youtubeQuery by remember { mutableStateOf("") }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
            shape = RoundedCornerShape(14.dp),
            border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(CyberCardBorder))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "YouTube", tint = NeonPink)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("YouTube (Reprodução Direta)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                }
                Text(
                    "Pesquise e abra vídeos ou músicas no YouTube sem necessidade de API.",
                    fontSize = 10.sp,
                    color = Color.Gray
                )
                OutlinedTextField(
                    value = youtubeQuery,
                    onValueChange = { youtubeQuery = it },
                    label = { Text("Pesquisar no YouTube", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonPink,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                Button(
                    onClick = {
                        viewModel.youTubeManager.reproduzirYouTube(youtubeQuery)
                        val txt = if (youtubeQuery.isNotBlank()) "Buscando " + youtubeQuery + " no YouTube!" else "Abrindo o YouTube!"
                        viewModel.soundManager.speak(txt)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPink)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Assistir", tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Assistir no YouTube", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 4. MÓDULO DE AUTOMAÇÃO RESIDENCIAL
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
            shape = RoundedCornerShape(14.dp),
            border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(CyberCardBorder))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Home, contentDescription = "Casa", tint = NeonAmber)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("4. Automação Residencial", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                }
                Text(
                    "Gerencie comandos para cômodos: Ligar, Desligar, Abrir e Fechar.",
                    fontSize = 10.sp,
                    color = Color.Gray
                )

                // Cômodos Rápidos
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("sala", "quarto", "cozinha", "portao").forEach { rm ->
                        val isSel = selectedRoom == rm
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSel) NeonAmber else CyberBlack,
                            modifier = Modifier.clickable { selectedRoom = rm }
                        ) {
                            Text(
                                text = rm.uppercase(),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) CyberBlack else Color.LightGray
                            )
                        }
                    }
                }

                // Ações Rápidas
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ligar", "desligar", "abrir", "fechar").forEach { acao ->
                        Button(
                            onClick = {
                                val res = viewModel.homeAutomationManager.gerenciarCasa(selectedRoom, acao)
                                homeStatus = viewModel.homeAutomationManager.getStatus()
                                homeFeedback = res
                                viewModel.soundManager.speak(res)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (acao in listOf("ligar", "abrir")) NeonGreen else CyberCardBorder
                            ),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp, horizontal = 2.dp)
                        ) {
                            Text(
                                text = acao.replaceFirstChar { it.uppercase() },
                                fontSize = 10.sp,
                                color = if (acao in listOf("ligar", "abrir")) CyberBlack else Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                val currentHomeFeedback = homeFeedback
                if (currentHomeFeedback != null) {
                    Text(currentHomeFeedback, fontSize = 11.sp, color = NeonAmber, fontWeight = FontWeight.SemiBold)
                }

                if (homeStatus.isNotEmpty()) {
                    Text("Status Atual dos Cômodos:", fontSize = 10.sp, color = Color.LightGray, fontWeight = FontWeight.Bold)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyberBlack)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for ((rm, st) in homeStatus.toList()) {
                            Text("• $rm: $st", fontSize = 10.sp, color = if (st in listOf("LIGADO", "ABERTO")) NeonGreen else Color.Gray)
                        }
                    }
                }
            }
        }

        // 5. MÓDULO DE VOZ NEURAL FLUIDA (edge-tts / Python local)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CyberCardSurface),
            shape = RoundedCornerShape(14.dp),
            border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(NeonCyan.copy(alpha = 0.5f)))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Voz Neural", tint = NeonCyan)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Voz Neural Fluida (edge-tts)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                }
                Text(
                    "Módulo Python integrado utilizando 'edge-tts' com a voz neural fluida 'pt-BR-AntonioNeural'. 100% gratuito e sem necessidade de chave de API.",
                    fontSize = 10.sp,
                    color = Color.LightGray
                )
                var testeTextoVoz by remember { mutableStateOf("Olá, meu nome é Orby! Sou o seu amigo robô.") }
                OutlinedTextField(
                    value = testeTextoVoz,
                    onValueChange = { testeTextoVoz = it },
                    label = { Text("Texto para Fala Neural", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.LightGray,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CyberCardBorder
                    ),
                    singleLine = true
                )
                Button(
                    onClick = {
                        viewModel.soundManager.speak(testeTextoVoz)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Falar", tint = CyberBlack, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Testar Fala do Orby", color = CyberBlack, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }
}
