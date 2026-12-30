package com.lucasarr.treino

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val cinza = Color(0xFF8B93A1)
private val botao = Color(0xFF20242D)
private val vermelho = Color(0xFFFF8F8F)
private val destaque get() = Color(Repositorio.dados.ajustes.cor.destaque)
private val corDescanso get() = Color(Repositorio.dados.ajustes.cor.descanso)

@Composable
private fun Pilula(texto: String, modifier: Modifier = Modifier, cor: Color = botao, lado: Int = 12, aoTocar: () -> Unit) {
    Text(
        texto,
        modifier.background(cor, RoundedCornerShape(30.dp)).clickable(onClick = aoTocar).padding(horizontal = lado.dp, vertical = 7.dp),
        color = if (cor == botao) Color.White else Color.Black,
        fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 1,
    )
}

@Composable
private fun Redondo(sinal: String, aoTocar: () -> Unit) {
    Box(Modifier.size(28.dp).background(botao, CircleShape).clickable(onClick = aoTocar), contentAlignment = Alignment.Center) {
        Text(sinal, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

/** Anel em volta da tela: progresso do treino ou do descanso. */
@Composable
private fun Anel(parte: Float, cor: Color, aberto: Boolean = false) {
    val inicio = if (aberto) 130f else -90f
    val volta = if (aberto) 280f else 360f
    Canvas(Modifier.fillMaxSize().padding(5.dp)) {
        val traco = Stroke(6.dp.toPx(), cap = StrokeCap.Round)
        val tamanho = Size(size.width - traco.width, size.height - traco.width)
        val canto = Offset(traco.width / 2, traco.width / 2)
        drawArc(if (aberto) cor.copy(alpha = 0.22f) else botao, inicio, volta, false, canto, tamanho, style = traco)
        drawArc(cor, inicio, volta * parte.coerceIn(0f, 1f), false, canto, tamanho, style = traco)
    }
}

@Composable
private fun Centro(conteudo: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) { conteudo() }
}

/** Lista que respeita a tela redonda. */
@Composable
private fun Lista(conteudo: LazyListScope.() -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 34.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = conteudo,
    )
}

private fun LazyListScope.titulo(texto: String) = item {
    Text(texto, Modifier.padding(horizontal = 12.dp), color = cinza, fontSize = 13.sp, textAlign = TextAlign.Center)
}

@Composable
private fun Figura(id: String, tamanho: Int, animar: Boolean = false) {
    val context = LocalContext.current
    var quadro by remember(id) { mutableStateOf(1) }
    if (animar) {
        LaunchedEffect(id) {
            while (true) {
                delay(800)
                quadro = if (quadro == 1) 3 else 1
            }
        }
    }
    val imagem = remember(id, quadro) {
        Catalogo.guia(id)?.let { g ->
            context.assets.open("desenhos/${g.desenho}/$quadro.png").use { BitmapFactory.decodeStream(it).asImageBitmap() }
        }
    }
    Box(Modifier.size(tamanho.dp).background(botao, if (tamanho > 60) RoundedCornerShape(16.dp) else CircleShape).padding(3.dp)) {
        if (imagem != null) Image(imagem, null, Modifier.fillMaxSize())
    }
}

/** Linha de exercício ou treino, com nome em até duas linhas. */
@Composable
private fun Cartao(
    titulo: String,
    detalhe: String? = null,
    cor: Color = botao,
    inicio: @Composable (() -> Unit)? = null,
    aoTocar: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().background(cor, RoundedCornerShape(24.dp)).clickable(onClick = aoTocar).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        inicio?.invoke()
        Column(Modifier.weight(1f)) {
            Text(titulo, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (detalhe != null) Text(detalhe, color = cinza, fontSize = 11.sp)
        }
    }
}

@Composable
fun Relogio() {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        val sessao = Regras.sessaoAberta(Repositorio.dados)
        if (sessao == null) Comecar() else Treinando(sessao)
    }
}

/** Escolha do treino e a lista de exercícios antes de iniciar. */
@Composable
private fun Comecar() {
    val d = Repositorio.dados
    val context = LocalContext.current
    val proxima = Regras.proximaLetra(d.sessoes)
    var vendo by remember { mutableStateOf<String?>(null) }
    var estilos by remember { mutableStateOf(false) }
    BackHandler(enabled = vendo != null) { vendo = null }
    BackHandler(enabled = estilos) { estilos = false }
    if (estilos) {
        Estilos { estilos = false }
        return
    }
    val treino = d.treinos.firstOrNull { it.letra == vendo }

    if (treino == null) {
        Lista {
            titulo("Meus treinos")
            items(d.treinos.sortedBy { if (it.letra == proxima) "" else it.letra }, key = { it.letra }) { t ->
                val sim = t.letra == proxima
                Cartao(
                    Grupos.nome(t.letra),
                    (if (sim) "Próximo • " else "") + "${t.exercicios.size} exercícios",
                    if (sim) destaque.copy(alpha = 0.28f) else botao,
                ) { vendo = t.letra }
            }
            item { Cartao("Visual do descanso", d.ajustes.estiloDescanso.nome) { estilos = true } }
        }
    } else {
        fun iniciar() {
            Acoes.iniciar(treino.letra)
            Sync.abrirNoOutro(context)
        }
        Lista {
            titulo(Grupos.nome(treino.letra))
            item { Pilula("▶ Iniciar treino", Modifier.fillMaxWidth(0.85f), destaque) { iniciar() } }
            items(treino.exercicios, key = { it.id }) { ex ->
                Cartao(ex.nome, ex.alvo, inicio = { Figura(ex.id, 34) }) {}
            }
            item { Pilula("▶ Iniciar treino", Modifier.fillMaxWidth(0.85f), destaque) { iniciar() } }
            item { Pilula("Voltar") { vendo = null } }
        }
    }
}

private enum class Painel { SERIE, LISTA, CARGA, REPS, FIM, DESCARTAR, TEMPO, TROCAR, ADICIONAR, REMOVER, ESTILO }

@Composable
private fun Treinando(sessao: Sessao) {
    val d = Repositorio.dados
    val context = LocalContext.current
    val tela = LocalView.current
    DisposableEffect(Unit) {
        tela.keepScreenOn = true
        onDispose { tela.keepScreenOn = false }
    }
    LaunchedEffect(sessao.id) { ServicoTreino.iniciar(context) }

    var relogio by remember { mutableLongStateOf(agora()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(250)
            relogio = agora()
        }
    }

    val treino = d.treinos.first { it.letra == sessao.letra }
    val feitas = Regras.seriesDaSessao(d, sessao.id)
    fun quantas(e: Exercicio) = feitas.count { it.exercicioId == e.id }
    var escolhido by remember(sessao.id) { mutableStateOf<String?>(null) }
    val proximo = Regras.proximaSerie(d, sessao, escolhido)
    val ex = proximo?.first
    var aquecendo by remember(ex?.id) { mutableStateOf(false) }
    val numeroDaSerie = when {
        ex == null -> 1
        aquecendo -> -(Regras.aquecimentos(d, sessao.id, ex.id).size + 1)
        else -> proximo.second
    }
    val previstas = ex?.let { Regras.previstas(sessao, it) } ?: 0
    val rotuloSerie = if (numeroDaSerie < 0) "Aquecimento" else "Série $numeroDaSerie de $previstas"
    var painel by remember(sessao.id) { mutableStateOf(Painel.SERIE) }
    val paginas = rememberPagerState { 3 }
    val escopo = rememberCoroutineScope()
    fun voltarAoTreino() {
        painel = Painel.SERIE
        escopo.launch { paginas.scrollToPage(0) }
    }
    BackHandler(enabled = painel != Painel.SERIE || paginas.currentPage != 0) { voltarAoTreino() }

    val sugerido = ex?.let { Rascunho.ler(d, sessao.id, it, numeroDaSerie) } ?: (0.0 to 0)
    val carga = sugerido.first
    val reps = sugerido.second
    fun mudarCarga(v: Double) { ex?.let { Rascunho.carga(sessao.id, it, numeroDaSerie, previstas, v) } }
    fun mudarReps(v: Int) { ex?.let { Rascunho.reps(sessao.id, it, numeroDaSerie, previstas, v) } }
    val totalSeries = treino.exercicios.sumOf { Regras.previstas(sessao, it) }.coerceAtLeast(1)
    val falta = (Descanso.fim - relogio + 999) / 1000

    var inicioTempo by remember(ex?.id, numeroDaSerie) { mutableLongStateOf(0L) }
    fun concluir(valor: Int) {
        val atual = ex ?: return
        escolhido = atual.id
        Acoes.gravarSerie(sessao.id, atual, numeroDaSerie, carga, valor)
        Descanso.comecar(context, if (numeroDaSerie < 0) minOf(60, atual.descansoSeg) else atual.descansoSeg)
        aquecendo = false
    }
    fun trocarLista(nova: List<Exercicio>) = Acoes.salvarTreino(treino.letra, nova)

    when (painel) {
        Painel.LISTA -> Lista {
            titulo("Exercícios")
            items(treino.exercicios, key = { it.id }) { e ->
                Cartao(
                    e.nome, "${quantas(e)}/${Regras.previstas(sessao, e)} séries",
                    if (e.id == ex?.id) destaque.copy(alpha = 0.28f) else botao,
                    { Figura(e.id, 34) },
                ) { escolhido = e.id; voltarAoTreino() }
            }
            item { Pilula("Voltar") { voltarAoTreino() } }
        }

        Painel.TROCAR, Painel.ADICIONAR -> {
            val trocando = painel == Painel.TROCAR
            val grupo = ex?.let { Catalogo.guia(it.id)?.grupo }
            val opcoes = Catalogo.todos
                .filter { g -> treino.exercicios.none { it.id == g.id } && (!trocando || g.grupo == grupo) }
                .sortedBy { it.nome }
            Lista {
                titulo(if (trocando) "Trocar por" else "Adicionar exercício")
                if (opcoes.isEmpty()) titulo("Não há outro equivalente.")
                items(opcoes, key = { it.id }) { g ->
                    Cartao(g.nome, inicio = { Figura(g.id, 34) }) {
                        if (trocando && ex != null) {
                            trocarLista(treino.exercicios.map { if (it.id == ex.id) it.copy(id = g.id, nome = g.nome, nota = "") else it })
                        } else {
                            trocarLista(treino.exercicios + Acoes.novoExercicio(g))
                        }
                        escolhido = g.id
                        voltarAoTreino()
                    }
                }
                item { Pilula("Voltar") { voltarAoTreino() } }
            }
        }

        Painel.ESTILO -> Estilos { voltarAoTreino() }

        Painel.CARGA -> Ajustar("Carga (kg)", numero(carga), { mudarCarga((carga - 1).coerceAtLeast(0.0)) }, { mudarCarga(carga + 1) }) { voltarAoTreino() }
        Painel.REPS -> Ajustar("Repetições", "$reps", { mudarReps((reps - 1).coerceAtLeast(0)) }, { mudarReps(reps + 1) }) { voltarAoTreino() }

        Painel.FIM -> Perguntar(
            if (feitas.isEmpty()) "Descartar o treino?" else "Concluir o treino?", "${feitas.size} séries feitas", { voltarAoTreino() },
        ) {
            Descanso.cancelar(context)
            Acoes.encerrar(sessao)
        }

        Painel.DESCARTAR -> Perguntar("Descartar o treino?", "As séries serão apagadas", { voltarAoTreino() }) {
            Descanso.cancelar(context)
            Acoes.apagarSessao(sessao.id)
        }

        Painel.REMOVER -> Perguntar("Remover o exercício?", ex?.nome ?: "", { voltarAoTreino() }) {
            trocarLista(treino.exercicios.filterNot { it.id == ex?.id })
            voltarAoTreino()
        }

        Painel.TEMPO -> {
            val c = contar(context, inicioTempo, reps) {
                painel = Painel.SERIE
                concluir(reps)
            }
            Anel(if (c.preparando) 1f else c.faltam.toFloat() / reps.coerceAtLeast(1), destaque)
            Centro {
                Text(if (c.preparando) "Prepare-se" else "Segure firme", color = cinza, fontSize = 13.sp)
                Text("${c.faltam}", color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.ExtraBold)
                Pilula(if (c.preparando) "Cancelar" else "Parar") {
                    painel = Painel.SERIE
                    if (c.feitos > 0) concluir(c.feitos)
                }
            }
        }

        // Três páginas: o treino, como fazer e as opções. Desliza-se para o lado.
        Painel.SERIE -> {
            HorizontalPager(paginas, Modifier.fillMaxSize()) { pagina ->
                Box(Modifier.fillMaxSize()) {
                    when {
                        pagina == 1 -> ComoFazerNoPulso(ex)
                        pagina == 2 -> Lista {
                            titulo(ex?.nome ?: "Opções")
                            item { Pilula("Concluir treino", Modifier.fillMaxWidth(0.85f), destaque) { painel = Painel.FIM } }
                            item { Pilula("Descartar treino", Modifier.fillMaxWidth(0.85f), vermelho) { painel = Painel.DESCARTAR } }
                            if (ex != null) {
                                item { Cartao("Adicionar série") { Acoes.adicionarSerie(sessao.id, ex.id); voltarAoTreino() } }
                                item {
                                    Cartao("Tipo de série", if (aquecendo) "Aquecimento" else "Normal") {
                                        Descanso.cancelar(context)
                                        aquecendo = !aquecendo
                                        voltarAoTreino()
                                    }
                                }
                                item { Cartao("Trocar exercício") { painel = Painel.TROCAR } }
                                item { Cartao("Remover exercício") { painel = Painel.REMOVER } }
                            }
                            item { Cartao("Adicionar exercício") { painel = Painel.ADICIONAR } }
                            item { Cartao("Ver exercícios") { painel = Painel.LISTA } }
                            item { Cartao("Visual do descanso", d.ajustes.estiloDescanso.nome) { painel = Painel.ESTILO } }
                        }

                        falta > 0 -> {
                            Anel((Descanso.fim - relogio).toFloat() / Descanso.total, corDescanso, aberto = true)
                            // O nome do exercício só aparece quando o anterior acabou.
                            val mudou = ex != null && feitas.maxByOrNull { it.atualizadoEm }?.let { it.exercicioId != ex.id } == true
                            Centro {
                                Sync.aoVivo.fc?.let { Text("♥ $it", color = Color(0xFFFF5A5F), fontSize = 12.sp, lineHeight = 13.sp) }
                                Text("%02d:%02d".format(falta / 60, falta % 60), color = Color.White, fontSize = 32.sp, lineHeight = 36.sp, fontWeight = FontWeight.ExtraBold)
                                if (ex != null) {
                                    val aSeguir = ASeguir(
                                        mudou, ex.nome, numeroDaSerie, previstas, numero(carga), reps,
                                        ex.repsMin, ex.repsMax, ex.emSegundos,
                                    )
                                    PainelDescanso.linhas(d.ajustes.estiloDescanso, aSeguir).forEach { l ->
                                        Text(
                                            l.texto, Modifier.padding(horizontal = 16.dp),
                                            color = when (l.cor) {
                                                CorLinha.CINZA -> cinza
                                                CorLinha.CLARO -> Color(0xFFD5DAE3)
                                                CorLinha.BRANCO -> Color.White
                                                CorLinha.DESTAQUE -> destaque
                                            },
                                            fontSize = l.tamanho.sp, lineHeight = (l.tamanho + 2).sp,
                                            fontWeight = if (l.negrito) FontWeight.ExtraBold else FontWeight.Normal,
                                            textAlign = TextAlign.Center, maxLines = l.linhas, overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Row(
                                    Modifier.padding(top = 3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Redondo("−") { Descanso.somar(context, -15) }
                                    Text("15s", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Redondo("+") { Descanso.somar(context, 15) }
                                }
                                Pilula("Pular", Modifier.padding(top = 2.dp), lado = 20) { Descanso.cancelar(context) }
                            }
                        }

                        ex == null -> Centro {
                            Text("Todas as séries feitas!", color = Color.White, fontSize = 17.sp, textAlign = TextAlign.Center)
                            Pilula("Concluir treino", Modifier.padding(top = 8.dp), destaque) { painel = Painel.FIM }
                            Pilula("Exercícios") { painel = Painel.LISTA }
                        }

                        else -> {
                            Anel(feitas.size.toFloat() / totalSeries, destaque)
                            Centro {
                                val segundos = (relogio - sessao.inicio) / 1000
                                val vivo = Sync.aoVivo
                                Text(
                                    "%d:%02d".format(segundos / 60, segundos % 60) +
                                        (vivo.fc?.let { "  ♥ $it" } ?: "") + (vivo.kcal?.let { "  $it kcal" } ?: ""),
                                    color = cinza, fontSize = 11.sp,
                                )
                                Text(
                                    ex.nome, Modifier.padding(horizontal = 8.dp), color = Color.White,
                                    fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                )
                                Text(rotuloSerie, color = if (numeroDaSerie < 0) Color(0xFFFFD66B) else cinza, fontSize = 11.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Valor(numero(carga), "kg") { painel = Painel.CARGA }
                                    Valor("$reps", if (ex.emSegundos) "seg" else "reps") { painel = Painel.REPS }
                                }
                                Pilula(if (ex.emSegundos) "Cronometrar" else "Concluir", Modifier.fillMaxWidth(0.7f), destaque) {
                                    if (ex.emSegundos) {
                                        inicioTempo = agora()
                                        painel = Painel.TEMPO
                                    } else concluir(reps)
                                }
                                Text("Exercícios", Modifier.clickable { painel = Painel.LISTA }.padding(horizontal = 16.dp, vertical = 1.dp), color = cinza, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
            // Pontinhos das páginas.
            Box(Modifier.fillMaxSize().padding(bottom = 7.dp), contentAlignment = Alignment.BottomCenter) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(3) { i ->
                        Box(Modifier.size(5.dp).background(if (paginas.currentPage == i) Color.White else cinza.copy(alpha = 0.4f), CircleShape))
                    }
                }
            }
        }
    }
}

@Composable
private fun Estilos(pronto: () -> Unit) {
    val atual = Repositorio.dados.ajustes.estiloDescanso
    Lista {
        titulo("Visual do descanso")
        items(EstiloDescanso.entries.toList(), key = { it.name }) { e ->
            Cartao(e.nome, cor = if (e == atual) destaque.copy(alpha = 0.28f) else botao) {
                Acoes.ajustar { it.copy(estiloDescanso = e) }
                pronto()
            }
        }
        item { Pilula("Voltar", aoTocar = pronto) }
    }
}

@Composable
private fun ComoFazerNoPulso(ex: Exercicio?) {
    val guia = ex?.let { Catalogo.guia(it.id) }
    Lista {
        if (ex == null || guia == null) titulo("Sem instruções para este exercício.")
        else {
            titulo(ex.nome)
            item { Figura(ex.id, 120, animar = true) }
            items(guia.passos.size) { i ->
                Text("${i + 1}. ${guia.passos[i]}", Modifier.padding(horizontal = 10.dp), color = Color.White, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
            if (ex.nota.isNotBlank()) titulo("Anotação: ${ex.nota}")
        }
    }
}

@Composable
private fun Perguntar(pergunta: String, detalhe: String, nao: () -> Unit, sim: () -> Unit) {
    Centro {
        Text(pergunta, color = Color.White, fontSize = 16.sp, textAlign = TextAlign.Center)
        Text(detalhe, color = cinza, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 2)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            Pilula("Voltar", aoTocar = nao)
            Pilula("Sim", cor = destaque, aoTocar = sim)
        }
    }
}

@Composable
private fun Valor(valor: String, unidade: String, aoTocar: () -> Unit) {
    Column(
        Modifier.background(botao, RoundedCornerShape(14.dp)).clickable(onClick = aoTocar).padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(valor, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
        Text(unidade, color = cinza, fontSize = 10.sp, lineHeight = 11.sp)
    }
}

@Composable
private fun Ajustar(rotulo: String, valor: String, menos: () -> Unit, mais: () -> Unit, pronto: () -> Unit) {
    Centro {
        Text(rotulo, color = cinza, fontSize = 13.sp)
        Text(valor, color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.ExtraBold)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Pilula("  −  ", aoTocar = menos)
            Pilula("  +  ", aoTocar = mais)
        }
        Pilula("OK", Modifier.padding(top = 8.dp), destaque, aoTocar = pronto)
    }
}
