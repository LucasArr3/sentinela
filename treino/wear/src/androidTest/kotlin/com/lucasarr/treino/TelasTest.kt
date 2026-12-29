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

    @Test fun fotografarTelas() {
        ActivityScenario.launch(MainActivity::class.java).use {
            aparelho.wait(Until.findObject(By.text("▶ Iniciar")), 30_000)
            foto("relogio-1-comecar")
            tocar("▶ Iniciar")
            foto("relogio-2-serie")
            tocar("✓ Concluir")
            foto("relogio-3-descanso")
            tocar("Pular")
            tocar("Exercícios")
            foto("relogio-4-lista")
        }
    }
}
