package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AssistantPersona
import com.example.model.RobotEmotion
import com.example.ui.face.RobotFaceCanvas
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.OrbosCyan
import com.example.ui.theme.OrbosEmerald
import com.example.ui.theme.OrbosIndigo
import com.example.ui.theme.OrbosMagenta
import com.example.ui.theme.OrbosSky
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Núcleo Holográfico NEXUS 2.0:
 * Fiel ao design oficial: grade azul-ciano com fade radial suave, esfera incandescente branco-ciano
 * com scanlines holográficas nítidas, duas órbitas elípticas inclinadas cruzadas com halo duplo,
 * coroa concêntrica de 72 barras radiais de precisão, nuvem bokeh de 110 partículas em profundidade,
 * arcos inferiores de telemetria e legenda executiva, com geometria pré-computada para 60 FPS fluidos.
 */
@Composable
fun NexusCoreVisualizer(
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    speechAmplitude: Float,
    lookOffset: Offset,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "nexusCore")
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isThinking || isSpeaking) 14000 else 28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "nexusRingRotation"
    )
    val particleOrbit by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isSpeaking || isThinking) 8000 else 15000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "nexusParticleOrbit"
    )
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "nexusPulsePhase"
    )

    // Pré-computa vetores trigonométricos das 72 barras radiais (evita alocações e Math.toRadians por frame)
    val barCount = 72
    val barDirs = remember {
        Array(barCount) { idx ->
            val rad = idx * (2.0 * PI / barCount)
            floatArrayOf(cos(rad).toFloat(), sin(rad).toFloat(), if (idx % 3 == 0) 1.18f else 0.92f)
        }
    }

    // Pré-computa nuvem densa de 110 partículas bokeh em camadas de profundidade
    val particles = remember {
        val rng = java.util.Random(2026L)
        Array(110) {
            val angle = rng.nextFloat() * (2f * PI.toFloat())
            val distNorm = 0.21f + rng.nextFloat() * 0.23f
            val radiusPx = 1.1f + rng.nextFloat() * 3.6f
            val alpha = 0.22f + rng.nextFloat() * 0.72f
            val speedFactor = if (rng.nextBoolean()) 1f else -0.65f
            floatArrayOf(angle, distNorm, radiusPx, alpha, speedFactor)
        }
    }

    val nexusBrightCyan = remember { Color(0xFF3CE8FF) }
    val nexusSoftIce = remember { Color(0xFFA8F6FF) }
    val nexusDeepTeal = remember { Color(0xFF077BA3) }
    val nexusGridBlue = remember { Color(0xFF0E4B68) }
    val nexusScanDark = remember { Color(0xFF03141E) }

    val activeEnergy = when {
        isSpeaking -> (0.48f + speechAmplitude * 0.85f).coerceIn(0.38f, 1.0f)
        isThinking -> 0.88f
        isListening -> 0.68f
        else -> 0.24f
    }
    val breath = ((sin(pulsePhase) + 1f) * 0.5f)
    val ellipsePhaseOffset = sin(pulsePhase * 0.5f) * 2.2f

    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .testTag("nexus_core_visualizer"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val minDim = this.size.minDimension
                val center = Offset(w * 0.5f, h * 0.5f)

                val gazeShift = Offset(
                    x = (lookOffset.x * 0.14f).coerceIn(-8f, 8f),
                    y = (lookOffset.y * 0.14f).coerceIn(-6f, 6f)
                )
                val coreCenter = center + gazeShift

                // 0. Grade blueprint sutil com atenuação suave nas bordas
                val gridStep = minDim * 0.115f
                val gridSpan = minDim * 0.49f
                for (g in -4..4) {
                    val d = g * gridStep
                    val edgeFade = (1f - kotlin.math.abs(g) * 0.19f).coerceIn(0.15f, 1f)
                    val lineAlpha = 0.16f * edgeFade
                    drawLine(
                        color = nexusGridBlue.copy(alpha = lineAlpha),
                        start = Offset(center.x - gridSpan, center.y + d),
                        end = Offset(center.x + gridSpan, center.y + d),
                        strokeWidth = 0.85f
                    )
                    drawLine(
                        color = nexusGridBlue.copy(alpha = lineAlpha),
                        start = Offset(center.x + d, center.y - gridSpan),
                        end = Offset(center.x + d, center.y + gridSpan),
                        strokeWidth = 0.85f
                    )
                }

                // 1. Halo atmosférico profundo (turquesa -> abissal -> transparente)
                val outerHaloR = minDim * (0.45f + activeEnergy * 0.04f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to nexusBrightCyan.copy(alpha = 0.42f + activeEnergy * 0.22f),
                            0.42f to nexusDeepTeal.copy(alpha = 0.24f),
                            0.78f to nexusDeepTeal.copy(alpha = 0.08f),
                            1.0f to Color.Transparent
                        ),
                        center = coreCenter,
                        radius = outerHaloR
                    ),
                    radius = outerHaloR,
                    center = coreCenter
                )

                // 2. Anel externo fino (wireframe orbital) + órbita externa assimétrica discreta
                val outerWireR = minDim * 0.395f
                drawCircle(
                    color = nexusBrightCyan.copy(alpha = 0.24f),
                    radius = outerWireR,
                    center = center,
                    style = Stroke(width = 1.1f)
                )

                // Arcos inferiores de telemetria (idênticos ao design de referência)
                val bottomArcR = minDim * 0.442f
                val bottomArcSize = Size(bottomArcR * 2f, bottomArcR * 2f)
                val bottomArcTL = Offset(center.x - bottomArcR, center.y - bottomArcR)
                val arcStart = 84f + sin(pulsePhase * 0.5f) * 3f
                // Brilho suave atrás do arco inferior principal
                drawArc(
                    color = nexusBrightCyan.copy(alpha = 0.28f),
                    startAngle = arcStart,
                    sweepAngle = 52f,
                    useCenter = false,
                    topLeft = bottomArcTL,
                    size = bottomArcSize,
                    style = Stroke(width = 6.5f, cap = StrokeCap.Round)
                )
                // Arco principal ciano vivo
                drawArc(
                    color = nexusBrightCyan.copy(alpha = 0.92f),
                    startAngle = arcStart,
                    sweepAngle = 52f,
                    useCenter = false,
                    topLeft = bottomArcTL,
                    size = bottomArcSize,
                    style = Stroke(width = 2.8f, cap = StrokeCap.Round)
                )
                // Segundo arco fino inferior secundário
                val bottomArc2R = minDim * 0.472f
                drawArc(
                    color = nexusDeepTeal.copy(alpha = 0.65f),
                    startAngle = 72f,
                    sweepAngle = 28f,
                    useCenter = false,
                    topLeft = Offset(center.x - bottomArc2R, center.y - bottomArc2R),
                    size = Size(bottomArc2R * 2f, bottomArc2R * 2f),
                    style = Stroke(width = 1.6f, cap = StrokeCap.Round)
                )

                // 3. Coroa radial de 72 barras de precisão com vetores pré-computados
                val barInnerR = minDim * 0.248f
                val barBaseLen = minDim * 0.056f
                rotate(ringRotation * 0.35f, pivot = center) {
                    for (i in 0 until barCount) {
                        val dir = barDirs[i]
                        val cosA = dir[0]
                        val sinA = dir[1]
                        val stepScale = dir[2]
                        val wave = (sin(pulsePhase * 1.3f + i * 0.42f) + 1f) * 0.5f
                        val len = barBaseLen * stepScale * (0.85f + activeEnergy * wave * 0.55f)
                        val rOut = barInnerR + len
                        drawLine(
                            color = nexusBrightCyan.copy(alpha = 0.32f + 0.34f * wave),
                            start = Offset(center.x + cosA * barInnerR, center.y + sinA * barInnerR),
                            end = Offset(center.x + cosA * rOut, center.y + sinA * rOut),
                            strokeWidth = 1.65f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // 4. Nuvem bokeh de 110 partículas luminosas em órbita suave
                for (pt in particles) {
                    val baseAngle = pt[0]
                    val distNorm = pt[1]
                    val pRadius = pt[2]
                    val pAlpha = pt[3]
                    val speed = pt[4]
                    val curAngle = baseAngle + particleOrbit * 0.30f * speed
                    val rDist = minDim * (distNorm + 0.01f * sin(pulsePhase + baseAngle))
                    val px = center.x + cos(curAngle) * rDist
                    val py = center.y + sin(curAngle) * rDist
                    val pos = Offset(px, py)
                    val finalAlpha = pAlpha * (0.72f + 0.28f * activeEnergy)
                    val dotColor = if (pAlpha > 0.68f) nexusSoftIce else nexusBrightCyan
                    if (pRadius > 2.6f) {
                        drawCircle(
                            color = dotColor,
                            radius = pRadius * 1.75f,
                            center = pos,
                            alpha = finalAlpha * 0.22f
                        )
                    }
                    drawCircle(
                        color = dotColor,
                        radius = pRadius,
                        center = pos,
                        alpha = finalAlpha
                    )
                }

                // 5. Duas órbitas elípticas inclinadas cruzadas com halo duplo nítido
                val ellipseW = minDim * 0.49f
                val ellipseH = minDim * 0.21f
                val ellipseTL = Offset(coreCenter.x - ellipseW * 0.5f, coreCenter.y - ellipseH * 0.5f)
                val ellipseSz = Size(ellipseW, ellipseH)

                rotate(-43f + ellipsePhaseOffset, pivot = coreCenter) {
                    drawOval(
                        color = nexusBrightCyan.copy(alpha = 0.25f),
                        topLeft = ellipseTL,
                        size = ellipseSz,
                        style = Stroke(width = 4.6f)
                    )
                    drawOval(
                        color = nexusSoftIce.copy(alpha = 0.88f),
                        topLeft = ellipseTL,
                        size = ellipseSz,
                        style = Stroke(width = 1.6f)
                    )
                }
                rotate(44f - ellipsePhaseOffset, pivot = coreCenter) {
                    drawOval(
                        color = nexusDeepTeal.copy(alpha = 0.28f),
                        topLeft = ellipseTL,
                        size = ellipseSz,
                        style = Stroke(width = 4.2f)
                    )
                    drawOval(
                        color = nexusBrightCyan.copy(alpha = 0.72f),
                        topLeft = ellipseTL,
                        size = ellipseSz,
                        style = Stroke(width = 1.4f)
                    )
                }

                // 6. Núcleo esférico incandescente (branco puro -> ciano elétrico -> turquesa) + scanlines
                val coreGlowR = minDim * (0.215f + breath * 0.014f + activeEnergy * 0.028f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to Color.White,
                            0.24f to nexusSoftIce,
                            0.52f to nexusBrightCyan.copy(alpha = 0.94f),
                            0.78f to nexusDeepTeal.copy(alpha = 0.48f),
                            1.00f to Color.Transparent
                        ),
                        center = coreCenter,
                        radius = coreGlowR
                    ),
                    radius = coreGlowR,
                    center = coreCenter
                )

                // Scanlines horizontais holográficas finas sobre o núcleo
                val scanRadius = coreGlowR * 0.68f
                val scanRadiusSq = scanRadius * scanRadius
                var sy = -scanRadius
                while (sy <= scanRadius) {
                    val halfChord = kotlin.math.sqrt((scanRadiusSq - sy * sy).coerceAtLeast(0f))
                    drawLine(
                        color = nexusScanDark.copy(alpha = 0.18f),
                        start = Offset(coreCenter.x - halfChord, coreCenter.y + sy),
                        end = Offset(coreCenter.x + halfChord, coreCenter.y + sy),
                        strokeWidth = 1.0f
                    )
                    sy += 3.3f
                }
            }
        }

        val statusLabel = when {
            isThinking -> "NÚCLEO EXECUTIVO ANALISANDO"
            isSpeaking -> "NÚCLEO EXECUTIVO TRANSMITINDO"
            isListening -> "NÚCLEO EXECUTIVO OUVINDO"
            else -> "NÚCLEO EXECUTIVO A POSTOS"
        }
        Text(
            text = statusLabel,
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF7DD3FC),
            letterSpacing = 2.5.sp,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

/**
 * Palco animado de transição entre os 3 formatos de assistente:
 * 1) ORBY -> NEXUS: olhos e boca convergem para o centro em um flash luminoso e surge o Nexus.
 * 2) NEXUS -> AURORA: os anéis do Nexus se expandem e toda a estrutura se transforma no orbe feminino Aurora.
 * 3) AURORA -> ORBY: o orbe Aurora pulsa e se abre novamente no rostinho expressivo do Orby.
 */
@Composable
fun AnimatedAssistantStage(
    activePersona: AssistantPersona,
    emotion: RobotEmotion,
    accentColor: Color,
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    speechAudioAmplitude: Float,
    lookOffset: Offset,
    orbSize: Dp,
    onTapHead: () -> Unit,
    onTapEye: () -> Unit,
    onTapCheek: () -> Unit,
    onTapMouth: () -> Unit,
    onLongPressOrby: () -> Unit,
    onTapAssistantCore: () -> Unit,
    modifier: Modifier = Modifier
) {
    var shownFromPersona by remember { mutableStateOf(activePersona) }
    var shownToPersona by remember { mutableStateOf(activePersona) }
    val morphProgress = remember { Animatable(1f) }

    LaunchedEffect(activePersona) {
        if (activePersona != shownToPersona) {
            shownFromPersona = shownToPersona
            shownToPersona = activePersona
            morphProgress.snapTo(0f)
            morphProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
            )
        }
    }

    val p = morphProgress.value
    val isTransitioning = p < 0.999f && shownFromPersona != shownToPersona

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (!isTransitioning) {
            PersonaVisualContent(
                persona = activePersona,
                emotion = emotion,
                accentColor = accentColor,
                isListening = isListening,
                isSpeaking = isSpeaking,
                isThinking = isThinking,
                speechAudioAmplitude = speechAudioAmplitude,
                lookOffset = lookOffset,
                orbSize = orbSize,
                onTapHead = onTapHead,
                onTapEye = onTapEye,
                onTapCheek = onTapCheek,
                onTapMouth = onTapMouth,
                onLongPressOrby = onLongPressOrby,
                onTapAssistantCore = onTapAssistantCore
            )
        } else {
            val from = shownFromPersona
            val to = shownToPersona

            // Cálculo de escalas e opacidades específicas por tipo de transição
            val (outAlpha, outScaleX, outScaleY) = when {
                from == AssistantPersona.ORBY && to == AssistantPersona.NEXUS -> {
                    // Olhos e boca convergem juntos no centro antes do brilho
                    val local = (p / 0.48f).coerceIn(0f, 1f)
                    Triple(1f - local, 1f - local * 0.86f, 1f - local * 0.90f)
                }
                from == AssistantPersona.NEXUS && to == AssistantPersona.AURORA -> {
                    // Nexus expande sua estrutura para se transformar na Aurora
                    val local = (p / 0.54f).coerceIn(0f, 1f)
                    Triple(1f - local, 1f + local * 0.42f, 1f + local * 0.42f)
                }
                else -> {
                    val local = (p / 0.50f).coerceIn(0f, 1f)
                    Triple(1f - local, 1f - local * 0.65f, 1f - local * 0.65f)
                }
            }

            val (inAlpha, inScale) = when {
                from == AssistantPersona.ORBY && to == AssistantPersona.NEXUS -> {
                    val local = ((p - 0.46f) / 0.54f).coerceIn(0f, 1f)
                    Pair(local, 0.25f + local * 0.75f)
                }
                from == AssistantPersona.NEXUS && to == AssistantPersona.AURORA -> {
                    val local = ((p - 0.42f) / 0.58f).coerceIn(0f, 1f)
                    Pair(local, 1.32f - local * 0.32f)
                }
                else -> {
                    val local = ((p - 0.42f) / 0.58f).coerceIn(0f, 1f)
                    Pair(local, 0.35f + local * 0.65f)
                }
            }

            if (outAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = outAlpha
                            scaleX = outScaleX
                            scaleY = outScaleY
                        },
                    contentAlignment = Alignment.Center
                ) {
                    PersonaVisualContent(
                        persona = from,
                        emotion = emotion,
                        accentColor = accentColor,
                        isListening = isListening,
                        isSpeaking = isSpeaking,
                        isThinking = isThinking,
                        speechAudioAmplitude = speechAudioAmplitude,
                        lookOffset = lookOffset,
                        orbSize = orbSize,
                        onTapHead = onTapHead,
                        onTapEye = onTapEye,
                        onTapCheek = onTapCheek,
                        onTapMouth = onTapMouth,
                        onLongPressOrby = onLongPressOrby,
                        onTapAssistantCore = onTapAssistantCore
                    )
                }
            }

            if (inAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = inAlpha
                            scaleX = inScale
                            scaleY = inScale
                        },
                    contentAlignment = Alignment.Center
                ) {
                    PersonaVisualContent(
                        persona = to,
                        emotion = emotion,
                        accentColor = accentColor,
                        isListening = isListening,
                        isSpeaking = isSpeaking,
                        isThinking = isThinking,
                        speechAudioAmplitude = speechAudioAmplitude,
                        lookOffset = lookOffset,
                        orbSize = orbSize,
                        onTapHead = onTapHead,
                        onTapEye = onTapEye,
                        onTapCheek = onTapCheek,
                        onTapMouth = onTapMouth,
                        onLongPressOrby = onLongPressOrby,
                        onTapAssistantCore = onTapAssistantCore
                    )
                }
            }

            // Camada de brilho / onda energética durante o morph
            val flashPeak = sin(p * PI).toFloat().coerceIn(0f, 1f)
            val flashColor = when (to) {
                AssistantPersona.NEXUS -> OrbosCyan
                AssistantPersona.AURORA -> OrbosMagenta
                AssistantPersona.ORBY -> OrbosSky
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension * 0.48f

                if (from == AssistantPersona.ORBY && to == AssistantPersona.NEXUS) {
                    // Brilho central intenso + raios surgindo com o Nexus
                    val coreR = maxR * (0.18f + flashPeak * 0.65f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.95f * flashPeak),
                                flashColor.copy(alpha = 0.65f * flashPeak),
                                Color.Transparent
                            ),
                            center = center,
                            radius = coreR.coerceAtLeast(4f)
                        ),
                        radius = coreR,
                        center = center
                    )
                    for (rIdx in 0 until 8) {
                        val rad = Math.toRadians(rIdx * 45.0 + p * 60.0)
                        val rLen = maxR * (0.25f + flashPeak * 0.65f)
                        drawLine(
                            color = Color.White.copy(alpha = 0.72f * flashPeak),
                            start = center,
                            end = Offset(
                                center.x + (cos(rad) * rLen).toFloat(),
                                center.y + (sin(rad) * rLen).toFloat()
                            ),
                            strokeWidth = 3.5f * flashPeak,
                            cap = StrokeCap.Round
                        )
                    }
                } else {
                    // Onda luminosa expansiva (ex.: Nexus expandindo e virando Aurora)
                    val waveR = maxR * (0.35f + p * 0.75f)
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(flashColor, OrbosSky, OrbosIndigo, flashColor)
                        ),
                        radius = waveR,
                        center = center,
                        alpha = 0.75f * flashPeak,
                        style = Stroke(width = 8f + 10f * flashPeak)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                flashColor.copy(alpha = 0.35f * flashPeak),
                                Color.Transparent
                            ),
                            center = center,
                            radius = waveR
                        ),
                        radius = waveR,
                        center = center
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonaVisualContent(
    persona: AssistantPersona,
    emotion: RobotEmotion,
    accentColor: Color,
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    speechAudioAmplitude: Float,
    lookOffset: Offset,
    orbSize: Dp,
    onTapHead: () -> Unit,
    onTapEye: () -> Unit,
    onTapCheek: () -> Unit,
    onTapMouth: () -> Unit,
    onLongPressOrby: () -> Unit,
    onTapAssistantCore: () -> Unit
) {
    when (persona) {
        AssistantPersona.ORBY -> {
            RobotFaceCanvas(
                emotion = emotion,
                neonColor = accentColor,
                isSpeaking = isSpeaking,
                speechAudioAmplitude = speechAudioAmplitude,
                cameraLookOffset = lookOffset,
                onTapHead = onTapHead,
                onTapEye = onTapEye,
                onTapCheek = onTapCheek,
                onTapMouth = onTapMouth,
                onLongPress = onLongPressOrby
            )
        }
        AssistantPersona.NEXUS -> {
            NexusCoreVisualizer(
                isListening = isListening,
                isSpeaking = isSpeaking,
                isThinking = isThinking,
                speechAmplitude = speechAudioAmplitude,
                lookOffset = lookOffset,
                accentColor = accentColor,
                onClick = onTapAssistantCore,
                size = orbSize + 24.dp
            )
        }
        AssistantPersona.AURORA -> {
            OrbosAiOrb(
                isListening = isListening,
                isSpeaking = isSpeaking,
                speechAmplitude = speechAudioAmplitude,
                accentColor = OrbosMagenta,
                onClick = onTapAssistantCore,
                size = orbSize
            )
        }
    }
}
