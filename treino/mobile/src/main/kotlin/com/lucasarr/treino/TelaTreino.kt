package com.lucasarr.treino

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun TelaTreino() {
    val d = Repositorio.dados
    val sessao = Regras.sessaoAberta(d)
    if (sessao == null) Inicio(d) else TreinoAberto(d, sessao)
}

@Composable
private fun AvisoSemanas(d: Dados) {
    val primeiro = d.sessoes.filter { !it.apagada && it.fim != null }.minOfOrNull { it.inicio }
    val inicio = d.ajustes.inicioPrograma ?: primeiro?.let(::diaDe)
    val semana = Regras.semana(hoje(), inicio)
    if (semana > 4) return
    Text(
        "Semana $semana de 4: termine cada série com 2 repetições sobrando.",
        Modifier.fillMaxWidth().background(Cores.alertaFundo, RoundedCornerShape(12.dp)).padding(12.dp),
        color = Cores.alerta, fontSize = 14.sp,
    )
}

@Composable
private fun Inicio(d: Dados) {
    val proxima = Regras.proximaLetra(d.sessoes)
    var escolhida by rememberSaveable(proxima) { mutableStateOf(proxima) }
    val treino = d.treinos.first { it.letra == escolhida }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Spacer(Modifier.height(10.dp))
            Titulo("Próximo: Treino $proxima")
            val plantao = d.ajustes.plantaoDia
            Suave(
                when {
                    plantao == null -> "Informe um plantão em Ajustes para ver a escala."
                    Escala.ehPlantao(hoje(), plantao) -> "Hoje é plantão. Próxima folga: ${data(hoje() + 1)}."
                    else -> "Hoje é folga. Próximo plantão: ${data(Escala.proximoPlantao(hoje(), plantao))}."
                }
            )
        }
        item { AvisoSemanas(d) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LETRAS.forEach { letra ->
                    if (letra == escolhida) BotaoGrande(letra, Modifier.weight(1f)) {}
                    else BotaoGrande(letra, Modifier.weight(1f), Cores.cartao) { escolhida = letra }
                }
            }
        }
        item { BotaoGrande("INICIAR TREINO $escolhida") { Acoes.iniciar(escolhida) } }
        item { Suave("Cardio: ${Ficha.cardioDoTreino(escolhida) ?: "nenhum"}") }
        items(treino.exercicios, key = { it.id }) { ex ->
            Cartao {
                Text(ex.nome, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Suave("${ex.alvo} • descanso ${tempo(ex.descansoSeg)}")
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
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
    fun completo(ex: Exercicio) = feitas.count { it.exercicioId == ex.id && it.numero <= ex.series } >= ex.series
    var aberto by rememberSaveable(sessao.id) { mutableStateOf(treino.exercicios.firstOrNull { !completo(it) }?.id) }
    var confirmar by remember { mutableStateOf(false) }
    var descartar by remember { mutableStateOf(false) }
    val prontos = treino.exercicios.count(::completo)

    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Titulo("Treino ${sessao.letra}")
                        Suave("$prontos de ${treino.exercicios.size} exercícios")
                    }
                    BotaoMenor("Descartar treino") { descartar = true }
                }
                LinearProgressIndicator(
                    progress = { if (treino.exercicios.isEmpty()) 0f else prontos.toFloat() / treino.exercicios.size },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }
            item { AvisoSemanas(d) }
            items(treino.exercicios, key = { it.id }) { ex ->
                CartaoExercicio(
                    d, sessao, ex, aberto == ex.id,
                    aoTocar = { aberto = if (aberto == ex.id) null else ex.id },
                    aoTrocar = { aberto = it.id },
                    aoConcluir = { numeroDaSerie, carga, reps ->
                        Acoes.gravarSerie(sessao.id, ex, numeroDaSerie, carga, reps)
                        Descanso.comecar(context, ex.descansoSeg)
                        val agoraFeitas = Regras.seriesDaSessao(Repositorio.dados, sessao.id)
                        if (agoraFeitas.count { it.exercicioId == ex.id } >= ex.series) {
                            aberto = treino.exercicios.firstOrNull { e ->
                                agoraFeitas.count { it.exercicioId == e.id } < e.series
                            }?.id
                        }
                    },
                )
            }
            item {
                Ficha.cardioDoTreino(sessao.letra)?.let { Suave("Cardio de hoje: $it (registre na aba Corpo).") }
                Spacer(Modifier.height(8.dp))
                BotaoGrande("ENCERRAR TREINO", cor = Cores.botao) { confirmar = true }
                Spacer(Modifier.height(10.dp))
            }
        }
        BarraDescanso()
    }
    if (descartar) {
        Confirmar("Descartar este treino? As séries dele serão apagadas e ele não conta no histórico.", "Descartar", { descartar = false }) {
            Descanso.cancelar(context)
            Acoes.apagarSessao(sessao.id)
        }
    }
    if (confirmar) {
        Confirmar(
            if (feitas.isEmpty()) "Nenhuma série feita. Descartar este treino?" else "Encerrar o treino agora?",
            "Sim", { confirmar = false },
        ) {
            Descanso.cancelar(context)
            Acoes.encerrar(sessao)
        }
    }
}

@Composable
private fun BarraDescanso() {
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
    Row(
        Modifier.fillMaxWidth().background(Cores.planilha).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("DESCANSO", color = Cores.fundo, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("%d:%02d".format(falta / 60, falta % 60), color = Cores.fundo, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
        }
        BotaoMenor("+15 s") { Descanso.somar(context, 15) }
        Spacer(Modifier.width(8.dp))
        BotaoMenor("Pular") { Descanso.cancelar(context) }
    }
}

@Composable
private fun CartaoExercicio(
    d: Dados,
    sessao: Sessao,
    ex: Exercicio,
    aberto: Boolean,
    aoTocar: () -> Unit,
    aoTrocar: (Exercicio) -> Unit,
    aoConcluir: (Int, Double, Int) -> Unit,
) {
    var comoFazer by remember { mutableStateOf(false) }
    var trocando by remember { mutableStateOf(false) }
    val feitas = Regras.seriesDaSessao(d, sessao.id).filter { it.exercicioId == ex.id }
    Cartao(Modifier.animateContentSize()) {
        Row(Modifier.fillMaxWidth().clickable(onClick = aoTocar), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(ex.nome, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Suave("${ex.alvo} • feitas ${feitas.size}/${ex.series}")
            }
            Text(if (aberto) "▲" else "▼", color = Cores.suave, fontSize = 18.sp)
        }
        if (aberto) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Catalogo.guia(ex.id)?.let { BotaoMenor("▶ Como fazer", Modifier.weight(1f)) { comoFazer = true } }
                BotaoMenor("⇄ Trocar", Modifier.weight(1f)) { trocando = true }
            }
            if (d.ajustes.modeloTela == ModeloTela.FOCO) ModeloFoco(d, sessao, ex, feitas, aoConcluir)
            else ModeloPlanilha(d, sessao, ex, feitas, aoConcluir)
        }
    }
    if (comoFazer) Catalogo.guia(ex.id)?.let { DialogoComoFazer(it) { comoFazer = false } }
    if (trocando) DialogoTrocar(sessao.letra, ex, { trocando = false }, aoTrocar = aoTrocar)
}

@Composable
private fun ModeloFoco(d: Dados, sessao: Sessao, ex: Exercicio, feitas: List<Serie>, aoConcluir: (Int, Double, Int) -> Unit) {
    val pendente = (1..ex.series).firstOrNull { n -> feitas.none { it.numero == n } } ?: ex.series
    var atual by remember(sessao.id, ex.id, pendente) { mutableIntStateOf(pendente) }
    val (cargaSugerida, repsSugeridas) = Regras.sugestao(d, sessao.id, ex, atual)
    var carga by remember(sessao.id, ex.id, atual, cargaSugerida) { mutableStateOf(cargaSugerida) }
    var reps by remember(sessao.id, ex.id, atual, repsSugeridas) { mutableIntStateOf(repsSugeridas) }
    val feita = feitas.firstOrNull { it.numero == atual }

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        (1..ex.series).forEach { n ->
            val marcada = feitas.any { it.numero == n }
            Text(
                if (marcada) "✓" else "$n",
                Modifier.weight(1f)
                    .background(if (n == atual) Cores.destaque else Cores.botao, RoundedCornerShape(10.dp))
                    .clickable { atual = n }
                    .padding(vertical = 6.dp),
                color = if (n == atual) Cores.fundo else Color.White,
                textAlign = TextAlign.Center, fontWeight = FontWeight.Bold,
            )
        }
    }
    Ajuste("Carga (kg)", carga, 1.0) { carga = it }
    Ajuste(if (ex.emSegundos) "Segundos" else "Repetições", reps.toDouble(), 1.0) { reps = it.toInt() }
    BotaoGrande(if (feita == null) "CONCLUIR SÉRIE $atual" else "SALVAR SÉRIE $atual") {
        if (feita == null) aoConcluir(atual, carga, reps) else Acoes.gravarSerie(sessao.id, ex, atual, carga, reps)
    }
    if (feita != null) BotaoMenor("Desmarcar série $atual", Modifier.fillMaxWidth()) { Acoes.desfazerSerie(feita) }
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
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Suave("Série", Modifier.width(36.dp))
        Suave("Carga (kg)", Modifier.weight(1f))
        Suave(if (ex.emSegundos) "Segundos" else "Reps", Modifier.weight(1f))
        Spacer(Modifier.width(56.dp))
    }
    (1..ex.series).forEach { n ->
        val feita = feitas.firstOrNull { it.numero == n }
        val (cargaSugerida, repsSugeridas) = Regras.sugestao(d, sessao.id, ex, n)
        var carga by remember(sessao.id, ex.id, n, cargaSugerida) { mutableStateOf(cargaSugerida) }
        var reps by remember(sessao.id, ex.id, n, repsSugeridas) { mutableIntStateOf(repsSugeridas) }
        var editando by remember { mutableStateOf<String?>(null) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("$n", Modifier.width(36.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
            BotaoMenor(numero(carga), Modifier.weight(1f).height(54.dp)) { editando = "carga" }
            BotaoMenor("$reps", Modifier.weight(1f).height(54.dp)) { editando = "reps" }
            Text(
                "✓",
                Modifier.width(56.dp)
                    .background(if (feita != null) Cores.planilha else Cores.botao, RoundedCornerShape(14.dp))
                    .clickable { if (feita != null) Acoes.desfazerSerie(feita) else aoConcluir(n, carga, reps) }
                    .padding(vertical = 14.dp),
                color = if (feita != null) Cores.fundo else Cores.planilha,
                textAlign = TextAlign.Center, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
            )
        }
        // Corrigir uma série já feita grava a mudança sem reiniciar o descanso.
        fun aplicar(novaCarga: Double, novasReps: Int) {
            carga = novaCarga
            reps = novasReps
            if (feita != null) Acoes.gravarSerie(sessao.id, ex, n, novaCarga, novasReps)
        }
        when (editando) {
            "carga" -> DialogoNumero("Carga (kg), série $n", carga, { editando = null }) { aplicar(it, reps) }
            "reps" -> DialogoNumero("Repetições, série $n", reps.toDouble(), { editando = null }) { aplicar(carga, it.toInt()) }
        }
    }
    Suave("Já preenchido com a última vez. Toque no número para mudar.")
}
