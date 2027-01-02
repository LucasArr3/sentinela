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
    val feitos = d.sessoes.filter { !it.apagada && it.fim != null }.sortedBy { it.inicio }.associate { diaDe(it.inicio) to it.letra }
    val hoje = hoje()
    val dias = Agenda.proximos(hoje, d.fichas.map { it.letra }, Regras.proxima(d), feitos, d.ajustes.metaSemanal, d.ajustes.plantaoDia)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        dias.forEach { item ->
            val forma = RoundedCornerShape(16.dp)
            val letra = item.letra
            val nomeDoDia = NOMES[Math.floorMod(item.dia + 4, 7L).toInt()]
            Column(
                Modifier.weight(1f).clip(forma)
                    .clickable(enabled = letra != null) { letra?.let(aoTocar) }
                    .vidro(forma, item.dia == hoje)
                    .semantics { contentDescription = "$nomeDoDia ${dataCurta(item.dia)}" }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(nomeDoDia, color = if (item.dia == hoje) Cores.destaque else Cores.suave, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Box(
                    Modifier.size(30.dp)
                        .background(if (letra != null && !item.feito) Cores.destaque.copy(alpha = if (item.dia == hoje) 1f else 0.16f) else Color.Transparent, CircleShape)
                        .then(if (item.feito) Modifier.border(2.dp, Cores.destaque, CircleShape) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        item.feito -> Icon(painterResource(com.lucasarr.treino.comum.R.drawable.ic_feito), "Feito", Modifier.size(18.dp), tint = Cores.destaque)
                        letra != null -> Text(letra, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = if (item.dia == hoje) Cores.sobre else Cores.destaque)
                        item.plantao -> Text("P", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Cores.alerta)
                        else -> Box(Modifier.size(5.dp).background(Cores.borda, CircleShape))
                    }
                }
                Text(dataCurta(item.dia).take(2), color = Cores.suave, fontSize = 11.sp)
            }
        }
    }
}

private val NOMES = listOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb")
