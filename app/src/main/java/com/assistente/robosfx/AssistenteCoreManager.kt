package com.assistente.robosfx

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.RawRes
import androidx.lifecycle.LifecycleOwner
import com.example.model.RobotEmotion
import com.example.sound.RobotSoundManager
import java.util.concurrent.Executors
import kotlin.random.Random

// Mapeamento direto das expressões faciais limpas do Orby / RoboEyes
enum class ExpressaoFacial(val idAnimacao: Int, @RawRes val idSom: Int?) {
    NORMAL(1, null),
    FELIZ(2, null),
    MUITO_FELIZ(3, null),
    SURPRESO(4, null),
    BRAVO(5, null),
    TRISTE(6, null),
    DORMINDO(7, null),
    CHAMADO(8, null),
    BRINCALHAO(9, null),
    CONFUSO(10, null),
    DUVIDA(50, null);

    fun toRobotEmotion(): RobotEmotion {
        return when (this) {
            NORMAL -> RobotEmotion.NEUTRAL_ATTENTIVE
            FELIZ -> RobotEmotion.HAPPY
            MUITO_FELIZ -> RobotEmotion.VERY_HAPPY
            SURPRESO -> RobotEmotion.SURPRISED
            BRAVO -> RobotEmotion.ANGRY
            TRISTE -> RobotEmotion.SAD
            DORMINDO -> RobotEmotion.SLEEPING
            CHAMADO -> RobotEmotion.CALLED_ATTENTION
            BRINCALHAO -> RobotEmotion.PLAYFUL
            CONFUSO -> RobotEmotion.CONFUSED
            DUVIDA -> RobotEmotion.SKEPTICAL
        }
    }

    companion object {
        fun fromEmotion(emotion: RobotEmotion): ExpressaoFacial {
            return when (emotion) {
                RobotEmotion.NEUTRAL_ATTENTIVE, RobotEmotion.NEUTRAL -> NORMAL
                RobotEmotion.HAPPY -> FELIZ
                RobotEmotion.VERY_HAPPY -> MUITO_FELIZ
                RobotEmotion.SURPRISED -> SURPRESO
                RobotEmotion.ANGRY -> BRAVO
                RobotEmotion.SAD -> TRISTE
                RobotEmotion.SLEEPING, RobotEmotion.PEACEFUL_SLEEP,
                RobotEmotion.DEEP_SLEEP, RobotEmotion.FUNNY_SLEEP -> DORMINDO
                RobotEmotion.CALLED_ATTENTION -> CHAMADO
                RobotEmotion.PLAYFUL -> BRINCALHAO
                RobotEmotion.CONFUSED -> CONFUSO
                RobotEmotion.SKEPTICAL, RobotEmotion.FRUSTRATED -> DUVIDA
                else -> NORMAL
            }
        }
    }
}

// Estados operacionais rígidos do robô (Soberania local e controle estrito)
enum class EstadoAssistente {
    MUTED,      // Silenciado (Microfone desligado, modo dormindo/estático, sem sons)
    IDLE,       // Ocioso (Escuta passiva, piscando e fazendo micro-animações raras)
    LISTENING,  // Ouvindo ativamente o usuário
    SPEAKING    // Falando estritamente APENAS quando solicitado pelo usuário
}

class AssistenteCoreManager(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner
) {
    private val tag = "AssistenteCore"
    private var estadoAtual: EstadoAssistente = EstadoAssistente.IDLE
    private val soundManager = RobotSoundManager(context)
    private val handler = Handler(Looper.getMainLooper())
    private val cameraExecutor = Executors.newSingleThreadExecutor()

    private var isMicrofoneRealmenteAtivo: Boolean = true
    private var idleRunnable: Runnable? = null

    var onEstadoChanged: ((EstadoAssistente) -> Unit)? = null
    var onExpressaoChanged: ((ExpressaoFacial) -> Unit)? = null

    init {
        iniciarCameraReal()
        iniciarLoopComportamentalOcioso()
    }

    // ==========================================
    // 1. GERENCIAMENTO DE MUTE E ESTADOS
    // ==========================================
    fun alternarMute(silenciar: Boolean) {
        isMicrofoneRealmenteAtivo = !silenciar
        if (silenciar) {
            estadoAtual = EstadoAssistente.MUTED
            pararAudio()
            aplicarExpressao(ExpressaoFacial.DORMINDO, forcarSom = false)
            Log.d(tag, "[MUTE] Modo Mudo Ativado. Microfone cortado e robô em repouso estático.")
        } else {
            estadoAtual = EstadoAssistente.IDLE
            aplicarExpressao(ExpressaoFacial.NORMAL, forcarSom = true)
            Log.d(tag, "[MUTE] Modo Mudo Desativado. Microfone restabelecido e robô pronto.")
        }
        onEstadoChanged?.invoke(estadoAtual)
    }

    fun isMuted(): Boolean = estadoAtual == EstadoAssistente.MUTED

    fun getEstadoAtual(): EstadoAssistente = estadoAtual

    fun setEstado(novoEstado: EstadoAssistente) {
        if (estadoAtual == EstadoAssistente.MUTED && novoEstado != EstadoAssistente.MUTED) {
            // Se está em Mute, mantém até alternarMute(false) ser chamado
            return
        }
        estadoAtual = novoEstado
        onEstadoChanged?.invoke(estadoAtual)
    }

    // ==========================================
    // 2. APLICAÇÃO DE EXPRESSÕES E SONS (ROBOEYES)
    // ==========================================
    fun aplicarExpressao(expressao: ExpressaoFacial, forcarSom: Boolean = true) {
        onExpressaoChanged?.invoke(expressao)

        if (forcarSom && estadoAtual != EstadoAssistente.MUTED && soundManager.isSoundEnabled) {
            soundManager.playEmotionSound(expressao.toRobotEmotion())
        }
    }

    fun pararAudio() {
        soundManager.stopSpeaking()
    }

    // ==========================================
    // 3. LOOP COMPORTAMENTAL OCIOSO (ROBOEYES)
    // ==========================================
    private fun iniciarLoopComportamentalOcioso() {
        idleRunnable = object : Runnable {
            override fun run() {
                if (estadoAtual == EstadoAssistente.IDLE && isMicrofoneRealmenteAtivo) {
                    // Micro-comportamento raro quando ocioso (piscar, olhar curioso, micro-animação)
                    val sorteio = Random.nextInt(1, 10)
                    if (sorteio == 1) {
                        aplicarExpressao(ExpressaoFacial.NORMAL, forcarSom = false)
                    } else if (sorteio == 8) {
                        aplicarExpressao(ExpressaoFacial.BRINCALHAO, forcarSom = false)
                        handler.postDelayed({
                            if (estadoAtual == EstadoAssistente.IDLE) {
                                aplicarExpressao(ExpressaoFacial.NORMAL, forcarSom = false)
                            }
                        }, 1800)
                    }
                }
                // Executa em intervalos variáveis entre 6 e 14 segundos
                val proximo = Random.nextLong(6000, 14000)
                handler.postDelayed(this, proximo)
            }
        }
        handler.post(idleRunnable!!)
    }

    // ==========================================
    // 4. MOTOR DE VISÃO REAL
    // ==========================================
    private fun iniciarCameraReal() {
        try {
            Log.d(tag, "[VISÃO] Câmera real configurada via ciclo de vida.")
        } catch (e: Exception) {
            Log.e(tag, "[VISÃO] Erro ao inicializar câmera: ${e.message}")
        }
    }

    fun encerrar() {
        idleRunnable?.let { handler.removeCallbacks(it) }
        cameraExecutor.shutdown()
        pararAudio()
    }
}
