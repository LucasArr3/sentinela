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

    @Test fun fotografarTelas() {
        ActivityScenario.launch(MainActivity::class.java).use {
            aparelho.wait(Until.findObject(By.text("INICIAR TREINO A")), 30_000)
            foto("01-inicio")
            tocar("INICIAR TREINO A")
            foto("02-treino")
            tocar("✓")
            foto("03-descanso")
            tocar("⋮")
            foto("04-menu")
            tocar("Como fazer")
            foto("05-como-fazer")
            tocar("Fechar")
            tocar("Concluir")
            foto("06-resumo")
            tocar("Voltar")
            tocar("Ajustes")
            foto("07-ajustes")
            tocar("Azul")
            tocar("Foco: uma série por vez")
            tocar("Treino")
            foto("08-foco-azul")
            tocar("Descartar")
            foto("09-descartar")
            tocar("Descartar")
            assertNotNull(aparelho.wait(Until.findObject(By.text("INICIAR TREINO A")), 10_000))
        }
    }
}
