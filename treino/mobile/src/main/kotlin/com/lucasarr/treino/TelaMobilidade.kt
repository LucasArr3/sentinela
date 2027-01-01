package com.lucasarr.treino

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Os movimentos de antes do treino. [aoFazer] nulo: só para olhar, sem marcar. */
@Composable
fun FolhaMobilidade(treino: Treino, aoFechar: () -> Unit, aoFazer: (() -> Unit)? = null) {
    Folha(aoFechar, "Mobilidade", aoFazer?.let { "Fiz a mobilidade" }, { aoFazer?.invoke() }, voltar = "Fechar") {
        Suave("Cerca de 5 minutos, antes da primeira série. É opcional. Se algo doer, pule.")
        Mobilidade.para(treino).forEach { m ->
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    Text(m.nome, Modifier.weight(1f).padding(end = 8.dp), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(m.dose, color = Cores.destaque, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Suave(m.como)
            }
        }
    }
}
