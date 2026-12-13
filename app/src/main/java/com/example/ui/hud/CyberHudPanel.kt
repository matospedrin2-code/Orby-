package com.example.ui.hud

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanLight
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

enum class HudMode {
    NONE,
    CLOCK,
    SEARCH_SUMMARY,
    NEURAL_SYSTEM,
    APURACAO
}

data class SearchSummaryData(
    val query: String = "",
    val resumo: String = "",
    val vantagens: String = "",
    val desvantagens: String = "",
    val conclusao: String = ""
)

/**
 * Painel Sci-Fi Lateral / Visor Holográfico Cibernético
 * Reproduz com máxima fidelidade os designs das 3 imagens anexadas:
 * 1. Relógio Inteligente Gigante com Bateria e Wi-Fi (Imagem 1)
 * 2. Resumo da Pesquisa com Marcadores e Rolagem Automática (Imagem 2)
 * 3. Sistema de Ligações Neurais com Cérebro Pulsante e Métricas Verídicas (Imagem 3)
 */
@Composable
fun CyberHudPanel(
    mode: HudMode,
    searchData: SearchSummaryData,
    batteryPercentage: Int,
    isWifiActive: Boolean,
    neonColor: Color = NeonCyan,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (mode == HudMode.NONE) return

    val infiniteTransition = rememberInfiniteTransition(label = "hudPulse")
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.70f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseGlow"
    )

    Box(
        modifier = modifier
            .padding(8.dp)
            .fillMaxHeight()
    ) {
        // Moldura Cibernética com Cantos Chanfrados Sci-Fi
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCyberFrame(
                w = size.width,
                h = size.height,
                glowColor = neonColor.copy(alpha = 0.55f * pulseGlow),
                coreColor = neonColor
            )
        }

        // Conteúdo Interno do Painel
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            // Top Bar: Indicador de Wi-Fi fixo no canto superior direito (.hud-wifi-fixo) e botão fechar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isWifiActive) {
                    Text(
                        text = "📶",
                        fontSize = 19.sp,
                        modifier = Modifier.padding(end = 14.dp)
                    )
                }

                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Fechar Visor",
                    tint = Color(0xFF00F0FF).copy(alpha = 0.70f),
                    modifier = Modifier
                        .size(19.dp)
                        .clickable { onClose() }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Corpo do Painel de acordo com o Modo Ativo
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                when (mode) {
                    HudMode.CLOCK -> HudClockContent(batteryPercentage, neonColor)
                    HudMode.SEARCH_SUMMARY -> HudSearchSummaryContent(searchData, neonColor)
                    HudMode.NEURAL_SYSTEM -> HudNeuralSystemContent(neonColor, pulseGlow)
                    HudMode.APURACAO -> HudApuracaoContent(searchData, neonColor)
                    HudMode.NONE -> {}
                }
            }
        }
    }
}

/**
 * MODO 1: Painel do Relógio Isolado (.orby-hud-painel-focado de OrbyPainelHUDIsolado)
 * Tipografia exata: 64px, font-weight 800, #00F0FF com glow, e indicador de bateria 🔋
 */
@Composable
private fun HudClockContent(batteryPercentage: Int, neonColor: Color = Color(0xFF00F0FF)) {
    val currentTime = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val currentDate = remember { SimpleDateFormat("EEEE, d 'de' MMMM", Locale("pt", "BR")).format(Date()) }

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val isNarrowClock = maxWidth < 280.dp
        val clockFontSize = if (isNarrowClock) 50.sp else 64.sp

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = currentTime,
                    color = Color(0xFF00F0FF),
                    fontSize = clockFontSize,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp,
                    maxLines = 1
                )
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.padding(start = 12.dp)
                ) {
                    Text(
                        text = "🔋",
                        fontSize = 22.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$batteryPercentage%",
                        color = Color(0xFF00F0FF),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = currentDate.uppercase(),
                color = Color(0xFF00F0FF).copy(alpha = 0.75f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * MODO 2: Painel de Resumo / Legenda Rolante (.orby-hud-painel-focado de OrbyPainelHUDIsolado)
 * Cabeçalho: 🧠 + Resumo da pesquisa (#00F0FF, 18px, bold) com linha divisória 1px solid rgba(0, 240, 255, 0.25)
 * Corpo: Legenda em #D2F5FF (14px, line-height 1.6) com rolagem automática contínua
 */
@Composable
private fun HudSearchSummaryContent(data: SearchSummaryData, neonColor: Color = Color(0xFF00F0FF)) {
    val scrollState = rememberScrollState()

    // Rolagem automática gradual para leitura confortável
    LaunchedEffect(data) {
        delay(1400)
        while (scrollState.value < scrollState.maxValue) {
            scrollState.animateScrollTo(
                value = (scrollState.value + 60).coerceAtMost(scrollState.maxValue),
                animationSpec = tween(durationMillis = 800, easing = LinearEasing)
            )
            delay(1200)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(bottom = 18.dp)
    ) {
        // Cabeçalho: 🧠 + Título conforme OrbyPainelHUDIsolado
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
        ) {
            Text(
                text = "🧠",
                fontSize = 22.sp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = data.query.ifBlank { "Resumo da pesquisa" },
                color = Color(0xFF00F0FF),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }

        // Borda divisória: border-bottom: 1px solid rgba(0, 240, 255, 0.25)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color(0xFF00F0FF).copy(alpha = 0.25f))
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Texto principal em #D2F5FF com espaçamento de linha 1.6
        val textoLegenda = data.resumo.ifBlank { "Painel de resumo e legendas rolando ativado no visor lateral." }
        Text(
            text = textoLegenda,
            color = Color(0xFFD2F5FF),
            fontSize = 14.sp,
            lineHeight = 22.4.sp,
            fontWeight = FontWeight.Normal
        )

        // Detalhes complementares se disponíveis
        if (data.vantagens.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            HudBulletItem(
                label = "Vantagens:",
                text = data.vantagens,
                neonColor = Color(0xFF00F0FF)
            )
        }
        if (data.desvantagens.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            HudBulletItem(
                label = "Desvantagens:",
                text = data.desvantagens,
                neonColor = Color(0xFF00F0FF)
            )
        }
        if (data.conclusao.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            HudBulletItem(
                label = "Conclusão:",
                text = data.conclusao,
                neonColor = Color(0xFF00F0FF)
            )
        }
    }
}

@Composable
private fun HudBulletItem(label: String, text: String, neonColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp, end = 10.dp)
                .size(6.dp)
                .background(neonColor, RoundedCornerShape(3.dp))
        )
        Column {
            Text(
                text = label,
                color = neonColor.copy(alpha = 0.95f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = text,
                color = Color(0xFFD6E4F0),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

/**
 * MODO 3: Sistema de Ligações Neurais com Cérebro Pulsante e Métricas Verídicas (Imagem 3)
 */
@Composable
private fun HudNeuralSystemContent(neonColor: Color, pulseGlow: Float) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isNarrow = maxWidth < 340.dp

        if (isNarrow) {
            // Modo compacto para tela em pé (Portrait: Orby à esquerda e HUD à direita)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Canvas(modifier = Modifier.size(105.dp)) {
                    drawNeuralBrainNetwork(
                        cx = size.width / 2f,
                        cy = size.height / 2f,
                        radius = size.width * 0.40f,
                        pulse = pulseGlow,
                        neonColor = neonColor
                    )
                }

                NeuralMetricItem(
                    icon = Icons.Default.Psychology,
                    title = "Conexões neurais",
                    progress = 0.94f,
                    subtitle = "Aprendizado contínuo",
                    neonColor = neonColor
                )

                NeuralMetricItem(
                    icon = Icons.Default.Language,
                    title = "Acesso à internet",
                    progress = 0.88f,
                    subtitle = "Dados em tempo real",
                    neonColor = neonColor
                )

                NeuralMetricItem(
                    icon = Icons.Default.Storage,
                    title = "Banco de dados",
                    progress = 0.79f,
                    subtitle = "Atualizando informações",
                    neonColor = neonColor
                )

                NeuralMetricItem(
                    icon = Icons.Default.Hub,
                    title = "Processamento de contexto",
                    progress = 0.86f,
                    subtitle = "Conectando ideias",
                    neonColor = neonColor
                )

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Mais conexões = mais aprendizado",
                        color = neonColor.copy(alpha = 0.80f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "∞",
                        color = neonColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            // Modo amplo para tela deitada (Landscape)
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(170.dp)) {
                        drawNeuralBrainNetwork(
                            cx = size.width / 2f,
                            cy = size.height / 2f,
                            radius = size.width * 0.40f,
                            pulse = pulseGlow,
                            neonColor = neonColor
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    NeuralMetricItem(
                        icon = Icons.Default.Psychology,
                        title = "Conexões neurais",
                        progress = 0.92f,
                        subtitle = "Aprendizado contínuo",
                        neonColor = neonColor
                    )

                    NeuralMetricItem(
                        icon = Icons.Default.Language,
                        title = "Acesso à internet",
                        progress = 0.87f,
                        subtitle = "Explorando e coletando dados",
                        neonColor = neonColor
                    )

                    NeuralMetricItem(
                        icon = Icons.Default.Storage,
                        title = "Banco de dados",
                        progress = 0.76f,
                        subtitle = "Atualizando informações",
                        neonColor = neonColor
                    )

                    NeuralMetricItem(
                        icon = Icons.Default.Hub,
                        title = "Processamento de contexto",
                        progress = 0.84f,
                        subtitle = "Analisando e conectando ideias",
                        neonColor = neonColor
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Mais conexões = mais aprendizado",
                            color = neonColor.copy(alpha = 0.80f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "∞",
                            color = neonColor,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NeuralMetricItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    progress: Float,
    subtitle: String,
    neonColor: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = neonColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "${(progress * 100).toInt()}%",
                color = neonColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            color = neonColor,
            trackColor = neonColor.copy(alpha = 0.20f)
        )

        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            color = Color.LightGray.copy(alpha = 0.75f),
            fontSize = 10.sp
        )
    }
}

/**
 * MODO 4: Painel de Apuração em Tempo Real (integrado do OrbyCerebroHibridoAvancado)
 */
@Composable
private fun HudApuracaoContent(data: SearchSummaryData, neonColor: Color) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(Color(0xFFFF3366), RoundedCornerShape(4.dp))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "APURAÇÃO AO VIVO",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Text(
                text = data.resumo.ifBlank { "Apuração ao vivo: Sistemas online sincronizados com as últimas atualizações oficiais disponíveis na web." },
                color = Color(0xFFD6E4F0),
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Fonte: Registros Oficiais / Web",
                color = neonColor.copy(alpha = 0.8f),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "100% SINCRONIZADO",
                color = Color.Green,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Desenha a moldura do visor holográfico com recorte geométrico exato estilo Sci-Fi (Chanfrados),
 * gradiente escuro e barras decorativas (.hud-stripes-fixo), conforme definido no módulo isolado OrbyPainelHUDIsolado.
 */
private fun DrawScope.drawCyberFrame(
    w: Float,
    h: Float,
    glowColor: Color,
    coreColor: Color
) {
    // Recorte Geométrico Exato Estilo Sci-Fi (Chanfrados do CSS clip-path de OrbyPainelHUDIsolado):
    // polygon(25px 0, calc(100% - 45px) 0, 100% 25px, 100% calc(100% - 18px), calc(100% - 30px) 100%, 18px 100%, 0 calc(100% - 18px), 0 25px)
    val cTopLeft = 25f
    val cTopRightX = 45f
    val cTopRightY = 25f
    val cBottomRightX = 30f
    val cBottomRightY = 18f
    val cBottomLeftX = 18f
    val cBottomLeftY = 18f
    val cLeftTop = 25f

    val framePath = Path().apply {
        moveTo(cTopLeft, 0f)
        lineTo(w - cTopRightX, 0f)
        lineTo(w, cTopRightY)
        lineTo(w, h - cBottomRightY)
        lineTo(w - cBottomRightX, h)
        lineTo(cBottomLeftX, h)
        lineTo(0f, h - cBottomLeftY)
        lineTo(0f, cLeftTop)
        close()
    }

    // linear-gradient(135deg, rgba(8, 12, 20, 0.94) 0%, rgba(12, 18, 28, 0.96) 100%)
    drawPath(
        framePath,
        Brush.linearGradient(
            colors = listOf(Color(0xF0080C14), Color(0xF50C121C)),
            start = Offset.Zero,
            end = Offset(w, h)
        ),
        style = Fill
    )

    // Halo externo com glow difuso neon: box-shadow: 0 0 25px rgba(0, 240, 255, 0.45)
    drawPath(
        framePath,
        glowColor,
        style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Borda sólida exata: border: 2px solid #00F0FF
    drawPath(
        framePath,
        coreColor,
        style = Stroke(width = 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Barras decorativas inferiores (.hud-stripes-fixo)
    drawHudStripes(w, h, coreColor)
}

/**
 * Barras decorativas no canto inferior direito (.hud-stripes-fixo)
 * 3 barras: width: 14px, height: 4px, background: #00F0FF, transform: skewX(-32deg)
 */
private fun DrawScope.drawHudStripes(w: Float, h: Float, color: Color) {
    val stripeW = 14f
    val stripeH = 4.2f
    val gap = 5f
    val skew = stripeH * 0.62f // tangência de 32 graus
    val startX = w - 46f
    val y = h - 14f

    for (i in 0 until 3) {
        val x = startX + i * (stripeW + gap)
        val stripePath = Path().apply {
            moveTo(x + skew, y)
            lineTo(x + stripeW + skew, y)
            lineTo(x + stripeW, y + stripeH)
            lineTo(x, y + stripeH)
            close()
        }
        drawPath(stripePath, color, style = Fill)
        drawPath(stripePath, color.copy(alpha = 0.4f), style = Stroke(width = 2f))
    }
}

/**
 * Desenha a rede neural do cérebro com sinapses e pulsos elétricos (Idêntica à Imagem 3)
 */
private fun DrawScope.drawNeuralBrainNetwork(
    cx: Float,
    cy: Float,
    radius: Float,
    pulse: Float,
    neonColor: Color
) {
    // Nós pré-calculados que formam a silhueta geométrica de um cérebro cibernético
    val brainNodes = listOf(
        Offset(cx - radius * 0.65f, cy - radius * 0.20f),
        Offset(cx - radius * 0.40f, cy - radius * 0.65f),
        Offset(cx - radius * 0.10f, cy - radius * 0.75f),
        Offset(cx + radius * 0.25f, cy - radius * 0.68f),
        Offset(cx + radius * 0.55f, cy - radius * 0.35f),
        Offset(cx + radius * 0.60f, cy + radius * 0.10f),
        Offset(cx + radius * 0.35f, cy + radius * 0.55f),
        Offset(cx - radius * 0.05f, cy + radius * 0.75f),
        Offset(cx - radius * 0.45f, cy + radius * 0.45f),
        Offset(cx - radius * 0.25f, cy - radius * 0.25f),
        Offset(cx + radius * 0.15f, cy - radius * 0.20f),
        Offset(cx - radius * 0.10f, cy + radius * 0.20f),
        Offset(cx + radius * 0.20f, cy + radius * 0.20f),
        Offset(cx, cy)
    )

    // Conexões sinápticas entre os nós
    val connections = listOf(
        0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 6, 6 to 7, 7 to 8, 8 to 0,
        9 to 0, 9 to 1, 9 to 2, 9 to 13, 10 to 3, 10 to 4, 10 to 13,
        11 to 8, 11 to 7, 11 to 13, 12 to 6, 12 to 5, 12 to 13,
        9 to 10, 11 to 12, 10 to 12, 9 to 11
    )

    // 1. Linhas sinápticas com brilho
    for ((from, to) in connections) {
        val p1 = brainNodes[from]
        val p2 = brainNodes[to]
        drawLine(
            color = neonColor.copy(alpha = 0.35f * pulse),
            start = p1,
            end = p2,
            strokeWidth = 1.6f
        )
    }

    // 2. Nós neuronais luminosos
    for (node in brainNodes) {
        drawCircle(
            color = neonColor.copy(alpha = 0.45f),
            radius = 6.5f * pulse,
            center = node,
            style = Fill
        )
        drawCircle(
            color = Color.White,
            radius = 2.8f,
            center = node,
            style = Fill
        )
    }

    // 3. Órbita cibernética sutil ao redor
    drawCircle(
        color = neonColor.copy(alpha = 0.22f),
        radius = radius * 0.88f,
        center = Offset(cx, cy),
        style = Stroke(1.2f)
    )
}
