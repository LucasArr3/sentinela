package com.lucasarr.treino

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
    val series = d.series.filter { !it.apagada }
    val sessoes = d.sessoes.filter { !it.apagada && it.fim != null }.sortedByDescending { it.inicio }
    var aberta by rememberSaveable { mutableStateOf<String?>(null) }
    var exercicio by rememberSaveable { mutableStateOf<String?>(null) }
    var apagar by remember { mutableStateOf<String?>(null) }

    LazyColumn(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                Text("Treino ${s.letra} • ${data(diaDe(s.inicio))}", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Suave("${daSessao.size} séries • $minutos min")
                val medidas = listOfNotNull(s.fcMedia?.let { "♥ média $it" }, s.kcal?.let { "$it kcal" })
                if (medidas.isNotEmpty()) Suave(medidas.joinToString(" • "))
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
