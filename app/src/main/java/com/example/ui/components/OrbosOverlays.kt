package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AssistantPersona
import com.example.model.RobotEmotion
import com.example.modules.InstalledAppInfo
import com.example.ui.face.RobotFaceCanvas
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.OrbosCyan
import com.example.ui.theme.OrbosDeepBg
import com.example.ui.theme.OrbosEmerald
import com.example.ui.theme.OrbosIndigo
import com.example.ui.theme.OrbosMagenta
import com.example.ui.theme.OrbosSky
import com.example.ui.theme.SpaceGroteskFontFamily

/**
 * Nova animação fluida de abertura Vorqen:
 * Órbitas cinéticas em 60fps, revelação contínua do emblema Vorqen com varredura luminosa
 * e transição orgânica para o assistente ativo.
 */
@Composable
fun VorqenBootOverlay(
    activePersona: AssistantPersona,
    accentColor: Color,
    onBootComplete: () -> Unit,
    onSkip: () -> Unit
) {
    val masterProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        masterProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2750, easing = FastOutSlowInEasing)
        )
        onBootComplete()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "vorqenFluidOrbit")
    val outerOrbitSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outerOrbitSpin"
    )
    val innerOrbitSpin by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "innerOrbitSpin"
    )
    val sweepFraction by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweepFraction"
    )

    val p = masterProgress.value
    val haloReveal = (p / 0.45f).coerceIn(0f, 1f)
    val logoAlpha = ((p - 0.14f) / 0.44f).coerceIn(0f, 1f)
    val logoScale = 0.84f + 0.16f * ((p - 0.14f) / 0.56f).coerceIn(0f, 1f)
    val statusReveal = ((p - 0.48f) / 0.36f).coerceIn(0f, 1f)
    val barFill = ((p - 0.10f) / 0.85f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("boot_animation_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Aura orbital cinética contínua
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.46f)
            val minSide = minOf(size.width, size.height)
            val auraRadius = minSide * (0.28f + 0.34f * haloReveal)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0055FF).copy(alpha = 0.24f * haloReveal),
                        accentColor.copy(alpha = 0.12f * haloReveal),
                        Color.Transparent
                    ),
                    center = center,
                    radius = auraRadius
                ),
                center = center,
                radius = auraRadius
            )

            // Anel orbital externo
            val outerR = minSide * (0.26f + 0.14f * haloReveal)
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFF1D6BFF).copy(alpha = 0.55f * haloReveal),
                        accentColor.copy(alpha = 0.85f * haloReveal),
                        Color.Transparent
                    ),
                    center = center
                ),
                startAngle = outerOrbitSpin,
                sweepAngle = 210f,
                useCenter = false,
                topLeft = Offset(center.x - outerR, center.y - outerR),
                size = androidx.compose.ui.geometry.Size(outerR * 2f, outerR * 2f),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )

            // Anel orbital interno contra-rotativo
            val innerR = minSide * (0.21f + 0.09f * haloReveal)
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        OrbosSky.copy(alpha = 0.7f * haloReveal),
                        Color.White.copy(alpha = 0.45f * haloReveal),
                        Color.Transparent
                    ),
                    center = center
                ),
                startAngle = innerOrbitSpin,
                sweepAngle = 165f,
                useCenter = false,
                topLeft = Offset(center.x - innerR, center.y - innerR),
                size = androidx.compose.ui.geometry.Size(innerR * 2f, innerR * 2f),
                style = Stroke(width = 2.2f, cap = StrokeCap.Round)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 330.dp)
                    .fillMaxWidth(0.86f)
                    .aspectRatio(1.5f)
                    .graphicsLayer {
                        alpha = logoAlpha
                        scaleX = logoScale
                        scaleY = logoScale
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.vorqen_cover_logo),
                    contentDescription = "Vorqen",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                // Reflexo luminoso suave passando pelo emblema
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val beamX = size.width * sweepFraction
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                accentColor.copy(alpha = 0.14f * logoAlpha),
                                Color.Transparent
                            ),
                            start = Offset(beamX - size.width * 0.18f, 0f),
                            end = Offset(beamX + size.width * 0.18f, size.height)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = statusReveal
                    translationY = (1f - statusReveal) * 22f
                }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, accentColor.copy(alpha = 0.38f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(OrbosEmerald)
                    )
                    Text(
                        text = "${activePersona.displayName} • Núcleo Neural Pronto",
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Barra de energia contínua (sem saltos discretos)
                Box(
                    modifier = Modifier
                        .width(190.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(barFill)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF1D6BFF),
                                        accentColor,
                                        OrbosEmerald
                                    )
                                )
                            )
                    )
                }
            }
        }

        Button(
            onClick = onSkip,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White.copy(alpha = 0.08f),
                contentColor = Color.White.copy(alpha = 0.85f)
            ),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .heightIn(min = 48.dp)
                .testTag("skip_boot_button")
        ) {
            Text("Pular", fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

/**
 * Tela Energy Ring de Carregamento (estilo ORBOS).
 */
@Composable
fun ChargingEnergyOverlay(
    batteryPercentage: Int,
    isCharging: Boolean,
    accentColor: Color,
    onDismiss: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "energyRing")
    val spin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "energySpin"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.90f))
            .clickable { onDismiss() }
            .testTag("charging_energy_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .rotate(spin)
                ) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                OrbosEmerald,
                                OrbosCyan,
                                accentColor,
                                Color.Transparent,
                                OrbosEmerald
                            )
                        ),
                        style = Stroke(width = 16f, cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.BatteryChargingFull,
                        contentDescription = "Energia",
                        tint = OrbosEmerald,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$batteryPercentage%",
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = if (isCharging) "CARREGANDO" else "ENERGY RING",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = OrbosEmerald,
                        letterSpacing = 2.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "Toque em qualquer lugar para voltar",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.65f)
            )
        }
    }
}

/**
 * Painel de Controle Liquid Glass (estilo iOS Control Center do ORBOS).
 * Inclui Toggles de conectividade/hardware, 2 Sliders verticais reais (Brilho + Volume) e ações do sistema.
 */
@Composable
fun LiquidGlassControlCenter(
    isWifiConnected: Boolean,
    isAirplaneMode: Boolean,
    isCameraTrackingActive: Boolean,
    isMuted: Boolean,
    isAiModeEnabled: Boolean,
    isAuroraWallpaperEnabled: Boolean,
    isOrbModeEnabled: Boolean,
    screenBrightness: Float,
    mediaVolume: Float,
    accentColor: Color,
    onToggleAirplane: () -> Unit,
    onToggleCamera: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleAi: () -> Unit,
    onToggleOrientation: () -> Unit,
    onToggleAurora: () -> Unit,
    onToggleOrbMode: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onTriggerCharging: () -> Unit,
    onRestartBoot: () -> Unit,
    onOpenWizard: () -> Unit,
    onOpenOrbyDrawer: () -> Unit,
    onClearMemory: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.58f))
            .clickable { onDismiss() }
            .testTag("control_center_overlay")
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth()
                .liquidGlassSurface(cornerRadius = 30.dp, heavy = true)
                .clickable(enabled = false) {}
                .padding(18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ORBOS Control Center",
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Fechar Painel", tint = Color.White)
                }
            }

            // Grid Superior: Bloco de Toggles + 2 Sliders Verticais Estilo iOS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Bloco Esquerdo 2x2 de Conectividade & IA
                Column(
                    modifier = Modifier.weight(1.25f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ControlTileButton(
                            icon = Icons.Default.Wifi,
                            label = if (isWifiConnected && !isAirplaneMode) "Wi-Fi" else "Offline",
                            active = isWifiConnected && !isAirplaneMode,
                            activeColor = OrbosSky,
                            onClick = onToggleAirplane,
                            modifier = Modifier.weight(1f)
                        )
                        ControlTileButton(
                            icon = Icons.Default.AirplanemodeActive,
                            label = "Avião",
                            active = isAirplaneMode,
                            activeColor = NeonAmber,
                            onClick = onToggleAirplane,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ControlTileButton(
                            icon = Icons.Default.CameraAlt,
                            label = "Visão",
                            active = isCameraTrackingActive,
                            activeColor = OrbosEmerald,
                            onClick = onToggleCamera,
                            modifier = Modifier.weight(1f)
                        )
                        ControlTileButton(
                            icon = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                            label = if (isMuted) "Mudo" else "Voz",
                            active = !isMuted,
                            activeColor = accentColor,
                            onClick = onToggleMute,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ControlTileButton(
                            icon = Icons.Default.Public,
                            label = "Gemini",
                            active = isAiModeEnabled,
                            activeColor = NeonGreen,
                            onClick = onToggleAi,
                            modifier = Modifier.weight(1f)
                        )
                        ControlTileButton(
                            icon = Icons.Default.ScreenRotation,
                            label = "Girar",
                            active = false,
                            activeColor = OrbosSky,
                            onClick = onToggleOrientation,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Bloco Direito: 2 Sliders Verticais (Brilho e Volume)
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VerticalLiquidSlider(
                        value = screenBrightness,
                        minValue = 0.25f,
                        icon = Icons.Default.BrightnessHigh,
                        label = "${(screenBrightness * 100).toInt()}%",
                        onValueChange = onBrightnessChange,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalLiquidSlider(
                        value = mediaVolume,
                        minValue = 0.0f,
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        label = "${(mediaVolume * 100).toInt()}%",
                        onValueChange = onVolumeChange,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Linha de Aparência Visual (Rosto vs Orbe, Aurora vs OLED)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ControlPillAction(
                    icon = Icons.Default.Face,
                    label = if (isOrbModeEnabled) "Modo Orbe" else "Rosto Orby",
                    highlighted = true,
                    accentColor = accentColor,
                    onClick = onToggleOrbMode,
                    modifier = Modifier.weight(1f)
                )
                ControlPillAction(
                    icon = Icons.Default.AutoAwesome,
                    label = if (isAuroraWallpaperEnabled) "Aurora Glass" else "OLED Puro",
                    highlighted = isAuroraWallpaperEnabled,
                    accentColor = OrbosMagenta,
                    onClick = onToggleAurora,
                    modifier = Modifier.weight(1f)
                )
            }

            // Linha Hardware & Sistema ORBOS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ControlMiniAction(
                    icon = Icons.Default.BatteryChargingFull,
                    label = "Energia",
                    onClick = onTriggerCharging,
                    modifier = Modifier.weight(1f)
                )
                ControlMiniAction(
                    icon = Icons.Default.PowerSettingsNew,
                    label = "Boot",
                    onClick = onRestartBoot,
                    modifier = Modifier.weight(1f)
                )
                ControlMiniAction(
                    icon = Icons.Default.AutoAwesome,
                    label = "Guia",
                    onClick = onOpenWizard,
                    modifier = Modifier.weight(1f)
                )
                ControlMiniAction(
                    icon = Icons.Default.Settings,
                    label = "Cartela 56",
                    onClick = onOpenOrbyDrawer,
                    modifier = Modifier.weight(1f)
                )
            }

            ControlPillAction(
                icon = Icons.Default.DeleteSweep,
                label = "Limpar Memória & Conversa IA",
                highlighted = false,
                accentColor = accentColor,
                onClick = onClearMemory,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ControlTileButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (active) activeColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f)
            )
            .border(
                1.dp,
                if (active) activeColor.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.16f),
                RoundedCornerShape(18.dp)
            )
            .clickable { onClick() }
            .padding(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) Color.White else Color.LightGray,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) Color.White else Color.LightGray,
            maxLines = 1
        )
    }
}

@Composable
private fun VerticalLiquidSlider(
    value: Float,
    minValue: Float,
    icon: ImageVector,
    label: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var heightPx by remember { mutableIntStateOf(300) }
    val normalizedFill = ((value - minValue) / (1f - minValue)).coerceIn(0.05f, 1f)

    Box(
        modifier = modifier
            .height(194.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(24.dp))
            .onSizeChanged { heightPx = it.height.coerceAtLeast(1) }
            .pointerInput(minValue) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    val y = change.position.y.coerceIn(0f, heightPx.toFloat())
                    val frac = 1f - (y / heightPx.toFloat())
                    val mapped = minValue + frac * (1f - minValue)
                    onValueChange(mapped.coerceIn(minValue, 1f))
                }
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(normalizedFill)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.94f), Color(0xFFE0F2FE))
                    )
                )
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (normalizedFill > 0.28f) CyberDarkSurface else Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (normalizedFill > 0.18f) CyberDarkSurface else Color.White
            )
        }
    }
}

@Composable
private fun ControlPillAction(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (highlighted) accentColor.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.08f)
            )
            .border(
                1.dp,
                if (highlighted) accentColor.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
                RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
    }
}

@Composable
private fun ControlMiniAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.09f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(17.dp))
        Spacer(modifier = Modifier.height(3.dp))
        Text(label, fontSize = 10.sp, color = Color.White.copy(alpha = 0.9f), maxLines = 1)
    }
}

/**
 * Micro Pasta Liquid Glass do ORBOS: Atalhos nativos (Agenda, E-mail, Alarme, WhatsApp, etc.) + Apps instalados.
 */
@Composable
fun MicroPastaOverlay(
    installedApps: List<InstalledAppInfo>,
    accentColor: Color,
    onLaunchShortcut: (String) -> Unit,
    onLaunchInstalledApp: (InstalledAppInfo) -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filteredApps = remember(installedApps, search) {
        if (search.isBlank()) installedApps
        else installedApps.filter { it.label.contains(search, ignoreCase = true) }
    }

    val shortcuts = remember {
        listOf(
            Triple("agenda", "Agenda", Icons.Default.CalendarMonth),
            Triple("email", "E-mail", Icons.Default.Email),
            Triple("alarme", "Alarme", Icons.Default.Alarm),
            Triple("whatsapp", "WhatsApp", Icons.Default.Apps),
            Triple("spotify", "Spotify", Icons.Default.MusicNote),
            Triple("youtube", "YouTube", Icons.Default.PlayArrow),
            Triple("camera", "Câmera", Icons.Default.CameraAlt),
            Triple("calculadora", "Calc", Icons.Default.Calculate),
            Triple("arquivos", "Arquivos", Icons.Default.Folder),
            Triple("navegador", "Web", Icons.Default.Public)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable { onDismiss() }
            .testTag("micro_folder_overlay"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(14.dp)
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .liquidGlassSurface(cornerRadius = 28.dp, heavy = true)
                .clickable(enabled = false) {}
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Micro Pasta ORBOS",
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Atalhos do sistema & aplicativos instalados",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Fechar Micro Pasta", tint = Color.White)
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Buscar aplicativo...", fontSize = 12.sp, color = Color.LightGray) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            if (search.isBlank()) {
                Text("Ações & Atalhos Rápidos", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = accentColor)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    modifier = Modifier.heightIn(max = 155.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(shortcuts) { (key, title, icon) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                                .clickable { onLaunchShortcut(key) }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            Icon(icon, contentDescription = title, tint = accentColor, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(title, fontSize = 10.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            if (filteredApps.isNotEmpty()) {
                Text("Apps do Celular", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.8f))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.weight(1f, fill = false),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.07f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                .clickable { onLaunchInstalledApp(app) }
                                .padding(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = app.label.take(1).uppercase(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = app.label,
                                fontSize = 10.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Modal de Boas-Vindas ORBOS • Orby 2.0 (Setup Wizard).
 */
@Composable
fun OrbosSetupWizardModal(
    accentColor: Color,
    onFinish: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val slides = listOf(
        Triple(
            "Bem-vindo ao ORBOS • Orby 2.0",
            "Seu companheiro robótico agora une a alma expressiva das 56 emoções RoboEyes com a interface Liquid Glass do ORBOS.",
            "Rosto Orby + Orbe Liquid Glass"
        ),
        Triple(
            "Voz Dipper & Gemini Live",
            "Escuta contínua para frases longas e complexas, voz oficial Google Dipper e visão por câmera que acompanha seus movimentos em tempo real.",
            "Visão & Voz Inteligentes"
        ),
        Triple(
            "Poder Total Offline e Gratuito",
            "Agenda, E-mail, Alarmes, Timers, Clima ao vivo, Brilho, Volume, Micro Pasta de Apps, WhatsApp, Spotify e Memória Local sem gastar chave de API.",
            "100% Pronto para Usar"
        )
    )
    val (title, desc, badge) = slides[step]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.70f))
            .clickable { onFinish() }
            .testTag("setup_wizard_modal"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .liquidGlassSurface(cornerRadius = 28.dp, heavy = true)
                .clickable(enabled = false) {}
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accentColor.copy(alpha = 0.20f))
                    .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(badge, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accentColor)
            }

            Text(
                text = title,
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Text(
                text = desc,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in slides.indices) {
                    Box(
                        modifier = Modifier
                            .size(if (i == step) 20.dp else 8.dp, 8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (i == step) accentColor else Color.White.copy(alpha = 0.25f))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 0) {
                    Button(
                        onClick = { step-- },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.12f)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Voltar", color = Color.White)
                    }
                }
                Button(
                    onClick = {
                        if (step < slides.lastIndex) step++ else onFinish()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = CyberBlack),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = if (step < slides.lastIndex) "Próximo" else "Começar",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
