package com.lucasarr.treino

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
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

/** Logo depois do treino, na própria tela de salvar: o que melhorou e se algo doeu. */
@Composable
fun ResumoDoTreino(d: Dados, sessao: Sessao) {
    val r = remember(sessao.id) { Calculos.resumo(d, sessao, sessao.fim ?: agora()) }
    val antes = remember(sessao.id) { Calculos.comparar(d, sessao) }
    var dores by remember(sessao.id) { mutableStateOf(sessao.dores) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val medidas = listOfNotNull(
            sessao.fcMedia?.let { "Batimentos: média $it, máximo ${sessao.fcMax ?: it}" },
            sessao.kcal?.let { "$it kcal" },
        )
        if (medidas.isNotEmpty()) Suave(medidas.joinToString(" • "))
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
                    Seletor(listOf(0 to "Não", 1 to "Leve", 2 to "Forte"), dores[parte] ?: 0) {
                        dores = dores + (parte to it)
                        Acoes.dores(sessao.id, dores)
                    }
                }
            }
        }
    }
}
