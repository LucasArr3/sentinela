package com.lucasarr.treino

import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import com.lucasarr.treino.comum.R
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.key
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
import androidx.compose.ui.graphics.luminance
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
private val vermelho = Color(0xFFD32F2F)
private val destaque get() = Color(Repositorio.dados.ajustes.corPrincipal)

@Composable
internal fun Pilula(texto: String, modifier: Modifier = Modifier, cor: Color = botao, aoTocar: () -> Unit) {
    Text(
        texto,
        modifier.background(cor, RoundedCornerShape(30.dp)).clickable(onClick = aoTocar).padding(horizontal = 12.dp, vertical = 7.dp),
        color = if (cor == botao) Color.White else if (cor.alpha < 1f || cor.luminance() < 0.25f) Color.White else Color.Black,
        fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 1,
    )
}

/** Anel em volta da tela: progresso do treino ou do descanso. */
@Composable
private fun Anel(parte: Float, cor: Color) {
    val inicio = -90f
    val volta = 360f
    Canvas(Modifier.fillMaxSize().padding(5.dp)) {
        val traco = Stroke(6.dp.toPx(), cap = StrokeCap.Round)
        val tamanho = Size(size.width - traco.width, size.height - traco.width)
        val canto = Offset(traco.width / 2, traco.width / 2)
        drawArc(botao, inicio, volta, false, canto, tamanho, style = traco)
        drawArc(cor, inicio, volta * parte.coerceIn(0f, 1f), false, canto, tamanho, style = traco)
    }
}

@Composable
internal fun Centro(conteudo: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) { conteudo() }
}

/** Lista que respeita a tela redonda. */
@Composable
internal fun Lista(conteudo: LazyListScope.() -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 34.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = conteudo,
    )
}

internal fun LazyListScope.titulo(texto: String) = item {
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
internal fun Cartao(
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
    val context = LocalContext.current
    CardioEmAndamento.carregar(context)
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        val sessao = Regras.sessaoAberta(Repositorio.dados)
        when {
            // Um começo automático ainda não confirmado não toma a tela.
            CardioEmAndamento.tipo != null && !CardioEmAndamento.provisorio -> TelaCardio()
            sessao == null -> Comecar()
            else -> Treinando(sessao)
        }
    }
}

/** Escolha do treino e a lista de exercícios antes de iniciar. */
@Composable
private fun Comecar() {
    val d = Repositorio.dados
    val context = LocalContext.current
    val proxima = Regras.proxima(d)
    val feitos = Regras.feitosNaSemana(d.sessoes, hoje(), ::diaDe)
    var vendo by remember { mutableStateOf<String?>(null) }
    var musculacao by remember { mutableStateOf(false) }
    var contando by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = vendo != null) { vendo = null }
    BackHandler(enabled = musculacao && vendo == null) { musculacao = false }
    contando?.let { tipo ->
        PreparoCardio(tipo, cancelar = { contando = null }) { CardioEmAndamento.comecar(context, tipo) }
        return
    }
    val treino = d.fichas.firstOrNull { it.letra == vendo }

    if (!musculacao) {
        Atividade({ musculacao = true }) { contando = it }
    } else if (treino == null) {
        Lista {
            titulo("Meus treinos")
            if (d.fichas.isEmpty()) titulo("Monte seu treino no celular.")
            items(d.fichas.sortedBy { if (it.letra == proxima) "" else it.letra }, key = { it.letra }) { t ->
                val sim = t.letra == proxima
                Cartao(
                    t.titulo,
                    (if (t.letra in feitos) "✓ Feito • " else if (sim) "Próximo • " else "") + "${t.exercicios.size} exercícios",
                    if (sim) destaque.copy(alpha = 0.28f) else botao,
                ) { vendo = t.letra }
            }
        }
    } else {
        fun iniciar() {
            Acoes.iniciar(treino.letra)
            Sync.abrirNoOutro(context)
        }
        Lista {
            titulo(treino.titulo)
            if (treino.exercicios.isEmpty()) titulo("Sem exercícios ainda.")
            else item { Pilula("▶ Iniciar treino", Modifier.fillMaxWidth(0.85f), destaque) { iniciar() } }
            items(treino.exercicios, key = { it.id }) { ex ->
                Cartao(ex.nomeCurto, ex.alvo + if (Regras.grupo(treino.exercicios, ex.id).size > 1) " • bi-set" else "", inicio = { Figura(ex.id, 34) }) {}
            }
            if (treino.exercicios.size > 2) item { Pilula("▶ Iniciar treino", Modifier.fillMaxWidth(0.85f), destaque) { iniciar() } }
        }
    }
}

/** Primeira tela: o que vai fazer agora. */
@Composable
private fun Atividade(musculacao: () -> Unit, cardio: (String) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val altura = maxHeight
        val largo = maxWidth * 0.37f
        val alto = maxHeight * 0.31f
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                Modifier.fillMaxWidth().height(altura),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            ) {
                @Composable
                fun Botao(nome: String, icone: Int, principal: Boolean = false, tocar: () -> Unit) {
                    val frente = if (!principal || Tons.textoBranco(Repositorio.dados.ajustes.corPrincipal)) Color.White else Color.Black
                    Column(
                        Modifier.size(largo, alto).background(if (principal) destaque else botao, RoundedCornerShape(26.dp)).clickable(onClick = tocar),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Image(painterResource(icone), null, Modifier.size(28.dp), colorFilter = ColorFilter.tint(frente))
                        Text(nome, color = frente, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Botao("Musculação", R.drawable.ic_musculacao, principal = true, tocar = musculacao)
                    Botao("Corrida", R.drawable.ic_corrida) { cardio(CORRIDA) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Botao("Caminhada", R.drawable.ic_caminhada) { cardio(CAMINHADA) }
                    Botao("Bicicleta", R.drawable.ic_bicicleta) { cardio(BICICLETA) }
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, bottom = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Cartao("Esteira", "Caminhada ou corrida sem GPS") { cardio(ESTEIRA) }
                BotaoSozinho()
            }
        }
    }
}

private enum class Painel { SERIE, LISTA, CARGA, REPS, FIM, DESCARTAR, TEMPO, TROCAR, ADICIONAR, REMOVER, ESTILO, OUTRO }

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
    LaunchedEffect(sessao.id, ex?.id) {
        if (ex != null && d.ajustes.ouvirExercicio != "nao") Sync.pedirVoz(context, "chegou;${sessao.id};${ex.id}")
    }
    fun ouvir() {
        ex?.let {
            Sync.pedirVoz(context, "ouvir;${it.id}") {
                android.widget.Toast.makeText(context, "Celular fora de alcance", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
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
        val pausa = if (numeroDaSerie < 0) minOf(60, atual.descansoSeg) else Regras.descansoDepois(Repositorio.dados, sessao, atual)
        if (pausa > 0) Descanso.comecar(context, pausa) else Descanso.cancelar(context)
        aquecendo = false
    }
    fun trocarLista(nova: List<Exercicio>) = Acoes.salvarTreino(treino.letra, nova)

    when (painel) {
        Painel.LISTA -> Lista {
            titulo("Exercícios")
            items(treino.exercicios, key = { it.id }) { e ->
                Cartao(
                    e.nomeCurto, "${quantas(e)}/${Regras.previstas(sessao, e)} séries",
                    if (e.id == ex?.id) destaque.copy(alpha = 0.28f) else botao,
                    { Figura(e.id, 34) },
                ) { escolhido = e.id; voltarAoTreino() }
            }
        }

        Painel.TROCAR, Painel.ADICIONAR -> {
            val trocando = painel == Painel.TROCAR
            var musculo by remember(painel) { mutableStateOf<String?>(null) }
            val fora = treino.exercicios.map { it.id }.toSet()
            val opcoes = when {
                musculo != null -> Catalogo.buscar("", musculo).filter { it.id !in fora }
                trocando && ex != null -> Catalogo.equivalentes(ex.id).filter { it.id !in fora }
                else -> emptyList()
            }
            BackHandler(enabled = musculo != null) { musculo = null }
            // Uma lista nova para cada músculo, para começar sempre do topo.
            key(musculo) {
                Lista {
                    titulo(musculo ?: if (trocando) "Trocar por" else "Qual músculo?")
                    items(opcoes, key = { it.id }) { g ->
                        Cartao(g.nome, inicio = { Figura(g.id, 34) }) {
                            if (trocando && ex != null) {
                                trocarLista(treino.exercicios.map { if (it.id == ex.id) Acoes.trocado(it, g) else it })
                            } else {
                                trocarLista(treino.exercicios + Acoes.novoExercicio(g))
                            }
                            escolhido = g.id
                            voltarAoTreino()
                        }
                    }
                    if (musculo == null) {
                        if (trocando) titulo("Ou escolha o músculo")
                        items(Catalogo.musculos, key = { "m$it" }) { m -> Cartao(m) { musculo = m } }
                    }
                }
            }
        }

        Painel.ESTILO -> Estilos { voltarAoTreino() }

        Painel.OUTRO -> {
            var novo by remember { mutableStateOf<Treino?>(null) }
            val concluidos = Regras.feitosNaSemana(d.sessoes, hoje(), ::diaDe)
            // Sem séries feitas o treino aberto é descartado; com séries, fica salvo.
            fun mudar(t: Treino) {
                Descanso.cancelar(context)
                if (feitas.isEmpty()) Acoes.apagarSessao(sessao.id) else Acoes.encerrar(sessao)
                Acoes.iniciar(t.letra)
            }
            val escolha = novo
            if (escolha != null) Perguntar("Concluir este e começar outro?", escolha.titulo, { novo = null }) { mudar(escolha) }
            else Lista {
                titulo("Trocar de treino")
                items(d.fichas.filter { it.letra != sessao.letra && it.exercicios.isNotEmpty() }, key = { it.letra }) { t ->
                    Cartao(t.titulo, (if (t.letra in concluidos) "✓ Feito • " else "") + "${t.exercicios.size} exercícios") {
                        if (feitas.isEmpty()) mudar(t) else novo = t
                    }
                }
            }
        }

        Painel.CARGA -> Ajustar("Carga (kg)", carga, 1.0, 5.0, virgula = true, { mudarCarga(it) }) { voltarAoTreino() }
        Painel.REPS -> Ajustar(if (ex?.emSegundos == true) "Segundos" else "Repetições", reps.toDouble(), 1.0, 5.0, virgula = false, { mudarReps(it.toInt()) }) { voltarAoTreino() }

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
            ex?.let { trocarLista(Regras.semExercicio(treino.exercicios, it.id)) }
            voltarAoTreino()
        }

        Painel.TEMPO -> {
            val lados = if (ex?.porLado == true) 2 else 1
            val c = contar(context, inicioTempo, reps, lados) {
                painel = Painel.SERIE
                concluir(reps)
            }
            Anel(if (c.preparando) 1f else c.faltam.toFloat() / reps.coerceAtLeast(1), destaque)
            if (d.ajustes.horaNoRelogio == HoraNoRelogio.SEMPRE) Hora(relogio)
            Centro {
                Text(if (c.preparando) "Prepare-se" else "Segure firme", color = cinza, fontSize = 13.sp)
                if (lados > 1) Text("Lado ${c.lado} de 2", color = cinza, fontSize = 11.sp)
                Text("${c.faltam}", color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.ExtraBold)
                Pilula(if (c.preparando) "Cancelar" else "Parar") {
                    painel = Painel.SERIE
                    val feitos = segundosFeitos(c, reps)
                    if (feitos > 0) concluir(feitos)
                }
            }
        }

        // Três páginas: o treino, como fazer e as opções. Desliza-se para o lado.
        Painel.SERIE -> {
            HorizontalPager(paginas, Modifier.fillMaxSize()) { pagina ->
                val fase = if (falta > 0) 1 else if (ex == null) 2 else 0
                Surgindo(if (pagina == 0) fase else 0) {
                    when {
                        pagina == 1 -> ComoFazerNoPulso(ex) { ouvir() }
                        pagina == 2 -> Lista {
                            titulo(ex?.nome ?: "Opções")
                            item { Pilula("Concluir treino", Modifier.fillMaxWidth(0.85f), destaque) { painel = Painel.FIM } }
                            item { Pilula("Descartar treino", Modifier.fillMaxWidth(0.85f), vermelho) { painel = Painel.DESCARTAR } }
                            item { Cartao("Trocar de treino", treino.titulo) { painel = Painel.OUTRO } }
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
                            item {
                                val ligada = d.ajustes.ouvirExercicio != "nao"
                                Cartao("Voz automática", if (ligada) "Ligada" else "Desligada") {
                                    Acoes.ajustar { it.copy(ouvirExercicio = if (ligada) "nao" else "resumido") }
                                }
                            }
                            item { Cartao("Visual do descanso", d.ajustes.estiloDescanso.nome) { painel = Painel.ESTILO } }
                        }

                        falta > 0 -> {
                            // O nome do exercício só aparece quando o anterior acabou.
                            val mudou = ex != null && feitas.maxByOrNull { it.atualizadoEm }?.let { it.exercicioId != ex.id } == true
                            val aSeguir = ASeguir(
                                mudou, ex?.nomeCurto ?: "Última série feita", numeroDaSerie, previstas, numero(carga), reps,
                                ex?.repsMin ?: 0, ex?.repsMax ?: 0, ex?.emSegundos == true,
                            )
                            val estado = EstadoDescanso(
                                "%02d:%02d".format(falta / 60, falta % 60),
                                (Descanso.fim - relogio).toFloat() / Descanso.total,
                                Sync.aoVivo.fc,
                                ex?.let { quantas(it) } ?: 0,
                                if (ex == null) aSeguir.copy(novo = true) else aSeguir,
                                duracao((relogio - sessao.inicio) / 1000),
                                if (d.ajustes.horaNoRelogio == HoraNoRelogio.NUNCA) "" else horaAgora(context, relogio),
                            )
                            TelaDoDescanso(ex?.id, PainelDescanso.montar(d.ajustes.estiloDescanso, d.ajustes, estado))
                        }

                        ex == null -> Centro {
                            Text("Treino completo!", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                            Text("${feitas.size} séries • ${duracao((relogio - sessao.inicio) / 1000)}", color = cinza, fontSize = 12.sp)
                            Pilula("Concluir e salvar", Modifier.padding(vertical = 6.dp).fillMaxWidth(0.85f), destaque) {
                                Descanso.cancelar(context)
                                Acoes.encerrar(sessao)
                            }
                            Pilula("Exercícios") { painel = Painel.LISTA }
                        }

                        else -> {
                            Anel(feitas.size.toFloat() / totalSeries, destaque)
                            Centro {
                                val segundos = (relogio - sessao.inicio) / 1000
                                val vivo = Sync.aoVivo
                                Text(
                                    duracao(segundos) +
                                        (vivo.fc?.let { "  ♥ $it" } ?: "") + (vivo.kcal?.let { "  $it kcal" } ?: ""),
                                    color = cinza, fontSize = 11.sp,
                                )
                                Text(
                                    ex.nomeCurto, Modifier.padding(horizontal = 8.dp), color = Color.White,
                                    fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                )
                                Text(rotuloSerie + if (Regras.grupo(treino.exercicios, ex.id).size > 1) " • bi-set" else "", color = if (numeroDaSerie < 0) Color(0xFFFFD66B) else cinza, fontSize = 11.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Valor(numero(carga), "kg") { painel = Painel.CARGA }
                                    Valor("$reps", if (ex.emSegundos) "seg" else "reps") { painel = Painel.REPS }
                                    Box(
                                        Modifier.align(Alignment.CenterVertically).size(34.dp).background(botao, CircleShape)
                                            .semantics { contentDescription = "Ouvir no fone" }.clickable { ouvir() },
                                        contentAlignment = Alignment.Center,
                                    ) { Text("🔊", fontSize = 15.sp) }
                                }
                                Pilula(if (ex.emSegundos) "Cronometrar" else "Concluir", Modifier.fillMaxWidth(0.7f), destaque) {
                                    if (ex.emSegundos) {
                                        inicioTempo = agora()
                                        painel = Painel.TEMPO
                                    } else concluir(reps)
                                }
                                // Antes da primeira série o atalho é para trocar de treino.
                                val comecando = feitas.isEmpty()
                                Text(
                                    if (comecando) "Trocar treino" else "Exercícios",
                                    Modifier.clickable { painel = if (comecando) Painel.OUTRO else Painel.LISTA }.padding(horizontal = 16.dp, vertical = 1.dp),
                                    color = cinza, fontSize = 11.sp,
                                )
                            }
                        }
                    }
                }
            }
            if (d.ajustes.horaNoRelogio == HoraNoRelogio.SEMPRE && falta <= 0 && paginas.currentPage == 0) Hora(relogio)
            // Pontinhos das páginas.
            if (falta <= 0 || paginas.currentPage != 0) Box(Modifier.fillMaxSize().padding(bottom = 7.dp), contentAlignment = Alignment.BottomCenter) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(3) { i ->
                        Box(Modifier.size(5.dp).background(if (paginas.currentPage == i) Color.White else cinza.copy(alpha = 0.4f), CircleShape))
                    }
                }
            }
        }
    }
}

private fun horaAgora(context: android.content.Context, millis: Long): String =
    android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date(millis))

/** Hora do dia embaixo, durante o treino. */
@Composable
private fun Hora(millis: Long) {
    Box(Modifier.fillMaxSize().padding(bottom = 16.dp), contentAlignment = Alignment.BottomCenter) {
        Text(horaAgora(LocalContext.current, millis), color = cinza, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/** A tela cresce de leve ao aparecer, sempre que [chave] muda. */
@Composable
private fun Surgindo(chave: Int, conteudo: @Composable () -> Unit) {
    val passo = remember(chave) { Animatable(0f) }
    LaunchedEffect(passo) { passo.animateTo(1f, tween(300, easing = CubicBezierEasing(0.2f, 1.3f, 0.4f, 1f))) }
    Box(
        Modifier.fillMaxSize().graphicsLayer {
            alpha = passo.value.coerceIn(0f, 1f)
            scaleX = 0.75f + 0.25f * passo.value
            scaleY = scaleX
        },
    ) { conteudo() }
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
    }
}

/** O desenho escolhido, com os botões tocáveis por cima. */
@Composable
private fun TelaDoDescanso(exercicioId: String?, tela: TelaDescanso) {
    val context = LocalContext.current
    val ajustes = Repositorio.dados.ajustes
    val figura = remember(exercicioId) { exercicioId?.let { DesenhoDescanso.figura(context, it) } }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val lado = minOf(maxWidth, maxHeight)
        val unidade = lado / PainelDescanso.LADO
        Box(Modifier.size(lado)) {
            Canvas(Modifier.fillMaxSize()) {
                drawIntoCanvas { DesenhoDescanso.pintar(it.nativeCanvas, size.minDimension, tela, ajustes, figura) }
            }
            tela.toques.forEach { t ->
                Box(
                    Modifier.offset(unidade * t.x, unidade * t.y)
                        .size(unidade * t.largura, unidade * t.altura)
                        .semantics { contentDescription = t.acao.rotulo }
                        .clickable {
                            when (t.acao) {
                                AcaoDescanso.MENOS -> Descanso.somar(context, -15)
                                AcaoDescanso.MAIS -> Descanso.somar(context, 15)
                                AcaoDescanso.PULAR -> Descanso.cancelar(context)
                            }
                        },
                )
            }
        }
    }
}

@Composable
private fun ComoFazerNoPulso(ex: Exercicio?, ouvir: () -> Unit) {
    val guia = ex?.let { Catalogo.guia(it.id) }
    Lista {
        if (ex == null || guia == null) titulo("Sem instruções para este exercício.")
        else {
            titulo(ex.nome)
            item { Figura(ex.id, 120, animar = true) }
            item { Pilula("🔊 Ouvir no fone", Modifier.fillMaxWidth(0.85f), aoTocar = ouvir) }
            items(guia.passos.size) { i ->
                Text("${i + 1}. ${guia.passos[i]}", Modifier.padding(horizontal = 10.dp), color = Color.White, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
            if (ex.nota.isNotBlank()) titulo("Anotação: ${ex.nota}")
        }
    }
}

@Composable
internal fun Perguntar(pergunta: String, detalhe: String, nao: () -> Unit, sim: () -> Unit) {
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
