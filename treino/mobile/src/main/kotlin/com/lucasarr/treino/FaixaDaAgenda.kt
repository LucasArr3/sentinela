package com.lucasarr.treino

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Os próximos sete dias, com a letra do treino de cada um. Tocar abre o treino. */
@Composable
fun FaixaDaAgenda(d: Dados, aoTocar: (String) -> Unit) {
    val hoje = hoje()
    val dias = agendaDe(d)
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        dias.forEach { item ->
            val letra = item.letra
            val hojeAqui = item.dia == hoje
            val nomeDoDia = NOMES[Math.floorMod(item.dia + 4, 7L).toInt()]
            Column(
                Modifier.clip(RoundedCornerShape(14.dp)).clickable(enabled = letra != null) { letra?.let(aoTocar) }
                    .semantics { contentDescription = "$nomeDoDia ${dataCurta(item.dia)}" }.padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(nomeDoDia.take(1), color = if (hojeAqui) Cores.texto else Cores.suave, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                val cheio = letra != null && !item.feito && hojeAqui
                Box(
                    Modifier.size(30.dp).then(if (cheio) Modifier.brilho(15.dp) else Modifier)
                        .background(
                            when {
                                cheio -> Cores.primaria
                                letra != null && !item.feito -> if (Cores.neon) Color.Transparent else Cores.cartao
                                else -> Color.Transparent
                            },
                            CircleShape,
                        )
                        .then(
                            when {
                                item.feito -> Modifier.border(2.dp, Cores.destaque, CircleShape)
                                letra != null && !cheio && Cores.neon -> Modifier.border(1.5.dp, Cores.destaque.copy(alpha = 0.5f), CircleShape)
                                else -> Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        item.feito -> Icon(painterResource(com.lucasarr.treino.comum.R.drawable.ic_feito), "Feito", Modifier.size(18.dp), tint = Cores.destaque)
                        letra != null -> Text(letra, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = if (cheio) Cores.sobrePrimaria else Cores.texto)
                        item.plantao -> Text("P", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Cores.alerta)
                        else -> Box(Modifier.size(6.dp).background(Cores.botao, CircleShape))
                    }
                }
            }
        }
    }
}

/** Os próximos dias, já com a escala e a meta de quem usa. */
fun agendaDe(d: Dados): List<Agenda.Dia> {
    val feitos = d.sessoes.filter { !it.apagada && it.fim != null }.sortedBy { it.inicio }.associate { diaDe(it.inicio) to it.letra }
    return Agenda.proximos(hoje(), d.fichas.map { it.letra }, Regras.proxima(d), feitos, d.ajustes.metaSemanal, d.ajustes.plantaoDia)
}

private val NOMES = listOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb")
