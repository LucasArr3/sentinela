package com.lucasarr.treino

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Os movimentos de antes do treino: em lista, ou um por vez com o tempo correndo. */
@Composable
fun FolhaMobilidade(treino: Treino, aoFechar: () -> Unit, aoFazer: (() -> Unit)? = null) {
    val movimentos = remember(treino) { Mobilidade.para(treino) }
    // -1 é a lista; daí em diante, o movimento da vez.
    var passo by remember { mutableIntStateOf(-1) }
    val atual = movimentos.getOrNull(passo)
    val ultimo = passo == movimentos.lastIndex
    Folha(
        aoFechar, if (atual == null) "Mobilidade" else "${passo + 1} de ${movimentos.size}",
        if (atual == null) "Começar guiado" else if (ultimo) "Terminar" else "Próximo",
        {
            if (atual != null && ultimo) {
                aoFazer?.invoke()
                aoFechar()
            } else passo++
        },
        voltar = "Fechar",
    ) {
        if (atual == null) {
            Suave("Cerca de 5 minutos, antes da primeira série. É opcional. Se algo doer, pule.")
            movimentos.forEach { m ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Text(m.nome, Modifier.weight(1f).padding(end = 8.dp), fontSize = 15.sp)
                    Text(m.dose, color = Cores.destaque, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            aoFazer?.let {
                TextButton(onClick = { it(); aoFechar() }, modifier = Modifier.fillMaxWidth()) { Text("Já fiz", color = Cores.suave) }
            }
        } else Movimento(atual, passo)
    }
}

@Composable
private fun Movimento(m: Mobilidade.Movimento, passo: Int) {
    val tela = LocalView.current
    var falta by remember(passo) { mutableIntStateOf(m.segundos) }
    DisposableEffect(Unit) {
        tela.keepScreenOn = true
        onDispose { tela.keepScreenOn = false }
    }
    LaunchedEffect(passo) {
        while (falta > 0) {
            delay(1000)
            falta--
        }
        tela.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
    Column(Modifier.fillMaxWidth()) {
        Text(m.nome, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Text(m.dose, color = Cores.destaque, fontWeight = FontWeight.Bold)
        Suave(m.como)
        Text(
            "%d:%02d".format(falta / 60, falta % 60), Modifier.fillMaxWidth().padding(vertical = 12.dp),
            fontSize = 64.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
            color = if (falta == 0) Cores.destaque else Cores.texto,
        )
    }
}
