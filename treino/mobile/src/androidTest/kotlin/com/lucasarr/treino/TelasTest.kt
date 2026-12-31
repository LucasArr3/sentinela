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
            aparelho.wait(Until.findObject(By.text("Usar sem conta")), 30_000)
            foto("00-boas-vindas")
            tocar("Já tenho conta")
            foto("00-entrar")
            desc("Fechar").click()
            Thread.sleep(700)
            tocar("Usar sem conta")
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
            repeat(4) { if (aparelho.wait(Until.findObject(By.text("+ Adicionar exercício")), 1500) == null) rolar() }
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
            tocar("✎ Editar imagem")
            foto("07b-editor", 3000)
            tocar("Estilo")
            foto("07c-editor-estilos", 3000)
            tocar("Dados")
            foto("07d-editor-dados")
            desc("Fechar").click()
            Thread.sleep(900)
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
            desc("Fechar").click()
            Thread.sleep(900)
            desc("Início").click()
            foto("08-inicio-depois")
            desc("Progresso").click()
            semear()
            instrumento.runOnMainSync {
                val rota = List(60) { Rota.Ponto(-27.6 + 0.004 * kotlin.math.sin(it / 9.5), -48.5 + 0.006 * kotlin.math.cos(it / 9.5)) }
                Acoes.registrarCardio(Atividades.CORRIDA, 32, 5.02, 356, 148, 1900, Rota.codificar(rota), listOf(385, 372, 380, 391, 362))
            }
            // Troca de aba e volta, para a lista começar do alto com o cardio recém-criado.
            tocar("Histórico")
            foto("09f-historico")
            instrumento.runOnMainSync {
                val c = Repositorio.dados.cardios.last()
                Acoes.anotar(c.id, "Corrida leve no fim da tarde. Perna respondeu bem.", "Praça da Matriz")
            }
            Thread.sleep(800)
            tocar("Evolução")
            foto("09b-evolucao")
            rolar()
            foto("09c-evolucao")
            rolar()
            foto("09d-evolucao")
            tocar("Histórico")
            rolar()
            foto("09g-historico")
            tocar("Corrida leve no fim da tarde. Perna respondeu bem.")
            foto("09h-salvar")
            tocar("✎ Editar imagem")
            // Dá tempo de o mapa baixar.
            foto("09i-editor", 9000)
            tocar("Frase")
            foto("09i2-editor-frases")
            // As frases ficam numa fileira que corre para o lado.
            repeat(4) {
                if (aparelho.wait(Until.findObject(By.text("Constância vence.")), 1500) == null) {
                    val y = aparelho.findObject(By.text("Sem frase"))?.visibleBounds?.centerY()
                        ?: aparelho.findObject(By.textStartsWith("Mais forte"))?.visibleBounds?.centerY()
                        ?: aparelho.findObject(By.textStartsWith("Hoje foi"))!!.visibleBounds.centerY()
                    aparelho.swipe(aparelho.displayWidth * 85 / 100, y, aparelho.displayWidth * 30 / 100, y, 40)
                }
            }
            tocar("Constância vence.")
            foto("09j-editor-frase", 3000)
            desc("Fechar").click()
            Thread.sleep(900)
            // Fecha também a tela de salvar a atividade, que está por baixo do editor.
            desc("Fechar").click()
            Thread.sleep(900)
            desc("Início").click()
            tocar("Corrida")
            aparelho.wait(Until.findObject(By.text("INICIAR")), 20_000)
            foto("14a-preparo")
            tocar("INICIAR")
            aparelho.wait(Until.findObject(By.text("PAUSAR")), 30_000)
            foto("14b-gravando")
            tocar("PAUSAR")
            foto("14b2-pausado")
            tocar("Descartar")
            aparelho.wait(Until.findObject(By.text("Descartar o cardio?")), 20_000)
            aparelho.findObjects(By.text("Descartar")).maxByOrNull { it.visibleBounds.centerX() }!!.click()
            Thread.sleep(900)
            instrumento.runOnMainSync { Sync.cardioRemoto = CardioRemoto(Atividades.CORRIDA, 754, 2150.0, false, 148, agora()) }
            foto("14d-relogio")
            instrumento.runOnMainSync { Sync.cardioRemoto = null }
            Thread.sleep(900)
            instrumento.runOnMainSync { Acoes.ajustar { it.copy(cor = CorTema.VERDE) } }
            desc("Perfil").click()
            foto("10-perfil")
            listOf("Conta", "Meus dados", "Treino", "Aparência", "Backup e sobre", "Relógio").forEachIndexed { i, secao ->
                // "Treino" também é o nome de uma aba: o grupo é o que está mais alto na tela.
                aparelho.wait(Until.findObject(By.text(secao)), 20_000)
                aparelho.findObjects(By.text(secao)).minByOrNull { it.visibleBounds.top }!!.click()
                Thread.sleep(900)
                foto("10-perfil-$i")
                if (secao == "Aparência") {
                    desc("Outra cor").click()
                    foto("15-outra-cor")
                    tocar("Voltar")
                    Thread.sleep(900)
                }
                if (secao != "Relógio") tocar("‹")
                Thread.sleep(700)
            }
            tocar("Tela de descanso")
            Thread.sleep(900)
            foto("11-visuais")
            rolar()
            foto("12-visuais")
            rolar()
            rolar()
            foto("13-personalizar")
        }
    }
}
