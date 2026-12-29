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
            desc("Treino").click()
            tocar("Peito e tríceps")
            foto("02-treinos")
            tocar("Iniciar")
            foto("03-treino")
            desc("kg série 1").click()
            Thread.sleep(900)
            instrumento.sendStringSync("22")
            aparelho.pressBack()
            tocar("+ Aquecimento")
            foto("04-aquecimento")
            desc("Concluir série 1").click()
            foto("05-descanso")
            tocar("Pular")
            tocar("⋮")
            tocar("Calculadora de anilhas")
            foto("06-anilhas")
            tocar("Fechar")
            tocar("Concluir")
            foto("07-resumo-dor")
            tocar("Salvar treino")
            desc("Início").click()
            foto("08-inicio-depois")
            desc("Progresso").click()
            foto("09-progresso")
            desc("Perfil").click()
            foto("10-perfil")
        }
    }
}
