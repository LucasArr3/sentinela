package com.lucasarr.treino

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
        item { val context = LocalContext.current
            BotaoGrande("INICIAR TREINO $escolhida") {
                Acoes.iniciar(escolhida)
                Sync.abrirNoOutro(context)
            } }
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
    var concluir by remember { mutableStateOf(false) }
    var descartar by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Treino ${sessao.letra}", Modifier.weight(1f), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            TextButton(onClick = { descartar = true }) { Text("Descartar", color = Cores.suave) }
            Button(onClick = { concluir = true }) { Text("Concluir", fontWeight = FontWeight.ExtraBold) }
        }
        Numeros(d, sessao)
        HorizontalDivider(color = Cores.botao)
        LazyColumn(Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Spacer(Modifier.height(2.dp)) }
            item { AvisoSemanas(d) }
            items(treino.exercicios, key = { it.id }) { ex ->
                CartaoExercicio(
                    d, sessao, treino, ex, aberto == ex.id,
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
    if (concluir) ResumoDoTreino(d, sessao, { concluir = false }) {
        Descanso.cancelar(context)
        Acoes.encerrar(sessao)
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
    val total = d.treinos.first { it.letra == sessao.letra }.exercicios.sumOf { it.series }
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
                }
            }
        },
        confirmButton = { TextButton(onClick = { aoConcluir(); aoFechar() }) { Text("Salvar treino") } },
        dismissButton = { TextButton(onClick = aoFechar) { Text("Voltar") } },
    )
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
    Column(Modifier.fillMaxWidth().background(Cores.cartao).padding(horizontal = 14.dp, vertical = 8.dp)) {
        LinearProgressIndicator(
            progress = { ((fim - relogio).toFloat() / Descanso.total).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = Cores.planilha, trackColor = Cores.botao,
        )
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BotaoMenor("−15") { Descanso.somar(context, -15) }
            Text("%d:%02d".format(falta / 60, falta % 60), fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
            BotaoMenor("+15") { Descanso.somar(context, 15) }
            Button(onClick = { Descanso.cancelar(context) }, colors = ButtonDefaults.buttonColors(containerColor = Cores.planilha)) {
                Text("Pular", fontWeight = FontWeight.Bold)
            }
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
    aoTocar: () -> Unit,
    aoTrocar: (Exercicio) -> Unit,
    aoConcluir: (Int, Double, Int) -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    var comoFazer by remember { mutableStateOf(false) }
    var trocando by remember { mutableStateOf(false) }
    var anotando by remember { mutableStateOf(false) }
    var remover by remember { mutableStateOf(false) }
    val feitas = Regras.seriesDaSessao(d, sessao.id).filter { it.exercicioId == ex.id }
    val posicao = treino.exercicios.indexOfFirst { it.id == ex.id }

    fun mover(para: Int) {
        if (para !in treino.exercicios.indices) return
        Acoes.salvarTreino(treino.letra, treino.exercicios.toMutableList().apply { add(para, removeAt(posicao)) })
    }

    Cartao(Modifier.animateContentSize()) {
        Row(Modifier.fillMaxWidth().clickable(onClick = aoTocar), verticalAlignment = Alignment.CenterVertically) {
            Miniatura(ex.id)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(ex.nome, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = if (aberto) Cores.destaque else Color.White)
                Suave(if (aberto) "⏱ Descanso: ${tempo(ex.descansoSeg)}" else "${feitas.size}/${ex.series} séries")
            }
            Box {
                TextButton(onClick = { menu = true }) { Text("⋮", fontSize = 24.sp, color = Cores.suave) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    fun fechar(acao: () -> Unit) {
                        menu = false
                        acao()
                    }
                    if (Catalogo.guia(ex.id) != null) DropdownMenuItem({ Text("Como fazer") }, { fechar { comoFazer = true } })
                    DropdownMenuItem({ Text("Trocar exercício") }, { fechar { trocando = true } })
                    DropdownMenuItem({ Text("Anotação") }, { fechar { anotando = true } })
                    DropdownMenuItem({ Text("Mover para cima") }, { fechar { mover(posicao - 1) } })
                    DropdownMenuItem({ Text("Mover para baixo") }, { fechar { mover(posicao + 1) } })
                    DropdownMenuItem({ Text("Remover da ficha") }, { fechar { remover = true } })
                }
            }
        }
        if (aberto) {
            if (ex.nota.isNotBlank()) Text("📝 ${ex.nota}", color = Cores.alerta, fontSize = 14.sp)
            val primeiro = d.sessoes.filter { !it.apagada && it.fim != null }.minOfOrNull { it.inicio }
            val semana = Regras.semana(hoje(), d.ajustes.inicioPrograma ?: primeiro?.let(::diaDe))
            if (Calculos.podeSubirCarga(d, ex, sessao.id, semana)) {
                Text("⬆ Na última vez você fez o máximo de repetições. Tente um pouco mais de carga.", color = Cores.destaque, fontSize = 14.sp)
            }
            if (d.ajustes.modeloTela == ModeloTela.FOCO) ModeloFoco(d, sessao, ex, feitas, aoConcluir)
            else ModeloPlanilha(d, sessao, ex, feitas, aoConcluir)
        }
    }
    if (comoFazer) Catalogo.guia(ex.id)?.let { DialogoComoFazer(it) { comoFazer = false } }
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
            Acoes.salvarTreino(treino.letra, treino.exercicios.filterNot { it.id == ex.id })
        }
    }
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
    var extras by rememberSaveable(sessao.id, ex.id) { mutableIntStateOf(0) }
    val linhas = maxOf(ex.series, feitas.maxOfOrNull { it.numero } ?: 0) + extras
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Suave("Série", Modifier.width(34.dp))
        Suave("Anterior", Modifier.weight(1f))
        Suave("kg", Modifier.width(66.dp))
        Suave(if (ex.emSegundos) "Seg." else "Reps", Modifier.width(66.dp))
        Spacer(Modifier.width(48.dp))
    }
    (1..linhas).forEach { n ->
        val feita = feitas.firstOrNull { it.numero == n }
        val (cargaSugerida, repsSugeridas) = Regras.sugestao(d, sessao.id, ex, n)
        var carga by remember(sessao.id, ex.id, n, cargaSugerida) { mutableStateOf(cargaSugerida) }
        var reps by remember(sessao.id, ex.id, n, repsSugeridas) { mutableIntStateOf(repsSugeridas) }
        var editando by remember { mutableStateOf<String?>(null) }
        val anterior = Regras.ultimaVez(d, ex.id, n, sessao.id)
        Row(
            Modifier.background(if (feita != null) Cores.destaque.copy(alpha = 0.12f) else Color.Transparent, RoundedCornerShape(12.dp)).padding(vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("$n", Modifier.width(34.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
            Suave(anterior?.let { "${numero(it.cargaKg)} × ${it.reps}" } ?: "—", Modifier.weight(1f))
            Celula(numero(carga)) { editando = "carga" }
            Celula("$reps") { editando = "reps" }
            Text(
                "✓",
                Modifier.width(48.dp)
                    .background(if (feita != null) Cores.destaque else Cores.botao, RoundedCornerShape(12.dp))
                    .clickable { if (feita != null) Acoes.desfazerSerie(feita) else aoConcluir(n, carga, reps) }
                    .padding(vertical = 11.dp),
                color = if (feita != null) Cores.fundo else Color.White,
                textAlign = TextAlign.Center, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold,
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
    BotaoMenor("+ Adicionar série", Modifier.fillMaxWidth()) { extras++ }
}

@Composable
private fun Celula(texto: String, aoTocar: () -> Unit) {
    Text(
        texto,
        Modifier.width(66.dp).background(Cores.botao, RoundedCornerShape(10.dp)).clickable(onClick = aoTocar).padding(vertical = 11.dp),
        textAlign = TextAlign.Center, fontSize = 17.sp, fontWeight = FontWeight.Bold,
    )
}
