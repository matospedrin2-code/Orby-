package com.example.ui.face

import android.graphics.Paint
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import com.example.model.RobotEmotion
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanLight
import com.example.ui.theme.NeonPink
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RobotFaceCanvas(
    emotion: RobotEmotion,
    modifier: Modifier = Modifier,
    neonColor: Color = NeonCyan,
    isSpeaking: Boolean = false,
    speechAudioAmplitude: Float = 0f,
    cameraLookOffset: Offset = Offset.Zero,
    onTapHead: () -> Unit = {},
    onTapEye: () -> Unit = {},
    onTapCheek: () -> Unit = {},
    onTapMouth: () -> Unit = {},
    onLongPress: () -> Unit = {}
) {
    // Saccadic eye tracking and micro-movements (RoboEyes framework)
    var lookTargetX by remember { mutableFloatStateOf(0f) }
    var lookTargetY by remember { mutableFloatStateOf(0f) }

    // Natural blink cycle
    var isBlinking by remember { mutableStateOf(false) }

    val isSleep = emotion == RobotEmotion.SLEEPING ||
            emotion == RobotEmotion.PEACEFUL_SLEEP ||
            emotion == RobotEmotion.DEEP_SLEEP ||
            emotion == RobotEmotion.FUNNY_SLEEP

    val isTrackingHumanFace = cameraLookOffset != Offset.Zero &&
            (kotlin.math.abs(cameraLookOffset.x) > 0.5f || kotlin.math.abs(cameraLookOffset.y) > 0.5f)

    val effectiveLookX = if (isTrackingHumanFace) {
        (cameraLookOffset.x + lookTargetX * 0.15f).coerceIn(-42f, 42f)
    } else {
        (lookTargetX + cameraLookOffset.x).coerceIn(-30f, 30f)
    }

    val effectiveLookY = if (isTrackingHumanFace) {
        (cameraLookOffset.y + lookTargetY * 0.15f).coerceIn(-28f, 28f)
    } else {
        (lookTargetY + cameraLookOffset.y).coerceIn(-20f, 20f)
    }

    // Smooth interpolated RoboEyes gaze (spring-like fluid eye movement)
    val animLookX by animateFloatAsState(
        targetValue = effectiveLookX,
        animationSpec = spring(
            dampingRatio = 0.76f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "animLookX"
    )
    val animLookY by animateFloatAsState(
        targetValue = effectiveLookY,
        animationSpec = spring(
            dampingRatio = 0.76f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "animLookY"
    )

    // Smooth organic RoboEyes squashing blink
    val blinkScaleY by animateFloatAsState(
        targetValue = if (isBlinking) 0.08f else 1.0f,
        animationSpec = spring(
            dampingRatio = 0.90f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "blinkScaleY"
    )

    // Continuous autonomous micro-glances (RoboEyes autonomous idle animation)
    LaunchedEffect(emotion, isTrackingHumanFace) {
        if (!isSleep) {
            while (true) {
                delay((1800..4200).random().toLong())
                if (isTrackingHumanFace) {
                    // Micro-fixações sutis e vivas enquanto olha fixamente nos olhos do humano
                    lookTargetX = listOf(-2.5f, 2.5f, 0f, -1.8f, 1.8f).random()
                    lookTargetY = listOf(-1.5f, 1.5f, 0f).random()
                    delay((800..1800).random().toLong())
                    lookTargetX = 0f
                    lookTargetY = 0f
                } else {
                    // Varredura autônoma curiosa pelo ambiente quando não há humano em foco
                    val randomGlance = listOf(
                        0f to 0f,
                        -15f to 0f,
                        15f to 0f,
                        -10f to -7f,
                        10f to -7f,
                        0f to 6f
                    ).random()
                    lookTargetX = randomGlance.first
                    lookTargetY = randomGlance.second
                    delay((1200..2600).random().toLong())
                    lookTargetX = 0f
                    lookTargetY = 0f
                }
            }
        } else {
            lookTargetX = 0f
            lookTargetY = 0f
        }
    }

    // Natural blink cycle with occasional authentic double-blinks
    LaunchedEffect(emotion) {
        if (!isSleep) {
            while (true) {
                delay((2600..4600).random().toLong())
                isBlinking = true
                delay(120)
                isBlinking = false
                // Double blink occasionally (RoboEyes feature)
                if ((1..4).random() == 1) {
                    delay(110)
                    isBlinking = true
                    delay(110)
                    isBlinking = false
                }
            }
        } else {
            isBlinking = false
        }
    }

    // Floating breathing animation
    val infiniteTransition = rememberInfiniteTransition(label = "robot_idle_anim")
    val breathOffsetY by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    // Animated glow pulse
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )

    // Sincronização acústica labial de alta fidelidade: segue rigorosamente a sonoridade das palavras, sílabas e pausas da frase!
    val mouthSpeakOpenFraction by animateFloatAsState(
        targetValue = if (isSpeaking) speechAudioAmplitude else 0f,
        animationSpec = tween(durationMillis = 35, easing = LinearEasing),
        label = "mouthSpeakOpenFraction"
    )

    // Spiral rotation for dizzy
    val spiralAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spiralAngle"
    )

    // Floating particles (Zs / hearts / sweat)
    val floatAnim by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "floatAnim"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { offset ->
                        val h = size.height
                        val w = size.width
                        when {
                            offset.y < h * 0.35f -> onTapHead()
                            offset.y > h * 0.65f -> onTapMouth()
                            offset.x < w * 0.35f || offset.x > w * 0.65f -> onTapCheek()
                            else -> onTapEye()
                        }
                    },
                    onLongPress = { onLongPress() }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Proportions adapt smoothly whether Portrait or Landscape!
            val scaleBase = minOf(w, h)
            val cx = w / 2f
            val cy = (h / 2f) + breathOffsetY

            // Responsive dimensions matching RoboEyes sprite proportion
            val eyeWidth = scaleBase * 0.28f
            val eyeHeight = scaleBase * 0.24f
            val eyeSpacing = scaleBase * 0.22f
            val eyeY = cy - scaleBase * 0.08f

            val leftEyeCenter = Offset(cx - eyeSpacing + animLookX, eyeY + animLookY)
            val rightEyeCenter = Offset(cx + eyeSpacing + animLookX, eyeY + animLookY)

            // Neon colors
            val coreColor = NeonCyanLight
            val glowColor = neonColor.copy(alpha = 0.35f * glowPulse)
            val deepGlowColor = neonColor.copy(alpha = 0.15f * glowPulse)
            val blushColor = NeonPink.copy(alpha = 0.85f)

            // Outer cyber visor border glow (ambient halo around face)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(deepGlowColor, Color.Transparent),
                    center = Offset(cx, cy),
                    radius = scaleBase * 0.65f
                ),
                center = Offset(cx, cy),
                radius = scaleBase * 0.65f
            )

            // Draw Expressions (RoboEyes system)
            drawRobotEyes(
                emotion = emotion,
                isBlinking = isBlinking || blinkScaleY < 0.22f,
                leftCenter = leftEyeCenter,
                rightCenter = rightEyeCenter,
                width = eyeWidth,
                height = eyeHeight * blinkScaleY.coerceAtLeast(0.12f),
                spiralAngle = spiralAngle,
                coreColor = coreColor,
                glowColor = glowColor,
                neonColor = neonColor
            )

            // Boca com posição vertical estritamente FIXA, ancorada sem subir para os olhos quando fala
            val fixedMouthY = (h / 2f) + scaleBase * 0.18f
            val mouthCenter = Offset(cx + animLookX * 0.5f, fixedMouthY)
            val mouthWidth = scaleBase * 0.28f

            drawRobotMouth(
                emotion = emotion,
                center = mouthCenter,
                width = mouthWidth,
                isSpeaking = isSpeaking,
                speakOpenFraction = if (isSpeaking) mouthSpeakOpenFraction else 0f,
                coreColor = coreColor,
                glowColor = glowColor,
                neonColor = neonColor
            )

            drawRobotAccessories(
                emotion = emotion,
                cx = cx,
                cy = cy,
                w = w,
                h = h,
                leftEyeCenter = leftEyeCenter,
                rightEyeCenter = rightEyeCenter,
                blushColor = blushColor,
                coreColor = coreColor,
                glowColor = glowColor,
                neonColor = neonColor,
                floatProgress = floatAnim
            )
        }
    }
}

// -------------------------------------------------------------
// EYE RENDERING
// -------------------------------------------------------------
private fun DrawScope.drawRobotEyes(
    emotion: RobotEmotion,
    isBlinking: Boolean,
    leftCenter: Offset,
    rightCenter: Offset,
    width: Float,
    height: Float,
    spiralAngle: Float,
    coreColor: Color,
    glowColor: Color,
    neonColor: Color
) {
    if (isBlinking) {
        drawBlinkEyes(leftCenter, rightCenter, width, height, coreColor, glowColor)
        return
    }

    when (emotion) {
        // Closed smiling upward arcs (^ ^)
        RobotEmotion.VERY_HAPPY, RobotEmotion.GREETING_HAPPY,
        RobotEmotion.HAPPY_EMBARRASSED, RobotEmotion.CONTENT -> {
            drawSmilingArcEye(leftCenter, width, height, coreColor, glowColor)
            drawSmilingArcEye(rightCenter, width, height, coreColor, glowColor)
        }

        // Playful wink (one eye smiling arc, one eye normal looking at user)
        RobotEmotion.PLAYFUL -> {
            drawSmilingArcEye(leftCenter, width, height, coreColor, glowColor)
            drawNormalEye(rightCenter, width, height * 0.9f, coreColor, glowColor, neonColor)
        }

        // Confused / Dúvida (asymmetric quizzical eyes)
        RobotEmotion.CONFUSED -> {
            drawNormalEye(leftCenter, width * 1.05f, height * 1.05f, coreColor, glowColor, neonColor)
            drawHalfClosedEye(rightCenter, width * 0.9f, height * 0.65f, coreColor, glowColor, neonColor)
        }

        // Sleeping smooth lines
        RobotEmotion.SLEEPING, RobotEmotion.PEACEFUL_SLEEP,
        RobotEmotion.DEEP_SLEEP, RobotEmotion.FUNNY_SLEEP, RobotEmotion.EMBARRASSED -> {
            drawSleepingLineEye(leftCenter, width, coreColor, glowColor)
            drawSleepingLineEye(rightCenter, width, coreColor, glowColor)
        }

        // Heart Eyes
        RobotEmotion.ENCHANTED -> {
            drawHeartEye(leftCenter, width * 0.85f, coreColor, glowColor)
            drawHeartEye(rightCenter, width * 0.85f, coreColor, glowColor)
        }

        // Angry slanted eyes
        RobotEmotion.ANGRY, RobotEmotion.DETERMINED -> {
            drawAngryEye(leftCenter, width, height, isLeft = true, coreColor, glowColor, neonColor)
            drawAngryEye(rightCenter, width, height, isLeft = false, coreColor, glowColor, neonColor)
        }

        // Sad drooped eyes
        RobotEmotion.SAD, RobotEmotion.CRYING, RobotEmotion.DISTRESSED,
        RobotEmotion.SAD_WORRIED, RobotEmotion.DISCOURAGED -> {
            drawSadEye(leftCenter, width, height, isLeft = true, coreColor, glowColor, neonColor)
            drawSadEye(rightCenter, width, height, isLeft = false, coreColor, glowColor, neonColor)
        }

        // Squeezed sharp eyes (> <)
        RobotEmotion.STRAINING, RobotEmotion.LAUGHING_HARD, RobotEmotion.CRYING_HARD -> {
            drawSqueezedEye(leftCenter, width, height, isLeft = true, coreColor, glowColor)
            drawSqueezedEye(rightCenter, width, height, isLeft = false, coreColor, glowColor)
        }

        // Spiral dizzy eyes (@ @)
        RobotEmotion.DIZZY, RobotEmotion.DAZED -> {
            drawSpiralEye(leftCenter, width * 0.45f, spiralAngle, coreColor, glowColor)
            drawSpiralEye(rightCenter, width * 0.45f, -spiralAngle, coreColor, glowColor)
        }

        // Tired / Half-closed eyes
        RobotEmotion.TIRED, RobotEmotion.FRUSTRATED -> {
            drawHalfClosedEye(leftCenter, width, height, coreColor, glowColor, neonColor)
            drawHalfClosedEye(rightCenter, width, height, coreColor, glowColor, neonColor)
        }

        // Asymmetric skeptics (one eye wider / squinted)
        RobotEmotion.SKEPTICAL, RobotEmotion.SKEPTICAL_LOOK, RobotEmotion.CONFUSED_SURPRISE,
        RobotEmotion.UNDECIDED, RobotEmotion.PERPLEXED -> {
            drawNormalEye(leftCenter, width * 0.95f, height * 0.95f, coreColor, glowColor, neonColor)
            drawHalfClosedEye(rightCenter, width * 0.95f, height * 0.7f, coreColor, glowColor, neonColor)
        }

        // Surprised / Scared (extra wide open rounded eyes)
        RobotEmotion.SURPRISED, RobotEmotion.SCARED, RobotEmotion.HAPPY_SURPRISE -> {
            drawWideSurprisedEye(leftCenter, width * 1.05f, height * 1.05f, coreColor, glowColor, neonColor)
            drawWideSurprisedEye(rightCenter, width * 1.05f, height * 1.05f, coreColor, glowColor, neonColor)
        }

        // Default: Normal rounded rectangle eyes (RoboEyes)
        else -> {
            drawNormalEye(leftCenter, width, height, coreColor, glowColor, neonColor)
            drawNormalEye(rightCenter, width, height, coreColor, glowColor, neonColor)
        }
    }
}

private fun DrawScope.drawNormalEye(
    center: Offset,
    w: Float,
    h: Float,
    coreColor: Color,
    glowColor: Color,
    neonColor: Color
) {
    val corner = CornerRadius(w * 0.35f, w * 0.35f)
    val topLeft = Offset(center.x - w / 2f, center.y - h / 2f)
    val size = Size(w, h)

    // Outer glow
    drawRoundRect(
        color = glowColor,
        topLeft = Offset(topLeft.x - 6f, topLeft.y - 6f),
        size = Size(w + 12f, h + 12f),
        cornerRadius = CornerRadius(corner.x + 4f, corner.y + 4f),
        style = Fill
    )

    // Core neon block
    drawRoundRect(
        color = neonColor,
        topLeft = topLeft,
        size = size,
        cornerRadius = corner,
        style = Fill
    )

    // Inner high-brightness center highlight
    drawRoundRect(
        color = coreColor.copy(alpha = 0.85f),
        topLeft = Offset(topLeft.x + 3f, topLeft.y + 3f),
        size = Size(w - 6f, h - 6f),
        cornerRadius = CornerRadius(corner.x - 2f, corner.y - 2f),
        style = Fill
    )
}

private fun DrawScope.drawWideSurprisedEye(
    center: Offset,
    w: Float,
    h: Float,
    coreColor: Color,
    glowColor: Color,
    neonColor: Color
) {
    val corner = CornerRadius(w * 0.45f, w * 0.45f)
    val topLeft = Offset(center.x - w / 2f, center.y - h / 2f)

    drawRoundRect(
        color = glowColor,
        topLeft = Offset(topLeft.x - 8f, topLeft.y - 8f),
        size = Size(w + 16f, h + 16f),
        cornerRadius = CornerRadius(corner.x + 4f, corner.y + 4f),
        style = Fill
    )
    drawRoundRect(
        color = neonColor,
        topLeft = topLeft,
        size = Size(w, h),
        cornerRadius = corner,
        style = Fill
    )
    drawRoundRect(
        color = coreColor,
        topLeft = Offset(topLeft.x + 4f, topLeft.y + 4f),
        size = Size(w - 8f, h - 8f),
        cornerRadius = CornerRadius(corner.x - 2f, corner.y - 2f),
        style = Fill
    )
}

private fun DrawScope.drawBlinkEyes(
    left: Offset,
    right: Offset,
    width: Float,
    height: Float,
    coreColor: Color,
    glowColor: Color
) {
    val strokeWidth = 14f
    val corner = CornerRadius(width * 0.35f, 4f)
    val blinkH = height * 0.08f

    // Smooth horizontal blink slits
    drawRoundRect(
        color = glowColor,
        topLeft = Offset(left.x - width * 0.45f, left.y - blinkH / 2f - 4f),
        size = Size(width * 0.9f, blinkH + 8f),
        cornerRadius = corner,
        style = Fill
    )
    drawRoundRect(
        color = coreColor,
        topLeft = Offset(left.x - width * 0.45f, left.y - blinkH / 2f),
        size = Size(width * 0.9f, blinkH),
        cornerRadius = corner,
        style = Fill
    )

    drawRoundRect(
        color = glowColor,
        topLeft = Offset(right.x - width * 0.45f, right.y - blinkH / 2f - 4f),
        size = Size(width * 0.9f, blinkH + 8f),
        cornerRadius = corner,
        style = Fill
    )
    drawRoundRect(
        color = coreColor,
        topLeft = Offset(right.x - width * 0.45f, right.y - blinkH / 2f),
        size = Size(width * 0.9f, blinkH),
        cornerRadius = corner,
        style = Fill
    )
}

private fun DrawScope.drawSleepingLineEye(
    center: Offset,
    width: Float,
    coreColor: Color,
    glowColor: Color
) {
    val strokeWidth = 22f
    val path = Path().apply {
        moveTo(center.x - width * 0.45f, center.y - 1f)
        quadraticTo(center.x, center.y + 4f, center.x + width * 0.45f, center.y - 1f)
    }
    drawPath(path, glowColor, style = Stroke(strokeWidth + 12f, cap = StrokeCap.Round))
    drawPath(path, coreColor, style = Stroke(strokeWidth, cap = StrokeCap.Round))
}

private fun DrawScope.drawSmilingArcEye(
    center: Offset,
    w: Float,
    h: Float,
    coreColor: Color,
    glowColor: Color
) {
    val strokeWidth = 22f
    val path = Path().apply {
        moveTo(center.x - w * 0.45f, center.y + h * 0.18f)
        cubicTo(
            center.x - w * 0.25f, center.y - h * 0.45f,
            center.x + w * 0.25f, center.y - h * 0.45f,
            center.x + w * 0.45f, center.y + h * 0.18f
        )
    }
    drawPath(path, glowColor, style = Stroke(strokeWidth + 12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, coreColor, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawAngryEye(
    center: Offset,
    w: Float,
    h: Float,
    isLeft: Boolean,
    coreColor: Color,
    glowColor: Color,
    neonColor: Color
) {
    val path = Path()
    val slant = if (isLeft) h * 0.25f else -h * 0.25f
    val left = center.x - w / 2f
    val top = center.y - h / 2f

    if (isLeft) {
        path.moveTo(left, top)
        path.lineTo(left + w, top + slant)
        path.lineTo(left + w, top + h)
        path.lineTo(left, top + h)
        path.close()
    } else {
        path.moveTo(left, top - slant)
        path.lineTo(left + w, top)
        path.lineTo(left + w, top + h)
        path.lineTo(left, top + h)
        path.close()
    }

    drawPath(path, glowColor, style = Fill)
    drawPath(path, neonColor, style = Fill)
    drawPath(path, coreColor, style = Stroke(4f, cap = StrokeCap.Round))
}

private fun DrawScope.drawSadEye(
    center: Offset,
    w: Float,
    h: Float,
    isLeft: Boolean,
    coreColor: Color,
    glowColor: Color,
    neonColor: Color
) {
    val path = Path()
    val slant = if (isLeft) -h * 0.25f else h * 0.25f
    val left = center.x - w / 2f
    val top = center.y - h / 2f

    if (isLeft) {
        path.moveTo(left, top - slant)
        path.lineTo(left + w, top)
        path.lineTo(left + w, top + h)
        path.lineTo(left, top + h)
        path.close()
    } else {
        path.moveTo(left, top)
        path.lineTo(left + w, top + slant)
        path.lineTo(left + w, top + h)
        path.lineTo(left, top + h)
        path.close()
    }

    drawPath(path, glowColor, style = Fill)
    drawPath(path, neonColor, style = Fill)
    drawPath(path, coreColor, style = Stroke(4f, cap = StrokeCap.Round))
}

private fun DrawScope.drawSqueezedEye(
    center: Offset,
    w: Float,
    h: Float,
    isLeft: Boolean,
    coreColor: Color,
    glowColor: Color
) {
    val strokeWidth = 20f
    val path = Path()
    if (isLeft) {
        path.moveTo(center.x - w * 0.4f, center.y - h * 0.4f)
        path.lineTo(center.x + w * 0.4f, center.y)
        path.lineTo(center.x - w * 0.4f, center.y + h * 0.4f)
    } else {
        path.moveTo(center.x + w * 0.4f, center.y - h * 0.4f)
        path.lineTo(center.x - w * 0.4f, center.y)
        path.lineTo(center.x + w * 0.4f, center.y + h * 0.4f)
    }
    drawPath(path, glowColor, style = Stroke(strokeWidth + 10f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, coreColor, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawHalfClosedEye(
    center: Offset,
    w: Float,
    h: Float,
    coreColor: Color,
    glowColor: Color,
    neonColor: Color
) {
    val corner = CornerRadius(w * 0.35f, w * 0.35f)
    val topLeft = Offset(center.x - w / 2f, center.y - h * 0.2f)
    val size = Size(w, h * 0.65f)

    drawRoundRect(glowColor, topLeft, size, corner, Fill)
    drawRoundRect(neonColor, topLeft, size, corner, Fill)
    drawRoundRect(coreColor.copy(alpha = 0.8f), Offset(topLeft.x + 2f, topLeft.y + 2f), Size(w - 4f, h * 0.65f - 4f), corner, Fill)
}

private fun DrawScope.drawSpiralEye(
    center: Offset,
    radius: Float,
    angle: Float,
    coreColor: Color,
    glowColor: Color
) {
    rotate(angle, center) {
        val path = Path()
        var r = 4f
        var a = 0f
        val maxRotations = 2.8f
        val steps = 50
        path.moveTo(center.x, center.y)
        for (i in 1..steps) {
            val t = i.toFloat() / steps
            r = t * radius
            a = t * (maxRotations * 2 * Math.PI.toFloat())
            val x = center.x + r * cos(a)
            val y = center.y + r * sin(a)
            path.lineTo(x, y)
        }
        drawPath(path, glowColor, style = Stroke(12f, cap = StrokeCap.Round))
        drawPath(path, coreColor, style = Stroke(6f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawHeartEye(
    center: Offset,
    size: Float,
    coreColor: Color,
    glowColor: Color
) {
    val path = Path()
    val s = size * 0.5f
    val x = center.x
    val y = center.y

    path.moveTo(x, y + s * 0.7f)
    path.cubicTo(x - s * 1.2f, y - s * 0.2f, x - s * 0.8f, y - s * 1.1f, x, y - s * 0.3f)
    path.cubicTo(x + s * 0.8f, y - s * 1.1f, x + s * 1.2f, y - s * 0.2f, x, y + s * 0.7f)
    path.close()
    drawPath(path, glowColor, style = Fill)
    drawPath(path, coreColor, style = Fill)
}

// -------------------------------------------------------------
// MOUTH RENDERING
// -------------------------------------------------------------
private fun DrawScope.drawRobotMouth(
    emotion: RobotEmotion,
    center: Offset,
    width: Float,
    isSpeaking: Boolean,
    speakOpenFraction: Float,
    coreColor: Color,
    glowColor: Color,
    neonColor: Color
) {
    if (isSpeaking) {
        val openFactor = speakOpenFraction.coerceIn(0f, 1f)
        val lipThick = (width * 0.08f).coerceIn(14f, 22f)

        // Quando a boca fecha entre sílabas / consoantes / pausas (movimento labial humano realista)
        if (openFactor < 0.12f) {
            val halfW = width * 0.35f
            val smileDrop = width * 0.14f
            val closedLipPath = Path().apply {
                moveTo(center.x - halfW, center.y)
                quadraticTo(center.x, center.y + smileDrop, center.x + halfW, center.y)
            }
            drawPath(closedLipPath, glowColor.copy(alpha = 0.55f), style = Stroke(lipThick + 10f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(closedLipPath, coreColor, style = Stroke(lipThick, cap = StrokeCap.Round, join = StrokeJoin.Round))
            return
        }

        val maxOpenH = width * 0.44f
        val openH = maxOpenH * openFactor
        val halfW = width * (0.30f + openFactor * 0.07f)

        // Cavidade da boca abrindo para baixo suavemente
        val speakCavityPath = Path().apply {
            moveTo(center.x - halfW, center.y)
            quadraticTo(center.x, center.y + 3f, center.x + halfW, center.y)
            quadraticTo(center.x + halfW * 0.85f, center.y + openH, center.x, center.y + openH)
            quadraticTo(center.x - halfW * 0.85f, center.y + openH, center.x - halfW, center.y)
            close()
        }

        // Fundo preenchido escuro com brilho neon interno suave
        drawPath(speakCavityPath, Color(0xFF071424), style = Fill)
        drawPath(speakCavityPath, neonColor.copy(alpha = 0.35f), style = Fill)

        // Contorno labial fofo, arredondado e nítido (100% SEM DENTE, SEM CANTOS PONTUDOS)
        drawPath(speakCavityPath, glowColor.copy(alpha = 0.55f), style = Stroke(lipThick + 10f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(speakCavityPath, coreColor, style = Stroke(lipThick, cap = StrokeCap.Round, join = StrokeJoin.Round))
        return
    }

    when (emotion) {
        // Big smile open (Muito feliz, animado, gargalhada)
        RobotEmotion.VERY_HAPPY, RobotEmotion.EXCITED, RobotEmotion.HAPPY_SURPRISE,
        RobotEmotion.LAUGHING_HARD, RobotEmotion.HAPPY_EMBARRASSED -> {
            val halfW = width * 0.42f
            val smileH = width * 0.45f
            val path = Path().apply {
                moveTo(center.x - halfW, center.y)
                quadraticTo(center.x, center.y + 3f, center.x + halfW, center.y)
                quadraticTo(center.x, center.y + smileH, center.x - halfW, center.y)
                close()
            }
            drawPath(path, glowColor, style = Fill)
            drawPath(path, neonColor.copy(alpha = 0.4f), style = Fill)
            drawPath(path, coreColor, style = Stroke(7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        // Sorriso fofo curvado para cima (Feliz, Satisfeito, Amigável, etc.)
        RobotEmotion.HAPPY, RobotEmotion.SATISFIED, RobotEmotion.FRIENDLY_SMILE,
        RobotEmotion.CONTENT, RobotEmotion.AFFECTIONATE, RobotEmotion.GREETING_HAPPY,
        RobotEmotion.ENCHANTED, RobotEmotion.HEARTS_HAPPY -> {
            val strokeWidth = 11f
            val halfW = width * 0.38f
            val path = Path().apply {
                moveTo(center.x - halfW, center.y - 2f)
                quadraticTo(center.x, center.y + width * 0.24f, center.x + halfW, center.y - 2f)
            }
            drawPath(path, glowColor, style = Stroke(strokeWidth + 10f, cap = StrokeCap.Round))
            drawPath(path, coreColor, style = Stroke(strokeWidth, cap = StrokeCap.Round))
        }

        // Boca "O" redondinha (Surpreso, Assustado)
        RobotEmotion.SURPRISED, RobotEmotion.SCARED -> {
            val radius = width * 0.22f
            drawCircle(color = glowColor, radius = radius + 6f, center = Offset(center.x, center.y + radius), style = Fill)
            drawCircle(color = neonColor, radius = radius, center = Offset(center.x, center.y + radius), style = Fill)
            drawCircle(color = coreColor, radius = radius, center = Offset(center.x, center.y + radius), style = Stroke(4f))
        }

        // Triste curvado para baixo
        RobotEmotion.SAD, RobotEmotion.CRYING, RobotEmotion.CRYING_HARD,
        RobotEmotion.DISCOURAGED, RobotEmotion.SAD_WORRIED, RobotEmotion.INSECURE -> {
            val strokeWidth = 11f
            val halfW = width * 0.38f
            val path = Path().apply {
                moveTo(center.x - halfW, center.y + width * 0.22f)
                quadraticTo(center.x, center.y - 3f, center.x + halfW, center.y + width * 0.22f)
            }
            drawPath(path, glowColor, style = Stroke(strokeWidth + 10f, cap = StrokeCap.Round))
            drawPath(path, coreColor, style = Stroke(strokeWidth, cap = StrokeCap.Round))
        }

        // Boca ondulada fofa (Confuso, Preocupado, Nervoso)
        RobotEmotion.CONFUSED, RobotEmotion.WORRIED, RobotEmotion.NERVOUS,
        RobotEmotion.PERPLEXED, RobotEmotion.WORRIED_CONFUSED -> {
            val strokeWidth = 10f
            val startX = center.x - width * 0.38f
            val endX = center.x + width * 0.38f
            val wStep = (endX - startX) / 4f
            val path = Path().apply {
                moveTo(startX, center.y + 4f)
                cubicTo(startX + wStep * 0.8f, center.y - 6f, startX + wStep * 1.2f, center.y + 10f, startX + wStep * 2f, center.y + 4f)
                cubicTo(startX + wStep * 2.8f, center.y - 6f, startX + wStep * 3.2f, center.y + 10f, endX, center.y + 4f)
            }
            drawPath(path, glowColor, style = Stroke(strokeWidth + 8f, cap = StrokeCap.Round))
            drawPath(path, coreColor, style = Stroke(strokeWidth, cap = StrokeCap.Round))
        }

        // "X" fofo (Chateado)
        RobotEmotion.UPSET -> {
            val strokeWidth = 9f
            val s = width * 0.18f
            drawLine(glowColor, Offset(center.x - s, center.y - s + 4f), Offset(center.x + s, center.y + s + 4f), strokeWidth + 8f, StrokeCap.Round)
            drawLine(coreColor, Offset(center.x - s, center.y - s + 4f), Offset(center.x + s, center.y + s + 4f), strokeWidth, StrokeCap.Round)
            drawLine(glowColor, Offset(center.x + s, center.y - s + 4f), Offset(center.x - s, center.y + s + 4f), strokeWidth + 8f, StrokeCap.Round)
            drawLine(coreColor, Offset(center.x + s, center.y - s + 4f), Offset(center.x - s, center.y + s + 4f), strokeWidth, StrokeCap.Round)
        }

        // Zigue-zague (Frustrado)
        RobotEmotion.FRUSTRATED -> {
            val strokeWidth = 9f
            val startX = center.x - width * 0.38f
            val step = width * 0.76f / 4f
            val path = Path().apply {
                moveTo(startX, center.y + 4f)
                lineTo(startX + step, center.y - 4f)
                lineTo(startX + step * 2f, center.y + 8f)
                lineTo(startX + step * 3f, center.y - 4f)
                lineTo(startX + step * 4f, center.y + 4f)
            }
            drawPath(path, glowColor, style = Stroke(strokeWidth + 8f, cap = StrokeCap.Round))
            drawPath(path, coreColor, style = Stroke(strokeWidth, cap = StrokeCap.Round))
        }

        // Língua para fora (Brincalhão, Sono engraçado)
        RobotEmotion.PLAYFUL, RobotEmotion.FUNNY_SLEEP -> {
            val strokeWidth = 10f
            val halfW = width * 0.35f
            val smilePath = Path().apply {
                moveTo(center.x - halfW, center.y)
                quadraticTo(center.x, center.y + width * 0.28f, center.x + halfW, center.y)
            }
            drawPath(smilePath, glowColor, style = Stroke(strokeWidth + 8f, cap = StrokeCap.Round))
            drawPath(smilePath, coreColor, style = Stroke(strokeWidth, cap = StrokeCap.Round))

            val tonguePath = Path().apply {
                moveTo(center.x - width * 0.12f, center.y + width * 0.14f)
                quadraticTo(center.x, center.y + width * 0.36f, center.x + width * 0.12f, center.y + width * 0.14f)
                close()
            }
            drawPath(tonguePath, NeonPink, style = Fill)
        }

        // Beijinho (Mandando beijo)
        RobotEmotion.BLOWING_KISS -> {
            val strokeWidth = 9f
            val path = Path().apply {
                moveTo(center.x - width * 0.14f, center.y - 5f)
                quadraticTo(center.x + width * 0.1f, center.y - 3f, center.x, center.y + 2f)
                quadraticTo(center.x + width * 0.1f, center.y + 7f, center.x - width * 0.14f, center.y + 9f)
            }
            drawPath(path, glowColor, style = Stroke(strokeWidth + 8f, cap = StrokeCap.Round))
            drawPath(path, coreColor, style = Stroke(strokeWidth, cap = StrokeCap.Round))
        }

        // Cético / Dúvida
        RobotEmotion.SKEPTICAL, RobotEmotion.SKEPTICAL_LOOK, RobotEmotion.UNDECIDED, RobotEmotion.CONFUSED_SURPRISE -> {
            val strokeWidth = 10f
            val halfW = width * 0.35f
            drawLine(glowColor, Offset(center.x - halfW, center.y + 7f), Offset(center.x + halfW, center.y - 3f), strokeWidth + 8f, StrokeCap.Round)
            drawLine(coreColor, Offset(center.x - halfW, center.y + 7f), Offset(center.x + halfW, center.y - 3f), strokeWidth, StrokeCap.Round)
        }

        // NORMAL PADRÃO: Boca fofa, amigável e suavemente sorridente com curvatura e espessura agradáveis (SEM NENHUM DENTE, SEM PONTAS ESTRANHAS)
        else -> {
            val halfW = width * 0.35f
            val smileDrop = width * 0.18f
            val strokeThick = (width * 0.08f).coerceIn(13f, 20f)

            val normalMouthPath = Path().apply {
                moveTo(center.x - halfW, center.y)
                quadraticTo(center.x, center.y + smileDrop, center.x + halfW, center.y)
            }

            // Glow externo suave
            drawPath(
                normalMouthPath,
                glowColor.copy(alpha = 0.55f),
                style = Stroke(strokeThick + 10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Núcleo neon fofo, nítido e volumoso, com pontas arredondadas e sorriso limpo
            drawPath(
                normalMouthPath,
                coreColor,
                style = Stroke(strokeThick, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

// -------------------------------------------------------------
// ACCESSORIES & SPECIAL MARKS RENDERING
// -------------------------------------------------------------
private fun DrawScope.drawRobotAccessories(
    emotion: RobotEmotion,
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    leftEyeCenter: Offset,
    rightEyeCenter: Offset,
    blushColor: Color,
    coreColor: Color,
    glowColor: Color,
    neonColor: Color,
    floatProgress: Float
) {
    // 1. Rosy Blushing Cheeks
    val showBlush = emotion in listOf(
        RobotEmotion.HAPPY_EMBARRASSED, RobotEmotion.EMBARRASSED, RobotEmotion.AFFECTIONATE,
        RobotEmotion.SHY_AFFECTIONATE, RobotEmotion.ENCHANTED, RobotEmotion.HEARTS_HAPPY
    )
    if (showBlush) {
        val blushRadius = minOf(w, h) * 0.055f
        val blushY = leftEyeCenter.y + blushRadius * 2.2f
        val leftBlushX = leftEyeCenter.x - blushRadius * 1.2f
        val rightBlushX = rightEyeCenter.x + blushRadius * 1.2f

        drawCircle(blushColor, blushRadius, Offset(leftBlushX, blushY))
        drawCircle(blushColor, blushRadius, Offset(rightBlushX, blushY))
    }

    // 2. Tear Drops
    val showTear = emotion in listOf(
        RobotEmotion.CRYING, RobotEmotion.CRYING_HARD, RobotEmotion.DISTRESSED
    )
    if (showTear) {
        val tearY = leftEyeCenter.y + minOf(w, h) * 0.16f + (floatProgress * 15f)
        val tearX = leftEyeCenter.x
        drawCircle(coreColor, 8f, Offset(tearX, tearY))
        drawCircle(coreColor, 8f, Offset(rightEyeCenter.x, tearY))
    }

    // 3. Floating "Z" for sleeping
    val showZ = emotion in listOf(
        RobotEmotion.SLEEPING, RobotEmotion.PEACEFUL_SLEEP,
        RobotEmotion.DEEP_SLEEP, RobotEmotion.FUNNY_SLEEP
    )
    if (showZ) {
        val baseZx = rightEyeCenter.x + minOf(w, h) * 0.22f
        val baseZy = rightEyeCenter.y - minOf(w, h) * 0.15f - (floatProgress * 30f)
        val alpha = (1f - floatProgress).coerceIn(0f, 1f)
        val paint = Paint().apply {
            color = android.graphics.Color.argb(
                (alpha * 255).toInt(),
                (neonColor.red * 255).toInt(),
                (neonColor.green * 255).toInt(),
                (neonColor.blue * 255).toInt()
            )
            textSize = minOf(w, h) * 0.09f
            isFakeBoldText = true
        }
        drawContext.canvas.nativeCanvas.drawText("Z", baseZx, baseZy, paint)
        drawContext.canvas.nativeCanvas.drawText("z", baseZx + 18f, baseZy - 22f, paint)
    }
}
