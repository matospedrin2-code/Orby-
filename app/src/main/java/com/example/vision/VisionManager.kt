package com.example.vision

import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Looper
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.ui.geometry.Offset
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.util.concurrent.Executors

data class VisionTelemetry(
    val isFaceDetected: Boolean = false,
    val faceCenterX: Float = 0.5f,
    val faceCenterY: Float = 0.5f,
    val faceWidth: Float = 0f,
    val faceHeight: Float = 0f,
    val dominantClothesColor: String = "desconhecida",
    val clothesColorHex: Long = 0xFF00E5FF,
    val ambientBrightness: String = "iluminação adequada",
    val userDirection: String = "no centro",
    val userDistance: String = "distância ideal",
    val visualSummary: String = "Câmera aguardando visualização."
)

class VisionManager(private val context: Context) {

    private val executor = Executors.newSingleThreadExecutor()
    private val _lookOffset = MutableStateFlow(Offset.Zero)
    val lookOffset: StateFlow<Offset> = _lookOffset.asStateFlow()

    private val _visionTelemetry = MutableStateFlow(VisionTelemetry())
    val visionTelemetry: StateFlow<VisionTelemetry> = _visionTelemetry.asStateFlow()

    private var cameraProvider: ProcessCameraProvider? = null
    private var activeImageAnalysis: ImageAnalysis? = null
    private var boundLifecycleRef: WeakReference<LifecycleOwner>? = null
    private var preferFrontCamera = true
    private var hasTriedFallbackCamera = false
    var isTrackingEnabled = true

    @Volatile
    private var latestFrameBase64: String? = null
    @Volatile
    private var latestFrameBitmap: android.graphics.Bitmap? = null
    @Volatile
    private var latestUprightFrameBitmap: android.graphics.Bitmap? = null
    @Volatile
    var onSecurityFrameListener: ((android.graphics.Bitmap) -> Unit)? = null
    private var lastCaptureTimestamp = 0L
    private var lastSecurityFrameTimestamp = 0L

    fun getLatestFrameBase64(): String? = latestFrameBase64

    fun getLatestFrameBitmap(): android.graphics.Bitmap? = latestFrameBitmap

    fun getLatestUprightFrameBitmap(): android.graphics.Bitmap? = latestUprightFrameBitmap ?: latestFrameBitmap

    // Histórico recente para estabilização de cor e detecção
    private var lastClothesColor = "escura"
    private var colorConfidenceCounter = 0

    fun startTracking(lifecycleOwner: LifecycleOwner) {
        if (!isTrackingEnabled) return
        if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.INITIALIZED)) return
        if (boundLifecycleRef?.get() === lifecycleOwner && activeImageAnalysis != null) {
            return
        }

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                cameraProvider = cameraProviderFuture.get()
                if (isTrackingEnabled && lifecycleOwner.lifecycle.currentState != Lifecycle.State.DESTROYED) {
                    bindAnalysis(lifecycleOwner)
                }
            } catch (_: Exception) {}
        }, ContextCompat.getMainExecutor(context))
    }

    private fun bindAnalysis(lifecycleOwner: LifecycleOwner) {
        val provider = cameraProvider ?: return
        if (boundLifecycleRef?.get() === lifecycleOwner && activeImageAnalysis != null) return

        try {
            activeImageAnalysis?.clearAnalyzer()
            provider.unbindAll()

            val cameraSelector = when {
                preferFrontCamera && provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                else -> return
            }

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            imageAnalysis.setAnalyzer(executor) { imageProxy ->
                analyzeFrame(imageProxy)
            }

            val camera = provider.bindToLifecycle(lifecycleOwner, cameraSelector, imageAnalysis)
            activeImageAnalysis = imageAnalysis
            boundLifecycleRef = WeakReference(lifecycleOwner)

            camera.cameraInfo.cameraState.observe(lifecycleOwner) { camState ->
                val err = camState.error ?: return@observe
                if (err.type == CameraState.ErrorType.CRITICAL ||
                    err.code == CameraState.ERROR_CAMERA_IN_USE ||
                    err.code == CameraState.ERROR_CAMERA_FATAL_ERROR ||
                    err.code == CameraState.ERROR_STREAM_CONFIG
                ) {
                    stopTrackingImmediate()
                    if (!hasTriedFallbackCamera && preferFrontCamera && provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                        hasTriedFallbackCamera = true
                        preferFrontCamera = false
                        bindAnalysis(lifecycleOwner)
                    } else {
                        _visionTelemetry.value = _visionTelemetry.value.copy(
                            isFaceDetected = false,
                            visualSummary = "Câmera aguardando reconexão do dispositivo."
                        )
                    }
                }
            }
        } catch (_: Exception) {
            activeImageAnalysis = null
            boundLifecycleRef = null
        }
    }

    private fun analyzeFrame(imageProxy: ImageProxy) {
        if (!isTrackingEnabled) {
            imageProxy.close()
            return
        }

        try {
            val now = System.currentTimeMillis()
            if (now - lastCaptureTimestamp > 850L) {
                lastCaptureTimestamp = now
                try {
                    val bitmap = imageProxy.toBitmap()
                    val targetWidth = 400
                    val safeWidth = bitmap.width.coerceAtLeast(1)
                    val targetHeight = (targetWidth.toFloat() * bitmap.height / safeWidth).toInt().coerceAtLeast(1)
                    val scaled = android.graphics.Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
                    if (scaled !== bitmap && !bitmap.isRecycled) {
                        bitmap.recycle()
                    }
                    latestFrameBitmap = scaled
                    val outputStream = java.io.ByteArrayOutputStream()
                    scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 75, outputStream)
                    val bytes = outputStream.toByteArray()
                    latestFrameBase64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                } catch (_: Exception) {}
            }

            val securityListener = onSecurityFrameListener
            if (securityListener != null && now - lastSecurityFrameTimestamp >= 320L) {
                lastSecurityFrameTimestamp = now
                try {
                    val rawBitmap = imageProxy.toBitmap()
                    val upright = createUprightScaledBitmap(
                        source = rawBitmap,
                        rotationDegrees = imageProxy.imageInfo.rotationDegrees,
                        mirrorHorizontally = preferFrontCamera,
                        maxWidth = 360
                    )
                    if (upright !== rawBitmap && !rawBitmap.isRecycled) {
                        rawBitmap.recycle()
                    }
                    latestUprightFrameBitmap = upright
                    securityListener.invoke(upright)
                } catch (_: Exception) {}
            }

            val planes = imageProxy.planes
            if (planes.isEmpty()) return

            val yPlane = planes[0]
            val uPlane = if (planes.size > 1) planes[1] else null
            val vPlane = if (planes.size > 2) planes[2] else null

            val yBuffer = yPlane.buffer
            val yRowStride = yPlane.rowStride
            val yPixelStride = yPlane.pixelStride

            val uBuffer = uPlane?.buffer
            val uRowStride = uPlane?.rowStride ?: 0
            val uPixelStride = uPlane?.pixelStride ?: 1

            val vBuffer = vPlane?.buffer
            val vRowStride = vPlane?.rowStride ?: 0
            val vPixelStride = vPlane?.pixelStride ?: 1

            val width = imageProxy.width
            val height = imageProxy.height

            var totalLuminance = 0L
            var sampleCount = 0

            var skinPixelSumX = 0L
            var skinPixelSumY = 0L
            var skinPixelCount = 0
            var minSkinX = width
            var maxSkinX = 0
            var minSkinY = height
            var maxSkinY = 0

            // Passo de amostragem ideal (16px) para alto desempenho e 0% travamento
            val step = 16

            // 1. Varredura Facial / Tom de Pele
            for (y in 0 until height step step) {
                val yRowStart = y * yRowStride
                val uvY = y / 2
                val uRowStart = uvY * uRowStride
                val vRowStart = uvY * vRowStride

                for (x in 0 until width step step) {
                    val yIndex = yRowStart + (x * yPixelStride)
                    if (yIndex >= yBuffer.limit()) continue

                    val yVal = yBuffer.get(yIndex).toInt() and 0xFF
                    totalLuminance += yVal
                    sampleCount++

                    val uvX = x / 2
                    val uIndex = uRowStart + (uvX * uPixelStride)
                    val vIndex = vRowStart + (uvX * vPixelStride)

                    val uVal = if (uBuffer != null && uIndex < uBuffer.limit()) {
                        (uBuffer.get(uIndex).toInt() and 0xFF) - 128
                    } else 0

                    val vVal = if (vBuffer != null && vIndex < vBuffer.limit()) {
                        (vBuffer.get(vIndex).toInt() and 0xFF) - 128
                    } else 0

                    // Conversão direta YUV -> RGB
                    val r = (yVal + 1.402f * vVal).toInt().coerceIn(0, 255)
                    val g = (yVal - 0.344136f * uVal - 0.714136f * vVal).toInt().coerceIn(0, 255)
                    val b = (yVal + 1.772f * uVal).toInt().coerceIn(0, 255)

                    // Regra aprimorada de detecção facial/humana (RGB e elipse cromática YCbCr)
                    val maxVal = maxOf(r, maxOf(g, b))
                    val minVal = minOf(r, minOf(g, b))
                    val isSkinRgb = r > 55 && g > 25 && b > 15 && (maxVal - minVal) > 8 && r > g && r > b
                    val isSkinYuv = uVal in -45..-5 && vVal in 8..58
                    val isSkin = isSkinRgb || isSkinYuv

                    // Considera a metade superior/média onde o rosto e a cabeça do usuário se localizam
                    if (isSkin && y < height * 0.78f) {
                        skinPixelSumX += x
                        skinPixelSumY += y
                        skinPixelCount++
                        if (x < minSkinX) minSkinX = x
                        if (x > maxSkinX) maxSkinX = x
                        if (y < minSkinY) minSkinY = y
                        if (y > maxSkinY) maxSkinY = y
                    }
                }
            }

            val isFaceDetected = skinPixelCount >= 8
            val faceCenterX = if (isFaceDetected) (skinPixelSumX / skinPixelCount).toFloat() else width * 0.5f
            val faceCenterY = if (isFaceDetected) (skinPixelSumY / skinPixelCount).toFloat() else height * 0.45f
            val faceWidth = if (isFaceDetected) (maxSkinX - minSkinX).toFloat().coerceAtLeast(step.toFloat()) else 0f
            val faceHeight = if (isFaceDetected) (maxSkinY - minSkinY).toFloat().coerceAtLeast(step.toFloat()) else 0f

            // 2. Análise da Roupa do Usuário (Região do Tronco logo abaixo do rosto)
            val clothesColorTallies = mutableMapOf<String, Int>()
            val torsoStartY = if (isFaceDetected) {
                (faceCenterY + faceHeight * 0.4f).toInt().coerceIn(0, height - 1)
            } else {
                (height * 0.55f).toInt()
            }
            val torsoEndY = height - 1

            val torsoStartX = if (isFaceDetected) {
                (faceCenterX - faceWidth * 0.8f).toInt().coerceIn(0, width - 1)
            } else {
                (width * 0.2f).toInt()
            }
            val torsoEndX = if (isFaceDetected) {
                (faceCenterX + faceWidth * 0.8f).toInt().coerceIn(0, width - 1)
            } else {
                (width * 0.8f).toInt()
            }

            val hsv = FloatArray(3)
            for (ty in torsoStartY until torsoEndY step step) {
                val yRowStart = ty * yRowStride
                val uvY = ty / 2
                val uRowStart = uvY * uRowStride
                val vRowStart = uvY * vRowStride

                for (tx in torsoStartX until torsoEndX step step) {
                    val yIndex = yRowStart + (tx * yPixelStride)
                    if (yIndex >= yBuffer.limit()) continue

                    val yVal = yBuffer.get(yIndex).toInt() and 0xFF
                    val uvX = tx / 2
                    val uIndex = uRowStart + (uvX * uPixelStride)
                    val vIndex = vRowStart + (uvX * vPixelStride)

                    val uVal = if (uBuffer != null && uIndex < uBuffer.limit()) {
                        (uBuffer.get(uIndex).toInt() and 0xFF) - 128
                    } else 0

                    val vVal = if (vBuffer != null && vIndex < vBuffer.limit()) {
                        (vBuffer.get(vIndex).toInt() and 0xFF) - 128
                    } else 0

                    val r = (yVal + 1.402f * vVal).toInt().coerceIn(0, 255)
                    val g = (yVal - 0.344136f * uVal - 0.714136f * vVal).toInt().coerceIn(0, 255)
                    val b = (yVal + 1.772f * uVal).toInt().coerceIn(0, 255)

                    // Ignora pixels de pele na amostragem da roupa
                    val maxVal = maxOf(r, maxOf(g, b))
                    val minVal = minOf(r, minOf(g, b))
                    if (r > 70 && g > 35 && b > 20 && (maxVal - minVal) > 12 && r > g && r > b) {
                        continue
                    }

                    AndroidColor.RGBToHSV(r, g, b, hsv)
                    val hue = hsv[0]
                    val sat = hsv[1]
                    val value = hsv[2]

                    val colorName = when {
                        value < 0.24f -> "preta"
                        value > 0.78f && sat < 0.18f -> "branca"
                        sat < 0.18f -> "cinza"
                        hue in 0.0f..18.0f || hue in 342.0f..360.0f -> "vermelha"
                        hue in 19.0f..44.0f -> if (value < 0.48f && sat < 0.65f) "marrom" else "laranja"
                        hue in 45.0f..68.0f -> "amarela"
                        hue in 69.0f..165.0f -> "verde"
                        hue in 166.0f..260.0f -> "azul"
                        hue in 261.0f..310.0f -> "roxa"
                        hue in 311.0f..341.0f -> "rosa"
                        else -> "escura"
                    }

                    clothesColorTallies[colorName] = (clothesColorTallies[colorName] ?: 0) + 1
                }
            }

            val candidateColor = clothesColorTallies.maxByOrNull { it.value }?.key ?: "escura"
            if (candidateColor == lastClothesColor) {
                colorConfidenceCounter++
            } else {
                colorConfidenceCounter = 0
                lastClothesColor = candidateColor
            }

            // 3. Iluminação e Distância
            val avgLuminance = if (sampleCount > 0) totalLuminance / sampleCount else 128
            val ambientBrightness = when {
                avgLuminance < 60 -> "ambiente com pouca luz"
                avgLuminance > 175 -> "ambiente bem iluminado e claro"
                else -> "boa iluminação"
            }

            val normFaceX = faceCenterX / width
            val normFaceY = faceCenterY / height

            val userDirection = when {
                normFaceX < 0.40f -> "à minha direita"
                normFaceX > 0.60f -> "à minha esquerda"
                else -> "no centro"
            }

            val userDistance = when {
                faceWidth > width * 0.45f -> "bem próximo"
                faceWidth < width * 0.18f -> "um pouco afastado"
                else -> "distância ideal"
            }

            // 4. Rastreamento Ocular Fluido (Gaze Tracking Humano em Tempo Real)
            val current = _lookOffset.value
            if (isFaceDetected) {
                // Acompanha amplamente os movimentos do usuário quando ele se desloca
                val targetLookX = -((normFaceX - 0.5f) * 75f).coerceIn(-40f, 40f)
                val targetLookY = ((normFaceY - 0.42f) * 55f).coerceIn(-26f, 26f)

                // Resposta ágil e suave para travar o olhar no movimento humano
                val smoothX = current.x * 0.45f + targetLookX * 0.55f
                val smoothY = current.y * 0.45f + targetLookY * 0.55f
                _lookOffset.value = Offset(smoothX, smoothY)
            } else {
                // Retorno suave ao centro quando a pessoa sai de vista
                val smoothX = current.x * 0.85f
                val smoothY = current.y * 0.85f
                _lookOffset.value = Offset(smoothX, smoothY)
            }

            val summary = if (isFaceDetected) {
                "Vejo você $userDirection, a uma $userDistance, vestindo roupa $candidateColor em um $ambientBrightness."
            } else {
                "Câmera ativa em $ambientBrightness. Observando o ambiente."
            }

            _visionTelemetry.value = VisionTelemetry(
                isFaceDetected = isFaceDetected,
                faceCenterX = normFaceX,
                faceCenterY = normFaceY,
                faceWidth = faceWidth / width,
                faceHeight = faceHeight / height,
                dominantClothesColor = candidateColor,
                ambientBrightness = ambientBrightness,
                userDirection = userDirection,
                userDistance = userDistance,
                visualSummary = summary
            )

        } catch (_: Exception) {
        } finally {
            imageProxy.close()
        }
    }

    fun setManualLookOffset(offset: Offset) {
        _lookOffset.value = offset
    }

    private fun stopTrackingImmediate() {
        try {
            activeImageAnalysis?.clearAnalyzer()
            activeImageAnalysis = null
            boundLifecycleRef = null
            cameraProvider?.unbindAll()
        } catch (_: Exception) {}
    }

    private fun createUprightScaledBitmap(
        source: android.graphics.Bitmap,
        rotationDegrees: Int,
        mirrorHorizontally: Boolean,
        maxWidth: Int
    ): android.graphics.Bitmap {
        val matrix = android.graphics.Matrix()
        if (rotationDegrees != 0) {
            matrix.postRotate(rotationDegrees.toFloat())
        }
        if (mirrorHorizontally) {
            matrix.postScale(-1f, 1f)
        }
        val rotated = android.graphics.Bitmap.createBitmap(
            source,
            0,
            0,
            source.width,
            source.height,
            matrix,
            true
        )
        val safeW = rotated.width.coerceAtLeast(1)
        if (safeW <= maxWidth) return rotated
        val targetH = (maxWidth.toFloat() * rotated.height / safeW).toInt().coerceAtLeast(16)
        val scaled = android.graphics.Bitmap.createScaledBitmap(rotated, maxWidth, targetH, true)
        if (scaled !== rotated && !rotated.isRecycled) {
            rotated.recycle()
        }
        return scaled
    }

    fun stopTracking() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            stopTrackingImmediate()
        } else {
            ContextCompat.getMainExecutor(context).execute {
                stopTrackingImmediate()
            }
        }
    }
}
