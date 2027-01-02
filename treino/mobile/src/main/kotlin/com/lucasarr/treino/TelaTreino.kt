package com.lucasarr.treino

import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.material3.Icon
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.zIndex
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun TelaTreino() {
    val d = Repositorio.dados
    val sessao = Regras.sessaoAberta(d)
    if (sessao == null) ListaDeTreinos(d) else TreinoAberto(d, sessao)
}

@Composable
fun AvisoSemanas(d: Dados) {
    val primeiro = d.sessoes.filter { !it.apagada && it.fim != null }.minOfOrNull { it.inicio }
    val inicio = d.ajustes.inicioPrograma ?: primeiro?.let(::diaDe)
    val semana = Regras.semana(hoje(), inicio)
    if (semana > 4) return
    Text(
        "Semana $semana de 4 • deixe 2 repetições sobrando",
        Modifier.fillMaxWidth(), color = Cores.alerta, fontSize = 13.sp, textAlign = TextAlign.Center,
    )
}

/** Arrastar um exercício segurando nele. */
internal class Arrasto {
    var ordem by mutableStateOf(emptyList<Exercicio>())
    var id by mutableStateOf<String?>(null)
    var deslocamento by mutableFloatStateOf(0f)

    fun mover(delta: Float, lista: LazyListState) {
        deslocamento += delta
        val visiveis = lista.layoutInfo.visibleItemsInfo
        val atual = visiveis.firstOrNull { it.key == id } ?: return
        val centro = atual.offset + atual.size / 2 + deslocamento
        val alvo = visiveis.firstOrNull { item ->
            item.key != id && ordem.any { it.id == item.key } && centro > item.offset && centro < item.offset + item.size
        } ?: return
        val de = ordem.indexOfFirst { it.id == id }
        val para = ordem.indexOfFirst { it.id == alvo.key }
        val novoLugar = if (para > de) alvo.offset + alvo.size - atual.size else alvo.offset
        // Mantém a rolagem parada quando o primeiro item visível muda de lugar.
        val primeiro = lista.firstVisibleItemIndex
        val rolagem = lista.firstVisibleItemScrollOffset
        ordem = ordem.toMutableList().apply { add(para, removeAt(de)) }
        lista.requestScrollToItem(primeiro, rolagem)
        deslocamento -= (novoLugar - atual.offset)
    }

    fun soltar(letra: String, original: List<Exercicio>) {
        if (id != null && ordem.map { it.id } != original.map { it.id }) Acoes.salvarTreino(letra, ordem)
        id = null
        deslocamento = 0f
    }
}

@Composable
private fun TreinoAberto(d: Dados, sessao: Sessao) {
    val context = LocalContext.current
    val tela = LocalView.current
    val foco = LocalFocusManager.current
    DisposableEffect(Unit) {
        tela.keepScreenOn = true
        onDispose { tela.keepScreenOn = false }
    }
    val treino = d.treinos.first { it.letra == sessao.letra }
    val feitas = Regras.seriesDaSessao(d, sessao.id)
    fun completo(ex: Exercicio) = Regras.completo(d, sessao, ex)
    // "Fazer depois": vai para o fim só neste treino; a ficha não muda.
    var adiados by rememberSaveable(sessao.id) { mutableStateOf(emptyList<String>()) }
    val ordem = treino.exercicios.filterNot { it.id in adiados } + adiados.mapNotNull { id -> treino.exercicios.firstOrNull { it.id == id } }
    var aberto by rememberSaveable(sessao.id) { mutableStateOf(ordem.firstOrNull { !completo(it) }?.id) }
    val atual = ordem.firstOrNull { it.id == aberto } ?: ordem.firstOrNull()
    var todos by rememberSaveable(sessao.id) { mutableStateOf(true) }
    var mobilizado by rememberSaveable(sessao.id) { mutableStateOf(false) }
    var mobilidade by remember { mutableStateOf(false) }
    var concluir by remember { mutableStateOf(false) }
    var descartar by remember { mutableStateOf(false) }
    var adicionar by remember { mutableStateOf(false) }
    var trocarTreino by remember { mutableStateOf(false) }
    BackHandler(enabled = !todos) { todos = true }

    fun proximo(ex: Exercicio): String? {
        val agoraFeitas = Repositorio.dados
        val sugerido = Regras.proximaSerie(agoraFeitas, sessao, ex.id)?.first?.id
        return if (sugerido in adiados) ordem.firstOrNull { !Regras.completo(agoraFeitas, sessao, it) && it.id !in adiados }?.id ?: sugerido
        else sugerido
    }
    fun gravar(ex: Exercicio, numeroDaSerie: Int, carga: Double, reps: Int) {
        Acoes.gravarSerie(sessao.id, ex, numeroDaSerie, carga, reps)
        val pausa = if (numeroDaSerie < 0) minOf(60, ex.descansoSeg)
        else Regras.descansoDepois(Repositorio.dados, sessao, ex)
        if (pausa > 0) Descanso.comecar(context, pausa) else Descanso.cancelar(context)
        proximo(ex)?.let { aberto = it }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(treino.titulo, Modifier.weight(1f), fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Button(onClick = { concluir = true }, shape = RoundedCornerShape(14.dp)) { Text("Concluir", fontWeight = FontWeight.ExtraBold) }
            Box {
                var opcoes by remember { mutableStateOf(false) }
                TextButton(onClick = { opcoes = true }) { Text("⋯", fontSize = 22.sp, color = Cores.suave) }
                DropdownMenu(opcoes, { opcoes = false }) {
                    DropdownMenuItem({ Text("Adicionar exercício") }, { opcoes = false; adicionar = true })
                    DropdownMenuItem({ Text("Trocar de treino") }, { opcoes = false; trocarTreino = true })
                    DropdownMenuItem({ Text("Descartar treino", color = Cores.perigo) }, { opcoes = false; descartar = true })
                }
            }
        }
        Box(Modifier.padding(horizontal = 18.dp)) { Numeros(d, sessao) }
        if (todos && atual != null) {
            Todos(d, sessao, treino, atual.id, adiados, Modifier.weight(1f), {
                aberto = it
                todos = false
            }, { adicionar = true }, { trocarTreino = true }) {
                // Antes da primeira série: a mobilidade, para quem quiser.
                if (feitas.isEmpty()) Cartao(Modifier.clickable { mobilidade = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (mobilizado) "Mobilidade feita" else "Mobilidade antes de começar", fontWeight = FontWeight.Bold)
                            Suave("Cerca de 5 min • opcional")
                        }
                        Suave("›")
                    }
                }
            }
            if (!descansando()) Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
                val seguinte = ordem.firstOrNull { !completo(it) }
                BotaoGrande(if (seguinte == null) "Concluir treino" else if (feitas.isEmpty()) "Começar" else "Continuar") {
                    if (seguinte == null) concluir = true
                    else {
                        aberto = seguinte.id
                        todos = false
                    }
                }
            }
        } else if (atual != null) {
            val posicao = ordem.indexOf(atual)
            fun ir(passo: Int) {
                ordem.getOrNull(posicao + passo)?.let {
                    foco.clearFocus()
                    aberto = it.id
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "‹ Lista", Modifier.clickable { foco.clearFocus(); todos = true }.padding(start = 18.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    color = Cores.suave, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                )
                Pontos(ordem, atual.id, ::completo, Modifier.weight(1f)) { aberto = it }
            }
            var arrasto by remember { mutableFloatStateOf(0f) }
            key(atual.id) {
                Pagina(
                    d, sessao, treino, atual,
                    Modifier.weight(1f).pointerInput(atual.id, posicao) {
                        detectHorizontalDragGestures(
                            onDragStart = { arrasto = 0f },
                            onDragEnd = { if (arrasto < -120f) ir(1) else if (arrasto > 120f) ir(-1) },
                        ) { _, quanto -> arrasto += quanto }
                    },
                    anterior = if (posicao > 0) ({ ir(-1) }) else null,
                    seguinte = if (posicao < ordem.lastIndex) ({ ir(1) }) else null,
                    aoTrocar = { aberto = it.id },
                    adiar = if (ordem.any { it.id != atual.id && !completo(it) } && !completo(atual)) ({
                        adiados = adiados.filterNot { it == atual.id } + atual.id
                        aberto = ordem.drop(posicao + 1).firstOrNull { !completo(it) }?.id ?: ordem.first { !completo(it) && it.id != atual.id }.id
                    }) else null,
                    aoConcluir = { n, carga, reps -> gravar(atual, n, carga, reps) },
                    aoConcluirTudo = {
                        Descanso.cancelar(context)
                        proximo(atual)?.let { aberto = it }
                    },
                )
            }
            val falta = (1..Regras.previstas(sessao, atual)).firstOrNull { n -> feitas.none { it.exercicioId == atual.id && it.numero == n } }
            // No descanso o botão sai de cena, para sobrar espaço para as séries.
            if (!descansando()) Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
                when {
                    falta != null && !atual.emSegundos -> BotaoGrande("Concluir série $falta") {
                        foco.clearFocus()
                        val (carga, reps) = Rascunho.ler(Repositorio.dados, sessao.id, atual, falta)
                        gravar(atual, falta, carga, reps)
                    }
                    falta == null && ordem.all(::completo) -> BotaoGrande("Concluir treino") { concluir = true }
                    falta == null -> BotaoGrande("Próximo exercício") { proximo(atual)?.let { aberto = it } }
                }
            }
        } else {
            Box(Modifier.weight(1f).fillMaxWidth().padding(14.dp), contentAlignment = Alignment.Center) {
                BotaoGrande("+ Adicionar exercício") { adicionar = true }
            }
        }
        BarraDescanso(d, sessao, atual?.id)
    }
    if (mobilidade) FolhaMobilidade(treino, { mobilidade = false }) { mobilizado = true }
    if (adicionar) {
        SeletorExercicios("Adicionar exercício", treino.exercicios.map { it.id }.toSet(), { adicionar = false }) { g ->
            Acoes.salvarTreino(treino.letra, treino.exercicios + Acoes.novoExercicio(g))
            aberto = g.id
            todos = false
            adicionar = false
        }
    }
    if (trocarTreino) Folha({ trocarTreino = false }, "Trocar de treino") {
        if (feitas.isNotEmpty()) Suave("O treino atual é salvo com as séries já feitas.")
        d.treinos.filter { it.letra != sessao.letra && it.exercicios.isNotEmpty() }.forEach { t ->
            BotaoMenor("${t.letra} • ${t.titulo}", Modifier.fillMaxWidth().height(52.dp)) {
                trocarTreino = false
                Descanso.cancelar(context)
                Acoes.encerrar(sessao)
                Acoes.iniciar(t.letra)
                Sync.abrirNoOutro(context)
            }
        }
    }
    if (descartar) {
        Confirmar("Descartar este treino? As séries dele serão apagadas e ele não conta no histórico.", "Descartar", { descartar = false }) {
            Descanso.cancelar(context)
            Acoes.apagarSessao(sessao.id)
        }
    }
    fun finalizar() {
        Descanso.cancelar(context)
        Voz.parar()
        val temSeries = Regras.seriesDaSessao(Repositorio.dados, sessao.id).isNotEmpty()
        Acoes.encerrar(sessao)
        if (temSeries) Postagem.oferecer = sessao.id
    }
    if (concluir) {
        val faltam = treino.exercicios.sumOf { ex -> (Regras.previstas(sessao, ex) - feitas.count { it.exercicioId == ex.id }).coerceAtLeast(0) }
        when {
            feitas.isEmpty() -> Confirmar("Nenhuma série feita. O treino não será guardado.", "Encerrar sem guardar", { concluir = false }) { finalizar() }
            faltam > 0 -> Confirmar(
                (if (faltam == 1) "Falta 1 série." else "Faltam $faltam séries.") + " O que você fez fica salvo. Concluir agora?",
                "Concluir treino", { concluir = false },
            ) { finalizar() }
            else -> LaunchedEffect(Unit) {
                concluir = false
                finalizar()
            }
        }
    }
}

/** Há um descanso correndo agora. */
@Composable
private fun descansando(): Boolean {
    val fim = Descanso.fim
    var relogio by remember(fim) { mutableLongStateOf(agora()) }
    LaunchedEffect(fim) {
        while (relogio < fim) {
            delay(300)
            relogio = agora()
        }
    }
    return relogio < fim
}

/** Tempo, séries e volume numa linha; batimentos quando o relógio manda. */
@Composable
private fun Numeros(d: Dados, sessao: Sessao) {
    var relogio by remember { mutableLongStateOf(agora()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            relogio = agora()
        }
    }
    val r = Calculos.resumo(d, sessao, relogio)
    val total = d.treinos.first { it.letra == sessao.letra }.exercicios.sumOf { Regras.previstas(sessao, it) }
    val vivo = Sync.aoVivo.takeIf { it.quando > 0 && relogio - it.quando < 20_000 }
    val partes = listOfNotNull(
        "%d:%02d".format(r.segundos / 60, r.segundos % 60),
        "${r.series}/$total séries",
        "${milhar(r.volumeKg)} kg",
        vivo?.fc?.let { "♥ $it" },
    )
    Text(partes.joinToString(" • "), color = Cores.suave, fontSize = 13.sp, maxLines = 2)
}

/** Um traço por exercício: o atual é comprido, os feitos ficam na cor do app. */
@Composable
private fun Pontos(ordem: List<Exercicio>, atual: String, completo: (Exercicio) -> Boolean, modifier: Modifier, ir: (String) -> Unit) {
    Row(modifier.padding(start = 18.dp, top = 6.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        ordem.forEach { ex ->
            val cor = if (ex.id == atual) Cores.destaque else if (completo(ex)) Cores.destaque.copy(alpha = 0.45f) else Cores.botao
            Box(Modifier.width(if (ex.id == atual) 22.dp else 8.dp).height(14.dp).clickable { ir(ex.id) }, contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxWidth().height(6.dp).background(cor, CircleShape))
            }
        }
    }
}

@Composable
private fun Etiqueta(texto: String, modifier: Modifier, aoTocar: () -> Unit) {
    Text(
        texto,
        modifier.background(Cores.botao, RoundedCornerShape(12.dp)).border(1.dp, Cores.borda, RoundedCornerShape(12.dp))
            .clickable(onClick = aoTocar).padding(horizontal = 12.dp, vertical = 8.dp),
        fontSize = 13.sp, fontWeight = FontWeight.Bold,
    )
}

/** Um exercício por vez: o movimento em cima e as séries embaixo. */
@Composable
private fun Pagina(
    d: Dados,
    sessao: Sessao,
    treino: Treino,
    ex: Exercicio,
    modifier: Modifier,
    anterior: (() -> Unit)?,
    seguinte: (() -> Unit)?,
    aoTrocar: (Exercicio) -> Unit,
    adiar: (() -> Unit)?,
    aoConcluir: (Int, Double, Int) -> Unit,
    aoConcluirTudo: () -> Unit,
) {
    val foco = LocalFocusManager.current
    var menu by remember { mutableStateOf(false) }
    var comoFazer by remember { mutableStateOf(false) }
    var evolucao by remember { mutableStateOf(false) }
    var trocando by remember { mutableStateOf(false) }
    var anotando by remember { mutableStateOf(false) }
    var remover by remember { mutableStateOf(false) }
    var calculando by remember { mutableStateOf(false) }
    val feitas = Regras.seriesDaSessao(d, sessao.id).filter { it.exercicioId == ex.id }
    val guia = Catalogo.guia(ex.id)
    val historico = d.series.filter { !it.apagada && it.numero > 0 && it.exercicioId == ex.id }

    Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (guia != null) Box(
            Modifier.fillMaxWidth().height(122.dp).background(Cores.cartao, RoundedCornerShape(22.dp)).border(1.dp, Cores.borda, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(116.dp).clickable { comoFazer = true }) { Animacao(guia.desenho, quadrado = true) }
            Etiqueta("Como fazer", Modifier.align(Alignment.TopEnd).padding(10.dp)) { comoFazer = true }
            if (historico.isNotEmpty()) Etiqueta("Evolução", Modifier.align(Alignment.TopStart).padding(10.dp)) { evolucao = true }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Seta("‹", anterior)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(ex.nomeCurto, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 2)
                guia?.equipamento?.takeIf { it != "Outro" }?.let { Suave(it) }
            }
            Seta("›", seguinte)
        }
        // Sempre os mesmos três dados, no mesmo lugar.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Dado("Séries", "${Regras.previstas(sessao, ex)}", Modifier.weight(1f))
            Dado(if (ex.emSegundos) "Tempo" else "Repetições", ex.repsTexto, Modifier.weight(1f))
            Dado("Descanso", "%d:%02d".format(ex.descansoSeg / 60, ex.descansoSeg % 60), Modifier.weight(1f))
        }
        val juntos = Regras.grupo(treino.exercicios, ex.id).filter { it.id != ex.id }
        if (juntos.isNotEmpty()) Text(
            "Bi-set com ${juntos.joinToString { it.nomeCurto }}",
            Modifier.fillMaxWidth(), color = Cores.destaque, fontSize = 13.sp, textAlign = TextAlign.Center,
        )
        Cartao {
            if (ex.nota.isNotBlank()) Text("Nota: ${ex.nota}", color = Cores.alerta, fontSize = 14.sp)
            when (guia?.equipamento.takeUnless { ex.emSegundos }) {
                "Barra" -> Text(
                    "Anote o total, com a barra. Somar anilhas ›",
                    Modifier.clickable { calculando = true }.padding(vertical = 4.dp), color = Cores.suave, fontSize = 13.sp,
                )
                "Halteres" -> Suave("Anote o peso de um halter.")
                "Máquina", "Polia" -> Suave("Anote o número marcado na máquina.")
            }
            val primeiro = d.sessoes.filter { !it.apagada && it.fim != null }.minOfOrNull { it.inicio }
            val semana = Regras.semana(hoje(), d.ajustes.inicioPrograma ?: primeiro?.let(::diaDe))
            if (Calculos.podeSubirCarga(d, ex, sessao.id, semana)) {
                Text("↑ Na última vez você fez o máximo de repetições. Tente um pouco mais de carga.", color = Cores.destaque, fontSize = 14.sp)
            }
            ModeloPlanilha(d, sessao, ex, feitas, aoConcluir)
            if (ex.emSegundos) Cronometrar(d, sessao, ex, feitas, aoConcluir)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            adiar?.let { BotaoMenor("Fazer depois", Modifier.weight(1f)) { foco.clearFocus(); it() } }
            Box(Modifier.weight(1f)) {
                BotaoMenor("Opções ⋮", Modifier.fillMaxWidth()) { menu = true }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    fun fechar(acao: () -> Unit) {
                        menu = false
                        foco.clearFocus()
                        acao()
                    }
                    DropdownMenuItem({ Text("Trocar exercício") }, { fechar { trocando = true } })
                    DropdownMenuItem({ Text("Anotação") }, { fechar { anotando = true } })
                    if (!ex.emSegundos) DropdownMenuItem({ Text("Somar anilhas") }, { fechar { calculando = true } })
                    DropdownMenuItem({ Text("Remover da ficha") }, { fechar { remover = true } })
                }
            }
        }
        val pendentes = (1..Regras.previstas(sessao, ex)).filter { n -> feitas.none { it.numero == n } }
        if (pendentes.size > 1) TextButton(onClick = {
            // Grava as séries que faltam com os valores que já estão preenchidos.
            pendentes.forEach { n ->
                val (carga, reps) = Rascunho.ler(Repositorio.dados, sessao.id, ex, n)
                Acoes.gravarSerie(sessao.id, ex, n, carga, reps)
            }
            aoConcluirTudo()
        }, modifier = Modifier.fillMaxWidth()) { Text("Concluir exercício") }
    }
    if (comoFazer) guia?.let { DialogoComoFazer(it) { comoFazer = false } }
    if (evolucao) Folha({ evolucao = false }, ex.nomeCurto, voltar = "Fechar") {
        Suave("Carga mais pesada em cada treino")
        Grafico(historico.groupBy { it.sessaoId }.values.map { s -> diaDe(s.first().feitaEm) to s.maxOf { it.cargaKg } }.sortedBy { it.first }, "kg")
    }
    if (calculando) {
        val proxima = (1..Regras.previstas(sessao, ex)).firstOrNull { n -> feitas.none { it.numero == n } } ?: ex.series
        TelaAnilhas(ex.nome, Rascunho.ler(d, sessao.id, ex, proxima).first, { calculando = false }) { total ->
            Rascunho.carga(sessao.id, ex, proxima, Regras.previstas(sessao, ex), total)
            calculando = false
        }
    }
    if (trocando) DialogoTrocar(sessao.letra, ex, { trocando = false }, aoTrocar = aoTrocar)
    if (anotando) {
        var texto by remember { mutableStateOf(ex.nota) }
        Folha({ anotando = false }, "Anotação", "Salvar", {
            Acoes.salvarTreino(treino.letra, treino.exercicios.map { if (it.id == ex.id) it.copy(nota = texto.trim()) else it })
            anotando = false
        }) { OutlinedTextField(texto, { texto = it }, Modifier.fillMaxWidth(), label = { Text("Ex.: banco no furo 3") }) }
    }
    if (remover) {
        Confirmar("Remover ${ex.nome} da ficha? O histórico continua salvo.", "Remover", { remover = false }) {
            Acoes.salvarTreino(treino.letra, Regras.semExercicio(treino.exercicios, ex.id))
        }
    }
}

@Composable
private fun Dado(rotulo: String, valor: String, modifier: Modifier) {
    Column(
        modifier.background(Cores.cartao, RoundedCornerShape(14.dp)).border(1.dp, Cores.borda, RoundedCornerShape(14.dp)).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(valor, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(rotulo, color = Cores.suave, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun Seta(sinal: String, aoTocar: (() -> Unit)?) {
    Box(
        Modifier.size(44.dp).semantics { contentDescription = if (sinal == "‹") "Exercício anterior" else "Próximo" }
            .clickable(enabled = aoTocar != null) { aoTocar?.invoke() },
        contentAlignment = Alignment.Center,
    ) { Text(sinal, fontSize = 32.sp, color = if (aoTocar != null) Cores.texto else Cores.botao) }
}

/** A lista inteira: tocar vai direto, segurar e arrastar muda a ordem da ficha. */
@Composable
private fun Todos(
    d: Dados,
    sessao: Sessao,
    treino: Treino,
    atual: String?,
    adiados: List<String>,
    modifier: Modifier,
    ir: (String) -> Unit,
    adicionar: () -> Unit,
    trocarTreino: () -> Unit,
    topo: @Composable () -> Unit,
) {
    val lista = rememberLazyListState()
    val arrasto = remember(treino.letra) { Arrasto() }
    if (arrasto.id == null && arrasto.ordem != treino.exercicios) arrasto.ordem = treino.exercicios
    val original by rememberUpdatedState(treino.exercicios)
    val feitas = Regras.seriesDaSessao(d, sessao.id)
    Column(modifier) {
        Box(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) { topo() }
        LazyColumn(
            Modifier.weight(1f).padding(horizontal = 14.dp), state = lista,
            verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 10.dp),
        ) {
            items(arrasto.ordem, key = { it.id }) { ex ->
                val movendo = arrasto.id == ex.id
                val segurar = Modifier.pointerInput(ex.id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { arrasto.id = ex.id },
                        onDrag = { mudanca, quanto ->
                            mudanca.consume()
                            arrasto.mover(quanto.y, lista)
                        },
                        onDragEnd = { arrasto.soltar(treino.letra, original) },
                        onDragCancel = { arrasto.soltar(treino.letra, original) },
                    )
                }
                val n = feitas.count { it.exercicioId == ex.id }
                val total = Regras.previstas(sessao, ex)
                Row(
                    (if (movendo) Modifier.zIndex(1f).graphicsLayer { translationY = arrasto.deslocamento } else Modifier.animateItem())
                        .fillMaxWidth().background(Cores.cartao, RoundedCornerShape(18.dp))
                        .border(1.dp, if ((ex.id == atual && feitas.isNotEmpty()) || movendo) Cores.destaque else Cores.borda, RoundedCornerShape(18.dp))
                        .then(segurar).clickable { ir(ex.id) }.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Miniatura(ex.id)
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(ex.nomeCurto, fontWeight = FontWeight.Bold)
                        Suave(
                            if (n >= total) "Feito • $total séries"
                            else (if (n == 0) "$total × ${ex.repsTexto}" else "$n de $total séries") + if (ex.id in adiados) " • depois" else "",
                        )
                    }
                    if (n >= total) Icon(painterResource(com.lucasarr.treino.comum.R.drawable.ic_feito), "Feito", Modifier.size(22.dp), tint = Cores.destaque)
                    else Text("≡", color = Cores.suave, fontSize = 20.sp)
                }
            }
            item { BotaoMenor("+ Adicionar exercício", Modifier.fillMaxWidth()) { adicionar() } }
            item { BotaoMenor("Trocar de treino", Modifier.fillMaxWidth()) { trocarTreino() } }
        }
    }
}

@Composable
private fun BarraDescanso(d: Dados, sessao: Sessao, aberto: String?) {
    val context = LocalContext.current
    var relogio by remember { mutableLongStateOf(agora()) }
    val fim = Descanso.fim
    LaunchedEffect(fim) {
        relogio = agora()
        while (relogio < fim) {
            delay(200)
            relogio = agora()
        }
    }
    val falta = (fim - relogio + 999) / 1000
    if (falta <= 0) return
    Column(Modifier.fillMaxWidth().background(Cores.cartao).padding(horizontal = 14.dp, vertical = 8.dp)) {
        LinearProgressIndicator(
            progress = { ((fim - relogio).toFloat() / Descanso.total).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = Cores.planilha, trackColor = Cores.botao,
        )
        val ultima = Regras.seriesDaSessao(d, sessao.id).maxByOrNull { it.atualizadoEm }?.exercicioId
        Regras.proximaSerie(d, sessao, aberto)?.takeIf { it.first.id != ultima && ultima != null }?.let { (ex, n) ->
            Text(
                "Próximo: ${ex.nomeCurto} • série $n",
                Modifier.padding(top = 6.dp), color = Cores.suave, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { Descanso.somar(context, -15) }) { Text("−15", color = Cores.suave) }
            Text("%d:%02d".format(falta / 60, falta % 60), fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
            TextButton(onClick = { Descanso.somar(context, 15) }) { Text("+15", color = Cores.suave) }
            TextButton(onClick = { Descanso.cancelar(context) }) { Text("Pular", color = Cores.planilha, fontWeight = FontWeight.Bold) }
        }
    }
}

/** Desenho pequeno do exercício. */
@Composable
private fun Miniatura(id: String) {
    val context = LocalContext.current
    val imagem = remember(id) {
        Catalogo.guia(id)?.let { g ->
            context.assets.open("desenhos/${g.desenho}/1.png").use { BitmapFactory.decodeStream(it).asImageBitmap() }
        }
    }
    Box(Modifier.size(46.dp).background(Cores.botao, CircleShape).padding(3.dp), contentAlignment = Alignment.Center) {
        if (imagem != null) Image(imagem, null, Modifier.fillMaxSize(), colorFilter = ColorFilter.tint(Cores.texto))
        else Icon(painterResource(com.lucasarr.treino.comum.R.drawable.ic_musculacao), null)
    }
}

@Composable
private fun ModeloPlanilha(d: Dados, sessao: Sessao, ex: Exercicio, feitas: List<Serie>, aoConcluir: (Int, Double, Int) -> Unit) {
    val foco = LocalFocusManager.current
    val linhas = maxOf(Regras.previstas(sessao, ex), feitas.maxOfOrNull { it.numero } ?: 0)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        // "Nº" cabe na coluna mesmo com a letra grande do celular.
        Suave("Nº", Modifier.width(34.dp))
        Suave("Anterior", Modifier.weight(1f))
        Suave("kg", Modifier.width(66.dp))
        Suave(if (ex.emSegundos) "Seg." else "Reps", Modifier.width(66.dp))
        Spacer(Modifier.width(44.dp))
    }
    var extrasAquecer by rememberSaveable(sessao.id, ex.id) { mutableIntStateOf(0) }
    val aquecidas = Regras.aquecimentos(d, sessao.id, ex.id)
    // O primeiro exercício da ficha já abre com uma linha de aquecimento; preencher é opcional.
    val primeiroDoTreino = !ex.emSegundos && d.treinos.firstOrNull { it.letra == sessao.letra }?.exercicios?.firstOrNull()?.id == ex.id
    val aquecer = maxOf(extrasAquecer, aquecidas.maxOfOrNull { -it.numero } ?: 0, if (primeiroDoTreino) 1 else 0)
    ((1..aquecer).map { -it } + (1..linhas)).forEach { n ->
      // Cada linha guarda o próprio campo, mesmo quando outra entra acima dela.
      key(n) {
        val feita = (if (n < 0) aquecidas else feitas).firstOrNull { it.numero == n }
        val (carga, reps) = Rascunho.ler(d, sessao.id, ex, n)
        val anterior = if (n < 0) null else Regras.ultimaVez(d, ex.id, n, sessao.id)
        Row(
            Modifier.background(if (feita != null) Cores.destaque.copy(alpha = 0.12f) else Color.Transparent, RoundedCornerShape(12.dp)).padding(vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (n < 0) "Aq" else "$n", Modifier.width(34.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, color = if (n < 0) Cores.alerta else Cores.texto)
            Suave(if (n < 0) "opcional" else anterior?.let { "${numero(it.cargaKg)} × ${it.reps}" } ?: "—", Modifier.weight(1f))
            Celula(numero(carga), if (n < 0) "kg aquecimento ${-n}" else "kg série $n", true) { Rascunho.carga(sessao.id, ex, n, linhas, it) }
            Celula("$reps", "repetições série $n", false) { Rascunho.reps(sessao.id, ex, n, linhas, it.toInt()) }
            Box(
                Modifier.size(44.dp)
                    .semantics { contentDescription = if (n < 0) "Concluir aquecimento ${-n}" else "Concluir série $n" }
                    .clickable {
                        foco.clearFocus()
                        if (feita != null) {
                            Rascunho.guardar(feita, ex)
                            Acoes.desfazerSerie(feita)
                        } else aoConcluir(n, carga, reps)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(30.dp)
                        .background(if (feita != null) Cores.destaque else Color.Transparent, CircleShape)
                        .border(2.dp, if (feita != null) Cores.destaque else Cores.suave, CircleShape)
                )
            }
        }
      }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BotaoMenor("+ Aquecimento", Modifier.weight(1f)) {
            foco.clearFocus()
            extrasAquecer = aquecer + 1
        }
        BotaoMenor("+ Série", Modifier.weight(1f)) { Acoes.adicionarSerie(sessao.id, ex.id) }
    }
}

/** Número que se digita direto na linha, sem janela. */
@Composable
private fun Celula(valor: String, descricao: String, decimal: Boolean, aoMudar: (Double) -> Unit) {
    val foco = LocalFocusManager.current
    var campo by remember { mutableStateOf(TextFieldValue(valor)) }
    var focado by remember { mutableStateOf(false) }
    if (!focado && campo.text != valor) campo = TextFieldValue(valor)
    LaunchedEffect(focado) {
        if (focado) {
            delay(60)
            campo = campo.copy(selection = TextRange(0, campo.text.length))
        }
    }
    BasicTextField(
        value = campo,
        onValueChange = { novo ->
            val mudou = novo.text != campo.text
            campo = novo
            if (mudou) lerNumero(novo.text)?.let(aoMudar)
        },
        modifier = Modifier.width(66.dp)
            .background(Cores.botao, RoundedCornerShape(10.dp))
            .border(2.dp, if (focado) Cores.destaque else Color.Transparent, RoundedCornerShape(10.dp))
            .padding(vertical = 11.dp)
            .onFocusChanged { focado = it.isFocused }
            .semantics { contentDescription = descricao },
        singleLine = true,
        textStyle = TextStyle(color = Cores.texto, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(Cores.destaque),
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { foco.clearFocus() }),
    )
}

/** Série contada em segundos (prancha): conta, vibra e marca sozinha. */
@Composable
private fun Cronometrar(d: Dados, sessao: Sessao, ex: Exercicio, feitas: List<Serie>, aoConcluir: (Int, Double, Int) -> Unit) {
    val proxima = (1..Regras.previstas(sessao, ex)).firstOrNull { n -> feitas.none { it.numero == n } } ?: return
    val (carga, segundos) = Rascunho.ler(d, sessao.id, ex, proxima)
    var inicio by rememberSaveable(sessao.id, ex.id, proxima) { mutableLongStateOf(0L) }
    val context = LocalContext.current
    if (inicio == 0L) {
        BotaoGrande("Cronometrar série $proxima (${segundos} s)") {
            Descanso.cancelar(context)
            inicio = agora()
        }
        return
    }
    val lados = if (ex.porLado) 2 else 1
    val c = contar(context, inicio, segundos, lados) {
        inicio = 0
        aoConcluir(proxima, carga, segundos)
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Suave((if (c.preparando) "Prepare-se" else "Segure firme") + (if (lados > 1) " • lado ${c.lado} de 2" else ""))
        Text("${c.faltam}", fontSize = 64.sp, fontWeight = FontWeight.ExtraBold, color = if (c.preparando) Cores.alerta else Cores.destaque)
        BotaoMenor(if (c.preparando) "Cancelar" else "Parar e marcar") {
            val feitos = segundosFeitos(c, segundos)
            inicio = 0
            if (feitos > 0) aoConcluir(proxima, carga, feitos)
        }
    }
}

