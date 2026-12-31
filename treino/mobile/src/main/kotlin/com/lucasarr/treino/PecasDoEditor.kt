package com.lucasarr.treino

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A barra de ferramentas do pé: tocar abre, tocar de novo fecha. */
@Composable
fun BarraDeFerramentas(itens: List<Pair<String, ImageVector>>, aberta: Int, aoTocar: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        itens.forEachIndexed { i, (nome, icone) ->
            val cor = if (aberta == i) Cores.destaque else Cores.suave
            Column(
                Modifier.weight(1f).clickable { aoTocar(if (aberta == i) -1 else i) }.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(icone, null, Modifier.size(22.dp), tint = cor)
                Text(nome, color = cor, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun FileiraDeCores(escolhida: Int, aoEscolher: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        listOf(0xFFFFFFFF.toInt(), Cores.destaque.toArgb(), 0xFFFF3B47.toInt(), 0xFFFFD54A.toInt(), 0xFF3D8BFF.toInt()).distinct().forEach { cor ->
            Box(
                Modifier.size(30.dp).background(Color(cor), CircleShape)
                    .border(3.dp, if (escolhida == cor) Cores.suave else Color.Transparent, CircleShape)
                    .clickable { aoEscolher(cor) },
            )
        }
    }
}

/** Uma linha de opções que corre para o lado. */
@Composable
fun Fila(conteudo: @Composable () -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { conteudo() }
}
