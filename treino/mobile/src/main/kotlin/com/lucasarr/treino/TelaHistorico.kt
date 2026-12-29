package com.lucasarr.treino

import androidx.compose.foundation.background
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

@Composable
fun TelaHistorico() {
    val d = Repositorio.dados
    val series = d.series.filter { !it.apagada && it.numero > 0 }
    val sessoes = d.sessoes.filter { !it.apagada && it.fim != null }.sortedByDescending { it.inicio }
    var aberta by rememberSaveable { mutableStateOf<String?>(null) }
    var exercicio by rememberSaveable { mutableStateOf<String?>(null) }
    var apagar by remember { mutableStateOf<String?>(null) }

    LazyColumn(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Calendario(d) }
        item { Titulo("Recordes e gráficos") }
        if (series.isEmpty()) item { Suave("Os recordes aparecem depois do primeiro treino.") }
        items(series.groupBy { it.exercicioId }.entries.sortedBy { it.value.last().nomeExercicio }, key = { "r" + it.key }) { (id, lista) ->
            val maisPesada = lista.maxWith(compareBy<Serie> { it.cargaKg }.thenBy { it.reps })
            val melhor1rm = lista.maxOf { Regras.umRmEstimado(it.cargaKg, it.reps) }
            Cartao(Modifier.clickable { exercicio = if (exercicio == id) null else id }) {
                Text(lista.last().nomeExercicio, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Suave("Maior carga: ${numero(maisPesada.cargaKg)} kg × ${maisPesada.reps}")
                if (melhor1rm > 0) Suave("Força máxima estimada (1 repetição): ${melhor1rm.toInt()} kg")
                if (exercicio == id) {
                    Grafico(
                        lista.groupBy { it.sessaoId }.values
                            .map { s -> diaDe(s.first().feitaEm) to s.maxOf { it.cargaKg } }
                            .sortedBy { it.first },
                        "kg",
                    )
                }
            }
        }
        item { Titulo("Treinos feitos") }
        if (sessoes.isEmpty()) item { Suave("Nenhum treino encerrado ainda.") }
        items(sessoes, key = { it.id }) { s ->
            val daSessao = series.filter { it.sessaoId == s.id }
            Cartao(Modifier.clickable { aberta = if (aberta == s.id) null else s.id }) {
                val minutos = ((s.fim ?: s.inicio) - s.inicio) / 60000
                Text("${Grupos.nome(s.letra)} • ${data(diaDe(s.inicio))}", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Suave("${daSessao.size} séries • $minutos min")
                val medidas = listOfNotNull(s.fcMedia?.let { "♥ média $it" }, s.kcal?.let { "$it kcal" })
                if (medidas.isNotEmpty()) Suave(medidas.joinToString(" • "))
                if (s.dores.isNotEmpty()) Suave("Dor: " + s.dores.entries.joinToString { "${it.key.lowercase()} ${if (it.value > 1) "forte" else "leve"}" })
                if (aberta == s.id) {
                    daSessao.groupBy { it.exercicioId }.values.forEach { lista ->
                        Text(lista.first().nomeExercicio, fontWeight = FontWeight.Bold)
                        Suave(lista.sortedBy { it.numero }.joinToString("  •  ") { "${numero(it.cargaKg)} kg × ${it.reps}" })
                    }
                    BotaoMenor("Apagar este treino", Modifier.fillMaxWidth()) { apagar = s.id }
                }
            }
        }
    }
    apagar?.let { id ->
        Confirmar("Apagar este treino do histórico?", "Apagar", { apagar = null }) { Acoes.apagarSessao(id) }
    }
}

/** Mês com os plantões (laranja) e os dias treinados (cor do app). */
@Composable
private fun Calendario(d: Dados) {
    var deslocar by rememberSaveable { mutableIntStateOf(0) }
    val mes = YearMonth.now().plusMonths(deslocar.toLong())
    val treinados = d.sessoes.filter { !it.apagada && it.fim != null }.map { diaDe(it.inicio) }.toSet()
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
                            folgaOuPlantao -> Color(0xFFFF8F6B)
                            else -> Color.Transparent
                        }
                        Text(
                            "$n",
                            Modifier.weight(1f)
                                .background(fundo, RoundedCornerShape(8.dp))
                                .border(2.dp, if (dia == hoje()) Color.White else Color.Transparent, RoundedCornerShape(8.dp))
                                .padding(vertical = 7.dp),
                            color = if (fundo == Color.Transparent) Color.White else Cores.fundo,
                            textAlign = TextAlign.Center, fontSize = 13.sp,
                        )
                    }
                }
            }
        }
        Suave(if (plantao == null) "Cor do app: dias que você treinou." else "Laranja: plantão. Cor do app: treinou.")
    }
}
