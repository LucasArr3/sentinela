package com.lucasarr.treino

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** O fim do treino: o que foi feito, o que melhorou desde a última vez e se algo doeu. */
@Composable
fun ResumoDoTreino(d: Dados, sessao: Sessao, aoFechar: () -> Unit, aoConcluir: () -> Unit) {
    val r = remember { Calculos.resumo(d, sessao, agora()) }
    val antes = remember { Calculos.comparar(d, sessao) }
    var dores by remember { mutableStateOf(sessao.dores) }
    TelaCheia(aoFechar) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (r.series == 0) "Nenhuma série feita" else "Treino concluído", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                if (r.series == 0) Suave("Se concluir agora, o treino é descartado.")
                else {
                    Cartao {
                        Row(Modifier.fillMaxWidth()) {
                            Grande("${r.segundos / 60} min", "duração", Modifier.weight(1f))
                            Grande("${milhar(r.volumeKg)} kg", "volume", Modifier.weight(1f))
                            Grande("${r.series}", if (r.series == 1) "série" else "séries", Modifier.weight(1f))
                        }
                        val kcal = sessao.kcal ?: Sync.aoVivo.takeIf { it.recente }?.kcal
                        val extras = listOfNotNull(
                            sessao.fcMedia?.let { "Batimentos: média $it, máximo ${sessao.fcMax ?: it}" },
                            kcal?.let { "$it kcal" },
                        )
                        if (extras.isNotEmpty()) Suave(extras.joinToString(" • "))
                    }
                    if (antes != null || r.recordes.isNotEmpty()) Cartao {
                        antes?.let { a ->
                            Text("Comparado à última vez", fontWeight = FontWeight.Bold)
                            val volume = r.volumeKg - a.volumeAntes
                            val series = r.series - a.seriesAntes
                            Suave(
                                "Volume: " + (if (volume >= 0) "+" else "−") + "${milhar(kotlin.math.abs(volume))} kg" +
                                    " • séries: " + (if (series >= 0) "+$series" else "−${-series}"),
                            )
                            a.subiram.forEach { (nome, kg) -> Text("↑ ${Nomes.curto(nome)}: +${numero(kg)} kg", color = Cores.destaque, fontSize = 14.sp) }
                        }
                        if (r.recordes.isNotEmpty()) Text("Recorde de carga: ${r.recordes.joinToString()}", color = Cores.destaque, fontSize = 14.sp)
                    }
                    Cartao {
                        Text("Sentiu dor?", fontWeight = FontWeight.Bold)
                        listOf("Joelho", "Lombar", "Ombro").forEach { parte ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(parte, Modifier.width(66.dp), fontSize = 14.sp)
                                Seletor(listOf(0 to "Não", 1 to "Leve", 2 to "Forte"), dores[parte] ?: 0) { dores = dores + (parte to it) }
                            }
                        }
                    }
                }
            }
            BotaoGrande("Salvar treino") {
                Acoes.dores(sessao.id, dores)
                aoConcluir()
                aoFechar()
            }
            TextButton(onClick = aoFechar, modifier = Modifier.fillMaxWidth()) { Text("Voltar", color = Cores.suave) }
        }
    }
}

@Composable
private fun Grande(valor: String, rotulo: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valor, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Suave(rotulo)
    }
}
