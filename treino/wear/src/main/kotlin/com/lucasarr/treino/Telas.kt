package com.lucasarr.treino

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val cinza = Color(0xFF8B93A1)
private val botao = Color(0xFF20242D)
private val destaque get() = Color(Repositorio.dados.ajustes.cor.destaque)
private val corDescanso get() = Color(Repositorio.dados.ajustes.cor.descanso)

@Composable
private fun Pilula(texto: String, modifier: Modifier = Modifier, cor: Color = botao, aoTocar: () -> Unit) {
    Text(
        texto,
        modifier.background(cor, RoundedCornerShape(30.dp)).clickable(onClick = aoTocar).padding(horizontal = 12.dp, vertical = 7.dp),
        color = if (cor == botao) Color.White else Color.Black,
        fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 1,
    )
}

/** Anel em volta da tela: progresso do treino ou do descanso. */
@Composable
private fun Anel(parte: Float, cor: Color) {
    Canvas(Modifier.fillMaxSize().padding(5.dp)) {
        val traco = Stroke(6.dp.toPx(), cap = StrokeCap.Round)
        val tamanho = Size(size.width - traco.width, size.height - traco.width)
        val canto = Offset(traco.width / 2, traco.width / 2)
        drawArc(botao, 0f, 360f, false, canto, tamanho, style = traco)
        drawArc(cor, -90f, 360f * parte.coerceIn(0f, 1f), false, canto, tamanho, style = traco)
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

@Composable
fun Relogio() {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        val sessao = Regras.sessaoAberta(Repositorio.dados)
        if (sessao == null) Comecar() else Treinando(sessao)
    }
}

@Composable
private fun Comecar() {
    val d = Repositorio.dados
    val context = LocalContext.current
    val letra = Regras.proximaLetra(d.sessoes)
    val treino = d.treinos.first { it.letra == letra }
    Centro {
        Text("Próximo treino", color = cinza, fontSize = 13.sp)
        Text("Treino $letra", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
        Text(Grupos.nome(letra), color = cinza, fontSize = 13.sp, textAlign = TextAlign.Center)
        Pilula("▶ Iniciar", Modifier.padding(top = 8.dp), destaque) {
            Acoes.iniciar(letra)
            Sync.abrirNoOutro(context)
        }
    }
}

private enum class Painel { SERIE, LISTA, CARGA, REPS, FIM, TEMPO }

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
    val ex = treino.exercicios.firstOrNull { it.id == escolhido && quantas(it) < it.series }
        ?: treino.exercicios.firstOrNull { quantas(it) < it.series }
    var painel by remember(sessao.id) { mutableStateOf(Painel.SERIE) }
    BackHandler(enabled = painel != Painel.SERIE) { painel = Painel.SERIE }

    val numeroDaSerie = ex?.let { e -> (1..e.series).firstOrNull { n -> feitas.none { it.exercicioId == e.id && it.numero == n } } } ?: 1
    val sugerido = ex?.let { Rascunho.ler(d, sessao.id, it, numeroDaSerie) } ?: (0.0 to 0)
    fun mudarCarga(v: Double) { ex?.let { Rascunho.carga(sessao.id, it, numeroDaSerie, it.series, v) } }
    fun mudarReps(v: Int) { ex?.let { Rascunho.reps(sessao.id, it, numeroDaSerie, it.series, v) } }
    val carga = sugerido.first
    val reps = sugerido.second
    val totalSeries = treino.exercicios.sumOf { it.series }.coerceAtLeast(1)
    val falta = (Descanso.fim - relogio + 999) / 1000

    var inicioTempo by remember(ex?.id, numeroDaSerie) { mutableLongStateOf(0L) }
    fun concluir(valor: Int) {
        val atual = ex ?: return
        Acoes.gravarSerie(sessao.id, atual, numeroDaSerie, carga, valor)
        Descanso.comecar(context, atual.descansoSeg)
    }

    when {
        painel == Painel.TEMPO && inicioTempo > 0 -> {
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

        painel == Painel.LISTA -> LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 14.dp),
            contentPadding = PaddingValues(vertical = 40.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            items(treino.exercicios, key = { it.id }) { e ->
                Row(
                    Modifier.fillMaxWidth()
                        .background(if (e.id == ex?.id) destaque.copy(alpha = 0.25f) else botao, RoundedCornerShape(24.dp))
                        .clickable { escolhido = e.id; painel = Painel.SERIE }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(e.nome, Modifier.weight(1f), color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${quantas(e)}/${e.series}", color = cinza, fontSize = 13.sp)
                }
            }
            item { Pilula("Concluir treino", Modifier.fillMaxWidth(), destaque) { painel = Painel.FIM } }
        }

        painel == Painel.CARGA -> Ajustar("Carga (kg)", numero(carga), { mudarCarga((carga - 1).coerceAtLeast(0.0)) }, { mudarCarga(carga + 1) }) { painel = Painel.SERIE }
        painel == Painel.REPS -> Ajustar("Repetições", "$reps", { mudarReps((reps - 1).coerceAtLeast(0)) }, { mudarReps(reps + 1) }) { painel = Painel.SERIE }

        painel == Painel.FIM -> Centro {
            Text(if (feitas.isEmpty()) "Descartar o treino?" else "Concluir o treino?", color = Color.White, fontSize = 17.sp, textAlign = TextAlign.Center)
            Text("${feitas.size} séries feitas", color = cinza, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                Pilula("Voltar") { painel = Painel.SERIE }
                Pilula("Sim", cor = destaque) {
                    Descanso.cancelar(context)
                    Acoes.encerrar(sessao)
                }
            }
        }

        falta > 0 -> {
            Anel((Descanso.fim - relogio).toFloat() / Descanso.total, corDescanso)
            Centro {
                Text("DESCANSO", color = cinza, fontSize = 12.sp)
                Text("%d:%02d".format(falta / 60, falta % 60), color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                if (ex != null) {
                    Text("A seguir: série $numeroDaSerie de ${ex.series}", color = cinza, fontSize = 11.sp)
                    Text("${numero(carga)} kg × $reps", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)) {
                    Pilula("−15") { Descanso.somar(context, -15) }
                    Pilula("Pular", cor = corDescanso) { Descanso.cancelar(context) }
                    Pilula("+15") { Descanso.somar(context, 15) }
                }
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
                Text(ex.nome, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 14.sp, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 8.dp))
                Text("Série $numeroDaSerie de ${ex.series}", color = cinza, fontSize = 11.sp)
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
        Pilula("OK", Modifier.padding(top = 8.dp), destaque, pronto)
    }
}
