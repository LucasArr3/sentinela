package com.lucasarr.treino

import android.graphics.Bitmap
import android.graphics.Point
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

/** Passeia pelo app e fotografa cada tela. Também confere que os botões principais respondem. */
@RunWith(AndroidJUnit4::class)
class TelasTest {
    private val instrumento = InstrumentationRegistry.getInstrumentation()
    private val aparelho = UiDevice.getInstance(instrumento)

    private fun foto(nome: String, espera: Long = 1500) {
        Thread.sleep(espera)
        val pasta = File(instrumento.targetContext.filesDir, "telas").apply { mkdirs() }
        File(pasta, "$nome.png").outputStream().use {
            instrumento.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun tocar(texto: String) {
        val alvo = aparelho.wait(Until.findObject(By.text(texto)), 15_000)
        assertNotNull("Não achei: $texto", alvo)
        alvo.click()
        Thread.sleep(700)
    }

    private fun desc(texto: String) =
        aparelho.wait(Until.findObject(By.desc(texto)), 20_000).also { assertNotNull("Não achei: $texto", it) }

    @Test fun fotografarTelas() {
        ActivityScenario.launch(MainActivity::class.java).use {
            aparelho.wait(Until.findObject(By.text("Iniciar")), 30_000)
            foto("01-inicio")
            tocar("Iniciar")
            foto("02-treino")
            // Digita a carga na 1ª série: deve repetir nas outras.
            desc("kg série 1").click()
            Thread.sleep(900)
            instrumento.sendStringSync("22")
            foto("03-digitando")
            aparelho.pressBack()
            desc("Concluir série 1").click()
            foto("04-descanso")
            tocar("Pular")
            tocar("Supino inclinado com halteres")
            foto("05-como-fazer")
            tocar("Fechar")
            tocar("⋮")
            foto("06-menu")
            aparelho.pressBack()
            tocar("Descanso: 1 min 45 s")
            val primeiro = aparelho.wait(Until.findObject(By.text("Supino inclinado com halteres")), 10_000)
            primeiro.drag(Point(primeiro.visibleCenter.x, primeiro.visibleCenter.y + 330), 600)
            foto("07-arrastado")
            tocar("Concluir")
            foto("08-resumo")
            tocar("Voltar")
            desc("Histórico").click()
            foto("09-historico")
            desc("Ajustes").click()
            foto("10-ajustes")
            desc("Azul").click()
            tocar("Foco")
            tocar("No alto ☰")
            foto("11-ajustes-menu-alto")
            desc("Menu").click()
            foto("12-menu-aberto")
            tocar("Treino")
            foto("13-foco-azul")
        }
    }
}
