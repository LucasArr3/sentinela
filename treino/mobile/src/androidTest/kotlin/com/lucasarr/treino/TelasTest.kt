package com.lucasarr.treino

import org.junit.Assert.assertEquals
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
        var alvo = aparelho.wait(Until.findObject(By.text(texto)), 5_000)
        // Pode estar logo abaixo da dobra: sobe um pouco a lista.
        var voltas = 0
        while (alvo == null && voltas++ < 3) {
            val x = aparelho.displayWidth / 2
            aparelho.swipe(x, aparelho.displayHeight * 60 / 100, x, aparelho.displayHeight * 40 / 100, 50)
            alvo = aparelho.wait(Until.findObject(By.text(texto)), 3_000)
        }
        if (alvo == null) alvo = aparelho.wait(Until.findObject(By.text(texto)), 10_000)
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

    @Test fun todasAsGravacoesAbrem() {
        val assets = instrumento.targetContext.assets
        for (voz in Vozes.nomes.keys - Vozes.CELULAR) {
            val arquivos = assets.list("vozes/$voz")!!
            assertEquals("Gravações da voz $voz", 102, arquivos.size)
            arquivos.forEach { assets.openFd("vozes/$voz/$it").close() }
        }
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
            // O próximo treino já abre com os exercícios à mostra.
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
            foto("03a-lista")
            tocar("Mobilidade antes de começar")
            foto("03a2-mobilidade")
            tocar("Começar guiado")
            foto("03a3-mobilidade-guiada")
            tocar("Fechar")
            tocar("Começar")
            foto("03-treino")
            tocar("Como fazer")
            foto("03b-como-fazer")
            tocar("Feminina ▾")
            foto("03c-vozes")
            tocar("Feminina")
            tocar("Fechar")
            desc("kg série 1").click()
            Thread.sleep(900)
            instrumento.sendStringSync("22")
            aparelho.pressBack()
            rolar()
            tocar("+ Aquecimento")
            foto("04-aquecimento")
            tocar("Concluir série 1")
            foto("05-descanso")
            tocar("Pular")
            repeat(4) {
                if (aparelho.wait(Until.findObject(By.text("Opções ⋮")), 1500) == null) {
                    // A lista do treino fica acima dos botões de baixo.
                    val x = aparelho.displayWidth / 2
                    aparelho.swipe(x, aparelho.displayHeight * 58 / 100, x, aparelho.displayHeight * 28 / 100, 50)
                }
            }
            tocar("Opções ⋮")
            tocar("Somar anilhas")
            tocar("Reta")
            desc("Anilha de 20").click()
            desc("Anilha de 10").click()
            foto("06-anilhas")
            tocar("Editar pesos")
            foto("06a-pesos")
            tocar("Pronto")
            desc("Voltar").click()
            Thread.sleep(700)
            tocar("‹ Lista")
            foto("06d-todos")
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
            foto("07-confirmar")
            tocar("Concluir treino")
            foto("07a-registrar")
            repeat(5) { if (aparelho.wait(Until.findObject(By.text("Editar")), 1500) == null) rolar() }
            tocar("Editar")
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
            // As mesmas telas no modo claro.
            for (estilo in listOf(EstiloVisual.LIMPO, EstiloVisual.ENERGIA)) {
                for (modo in listOf(ModoDeTela.ESCURO, ModoDeTela.CLARO)) {
                    instrumento.runOnMainSync { Acoes.ajustar { it.copy(estilo = estilo, modoDeTela = modo) } }
                    Thread.sleep(1500)
                    foto("17-${estilo.name.lowercase()}-${modo.name.lowercase()}")
                }
            }
            instrumento.runOnMainSync { Acoes.ajustar { it.copy(estilo = EstiloVisual.NEON) } }
            instrumento.runOnMainSync { Acoes.ajustar { it.copy(modoDeTela = ModoDeTela.CLARO) } }
            foto("16-claro-inicio")
            desc("Treino").click()
            if (aparelho.wait(Until.findObject(By.text("Iniciar")), 1500) == null) tocar("Pernas")
            foto("16a-claro-treinos")
            // Letra grande, como em muitos celulares: nada pode quebrar feio.
            aparelho.executeShellCommand("settings put system font_scale 1.3")
            Thread.sleep(2500)
            foto("16a2-letra-grande-treinos")
            desc("Início").click()
            foto("16a3-letra-grande-inicio")
            desc("Treino").click()
            repeat(3) { if (aparelho.wait(Until.findObject(By.text("Iniciar")), 1500) == null) rolar() }
            tocar("Iniciar")
            foto("16c-claro-todos")
            tocar("Começar")
            foto("16b-claro-treino")
            aparelho.executeShellCommand("settings put system font_scale 1.0")
            Thread.sleep(2500)
            tocar("⋯")
            tocar("Descartar treino")
            tocar("Descartar")
            instrumento.runOnMainSync { Acoes.ajustar { it.copy(modoDeTela = ModoDeTela.ESCURO) } }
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
            // O cartão pode ficar fora da tela conforme a altura da lista.
            repeat(6) {
                if (aparelho.wait(Until.findObject(By.text("Corrida leve no fim da tarde. Perna respondeu bem.")), 1500) == null) rolar()
            }
            tocar("Corrida leve no fim da tarde. Perna respondeu bem.")
            foto("09h-salvar")
            tocar("Vídeo")
            foto("09k-video", 9000)
            tocar("Visual")
            foto("09l-video-visual", 2000)
            desc("Fechar").click()
            Thread.sleep(900)
            tocar("Editar")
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
                if (secao != "Relógio") desc("Voltar").click(); Thread.sleep(700)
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

    /** Um percurso que segue as ruas de verdade, pedido a um roteador público (só no teste). */
    private fun percursoNasRuas(): List<Rota.Ponto> = runCatching {
        val paradas = "-48.5482,-27.5945;-48.5515,-27.5925;-48.5560,-27.5950;-48.5540,-27.5990;-48.5495,-27.5985;-48.5482,-27.5945"
        val conexao = java.net.URL("https://router.project-osrm.org/route/v1/foot/$paradas?overview=full&geometries=geojson")
            .openConnection() as java.net.HttpURLConnection
        conexao.setRequestProperty("User-Agent", "TreinoAndroidApp/1.0")
        conexao.connectTimeout = 15_000
        val corpo = conexao.inputStream.use { it.readBytes().decodeToString() }
        val pontos = org.json.JSONObject(corpo).getJSONArray("routes").getJSONObject(0).getJSONObject("geometry").getJSONArray("coordinates")
        List(pontos.length()) { Rota.Ponto(pontos.getJSONArray(it).getDouble(1), pontos.getJSONArray(it).getDouble(0)) }
    }.getOrElse {
        android.util.Log.w("TelasTest", "Sem percurso nas ruas", it)
        List(60) { n -> Rota.Ponto(-27.596 + 0.003 * kotlin.math.sin(n / 9.5), -48.552 + 0.004 * kotlin.math.cos(n / 9.5)) }
    }

    /** Simulação completa: um treino inteiro e uma corrida nas ruas, com as imagens e o vídeo. */
    @Test fun simulacaoCompleta() {
        val contexto = instrumento.targetContext
        val pasta = File(contexto.filesDir, "telas").apply { mkdirs() }
        fun guardar(nome: String, imagem: Bitmap) = File(pasta, "$nome.png").outputStream().use { imagem.compress(Bitmap.CompressFormat.PNG, 100, it) }

        val agora = System.currentTimeMillis()
        val exercicios = listOf(
            Triple("supino-inclinado-halteres" to "Supino inclinado com halteres", 4, 28.0),
            Triple("supino-maquina" to "Supino na máquina", 4, 50.0),
            Triple("crucifixo-inclinado" to "Crucifixo inclinado", 2, 14.0),
            Triple("crossover" to "Crossover de cima para baixo", 2, 17.5),
            Triple("triceps-testa" to "Tríceps testa", 3, 25.0),
            Triple("triceps-frances" to "Tríceps francês sentado", 2, 18.0),
            Triple("triceps-corda" to "Tríceps na corda", 3, 27.5),
        )
        val sessao = Sessao("sim", "A", agora - 58 * 60_000L, fim = agora, kcal = 412, fcMedia = 128, fcMax = 164)
        fun series(id: String, quando: Long, menos: Double) = exercicios.flatMap { (ex, n, kg) ->
            (1..n).map { Serie(id, ex.first, it, ex.second, kg - menos, 12 - it, quando) }
        }
        val dados = Dados(
            sessoes = listOf(Sessao("antes", "A", agora - 7 * 86_400_000L, fim = agora - 7 * 86_400_000L + 3_000_000L), sessao),
            series = series("antes", agora - 7 * 86_400_000L, 2.0) + series("sim", agora, 0.0),
        )
        val forca = Cartaz.de(dados, sessao)
        val rota = percursoNasRuas()
        val metros = rota.zipWithNext { a, b -> Rota.distancia(a, b) }.sum()
        val segundos = (metros / 1000 * 366).toInt()
        val corrida = Cartaz.de(
            Cardio("simc", Atividades.CORRIDA, segundos / 60, metros / 1000, agora, kcal = (metros / 1000 * 72).toInt(), fcMedia = 151,
                segundos = segundos, rota = Rota.codificar(rota), parciais = List((metros / 1000).toInt()) { 372 - it * 4 }),
        )
        val desenho = Desenho(contexto)
        val mapa = Mapa.montar(contexto, corrida.rota, 1080, 1920, 0.26, 0.26)
        val verde = 0xFFB6F23D.toInt()
        Modelo.entries.forEach {
            guardar("sim-forca-${it.ordinal}", desenho.imagem(it, Formato.STORIES, forca, null, 0xFFFFFFFF.toInt(), 0.5f))
        }
        listOf(1, 2, 3).forEach { estilo ->
            guardar("sim-mapa-$estilo", desenho.imagem(Modelo.MAPA, Formato.STORIES, corrida, null, verde, 0.5f,
                Montagem(mapa = estilo, cor = verde), mapa))
        }
        Video.gerar(contexto, corrida, OpcoesVideo(cor = verde, frase = "Constância vence.")) {}?.let { video ->
            video.copyTo(File(pasta, "sim-video.mp4"), overwrite = true)
            val leitor = android.media.MediaMetadataRetriever()
            leitor.setDataSource(video.path)
            listOf(1_500L, 4_500L, 8_500L).forEachIndexed { i, ms ->
                leitor.getFrameAtTime(ms * 1000, android.media.MediaMetadataRetriever.OPTION_CLOSEST)?.let { guardar("sim-video-$i", it) }
            }
            leitor.release()
        }
    }
}
