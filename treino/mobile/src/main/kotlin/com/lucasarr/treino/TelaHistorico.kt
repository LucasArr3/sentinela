package com.lucasarr.treino

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** O que foi feito, dia a dia: calendário e lista de atividades. */
@Composable
fun TelaHistorico() {
    val d = Repositorio.dados
    val lista = remember(d) { feitos(d) }
    var mostrar by rememberSaveable { mutableIntStateOf(15) }
    var anotar by rememberSaveable { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Calendario(d) }
        if (lista.isEmpty()) item { Suave("Seus treinos e cardios aparecem aqui.") }
        items(lista.take(mostrar), key = { it.id }) { f -> CartaoAtividade(d, f) }
        if (lista.size > mostrar) item { BotaoMenor("Ver mais", Modifier.fillMaxWidth()) { mostrar += 15 } }
        item {
            if (!anotar) BotaoMenor("+ Anotar um cardio feito sem o app", Modifier.fillMaxWidth()) { anotar = true }
            else AnotarCardio { anotar = false }
        }
    }
}

@Composable
private fun AnotarCardio(fechar: () -> Unit) {
    var tipo by rememberSaveable { mutableStateOf(Atividades.CORRIDA) }
    var minutos by rememberSaveable { mutableStateOf("") }
    var km by rememberSaveable { mutableStateOf("") }
    Cartao {
        Seletor(listOf(Atividades.CORRIDA, Atividades.CAMINHADA, Atividades.BICICLETA, Atividades.ESTEIRA).map { it to Atividades.rotulo(it) }, tipo) { tipo = it }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CampoNumero("Minutos", minutos, Modifier.weight(1f)) { minutos = it }
            CampoNumero("km (opcional)", km, Modifier.weight(1f)) { km = it }
        }
        BotaoGrande("Salvar cardio") {
            lerNumero(minutos)?.toInt()?.takeIf { it > 0 }?.let {
                Acoes.registrarCardio(tipo, it, lerNumero(km))
                fechar()
            }
        }
    }
}

/** Números e gráficos: musculação, cardio, recordes e peso. */
@Composable
fun TelaEvolucao() {
    val d = Repositorio.dados
    val series = d.series.filter { !it.apagada && it.numero > 0 }
    var exercicio by rememberSaveable { mutableStateOf<String?>(null) }
    var medida by rememberSaveable { mutableStateOf(Medida.CARGA) }

    LazyColumn(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Resumos(d) }
        item { Titulo("Cardio") }
        item { ResumoCardio(d) }
        item { Titulo("Peso corporal") }
        item { PesoCorporal(d) }
        item { Titulo("Recordes") }
        if (series.isEmpty()) item { Suave("Os recordes aparecem depois do primeiro treino.") }
        items(series.groupBy { it.exercicioId }.entries.sortedBy { it.value.last().nomeExercicio }, key = { "r" + it.key }) { (id, lista) ->
            val maisPesada = lista.maxWith(compareBy<Serie> { it.cargaKg }.thenBy { it.reps })
            val melhor1rm = lista.maxOf { Regras.umRmEstimado(it.cargaKg, it.reps) }
            Cartao(Modifier.clickable { exercicio = if (exercicio == id) null else id }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(Nomes.curto(lista.last().nomeExercicio), Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 2)
                    Text("${numero(maisPesada.cargaKg)} kg × ${maisPesada.reps}", fontSize = 14.sp)
                }
                if (exercicio == id) {
                    if (melhor1rm > 0) Suave("Força máxima estimada: ${melhor1rm.toInt()} kg")
                    Seletor(Medida.entries.map { it to it.nome }, medida) { medida = it }
                    Grafico(
                        lista.groupBy { it.sessaoId }.values
                            .map { s -> diaDe(s.first().feitaEm) to medida.valor(s) }
                            .sortedBy { it.first },
                        medida.unidade,
                    )
                }
            }
        }
    }
}

@Composable
private fun ResumoCardio(d: Dados) {
    val cardios = d.cardios.filter { !it.apagado }
    val recentes = cardios.filter { diaDe(it.data) > hoje() - 28 }
    Cartao {
        Suave("Últimas 4 semanas")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Total("Atividades", "${recentes.size}", Modifier.weight(1f))
            Total("km", numero(Math.round(recentes.sumOf { it.km ?: 0.0 } * 10) / 10.0), Modifier.weight(1f))
            Total("Minutos", "${recentes.sumOf { it.minutos }}", Modifier.weight(1f))
        }
        val atual = Meta.semana(hoje())
        val semanas = (7 downTo 0).map { atras ->
            val semana = atual - atras
            (semana * 7 - 4) to cardios.filter { Meta.semana(diaDe(it.data)) == semana }.sumOf { it.km ?: 0.0 }
        }
        if (semanas.any { it.second > 0 }) Barras(semanas.map { it.first to Math.round(it.second * 10) / 10.0 }, "km")
    }
}

@Composable
private fun PesoCorporal(d: Dados) {
    val pesos = d.pesos.filter { !it.apagado }.sortedBy { it.data }
    var peso by rememberSaveable { mutableStateOf("") }
    var apagar by remember { mutableStateOf<String?>(null) }
    Cartao {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CampoNumero("Peso de hoje (kg)", peso, Modifier.weight(1f)) { peso = it }
            BotaoMenor("Salvar") { lerNumero(peso)?.takeIf { it > 0 }?.let { Acoes.registrarPeso(it); peso = "" } }
        }
        val altura = d.ajustes.alturaCm
        if (altura != null && pesos.isNotEmpty()) {
            val imc = pesos.last().kg / (altura / 100.0 * (altura / 100.0))
            val idade = d.ajustes.anoNascimento?.let { "${java.time.LocalDate.now().year - it} anos • " }.orEmpty()
            Suave("${idade}Altura $altura cm • IMC ${numero(Math.round(imc * 10) / 10.0)}")
        }
        Grafico(pesos.map { diaDe(it.data) to it.kg }, "kg")
        pesos.asReversed().take(5).forEach { p ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Suave(data(diaDe(p.data)), Modifier.weight(1f))
                Text("${numero(p.kg)} kg", fontSize = 14.sp)
                TextButton(onClick = { apagar = p.id }) { Text("✕", color = Cores.suave) }
            }
        }
    }
    apagar?.let { id -> Confirmar("Apagar este peso?", "Apagar", { apagar = null }) { Acoes.apagarPeso(id) } }
}

/** Mês com os plantões (laranja) e os dias treinados (cor do app). */
@Composable
private fun Calendario(d: Dados) {
    var deslocar by rememberSaveable { mutableIntStateOf(0) }
    val mes = YearMonth.now().plusMonths(deslocar.toLong())
    val treinados = d.sessoes.filter { !it.apagada && it.fim != null }.map { diaDe(it.inicio) }.toSet()
    val comCardio = d.cardios.filter { !it.apagado }.map { diaDe(it.data) }.toSet()
    val plantao = d.ajustes.plantaoDia
    val vazios = mes.atDay(1).dayOfWeek.value % 7
    val dias = List(vazios) { 0 } + (1..mes.lengthOfMonth()).toList()
    Cartao {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { deslocar-- }) { Text("‹", fontSize = 22.sp) }
            Text(
                mes.format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale("pt", "BR"))),
                Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold,
            )
            TextButton(onClick = { deslocar++ }) { Text("›", fontSize = 22.sp) }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf("D", "S", "T", "Q", "Q", "S", "S").forEach {
                Text(it, Modifier.weight(1f), color = Cores.suave, textAlign = TextAlign.Center, fontSize = 12.sp)
            }
        }
        dias.chunked(7).forEach { semana ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (0 until 7).forEach { i ->
                    val n = semana.getOrElse(i) { 0 }
                    if (n == 0) Spacer(Modifier.weight(1f))
                    else {
                        val dia = mes.atDay(n).toEpochDay()
                        val folgaOuPlantao = plantao != null && Escala.ehPlantao(dia, plantao)
                        val fundo = when {
                            dia in treinados -> Cores.destaque
                            dia in comCardio -> Cores.destaque.copy(alpha = 0.35f)
                            folgaOuPlantao -> Color(0xFFFF8F6B)
                            else -> Color.Transparent
                        }
                        Text(
                            "$n",
                            Modifier.weight(1f)
                                .background(fundo, RoundedCornerShape(8.dp))
                                .border(2.dp, if (dia == hoje()) Color.White else Color.Transparent, RoundedCornerShape(8.dp))
                                .padding(vertical = 7.dp),
                            color = if (fundo == Color.Transparent || fundo.alpha < 1f) Color.White else if (fundo == Cores.destaque) Cores.sobre else Cores.fundo,
                            textAlign = TextAlign.Center, fontSize = 13.sp,
                        )
                    }
                }
            }
        }
        Suave("Cor cheia: musculação. Cor fraca: cardio." + if (plantao == null) "" else " Laranja: plantão.")
    }
}

private enum class Medida(val nome: String, val unidade: String, val valor: (List<Serie>) -> Double) {
    CARGA("Carga", "kg", { s -> s.maxOf { it.cargaKg } }),
    FORCA("Força", "kg", { s -> Math.round(s.maxOf { Regras.umRmEstimado(it.cargaKg, it.reps) }).toDouble() }),
    VOLUME("Volume", "kg", { s -> s.sumOf { it.cargaKg * it.reps } }),
    REPS("Reps", "reps", { s -> s.sumOf { it.reps }.toDouble() }),
}

/** Totais do período, evolução semana a semana e séries por músculo. */
@Composable
private fun Resumos(d: Dados) {
    var dias by rememberSaveable { mutableIntStateOf(28) }
    var medida by rememberSaveable { mutableIntStateOf(0) }
    val todas = Estatisticas.concluidas(d)
    val periodo = todas.filter { dias == 0 || diaDe(it.inicio) > hoje() - dias }
    val totais = Estatisticas.totais(d, periodo)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Titulo("Resumo")
        Seletor(listOf(28 to "4 semanas", 91 to "3 meses", 0 to "Tudo"), dias) { dias = it }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Total("Treinos", "${totais.treinos}", Modifier.weight(1f))
            Total("Tempo", if (totais.minutos < 60) "${totais.minutos} min" else "${totais.minutos / 60} h ${totais.minutos % 60}", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Total("Volume", "${totais.volumeKg.toLong()} kg", Modifier.weight(1f))
            Total("Séries", "${totais.series}", Modifier.weight(1f))
        }

        Cartao {
            Text("Últimas 8 semanas", fontWeight = FontWeight.Bold)
            Seletor(listOf(0 to "Volume", 1 to "Tempo", 2 to "Séries"), medida) { medida = it }
            val atual = Meta.semana(hoje())
            val valores = (7 downTo 0).map { atras ->
                val semana = atual - atras
                val t = Estatisticas.totais(d, todas.filter { Meta.semana(diaDe(it.inicio)) == semana })
                val valor = when (medida) { 0 -> t.volumeKg; 1 -> t.minutos.toDouble(); else -> t.series.toDouble() }
                // Domingo que abre a semana.
                (semana * 7 - 4) to valor
            }
            Barras(valores, listOf("kg", "min", "séries")[medida])
        }

        Cartao {
            Text("Séries por músculo", fontWeight = FontWeight.Bold)
            val musculos = Estatisticas.porMusculo(Estatisticas.series(d, periodo))
            if (musculos.isEmpty()) Suave("Sem séries neste período.")
            val maximo = musculos.firstOrNull()?.second ?: 1
            musculos.forEach { (nome, quantas) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(nome, Modifier.width(128.dp), fontSize = 13.sp, maxLines = 1)
                    Box(Modifier.weight(1f).height(10.dp).background(Cores.botao, RoundedCornerShape(5.dp))) {
                        Box(Modifier.fillMaxWidth(quantas.toFloat() / maximo).fillMaxHeight().background(Cores.destaque, RoundedCornerShape(5.dp)))
                    }
                    Text("$quantas", Modifier.width(36.dp), textAlign = TextAlign.End, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun Total(rotulo: String, valor: String, modifier: Modifier) {
    Column(
        modifier.background(Cores.cartao, RoundedCornerShape(16.dp)).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(valor, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Suave(rotulo)
    }
}

@Composable
internal fun Barras(valores: List<Pair<Long, Double>>, unidade: String) {
    val maior = valores.maxOf { it.second }
    Suave("Esta semana: ${numero(valores.last().second)} $unidade • Melhor: ${numero(maior)} $unidade")
    Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        valores.forEach { (_, v) ->
            val parte = if (maior > 0) (v / maior).toFloat() else 0f
            Box(
                Modifier.weight(1f).fillMaxHeight(parte.coerceAtLeast(0.03f))
                    .background(if (v > 0) Cores.destaque else Cores.botao, RoundedCornerShape(6.dp)),
            )
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Suave(dataCurta(valores.first().first))
        Suave(dataCurta(valores.last().first))
    }
}

@Composable
internal fun DialogoCorrigir(serie: Serie, fechar: () -> Unit) {
    var carga by remember { mutableStateOf(numero(serie.cargaKg)) }
    var reps by remember { mutableStateOf("${serie.reps}") }
    AlertDialog(
        onDismissRequest = fechar,
        title = { Text("Série ${serie.numero} • ${Nomes.curto(serie.nomeExercicio)}") },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoNumero("kg", carga, Modifier.weight(1f)) { carga = it }
                CampoNumero("Reps", reps, Modifier.weight(1f)) { reps = it }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val c = lerNumero(carga) ?: return@TextButton
                val r = lerNumero(reps)?.toInt()?.takeIf { it > 0 } ?: return@TextButton
                Acoes.corrigirSerie(serie, c, r)
                fechar()
            }) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = { Acoes.desfazerSerie(serie); fechar() }) { Text("Apagar série", color = Color(0xFFFF8F8F)) }
        },
    )
}
