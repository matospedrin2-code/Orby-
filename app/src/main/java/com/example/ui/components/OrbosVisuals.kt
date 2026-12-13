package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.OrbosCyan
import com.example.ui.theme.OrbosDeepBg
import com.example.ui.theme.OrbosEmerald
import com.example.ui.theme.OrbosIndigo
import com.example.ui.theme.OrbosIndigoGlow
import com.example.ui.theme.OrbosMagenta
import com.example.ui.theme.OrbosSky
import com.example.ui.theme.OrbosViolet
import com.example.ui.theme.SpaceGroteskFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Wallpaper Dinâmico Estilo Aurora / Mesh do ORBOS para destacar superfícies Liquid Glass.
 */
@Composable
fun AuroraWallpaper(
    modifier: Modifier = Modifier,
    accentColor: Color = OrbosSky
) {
    val infiniteTransition = rememberInfiniteTransition(label = "auroraWallpaper")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auroraPhase"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Fundo base radial profundo (#1E1B4B -> #090D16 -> #05060A)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(OrbosIndigoGlow.copy(alpha = 0.85f), Color(0xFF090D16), OrbosDeepBg),
                center = Offset(w * 0.22f, h * 0.18f),
                radius = maxOf(w, h) * 0.95f
            )
        )

        // Blob 1: Sky -> Indigo
        val b1Center = Offset(
            x = w * 0.14f + cos(phase) * (w * 0.08f),
            y = h * 0.12f + sin(phase) * (h * 0.06f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(OrbosSky.copy(alpha = 0.42f), OrbosIndigo.copy(alpha = 0.18f), Color.Transparent),
                center = b1Center,
                radius = minOf(w, h) * 0.58f
            ),
            radius = minOf(w, h) * 0.58f,
            center = b1Center
        )

        // Blob 2: Pink -> Violet
        val b2Center = Offset(
            x = w * 0.86f + sin(phase + 1.4f) * (w * 0.09f),
            y = h * 0.78f + cos(phase + 1.4f) * (h * 0.07f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(OrbosMagenta.copy(alpha = 0.36f), OrbosViolet.copy(alpha = 0.16f), Color.Transparent),
                center = b2Center,
                radius = minOf(w, h) * 0.60f
            ),
            radius = minOf(w, h) * 0.60f,
            center = b2Center
        )

        // Blob 3: Emerald -> Cyan / Accent
        val b3Center = Offset(
            x = w * 0.46f + cos(phase + 3.1f) * (w * 0.07f),
            y = h * 0.48f + sin(phase + 3.1f) * (h * 0.07f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(OrbosEmerald.copy(alpha = 0.24f), accentColor.copy(alpha = 0.12f), Color.Transparent),
                center = b3Center,
                radius = minOf(w, h) * 0.48f
            ),
            radius = minOf(w, h) * 0.48f,
            center = b3Center
        )
    }
}

/**
 * Helper Modifier para superfícies Liquid Glass translúcidas com borda especular.
 */
fun Modifier.liquidGlassSurface(
    cornerRadius: Dp = 24.dp,
    heavy: Boolean = false
): Modifier {
    val bgBrush = if (heavy) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xD8181C2C),
                Color(0xE80E111C)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0x2AFFFFFF),
                Color(0x10FFFFFF),
                Color(0x1CFFFFFF)
            )
        )
    }
    return this
        .clip(RoundedCornerShape(cornerRadius))
        .background(bgBrush)
        .border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(GlassHighlight, GlassBorder, Color(0x18FFFFFF))
            ),
            shape = RoundedCornerShape(cornerRadius)
        )
}

/**
 * Barra Superior do ORBOS com Relógio, Badges, Clima e Gatilho do Painel Liquid Glass.
 */
@Composable
fun OrbosStatusHeader(
    batteryPercentage: Int,
    isCharging: Boolean,
    isWifiConnected: Boolean,
    isAirplaneMode: Boolean,
    weatherSummary: String,
    accentColor: Color,
    assistantName: String = "ORBY",
    assistantBadgeColor: Color = OrbosSky,
    onAssistantBadgeClick: (() -> Unit)? = null,
    onOpenControlCenter: () -> Unit,
    onWeatherTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clockStr = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Lado Esquerdo: Relógio + Nome do Assistente Ativo (ORBY / NEXUS / AURORA) + Clima rápido
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = clockStr,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(assistantBadgeColor.copy(alpha = 0.22f))
                        .border(1.dp, assistantBadgeColor.copy(alpha = 0.48f), RoundedCornerShape(50))
                        .then(
                            if (onAssistantBadgeClick != null) Modifier.clickable { onAssistantBadgeClick() } else Modifier
                        )
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                        .testTag("top_assistant_name_badge")
                ) {
                    AnimatedContent(
                        targetState = assistantName,
                        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                        label = "assistantBadgeAnim"
                    ) { targetName ->
                        Text(
                            text = targetName,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = SpaceGroteskFontFamily,
                            letterSpacing = 1.sp
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(50))
                        .clickable { onWeatherTap() }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("weather_pill_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.WbSunny,
                        contentDescription = "Clima",
                        tint = NeonAmber,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = weatherSummary,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Lado Direito: Pílula de Conectividade & Control Center
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(50))
                    .clickable { onOpenControlCenter() }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("open_control_center_button")
            ) {
                if (isAirplaneMode) {
                    Icon(
                        imageVector = Icons.Default.AirplanemodeActive,
                        contentDescription = "Modo Avião",
                        tint = NeonAmber,
                        modifier = Modifier.size(13.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (isWifiConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                        contentDescription = if (isWifiConnected) "Wi-Fi Conectado" else "Sem Internet",
                        tint = if (isWifiConnected) Color.White else Color.Gray,
                        modifier = Modifier.size(13.dp)
                    )
                    Icon(
                        imageVector = Icons.Default.SignalCellularAlt,
                        contentDescription = "Sinal",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = "$batteryPercentage%",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    imageVector = if (isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                    contentDescription = "Bateria",
                    tint = if (isCharging) accentColor else OrbosEmerald,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        // Alça visual para puxar o Painel de Controle Liquid Glass
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .width(44.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.32f))
                .clickable { onOpenControlCenter() }
                .testTag("pull_control_center_handle")
        )
    }
}

/**
 * Orbe Central Liquid Glass do ORBOS com anel cônico giratório e 5 barras de waveform reativas à voz.
 */
@Composable
fun OrbosAiOrb(
    isListening: Boolean,
    isSpeaking: Boolean,
    speechAmplitude: Float,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 176.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orbSpin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isListening || isSpeaking) 2200 else 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbSpinAngle"
    )
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbWavePhase"
    )

    val coreSize by animateDpAsState(
        targetValue = if (isListening || isSpeaking) size * 0.80f else size * 0.74f,
        animationSpec = spring(dampingRatio = 0.65f),
        label = "orbCoreSize"
    )

    Box(
        modifier = modifier
            .size(size)
            .clickable { onClick() }
            .testTag("orbos_ai_orb"),
        contentAlignment = Alignment.Center
    ) {
        // Halo externo giratório cônico
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .rotate(spinAngle)
        ) {
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        OrbosSky,
                        OrbosIndigo,
                        OrbosMagenta,
                        OrbosCyan,
                        accentColor,
                        OrbosSky
                    )
                ),
                radius = this.size.minDimension * 0.44f,
                style = Stroke(width = 16f, cap = StrokeCap.Round)
            )
        }

        // Núcleo Liquid Glass
        Box(
            modifier = Modifier
                .size(coreSize)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.34f),
                            accentColor.copy(alpha = 0.22f),
                            Color(0xD00F172A)
                        )
                    )
                )
                .border(
                    width = 1.5.dp,
                    color = if (isListening) Color(0xFF7DD3FC) else Color.White.copy(alpha = 0.45f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeLevel = when {
                    isSpeaking -> (0.4f + speechAmplitude * 0.8f).coerceIn(0.3f, 1.0f)
                    isListening -> 0.85f
                    else -> 0.25f
                }
                for (i in 0 until 5) {
                    val osc = (sin(wavePhase + i * 0.9f) + 1f) * 0.5f
                    val barHeight = (12f + osc * 34f * activeLevel).dp
                    Box(
                        modifier = Modifier
                            .width(4.5.dp)
                            .height(barHeight)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                    )
                }
            }
        }
    }
}
