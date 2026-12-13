package com.example.ui.components

import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.OrbosEmerald
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.vision.FaceSecurityStatus
import com.example.vision.JarvisFaceSecurityState
import java.util.Locale

private val JarvisAuthorizedGreen = Color(0xFF00FF78)
private val JarvisDeniedRedOrange = Color(0xFFFF4600)
private val JarvisScanningAmber = Color(0xFFFFD05A)

/**
 * Janela flutuante ORBOS de Reconhecimento Facial Local + Assistente estilo J.A.R.V.I.S.
 * Realiza toda a detecção e comparação facial 100% no dispositivo sem enviar fluxo contínuo de vídeo
 * para a nuvem; consulta o Gemini (nível gratuito) apenas no desbloqueio ou por comando explícito.
 */
@Composable
fun JarvisFaceSecurityWindow(
    securityState: JarvisFaceSecurityState,
    accentColor: Color,
    onPickReferencePhoto: () -> Unit,
    onCaptureCurrentCameraFace: () -> Unit,
    onUpdateUserName: (String) -> Unit,
    onUpdateTolerance: (Float) -> Unit,
    onToggleScanning: (Boolean) -> Unit,
    onLockSystem: () -> Unit,
    onSendJarvisCommand: (String) -> Unit,
    onClearReference: () -> Unit,
    onMinimize: () -> Unit,
    onClose: () -> Unit
) {
    var userNameDraft by remember(securityState.userName) { mutableStateOf(securityState.userName) }
    var commandDraft by remember { mutableStateOf("") }

    val statusColor = when {
        securityState.isUnlocked -> JarvisAuthorizedGreen
        securityState.status == FaceSecurityStatus.DENIED -> JarvisDeniedRedOrange
        securityState.isScanningActive -> JarvisScanningAmber
        else -> accentColor
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable { onMinimize() }
            .testTag("jarvis_security_window"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .heightIn(max = 660.dp)
                .liquidGlassSurface(cornerRadius = 26.dp, heavy = true)
                .clickable(enabled = false) {}
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Barra de título da janela
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = 0.18f))
                            .border(1.5.dp, statusColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (securityState.isUnlocked) Icons.Default.LockOpen else Icons.Default.Shield,
                            contentDescription = "Segurança Facial J.A.R.V.I.S.",
                            tint = statusColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "J.A.R.V.I.S. • Face ID Local",
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Verificação 100% no dispositivo • Gemini gratuito pontual",
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onMinimize, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Minimize, contentDescription = "Minimizar", tint = Color.White)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.White)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Tarja de status superior estilo J.A.R.V.I.S.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CyberBlack.copy(alpha = 0.85f))
                        .border(1.2.dp, statusColor.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                        .testTag("jarvis_status_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = securityState.statusBannerText,
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${securityState.confirmationHits}/${securityState.requiredFrames}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(statusColor.copy(alpha = 0.2f))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }

                // Visor da Câmera Local + HUD de Caixa Verde/Vermelha
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(CyberBlack)
                        .border(1.5.dp, statusColor.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                ) {
                    val liveBitmap = securityState.livePreviewBitmap
                    if (liveBitmap != null && !liveBitmap.isRecycled) {
                        Image(
                            bitmap = liveBitmap.asImageBitmap(),
                            contentDescription = "Visualização local da câmera",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Face,
                                contentDescription = null,
                                tint = accentColor.copy(alpha = 0.7f),
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = if (securityState.isScanningActive) {
                                    "Aguardando quadro da câmera..."
                                } else {
                                    "Toque em Escanear para iniciar a câmera local"
                                },
                                fontSize = 11.5.sp,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }
                    }

                    // Desenho do HUD (desenhar_hud) sobre o frame
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val boxes = securityState.detectedBoxes
                        val labelPaint = Paint().apply {
                            color = android.graphics.Color.rgb(15, 15, 15)
                            textSize = 30f
                            isAntiAlias = true
                            isFakeBoldText = true
                        }
                        boxes.forEach { box ->
                            val left = box.leftNorm * size.width
                            val top = box.topNorm * size.height
                            val right = box.rightNorm * size.width
                            val bottom = box.bottomNorm * size.height
                            val boxW = (right - left).coerceAtLeast(24f)
                            val boxH = (bottom - top).coerceAtLeast(24f)
                            val boxColor = if (box.authorized) JarvisAuthorizedGreen else JarvisDeniedRedOrange

                            drawRect(
                                color = boxColor,
                                topLeft = Offset(left, top),
                                size = Size(boxW, boxH),
                                style = Stroke(width = 4f)
                            )

                            val barH = 38f
                            val barTop = (top - barH).coerceAtLeast(0f)
                            drawRect(
                                color = boxColor,
                                topLeft = Offset(left, barTop),
                                size = Size(boxW.coerceAtLeast(210f), barH)
                            )
                            drawContext.canvas.nativeCanvas.drawText(
                                box.label,
                                left + 10f,
                                barTop + barH - 10f,
                                labelPaint
                            )
                        }
                    }

                    // Tag de processamento local no canto inferior esquerdo
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (securityState.isScanningActive) JarvisAuthorizedGreen else JarvisScanningAmber)
                        )
                        val distText = securityState.lastDistance?.let {
                            String.format(Locale.US, " • dist %.2f", it)
                        } ?: ""
                        Text(
                            text = "LOCAL${distText}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                // Controles principais: Escanear / Travar ('L')
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (securityState.isUnlocked) {
                        Button(
                            onClick = onLockSystem,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JarvisDeniedRedOrange,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("jarvis_lock_button")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Travar Sistema", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    } else {
                        Button(
                            onClick = { onToggleScanning(!securityState.isScanningActive) },
                            enabled = securityState.hasReferenceFace,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (securityState.isScanningActive) JarvisScanningAmber else accentColor,
                                contentColor = CyberBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("jarvis_scan_button")
                        ) {
                            Icon(Icons.Default.Face, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (securityState.isScanningActive) "Pausar Escaneamento" else "Iniciar Verificação",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // Card de Cadastro / Foto de Referência + Tolerância
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(CyberDarkSurface.copy(alpha = 0.78f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val refThumb = securityState.referencePortraitBitmap
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(
                                    1.2.dp,
                                    if (securityState.hasReferenceFace) OrbosEmerald else Color.White.copy(alpha = 0.25f),
                                    RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (refThumb != null && !refThumb.isRecycled) {
                                Image(
                                    bitmap = refThumb.asImageBitmap(),
                                    contentDescription = "Foto de referência salva",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Default.Face, contentDescription = null, tint = Color.White.copy(alpha = 0.55f))
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Usuário Autorizado (Referência Local)", fontSize = 10.5.sp, color = Color.White.copy(alpha = 0.75f))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CyberBlack.copy(alpha = 0.75f))
                                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    BasicTextField(
                                        value = userNameDraft,
                                        onValueChange = {
                                            userNameDraft = it
                                            onUpdateUserName(it)
                                        },
                                        singleLine = true,
                                        textStyle = TextStyle(color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                                        cursorBrush = SolidColor(accentColor),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (securityState.hasReferenceFace) {
                                    IconButton(
                                        onClick = onClearReference,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Remover referência facial",
                                            tint = JarvisDeniedRedOrange
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onPickReferencePhoto,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.12f)),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("jarvis_pick_photo_button")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Escolher Foto", fontSize = 11.sp, color = Color.White, maxLines = 1)
                        }

                        Button(
                            onClick = onCaptureCurrentCameraFace,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.12f)),
                            border = BorderStroke(1.dp, OrbosEmerald.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("jarvis_capture_camera_button")
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = OrbosEmerald, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Capturar Câmera", fontSize = 11.sp, color = Color.White, maxLines = 1)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = String.format(Locale.US, "Tolerância: %.2f", securityState.tolerance),
                            fontSize = 10.5.sp,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Text(
                            text = "Menor = mais rigoroso",
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.55f)
                        )
                    }
                    Slider(
                        value = securityState.tolerance,
                        onValueChange = onUpdateTolerance,
                        valueRange = 0.25f..0.75f,
                        colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor
                        )
                    )
                }

                // Painel de Resposta J.A.R.V.I.S. (Gemini Flash gratuito chamado só após desbloqueio/comando)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(CyberBlack.copy(alpha = 0.85f))
                        .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "[J.A.R.V.I.S.]",
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                        if (securityState.isQueryingGemini) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = accentColor
                            )
                            Text("Consultando Gemini Flash...", fontSize = 10.5.sp, color = accentColor)
                        }
                    }
                    Text(
                        text = securityState.jarvisResponseText,
                        fontSize = 12.5.sp,
                        color = Color.White,
                        lineHeight = 17.sp
                    )
                    securityState.lastErrorMessage?.takeIf { it.isNotBlank() }?.let { err ->
                        Text(
                            text = err,
                            fontSize = 11.sp,
                            color = JarvisDeniedRedOrange
                        )
                    }
                }
            }

            // Barra inferior: Mandar comando explícito ('M') — liberada somente quando desbloqueado
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = if (securityState.isUnlocked) 0.11f else 0.05f))
                    .border(
                        1.dp,
                        if (securityState.isUnlocked) JarvisAuthorizedGreen.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.16f),
                        RoundedCornerShape(18.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (commandDraft.isEmpty()) {
                        Text(
                            text = if (securityState.isUnlocked) {
                                "Mandar comando para o J.A.R.V.I.S...."
                            } else {
                                "Sistema bloqueado. Confirme seu rosto primeiro."
                            },
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.55f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = commandDraft,
                        onValueChange = { commandDraft = it },
                        enabled = securityState.isUnlocked && !securityState.isQueryingGemini,
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                        cursorBrush = SolidColor(JarvisAuthorizedGreen),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (securityState.isUnlocked && commandDraft.isNotBlank()) {
                                onSendJarvisCommand(commandDraft)
                                commandDraft = ""
                            }
                        }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("jarvis_command_input")
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (securityState.isUnlocked && commandDraft.isNotBlank()) {
                                JarvisAuthorizedGreen
                            } else {
                                Color.White.copy(alpha = 0.12f)
                            }
                        )
                        .clickable(enabled = securityState.isUnlocked && commandDraft.isNotBlank() && !securityState.isQueryingGemini) {
                            onSendJarvisCommand(commandDraft)
                            commandDraft = ""
                        }
                        .testTag("jarvis_send_command_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Mandar comando",
                        tint = if (securityState.isUnlocked && commandDraft.isNotBlank()) CyberBlack else Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
