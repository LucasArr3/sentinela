package com.lucasarr.treino

import android.graphics.Bitmap
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.io.File
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/** Fotografa as telas do relógio. */
@RunWith(AndroidJUnit4::class)
class TelasTest {
    private val instrumento = InstrumentationRegistry.getInstrumentation()
    private val aparelho = UiDevice.getInstance(instrumento)

    private fun foto(nome: String) {
        Thread.sleep(1500)
        val pasta = File(instrumento.targetContext.filesDir, "telas").apply { mkdirs() }
        File(pasta, "$nome.png").outputStream().use {
            instrumento.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun tocar(texto: String) {
        val alvo = aparelho.wait(Until.findObject(By.text(texto)), 20_000)
        assertNotNull("Não achei: $texto", alvo)
        alvo.click()
        Thread.sleep(900)
    }

    private fun pular() {
        val alvo = aparelho.wait(Until.findObject(By.desc("Pular")), 20_000)
        assertNotNull("Não achei: Pular", alvo)
        alvo.click()
        Thread.sleep(900)
    }

    private fun deslizar() {
        val y = aparelho.displayHeight / 2
        aparelho.swipe(aparelho.displayWidth * 85 / 100, y, aparelho.displayWidth * 15 / 100, y, 12)
        Thread.sleep(900)
    }

    private fun subir() {
        val x = aparelho.displayWidth / 2
        aparelho.swipe(x, aparelho.displayHeight * 80 / 100, x, aparelho.displayHeight * 20 / 100, 12)
        Thread.sleep(900)
    }

    private fun voltarPagina() {
        val y = aparelho.displayHeight / 2
        aparelho.swipe(aparelho.displayWidth * 15 / 100, y, aparelho.displayWidth * 85 / 100, y, 12)
        Thread.sleep(900)
    }

    @Test fun fotografarTelas() {
        ActivityScenario.launch(MainActivity::class.java).use {
            aparelho.wait(Until.findObject(By.text("Musculação")), 30_000)
            foto("relogio-0-inicio")
            instrumento.runOnMainSync { Acoes.ajustar { it.copy(cor = CorTema.AZUL_FORTE) } }
            foto("relogio-0b-inicio-azul")
            tocar("Mais")
            foto("relogio-0d-mais")
            aparelho.pressBack()
            Thread.sleep(900)
            tocar("Corrida")
            foto("relogio-0c-gps")
            aparelho.pressBack()
            Thread.sleep(900)
            instrumento.runOnMainSync { Acoes.ajustar { it.copy(cor = CorTema.VERDE) } }
            instrumento.runOnMainSync { Acoes.usarPrograma(Ficha.inicial) }
            tocar("Musculação")
            aparelho.wait(Until.findObject(By.text("Peito e tríceps")), 30_000)
            foto("relogio-1-treinos")
            tocar("Peito e tríceps")
            foto("relogio-2-exercicios")
            tocar("▶ Iniciar treino")
            foto("relogio-3-serie")
            tocar("kg")
            foto("relogio-3b-ajuste")
            tocar("Digitar")
            tocar("4")
            tocar("2")
            foto("relogio-3c-teclado")
            tocar("OK")
            tocar("OK")
            tocar("Concluir")
            foto("relogio-4-descanso")
            repeat(3) {
                pular()
                tocar("Concluir")
            }
            foto("relogio-5-proximo")
            EstiloDescanso.entries.forEach { e ->
                Acoes.ajustar { it.copy(estiloDescanso = e) }
                foto("relogio-estilo-novo-${e.ordinal}")
            }
            pular()
            tocar("Concluir")
            EstiloDescanso.entries.forEach { e ->
                Acoes.ajustar { it.copy(estiloDescanso = e) }
                foto("relogio-estilo-serie-${e.ordinal}")
            }
            Acoes.ajustar { it.copy(estiloDescanso = EstiloDescanso.ORIGINAL) }
            deslizar()
            foto("relogio-6-como-fazer")
            deslizar()
            foto("relogio-7-opcoes")
            instrumento.runOnMainSync {
                Acoes.apagarSessao(Regras.sessaoAberta(Repositorio.dados)!!.id)
                CardioEmAndamento.comecar(instrumento.targetContext, CAMINHADA)
                listOf(0.0 to 0.0, 0.002 to 0.001, 0.003 to 0.003, 0.001 to 0.004, -0.001 to 0.002).forEach { (a, o) ->
                    CardioEmAndamento.medirPonto(-27.6 + a, -48.5 + o)
                }
                CardioEmAndamento.medirFc(142)
            }
            foto("relogio-8a-cardio")
            listOf("8b-zonas", "8c-quatro", "8d-mapa", "8e-corrida", "8g-batimentos", "8h-resumo").forEach {
                subir()
                foto("relogio-$it")
            }
            voltarPagina()
            foto("relogio-8f-botoes")
            tocar("⚑")
            foto("relogio-9-cardio-fim")
        }
    }
}
