package com.example.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.PointF
import android.graphics.Rect
import android.media.FaceDetector
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

enum class FaceSecurityStatus {
    UNCONFIGURED,
    SCANNING,
    AUTHORIZED,
    DENIED,
    LOCKED
}

data class FaceDetectionBox(
    val leftNorm: Float,
    val topNorm: Float,
    val rightNorm: Float,
    val bottomNorm: Float,
    val label: String,
    val authorized: Boolean,
    val distance: Float
)

data class JarvisFaceSecurityState(
    val hasReferenceFace: Boolean = false,
    val userName: String = "Senhor",
    val tolerance: Float = 0.50f,
    val requiredFrames: Int = 6,
    val confirmationHits: Int = 0,
    val isUnlocked: Boolean = false,
    val isScanningActive: Boolean = false,
    val status: FaceSecurityStatus = FaceSecurityStatus.UNCONFIGURED,
    val detectedBoxes: List<FaceDetectionBox> = emptyList(),
    val livePreviewBitmap: Bitmap? = null,
    val referencePortraitBitmap: Bitmap? = null,
    val lastDistance: Float? = null,
    val statusBannerText: String = "STATUS: CADASTRE SUA FOTO DE REFERÊNCIA",
    val activeAssistantName: String = "Orby",
    val jarvisResponseText: String = "Sistema de segurança facial de Orby pronto. Cadastre uma foto nítida do seu rosto ou capture pela câmera para verificação local.",
    val isQueryingGemini: Boolean = false,
    val lastErrorMessage: String? = null,
    val lastConfirmedTimestamp: Long = 0L,
    val firstSetupCompleted: Boolean = false,
    val isManuallyLocked: Boolean = false,
    val isInactivityRestricted: Boolean = false,
    val lastActiveTimestampMs: Long = 0L
)

data class ConfirmationStepOutcome(
    val newHits: Int,
    val isUnlocked: Boolean,
    val becameUnlockedThisFrame: Boolean,
    val shouldTriggerDeniedAlert: Boolean,
    val updatedLastDeniedAlertMs: Long
)

/**
 * Módulo isolado de reconhecimento facial 100% local no dispositivo estilo J.A.R.V.I.S.
 * - Armazena exclusivamente em `jarvis_face_security_prefs` e `jarvis_face_ref.jpg`
 *   sem alterar, sobrescrever ou remover nenhum dado/configuração existente do Orby/ORBOS.
 * - Não envia fluxo contínuo de vídeo para nenhuma nuvem ou API.
 */
class LocalFaceSecurityManager(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val referencePortraitFile = File(context.filesDir, REFERENCE_PHOTO_FILE)
    private val stateLock = Any()

    @Volatile
    private var referenceDescriptor: FloatArray? = null

    @Volatile
    private var lastDeniedAlertTimestamp: Long = 0L

    @Volatile
    private var lastPersistedActivityMs: Long = 0L

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<JarvisFaceSecurityState> = _state.asStateFlow()

    var onUnlockedByFace: ((userName: String) -> Unit)? = null
    var onUnknownFaceDenied: (() -> Unit)? = null

    private fun loadInitialState(nowMs: Long = System.currentTimeMillis()): JarvisFaceSecurityState {
        val savedName = prefs.getString(KEY_USER_NAME, DEFAULT_USER_NAME)?.ifBlank { DEFAULT_USER_NAME }
            ?: DEFAULT_USER_NAME
        val savedTolerance = prefs.getFloat(KEY_TOLERANCE, DEFAULT_TOLERANCE).coerceIn(0.20f, 0.85f)
        val savedRequiredFrames = prefs.getInt(KEY_REQUIRED_FRAMES, DEFAULT_REQUIRED_FRAMES).coerceIn(2, 12)
        val firstSetupDone = prefs.getBoolean(KEY_FIRST_SETUP_COMPLETED, false)
        val manuallyLocked = prefs.getBoolean(KEY_MANUALLY_LOCKED, false)
        var lastActiveMs = prefs.getLong(KEY_LAST_ACTIVE_MS, 0L)
        if (lastActiveMs <= 0L) {
            lastActiveMs = nowMs
            prefs.edit().putLong(KEY_LAST_ACTIVE_MS, lastActiveMs).apply()
        }
        lastPersistedActivityMs = lastActiveMs

        val exceeded24h = firstSetupDone && evaluateInactivityExceeded(lastActiveMs, nowMs)
        val inactivityRestricted = !manuallyLocked && firstSetupDone &&
            (prefs.getBoolean(KEY_INACTIVITY_RESTRICTED, false) || exceeded24h)
        if (exceeded24h) {
            prefs.edit().putBoolean(KEY_INACTIVITY_RESTRICTED, true).apply()
        }

        val descriptor = loadSavedDescriptor()
        referenceDescriptor = descriptor
        val portrait = if (referencePortraitFile.exists()) {
            try {
                BitmapFactory.decodeFile(referencePortraitFile.absolutePath)
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
        val hasRef = descriptor != null
        val banner = buildStatusBanner(
            hasRef = hasRef,
            isUnlocked = false,
            isScanning = false,
            userName = savedName,
            hits = 0,
            required = savedRequiredFrames,
            isManuallyLocked = manuallyLocked,
            isInactivityRestricted = inactivityRestricted
        )
        return JarvisFaceSecurityState(
            hasReferenceFace = hasRef,
            userName = savedName,
            tolerance = savedTolerance,
            requiredFrames = savedRequiredFrames,
            isUnlocked = false,
            isScanningActive = false,
            status = when {
                !hasRef -> FaceSecurityStatus.UNCONFIGURED
                manuallyLocked -> FaceSecurityStatus.LOCKED
                else -> FaceSecurityStatus.LOCKED
            },
            referencePortraitBitmap = portrait,
            statusBannerText = banner,
            firstSetupCompleted = firstSetupDone,
            isManuallyLocked = manuallyLocked,
            isInactivityRestricted = inactivityRestricted,
            lastActiveTimestampMs = lastActiveMs
        )
    }

    private fun loadSavedDescriptor(): FloatArray? {
        val json = prefs.getString(KEY_DESCRIPTOR_JSON, null) ?: return null
        return try {
            val array = JSONArray(json)
            if (array.length() == 0) return null
            FloatArray(array.length()) { index -> array.getDouble(index).toFloat() }
        } catch (_: Exception) {
            null
        }
    }

    private fun saveDescriptor(descriptor: FloatArray, userName: String) {
        val jsonArray = JSONArray()
        descriptor.forEach { jsonArray.put(it.toDouble()) }
        prefs.edit()
            .putString(KEY_DESCRIPTOR_JSON, jsonArray.toString())
            .putString(KEY_USER_NAME, userName)
            .apply()
    }

    fun setScanningActive(active: Boolean) {
        synchronized(stateLock) {
            _state.update { current ->
                val hasRef = referenceDescriptor != null
                val nextStatus = when {
                    !hasRef -> FaceSecurityStatus.UNCONFIGURED
                    current.isUnlocked -> FaceSecurityStatus.AUTHORIZED
                    active -> FaceSecurityStatus.SCANNING
                    else -> FaceSecurityStatus.LOCKED
                }
                current.copy(
                    isScanningActive = active,
                    status = nextStatus,
                    detectedBoxes = if (active) current.detectedBoxes else emptyList(),
                    statusBannerText = buildStatusBanner(
                        hasRef = hasRef,
                        isUnlocked = current.isUnlocked,
                        isScanning = active,
                        userName = current.userName,
                        hits = current.confirmationHits,
                        required = current.requiredFrames,
                        isManuallyLocked = current.isManuallyLocked,
                        isInactivityRestricted = current.isInactivityRestricted
                    )
                )
            }
        }
    }

    fun markFirstSetupCompleted(nowMs: Long = System.currentTimeMillis()) {
        synchronized(stateLock) {
            prefs.edit()
                .putBoolean(KEY_FIRST_SETUP_COMPLETED, true)
                .putLong(KEY_LAST_ACTIVE_MS, nowMs)
                .apply()
            lastPersistedActivityMs = nowMs
            _state.update {
                it.copy(
                    firstSetupCompleted = true,
                    lastActiveTimestampMs = nowMs
                )
            }
        }
    }

    fun recordUserActivity(nowMs: Long = System.currentTimeMillis()) {
        val st = _state.value
        if (st.isManuallyLocked || st.isInactivityRestricted) return
        if (nowMs - lastPersistedActivityMs >= 30_000L) {
            lastPersistedActivityMs = nowMs
            prefs.edit().putLong(KEY_LAST_ACTIVE_MS, nowMs).apply()
        }
        _state.update { it.copy(lastActiveTimestampMs = nowMs) }
    }

    /**
     * Verifica se o usuário ficou 24h+ sem usar o aplicativo.
     * Caso positivo (e não esteja travado manualmente), ativa o modo básico em segundo plano.
     */
    fun checkInactivityPolicy(nowMs: Long = System.currentTimeMillis()): Boolean {
        synchronized(stateLock) {
            val st = _state.value
            if (!st.firstSetupCompleted || st.isManuallyLocked || st.isInactivityRestricted) {
                return st.isInactivityRestricted
            }
            if (evaluateInactivityExceeded(st.lastActiveTimestampMs, nowMs)) {
                prefs.edit().putBoolean(KEY_INACTIVITY_RESTRICTED, true).apply()
                _state.update { current ->
                    current.copy(
                        isInactivityRestricted = true,
                        isUnlocked = false,
                        confirmationHits = 0,
                        statusBannerText = buildStatusBanner(
                            hasRef = current.hasReferenceFace,
                            isUnlocked = false,
                            isScanning = current.isScanningActive,
                            userName = current.userName,
                            hits = 0,
                            required = current.requiredFrames,
                            isManuallyLocked = false,
                            isInactivityRestricted = true
                        )
                    )
                }
                return true
            }
            return false
        }
    }

    internal fun setLastActiveTimestampForTest(timestampMs: Long) {
        synchronized(stateLock) {
            lastPersistedActivityMs = timestampMs
            prefs.edit()
                .putBoolean(KEY_FIRST_SETUP_COMPLETED, true)
                .putLong(KEY_LAST_ACTIVE_MS, timestampMs)
                .putBoolean(KEY_INACTIVITY_RESTRICTED, false)
                .apply()
            _state.update {
                it.copy(
                    firstSetupCompleted = true,
                    isInactivityRestricted = false,
                    lastActiveTimestampMs = timestampMs
                )
            }
        }
    }

    fun updateSettings(
        userName: String? = null,
        tolerance: Float? = null,
        requiredFrames: Int? = null
    ) {
        synchronized(stateLock) {
            val current = _state.value
            val cleanName = (userName ?: current.userName).trim().ifBlank { DEFAULT_USER_NAME }.take(32)
            val cleanTol = (tolerance ?: current.tolerance).coerceIn(0.20f, 0.85f)
            val cleanReq = (requiredFrames ?: current.requiredFrames).coerceIn(2, 12)

            prefs.edit()
                .putString(KEY_USER_NAME, cleanName)
                .putFloat(KEY_TOLERANCE, cleanTol)
                .putInt(KEY_REQUIRED_FRAMES, cleanReq)
                .apply()

            _state.update { st ->
                st.copy(
                    userName = cleanName,
                    tolerance = cleanTol,
                    requiredFrames = cleanReq,
                    statusBannerText = buildStatusBanner(
                        hasRef = st.hasReferenceFace,
                        isUnlocked = st.isUnlocked,
                        isScanning = st.isScanningActive,
                        userName = cleanName,
                        hits = st.confirmationHits,
                        required = cleanReq
                    )
                )
            }
        }
    }

    fun registerReferenceFromUri(uri: Uri, userName: String? = null): Result<String> {
        val bitmap = decodeAndOrientBitmapFromUri(context, uri)
            ?: return Result.failure(IllegalArgumentException("Não foi possível carregar a imagem selecionada."))
        return registerReferencePhoto(bitmap, userName)
    }

    fun registerReferencePhoto(bitmap: Bitmap, userName: String? = null): Result<String> {
        val detected = extractFacesFromBitmap(bitmap, maxFaces = 1).firstOrNull()
            ?: return Result.failure(
                IllegalStateException("Nenhum rosto nítido foi detectado na foto de referência. Escolha uma imagem frontal bem iluminada.")
            )

        val cleanName = (userName ?: _state.value.userName).trim().ifBlank { DEFAULT_USER_NAME }.take(32)
        val portraitThumb = cropFaceThumbnail(bitmap, detected.boxNorm)

        synchronized(stateLock) {
            referenceDescriptor = detected.descriptor
            saveDescriptor(detected.descriptor, cleanName)
            savePortraitThumbnail(portraitThumb)
            lastDeniedAlertTimestamp = 0L

            _state.update { current ->
                current.copy(
                    hasReferenceFace = true,
                    userName = cleanName,
                    confirmationHits = 0,
                    isUnlocked = false,
                    status = if (current.isScanningActive) FaceSecurityStatus.SCANNING else FaceSecurityStatus.LOCKED,
                    referencePortraitBitmap = portraitThumb,
                    lastErrorMessage = null,
                    detectedBoxes = emptyList(),
                    statusBannerText = buildStatusBanner(
                        hasRef = true,
                        isUnlocked = false,
                        isScanning = current.isScanningActive,
                        userName = cleanName,
                        hits = 0,
                        required = current.requiredFrames
                    ),
                    jarvisResponseText = "Rosto de referência de $cleanName salvo localmente com sucesso. Inicie a verificação facial para desbloquear."
                )
            }
        }
        return Result.success("Rosto de referência de $cleanName cadastrado localmente.")
    }

    /**
     * Registra diretamente um descritor pré-computado (útil para testes unitários determinísticos).
     */
    internal fun registerReferenceDescriptorForTest(
        descriptor: FloatArray,
        userName: String = DEFAULT_USER_NAME
    ) {
        synchronized(stateLock) {
            referenceDescriptor = descriptor.copyOf()
            saveDescriptor(descriptor, userName)
            lastDeniedAlertTimestamp = 0L
            _state.update { current ->
                current.copy(
                    hasReferenceFace = true,
                    userName = userName,
                    confirmationHits = 0,
                    isUnlocked = false,
                    status = FaceSecurityStatus.SCANNING,
                    isScanningActive = true,
                    statusBannerText = buildStatusBanner(
                        hasRef = true,
                        isUnlocked = false,
                        isScanning = true,
                        userName = userName,
                        hits = 0,
                        required = current.requiredFrames
                    )
                )
            }
        }
    }

    /**
     * Trava o sistema por solicitação explícita do usuário (exige reconhecimento facial para desbloquear).
     */
    fun lockSystem(): Boolean {
        synchronized(stateLock) {
            val hadUnlocked = _state.value.isUnlocked || !_state.value.isManuallyLocked
            prefs.edit()
                .putBoolean(KEY_MANUALLY_LOCKED, true)
                .putBoolean(KEY_FIRST_SETUP_COMPLETED, true)
                .apply()
            _state.update { current ->
                current.copy(
                    isUnlocked = false,
                    isManuallyLocked = true,
                    firstSetupCompleted = true,
                    confirmationHits = 0,
                    lastDistance = null,
                    detectedBoxes = emptyList(),
                    status = if (current.hasReferenceFace) {
                        if (current.isScanningActive) FaceSecurityStatus.SCANNING else FaceSecurityStatus.LOCKED
                    } else {
                        FaceSecurityStatus.UNCONFIGURED
                    },
                    statusBannerText = buildStatusBanner(
                        hasRef = current.hasReferenceFace,
                        isUnlocked = false,
                        isScanning = current.isScanningActive,
                        userName = current.userName,
                        hits = 0,
                        required = current.requiredFrames,
                        isManuallyLocked = true,
                        isInactivityRestricted = current.isInactivityRestricted
                    ),
                    jarvisResponseText = if (current.hasReferenceFace) {
                        "Sistema bloqueado por sua solicitação. Somente seu rosto desbloqueará o acesso."
                    } else {
                        "Sistema bloqueado. Cadastre e confirme seu rosto para desbloquear."
                    }
                )
            }
            return hadUnlocked
        }
    }

    fun clearReference() {
        synchronized(stateLock) {
            referenceDescriptor = null
            lastDeniedAlertTimestamp = 0L
            prefs.edit().remove(KEY_DESCRIPTOR_JSON).apply()
            if (referencePortraitFile.exists()) {
                referencePortraitFile.delete()
            }
            _state.update { current ->
                current.copy(
                    hasReferenceFace = false,
                    isUnlocked = false,
                    confirmationHits = 0,
                    referencePortraitBitmap = null,
                    detectedBoxes = emptyList(),
                    lastDistance = null,
                    status = FaceSecurityStatus.UNCONFIGURED,
                    statusBannerText = "STATUS: CADASTRE SUA FOTO DE REFERÊNCIA",
                    jarvisResponseText = "Referência facial removida. Nenhum dado biométrico salvo localmente."
                )
            }
        }
    }

    fun setQueryingGemini(querying: Boolean) {
        _state.update { it.copy(isQueryingGemini = querying) }
    }

    fun updateJarvisResponse(text: String, errorMessage: String? = null) {
        _state.update {
            it.copy(
                isQueryingGemini = false,
                jarvisResponseText = text,
                lastErrorMessage = errorMessage
            )
        }
    }

    fun setLastError(errorMessage: String?) {
        _state.update { it.copy(lastErrorMessage = errorMessage) }
    }

    fun setActiveAssistantName(assistantName: String) {
        val clean = assistantName.trim().ifBlank { "Orby" }
        _state.update { current ->
            val updatedResponse = if (
                current.jarvisResponseText.contains("pronto. Cadastre uma foto") ||
                current.jarvisResponseText.contains("Sistema de segurança facial")
            ) {
                "Sistema de segurança facial de $clean pronto. Cadastre uma foto nítida do seu rosto ou capture pela câmera para verificação local."
            } else {
                current.jarvisResponseText
            }
            current.copy(
                activeAssistantName = clean,
                jarvisResponseText = updatedResponse
            )
        }
    }

    /**
     * Analisa um quadro da câmera localmente no dispositivo (zero chamadas contínuas de vídeo para API).
     */
    fun processLiveFrame(frameBitmap: Bitmap, nowMs: Long = System.currentTimeMillis()) {
        val currentState = _state.value
        val ref = referenceDescriptor
        val previewCopy = try {
            frameBitmap.copy(Bitmap.Config.ARGB_8888, false)
        } catch (_: Exception) {
            frameBitmap
        }

        if (ref == null || !currentState.isScanningActive) {
            val previewBoxes = extractFacesFromBitmap(frameBitmap, maxFaces = 2).map { face ->
                FaceDetectionBox(
                    leftNorm = face.boxNorm.left,
                    topNorm = face.boxNorm.top,
                    rightNorm = face.boxNorm.right,
                    bottomNorm = face.boxNorm.bottom,
                    label = if (ref == null) "ROSTO DETECTADO (SEM REF)" else "SISTEMA TRAVADO",
                    authorized = false,
                    distance = 1.0f
                )
            }
            _state.update { st ->
                st.copy(
                    livePreviewBitmap = previewCopy,
                    detectedBoxes = previewBoxes
                )
            }
            return
        }

        val candidates = extractFacesFromBitmap(frameBitmap, maxFaces = 3)
        val boxes = candidates.map { face ->
            val dist = computeFaceDistance(ref, face.descriptor)
            val authorized = dist <= currentState.tolerance
            val label = if (authorized) {
                "${currentState.userName} - AUTORIZADO"
            } else {
                "DESCONHECIDO - NEGADO"
            }
            FaceDetectionBox(
                leftNorm = face.boxNorm.left,
                topNorm = face.boxNorm.top,
                rightNorm = face.boxNorm.right,
                bottomNorm = face.boxNorm.bottom,
                label = label,
                authorized = authorized,
                distance = dist
            )
        }

        val anyAuthorized = boxes.any { it.authorized }
        val minDistance = boxes.minOfOrNull { it.distance }

        val outcome: ConfirmationStepOutcome
        var unlockedUserName: String? = null

        synchronized(stateLock) {
            val latest = _state.value
            outcome = advanceConfirmationState(
                currentHits = latest.confirmationHits,
                requiredFrames = latest.requiredFrames,
                isUnlocked = latest.isUnlocked,
                hasFace = boxes.isNotEmpty(),
                authorized = anyAuthorized,
                currentTimeMs = nowMs,
                lastDeniedAlertMs = lastDeniedAlertTimestamp
            )
            lastDeniedAlertTimestamp = outcome.updatedLastDeniedAlertMs

            val nextStatus = when {
                outcome.isUnlocked -> FaceSecurityStatus.AUTHORIZED
                boxes.isNotEmpty() && !anyAuthorized -> FaceSecurityStatus.DENIED
                else -> FaceSecurityStatus.SCANNING
            }

            if (outcome.becameUnlockedThisFrame) {
                unlockedUserName = latest.userName
                lastPersistedActivityMs = nowMs
                prefs.edit()
                    .putBoolean(KEY_FIRST_SETUP_COMPLETED, true)
                    .putBoolean(KEY_MANUALLY_LOCKED, false)
                    .putBoolean(KEY_INACTIVITY_RESTRICTED, false)
                    .putLong(KEY_LAST_ACTIVE_MS, nowMs)
                    .apply()
            }

            _state.update { st ->
                val newFirstDone = if (outcome.becameUnlockedThisFrame) true else st.firstSetupCompleted
                val newManualLock = if (outcome.becameUnlockedThisFrame) false else st.isManuallyLocked
                val newInactivity = if (outcome.becameUnlockedThisFrame) false else st.isInactivityRestricted
                val newActiveMs = if (outcome.becameUnlockedThisFrame) nowMs else st.lastActiveTimestampMs
                st.copy(
                    livePreviewBitmap = previewCopy,
                    detectedBoxes = boxes,
                    lastDistance = minDistance,
                    confirmationHits = outcome.newHits,
                    isUnlocked = outcome.isUnlocked,
                    status = nextStatus,
                    firstSetupCompleted = newFirstDone,
                    isManuallyLocked = newManualLock,
                    isInactivityRestricted = newInactivity,
                    lastActiveTimestampMs = newActiveMs,
                    lastConfirmedTimestamp = if (outcome.becameUnlockedThisFrame) nowMs else st.lastConfirmedTimestamp,
                    statusBannerText = buildStatusBanner(
                        hasRef = true,
                        isUnlocked = outcome.isUnlocked,
                        isScanning = st.isScanningActive,
                        userName = st.userName,
                        hits = outcome.newHits,
                        required = st.requiredFrames,
                        isManuallyLocked = newManualLock,
                        isInactivityRestricted = newInactivity
                    )
                )
            }
        }

        if (outcome.becameUnlockedThisFrame && unlockedUserName != null) {
            onUnlockedByFace?.invoke(unlockedUserName!!)
        } else if (outcome.shouldTriggerDeniedAlert) {
            onUnknownFaceDenied?.invoke()
        }
    }

    /**
     * Aplica uma observação pré-calculada na máquina de estados (para testes determinísticos).
     */
    internal fun applyObservationForTest(
        hasFace: Boolean,
        candidateDescriptor: FloatArray?,
        nowMs: Long = System.currentTimeMillis()
    ): ConfirmationStepOutcome {
        val ref = referenceDescriptor
        val dist = if (hasFace && ref != null && candidateDescriptor != null) {
            computeFaceDistance(ref, candidateDescriptor)
        } else {
            1.0f
        }
        val authorized = hasFace && ref != null && dist <= _state.value.tolerance

        val outcome: ConfirmationStepOutcome
        var unlockedUser: String? = null
        synchronized(stateLock) {
            val latest = _state.value
            outcome = advanceConfirmationState(
                currentHits = latest.confirmationHits,
                requiredFrames = latest.requiredFrames,
                isUnlocked = latest.isUnlocked,
                hasFace = hasFace,
                authorized = authorized,
                currentTimeMs = nowMs,
                lastDeniedAlertMs = lastDeniedAlertTimestamp
            )
            lastDeniedAlertTimestamp = outcome.updatedLastDeniedAlertMs
            if (outcome.becameUnlockedThisFrame) {
                unlockedUser = latest.userName
                lastPersistedActivityMs = nowMs
                prefs.edit()
                    .putBoolean(KEY_FIRST_SETUP_COMPLETED, true)
                    .putBoolean(KEY_MANUALLY_LOCKED, false)
                    .putBoolean(KEY_INACTIVITY_RESTRICTED, false)
                    .putLong(KEY_LAST_ACTIVE_MS, nowMs)
                    .apply()
            }
            _state.update { st ->
                val newFirstDone = if (outcome.becameUnlockedThisFrame) true else st.firstSetupCompleted
                val newManualLock = if (outcome.becameUnlockedThisFrame) false else st.isManuallyLocked
                val newInactivity = if (outcome.becameUnlockedThisFrame) false else st.isInactivityRestricted
                val newActiveMs = if (outcome.becameUnlockedThisFrame) nowMs else st.lastActiveTimestampMs
                st.copy(
                    confirmationHits = outcome.newHits,
                    isUnlocked = outcome.isUnlocked,
                    lastDistance = if (hasFace) dist else null,
                    firstSetupCompleted = newFirstDone,
                    isManuallyLocked = newManualLock,
                    isInactivityRestricted = newInactivity,
                    lastActiveTimestampMs = newActiveMs,
                    status = when {
                        outcome.isUnlocked -> FaceSecurityStatus.AUTHORIZED
                        hasFace && !authorized -> FaceSecurityStatus.DENIED
                        else -> FaceSecurityStatus.SCANNING
                    },
                    statusBannerText = buildStatusBanner(
                        hasRef = ref != null,
                        isUnlocked = outcome.isUnlocked,
                        isScanning = st.isScanningActive,
                        userName = st.userName,
                        hits = outcome.newHits,
                        required = st.requiredFrames,
                        isManuallyLocked = newManualLock,
                        isInactivityRestricted = newInactivity
                    )
                )
            }
        }

        if (outcome.becameUnlockedThisFrame && unlockedUser != null) {
            onUnlockedByFace?.invoke(unlockedUser!!)
        } else if (outcome.shouldTriggerDeniedAlert) {
            onUnknownFaceDenied?.invoke()
        }
        return outcome
    }

    private fun savePortraitThumbnail(portrait: Bitmap) {
        try {
            FileOutputStream(referencePortraitFile).use { out ->
                portrait.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
        } catch (_: Exception) {
        }
    }

    private data class NormRect(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float
    )

    private data class DetectedFaceSample(
        val boxNorm: NormRect,
        val descriptor: FloatArray
    )

    private fun extractFacesFromBitmap(source: Bitmap, maxFaces: Int): List<DetectedFaceSample> {
        if (source.width < 16 || source.height < 16) return emptyList()

        // android.media.FaceDetector exige Bitmap RGB_565 com largura par
        val evenWidth = (source.width and 1.inv()).coerceAtLeast(16)
        val height = source.height.coerceAtLeast(16)

        val rgb565 = Bitmap.createBitmap(evenWidth, height, Bitmap.Config.RGB_565)
        try {
            val canvas = Canvas(rgb565)
            canvas.drawBitmap(
                source,
                Rect(0, 0, source.width, source.height),
                Rect(0, 0, evenWidth, height),
                null
            )

            val detector = FaceDetector(evenWidth, height, maxFaces)
            val faces = arrayOfNulls<FaceDetector.Face>(maxFaces)
            val foundCount = detector.findFaces(rgb565, faces)
            if (foundCount <= 0) return emptyList()

            val results = mutableListOf<DetectedFaceSample>()
            val midPoint = PointF()
            for (i in 0 until foundCount) {
                val face = faces[i] ?: continue
                if (face.confidence() < 0.30f) continue
                face.getMidPoint(midPoint)
                val eyeDist = face.eyesDistance().coerceAtLeast(8f)

                val leftPx = (midPoint.x - eyeDist * 1.25f).coerceIn(0f, evenWidth - 2f)
                val rightPx = (midPoint.x + eyeDist * 1.25f).coerceIn(leftPx + 8f, evenWidth.toFloat())
                val topPx = (midPoint.y - eyeDist * 1.05f).coerceIn(0f, height - 2f)
                val bottomPx = (midPoint.y + eyeDist * 2.15f).coerceIn(topPx + 8f, height.toFloat())

                val normBox = NormRect(
                    left = (leftPx / evenWidth.toFloat()).coerceIn(0f, 1f),
                    top = (topPx / height.toFloat()).coerceIn(0f, 1f),
                    right = (rightPx / evenWidth.toFloat()).coerceIn(0f, 1f),
                    bottom = (bottomPx / height.toFloat()).coerceIn(0f, 1f)
                )

                val cropX = leftPx.toInt().coerceIn(0, source.width - 2)
                val cropY = topPx.toInt().coerceIn(0, source.height - 2)
                val cropW = (rightPx - leftPx).toInt().coerceIn(4, source.width - cropX)
                val cropH = (bottomPx - topPx).toInt().coerceIn(4, source.height - cropY)

                val faceCrop = Bitmap.createBitmap(source, cropX, cropY, cropW, cropH)
                val normalizedCrop = Bitmap.createScaledBitmap(faceCrop, DESCRIPTOR_GRID, DESCRIPTOR_GRID, true)
                if (faceCrop !== normalizedCrop && !faceCrop.isRecycled) {
                    faceCrop.recycle()
                }
                val pixels = IntArray(DESCRIPTOR_GRID * DESCRIPTOR_GRID)
                normalizedCrop.getPixels(pixels, 0, DESCRIPTOR_GRID, 0, 0, DESCRIPTOR_GRID, DESCRIPTOR_GRID)
                if (!normalizedCrop.isRecycled) {
                    normalizedCrop.recycle()
                }

                val descriptor = computeDescriptorFromPixels(pixels, DESCRIPTOR_GRID, DESCRIPTOR_GRID)
                results.add(DetectedFaceSample(normBox, descriptor))
            }
            return results
        } catch (_: Exception) {
            return emptyList()
        } finally {
            if (!rgb565.isRecycled) {
                rgb565.recycle()
            }
        }
    }

    private fun cropFaceThumbnail(source: Bitmap, box: NormRect): Bitmap {
        val x = (box.left * source.width).toInt().coerceIn(0, (source.width - 4).coerceAtLeast(0))
        val y = (box.top * source.height).toInt().coerceIn(0, (source.height - 4).coerceAtLeast(0))
        val w = ((box.right - box.left) * source.width).toInt().coerceIn(4, source.width - x)
        val h = ((box.bottom - box.top) * source.height).toInt().coerceIn(4, source.height - y)
        return try {
            val crop = Bitmap.createBitmap(source, x, y, w, h)
            val thumb = Bitmap.createScaledBitmap(crop, 160, 160, true)
            if (crop !== thumb && !crop.isRecycled) crop.recycle()
            thumb
        } catch (_: Exception) {
            Bitmap.createScaledBitmap(source, 160, 160, true)
        }
    }

    companion object {
        private const val PREFS_NAME = "jarvis_face_security_prefs"
        private const val REFERENCE_PHOTO_FILE = "jarvis_face_ref.jpg"
        private const val KEY_DESCRIPTOR_JSON = "reference_descriptor_json"
        private const val KEY_USER_NAME = "reference_user_name"
        private const val KEY_TOLERANCE = "face_match_tolerance"
        private const val KEY_REQUIRED_FRAMES = "face_required_frames"
        private const val KEY_FIRST_SETUP_COMPLETED = "first_setup_completed"
        private const val KEY_MANUALLY_LOCKED = "is_manually_locked"
        private const val KEY_INACTIVITY_RESTRICTED = "is_inactivity_restricted"
        private const val KEY_LAST_ACTIVE_MS = "last_active_timestamp_ms"

        const val DEFAULT_USER_NAME = "Senhor"
        const val DEFAULT_TOLERANCE = 0.50f
        const val DEFAULT_REQUIRED_FRAMES = 6
        const val DENIED_SPEECH_COOLDOWN_MS = 5000L
        const val INACTIVITY_THRESHOLD_MS = 24L * 60L * 60L * 1000L // 1 dia inteiro (24 horas)
        private const val DESCRIPTOR_GRID = 20

        fun evaluateInactivityExceeded(
            lastActiveMs: Long,
            nowMs: Long,
            thresholdMs: Long = INACTIVITY_THRESHOLD_MS
        ): Boolean {
            if (lastActiveMs <= 0L) return false
            return (nowMs - lastActiveMs) >= thresholdMs
        }

        fun buildStatusBanner(
            hasRef: Boolean,
            isUnlocked: Boolean,
            isScanning: Boolean,
            userName: String,
            hits: Int,
            required: Int,
            isManuallyLocked: Boolean = false,
            isInactivityRestricted: Boolean = false
        ): String = when {
            !hasRef && isManuallyLocked -> "STATUS: BLOQUEADO • CADASTRE SEU ROSTO"
            !hasRef -> "STATUS: CADASTRE SUA FOTO DE REFERÊNCIA"
            isUnlocked -> "STATUS: DESBLOQUEADO ($userName) | Mandar comando | Travar"
            isManuallyLocked && isScanning -> "STATUS: BLOQUEADO • ESCANEANDO ($hits/$required)"
            isManuallyLocked -> "STATUS: BLOQUEADO ($userName) • EXIGE ROSTO"
            isInactivityRestricted && isScanning -> "STATUS: MODO BÁSICO (24h+) • ESCANEANDO ($hits/$required)"
            isInactivityRestricted -> "STATUS: MODO BÁSICO (24h+ INATIVO)"
            isScanning -> "STATUS: ESCANEANDO ($hits/$required)"
            else -> "STATUS: TRAVADO ($userName)"
        }

        fun advanceConfirmationState(
            currentHits: Int,
            requiredFrames: Int,
            isUnlocked: Boolean,
            hasFace: Boolean,
            authorized: Boolean,
            currentTimeMs: Long,
            lastDeniedAlertMs: Long,
            deniedCooldownMs: Long = DENIED_SPEECH_COOLDOWN_MS
        ): ConfirmationStepOutcome {
            if (isUnlocked) {
                return ConfirmationStepOutcome(
                    newHits = requiredFrames,
                    isUnlocked = true,
                    becameUnlockedThisFrame = false,
                    shouldTriggerDeniedAlert = false,
                    updatedLastDeniedAlertMs = lastDeniedAlertMs
                )
            }

            if (!hasFace) {
                return ConfirmationStepOutcome(
                    newHits = max(0, currentHits - 1),
                    isUnlocked = false,
                    becameUnlockedThisFrame = false,
                    shouldTriggerDeniedAlert = false,
                    updatedLastDeniedAlertMs = lastDeniedAlertMs
                )
            }

            if (authorized) {
                val nextHits = (currentHits + 1).coerceAtMost(requiredFrames)
                val unlockedNow = nextHits >= requiredFrames
                return ConfirmationStepOutcome(
                    newHits = nextHits,
                    isUnlocked = unlockedNow,
                    becameUnlockedThisFrame = unlockedNow,
                    shouldTriggerDeniedAlert = false,
                    updatedLastDeniedAlertMs = lastDeniedAlertMs
                )
            } else {
                val nextHits = max(0, currentHits - 1)
                val shouldAlert = (currentTimeMs - lastDeniedAlertMs) > deniedCooldownMs
                return ConfirmationStepOutcome(
                    newHits = nextHits,
                    isUnlocked = false,
                    becameUnlockedThisFrame = false,
                    shouldTriggerDeniedAlert = shouldAlert,
                    updatedLastDeniedAlertMs = if (shouldAlert) currentTimeMs else lastDeniedAlertMs
                )
            }
        }

        /**
         * Gera descritor facial L2-normalizado a partir de grade ARGB alinhada aos olhos:
         * combina luminância normalizada (zero-mean/unit-variance) + gradientes horizontais e verticais.
         */
        fun computeDescriptorFromPixels(pixels: IntArray, width: Int, height: Int): FloatArray {
            val count = width * height
            if (count <= 0 || pixels.size < count) return FloatArray(0)

            val gray = FloatArray(count)
            var sum = 0f
            for (i in 0 until count) {
                val c = pixels[i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val lum = 0.299f * r + 0.587f * g + 0.114f * b
                gray[i] = lum
                sum += lum
            }

            val mean = sum / count.toFloat()
            var sqSum = 0f
            for (i in 0 until count) {
                val d = gray[i] - mean
                gray[i] = d
                sqSum += d * d
            }
            val stdDev = sqrt(sqSum / count.toFloat()).coerceAtLeast(1e-4f)
            for (i in 0 until count) {
                gray[i] /= stdDev
            }

            // Vetor combinado: luminância normalizada + gradiente horizontal + gradiente vertical
            val descriptor = FloatArray(count * 3)
            var normSq = 0f
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val idx = y * width + x
                    val left = gray[y * width + max(0, x - 1)]
                    val right = gray[y * width + min(width - 1, x + 1)]
                    val top = gray[max(0, y - 1) * width + x]
                    val bottom = gray[min(height - 1, y + 1) * width + x]

                    val gx = (right - left) * 0.65f
                    val gy = (bottom - top) * 0.65f
                    val lVal = gray[idx]

                    descriptor[idx] = lVal
                    descriptor[count + idx] = gx
                    descriptor[count * 2 + idx] = gy

                    normSq += lVal * lVal + gx * gx + gy * gy
                }
            }

            val norm = sqrt(normSq).coerceAtLeast(1e-6f)
            for (i in descriptor.indices) {
                descriptor[i] /= norm
            }
            return descriptor
        }

        /**
         * Calcula distância calibrada para compatibilidade direta com `tolerancia = 0.50f`.
         * Retorna ~0.0 para rostos idênticos e >0.55 para rostos distintos.
         */
        fun computeFaceDistance(reference: FloatArray, candidate: FloatArray): Float {
            if (reference.isEmpty() || reference.size != candidate.size) return 1.0f
            var dot = 0f
            var normA = 0f
            var normB = 0f
            for (i in reference.indices) {
                val a = reference[i]
                val b = candidate[i]
                dot += a * b
                normA += a * a
                normB += b * b
            }
            val denom = (sqrt(normA) * sqrt(normB)).coerceAtLeast(1e-6f)
            val cosSim = (dot / denom).coerceIn(-1f, 1f)
            val unitEuclidean = sqrt(max(0f, 2f * (1f - cosSim)))
            return (unitEuclidean * 0.72f).coerceIn(0f, 1.5f)
        }

        fun decodeAndOrientBitmapFromUri(context: Context, uri: Uri): Bitmap? {
            return try {
                val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        val w = info.size.width.coerceAtLeast(1)
                        val h = info.size.height.coerceAtLeast(1)
                        val maxDim = max(w, h)
                        if (maxDim > 720) {
                            val scale = 720f / maxDim.toFloat()
                            decoder.setTargetSize(
                                (w * scale).toInt().coerceAtLeast(16),
                                (h * scale).toInt().coerceAtLeast(16)
                            )
                        }
                    }
                } else {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                } ?: return null

                val maxDim = max(raw.width, raw.height)
                if (maxDim <= 720) {
                    raw
                } else {
                    val scale = 720f / maxDim.toFloat()
                    val scaled = Bitmap.createScaledBitmap(
                        raw,
                        (raw.width * scale).toInt().coerceAtLeast(16),
                        (raw.height * scale).toInt().coerceAtLeast(16),
                        true
                    )
                    if (scaled !== raw && !raw.isRecycled) raw.recycle()
                    scaled
                }
            } catch (_: Exception) {
                null
            }
        }
    }
}
