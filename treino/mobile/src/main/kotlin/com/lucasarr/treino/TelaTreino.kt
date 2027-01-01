package com.lucasarr.treino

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
    DisposableEffect(Unit) {
        tela.keepScreenOn = true
        onDispose { tela.keepScreenOn = false }
    }
    val treino = d.treinos.first { it.letra == sessao.letra }
    val feitas = Regras.seriesDaSessao(d, sessao.id)
    fun completo(ex: Exercicio) = Regras.completo(d, sessao, ex)
    var aberto by rememberSaveable(sessao.id) { mutableStateOf(treino.exercicios.firstOrNull { !completo(it) }?.id) }
    var concluir by remember { mutableStateOf(false) }
    var descartar by remember { mutableStateOf(false) }
    var adicionar by remember { mutableStateOf(false) }

    val lista = rememberLazyListState()
    val arrasto = remember(treino.letra) { Arrasto() }
    if (arrasto.id == null && arrasto.ordem != treino.exercicios) arrasto.ordem = treino.exercicios
    val original by rememberUpdatedState(treino.exercicios)
    val ouvir = d.ajustes.ouvirExercicio
    LaunchedEffect(aberto, ouvir) { aberto?.let(Catalogo::guia)?.let { Voz.chegou(context, sessao.id, it, ouvir) } }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 14.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Treino ${sessao.letra}", Modifier.weight(1f), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            // Liga e desliga a fala de cada exercício sem sair do treino.
            TextButton(
                onClick = {
                    Voz.parar()
                    Acoes.ajustar { it.copy(ouvirExercicio = if (ouvir == "nao") "resumido" else "nao") }
                },
                modifier = Modifier.semantics { contentDescription = if (ouvir == "nao") "Ligar voz" else "Desligar voz" },
            ) { Text(if (ouvir == "nao") "🔇" else "🔊", fontSize = 20.sp) }
            Button(onClick = { concluir = true }) { Text("Concluir", fontWeight = FontWeight.ExtraBold) }
            Box {
                var opcoes by remember { mutableStateOf(false) }
                TextButton(onClick = { opcoes = true }) { Text("⋯", fontSize = 22.sp, color = Cores.suave) }
                DropdownMenu(opcoes, { opcoes = false }) {
                    DropdownMenuItem({ Text("Descartar treino", color = Color(0xFFFF8F8F)) }, { opcoes = false; descartar = true })
                }
            }
        }
        Numeros(d, sessao)
        HorizontalDivider(color = Cores.botao)
        LazyColumn(
            Modifier.weight(1f).padding(horizontal = 14.dp),
            state = lista,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 10.dp),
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
                Box(
                    (if (movendo) Modifier.zIndex(1f).graphicsLayer { translationY = arrasto.deslocamento } else Modifier.animateItem())
                ) {
                    CartaoExercicio(
                        d, sessao, treino, ex, aberto == ex.id, movendo, segurar,
                        aoTocar = { aberto = if (aberto == ex.id) null else ex.id },
                        aoTrocar = { aberto = it.id },
                        aoConcluir = { numeroDaSerie, carga, reps ->
                            Acoes.gravarSerie(sessao.id, ex, numeroDaSerie, carga, reps)
                            val pausa = if (numeroDaSerie < 0) minOf(60, ex.descansoSeg)
                            else Regras.descansoDepois(Repositorio.dados, sessao, ex)
                            if (pausa > 0) Descanso.comecar(context, pausa) else Descanso.cancelar(context)
                            aberto = Regras.proximaSerie(Repositorio.dados, sessao, ex.id)?.first?.id
                        },
                        aoConcluirTudo = {
                            Descanso.cancelar(context)
                            aberto = Regras.proximaSerie(Repositorio.dados, sessao, ex.id)?.first?.id
                        },
                    )
                }
            }
            item {
                BotaoMenor("+ Adicionar exercício", Modifier.fillMaxWidth()) { adicionar = true }
            }
        }
        BarraDescanso(d, sessao, aberto)
    }
    if (adicionar) {
        SeletorExercicios("Adicionar exercício", treino.exercicios.map { it.id }.toSet(), { adicionar = false }) { g ->
            Acoes.salvarTreino(treino.letra, treino.exercicios + Acoes.novoExercicio(g))
            aberto = g.id
            adicionar = false
        }
    }
    if (descartar) {
        Confirmar("Descartar este treino? As séries dele serão apagadas e ele não conta no histórico.", "Descartar", { descartar = false }) {
            Descanso.cancelar(context)
            Acoes.apagarSessao(sessao.id)
        }
    }
    if (concluir) ResumoDoTreino(d, sessao, { concluir = false }) {
        Descanso.cancelar(context)
        Voz.parar()
        val temSeries = Regras.seriesDaSessao(Repositorio.dados, sessao.id).isNotEmpty()
        Acoes.encerrar(sessao)
        if (temSeries) Postagem.oferecer = sessao.id
    }
}

/** Duração, volume, séries, batimentos e calorias. Os dois últimos vêm do relógio. */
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
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        Numero("Duração", "%d:%02d".format(r.segundos / 60, r.segundos % 60))
        Numero("Volume", "${r.volumeKg.toInt()} kg")
        Numero("Séries", "${r.series}/$total")
        Numero("♥ bpm", vivo?.fc?.toString() ?: "—")
        Numero("kcal", (vivo?.kcal ?: sessao.kcal)?.toString() ?: "—")
    }
}

@Composable
private fun Numero(rotulo: String, valor: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(rotulo, color = Cores.suave, fontSize = 12.sp)
        Text(valor, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ResumoDoTreino(d: Dados, sessao: Sessao, aoFechar: () -> Unit, aoConcluir: () -> Unit) {
    val r = Calculos.resumo(d, sessao, agora())
    var dores by remember { mutableStateOf(sessao.dores) }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(if (r.series == 0) "Nenhuma série feita" else "Resumo do Treino ${sessao.letra}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (r.series == 0) Text("Se concluir agora, o treino é descartado.")
                else {
                    Text("Duração: ${r.segundos / 60} min")
                    Text("Volume: ${r.volumeKg.toInt()} kg")
                    Text("Séries: ${r.series}")
                    sessao.fcMedia?.let { Text("Batimentos: média $it, máximo ${sessao.fcMax ?: it}") }
                    (sessao.kcal ?: Sync.aoVivo.takeIf { it.recente }?.kcal)?.let { Text("Calorias: $it kcal") }
                    if (r.recordes.isNotEmpty()) Text("🏆 Recorde de carga: ${r.recordes.joinToString()}", color = Cores.destaque)
                    Suave("Sentiu dor?")
                    listOf("Joelho", "Lombar", "Ombro").forEach { parte ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(parte, Modifier.width(66.dp), fontSize = 14.sp)
                            Seletor(listOf(0 to "Não", 1 to "Leve", 2 to "Forte"), dores[parte] ?: 0) { dores = dores + (parte to it) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { Acoes.dores(sessao.id, dores); aoConcluir(); aoFechar() }) { Text("Salvar treino") } },
        dismissButton = { TextButton(onClick = aoFechar) { Text("Voltar") } },
    )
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
        if (imagem != null) Image(imagem, null, Modifier.fillMaxSize())
        else Text("🏋", fontSize = 20.sp)
    }
}

@Composable
private fun CartaoExercicio(
    d: Dados,
    sessao: Sessao,
    treino: Treino,
    ex: Exercicio,
    aberto: Boolean,
    movendo: Boolean,
    segurar: Modifier,
    aoTocar: () -> Unit,
    aoTrocar: (Exercicio) -> Unit,
    aoConcluir: (Int, Double, Int) -> Unit,
    aoConcluirTudo: () -> Unit,
) {
    val foco = LocalFocusManager.current
    var menu by remember { mutableStateOf(false) }
    var comoFazer by remember { mutableStateOf(false) }
    var trocando by remember { mutableStateOf(false) }
    var anotando by remember { mutableStateOf(false) }
    var remover by remember { mutableStateOf(false) }
    var calculando by remember { mutableStateOf(false) }
    val feitas = Regras.seriesDaSessao(d, sessao.id).filter { it.exercicioId == ex.id }

    Cartao(if (movendo) Modifier.border(2.dp, Cores.destaque, RoundedCornerShape(18.dp)) else Modifier.animateContentSize()) {
        Row(Modifier.fillMaxWidth().then(segurar).clickable(onClick = aoTocar), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clickable { comoFazer = true }.semantics { contentDescription = "Como fazer" }) { Miniatura(ex.id) }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(
                    ex.nomeCurto,
                    Modifier.clickable { if (aberto) comoFazer = true else aoTocar() },
                    fontSize = 17.sp, fontWeight = FontWeight.Bold, color = if (aberto) Cores.destaque else Color.White,
                )
                Suave(if (aberto) "Descanso: ${tempo(ex.descansoSeg)}" else "${feitas.size}/${Regras.previstas(sessao, ex)} séries")
                val juntos = Regras.grupo(treino.exercicios, ex.id).filter { it.id != ex.id }
                if (juntos.isNotEmpty()) Text("Bi-set com ${juntos.joinToString { it.nomeCurto }}", color = Cores.destaque, fontSize = 13.sp)
            }
            Box {
                TextButton(onClick = { menu = true }) { Text("⋮", fontSize = 24.sp, color = Cores.suave) }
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
        if (aberto) {
            if (ex.nota.isNotBlank()) Text("📝 ${ex.nota}", color = Cores.alerta, fontSize = 14.sp)
            val aparelho = Catalogo.guia(ex.id)?.equipamento
            when {
                ex.emSegundos -> Unit
                aparelho == "Barra" -> Text(
                    "Anote o total, com a barra. Somar anilhas ›",
                    Modifier.clickable { calculando = true }.padding(vertical = 4.dp), color = Cores.suave, fontSize = 13.sp,
                )
                aparelho == "Halteres" -> Suave("Anote o peso de um halter.")
                aparelho == "Máquina" || aparelho == "Polia" -> Suave("Anote o número marcado na máquina.")
            }
            val primeiro = d.sessoes.filter { !it.apagada && it.fim != null }.minOfOrNull { it.inicio }
            val semana = Regras.semana(hoje(), d.ajustes.inicioPrograma ?: primeiro?.let(::diaDe))
            if (Calculos.podeSubirCarga(d, ex, sessao.id, semana)) {
                Text("⬆ Na última vez você fez o máximo de repetições. Tente um pouco mais de carga.", color = Cores.destaque, fontSize = 14.sp)
            }
            if (d.ajustes.modeloTela == ModeloTela.FOCO) ModeloFoco(d, sessao, ex, feitas, aoConcluir)
            else ModeloPlanilha(d, sessao, ex, feitas, aoConcluir)
            if (ex.emSegundos) Cronometrar(d, sessao, ex, feitas, aoConcluir)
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
    }
    if (comoFazer) Catalogo.guia(ex.id)?.let { DialogoComoFazer(it) { comoFazer = false } }
    if (calculando) {
        val proxima = (1..Regras.previstas(sessao, ex)).firstOrNull { n -> feitas.none { it.numero == n } } ?: ex.series
        DialogoAnilhas(Rascunho.ler(d, sessao.id, ex, proxima).first, { calculando = false }) { total ->
            Rascunho.carga(sessao.id, ex, proxima, Regras.previstas(sessao, ex), total)
            calculando = false
        }
    }
    if (trocando) DialogoTrocar(sessao.letra, ex, { trocando = false }, aoTrocar = aoTrocar)
    if (anotando) {
        var texto by remember { mutableStateOf(ex.nota) }
        AlertDialog(
            onDismissRequest = { anotando = false },
            title = { Text("Anotação") },
            text = { OutlinedTextField(texto, { texto = it }, label = { Text("Ex.: banco no furo 3") }) },
            confirmButton = {
                TextButton(onClick = {
                    Acoes.salvarTreino(treino.letra, treino.exercicios.map { if (it.id == ex.id) it.copy(nota = texto.trim()) else it })
                    anotando = false
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { anotando = false }) { Text("Cancelar") } },
        )
    }
    if (remover) {
        Confirmar("Remover ${ex.nome} da ficha? O histórico continua salvo.", "Remover", { remover = false }) {
            Acoes.salvarTreino(treino.letra, Regras.semExercicio(treino.exercicios, ex.id))
        }
    }
}

@Composable
private fun ModeloFoco(d: Dados, sessao: Sessao, ex: Exercicio, feitas: List<Serie>, aoConcluir: (Int, Double, Int) -> Unit) {
    val previstas = Regras.previstas(sessao, ex)
    val pendente = (1..previstas).firstOrNull { n -> feitas.none { it.numero == n } } ?: previstas
    var atual by remember(sessao.id, ex.id, pendente) { mutableIntStateOf(pendente) }
    val (carga, reps) = Rascunho.ler(d, sessao.id, ex, atual)
    val feita = feitas.firstOrNull { it.numero == atual }

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        (1..previstas).forEach { n ->
            val marcada = feitas.any { it.numero == n }
            Text(
                "$n",
                Modifier.weight(1f)
                    .background(
                        if (n == atual) Cores.destaque else if (marcada) Cores.destaque.copy(alpha = 0.25f) else Cores.botao,
                        RoundedCornerShape(10.dp),
                    )
                    .clickable { atual = n }
                    .padding(vertical = 6.dp),
                color = if (n == atual) Cores.sobre else Color.White,
                textAlign = TextAlign.Center, fontWeight = FontWeight.Bold,
            )
        }
    }
    Ajuste("Carga (kg)", carga, 1.0) { Rascunho.carga(sessao.id, ex, atual, previstas, it) }
    Ajuste(if (ex.emSegundos) "Segundos" else "Repetições", reps.toDouble(), 1.0) { Rascunho.reps(sessao.id, ex, atual, previstas, it.toInt()) }
    if (feita == null) BotaoGrande("Concluir série $atual") { aoConcluir(atual, carga, reps) }
    else BotaoMenor("Desmarcar série $atual", Modifier.fillMaxWidth()) {
        Rascunho.guardar(feita, ex)
        Acoes.desfazerSerie(feita)
    }
    Regras.ultimaVez(d, ex.id, atual, sessao.id)?.let {
        Suave("Última vez: ${numero(it.cargaKg)} kg × ${it.reps}", Modifier.fillMaxWidth())
    }
}

/** Botões − e + na mesma linha; toque no número para digitar. */
@Composable
private fun Ajuste(rotulo: String, valor: Double, passo: Double, aoMudar: (Double) -> Unit) {
    var digitando by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Suave(rotulo, Modifier.weight(1f))
        BotaoMenor("−", Modifier.size(56.dp, 48.dp)) { aoMudar((valor - passo).coerceAtLeast(0.0)) }
        Text(
            numero(valor),
            Modifier.width(84.dp).clickable { digitando = true },
            fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
        )
        BotaoMenor("+", Modifier.size(56.dp, 48.dp)) { aoMudar(valor + passo) }
    }
    if (digitando) DialogoNumero(rotulo, valor, { digitando = false }, aoMudar)
}

@Composable
private fun ModeloPlanilha(d: Dados, sessao: Sessao, ex: Exercicio, feitas: List<Serie>, aoConcluir: (Int, Double, Int) -> Unit) {
    val foco = LocalFocusManager.current
    val linhas = maxOf(Regras.previstas(sessao, ex), feitas.maxOfOrNull { it.numero } ?: 0)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Suave("Série", Modifier.width(34.dp))
        Suave("Anterior", Modifier.weight(1f))
        Suave("kg", Modifier.width(66.dp))
        Suave(if (ex.emSegundos) "Seg." else "Reps", Modifier.width(66.dp))
        Spacer(Modifier.width(44.dp))
    }
    var extrasAquecer by rememberSaveable(sessao.id, ex.id) { mutableIntStateOf(0) }
    val aquecidas = Regras.aquecimentos(d, sessao.id, ex.id)
    val aquecer = maxOf(extrasAquecer, aquecidas.maxOfOrNull { -it.numero } ?: 0)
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
            Text(if (n < 0) "Aq" else "$n", Modifier.width(34.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, color = if (n < 0) Cores.alerta else Color.White)
            Suave(anterior?.let { "${numero(it.cargaKg)} × ${it.reps}" } ?: "—", Modifier.weight(1f))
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
        textStyle = TextStyle(color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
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

@Composable
private fun DialogoAnilhas(inicial: Double, aoFechar: () -> Unit, usar: (Double) -> Unit) {
    var somando by remember { mutableStateOf(true) }
    var total by remember { mutableStateOf(if (inicial > 0) numero(inicial) else "") }
    var barra by remember { mutableStateOf(20.0) }
    var lado by remember { mutableStateOf(emptyList<Double>()) }
    val soma = barra + 2 * lado.sum()
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text("Anilhas na barra") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Seletor(listOf(true to "Somar", false to "Dividir total"), somando) { somando = it }
                Suave("Barra (a reta comum tem 20 kg)")
                Seletor(listOf(20.0 to "20", 15.0 to "15", 10.0 to "10", 0.0 to "Sem"), barra) { barra = it }
                if (somando) {
                    Suave("Toque nas anilhas de UM lado")
                    listOf(listOf(25.0, 20.0, 15.0, 10.0), listOf(5.0, 2.5, 1.25)).forEach { linha ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            linha.forEach { a ->
                                Text(
                                    numero(a),
                                    Modifier.weight(1f).background(Cores.botao, RoundedCornerShape(12.dp)).clickable { lado = lado + a }.padding(vertical = 12.dp),
                                    textAlign = TextAlign.Center, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                                )
                            }
                        }
                    }
                    Text("Total: ${numero(soma)} kg", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Cores.destaque)
                    if (lado.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                        Suave("Cada lado: " + lado.joinToString(" + ") { numero(it) }, Modifier.weight(1f))
                        TextButton(onClick = { lado = emptyList() }) { Text("Limpar") }
                    }
                } else {
                    CampoNumero("Peso total (kg)", total) { total = it }
                    lerNumero(total)?.let { t ->
                        val (lista, falta) = Anilhas.porLado(t, barra)
                        Text(
                            if (lista.isEmpty()) "Só a barra." else "De cada lado: " + lista.joinToString(" + ") { numero(it) },
                            fontSize = 18.sp, fontWeight = FontWeight.Bold,
                        )
                        if (falta > 0) Suave("Faltam ${numero(falta)} kg que as anilhas não completam.")
                    }
                }
            }
        },
        confirmButton = {
            if (somando && lado.isNotEmpty()) TextButton(onClick = { usar(soma) }) { Text("Usar ${numero(soma)} kg") }
        },
        dismissButton = { TextButton(onClick = aoFechar) { Text("Fechar") } },
    )
}
