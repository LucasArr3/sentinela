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

    /** Treinos inventados nas semanas anteriores, só para os gráficos aparecerem na foto. */
    private fun semear() = Repositorio.mudar { d ->
        val dia = 86_400_000L
        val novas = (1..12).map { i ->
            val inicio = System.currentTimeMillis() - i * 4 * dia
            Sessao("teste$i", LETRAS[i % 4], inicio, fim = inicio + (40 + i) * 60_000L)
        }
        val series = novas.flatMapIndexed { i, s ->
            d.treinos.first { it.letra == s.letra }.exercicios.flatMap { ex ->
                (1..3).map { n -> Serie(s.id, ex.id, n, ex.nome, 40.0 - i * 2, 10, s.inicio) }
            }
        }
        d.copy(sessoes = d.sessoes + novas, series = d.series + series)
    }

    private fun rolar() {
        val x = aparelho.displayWidth / 2
        aparelho.swipe(x, aparelho.displayHeight * 78 / 100, x, aparelho.displayHeight * 22 / 100, 60)
    }

    @Test fun fotografarTelas() {
        ActivityScenario.launch(MainActivity::class.java).use {
            // Instalação nova: perguntas do professor.
            aparelho.wait(Until.findObject(By.text("Quero ajuda do professor")), 30_000)
            foto("00-montar")
            tocar("Quero ajuda do professor")
            tocar("Ganhar músculo")
            tocar("Iniciante")
            tocar("3 dias")
            tocar("60 minutos")
            tocar("Academia completa")
            tocar("Lombar")
            tocar("Montar meu treino")
            foto("00b-programa")
            tocar("Usar este programa")
            foto("00b2-sobre-voce")
            tocar("Pular")
            foto("00c-inicio-novo")
            // O resto das fotos usa a ficha de exemplo.
            instrumento.runOnMainSync { Acoes.usarPrograma(Ficha.inicial) }
            aparelho.wait(Until.findObject(By.text("Peito e tríceps")), 15_000)
            foto("01-inicio")
            desc("Treino").click()
            tocar("Peito e tríceps")
            foto("02-treinos")
            instrumento.runOnMainSync {
                val t = Repositorio.dados.treinos.first { it.letra == "A" }
                Acoes.salvarTreino("A", t.exercicios.map { if (it.id == "triceps-testa") it.copy(conjugado = true) else it })
            }
            tocar("Editar ficha")
            foto("02b-ficha")
            rolar()
            foto("02c-ficha-biset")
            aparelho.pressBack()
            Thread.sleep(900)
            foto("02d-treinos")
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
            aparelho.swipe(aparelho.displayWidth / 2, aparelho.displayHeight * 70 / 100, aparelho.displayWidth / 2, aparelho.displayHeight * 30 / 100, 40)
            rolar()
            tocar("+ Adicionar exercício")
            foto("06b-biblioteca")
            tocar("Buscar: supino, abs, halteres…")
            instrumento.sendStringSync("abs")
            foto("06c-abdomen")
            // O primeiro voltar fecha o teclado; o segundo, a biblioteca.
            aparelho.pressBack()
            Thread.sleep(700)
            aparelho.pressBack()
            Thread.sleep(700)
            tocar("Concluir")
            foto("07-resumo-dor")
            tocar("Salvar treino")
            foto("07a-registrar")
            rolar()
            tocar("Outros formatos e cores")
            foto("07b-postar", 4000)
            // Guarda também as imagens finais, para conferir o desenho.
            instrumento.runOnMainSync {
                val contexto = instrumento.targetContext
                val desenho = Desenho(contexto)
                val rota = List(60) { Rota.Ponto(-27.6 + 0.004 * kotlin.math.sin(it / 9.5), -48.5 + 0.006 * kotlin.math.cos(it / 9.5)) }
                val cardio = Cartaz.de(Cardio("x", "Corrida leve", 32, 5.02, System.currentTimeMillis(), kcal = 356, fcMedia = 148, segundos = 1900, rota = Rota.codificar(rota), parciais = listOf(385, 372, 380, 391, 362)))
                val d = Repositorio.dados
                val forca = Cartaz.de(d, d.sessoes.last { it.fim != null })
                val pasta = File(contexto.filesDir, "telas").apply { mkdirs() }
                Modelo.entries.forEach { m ->
                    listOf("forca" to forca, "cardio" to cardio).forEach { (nome, cartaz) ->
                        File(pasta, "postar-$nome-${m.ordinal}.png").outputStream().use {
                            desenho.imagem(m, Formato.FEED, cartaz, null, if (m.ordinal % 2 == 0) 0xFFFFFFFF.toInt() else 0xFFC1121F.toInt(), 0.4f).compress(Bitmap.CompressFormat.PNG, 100, it)
                        }
                    }
                }
            }
            tocar("Fechar")
            desc("Início").click()
            foto("08-inicio-depois")
            desc("Progresso").click()
            semear()
            instrumento.runOnMainSync {
                val rota = List(60) { Rota.Ponto(-27.6 + 0.004 * kotlin.math.sin(it / 9.5), -48.5 + 0.006 * kotlin.math.cos(it / 9.5)) }
                Acoes.registrarCardio(Atividades.CORRIDA, 32, 5.02, 356, 148, 1900, Rota.codificar(rota), listOf(385, 372, 380, 391, 362))
            }
            // Troca de aba e volta, para a lista começar do alto com o cardio recém-criado.
            tocar("Treinos")
            tocar("Atividades")
            foto("09f-diario")
            instrumento.runOnMainSync {
                val c = Repositorio.dados.cardios.last()
                Acoes.anotar(c.id, "Corrida leve no fim da tarde. Perna respondeu bem.", "Praça da Matriz")
            }
            Thread.sleep(800)
            foto("09g-diario")
            tocar("Corrida leve no fim da tarde. Perna respondeu bem.")
            foto("09h-registrar")
            repeat(3) {
                val y = aparelho.displayHeight * 45 / 100
                aparelho.swipe(aparelho.displayWidth * 80 / 100, y, aparelho.displayWidth * 20 / 100, y, 15)
                Thread.sleep(900)
            }
            foto("09i-arte", 3000)
            tocar("Salvar")
            foto("09j-diario-arte", 3000)
            tocar("Treinos")
            foto("09-progresso")
            rolar()
            foto("09b-progresso")
            rolar()
            foto("09c-progresso")
            tocar("Corpo e cardio")
            foto("09d-cardio")
            tocar("Corrida")
            foto("09e-cardio-aberto")
            desc("Início").click()
            tocar("Corrida")
            aparelho.wait(Until.findObject(By.textStartsWith("Começar")), 20_000)
            foto("14a-gps")
            aparelho.findObject(By.textStartsWith("Começar")).click()
            aparelho.wait(Until.findObject(By.text("Concluir")), 20_000)
            instrumento.runOnMainSync {
                listOf(0.0 to 0.0, 0.002 to 0.001, 0.003 to 0.003, 0.001 to 0.004, -0.001 to 0.002).forEachIndexed { i, (a, o) ->
                    CardioCelular.medirPonto(instrumento.targetContext, Rota.Ponto(-27.6 + a, -48.5 + o), 5f, System.currentTimeMillis() + i * 90_000L)
                }
            }
            foto("14-cardio")
            instrumento.runOnMainSync { Acoes.ajustar { it.copy(cor = CorTema.AZUL_FORTE) } }
            foto("14b-cardio-azul")
            tocar("Descartar")
            aparelho.wait(Until.findObject(By.text("Descartar o cardio?")), 20_000)
            aparelho.findObjects(By.text("Descartar")).maxByOrNull { it.visibleBounds.centerX() }!!.click()
            foto("14c-inicio-azul")
            instrumento.runOnMainSync { Acoes.ajustar { it.copy(cor = CorTema.VERDE) } }
            desc("Perfil").click()
            foto("10-perfil")
            instrumento.runOnMainSync { Conta.telaAberta = true }
            foto("10b-conta")
            instrumento.runOnMainSync { Conta.telaAberta = false }
            Thread.sleep(900)
            rolar()
            Thread.sleep(1500)
            desc("Outra cor").click()
            foto("15-outra-cor")
            tocar("Voltar")
            Thread.sleep(1500)
            tocar("Estilo e personalização")
            foto("11-visuais")
            rolar()
            foto("12-visuais")
            rolar()
            rolar()
            foto("13-personalizar")
        }
    }
}
