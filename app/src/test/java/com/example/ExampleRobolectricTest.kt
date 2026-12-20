package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.OfflineBotBrain
import com.example.model.RobotEmotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context matches Vorqen`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Vorqen", appName)
    }

    @Test
    fun `verify all 56 emotions are registered and contiguous`() {
        assertEquals(56, RobotEmotion.entries.size)
        for (i in 1..56) {
            val emotion = RobotEmotion.fromId(i)
            assertEquals(i, emotion.id)
            assertTrue(emotion.title.isNotBlank())
            assertTrue(emotion.meaning.isNotBlank())
        }
    }

    @Test
    fun `verify offline bot brain responds without API calls`() = kotlinx.coroutines.runBlocking {
        val greeting = OfflineBotBrain.respond("Olá amigo!")
        assertNotNull(greeting)
        assertTrue(greeting.text.isNotBlank())

        val joke = OfflineBotBrain.respond("Conta uma piada")
        assertNotNull(joke)
        assertTrue(joke.text.isNotBlank())

        val sleep = OfflineBotBrain.respond("Hora de dormir")
        assertNotNull(sleep)
        assertTrue(sleep.text.isNotBlank())
    }

    @Test
    fun `verify gemini error formatter surfaces underlying cause`() {
        val wrapped = RuntimeException(
            "Something unexpected happened.",
            java.net.UnknownHostException("Unable to resolve host")
        )
        val formatted = com.example.ai.GeminiBotService.formatUserVisibleError(wrapped)
        assertTrue(formatted.contains("Unable to resolve host"))
        assertTrue(formatted.contains("UnknownHostException"))
    }

    @Test
    fun `verify assistant personas cycle through Orby Nexus and Aurora`() {
        val first = com.example.model.AssistantPersona.ORBY
        val second = first.next()
        val third = second.next()
        assertEquals(com.example.model.AssistantPersona.NEXUS, second)
        assertEquals(com.example.model.AssistantPersona.AURORA, third)
        assertEquals(com.example.model.AssistantPersona.ORBY, third.next())
        assertEquals("Precisão prática, lucidez e leveza", third.subtitle)
        assertEquals("Companheiro ágil e expressivo", first.subtitle)
        assertEquals("Núcleo tático e analítico", second.subtitle)
    }

    @Test
    fun `verify web search query cleaner strips internet filler phrases`() {
        val cleaned = com.example.ai.WikipediaWebSearch.cleanSearchQuery(
            "Pesquise na internet quem ganhou a copa do mundo de 2002 pra mim?"
        )
        assertEquals("quem ganhou a copa do mundo de 2002", cleaned)
    }

    @Test
    fun `verify web search context formatting includes sources and snippets`() {
        val formatted = com.example.ai.InAppWebSearchEngine.formatContextForGemini(
            listOf(
                com.example.ai.WebSearchResultItem(
                    title = "Copa do Mundo de 2002",
                    snippet = "O Brasil conquistou o pentacampeonato em 2002.",
                    source = "Wikipedia",
                    url = "https://pt.wikipedia.org/wiki/Copa_do_Mundo_FIFA_de_2002"
                )
            )
        )
        assertTrue(formatted.contains("[Wikipedia]"))
        assertTrue(formatted.contains("pentacampeonato"))
    }

    @Test
    fun `verify telemetry realtime context includes date location and weather fields`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val telemetry = com.example.modules.SystemTelemetryManager(context)
        val summary = telemetry.buildRealtimeContextSummary()
        assertTrue(summary.contains("Data e hora locais:"))
        assertTrue(summary.contains("Localização do usuário:"))
        assertTrue(summary.contains("Clima local atual:"))
        assertTrue(summary.contains("Aparelho: bateria em"))
    }

    @Test
    fun `verify gemini tts voice defaults match each assistant personality`() {
        assertEquals("Puck", com.example.ai.GeminiTtsEngine.defaultVoiceFor(com.example.model.AssistantPersona.ORBY))
        assertEquals("Orus", com.example.ai.GeminiTtsEngine.defaultVoiceFor(com.example.model.AssistantPersona.NEXUS))
        assertEquals("Aoede", com.example.ai.GeminiTtsEngine.defaultVoiceFor(com.example.model.AssistantPersona.AURORA))
        assertTrue(com.example.ai.GeminiTtsEngine.AVAILABLE_VOICES.any { it.id == "Puck" })
        assertTrue(com.example.ai.GeminiTtsEngine.AVAILABLE_VOICES.any { it.id == "Orus" })
        assertTrue(com.example.ai.GeminiTtsEngine.AVAILABLE_VOICES.any { it.id == "Aoede" })
    }

    @Test
    fun `verify local face distance distinguishes identical vs contrasting descriptors`() {
        val w = 20
        val h = 20
        val faceA = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            val luma = if ((x in 4..7 || x in 12..15) && y in 5..8) 30 else 200
            (0xFF shl 24) or (luma shl 16) or (luma shl 8) or luma
        }
        val faceB = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            val luma = if ((x in 4..7 || x in 12..15) && y in 5..8) 220 else 40
            (0xFF shl 24) or (luma shl 16) or (luma shl 8) or luma
        }

        val descA = com.example.vision.LocalFaceSecurityManager.computeDescriptorFromPixels(faceA, w, h)
        val descB = com.example.vision.LocalFaceSecurityManager.computeDescriptorFromPixels(faceB, w, h)

        val sameDist = com.example.vision.LocalFaceSecurityManager.computeFaceDistance(descA, descA)
        val diffDist = com.example.vision.LocalFaceSecurityManager.computeFaceDistance(descA, descB)

        assertTrue("Identical face distance should be <= 0.50 but was $sameDist", sameDist <= 0.50f)
        assertTrue("Contrasting face distance should exceed 0.50 but was $diffDist", diffDist > 0.50f)
    }

    @Test
    fun `verify jarvis face confirmation unlocks at 6 frames enforces denied cooldown and locks cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = com.example.vision.LocalFaceSecurityManager(context)
        manager.clearReference()

        val ref = FloatArray(1200) { i -> if (i % 2 == 0) 0.5f else -0.5f }
        val other = FloatArray(1200) { i -> if (i % 2 == 0) -0.5f else 0.5f }
        manager.registerReferenceDescriptorForTest(ref, "Senhor")

        var unlockCount = 0
        var deniedCount = 0
        manager.onUnlockedByFace = { unlockCount++ }
        manager.onUnknownFaceDenied = { deniedCount++ }

        // Desconhecido deve disparar 1 alerta e respeitar cooldown de 5s
        manager.applyObservationForTest(hasFace = true, candidateDescriptor = other, nowMs = 10_000L)
        manager.applyObservationForTest(hasFace = true, candidateDescriptor = other, nowMs = 12_000L)
        assertEquals(1, deniedCount)

        // 5 quadros autorizados não devem desbloquear ainda
        repeat(5) { step ->
            val outcome = manager.applyObservationForTest(
                hasFace = true,
                candidateDescriptor = ref,
                nowMs = 20_000L + step * 350L
            )
            assertEquals(false, outcome.isUnlocked)
        }
        assertEquals(0, unlockCount)
        assertEquals(5, manager.state.value.confirmationHits)

        // 6o quadro desbloqueia e dispara callback pontual uma única vez
        val unlockOutcome = manager.applyObservationForTest(
            hasFace = true,
            candidateDescriptor = ref,
            nowMs = 22_000L
        )
        assertTrue(unlockOutcome.isUnlocked)
        assertTrue(unlockOutcome.becameUnlockedThisFrame)
        assertEquals(1, unlockCount)
        assertTrue(manager.state.value.statusBannerText.contains("DESBLOQUEADO (Senhor)"))

        // Trava o sistema e valida reset
        assertTrue(manager.lockSystem())
        assertEquals(false, manager.state.value.isUnlocked)
        assertEquals(0, manager.state.value.confirmationHits)
    }

    @Test
    fun `verify jarvis face security storage preserves existing assistant memory untouched`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val memory = com.example.modules.LocalMemoryManager(context)
        assertTrue(memory.lembrarFato("cor favorita", "ciano"))
        assertTrue(memory.salvarLembrete("revisar projetos"))

        val manager = com.example.vision.LocalFaceSecurityManager(context)
        manager.registerReferenceDescriptorForTest(FloatArray(1200) { 0.1f }, "Senhor")
        manager.clearReference()

        val savedFacts = memory.carregarMemoria()
        val savedReminders = memory.consultarLembretes()
        assertEquals("ciano", savedFacts["cor favorita"])
        assertTrue(savedReminders.contains("revisar projetos"))
    }

    @Test
    fun `verify first launch explicit lock and 24h inactivity basic vs precise policies`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("jarvis_face_security_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        val initialManager = com.example.vision.LocalFaceSecurityManager(context)
        assertEquals(false, initialManager.state.value.firstSetupCompleted)
        assertEquals(false, initialManager.state.value.isManuallyLocked)
        assertEquals(false, initialManager.state.value.isInactivityRestricted)

        // Simula conclusão no primeiro acesso via reconhecimento facial
        val ref = FloatArray(1200) { 0.4f }
        initialManager.registerReferenceDescriptorForTest(ref, "Senhor")
        repeat(6) { step ->
            initialManager.applyObservationForTest(
                hasFace = true,
                candidateDescriptor = ref,
                nowMs = 1_000_000L + step * 350L
            )
        }
        assertTrue(initialManager.state.value.firstSetupCompleted)

        // Bloqueio explícito persiste após recriar o gerenciador e só desbloqueia com o rosto
        initialManager.lockSystem()
        val reloadedLocked = com.example.vision.LocalFaceSecurityManager(context)
        assertTrue(reloadedLocked.state.value.isManuallyLocked)
        assertEquals(false, reloadedLocked.state.value.isUnlocked)
        reloadedLocked.setScanningActive(true)
        repeat(6) { step ->
            reloadedLocked.applyObservationForTest(
                hasFace = true,
                candidateDescriptor = ref,
                nowMs = 2_000_000L + step * 350L
            )
        }
        assertEquals(false, reloadedLocked.state.value.isManuallyLocked)
        assertTrue(reloadedLocked.state.value.isUnlocked)

        // Inatividade de 24 horas ativa Modo Básico sem travar comandos simples, exigindo rosto nos precisos
        val baseTime = 10_000_000L
        reloadedLocked.setLastActiveTimestampForTest(baseTime)
        assertEquals(false, reloadedLocked.checkInactivityPolicy(baseTime + 23L * 60L * 60L * 1000L))
        assertTrue(reloadedLocked.checkInactivityPolicy(baseTime + 24L * 60L * 60L * 1000L))
        assertTrue(reloadedLocked.state.value.isInactivityRestricted)

        // Verifica filtros de modo básico vs preciso e bloqueio explícito
        assertTrue(com.example.viewmodel.RobotViewModel.isExplicitLockCommand("bloquear sistema"))
        assertTrue(com.example.viewmodel.RobotViewModel.isExplicitLockCommand("travar"))
        assertTrue(com.example.viewmodel.RobotViewModel.isBasicAllowedIn24hStandby("oi tudo bem"))
        assertTrue(com.example.viewmodel.RobotViewModel.isBasicAllowedIn24hStandby("que horas são"))
        assertEquals(false, com.example.viewmodel.RobotViewModel.isBasicAllowedIn24hStandby("enviar email para equipe"))
        assertEquals(false, com.example.viewmodel.RobotViewModel.isBasicAllowedIn24hStandby("pesquise sobre física quântica"))
    }
}
